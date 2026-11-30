# UpSPA Android study facilitator guide

Use a dedicated Android phone and disposable test accounts. The study app provisions one local
storage provider, so the fixture runs without UpSPA servers or network access.

Setup and protected unlock use the mobile Figma designs. The setup sequence includes the
[password form](https://www.figma.com/design/oFRdwHqGIYoQd1BHFxsH4a/tpkd--Copy-?node-id=1090-752),
[checklist](https://www.figma.com/design/oFRdwHqGIYoQd1BHFxsH4a/tpkd--Copy-?node-id=1090-796),
and [review](https://www.figma.com/design/oFRdwHqGIYoQd1BHFxsH4a/tpkd--Copy-?node-id=1090-884).
The [sign-in sheet](https://www.figma.com/design/oFRdwHqGIYoQd1BHFxsH4a/tpkd--Copy-?node-id=1110-1646)
opens over the verified fixture. Android draws its system bars and the fixture supplies the
background. The bundled logos and icons are 4× rasterizations of Figma SVG exports. The app
bundles Ubuntu and Libre Franklin with their font licenses.

The study profile uses an anonymous local identifier and a participant-chosen master password.
The Figma email and auto-generation controls are outside this checkpoint. The protected sheet
shows the full verified destination, in addition to the design's password field and actions.

## Build and install

Build from the repository root with JDK 17, Android SDK 35, NDK r27c (27.2.12479018), the pinned
Rust toolchain, and cargo-ndk 4.x. Study Autofill requires Android 12 (API 31) or later for
ephemeral, one-use authentication results. Use a controlled build machine and its private
signing key. The fixture certificate must be pinned in the study APK; an empty pin disables
study Autofill. Keep the signing key on the build machine and verify both APKs before installing.

```bash
rustup target add aarch64-linux-android x86_64-linux-android
./apps/android/gradlew -p apps/android :fixtures:assembleDebug

# Use the installed apksigner on PATH or its full path under the Android SDK build-tools.
fixture_apk=apps/android/fixtures/build/outputs/apk/debug/fixtures-debug.apk
apksigner verify --print-certs "$fixture_apk"
# Copy the single signer's SHA-256 certificate digest (64 hex digits).
fixture_cert_sha256='paste-sha256-hex-here'

./apps/android/gradlew -p apps/android :app:assembleStudy "-PupspaStudyFixtureCertSha256=$fixture_cert_sha256"
./apps/android/gradlew -p apps/android :ffi:verifyAndroidNative -PupspaArtifact=app/build/outputs/apk/study/app-study.apk
study_apk=apps/android/app/build/outputs/apk/study/app-study.apk
apksigner verify "$study_apk"

adb install -r "$fixture_apk"
adb install -r "$study_apk"
```

The study package is `com.upspa.mobile.study`. The separate fixture package is
`com.upspa.mobile.fixtures`. Select **UpSPA Study** in Android Autofill settings.

## Before each session

1. Clear both packages' storage in Android Settings under **Apps → Storage & cache → Clear
   storage**. This deletes the previous study profile, pending signups, and fixture accounts.
   Confirm the UpSPA app returns to profile setup and the fixture no longer accepts the previous
   disposable account. Use fresh disposable account identifiers for the new session.
2. Record the handset model, Android version and build number, default IME, app and fixture build
   revision, and enabled Autofill service. If testing Chrome, also record its version, exact form
   URL and each step tested. Keep credentials out of the notes.
3. Complete the checks below on this handset before using a form with a participant.

## Task script

| Task | Facilitator steps and pass condition |
| --- | --- |
| Set up UpSPA | Open **UpSPA Study**, enter and confirm a fresh study master password, and tap **Check your password**. Complete all four checklist items and tap **Confirm**. Review the profile and tap **Create Account**. Enable Autofill when prompted, then return to UpSPA and check that it is enabled. |
| Create a website account | In the fixture menu open **Study fixture · Create account**. Focus a field and select the generic UpSPA entry. Unlock, enter a disposable identifier, choose a priority, and review the password settings. Verify all three target fields fill. Tap **Create fixture account** yourself and wait for the fixture success message. Return to the UpSPA vault, unlock, and confirm the pending signup. Repeat with the other priority. |
| Sign in | Open **Study fixture · Sign in**. Choose UpSPA, unlock, and select the intended account if there is more than one. Check the correct identifier fills and tap **Sign in to fixture** yourself. Fixture success verifies the supplied value against the verifier recorded at signup. |
| Add an existing account | Disabled in this build pending independent review of the exact-password record and storage boundary. |
| Refresh a saved record | Disabled by the same review gate. After approval, verify on the next sign-in after restart and confirm that only the selected UpSPA record changes. |
| Change the master password | In the unlocked vault choose **Change master password**. Enter the current password, enter and confirm the replacement, and reopen the vault with the replacement. Verify the old password is rejected and both previously enrolled fixture accounts still sign in after force-stop and relaunch. |

## Preflight and negative checks

- Focus the two signed fixture forms, one at a time. Expect one generic suggestion and a
  separate protected unlock screen. Repeat with a wrong master password, Back, backgrounding,
  device lock, and after waiting at least two minutes. Check that no field fills. Force-stop
  `com.upspa.mobile.study` from the test environment with a request outstanding and verify
  that a fresh request and unlock are required. After a valid fill, clear the fields and confirm
  the OS cannot refill from the previous authenticated result.
- Open another fixture scenario or a Chrome page and check UpSPA offers nothing. Repeat with
  an unpinned fixture build. Record outcomes for wrong targets separately from wrong unlocks.
- Interrupt signup before confirming. Verify it is absent from the saved groups and appears under
  **Pending signups** after restart. Reopen the signed signup form and freshly unlock to resume.
  If the fixture already reported success, return to the vault and confirm instead of submitting
  again. Duplicate fixture submissions must report a duplicate and leave the original account
  usable. Check an unsuccessful or unsubmitted signup only stays pending unless the participant
  chooses to discard it.
- Keep **Important** and **Low Priority** records independent. Test two accounts on the same
  form, choose each in turn, and verify that each signs in with its own identifier and password.
- Check that UpSPA never presses a submit button and that ordinary app logs contain no task
  passwords, identifiers, or website payloads.

## Qualification record

| Surface | Build scope | Physical phone result |
| --- | --- | --- |
| Signed native signup and sign-in fixtures | Two exact native activities with a pinned signing certificate, signed metadata for `https://study-fixture.upspa.invalid`, and an exact field allowlist. The fixture simulates site verification with salted PBKDF2 verifiers. The alias is a local test identity. | Pending |
| Chrome single-step forms | Disabled. Start candidate preflight with the Overleaf and Spotify browser-study forms. Qualify each exact form only if the browser supplies trustworthy full HTTPS origin evidence, including the port, and the expected fields. A host and browser signer alone cannot establish the full origin. | Pending |
| Chrome two-step forms | Disabled. Google/Gmail is a browser-study candidate. A qualifying implementation must bind both steps independently to fresh requests, preserve the enrolled identity and recover account selection safely. | Pending |
| Exact import and refresh | Disabled by the Rust participant-build gate. Review the boundary below before enabling either task. | Pending review and device verification |

Record model, OS, browser build and tested forms in the study record when the dedicated phone
is available. Any different form, origin, or platform version requires its own preflight.
See the [Android web security guidance](https://developer.android.com/reference/android/service/autofill/AutofillService#web-security)
and [ephemeral dataset API](https://developer.android.com/reference/android/view/autofill/AutofillManager#EXTRA_AUTHENTICATION_RESULT_EPHEMERAL_DATASET).

## Local verification

The Pixel 7 API 35 ARM64 emulator passed profile setup, signed native signup, manual submission,
pending signup confirmation, and fixture sign-in. After master rotation and force-stop, the old
master was rejected and the replacement unlocked the same saved account for a successful fixture
sign-in. Force-stopping the app during a separate protected request closed the unlock screen
without filling. The standalone bootstrap also passed fresh synthetic fill and cancellation.
These checks used synthetic inputs. Complete the full preflight on the dedicated phone.

The Figma UI checkpoint was verified on the same emulator. Short and mismatched passwords and
an incomplete checklist each blocked progression. Keyboard Next focused the confirmation field
and Done opened the checklist for matching valid inputs. Review showed a masked password and
**Edit Account Credentials** returned to the form. The protected sheet rejected a wrong master
password, **Cancel** left the fixture fields empty, and a valid unlock supported manual signup
and successful sign-in. Both Android app unit suites passed with 69 tests each.

The UI checkpoint ran this narrower command with the local fixture certificate.

```bash
./apps/android/gradlew -p apps/android :app:testDebugUnitTest :app:testStudyUnitTest \
  :app:assembleStudy :fixtures:assembleDebug --offline --no-daemon \
  "-PupspaStudyFixtureCertSha256=$fixture_cert_sha256"
```

Run these checks from the repository root. Use the facilitator-build certificate digest from
the build instructions for the study APK.

```bash
cargo fmt --check -p upspa-mobile-ffi
cargo test --locked -p upspa-core -p upspa-mobile-ffi
cargo test --locked -p upspa-core --test vectors_password_encoder
npm -w upspa-extension test -- src/shared/passwordPolicy.test.ts
python3 scripts/check_mobile_bindings.py
python3 scripts/check_mobile_bindings.py --self-test
./apps/android/gradlew -p apps/android :app:testDebugUnitTest :app:testStudyUnitTest \
  :ffi:testDebugUnitTest :app:assembleDebug :app:assembleStudy :fixtures:assembleDebug \
  :ffi:verifyAndroidNativeSelfTest --no-daemon "-PupspaStudyFixtureCertSha256=$fixture_cert_sha256"
./apps/android/gradlew -p apps/android :ffi:verifyAndroidNative \
  -PupspaArtifact=app/build/outputs/apk/study/app-study.apk --offline --no-daemon
python3 tools/security-gates/run_gates.py .
python3 tools/security-gates/test_negative_fixtures.py
python3 tools/security-gates/test_positive_fixtures.py
```

Run the security gate against a clean source tree. It scans ignored research copies if
they are present. Isolated source mutations verified that the expiry, target binding, and
provider record-binding tests each fail when the corresponding check is removed.

## Local storage boundary for review

- Rust's versioned provider snapshot includes a random profile identifier, local OPRF share,
  encrypted profile credential, public verification key, and account records. Generated records
  retain the canonical provider ciphertext. Passwords are derived with the maintained encoder
  for the stored enrolled origin and account identity.
- Android encrypts the snapshot using AES-256-GCM with an Android Keystore key. Its version
  and revision are authenticated along with the contents. It is kept in the app's no-backup
  directory and written as one version-checked replacement. A failed acknowledgement requires
  reopening the profile to learn the durable state. The study has no key loss or device
  replacement recovery, and a valid older blob replayed by a privileged local actor is outside
  its rollback guarantees.
- The exact-password proposal is a separately versioned Rust provider record. It encrypts a
  padded UTF-8 value with the master-unlocked profile key and XChaCha20-Poly1305. The authenticated
  data binds profile, record identifier, record version, enrolled origin, and account identity.
  The outer Keystore envelope also covers this record. The fixture holds only a salted password
  verifier, independently of UpSPA. Confirm the review covers recoverability, use of the same
  profile key with domain-separated authenticated data, reset and key loss, managed and OS
  copies, and record isolation before enabling the study tasks.
- Local master rotation verifies the canonical signed update against the current profile and
  next revision, verifies the replacement unlock before committing, and retains the profile
  secrets that protect existing accounts. The study exercises a single provider on one phone.
  Distributed 2-of-3 operation remains a separate milestone.
