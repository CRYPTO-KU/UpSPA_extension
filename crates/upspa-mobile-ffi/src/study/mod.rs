//! Study-only Rust workflow. The trusted Android host verifies OS Autofill evidence and provides
//! authenticated, version-checked storage. The local provider never needs to contact a server.

mod provider;

use std::sync::Arc;

use rand_chacha::ChaCha20Rng;
use rand_core::{CryptoRng, OsRng, RngCore, SeedableRng};
use serde::{Deserialize, Serialize};
use zeroize::{Zeroize, Zeroizing};

use crate::encoder::{portable_policy, NormalizedPasswordPolicy};
use crate::SecretBytes;
use provider::{Profile, Record, Stage};
use StudyFailureV1 as Failure;

const EXACT_RECORDS_ENABLED: bool = false;
const MAX_ACCOUNTS: usize = 128;
const MAX_SNAPSHOT_BYTES: usize = 2 * 1024 * 1024;

#[derive(uniffi::Record)]
pub struct StudySnapshotV1 {
    pub revision: u64,
    /// Serialized provider state, including the local provider share. The host encrypts it
    /// before storage, authenticates the revision, and clears its owned copies.
    pub payload: SecretBytes,
}

#[derive(uniffi::Enum)]
pub enum StudyStorageEffectV1 {
    Read,
    Commit {
        expected_revision: Option<u64>,
        next: StudySnapshotV1,
    },
}

#[derive(uniffi::Enum)]
pub enum StudyStorageReplyV1 {
    Loaded { snapshot: Option<StudySnapshotV1> },
    Committed,
    Conflict,
    Unavailable,
}

#[uniffi::export(with_foreign)]
pub trait StudyStorageV1: Send + Sync {
    /// The host executes a synchronous read or atomic compare-and-swap and serializes commands
    /// sharing one provider. Committed means the new snapshot is durable.
    fn apply(&self, effect: StudyStorageEffectV1) -> StudyStorageReplyV1;
}

#[derive(Clone, Debug, PartialEq, Eq, Serialize, Deserialize, uniffi::Record)]
#[serde(deny_unknown_fields)]
pub struct StudyAccountInputV1 {
    pub enrolled_origin: String,
    pub account_id: String,
    pub important: bool,
    pub policy: NormalizedPasswordPolicy,
}

#[derive(Clone, Debug, PartialEq, Eq, uniffi::Record)]
pub struct StudyAccountRefV1 {
    pub enrolled_origin: String,
    pub account_id: String,
    pub record_id: String,
    pub version: u64,
}

#[derive(Clone, Debug, PartialEq, Eq, uniffi::Record)]
pub struct StudyAccountV1 {
    pub reference: StudyAccountRefV1,
    pub important: bool,
    pub policy: NormalizedPasswordPolicy,
    pub pending: bool,
    pub confirmable: bool,
}

#[derive(Clone, Copy, Debug, PartialEq, Eq, uniffi::Enum)]
pub enum StudyFormV1 {
    SignIn,
    SignUp,
    UsernameStep,
    PasswordStep,
}

#[derive(uniffi::Enum)]
pub enum StudyCommandV1 {
    Status,
    Setup {
        master: SecretBytes,
        confirmation: SecretBytes,
    },
    ListAccounts {
        master: SecretBytes,
    },
    PrepareSignup {
        master: SecretBytes,
        account: StudyAccountInputV1,
    },
    ConfirmSignup {
        master: SecretBytes,
        account: StudyAccountRefV1,
    },
    CancelSignup {
        master: SecretBytes,
        account: StudyAccountRefV1,
    },
    Fill {
        master: SecretBytes,
        requested_origin: String,
        account: StudyAccountRefV1,
        form: StudyFormV1,
    },
    RotateMaster {
        master: SecretBytes,
        replacement: SecretBytes,
        confirmation: SecretBytes,
    },
    ImportExact {
        master: SecretBytes,
        account: StudyAccountInputV1,
        entered: SecretBytes,
    },
    RefreshExact {
        master: SecretBytes,
        account: StudyAccountRefV1,
        entered: SecretBytes,
    },
}

