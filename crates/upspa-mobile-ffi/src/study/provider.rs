//! Provider snapshot and cryptographic validation for the single-device study.

use std::collections::HashSet;

use rand_core::{CryptoRng, RngCore};
use serde::{Deserialize, Serialize};
use upspa_core::{
    aead::{xchacha_decrypt_detached, xchacha_encrypt_detached},
    protocol::{
        authenticate::{client_auth_finish, client_auth_prepare},
        decrypt_cid,
        password_update::{
            client_password_update, PasswordUpdateSpMessage, PWD_UPDATE_SIG_MSG_LEN,
        },
        register::client_register,
        setup::client_setup,
        CipherId, CipherSp,
    },
    sign::verify_detached,
    toprf::{scalar_from_canonical_bytes, toprf_server_eval, ToprfClient, ToprfPartial},
    types::{b64_encode, CtBlob},
};
use zeroize::{Zeroize, ZeroizeOnDrop, Zeroizing};

use super::{
    valid_account, StudyAccountInputV1, StudyAccountRefV1, StudyAccountV1,
    StudyFailureV1 as Failure, StudySnapshotV1, MAX_ACCOUNTS, MAX_SNAPSHOT_BYTES,
};
use crate::{encode_password, SecretBytes};

const SCHEMA: u32 = 1;
const PROVIDER_ID: u32 = 1;
const ENCODER_COUNTER: u32 = 0;
const EXACT_SCHEMA: u32 = 1;
const MAX_EXACT_BYTES: usize = 1024;
const BOX_ENROLLED_ORIGIN: &str = "https://account.box.com";
const ZOOM_ENROLLED_ORIGIN: &str = "https://zoom.us";
const CONSTRAINED_SIGNUP_ATTEMPTS: usize = 16;
type ExactCipher = CtBlob<{ MAX_EXACT_BYTES + 2 }>;

#[derive(Serialize, Deserialize, ZeroizeOnDrop)]
#[serde(transparent)]
struct ProviderShare([u8; 32]);

#[derive(Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub(super) struct Profile {
    schema: u32,
    pub revision: u64,
    pub uid: [u8; 16],
    signing_public: [u8; 32],
    cid: CipherId,
    share: ProviderShare,
    pub records: Vec<Record>,
}

pub(super) struct Unlocked {
    state_key: Zeroizing<[u8; 32]>,
    rsp: Zeroizing<[u8; 32]>,
    pub k0: Zeroizing<[u8; 32]>,
}

#[derive(Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub(super) enum Stage {
    Prepared,
    Offered,
    Saved,
}

#[derive(Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
enum ProviderCredential {
    Generated {
        suid: [u8; 32],
        ciphertext: CipherSp,
    },
    Exact {
        schema: u32,
        ciphertext: Box<ExactCipher>,
    },
}

#[derive(Serialize, Deserialize)]
#[serde(deny_unknown_fields)]
pub(super) struct Record {
    pub account: StudyAccountInputV1,
    id: [u8; 16],
    version: u64,
    pub stage: Stage,
    credential: ProviderCredential,
    binding: CtBlob<0>,
}

impl Profile {
    pub fn setup(master: &[u8], rng: &mut (impl RngCore + CryptoRng)) -> Self {
        let mut uid = [0; 16];
        rng.fill_bytes(&mut uid);
        let (mut setup, mut payloads) = client_setup(&uid, master, 1, 1, rng);
        let share = ProviderShare(std::mem::take(&mut setup.shares[0].1));
        payloads[0].k_i.zeroize();
        Self {
            schema: SCHEMA,
            revision: 1,
            uid,
            signing_public: setup.sig_pk,
            cid: setup.cid,
            share,
            records: Vec::new(),
        }
    }

    pub fn decode(snapshot: StudySnapshotV1) -> Result<Self, Failure> {
        let payload = Zeroizing::new(snapshot.payload);
        if payload.bytes.len() > MAX_SNAPSHOT_BYTES {
            return Err(Failure::InvalidState);
        }
        let profile: Self =
            serde_json::from_slice(&payload.bytes).map_err(|_| Failure::InvalidState)?;
        if profile.revision != snapshot.revision {
            return Err(Failure::InvalidState);
        }
        profile.validate()?;
        Ok(profile)
    }

