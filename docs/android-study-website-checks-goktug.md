# UpSPA Study on Android Chrome — Göktuğ

Baseline `mobile-dev` at `4d14b6655240f9028d1ce621e3671bbb3b68324c`. PR target `mobile-dev`.
This worksheet tracks new checks. The [prior observations](android-website-form-coverage.md)
inform the expected behavior only.

## Results

Local Study and debug fixture APKs were built from the baseline plus the changes
on `intern/sina-android-website-support`. No PR yet. Chrome checks used the Android
17 emulator on 17 December 2026. Stack Overflow signup progressed from offline
synthetic fill to a live submission. D&R reached a phone verification prompt after
the email step. The generated password was manually replaced before submission. No external account creation has been
confirmed. No physical device was tested.

| Pixel 7 emulator | Chrome | Signed fixture signup | Signed fixture sign-in |
| --- | --- | --- | --- |
| Android 16 / API 36 / BE2A.250530.026.D1 | 133.0.6943.137 (below minimum 135) | Locked response | Locked response |
| Android 17 / API 37 / CE2A.260420.051.A2 | 145.0.7632.218 (signer verified) | Passed | Passed |

On Android 17, UpSPA filled the synthetic identifier and both password fields.
The local fixture confirmed creation before the pending account was saved under
Important in the vault. A fresh sign-in request filled the saved account and
the fixture confirmed successful sign-in. These local forms run independently
of Chrome. Android 16 checks stopped at the locked response.

Both emulators used Gboard and the UpSPA Study Autofill service. On Android 17,
Chrome used **Autofill using another service** after restart. Chrome 133 on
Android 16 was excluded from website testing. Only the Android 17 emulator
received the subsequent website fixes.

## Local build checks