impl Zeroize for StudyCommandV1 {
    fn zeroize(&mut self) {
        match self {
            Self::Status => {}
            Self::Setup {
                master,
                confirmation,
            } => {
                master.zeroize();
                confirmation.zeroize();
            }
            Self::RotateMaster {
                master,
                replacement,
                confirmation,
            } => {
                master.zeroize();
                replacement.zeroize();
                confirmation.zeroize();
            }
            Self::ImportExact {
                master, entered, ..
            }
            | Self::RefreshExact {
                master, entered, ..
            } => {
                master.zeroize();
                entered.zeroize();
            }
            Self::ListAccounts { master }
            | Self::PrepareSignup { master, .. }
            | Self::ConfirmSignup { master, .. }
            | Self::CancelSignup { master, .. }
            | Self::Fill { master, .. } => master.zeroize(),
        }
    }
}

#[derive(Debug, PartialEq, Eq, uniffi::Enum)]
pub enum StudyOutcomeV1 {
    Status {
        initialized: bool,
        exact_records_enabled: bool,
    },
    Accounts {
        accounts: Vec<StudyAccountV1>,
    },
    Updated,
    Filled {
        account_id: String,
        value: Option<SecretBytes>,
    },
    Rejected {
        reason: StudyFailureV1,
    },
}

#[derive(Clone, Copy, Debug, PartialEq, Eq, uniffi::Enum)]
pub enum StudyFailureV1 {
    NotInitialized,
    AlreadyInitialized,
    InvalidInput,
    WrongMaster,
    WrongTarget,
    AccountExists,
    StaleRecord,
    InvalidState,
    StorageUnavailable,
    StorageConflict,
    ExactRecordsDisabled,
    EncodingFailed,
}

/// Run one versioned command. A signup fill may be returned only after its stage is durable.
/// The host must consume its freshly bound, one-use Android authorization before delivery.
#[uniffi::export]
pub fn study_execute_v1(
    storage: Arc<dyn StudyStorageV1>,
    command: StudyCommandV1,
) -> StudyOutcomeV1 {
    let command = Zeroizing::new(command);
    // Detect a broken OS entropy source before passing it to infallible core RNG APIs.
    let mut seed = Zeroizing::new([0; 32]);
    if OsRng.try_fill_bytes(seed.as_mut()).is_err() {
        return StudyOutcomeV1::Rejected {
            reason: Failure::StorageUnavailable,
        };
    }
    let mut rng = ChaCha20Rng::from_seed(*seed);
    execute(storage.as_ref(), &command, EXACT_RECORDS_ENABLED, &mut rng)
        .unwrap_or_else(|reason| StudyOutcomeV1::Rejected { reason })
}

fn execute(
    storage: &dyn StudyStorageV1,
    command: &StudyCommandV1,
    exact_records_enabled: bool,
    rng: &mut (impl RngCore + CryptoRng),
) -> Result<StudyOutcomeV1, Failure> {
    let profile = match storage.apply(StudyStorageEffectV1::Read) {
        StudyStorageReplyV1::Loaded { snapshot } => snapshot.map(Profile::decode).transpose()?,
        _ => return Err(Failure::StorageUnavailable),
    };
    use StudyCommandV1::*;
    match command {
        Status => Ok(StudyOutcomeV1::Status {
            initialized: profile.is_some(),
            exact_records_enabled,
        }),
        Setup {
            master,
            confirmation,
        } => {
            if profile.is_some() {
                return Err(Failure::AlreadyInitialized);
            }
            let master = confirmed_master(master, confirmation)?;
            commit(storage, None, &Profile::setup(master, rng))?;
            Ok(StudyOutcomeV1::Updated)
        }
        command => {
            let mut profile = profile.ok_or(Failure::NotInitialized)?;
            run_initialized(storage, command, &mut profile, exact_records_enabled, rng)
        }
    }
}