    pub fn encode(&self) -> Result<StudySnapshotV1, Failure> {
        self.validate()?;
        let mut bytes = Zeroizing::new(Vec::new());
        serde_json::to_writer(&mut *bytes, self).map_err(|_| Failure::InvalidState)?;
        if bytes.len() > MAX_SNAPSHOT_BYTES {
            return Err(Failure::InvalidState);
        }
        Ok(StudySnapshotV1 {
            revision: self.revision,
            payload: SecretBytes::new(std::mem::take(&mut *bytes)),
        })
    }

    fn validate(&self) -> Result<(), Failure> {
        let mut ids = HashSet::new();
        let mut accounts = HashSet::new();
        if self.schema != SCHEMA
            || self.revision == 0
            || self.records.len() > MAX_ACCOUNTS
            || !valid_share(&self.share.0)
            || self.records.iter().any(|record| {
                !valid_account(&record.account)
                    || record.version == 0
                    || record.version > self.revision
                    || !ids.insert(record.id)
                    || !accounts
                        .insert((&record.account.enrolled_origin, &record.account.account_id))
                    || matches!(&record.credential, ProviderCredential::Exact { schema, .. }
                        if *schema != EXACT_SCHEMA || record.stage != Stage::Saved)
            })
        {
            return Err(Failure::InvalidState);
        }
        Ok(())
    }

    pub fn advance(&mut self) -> Result<(), Failure> {
        self.revision = self.next_revision()?;
        Ok(())
    }

    fn next_revision(&self) -> Result<u64, Failure> {
        self.revision.checked_add(1).ok_or(Failure::InvalidState)
    }

    pub fn unlock(
        &self,
        master: &[u8],
        rng: &mut (impl RngCore + CryptoRng),
    ) -> Result<Unlocked, Failure> {
        self.open(master, &self.cid, &self.share.0, rng)
    }

    fn open(
        &self,
        master: &[u8],
        cid: &CipherId,
        share: &[u8; 32],
        rng: &mut (impl RngCore + CryptoRng),
    ) -> Result<Unlocked, Failure> {
        let (mut client_state, blinded) = ToprfClient::begin(master, rng);
        let result = toprf_server_eval(&blinded, share).and_then(|y| {
            ToprfClient::finish(
                master,
                &client_state,
                &[ToprfPartial { id: PROVIDER_ID, y }],
            )
        });
        client_state.r.zeroize();
        let state_key = Zeroizing::new(result.map_err(|_| Failure::InvalidState)?);
        let mut plaintext =
            decrypt_cid(&self.uid, &state_key, cid).map_err(|_| Failure::WrongMaster)?;
        let unlocked = Unlocked {
            state_key,
            rsp: Zeroizing::new(std::mem::take(&mut plaintext.rsp)),
            k0: Zeroizing::new(std::mem::take(&mut plaintext.k0)),
        };
        plaintext.ssk_bytes.zeroize();
        if plaintext.signing_key.verifying_key().to_bytes() != self.signing_public {
            return Err(Failure::InvalidState);
        }
        Ok(unlocked)
    }

    pub fn find_record(&self, reference: &StudyAccountRefV1) -> Result<usize, Failure> {
        self.records
            .iter()
            .position(|record| {
                record.account.enrolled_origin == reference.enrolled_origin
                    && record.account.account_id == reference.account_id
                    && record.version == reference.version
                    && b64_encode(&record.id) == reference.record_id
            })
            .ok_or(Failure::StaleRecord)
    }

    pub fn prepare_signup(
        &self,
        account: StudyAccountInputV1,
        unlocked: &Unlocked,
        rng: &mut (impl RngCore + CryptoRng),
    ) -> Result<Record, Failure> {
        let rules = SignupPasswordRules::for_account(&account)?;
        let attempts = rules.attempts();
        let server_id = login_server_id(&account);
        for _ in 0..attempts {
            let mut prepared = client_register(
                &self.uid,
                &server_id,
                &unlocked.state_key,
                &self.cid,
                1,
                rng,
            )
            .map_err(|_| Failure::InvalidState)?;
            let vinfo = Zeroizing::new(std::mem::take(&mut prepared.to_ls.vinfo));
            // Select acceptable registration randomness before creating a pending record. The
            // saved policy, counter and canonical encoder also derive the password on sign-in.
            let value = Zeroizing::new(encode(&account, &vinfo)?);
            if !rules.accepts(&value.bytes) {
                continue;
            }
            let payload = prepared.per_sp.pop().ok_or(Failure::InvalidState)?;
            if payload.sp_id != PROVIDER_ID {
                return Err(Failure::InvalidState);
            }
            return Record::new(
                account,
                Stage::Prepared,
                ProviderCredential::Generated {
                    suid: payload.suid,
                    ciphertext: payload.cj,
                },
                self.uid,
                &unlocked.k0,
                rng,
            );
        }
        Err(Failure::EncodingFailed)
    }

