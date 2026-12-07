# UpSPA Android study facilitator guide

Use a dedicated Android phone and disposable test accounts. The study app provisions one local
storage provider, so the fixture runs without UpSPA servers or network access.

To find an official app, open **Vault → Add account → Find installed apps** and choose its
publisher listing. Google Play listings open in Play Store when available, with Chrome as a
fallback. Direct publisher links open in Chrome. After installation, check **Verified installed
apps** for the releases UpSPA recognizes on this device.
The publisher card also offers the same available Chrome account actions as the installed card.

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

The Figma **Save this login?** prompt and **Save to Vault** unlock screen are
unimplemented. The tested Study workflow confirms a pending UpSPA-generated
signup in the vault. Saving a password submitted outside UpSPA needs a reviewed
storage format and an Android Autofill save flow. The current save callback
does not read submitted credentials.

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
| Set up UpSPA | Open **UpSPA Study**, enter and confirm a fresh study master password, and tap **Check your password**. Complete all four checklist items and tap **Confirm**. Review the profile and tap **Create UpSPA profile**. Enable Autofill when prompted, then return to UpSPA and check that it is enabled. |
| Create a website account | Open the fixture from **Vault → Add account → Create a website account → Open study fixture**, or open it directly. Select **Study fixture · Create account**, focus a field, choose UpSPA, and unlock. In **Create an account for Study fixture**, enter a disposable identifier, choose priority, and review the password settings. Tap **Fill out the form**, verify all three target fields fill, and tap **Create fixture account** yourself. Wait for fixture success before confirming the pending signup in the vault. Repeat with the other priority. |
| Sign in | Open **Study fixture · Sign in**. Choose UpSPA, unlock, and select the intended account if there is more than one. Check the correct identifier fills and tap **Sign in to fixture** yourself. Fixture success verifies the supplied value against the verifier recorded at signup. |
| Sign in in two steps | First create and confirm a fixture account using an address under a reserved `.invalid` domain, such as `participant@upspa.invalid`. Open **Study fixture · Sign in in two steps**, choose UpSPA and unlock to fill the identifier. Tap **Continue**. Choose UpSPA again and unlock to fill the password. Tap **Sign in to fixture** and expect fixture success. |
| Add an existing account | **Vault → Add account → Add an existing account** is visible and disabled. After independent storage review and enablement, select **Study fixture** or **Google / Gmail**, verify the displayed origin, and enter the disposable account details, exact current website password, and master password. Verify sign-in after restarting UpSPA. Google / Gmail also requires a qualified website password request. |
| Refresh a saved record | **Refresh saved record** in the account card is disabled by the same gate. After enablement, change the password on the website, then select the account in UpSPA and enter the exact current value. Verify successful sign-in after restarting UpSPA and verify a second account at the same origin is unchanged. |
| Find installed apps | In a fresh vault choose **Add account → Find installed apps → Study fixture**. **Create a website account** opens the fixture menu. **Add an existing account** reflects the same review gate as manual import. Once a fixture account is saved, discovery hides that service. The direct create action stays available for a second account. |
| Change the master password | In the unlocked vault choose **Change master password**. Enter the current password, enter and confirm the replacement, and reopen the vault with the replacement. Verify the old password is rejected and both previously enrolled fixture accounts still sign in after force-stop and relaunch. |

## Account flow implementation and qualification