fn run_initialized(
    storage: &dyn StudyStorageV1,
    command: &StudyCommandV1,
    profile: &mut Profile,
    exact_records_enabled: bool,
    rng: &mut (impl RngCore + CryptoRng),
) -> Result<StudyOutcomeV1, Failure> {
    use StudyCommandV1::*;
    let master = match command {
        ListAccounts { master }
        | PrepareSignup { master, .. }
        | ConfirmSignup { master, .. }
        | CancelSignup { master, .. }
        | Fill { master, .. }
        | RotateMaster { master, .. }
        | ImportExact { master, .. }
        | RefreshExact { master, .. } => master,
        Status | Setup { .. } => return Err(Failure::InvalidState),
    };
    let unlocked = profile.unlock(master_bytes(master)?, rng)?;
    let previous_revision = profile.revision;
    match command {
        ListAccounts { .. } => {
            let mut accounts = Vec::with_capacity(profile.records.len());
            for record in &profile.records {
                record.verify(profile.uid, &unlocked.k0)?;
                accounts.push(record.view());
            }
            return Ok(StudyOutcomeV1::Accounts { accounts });
        }
        PrepareSignup { account, .. } => {
            validate_new_account(profile, account)?;
            let record = profile.prepare_signup(account.clone(), &unlocked, rng)?;
            profile.records.push(record);
        }
        ConfirmSignup { account, .. } => {
            let index = profile.find_record(account)?;
            let record = &mut profile.records[index];
            record.verify(profile.uid, &unlocked.k0)?;
            if record.stage != Stage::Offered {
                return Err(Failure::InvalidState);
            }
            record.transition(Stage::Saved, profile.uid, &unlocked.k0, rng)?;
        }
        CancelSignup { account, .. } => {
            let index = profile.find_record(account)?;
            let record = &profile.records[index];
            record.verify(profile.uid, &unlocked.k0)?;
            if record.stage == Stage::Saved {
                return Err(Failure::InvalidState);
            }
            profile.records.remove(index);
        }
        Fill {
            requested_origin,
            account,
            form,
            ..
        } => {
            if requested_origin != &account.enrolled_origin || !valid_origin(requested_origin) {
                return Err(Failure::WrongTarget);
            }
            let index = profile.find_record(account)?;
            let record = &profile.records[index];
            record.verify(profile.uid, &unlocked.k0)?;
            if (*form == StudyFormV1::SignUp) != (record.stage != Stage::Saved) {
                return Err(Failure::InvalidState);
            }
            let value = if *form == StudyFormV1::UsernameStep {
                None
            } else {
                let value = profile.credential(record, &unlocked, exact_records_enabled)?;
                Some(Zeroizing::new(value))
            };
            if record.stage == Stage::Prepared {
                profile.records[index].transition(
                    Stage::Offered,
                    profile.uid,
                    &unlocked.k0,
                    rng,
                )?;
                profile.advance()?;
                commit(storage, Some(previous_revision), profile)?;
            }
            return Ok(StudyOutcomeV1::Filled {
                account_id: account.account_id.clone(),
                value: value.map(|mut value| SecretBytes::new(std::mem::take(&mut value.bytes))),
            });
        }
        RotateMaster {
            replacement,
            confirmation,
            ..
        } => {
            let replacement = confirmed_master(replacement, confirmation)?;
            profile.rotate(&unlocked, replacement, rng)?;
        }
        ImportExact {
            account, entered, ..
        } => {
            if !exact_records_enabled {
                return Err(Failure::ExactRecordsDisabled);
            }
            validate_new_account(profile, account)?;
            profile.records.push(Record::import_exact(
                account.clone(),
                profile.uid,
                &unlocked.k0,
                &entered.bytes,
                rng,
            )?);
        }
        RefreshExact {
            account, entered, ..
        } => {
            if !exact_records_enabled {
                return Err(Failure::ExactRecordsDisabled);
            }
            let index = profile.find_record(account)?;
            let record = &mut profile.records[index];
            record.verify(profile.uid, &unlocked.k0)?;
            if record.stage != Stage::Saved {
                return Err(Failure::InvalidState);
            }
            record.refresh_exact(profile.uid, &unlocked.k0, &entered.bytes, rng)?;
        }
        Status | Setup { .. } => return Err(Failure::InvalidState),
    }
    profile.advance()?;
    commit(storage, Some(previous_revision), profile)?;
    Ok(StudyOutcomeV1::Updated)
}