    pub fn credential(
        &self,
        record: &Record,
        unlocked: &Unlocked,
        exact_enabled: bool,
    ) -> Result<SecretBytes, Failure> {
        match &record.credential {
            ProviderCredential::Generated { suid, ciphertext } => {
                let lsj = login_server_id(&record.account);
                let mut query =
                    client_auth_prepare(&self.uid, &lsj, &unlocked.state_key, &self.cid, 1)
                        .map_err(|_| Failure::InvalidState)?;
                let k0 = Zeroizing::new(std::mem::take(&mut query.k0));
                if query.per_sp.as_slice() != [(PROVIDER_ID, *suid)] {
                    return Err(Failure::InvalidState);
                }
                let mut result =
                    client_auth_finish(&self.uid, &lsj, &k0, std::slice::from_ref(ciphertext))
                        .map_err(|_| Failure::InvalidState)?;
                let vinfo = Zeroizing::new(std::mem::take(&mut result.vinfo_prime));
                if result.best_ctr != 0 {
                    return Err(Failure::InvalidState);
                }
                let mut value = Zeroizing::new(encode(&record.account, &vinfo)?);
                if record.stage != Stage::Saved
                    && !SignupPasswordRules::for_account(&record.account)?.accepts(&value.bytes)
                {
                    return Err(Failure::EncodingFailed);
                }
                Ok(SecretBytes::new(std::mem::take(&mut value.bytes)))
            }
            ProviderCredential::Exact { schema, ciphertext } => {
                if !exact_enabled {
                    return Err(Failure::ExactRecordsDisabled);
                }
                if *schema != EXACT_SCHEMA {
                    return Err(Failure::InvalidState);
                }
                record.open_exact(self.uid, &unlocked.k0, ciphertext)
            }
        }
    }

    pub fn rotate(
        &mut self,
        unlocked: &Unlocked,
        replacement: &[u8],
        rng: &mut (impl RngCore + CryptoRng),
    ) -> Result<(), Failure> {
        for record in &self.records {
            record.verify(self.uid, &unlocked.k0)?;
        }
        // The signed timestamp field is a monotonic logical transaction revision for this
        // in-process provider, which has no remote clock or independently submitted messages.
        let revision = self.next_revision()?;
        let mut prepared = client_password_update(
            &self.uid,
            &unlocked.state_key,
            &self.cid,
            1,
            1,
            replacement,
            revision,
            rng,
        )
        .map_err(|_| Failure::InvalidState)?;
        let mut message = prepared.per_sp.pop().ok_or(Failure::InvalidState)?;
        let verification = self.verify_rotation(&prepared.cid_new, &message);
        let next_share = ProviderShare(std::mem::take(&mut message.k_i_new));
        verification?;
        let next = self.open(replacement, &prepared.cid_new, &next_share.0, rng)?;
        if *next.rsp != *unlocked.rsp || *next.k0 != *unlocked.k0 {
            return Err(Failure::InvalidState);
        }
        self.cid = prepared.cid_new;
        self.share = next_share;
        Ok(())
    }

    fn verify_rotation(
        &self,
        next_cid: &CipherId,
        message: &PasswordUpdateSpMessage,
    ) -> Result<(), Failure> {
        if next_cid != &message.cid_new
            || next_cid == &self.cid
            || message.sp_id != PROVIDER_ID
            || message.uid_b64 != b64_encode(&self.uid)
            || message.timestamp != self.next_revision()?
            || !valid_share(&message.k_i_new)
        {
            return Err(Failure::InvalidState);
        }
        let mut signed = Zeroizing::new(Vec::with_capacity(PWD_UPDATE_SIG_MSG_LEN));
        signed.extend_from_slice(&next_cid.nonce);
        signed.extend_from_slice(&next_cid.ct);
        signed.extend_from_slice(&next_cid.tag);
        signed.extend_from_slice(&message.k_i_new);
        signed.extend_from_slice(&message.timestamp.to_le_bytes());
        signed.extend_from_slice(&message.sp_id.to_le_bytes());
        verify_detached(&self.signing_public, &signed, &message.sig)
            .map_err(|_| Failure::InvalidState)
    }
}

