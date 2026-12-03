# Android website form coverage

The Android website directory uses the browser-study registry at
`5a3480bff9e0555865d314ec5813c853ab26ac49`. The source is
`UpSPA_Extension_User_Study_Version/packages/extension/src/shared/supportedSites.ts`.
The accompanying `docs/SUPPORTED_SITES.md` and `docs/40-SITE-COMPATIBILITY-AUDIT.md`
describe the browser workflow and its historical form checks. The Android
implementation starts from `ozan/mobile-prototype` at `82aacc7`.

## Implemented scope

In **UpSPA Study**, unlock the vault and choose **Add an account → Create a website
account**. The directory exposes the configured sign-in, signup and account settings
routes in Chrome. It includes 28 entries, of which 27 have sign-in and signup
actions, 26 have account settings actions, and one is detection-only. The signed
fixture can also be opened from this screen.

The route list preserves the browser registry's primary URLs, including the
Amazon return parameters, the Adobe fragments, and the locale or plan parameters on
Biletinial and Box. Account settings actions can lead to sign-in, account overview,
or security settings before the user reaches a password form. App-to-Chrome
navigation does not share vault data. Chrome chooses the destination after normal
website navigation, so opening a URL cannot authorize a later Autofill request.

## Form requirements by service

Review these browser-study field roles against the device before enabling a form.
Screens can offer federated sign-in, passkeys or verification instead. Keep
account enrollment and credential derivation tied to the exact recorded origin.

The HTTP column gives signed-out sign-in, signup and settings results in that order.
The anonymous requests followed HTTPS redirects and submitted no form data.
HTTP 200 can be a landing page or a challenge. **No reply** marks a connection or
timeout failure from the test environment. A dash marks an unavailable action.

| Service | Sign-in form | Signup form | Password or account settings | Signed-out HTTP status |
| --- | --- | --- | --- | --- |
| Google / Gmail | Identifier, then current password on a fresh step. | Name and birth date can precede the identifier and password. | Establish the account and complete reauthentication first. The settings page uses `myaccount.google.com`. | 200 / 200 / 200 |
| Apple Account / iCloud | Identifier and password may be in an Apple authentication frame. Verify its origin independently. | Email, new password and confirmation. | Open the Apple Account management page. | 200 / 200 / 200 |
| Facebook | Identify the email or phone and current password on the login form. | Separate the signup username or email and new password from profile fields. | Open the security settings entry. | 400 / 400 / 400 |
| Instagram | Verify username or email and current password. | Identify email, username and new password. Leave full name and any verification controls to the participant. | Review the password change form separately. | 200 / 200 / 404 |
| Overleaf | Match the account email and current password on `/login`. | Match the email and new password on `/register`. | Open user settings. Exclude the support email form on either page. | 200 / 200 / 200 |
| LinkedIn | Match the login username and current password. | Check the live signup stages before enabling them. | Verify the password change form and current-password field separately. | 200 / 200 / 200 |
| GitHub | Match the account login and current password. | Distinguish the email, username and new password inputs. | Open account security settings. | 200 / 403 / 200 |
| n11 | Match email and current password on `/giris-yap`. | Match email and new password on `/uye-ol`. Leave phone, profile and consent alone. | The registry has no reviewed account settings route for password changes. | 403 / 403 / — |
| Biletinial | Verify the email and current-password pair. | Verify email, new password and confirmation. Leave birth date, phone and CAPTCHA alone. | Open the site's password change route. | 200 / 200 / 200 |
| Stack Overflow | Verify the email and current-password pair. | Verify the separate signup email and new password. | Open account information. Exclude site search. | 200 / 403 / 404 |
| Reddit | Verify the current login UI, including any modal or frames. | Verify the email, username and new-password stages. | Open account settings. | 200 / 200 / 200 |
| Discord | Verify email or username and current password. | Verify email, username and new password. Leave display name and birth date to the participant. | Open Discord's account area. | No reply / No reply / No reply |
| Zoom | Check the email or account identifier first and qualify the password step separately. | Leave birth-year and account verification stages to the participant. | Open the profile page. | 200 / 200 / 200 |
| Dropbox | Verify the email-first flow and the separate current-password screen. | Verify email and the actual new-password step. | Open account security settings. | 200 / 200 / 200 |
| Box | Verify email and any later password field. | Review the account type and plan before proceeding. Leave name, CAPTCHA and consent alone. | Open the Box account page. | 200 / 200 / 200 |
| Adobe | Qualify the identifier and password screens separately. The registry uses hash routes. | Verify the actual email and password screens after the sign-in method is selected. | Review `account.adobe.com` independently of the authentication origin. | 200 / 200 / 200 |
| Spotify | Verify the email or username step and later current password. | Verify the signup stages on `www.spotify.com` separately from the login origin. | Qualify the account password form separately. | 200 / 200 / 200 |
| Netflix | Verify the login identifier and current password. | Leave plan and payment selection to the participant. Qualify the password form independently. | Open the password settings route. | 200 / 200 / 200 |
| Amazon | Verify the identifier and password from separate steps when shown. | Verify signup on the registry's configured account route. | Open the account security entry. Leave all purchasing actions to the participant. | 200 / 200 / 404 |
| eBay | Verify the identifier-first flow on `signin.ebay.com`. | Verify email and new password on the separate signup origin. | Open the account settings origin separately. | 403 / 403 / 403 |
| D&R | Match the sign-in form's email and `#password`. | Match the registration form's email and `#passwordNew`. Leave profile and consent controls alone. | Use `/sifredegistir`. The profile page is a separate flow. | 200 / 200 / 200 |
| Proton Mail | Match identifier and current password in the website flow. | Verify username, password and recovery stages separately from the native app. | Open the account security page. | 200 / 200 / 200 |
| WordPress.com | Match username or email and current password. | Review the onboarding flow to identify email, username and any password stage. | Open WordPress.com security settings. | 403 / 200 / 200 |
| Turkey e-Devlet | Structural study reference only. | Registration is unavailable for this study. | The Android directory exposes no credential or navigation actions for this entry. | 200 / — / — (public login URL inspected) |
| Quora | Identify the login form on the shared entry page. | Identify the signup form separately, even if the URL matches the login entry. | Open account settings. | 403 / 403 / 403 |
| Steam | Verify the account-name and current-password form. Leave QR and Steam Guard alone. | Verify the email verification stage and later account-name and password stage independently. | Open Steam account settings. | 200 / 200 / 200 |
| Epic Games | Verify email and current password on the Epic account login form. | Leave birth date and display name to the participant. Check the actual credential fields after these screens. | Open Epic's password settings. | 403 / 403 / 403 |
| Asana | Verify the identifier step and any later current-password field. | Review the email-first signup on `asana.com` separately from `app.asana.com`. | Open profile settings. | 200 / 200 / 200 |