fn commit(
    storage: &dyn StudyStorageV1,
    expected_revision: Option<u64>,
    profile: &Profile,
) -> Result<(), Failure> {
    match storage.apply(StudyStorageEffectV1::Commit {
        expected_revision,
        next: profile.encode()?,
    }) {
        StudyStorageReplyV1::Committed => Ok(()),
        StudyStorageReplyV1::Conflict => Err(Failure::StorageConflict),
        _ => Err(Failure::StorageUnavailable),
    }
}

fn master_bytes(master: &SecretBytes) -> Result<&[u8], Failure> {
    if master.bytes.len() > 1024
        || std::str::from_utf8(&master.bytes).map_or(true, |s| s.chars().take(8).count() < 8)
    {
        return Err(Failure::InvalidInput);
    }
    Ok(&master.bytes)
}

fn confirmed_master<'a>(
    master: &'a SecretBytes,
    confirmation: &SecretBytes,
) -> Result<&'a [u8], Failure> {
    let master = master_bytes(master)?;
    if master != confirmation.bytes {
        return Err(Failure::InvalidInput);
    }
    Ok(master)
}

fn validate_new_account(profile: &Profile, account: &StudyAccountInputV1) -> Result<(), Failure> {
    if !valid_account(account) || profile.records.len() >= MAX_ACCOUNTS {
        return Err(Failure::InvalidInput);
    }
    if profile.records.iter().any(|r| {
        r.account.enrolled_origin == account.enrolled_origin
            && r.account.account_id == account.account_id
    }) {
        return Err(Failure::AccountExists);
    }
    Ok(())
}

fn valid_account(account: &StudyAccountInputV1) -> bool {
    let id = &account.account_id;
    let policy = &account.policy;
    valid_origin(&account.enrolled_origin)
        && !id.is_empty()
        && id.len() <= 254
        && id.trim() == id
        && id.bytes().all(|b| (b' '..=b'~').contains(&b) && b != b'|')
        && policy.max_len <= 64
        && policy.allowed_symbols.len() <= 128
        && policy.forbidden_substrings.len() <= 32
        && policy.forbidden_substrings.iter().all(|s| s.len() <= 64)
        && portable_policy(&policy.clone().into()).is_ok()
}

/// Accept a strict subset of canonical, port-preserving HTTPS origins. The platform host must
/// verify the full origin independently, including the port even when it is the HTTPS default.
/// Enrollment identities are never inferred from the requesting application package.
fn valid_origin(origin: &str) -> bool {
    let Some(authority) = origin.strip_prefix("https://") else {
        return false;
    };
    let host = match authority.split_once(':') {
        Some((host, port)) => {
            let Ok(number) = port.parse::<u16>() else {
                return false;
            };
            if number == 0 || number == 443 || port != number.to_string() {
                return false;
            }
            host
        }
        None => authority,
    };
    if host.len() > 253 || !host.contains('.') {
        return false;
    }
    let mut labels = host.rsplit('.');
    let Some(tld) = labels.next() else {
        return false;
    };
    tld.as_bytes().first().is_some_and(u8::is_ascii_lowercase)
        && std::iter::once(tld).chain(labels).all(|label| {
            !label.is_empty()
                && label.len() <= 63
                && !label.starts_with('-')
                && !label.ends_with('-')
                && label
                    .bytes()
                    .all(|b| b.is_ascii_lowercase() || b.is_ascii_digit() || b == b'-')
        })
}

#[cfg(test)]
mod tests;