fn valid_share(bytes: &[u8; 32]) -> bool {
    *bytes != [0; 32] && scalar_from_canonical_bytes(bytes).is_ok()
}

fn login_server_id(account: &StudyAccountInputV1) -> Vec<u8> {
    format!("{}|{}", account.enrolled_origin, account.account_id).into_bytes()
}

enum SignupPasswordRules<'a> {
    Canonical,
    Box { local_part: &'a [u8] },
    Zoom,
}

impl<'a> SignupPasswordRules<'a> {
    fn for_account(account: &'a StudyAccountInputV1) -> Result<Self, Failure> {
        match account.enrolled_origin.as_str() {
            BOX_ENROLLED_ORIGIN => account
                .account_id
                .split_once('@')
                .filter(|(local, domain)| {
                    !local.is_empty() && !domain.is_empty() && !domain.contains('@')
                })
                .map(|(local, _)| Self::Box {
                    local_part: local.as_bytes(),
                })
                .ok_or(Failure::InvalidInput),
            ZOOM_ENROLLED_ORIGIN => Ok(Self::Zoom),
            _ => Ok(Self::Canonical),
        }
    }

    fn attempts(&self) -> usize {
        match self {
            Self::Canonical => 1,
            Self::Box { .. } | Self::Zoom => CONSTRAINED_SIGNUP_ATTEMPTS,
        }
    }

    fn accepts(&self, value: &[u8]) -> bool {
        match self {
            Self::Canonical => true,
            Self::Box { local_part } => box_signup_password_matches(value, local_part),
            Self::Zoom => zoom_signup_password_matches(value),
        }
    }
}

fn box_signup_password_matches(value: &[u8], local_part: &[u8]) -> bool {
    !local_part.is_empty()
        && value.len() >= 8
        && value
            .iter()
            .filter(|byte| byte.is_ascii_digit())
            .take(2)
            .count()
            == 2
        && !value
            .iter()
            .any(|byte| byte.is_ascii_whitespace() || b"/<>".contains(byte))
        && !value
            .windows(local_part.len())
            .any(|part| part.eq_ignore_ascii_case(local_part))
}

fn zoom_signup_password_matches(value: &[u8]) -> bool {
    // Four is the strictest enabled consecutive-character setting in Zoom's Accounts API.
    const RUN_LENGTH: usize = 4;
    const KEYBOARD_ROWS: &[&[u8]] = &[
        b"qwertyuiop",
        b"asdfghjkl",
        b"zxcvbnm",
        b"!@#$%^&*()",
        b"01234567890",
    ];

    value.is_ascii()
        && (8..=99).contains(&value.len())
        && !value.iter().any(u8::is_ascii_whitespace)
        && value.iter().any(u8::is_ascii_uppercase)
        && value.iter().any(u8::is_ascii_lowercase)
        && value.iter().any(u8::is_ascii_digit)
        && !value.windows(RUN_LENGTH).any(|run| {
            let difference = |pair: &[u8]| {
                i16::from(pair[1].to_ascii_lowercase()) - i16::from(pair[0].to_ascii_lowercase())
            };
            let first = difference(&run[..2]);
            ((-1..=1).contains(&first)
                && run.windows(2).skip(1).all(|pair| difference(pair) == first))
                || KEYBOARD_ROWS.iter().any(|row| {
                    row.windows(RUN_LENGTH)
                        .any(|keys| keys.eq_ignore_ascii_case(run))
                })
        })
}

fn encode(account: &StudyAccountInputV1, vinfo: &[u8; 32]) -> Result<SecretBytes, Failure> {
    // The maintained WASM facade sends URL-safe unpadded base64 to the browser encoder.
    encode_password(
        SecretBytes::new(b64_encode(vinfo).into_bytes()),
        account.policy.clone(),
        account.account_id.clone(),
        ENCODER_COUNTER,
    )
    .map_err(|_| Failure::EncodingFailed)
}

impl Record {
    fn new(
        account: StudyAccountInputV1,
        stage: Stage,
        credential: ProviderCredential,
        uid: [u8; 16],
        k0: &[u8; 32],
        rng: &mut impl RngCore,
    ) -> Result<Self, Failure> {
        let mut id = [0; 16];
        rng.fill_bytes(&mut id);
        let mut record = Self {
            account,
            id,
            version: 1,
            stage,
            credential,
            binding: CtBlob {
                nonce: [0; 24],
                ct: [],
                tag: [0; 16],
            },
        };
        record.bind(uid, k0, rng)?;
        Ok(record)
    }

