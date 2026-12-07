use std::sync::Mutex;

use super::*;

const ORIGIN: &str = "https://study-fixture.upspa.invalid";
const MASTER: &[u8] = b"fixture master one";
const NEW_MASTER: &[u8] = b"fixture master two";

#[derive(Clone, Copy)]
enum CommitRejection {
    Unavailable,
    Conflict,
}

#[derive(Default)]
struct MemoryStorage {
    snapshot: Mutex<Option<StudySnapshotV1>>,
    reject_commit: Mutex<Option<CommitRejection>>,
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
                if let Some(rejection) = *self.reject_commit.lock().unwrap() {
                    next.payload.zeroize();
                    return match rejection {
                        CommitRejection::Unavailable => StudyStorageReplyV1::Unavailable,
                        CommitRejection::Conflict => StudyStorageReplyV1::Conflict,
                    };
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

    *engine.storage.reject_commit.lock().unwrap() = Some(CommitRejection::Unavailable);
    assert_eq!(
        engine.run(fill(MASTER, prepared.clone(), StudyFormV1::SignUp)),
        Err(Failure::StorageUnavailable)
    );
    *engine.storage.reject_commit.lock().unwrap() = None;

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
fn username_step_returns_only_the_saved_identifier() {
    let mut engine = TestEngine::new(false);
    let (saved, created) = engine.activate("staged@example.invalid");
    let pending = engine.prepare("pending@example.invalid").reference;

    assert!(matches!(
        engine.run(fill(MASTER, saved.clone(), StudyFormV1::UsernameStep)),
        Ok(StudyOutcomeV1::Filled { account_id, value: None }) if account_id == saved.account_id
    ));
    assert_eq!(
        engine.run(fill(MASTER, pending, StudyFormV1::UsernameStep)),
        Err(Failure::InvalidState)
    );
    assert_eq!(
        engine.run(fill(NEW_MASTER, saved.clone(), StudyFormV1::PasswordStep)),
        Err(Failure::WrongMaster)
    );
    let derived = filled(engine.run(fill(MASTER, saved, StudyFormV1::PasswordStep)));
    assert!(derived.bytes == created.bytes);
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

    *engine.storage.reject_commit.lock().unwrap() = Some(CommitRejection::Unavailable);
    assert_eq!(engine.run(rotate()), Err(Failure::StorageUnavailable));
    *engine.storage.reject_commit.lock().unwrap() = None;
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
fn participant_contract_rejects_exact_import_and_refresh() {
    let mut engine = TestEngine::new(false);
    let (saved, original) = engine.activate("saved@example.invalid");
    let storage: Arc<dyn StudyStorageV1> = Arc::new(engine.storage);
    assert_eq!(
        study_execute_v1(Arc::clone(&storage), StudyCommandV1::Status),
        StudyOutcomeV1::Status {
            initialized: true,
            exact_records_enabled: false,
        }
    );
    for command in [
        import_exact("import@example.invalid", b"fixture import"),
        refresh_exact(saved.clone(), b"fixture refresh"),
    ] {
        assert_eq!(
            study_execute_v1(Arc::clone(&storage), command),
            StudyOutcomeV1::Rejected {
                reason: Failure::ExactRecordsDisabled,
            }
        );
    }
    let unchanged = filled(Ok(study_execute_v1(
        storage,
        fill(MASTER, saved, StudyFormV1::SignIn),
    )));
    assert!(unchanged.bytes == original.bytes);
}

#[test]
fn exact_refresh_preserves_the_committed_value_across_restart() {
    const ORIGINAL: &[u8] = " fixture password λ ".as_bytes();
    const REFRESHED: &[u8] = "  replacement β 🐈  ".as_bytes();
    const OTHER: &[u8] = "other fixture account".as_bytes();

    // Exercise sealed records through the internal engine. Participant commands stay disabled.
    let mut engine = TestEngine::new(true);
    assert_eq!(
        engine.run(import_exact("import@example.invalid", ORIGINAL)),
        Ok(StudyOutcomeV1::Updated)
    );
    assert_eq!(
        engine.run(import_exact("other@example.invalid", OTHER)),
        Ok(StudyOutcomeV1::Updated)
    );
    let mut engine = TestEngine {
        storage: engine.storage,
        rng: ChaCha20Rng::seed_from_u64(17),
        exact: true,
    };
    let accounts = engine.accounts(MASTER);
    assert!(accounts[0].important && !accounts[0].pending);
    let current = accounts[0].reference.clone();
    let other = accounts[1].reference.clone();
    let original = filled(engine.run(fill(MASTER, current.clone(), StudyFormV1::PasswordStep)));
    assert!(original.bytes == ORIGINAL);

    *engine.storage.reject_commit.lock().unwrap() = Some(CommitRejection::Conflict);
    assert_eq!(
        engine.run(refresh_exact(current.clone(), REFRESHED)),
        Err(Failure::StorageConflict)
    );
    *engine.storage.reject_commit.lock().unwrap() = None;
    let mut engine = TestEngine {
        storage: engine.storage,
        rng: ChaCha20Rng::seed_from_u64(18),
        exact: true,
    };
    assert!(
        filled(engine.run(fill(MASTER, current.clone(), StudyFormV1::SignIn))).bytes == ORIGINAL
    );
    assert_eq!(
        engine.run(refresh_exact(current.clone(), REFRESHED)),
        Ok(StudyOutcomeV1::Updated)
    );
    assert_eq!(
        engine.run(refresh_exact(current.clone(), b"stale fixture update")),
        Err(Failure::StaleRecord)
    );

    let mut engine = TestEngine {
        storage: engine.storage,
        rng: ChaCha20Rng::seed_from_u64(19),
        exact: true,
    };
    let updated = engine.accounts(MASTER)[0].reference.clone();
    assert_eq!(current.record_id, updated.record_id);
    assert_eq!(current.version + 1, updated.version);
    let refreshed = filled(engine.run(fill(MASTER, updated, StudyFormV1::SignIn)));
    assert!(refreshed.bytes == REFRESHED);
    let unmodified = filled(engine.run(fill(MASTER, other, StudyFormV1::SignIn)));
    assert!(unmodified.bytes == OTHER);
}

#[test]
fn gmail_exact_record_survives_master_rotation_and_restart() {
    const ACCOUNT: &str = "import@example.invalid";
    const GOOGLE_ORIGIN: &str = "https://accounts.google.com";
    const ENTERED: &[u8] = "  imported fixture λ  ".as_bytes();

    let mut engine = TestEngine::new(true);
    let mut account = input(ACCOUNT);
    account.enrolled_origin = GOOGLE_ORIGIN.to_owned();
    assert_eq!(
        engine.run(StudyCommandV1::ImportExact {
            master: secret(MASTER),
            account,
            entered: secret(ENTERED),
        }),
        Ok(StudyOutcomeV1::Updated)
    );
    let reference = engine.accounts(MASTER).pop().unwrap().reference;
    assert_eq!(reference.enrolled_origin, GOOGLE_ORIGIN);
    let fill_google = |master: &[u8], account| StudyCommandV1::Fill {
        master: secret(master),
        requested_origin: GOOGLE_ORIGIN.to_owned(),
        account,
        form: StudyFormV1::SignIn,
    };
    assert_eq!(
        engine.run(fill(MASTER, reference.clone(), StudyFormV1::SignIn)),
        Err(Failure::WrongTarget)
    );
    assert!(filled(engine.run(fill_google(MASTER, reference.clone()))).bytes == ENTERED);

    let rotate = || StudyCommandV1::RotateMaster {
        master: secret(MASTER),
        replacement: secret(NEW_MASTER),
        confirmation: secret(NEW_MASTER),
    };
    *engine.storage.reject_commit.lock().unwrap() = Some(CommitRejection::Unavailable);
    assert_eq!(engine.run(rotate()), Err(Failure::StorageUnavailable));
    assert!(filled(engine.run(fill_google(MASTER, reference.clone()))).bytes == ENTERED);
    *engine.storage.reject_commit.lock().unwrap() = None;
    assert_eq!(engine.run(rotate()), Ok(StudyOutcomeV1::Updated));

    let mut restarted = TestEngine {
        storage: engine.storage,
        rng: ChaCha20Rng::seed_from_u64(23),
        exact: true,
    };
    assert_eq!(
        restarted.run(fill_google(MASTER, reference.clone())),
        Err(Failure::WrongMaster)
    );
    assert!(filled(restarted.run(fill_google(NEW_MASTER, reference))).bytes == ENTERED);
}

#[test]
fn malformed_utf8_cannot_create_or_replace_an_exact_record() {
    const ACCOUNT: &str = "import@example.invalid";
    const ORIGINAL: &[u8] = "fixture password λ".as_bytes();
    const INVALID_UTF8: &[u8] = &[0xED, 0xA0, 0x80]; // Encoded surrogate.
    let mut engine = TestEngine::new(true);
    assert_eq!(
        engine.run(import_exact(ACCOUNT, INVALID_UTF8)),
        Err(Failure::InvalidInput)
    );
    assert!(engine.accounts(MASTER).is_empty());
    assert_eq!(
        engine.run(import_exact(ACCOUNT, ORIGINAL)),
        Ok(StudyOutcomeV1::Updated)
    );
    let reference = engine.accounts(MASTER).pop().unwrap().reference;
    assert_eq!(
        engine.run(refresh_exact(reference.clone(), INVALID_UTF8)),
        Err(Failure::InvalidInput)
    );
    let unchanged = filled(engine.run(fill(MASTER, reference, StudyFormV1::SignIn)));
    assert!(unchanged.bytes == ORIGINAL);
}

fn import_exact(account_id: &str, value: &[u8]) -> StudyCommandV1 {
    StudyCommandV1::ImportExact {
        master: secret(MASTER),
        account: input(account_id),
        entered: secret(value),
    }
}

fn refresh_exact(account: StudyAccountRefV1, value: &[u8]) -> StudyCommandV1 {
    StudyCommandV1::RefreshExact {
        master: secret(MASTER),
        account,
        entered: secret(value),
    }
}