From the repository root, the fixture build used `:fixtures:assembleDebug`.
The [facilitator instructions](android-study-facilitator.md#build-and-install)
explain how to obtain the fixture certificate fingerprint for the Study build.

```bash
./apps/android/gradlew -p apps/android "-PupspaStudyFixtureCertSha256=$fixture_cert_sha256" \
  :app:testDebugUnitTest :app:testStudyUnitTest :app:assembleStudy
./apps/android/gradlew -p apps/android :ffi:verifyAndroidNative \
  -PupspaArtifact=app/build/outputs/apk/study/app-study.apk
cargo test --locked --offline -p upspa-mobile-ffi --quiet
python3 tools/security-gates/run_gates.py .
```

Debug and Study each passed 433 JVM tests with no skips, including the Zoom
directory regression. The Study APK contained both x86_64 and arm64-v8a native
libraries. All 48 Rust FFI tests passed. The eight security gates reported
zero failures and three informational notes.

The positive and negative security fixtures passed. In an isolated source
copy, removing the Steam host check caused two of six Steam sign-in tests to
fail. Before adding the new Steam field pair, the new positive test failed.

## Website results

**Locked** means the service returned a protected suggestion after a blank
field received focus. It does not establish successful unlock, fill or website
acceptance. No end-to-end signup and returning sign-in pair has passed yet. Twelve entries below
reached a locked response, including identifier-only steps. The other eight
entries include one rejected sign-in and seven signups requiring further input.

| Website | Signup | Sign-in | Local fix, retest or next step |
| --- | --- | --- | --- |
| Stack Overflow | Submission blocked | Locked | Offline synthetic fill passed. On a separate live attempt both fields filled, then submission returned “Too many requests”. No retry. Check verification status before confirming or retrying. |
| D&R | Phone verification prompt after email step | Locked | UpSPA filled email and password without changing names or checkboxes. The password was manually replaced before the verification screen appeared. The pending vault entry cannot be used to verify sign-in with the replacement password. |
| Instagram | Locked in Desktop site | Locked in mobile mode | Reproduced rejection twice, added the exact four input IDs plus language selector, then retested both modes. |
| Steam | Blocked at email and confirmation | Locked | Complete CAPTCHA and email verification manually with an approved inbox. The old sign-in matcher rejected the new ID pair twice. Retest passed after adding the exact pair. |
| Epic Games | Blocked at the prior gameplay question | Rejected on email focus | Obtain approved onboarding answers and test identity. Resolve the visibility discrepancy below before changing sign-in. |
| Zoom | Blocked at birth year in Desktop site | Locked on email only | Added separate signup and sign-in guidance. Dismiss the cookie panel before focusing email. Birth year and email verification require approved test inputs. |
| Asana | Blocked at work email | Locked on email only | Accepted the observed `:r3:` email field in `loginEmailForm` and retested. An approved inbox is needed for the next steps. |
| Figma | Blocked at email | Locked | Added the exact `auth-view-page` sign-in pair. The email-only signup was rejected as expected. Verify the next registration step with an approved inbox. |
| Pinterest | Blocked at email | Locked | Added the unnamed login pair. The email-only signup was rejected as expected. An approved email is needed to continue. |
| Uber | Shared entry only, signup branch untested | Locked on email only | `account.uber.com` led to `auth.uber.com`. Added only the observed email field. An approved test identity and verification channel are needed to distinguish the branches. |

For Epic Games, Chrome presented a zero-size password control on the initial
email screen. The Android Autofill structure reported both controls as visible
and enabled. That matches the password confirmation form, which requires
password focus. The existing regression rejects email focus in this case.
Keep that restriction until the two stages can be distinguished reliably.

On repeat checks with Chrome 145, both mobile and Desktop site mode rejected
the blank Epic sign-in page on email focus. The password control had zero
on-screen bounds in both modes. The mobile Autofill metadata recorded earlier
marked it visible. Long-pressing the email did not expose a manual Autofill
action. Stack Overflow sign-in returned a locked response in the same session.

An isolated JVM check varied only password visibility and field focus on
the exact Epic form. With email focus, invisible yielded `IDENTIFIER_ONLY`
and visible yielded no match. With password focus, visible yielded
`CONFIRM_PASSWORD` and invisible yielded no match. This reproduces the
decision without changing the app. Retest on a second Chrome version with the
same Android image before attributing the difference to the browser version.

On the initial signup pages, Steam and Asana rejected email-only requests.
Neither exposed the later password form. Pinterest's home page **Sign up**
action also led to a single email field, just like the direct signup URL.

A temporary qualification build on the isolated emulator compared form
metadata from empty pages without filling or saving data. The regular Study
provider was restored for the retests and the temporary APK was removed.
Figma, Pinterest and Uber have no qualified signup or enabled manual import
path for a fresh vault. Testing actual fill requires an approved saved record.
Before handoff, add the PR link and repeat the affected flows with approved
test accounts. Never record entered values, codes or session URLs.

## First run

1. Follow the [facilitator guide](android-study-facilitator.md#build-and-install).
   Use a dedicated Android 12+ environment and signed stable Chrome 135+.
   Select UpSPA Study as Android's Autofill service. In Chrome settings, select
   **Autofill using another service** and restart Chrome if prompted.
2. In the vault choose **Add account → Create a website account → Open study fixture**.
   Create a synthetic fixture account. Confirm the pending signup in UpSPA only
   after fixture success. Sign in to the fixture with the saved account.
3. Choose **Create a website account → Stack Overflow → Open signup in Chrome**.
   Focus the password field. Check the protected prompt shows `stackoverflow.com`.
   Cancel and confirm nothing fills. Request again, unlock, and check that only
   the email and new password fill. Stop before submission unless authorized.
4. For a confirmed disposable account, sign out and use **Open sign-in in Chrome**.
   Check the saved account and current password fill. Record any further challenge
   separately. If there is no saved account, record how far the blank form gets.

## Site-specific checks

| Website | Signup | Sign-in |
| --- | --- | --- |
| D&R | Check email and new password on `/uyeol`. Leave profile fields alone. | Check email and current password on `/login`. |
| Instagram | Enable **Desktop site**, reopen signup and check only email and password fill. | Disable **Desktop site**, reopen sign-in and check username and password. |
| Steam | Complete CAPTCHA and email verification manually. Enter the same account name in UpSPA. Check password and confirmation. | Check account name and password. Leave QR and Steam Guard untouched. |
| Epic Games | Choose **Sign Up**, complete the age check, then **Continue with email**. Check email and new password. | Fill the saved email, then select and confirm it on the password screen. |
| Zoom | Use **Desktop site** for Basic signup. Verify email and focus the new password. Only the password should fill. | Use the saved email, then confirm that same account before password fill. |
| Asana | Verify email, then on `app.asana.com` long-press the password field and choose **Autofill**. | Fill the saved email and confirm it again on the password screen. |

## Investigation routes

Starting points from the separate browser study at `be001f0` were checked in
Android Chrome. Only the sign-in actions were added to the Android directory.

| Website | Signup | Sign-in |
| --- | --- | --- |
| Figma | [Email first](https://www.figma.com/signup) | [Email and password](https://www.figma.com/login) |
| Pinterest | [Email first](https://www.pinterest.com/signup/) | [Email and password](https://www.pinterest.com/login/) |
| Uber | [Shared entry](https://account.uber.com/) | [Shared entry](https://account.uber.com/) |
