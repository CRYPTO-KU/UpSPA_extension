use std::sync::Mutex;

use super::*;

const ORIGIN: &str = "https://study-fixture.upspa.invalid";
const MASTER: &[u8] = b"fixture master one";
const NEW_MASTER: &[u8] = b"fixture master two";

#[derive(Default)]
struct MemoryStorage {
    snapshot: Mutex<Option<StudySnapshotV1>>,
    reject_commit: Mutex<bool>,
}

impl StudyStorageV1 for MemoryStorage {
    fn apply(&self, effect: StudyStorageEffectV1) -> StudyStorageReplyV1 {
        let mut stored = self.snapshot.lock().unwrap();
        match effect {
            StudyStorageEffectV1::Read => StudyStorageReplyV1::Loaded {
                snapshot: stored.as_ref().map(|s| StudySnapshotV1 {
                    revision: s.revision,
                    payload: s.payload.clone(),
                }),
            },
            StudyStorageEffectV1::Commit {
                expected_revision,
                mut next,
            } => {
                if *self.reject_commit.lock().unwrap() {
                    next.payload.zeroize();
                    return StudyStorageReplyV1::Unavailable;
                }
                if stored.as_ref().map(|s| s.revision) != expected_revision {
                    next.payload.zeroize();
                    return StudyStorageReplyV1::Conflict;
                }
                if let Some(mut previous) = stored.replace(next) {
                    previous.payload.zeroize();
                }
                StudyStorageReplyV1::Committed
            }
        }
    }
}

impl Drop for MemoryStorage {
    fn drop(&mut self) {
        if let Some(snapshot) = self.snapshot.get_mut().unwrap() {
            snapshot.payload.zeroize();
        }
    }
}

struct TestEngine {
    storage: MemoryStorage,
    rng: ChaCha20Rng,
    exact: bool,
}

impl TestEngine {
    fn new(exact: bool) -> Self {
        let mut engine = Self {
            storage: MemoryStorage::default(),
            rng: ChaCha20Rng::seed_from_u64(42),
            exact,
        };
        assert_eq!(
            engine.run(StudyCommandV1::Setup {
                master: secret(MASTER),
                confirmation: secret(MASTER)
            }),
            Ok(StudyOutcomeV1::Updated)
        );
        engine
    }

    fn run(&mut self, command: StudyCommandV1) -> Result<StudyOutcomeV1, Failure> {
        execute(
            &self.storage,
            &Zeroizing::new(command),
            self.exact,
            &mut self.rng,
        )
    }

    fn accounts(&mut self, master: &[u8]) -> Vec<StudyAccountV1> {
        let Ok(StudyOutcomeV1::Accounts { accounts }) = self.run(StudyCommandV1::ListAccounts {
            master: secret(master),
        }) else {
            panic!("vault did not open");
        };
        accounts
    }

    fn prepare(&mut self, id: &str) -> StudyAccountV1 {
        assert_eq!(
            self.run(StudyCommandV1::PrepareSignup {
                master: secret(MASTER),
                account: input(id)
            }),
            Ok(StudyOutcomeV1::Updated)
        );
        self.accounts(MASTER)
            .into_iter()
            .find(|a| a.reference.account_id == id)
            .unwrap()
    }

    fn confirm(&mut self, reference: StudyAccountRefV1) -> Result<StudyOutcomeV1, Failure> {
        self.run(StudyCommandV1::ConfirmSignup {
            master: secret(MASTER),
            account: reference,
        })
    }

    fn activate(&mut self, id: &str) -> (StudyAccountRefV1, Zeroizing<SecretBytes>) {
        let prepared = self.prepare(id).reference;
        let value = filled(self.run(fill(MASTER, prepared, StudyFormV1::SignUp)));
        let offered = self
            .accounts(MASTER)
            .into_iter()
            .find(|a| a.reference.account_id == id)
            .unwrap();
        assert!(offered.confirmable);
        assert_eq!(self.confirm(offered.reference), Ok(StudyOutcomeV1::Updated));
        let saved = self
            .accounts(MASTER)
            .into_iter()
            .find(|a| a.reference.account_id == id)
            .unwrap();
        (saved.reference, value)
    }
}

fn secret(input: &[u8]) -> SecretBytes {
    SecretBytes::new(input.to_vec())
}