1. **Study fixture workflows.** The vault supports search, Important and Low Priority groups,
   pending signup confirmation, and a qualified installed-app picker. Discovery checks the
   preapproved fixture package, pinned signer, both fixture form declarations, and exact
   launcher. Opening the fixture passes no account data and uses a separate Android task.
   Complete signup with a fresh platform Autofill request. The Compose signup sheet reuses
   the existing Android study components. [Android package visibility](https://developer.android.com/training/package-visibility/declaring)
2. **Exact-value import and refresh.** Keep participant actions disabled until the record and
   Keystore storage review below is approved. Automated tests exercise exact Unicode and
   whitespace, malformed input, conflicting and stale writes, and another account's isolation.
   The Google / Gmail import binds the account to `https://accounts.google.com`. A synthetic
   Rust test verifies that an imported value stays exact across master rotation and an
   engine restart using in-memory storage. It rejects a different origin and the previous
   master password. The [Android storage qualification](#exact-record-storage-qualification)
   also exercised process restart and missing-key rejection with Android Keystore.
   After approval, use a disposable qualified service that lets the participant change the
   website password, or seed a stale fixture record with a qualification harness. The fixture's
   participant forms currently support account creation and sign-in.
3. **Real apps and remaining visual designs.** Port the remaining Figma details when the
   source layers and assets are available. Separately qualify each real service and form
   before adding it to the picker or Autofill allowlist. The password refresh flow starts in
   the UpSPA vault. An OEM sidebar shortcut requires study-device qualification.

The Figma Starter limit blocked detailed inspection of the account-flow frames during this
checkpoint. The PDF describes the workflows. The vault and signup use the existing study
components pending the detailed Figma port.

## Preflight and negative checks

- Focus the two signed fixture forms, one at a time. Expect one generic suggestion and a
  separate protected unlock screen. Repeat with a wrong master password, Back, backgrounding,
  device lock, and after waiting at least two minutes. Check that no field fills. Force-stop
  `com.upspa.mobile.study` from the test environment with a request outstanding and verify
  that a fresh request and unlock are required. After a valid fill, clear the fields and confirm
  the OS cannot refill from the previous authenticated result.
- Open another fixture scenario or a Chrome page and check UpSPA offers nothing. Repeat with
  an unpinned fixture build. Record outcomes for wrong targets separately from wrong unlocks.
- In the two-step fixture, type a synthetic address manually and tap **Continue** without
  selecting UpSPA. The password screen should have no UpSPA suggestion. Restart the task,
  fill the identifier with UpSPA, change it to a different synthetic address, and repeat.
  To check expiry, wait two minutes after the first step's suggestion was issued before
  continuing. Each interrupted attempt requires a fresh identifier fill and password unlock.
- Interrupt signup before confirming. Verify it is absent from the saved groups and appears under
  **Pending signups** after restart. Reopen the signed signup form and freshly unlock to resume.
  If the fixture already reported success, return to the vault and confirm instead of submitting
  again. Duplicate fixture submissions must report a duplicate and leave the original account
  usable. Check an unsuccessful or unsubmitted signup only stays pending unless the participant
  chooses to discard it.
- Keep **Important** and **Low Priority** records independent. Test two accounts on the same
  form, choose each in turn, and verify that each signs in with its own identifier and password.
- From **Find installed apps**, confirm that builds with an absent or mismatched fixture do not
  list a candidate. Opening a discovered fixture should show its menu and require a fresh
  signup request and unlock.
- Check that UpSPA never presses a submit button and that ordinary app logs contain no task
  passwords, identifiers, or website payloads.

## Qualification record

The [Android browser-study parity plan](android-browser-study-parity.md) tracks the
website and official-app candidates and explains how to run the separate Overleaf
metadata probe.

The two-step fixture fills only the identifier on the first request. UpSPA keeps
the selected account record and request deadline in memory. Android carries an
opaque continuation in the same Autofill session. The password step requires
a fresh request, this continuation, and the same account displayed by the signed
fixture. The second unlock uses the exact saved record and only fills the password
field. A different account, reused continuation, expiry, or process restart
requires restarting the task. Real staged forms each need their own verified
account evidence. [Android Autofill client state](https://developer.android.com/reference/android/service/autofill/FillRequest#getClientState())

The website chooser opens the browser-study routes in Chrome. See the
[website form coverage and verification](android-website-form-coverage.md) before
interpreting route access as support for a participant credential task.
For Facebook signup and sign-in, enable **Desktop site** in Chrome's menu and
reopen the link. Follow the same steps for Instagram and LinkedIn signup.
For Instagram sign-in, turn **Desktop site** off again.
For Google Account signup, use **Open signup in Chrome** from the website entry
or the verified Gmail card. Turn on **Desktop site**, reopen signup, and tap
**Confirm password** to open UpSPA. Enter the same address you chose on Google.
For Adobe signup, open Adobe from the website chooser and select **Create a
free account** on the Acrobat page.

For n11 sign-in, choose the n11 sign-in route from the website chooser and
focus the email field. Select UpSPA and choose **Fill email** to use a saved
n11 record. Tap **Giriş Yap** on the website to reveal its password field.
Focus the password field, select UpSPA again, and choose **Fill password**.
If UpSPA offers no password fill, reopen the sign-in page and repeat from the
email step. Keep the same email throughout both steps. Continue with the
website's own sign-in button after reviewing the fields.

For publisher apps, open **Vault → Add account → Find installed apps**. The picker can
launch the approved Proton Mail, Zoom Workplace, Steam Mobile, Epic Games Store,
Spotify, Instagram, Dropbox, Reddit, LinkedIn, Facebook, Quora, GitHub, n11,
D&R, Biletinial, Discord, and WordPress releases when installed. To create a
Facebook or LinkedIn account, select its card under **Verified installed apps** and choose
**Open signup in Chrome**. Turn on **Desktop site** in Chrome, reopen the
signup route from the card, and finish registration on the website. Return
to UpSPA, unlock the vault and confirm the pending record. Then open the
official app from the same card and use its email and password sign-in.

For D&R, n11, Biletinial, or Instagram, select the verified installed card and
choose **Open signup in Chrome** or **Open sign-in in Chrome**. For Instagram
signup, turn on **Desktop site** and reopen signup from the card. The Reddit
and Quora cards also offer Chrome signup and sign-in. For Quora signup, choose
**Sign up with email**, verify the emailed code, touch and hold the password
field, and choose **Autofill**. Enter the same verified Quora email in UpSPA.
For Asana signup, choose **Open signup in Chrome** and verify your email.
Touch and hold the password field and choose **Autofill**. Enter the same
verified Asana email in UpSPA, then complete registration on Asana and confirm
the pending record in the vault.
The Steam card offers Steam Store sign-in in Chrome. Both Steam Mobile's
**Don't have a Steam account?** link and Steam Chat's **Create a new account**
link also open the Store in Chrome, where **Sign in** leads to the verified
password form. Native Steam sign-in still needs qualification.

For Amazon Shopping, Adobe Acrobat Reader, Adobe Express, or Netflix, choose
**Open sign-in in Chrome** from the verified installed card and use UpSPA on
the email field. Complete the remaining sign-in steps on the website.
For Asana and WordPress.com in Chrome, continue with the account identifier.
On the password screen, unlock UpSPA, select the same saved account, check it
on the confirmation screen, and tap **Fill this password**. For a new
WordPress.com account, complete email confirmation and use WordPress.com's
own password setup before using password sign-in. [WordPress.com password setup](https://wordpress.com/support/passwords/)
The WordPress and Jetpack cards also offer **Open sign-in in Chrome** to open
the standalone WordPress.com website.

Use **Open Discord** to launch its verified Android release. Discord Autofill
still needs qualification.

For GitHub, choose **Open signup in Chrome** from its installed card, then
choose **Create an account** on the sign-in page. After signup, reopen GitHub
Mobile and choose **Sign in to GitHub.com**. The app opens a Chrome Custom Tab.
Proton Mail has native signup and sign-in recipes. Reddit has a native password
sign-in recipe for enrolled records. From the verified Jetpack 28.1 release,
choose **Continue with WordPress.com**. After entering the username or email
in the browser tab, select and confirm the same saved account in UpSPA on the
password screen. The verified WordPress Play app supports the same account
confirmation when its WordPress.com sign-in opens in Chrome.
[Native app coverage](android-browser-study-parity.md#native-app-coverage)

In either verified Epic Games release, choose **Get started** to open the
Epic sign-in tab in Chrome. Enter the account email and choose **Continue**.
On the password screen, open UpSPA, select the same saved email, and tap
**Fill this password** after checking the confirmation. If Epic opens a
verification screen, follow Epic's instructions. [Epic app sign-in verification](android-browser-study-parity.md#epic-games-play-app-browser-handoff)

For the approved Spotify and Zoom Workplace releases, open the app from its
card and choose its email sign-in. Focus the identifier field and use
UpSPA to fill the email from a saved record. In Spotify, continue and choose
**Log in with a password**. In Zoom Workplace, continue to the password screen
and check the email shown above the field. In either app, open UpSPA on the
password field, unlock, and select the same saved email. Check it on the
confirmation screen and tap **Fill this password**. Spotify enrollment is
available in Chrome. Zoom Workplace signup still needs qualification.

For Amazon signup, use **Open signup in Chrome** on the Amazon website entry.
KDP opens Amazon's registration form. Enter the name and complete Amazon's
verification yourself. UpSPA fills the email and new password. Confirm the
pending record in UpSPA after Amazon accepts the registration.

For Apple Account and Proton Mail signup, open **Open signup in Chrome** from
the website card. Enter the identifier on the website, focus the new password
field, and choose UpSPA. In the protected sheet, enter the same email for Apple
or the same username or email for Proton. UpSPA fills both password fields for
Apple and the single password field for Proton. Complete the site's profile and
verification steps yourself. Confirm the pending record after the site accepts
the registration.

For Spotify signup, enter your email on the website and tap **Next**. On
**Create a password**, focus the new password and open the UpSPA entry. Use the
same Spotify email in the protected sheet. UpSPA generates and fills the new
password. After completing Spotify signup, confirm the pending record in the
vault. The verified Spotify card in **Find installed apps** also offers
**Open signup in Chrome**. The native password step does not give UpSPA the
account identifier needed for password Autofill.

For Netflix signup, select **Open signup in Chrome** from the Netflix website
entry or its verified card in **Find installed apps**. Follow Netflix's signup
steps to **Create a password to start your membership**, then open UpSPA on the
password field. Complete any plan selection and subscription steps yourself.

For the first step of Amazon, Proton, Box, Adobe, eBay, Epic Games, or WordPress.com
website sign-in, use **Fill username or email** in the UpSPA unlock sheet when
you have a saved record for that service. Epic Games Store and WordPress also
offer this action in the Chrome tabs opened by their sign-in screens. Android
enrollment and the later password steps for those two services still need
qualification. On the Proton Mail website, open the UpSPA entry again at the
password step. Select and confirm the same saved username or email before
filling the password. The qualified native Proton Mail sign-in form remains
available from the Study vault.

| Surface | Build scope | Physical phone result |
| --- | --- | --- |
| Signed native signup and sign-in fixtures | Exact native activities with a pinned signing certificate, signed metadata for `https://study-fixture.upspa.invalid`, and exact field allowlists. The fixture simulates site verification with salted PBKDF2 verifiers. The two-step activity uses the same Android Autofill session and a read-only selected account. | Pending |
| Native first-step Autofill | Spotify and Zoom Workplace verify their installed release, native email form, and direct publisher credential association before filling the identifier from a saved record. | Pending |
| Native password confirmation | On the verified Spotify and Zoom Workplace password screens, select the saved email used in the app and explicitly confirm it. Canceling leaves the password blank. | Pending |
| Chrome single-step forms | Select UpSPA in Android Autofill, then choose **Autofill using another service** in stock Chrome 135 or later. The Study path checks Chrome's signer, HTTPS hostname and form fields. See the [website coverage](android-website-form-coverage.md#allowlisted-form-recipes) for the current recipes and emulator checks. | Pending |
| Chrome two-step forms | n11 fills email and password in separate protected requests tied to the same verified account. Dropbox and Proton Mail fill the identifier first, then ask the participant to select and confirm the saved account on a fresh password request. Amazon, Box, Adobe, eBay, Epic Games, and WordPress.com fill the saved identifier on the first step. | Pending |
| Exact import and refresh | Disabled by the Rust participant-build gate. Review the boundary below before enabling either task. | Pending review and device verification |

In Chrome 158, open **Settings → Autofill and passwords → Autofill settings**,
select **Autofill using another service**, then tap **Restart Chrome**.

Record model, OS, browser build and tested forms in the study record when the dedicated phone
is available. Any different form, origin, or platform version requires its own preflight.
Run the [D&R pilot scenario](https://www.dr.com.tr/uyeol) first when checking parity with the
browser study. Focus email or password and choose the generic UpSPA entry. Cancel once and
verify that the form remains empty. Use a dedicated study address, review the password
settings, and fill again. Check that UpSPA supplies email and password and leaves names
and consent to the participant. Have the account holder submit the form and complete any
site verification. Confirm the pending signup in UpSPA after D&R accepts it. Sign out of
D&R and use the same record on the [D&R sign-in form](https://www.dr.com.tr/login).
Use the same registration and saved-sign-in check on the qualified Overleaf forms when
Overleaf is part of the run.
See the [Android web security guidance](https://developer.android.com/reference/android/service/autofill/AutofillService#web-security)
and [ephemeral dataset API](https://developer.android.com/reference/android/view/autofill/AutofillManager#EXTRA_AUTHENTICATION_RESULT_EPHEMERAL_DATASET).

## Local verification

The Pixel 7 API 35 ARM64 emulator passed profile setup, signed native signup, manual submission,
pending signup confirmation, and fixture sign-in. After master rotation and force-stop, the old
master was rejected and the replacement unlocked the same saved account for a successful fixture
sign-in. Force-stopping the app during a separate protected request closed the unlock screen
without filling. The standalone bootstrap also passed fresh synthetic fill and cancellation.
These checks used synthetic inputs. Complete the full preflight on the dedicated phone.

On the Pixel 9 API 36 emulator, a separate disposable Study profile completed the
two-step fixture. The first unlock filled only the identifier and the second unlock
filled a password accepted by the fixture's local verifier. Opening the password
screen after entering the identifier manually or changing the Autofilled account
produced no Autofill suggestion. The app passed the continuation tests,
including the expected failure in an isolated build with the selected-account
check removed.
`cargo test --offline --locked -p upspa-mobile-ffi` passed 43 tests, including the
identifier-only engine result.

The Figma UI checkpoint was verified on the same emulator. Short and mismatched passwords and
an incomplete checklist each blocked progression. Keyboard Next focused the confirmation field
and Done opened the checklist for matching valid inputs. Review showed a masked password and
**Edit Account Credentials** returned to the form. The protected sheet rejected a wrong master
password, **Cancel** left the fixture fields empty, and a valid unlock supported manual signup
and successful sign-in. Both Android app unit suites passed with 69 tests each.

For the account-flow checkpoint, both Android app unit suites passed with 75 tests each, and
`cargo test --locked -p upspa-mobile-ffi` passed all 42 tests. An isolated discovery test
failed when the signer match was removed. On the same emulator, discovery opened the signed
fixture, the UpSPA launcher returned to the locked vault, and pending signup survived an app
restart. Manual submission, vault confirmation, search, hiding the saved service in discovery,
and sign-in passed. Import and refresh controls stayed disabled during the smoke test.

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

### Exact-record storage qualification

On the Pixel 9 API 36 emulator, background instrumentation exercised the current
`StudyStore` and Rust provider in separately signed, disposable QA packages. The
storage adapter matched the repository source. The exact-record switch was enabled
only in that isolated test build. The regular Study installation and Autofill
provider stayed selected throughout.

Each phase started a fresh QA process. The test imported two synthetic records at
`https://accounts.google.com`, rejected `https://myaccount.google.com` as a fill
target, and recovered the exact entered values from the Keystore-backed snapshot.
Refreshing one record invalidated its previous reference. After another restart,
the replacement master recovered the updated value, the previous master failed,
and the other value stayed byte-for-byte identical. The snapshot used a non-exportable
Android Keystore AES key and contained none of the synthetic input strings.

Changing the encrypted snapshot's authenticated revision caused `STORAGE_UNAVAILABLE`.
Restoring the original snapshot restored access. Deleting the test package's key
with its snapshot still present also returned `STORAGE_UNAVAILABLE` on both status
and setup. The key stayed absent and the snapshot stayed byte-identical. Both QA
packages were removed.

This is emulator storage evidence for the independent review. Participant import
and refresh remain disabled pending that review. Study-phone verification and
live Google password-form qualification remain open.