    pub fn view(&self) -> StudyAccountV1 {
        StudyAccountV1 {
            reference: StudyAccountRefV1 {
                enrolled_origin: self.account.enrolled_origin.clone(),
                account_id: self.account.account_id.clone(),
                record_id: b64_encode(&self.id),
                version: self.version,
            },
            important: self.account.important,
            policy: self.account.policy.clone(),
            pending: self.stage != Stage::Saved,
            confirmable: self.stage == Stage::Offered,
        }
    }

    pub fn transition(
        &mut self,
        stage: Stage,
        uid: [u8; 16],
        k0: &[u8; 32],
        rng: &mut impl RngCore,
    ) -> Result<(), Failure> {
        self.stage = stage;
        self.advance()?;
        self.bind(uid, k0, rng)
    }

    fn advance(&mut self) -> Result<(), Failure> {
        self.version = self.version.checked_add(1).ok_or(Failure::InvalidState)?;
        Ok(())
    }

    fn binding_aad(&self, uid: [u8; 16]) -> Result<Vec<u8>, Failure> {
        // Core profile-v1 Cj AAD contains the UID, not the account identity. This local
        // authenticator additionally binds each Cj and provider selector to its catalog entry.
        serde_json::to_vec(&(
            "upspa-study-record-binding-v1",
            uid,
            self.id,
            self.version,
            self.stage,
            &self.account,
            &self.credential,
        ))
        .map_err(|_| Failure::InvalidState)
    }

    fn bind(
        &mut self,
        uid: [u8; 16],
        k0: &[u8; 32],
        rng: &mut impl RngCore,
    ) -> Result<(), Failure> {
        self.binding = xchacha_encrypt_detached(k0, &self.binding_aad(uid)?, &[], rng);
        Ok(())
    }

    pub fn verify(&self, uid: [u8; 16], k0: &[u8; 32]) -> Result<(), Failure> {
        xchacha_decrypt_detached(k0, &self.binding_aad(uid)?, &self.binding)
            .map(|_| ())
            .map_err(|_| Failure::InvalidState)
    }

    fn exact_aad(&self, uid: [u8; 16]) -> Result<Vec<u8>, Failure> {
        serde_json::to_vec(&(
            "upspa-study-exact-record",
            EXACT_SCHEMA,
            uid,
            self.id,
            self.version,
            &self.account.enrolled_origin,
            &self.account.account_id,
        ))
        .map_err(|_| Failure::InvalidState)
    }

    pub fn import_exact(
        account: StudyAccountInputV1,
        uid: [u8; 16],
        k0: &[u8; 32],
        value: &[u8],
        rng: &mut impl RngCore,
    ) -> Result<Self, Failure> {
        let mut id = [0; 16];
        rng.fill_bytes(&mut id);
        let mut record = Self {
            account,
            id,
            version: 1,
            stage: Stage::Saved,
            credential: ProviderCredential::Exact {
                schema: EXACT_SCHEMA,
                ciphertext: Box::new(CtBlob {
                    nonce: [0; 24],
                    ct: [0; MAX_EXACT_BYTES + 2],
                    tag: [0; 16],
                }),
            },
            binding: CtBlob {
                nonce: [0; 24],
                ct: [],
                tag: [0; 16],
            },
        };
        record.set_exact(uid, k0, value, rng)?;
        Ok(record)
    }

    pub fn refresh_exact(
        &mut self,
        uid: [u8; 16],
        k0: &[u8; 32],
        value: &[u8],
        rng: &mut impl RngCore,
    ) -> Result<(), Failure> {
        self.advance()?;
        self.set_exact(uid, k0, value, rng)
    }

    fn set_exact(
        &mut self,
        uid: [u8; 16],
        k0: &[u8; 32],
        value: &[u8],
        rng: &mut impl RngCore,
    ) -> Result<(), Failure> {
        if !valid_exact(value) {
            return Err(Failure::InvalidInput);
        }
        let mut plaintext = Zeroizing::new([0u8; MAX_EXACT_BYTES + 2]);
        plaintext[..2].copy_from_slice(&(value.len() as u16).to_le_bytes());
        plaintext[2..2 + value.len()].copy_from_slice(value);
        let ciphertext = xchacha_encrypt_detached(k0, &self.exact_aad(uid)?, &plaintext, rng);
        self.credential = ProviderCredential::Exact {
            schema: EXACT_SCHEMA,
            ciphertext: Box::new(ciphertext),
        };
        self.bind(uid, k0, rng)
    }