pub(super) fn input(id: &str) -> StudyAccountInputV1 {
    StudyAccountInputV1 {
        enrolled_origin: ORIGIN.to_owned(),
        account_id: id.to_owned(),
        important: true,
        policy: NormalizedPasswordPolicy {
            min_len: 20,
            max_len: 32,
            require_upper: true,
            require_lower: true,
            require_digit: true,
            require_symbol: true,
            allowed_symbols: "!@#$%^&*".to_owned(),
            forbid_whitespace: true,
            forbidden_substrings: vec![],
        },
    }
}

fn fill(master: &[u8], account: StudyAccountRefV1, form: StudyFormV1) -> StudyCommandV1 {
    StudyCommandV1::Fill {
        master: secret(master),
        requested_origin: ORIGIN.to_owned(),
        account,
        form,
    }
}

fn filled(result: Result<StudyOutcomeV1, Failure>) -> Zeroizing<SecretBytes> {
    let Ok(StudyOutcomeV1::Filled {
        value: Some(value), ..
    }) = result
    else {
        panic!("expected a filled value");
    };
    Zeroizing::new(value)
}

#[test]
fn signup_commit_is_required_and_pending_survives_engine_restart() {
    let mut engine = TestEngine::new(false);
    let account = engine.prepare("one@example.invalid");
    assert!(account.pending && !account.confirmable);
    let prepared = account.reference;
    assert_eq!(engine.confirm(prepared.clone()), Err(Failure::InvalidState));
    assert_eq!(
        engine.run(fill(MASTER, prepared.clone(), StudyFormV1::SignIn)),
        Err(Failure::InvalidState)
    );

    *engine.storage.reject_commit.lock().unwrap() = true;
    assert_eq!(
        engine.run(fill(MASTER, prepared.clone(), StudyFormV1::SignUp)),
        Err(Failure::StorageUnavailable)
    );
    *engine.storage.reject_commit.lock().unwrap() = false;

    // Discard all volatile engine state. Only the durable provider port is reused.
    let mut engine = TestEngine {
        storage: engine.storage,
        rng: ChaCha20Rng::seed_from_u64(7),
        exact: false,
    };
    assert_eq!(
        engine.run(fill(NEW_MASTER, prepared.clone(), StudyFormV1::SignUp)),
        Err(Failure::WrongMaster)
    );
    let before = filled(engine.run(fill(MASTER, prepared.clone(), StudyFormV1::SignUp)));
    let offered = engine.accounts(MASTER).pop().unwrap();
    assert!(offered.pending && offered.confirmable);
    assert_eq!(engine.confirm(prepared), Err(Failure::StaleRecord));

    let mut engine = TestEngine {
        storage: engine.storage,
        rng: ChaCha20Rng::seed_from_u64(8),
        exact: false,
    };
    let resumed = filled(engine.run(fill(MASTER, offered.reference.clone(), StudyFormV1::SignUp)));
    assert!(resumed.bytes == before.bytes);
    assert_eq!(
        engine.confirm(offered.reference.clone()),
        Ok(StudyOutcomeV1::Updated)
    );
    assert_eq!(engine.confirm(offered.reference), Err(Failure::StaleRecord));
    let saved = engine.accounts(MASTER).pop().unwrap();
    assert!(!saved.pending && !saved.confirmable);
    let after = filled(engine.run(fill(MASTER, saved.reference, StudyFormV1::SignIn)));
    assert!(after.bytes == before.bytes);
}

#[test]
fn verified_destination_and_record_version_gate_every_fill() {
    let mut engine = TestEngine::new(false);
    let (saved, first) = engine.activate("one@example.invalid");
    let (second, second_value) = engine.activate("two@example.invalid");
    assert!(first.bytes != second_value.bytes);

    let command = StudyCommandV1::Fill {
        master: secret(MASTER),
        requested_origin: format!("{ORIGIN}:8443"),
        account: saved.clone(),
        form: StudyFormV1::SignIn,
    };
    assert_eq!(engine.run(command), Err(Failure::WrongTarget));
    let mut stale = saved.clone();
    stale.record_id = second.record_id;
    assert_eq!(
        engine.run(fill(MASTER, stale, StudyFormV1::SignIn)),
        Err(Failure::StaleRecord)
    );
    let control = filled(engine.run(fill(MASTER, saved, StudyFormV1::SignIn)));
    assert!(control.bytes == first.bytes);
}