## Plan for Chrome Autofill

1. Establish a Chrome-supported source for the authenticated full scheme, host
   and port of the requesting form and its fields. Android's standard Autofill
   structure stores a domain and scheme. Chrome reports the origin through
   that interface. A site opened from the directory, a publisher name, and the
   reported host cannot supply the missing port. [Android origin fields](https://developer.android.com/reference/android/app/assist/AssistStructure.ViewNode#getWebDomain()) · [Android framework implementation](https://github.com/aosp-mirror/platform_frameworks_base/blob/main/core/java/android/app/assist/AssistStructure.java) · [Chromium Autofill structure](https://github.com/chromium/chromium/blob/main/components/android_autofill/browser/java/src/org/chromium/components/autofill/FormData.java)
   Android Credential Manager can expose an origin from an allowlisted privileged
   caller. The Chromium password option inspected in this stage explicitly selects
   Google Password Manager. The audited code provides no qualified third-party
   password path for these ordinary HTML forms. [Credential Manager caller origin](https://developer.android.com/reference/androidx/credentials/provider/CallingAppInfo#getOrigin(java.lang.String)) · [Chromium provider selection](https://chromium.googlesource.com/chromium/src/+/9111d58693afac79a99b87a92387c11a56bb47b0/components/webauthn/android/java/src/org/chromium/components/webauthn/CredManHelper.java)
2. Qualify a same-origin form first with Overleaf login and signup. Bind the
   browser evidence, form identity and observed field IDs to the existing
   one-use protected flow. Verify the destination again before credential release.
3. Qualify D&R and Gmail for the live pilot, then Spotify. Verify each stage
   independently. Any relationship between distinct login, signup and settings
   origins needs approved evidence before it can select an enrolled account.
4. Work through the remaining matrix. Record the Android version, Chrome build,
   URL, exact form and verified field roles for each supported flow. Exercise
   wrong or missing origins, extra fields, focus loss, cancellation and expiry.
   Verify saved credentials using disposable accounts and manual submission.

The study website directory is testable independently of Chrome Autofill. The
provider needs the evidence in step 1 before public website forms can release
credentials. [Android study parity and device evidence](android-browser-study-parity.md)

## Verification

The directory entries and all configured URLs were compared with the pinned browser
registry. Both Android app suites passed 96 tests each, and the Study APK built.
The mobile security gates and their fixture controls passed on an isolated
tracked-source copy. In a temporary Kotlin source copy, removing the detection-only
check caused the e-Devlet launch regression to fail.

On the Pixel 9 API 36 emulator, a disposable UpSPA profile reached the chooser
through the vault. Searching for e-Devlet showed the detection-only entry without
launch actions. The Overleaf sign-in action opened Chrome, and its login address was
visible after declining Chrome's optional notifications prompt. The temporary
local profile was cleared after the check.

The anonymous route check made 81 requests, including a public e-Devlet read for
structural research. It received 58 HTTP 200 responses, 14 HTTP 403, three HTTP 400,
three HTTP 404 and three connection or timeout failures. Instagram, Stack Overflow
and Amazon's account settings URLs returned 404 in this signed-out check. Their
authenticated paths still need review. [Stack Overflow account settings guidance](https://stackoverflow.com/help/edit-logins) · [Amazon account settings guidance](https://pay.amazon.com/help/201754680)

```bash
# Set fixture_cert_sha256 as described by the study facilitator guide.
./apps/android/gradlew -p apps/android :app:testDebugUnitTest :app:testStudyUnitTest :app:assembleStudy "-PupspaStudyFixtureCertSha256=$fixture_cert_sha256" --offline --no-daemon
python3 tools/security-gates/run_gates.py .
python3 tools/security-gates/test_negative_fixtures.py
python3 tools/security-gates/test_positive_fixtures.py
```