    fn open_exact(
        &self,
        uid: [u8; 16],
        k0: &[u8; 32],
        ciphertext: &ExactCipher,
    ) -> Result<SecretBytes, Failure> {
        let plaintext = Zeroizing::new(
            xchacha_decrypt_detached(k0, &self.exact_aad(uid)?, ciphertext)
                .map_err(|_| Failure::InvalidState)?,
        );
        let length = u16::from_le_bytes([plaintext[0], plaintext[1]]) as usize;
        let value = plaintext.get(2..2 + length).ok_or(Failure::InvalidState)?;
        if !valid_exact(value) || plaintext[2 + length..].iter().any(|byte| *byte != 0) {
            return Err(Failure::InvalidState);
        }
        Ok(SecretBytes::new(value.to_vec()))
    }
}

fn valid_exact(value: &[u8]) -> bool {
    !value.is_empty() && value.len() <= MAX_EXACT_BYTES && std::str::from_utf8(value).is_ok()
}

#[cfg(test)]
mod tests {
    use super::*;
    use rand_chacha::ChaCha20Rng;
    use rand_core::SeedableRng;

    #[test]
    fn box_signup_password_checks_objective_publisher_requirements() {
        let local_part = b"sample";
        assert!(box_signup_password_matches(b"LongQA12fixture", local_part));
        for rejected in [
            b"LongQA1fixture".as_slice(),
            b"LongSAMPLE12fixture",
            b"LongQA12 fixture",
            b"LongQA12/fixture",
            b"LongQA12<fixture",
            b"LongQA12>fixture",
            b"AB12cd",
        ] {
            assert!(!box_signup_password_matches(rejected, local_part));
        }
    }

    #[test]
    fn zoom_signup_applies_basic_requirements_and_blocks_four_character_runs() {
        assert!(zoom_signup_password_matches(b"LoNgQA12fixture"));
        for rejected in [
            b"Lq7qP2f".as_slice(),
            b"longqa12fixture",
            b"LONGQA12FIXTURE",
            b"LoNgQAfixture",
            b"LoNgQA12 fixture",
            b"LoNgQA12\tfixture",
            b"LoNgQAaAaA12fixture",
            b"LoNgQAaBcD12fixture",
            b"LoNgQAdCbA12fixture",
            b"LoNgQA2345fixture",
            b"LoNgQAQwEr12fixture",
        ] {
            assert!(!zoom_signup_password_matches(rejected));
        }
    }

    #[test]
    fn zoom_signup_rules_apply_only_to_the_exact_enrolled_origin() {
        let mut account = super::super::tests::input("sample@example.invalid");
        account.enrolled_origin = ZOOM_ENROLLED_ORIGIN.to_owned();
        let candidate = b"LoNgQAQwEr12fixture";
        let zoom_rules = SignupPasswordRules::for_account(&account).unwrap();
        assert_eq!(zoom_rules.attempts(), CONSTRAINED_SIGNUP_ATTEMPTS);
        assert!(!zoom_rules.accepts(candidate));
        account.enrolled_origin = "https://example.invalid".to_owned();
        let unrelated = SignupPasswordRules::for_account(&account).unwrap();
        assert_eq!(unrelated.attempts(), 1);
        assert!(unrelated.accepts(candidate));
    }