#[test]
fn account_binding_rejects_swapped_provider_ciphertexts() {
    let mut engine = TestEngine::new(false);
    let (first, original) = engine.activate("one@example.invalid");
    engine.activate("two@example.invalid");
    let control = filled(engine.run(fill(MASTER, first.clone(), StudyFormV1::SignIn)));
    assert!(control.bytes == original.bytes);

    // Fault injection into a disposable in-memory snapshot. Keep both selectors and every
    // catalog field valid while substituting the second generated ciphertext for the first.
    {
        let mut stored = engine.storage.snapshot.lock().unwrap();
        let snapshot = stored.as_mut().unwrap();
        let mut json: serde_json::Value = serde_json::from_slice(&snapshot.payload.bytes).unwrap();
        let second = json["records"][1]["credential"]["Generated"]["ciphertext"].clone();
        json["records"][0]["credential"]["Generated"]["ciphertext"] = second;
        snapshot.payload.zeroize();
        snapshot.payload = secret(&serde_json::to_vec(&json).unwrap());
    }

    assert_eq!(
        engine.run(fill(MASTER, first, StudyFormV1::SignIn)),
        Err(Failure::InvalidState)
    );
}

#[test]
fn master_rotation_commits_all_or_nothing_and_keeps_account_values() {
    let mut engine = TestEngine::new(false);
    let (saved, before) = engine.activate("one@example.invalid");
    let rotate = || StudyCommandV1::RotateMaster {
        master: secret(MASTER),
        replacement: secret(NEW_MASTER),
        confirmation: secret(NEW_MASTER),
    };

    *engine.storage.reject_commit.lock().unwrap() = true;
    assert_eq!(engine.run(rotate()), Err(Failure::StorageUnavailable));
    *engine.storage.reject_commit.lock().unwrap() = false;
    assert_eq!(
        engine.run(fill(NEW_MASTER, saved.clone(), StudyFormV1::SignIn)),
        Err(Failure::WrongMaster)
    );
    let old = filled(engine.run(fill(MASTER, saved.clone(), StudyFormV1::SignIn)));
    assert!(old.bytes == before.bytes);

    assert_eq!(engine.run(rotate()), Ok(StudyOutcomeV1::Updated));
    assert_eq!(engine.run(rotate()), Err(Failure::WrongMaster));
    let mut engine = TestEngine {
        storage: engine.storage,
        rng: ChaCha20Rng::seed_from_u64(8),
        exact: false,
    };
    let after = filled(engine.run(fill(NEW_MASTER, saved, StudyFormV1::SignIn)));
    assert!(after.bytes == before.bytes);
}

#[test]
fn exact_records_require_review_and_preserve_entered_bytes_when_exercised() {
    const ORIGINAL: &[u8] = " fixture password λ ".as_bytes();
    const REFRESHED: &[u8] = "  replacement β  ".as_bytes();
    let import = || StudyCommandV1::ImportExact {
        master: secret(MASTER),
        account: input("import@example.invalid"),
        entered: secret(ORIGINAL),
    };
    let mut engine = TestEngine::new(false);
    assert_eq!(engine.run(import()), Err(Failure::ExactRecordsDisabled));
    assert!(engine.accounts(MASTER).is_empty());

    // Internal conformance exercise, independent of the always-disabled participant build.
    let mut engine = TestEngine::new(true);
    assert_eq!(engine.run(import()), Ok(StudyOutcomeV1::Updated));
    let mut engine = TestEngine {
        storage: engine.storage,
        rng: ChaCha20Rng::seed_from_u64(17),
        exact: true,
    };
    let account = engine.accounts(MASTER).pop().unwrap();
    assert!(account.important && !account.pending);
    let current = account.reference;
    let original = filled(engine.run(fill(MASTER, current.clone(), StudyFormV1::PasswordStep)));
    assert!(original.bytes == ORIGINAL);

    let refresh = || StudyCommandV1::RefreshExact {
        master: secret(MASTER),
        account: current.clone(),
        entered: secret(REFRESHED),
    };
    assert_eq!(engine.run(refresh()), Ok(StudyOutcomeV1::Updated));
    assert_eq!(engine.run(refresh()), Err(Failure::StaleRecord));

    let mut engine = TestEngine {
        storage: engine.storage,
        rng: ChaCha20Rng::seed_from_u64(18),
        exact: true,
    };
    let updated = engine.accounts(MASTER).pop().unwrap().reference;
    assert_eq!(current.record_id, updated.record_id);
    assert!(current.version < updated.version);
    let refreshed = filled(engine.run(fill(MASTER, updated, StudyFormV1::SignIn)));
    assert!(refreshed.bytes == REFRESHED);
}