    #[test]
    fn box_signup_retries_registration_randomness_without_changing_derivation() {
        let master = b"fixture master";
        let mut setup_rng = ChaCha20Rng::seed_from_u64(40);
        let profile = Profile::setup(master, &mut setup_rng);
        let unlocked = profile.unlock(master, &mut setup_rng).unwrap();
        let mut account = super::super::tests::input("sample@example.invalid");
        account.enrolled_origin = BOX_ENROLLED_ORIGIN.to_owned();
        account.policy.min_len = 8;
        account.policy.max_len = 8;
        account.policy.require_symbol = false;

        // Find a repeatable RNG state whose first canonical candidate has only one digit.
        let mut rng = (0..32)
            .map(ChaCha20Rng::seed_from_u64)
            .find(|candidate_rng| {
                let mut prepared = client_register(
                    &profile.uid,
                    &login_server_id(&account),
                    &unlocked.state_key,
                    &profile.cid,
                    1,
                    &mut candidate_rng.clone(),
                )
                .unwrap();
                let vinfo = Zeroizing::new(std::mem::take(&mut prepared.to_ls.vinfo));
                let value = Zeroizing::new(encode(&account, &vinfo).unwrap());
                value
                    .bytes
                    .iter()
                    .filter(|byte| byte.is_ascii_digit())
                    .count()
                    == 1
            })
            .expect("a deterministic rejected first candidate");
        let mut record = profile
            .prepare_signup(account, &unlocked, &mut rng)
            .unwrap();
        let signup = Zeroizing::new(profile.credential(&record, &unlocked, false).unwrap());
        assert!(
            signup
                .bytes
                .iter()
                .filter(|byte| byte.is_ascii_digit())
                .count()
                >= 2
        );
        record
            .transition(Stage::Offered, profile.uid, &unlocked.k0, &mut rng)
            .unwrap();
        record
            .transition(Stage::Saved, profile.uid, &unlocked.k0, &mut rng)
            .unwrap();
        let sign_in = Zeroizing::new(profile.credential(&record, &unlocked, false).unwrap());
        assert!(sign_in.bytes == signup.bytes);
    }

    #[test]
    fn generation_uses_the_same_protocol_bytes_as_the_browser_encoder() {
        let vinfo = std::array::from_fn(|index| index as u8);
        let account = super::super::tests::input("one@example.invalid");
        let value = Zeroizing::new(encode(&account, &vinfo).expect("encode fixture"));
        // Canonical TypeScript encoder, using Base64URL(vinfo), default policy and counter 0.
        assert!(value.bytes == b"xpwS%OAQBVMCO^ibZgI09kvFbC@*s#Cd");
    }

    #[test]
    fn exact_ciphertext_authenticates_the_account_id_and_record_version() {
        let mut rng = ChaCha20Rng::seed_from_u64(20);
        let profile = Profile::setup(b"fixture master", &mut rng);
        let unlocked = profile.unlock(b"fixture master", &mut rng).unwrap();
        let account = super::super::tests::input("one@example.invalid");
        let value = " exact fixture λ ".as_bytes();
        let mut record =
            Record::import_exact(account.clone(), profile.uid, &unlocked.k0, value, &mut rng)
                .unwrap();
        let ProviderCredential::Exact { ciphertext, .. } = &record.credential else {
            panic!("expected an exact record");
        };
        let ciphertext = ciphertext.clone();
        let opened = Zeroizing::new(
            record
                .open_exact(profile.uid, &unlocked.k0, &ciphertext)
                .unwrap(),
        );
        assert!(opened.bytes == value);

        // Exercise the inner AEAD independently of the enclosing record authenticator.
        record.account.account_id = "two@example.invalid".to_owned();
        assert_eq!(
            record.open_exact(profile.uid, &unlocked.k0, &ciphertext),
            Err(Failure::InvalidState)
        );
        record.account = account;
        record.version += 1;
        assert_eq!(
            record.open_exact(profile.uid, &unlocked.k0, &ciphertext),
            Err(Failure::InvalidState)
        );
    }

    #[test]
    fn provider_checks_the_signature_and_logical_revision_before_rotation() {
        let mut rng = ChaCha20Rng::seed_from_u64(19);
        let master = b"fixture master";
        let profile = Profile::setup(master, &mut rng);
        let unlocked = profile.unlock(master, &mut rng).expect("unlock fixture");
        let mut update = client_password_update(
            &profile.uid,
            &unlocked.state_key,
            &profile.cid,
            1,
            1,
            b"new fixture master",
            profile.next_revision().unwrap(),
            &mut rng,
        )
        .unwrap();
        let mut message = update.per_sp.pop().unwrap();
        let verified = profile.verify_rotation(&update.cid_new, &message);
        let original_signature = message.sig;
        message.sig[0] ^= 1;
        let rejected_signature = profile.verify_rotation(&update.cid_new, &message);
        message.sig = original_signature;
        message.timestamp = profile.revision;
        let rejected_revision = profile.verify_rotation(&update.cid_new, &message);
        message.k_i_new.zeroize();
        assert_eq!(verified, Ok(()));
        assert_eq!(rejected_signature, Err(Failure::InvalidState));
        assert_eq!(rejected_revision, Err(Failure::InvalidState));
    }
}
