# Android website form coverage

The Android website directory uses the browser-study registry at
`5a3480bff9e0555865d314ec5813c853ab26ac49`. The source is
`UpSPA_Extension_User_Study_Version/packages/extension/src/shared/supportedSites.ts`.
The accompanying `docs/SUPPORTED_SITES.md` and `docs/40-SITE-COMPATIBILITY-AUDIT.md`
describe the browser workflow and its historical form checks. The route directory
was introduced in Android commit `dcd6d8e` on `ozan/mobile-prototype`.

## Implemented scope

The source contains password matchers for 51 of the 54 signup and sign-in
flows. Device checks verified 49 flows, including Amazon sign-in through
KDP and Zoom Basic signup. Adobe and eBay returning-password sign-in still
need device checks. Google and Netflix returning-password sign-in and
WordPress.com's first-password setup still need form and account-binding
evidence before implementation.

In **UpSPA Study**, unlock the vault and choose **Add an account → Create a website
account**. The directory exposes the configured sign-in, signup and account settings
routes in Chrome. It includes 28 entries, of which 27 have sign-in and signup
actions, 26 have account settings actions, and one is detection-only. The signed
fixture can also be opened from this screen.

The route list preserves the Adobe sign-in fragment and the locale or plan
parameters on Biletinial and Box. LinkedIn's sign-in action opens the qualified publisher route
at `/uas/connect/user-signin`. Quora opens `/login` and Box opens `/login/popup`.
Amazon's signup and sign-in actions open Kindle Direct Publishing (KDP), which
leads to Amazon's account page at the enrolled origin. For sign-in, choose
**Sign in with your Amazon login**, then focus the password field.
GitHub's signup action opens `/login`, where participants choose **Create an
account**. Direct loads of the signup URL did not consistently render the form.
Adobe's signup action opens Acrobat on the web. Choose **Create a free account**
to reach the Adobe Account signup form.
Apple's sign-in action opens Apple Developer's Account page for the Apple
Account credential form.
Proton Mail's signup action opens `/mail/signup` for the qualified password form.
Account settings actions can lead to sign-in,
account overview, or security settings before the user reaches a password form.
The app passes the URL to Chrome. Chrome chooses the destination after normal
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
| Google / Gmail | Fill the saved identifier on the Google Account sign-in page at `accounts.google.com`. The current-password step still needs qualification. | Use Chrome Desktop site mode and enter the same email in the protected UpSPA sheet. UpSPA fills both new-password fields. | Establish the account and complete reauthentication first. The settings page uses `myaccount.google.com`. | 200 / 200 / 200 |
| Apple Account / iCloud | Apple Developer's Account page opens the paired identifier and current-password form at `idmsa.apple.com`. The record uses `https://account.apple.com`. | Fill the new password and confirmation in the verified Apple ID widget. Enter the same email in the Apple form and the UpSPA sheet. | Open the Apple Account management page. | 200 / 200 / 200 |
| Facebook | Match the email or phone and current password on the Desktop site login form at `www.facebook.com`. | Match the email or phone and new password in the four-control Desktop site form. UpSPA enrolls an email address. | Open the security settings entry. | 400 / 400 / 400 |
| Instagram | Verify username or email and current password. | Identify email, username and new password. Leave full name and any verification controls to the participant. | Review the password change form separately. | 200 / 200 / 404 |
| Overleaf | Match the account email and current password on `/login`. | Match the email and new password on `/register`. | Open user settings. Exclude the support email form on either page. | 200 / 200 / 200 |
| LinkedIn | Match the login username and current password. | Match email and new password with Chrome's Desktop site mode enabled. | Verify the password change form and current-password field separately. | 200 / 200 / 200 |
| GitHub | Match the account login and current password. | Distinguish the email, username and new password inputs. | Open account security settings. | 200 / 403 / 200 |
| n11 | Fill the saved email and the password in consecutive protected Autofill requests on `/giris-yap`. | Require email and new password in the observed `/uye-ol` form and fill only the password. | The registry has no reviewed account settings route for password changes. | 403 / 403 / — |
| Biletinial | Verify the email and current-password pair. | Verify email, new password and confirmation. Leave birth date, phone and CAPTCHA alone. | Open the site's password change route. | 200 / 200 / 200 |
| Stack Overflow | Verify the email and current-password pair. | Verify the separate signup email and new password. | Open account information. Exclude site search. | 200 / 403 / 404 |
| Reddit | Match the paired username and current password in Chrome's reported form. Leave verification controls alone. | Verify the email on Reddit. Open UpSPA on the username and password form to fill a username and generated password. | Open account settings. | 200 / 200 / 200 |
| Discord | Match the saved email and current password on `/login`. | Match email and new password on `/register`. Leave the username, display name, birth date, and consent to the participant. | Open Discord's account area. | 200 / 200 / No reply |
| Zoom | Fill the saved email at `zoom.us`. On the password screen, select and confirm that email in UpSPA to fill only the password. | Use Chrome Desktop site for Basic signup. After verifying the email on Zoom, focus the new-password field and enter the same email in UpSPA. Only the password receives a value. | Open the profile page. | 200 / 200 / 200 |
| Dropbox | Fill a saved Dropbox email on the initial screen. On the password screen, choose and confirm that email in UpSPA to fill the password. | Match the editable email and new password after Dropbox checks the address. The initial screen can fill a saved Dropbox email. | Open account security settings. | 200 / 200 / 200 |
| Box | Fill the saved email and current password on `/login/popup` at `account.box.com`. Standard `/login` supports the email step. | Fill email and new password on the personal signup form. Leave the name and verification controls to the participant. | Open the Box account page. | 200 / 200 / 200 |
| Adobe | Fill the saved email on `EmailForm`. Verify the later password step separately. | Match the qualified signup form reached through Acrobat. | Review `account.adobe.com` independently of the authentication origin. | 200 / 200 / 200 |
| Spotify | Continue with your email at `accounts.spotify.com` and choose **Log in with a password**. Touch and hold the password field, then tap **Autofill**. UpSPA fills the saved email and current password together. | Enter the same email on `www.spotify.com` and in the protected UpSPA sheet. UpSPA fills the visible new password. | Qualify the account password form separately. | 200 / 200 / 200 |
| Netflix | Fill the saved identifier on the initial sign-in form at `www.netflix.com`. Qualify the later password step separately. | Use the observed email and new-password form after the plan and account setup screens. Leave subscriptions, verification, and payment to the participant. | Open the password settings route. | 200 / 200 / 200 |
| Amazon | Open KDP and choose **Sign in with your Amazon login**. Focus the password field to fill the saved email and password. Retail and Amazon Music sign-in support the saved email on the first step. | KDP signup fills the email and new password on `www.amazon.com/ap/register`. Retail signup starts at Amazon sign-in. Enter the account email, choose **Proceed to create an account**, and open UpSPA on the password field. Enter the email Amazon shows in the protected UpSPA sheet. UpSPA fills the password. | Open the account security entry. Leave all purchasing actions to the participant. | 200 / 200 / 404 |
| eBay | Fill the saved identifier on `signin.ebay.com`. Qualify the later password step separately. | Match email and new password on the separate signup origin. | Open the account settings origin separately. | 403 / 403 / 403 |
| D&R | Match the sign-in form's email and `#password`. | Match the registration form's email and `#passwordNew`. Leave profile and consent controls alone. | Use `/sifredegistir`. The profile page is a separate flow. | 200 / 200 / 200 |
| Proton Mail | Fill the saved username or email on the first step. Select and confirm that account in UpSPA on the later password screen. | Open `/mail/signup` and fill only the new password. Enter the same username or email on the website and in the UpSPA sheet. | Open the account security page. | 200 / 200 / 200 |
| WordPress.com | Fill the saved username or email at `/log-in`. On the password screen, select and explicitly confirm the same saved account in UpSPA. | Open `/start/account/user/`, enter the email on WordPress.com and follow its confirmation link. WordPress.com handles this passwordless signup. | Open `https://my.wordpress.com/me/security/password` to set the password on WordPress.com. | 403 / 200 / 200 |
| Turkey e-Devlet | Structural study reference only. | Registration is unavailable for this study. | The Android directory exposes no credential or navigation actions for this entry. | 200 / — / — (public login URL inspected) |
| Quora | Fill the saved email and current password on `/login`. | Open **Sign up with email** on Quora's homepage and verify the code. Touch and hold the blank password field, then tap **Autofill**. In UpSPA, enter the same verified email. UpSPA fills only the new password. | Open account settings. | 403 / 403 / 403 |
| Steam | Fill the saved account name and current password. Leave QR and Steam Guard alone. | In the password stage, enter the same Steam account name in UpSPA. UpSPA fills the generated password and its confirmation. The normal CAPTCHA and email transition still needs qualification. | Open Steam account settings. | 200 / 200 / 200 |
| Epic Games | Fill the saved email at `/id/login`. On the password screen, select and explicitly confirm the same saved email in UpSPA. | Open `/id/login`, choose **Sign Up**, complete Epic's onboarding and age check, then choose **Continue with email**. Match the email and new-password fields on the resulting form. | Open Epic's password settings. | 403 / 403 / 403 |
| Asana | Fill the saved email in `loginEmailForm`. On the password screen, select and explicitly confirm the same saved email in UpSPA. | Start at `asana.com/create-account` and verify the email. On `app.asana.com`, touch and hold the blank password field and choose **Autofill**. Enter the same verified email in UpSPA to fill the new password. | Open profile settings. | 200 / 200 / 200 |

### Returning-account password qualification

The five services below already support Autofill on the first sign-in step and
on a signup password form. Qualifying each returning-account password requires
a fresh Android Autofill request from the actual sign-in form. Capture its
exact HTTPS host, focused password field, and any account identifier evidence.
See [staged sign-in evidence](#staged-sign-in-evidence-in-chrome) and
[allowlisted form recipes](#allowlisted-form-recipes) for the device results.

| Service | What remains before the password-form capture |
| --- | --- |
| Google Account | Further account creation and password sign-in testing are deferred. Resume with an existing password-enabled study account. Compare the blank returning challenge with the password-change reauthentication challenge. The browser study distinguishes them by the continuation URL, which Android Autofill omits. The Android matcher needs an observed distinction and selected-account binding. [Google sign-in guidance](https://support.google.com/accounts/answer/76194?hl=en) |
| Adobe | The registered study account reached email verification before the password, and the code did not arrive. Complete Adobe's offered verification and capture the following password step. The captured password under **Security → Password → Change** belongs to a separate reauthentication flow. [Adobe two-step verification](https://helpx.adobe.com/account/individual/sign-in-and-security/security-and-recovery/set-up-two-step-verification.html) · [Adobe Account Access setup](https://helpx.adobe.com/account/individual/sign-in-and-security/sign-in-methods/set-up-passwordless-sign-in-with-adobe-account-access-app.html) |
| Netflix | The unpaid account setup still led to a signup link on return. Use the primary identifier of a password-enabled study account that Netflix recognizes, such as a recently canceled account. Choose **Get Help → Use password instead** and stop at the blank password field, before any membership restart. [Netflix sign-in guidance](https://help.netflix.com/en/node/311830241325668) · [Netflix membership restart](https://help.netflix.com/en/node/2070) |
| Amazon | Retail and KDP signup reached email verification without receiving a code. Continue with a verified password-enabled study account. The retail **Proceed to create an account** branch fills a newly generated password for enrollment. [Amazon sign-in options](https://digprjsurvey.amazon.com/csad/help/node/GAM5QWMWMTFCHEQT) |
| eBay | Signup Autofill already fills the email and new password. The live registration then required phone verification. Use a verified study account and select **Continue** on the published sign-in form to reach its password step. [eBay registration guide](https://www.ebay.com/help/account/account-getting-started/setup-verify?id=4191) · [eBay sign-in guide](https://www.ebay.com/help/account/signing-account/signing-account?id=4189) |

Adobe documents an alternate password-first path in its Account Access app.
The publisher's Play listing opened to the sign-in requirement in the
isolated QA emulator. With access to the Play release, stop on the blank
password form before enrollment. To qualify the website recipe, the request
must come from signed Chrome at the enrolled Adobe origin and include the
returning form and account evidence.

## Chrome Autofill policy for this study

The Chrome checkpoint uses a study-only HTTPS host policy. It requires Android API 31
or later, stable Chrome `com.android.chrome` version 135 or later, and a single
current APK signer matching the Google release certificate SHA-256
`f0fd6c5b410f25cb25c3b53346c8972fae30f8ee7411df910480ad6b2d60db83`. Chrome must
be configured to use Android's third-party Autofill service. [Chrome Autofill rollout](https://android-developers.googleblog.com/2025/02/chrome-3p-autofill-services-update.html) · [Chrome Autofill settings](https://support.google.com/chrome/answer/142893?co=GENIE.Platform%3DAndroid)

The request must contain an explicit HTTPS form host and matching HTTPS evidence
on its fields. UpSPA matches one focused form against its exact field recipe and
uses the existing one-use protected request. The record's exact enrolled origin
remains the input to password derivation. Chrome matching uses the catalog's exact
standard-port HTTPS enrolled hosts and individually approved signup hosts. Each
signup recipe binds its exact requesting host and can generate a password for
pending enrollment at the configured sign-in origin. The form check honors Android
Autofill exclusions, rejects writes to explicitly invisible inputs, and checks a reported
password length limit against the generator's configured maximum.

Apple Account and Proton Mail signup use exact mixed-host recipes. The Apple form
at `account.apple.com` receives a new password and its confirmation only in
`appleid.apple.com` fields. The Proton form at `account.proton.me` receives a new
password at that same host. Its `account-api.proton.me` identifier stays manual.
The affected request records the ordered HTTPS hosts, field IDs, focused password
ID and sole password recipient for revalidation after unlock.

When Chrome starts from its launcher icon, Android can report the
`com.google.android.apps.chrome.Main` alias as the protected activity's
caller and `org.chromium.chrome.browser.ChromeTabbedActivity` as the form
owner. The Study build accepts this pair only after verifying stock Chrome
and checking that the installed manifest declares this exact enabled alias.
The one-use authorization remains bound to the form owner and verified form.
[Android activity alias](https://developer.android.com/guide/topics/manifest/activity-alias-element)

Android's Autofill structure provides the scheme and host. The provider cannot
recover the requesting document's port or path from that structure. A form served
on a different HTTPS port of the same host can present the same identity evidence.
This is a known limitation of the study host policy. Directory navigation also
provides no evidence about a later Autofill request. [Android origin fields](https://developer.android.com/reference/android/app/assist/AssistStructure.ViewNode#getWebDomain()) · [Android framework implementation](https://github.com/aosp-mirror/platform_frameworks_base/blob/main/core/java/android/app/assist/AssistStructure.java) · [Chromium Autofill structure](https://github.com/chromium/chromium/blob/main/components/android_autofill/browser/java/src/org/chromium/components/autofill/FormData.java)

Android Credential Manager can expose an origin from an allowlisted privileged
caller. The Chromium password option inspected in this stage explicitly selects
Google Password Manager. Third-party Autofill for the HTML forms in this study
uses the Android Autofill service. [Credential Manager caller origin](https://developer.android.com/reference/androidx/credentials/provider/CallingAppInfo#getOrigin(java.lang.String)) · [Chromium provider selection](https://chromium.googlesource.com/chromium/src/+/9111d58693afac79a99b87a92387c11a56bb47b0/components/webauthn/android/java/src/org/chromium/components/webauthn/CredManHelper.java)

### Staged sign-in evidence in Chrome

On the Pixel 9 API 36 emulator with stock Chrome 158, a disposable loopback
fixture compared the password-step `FillRequest` with a fixed synthetic
account marker. Android reported the visible and hidden text inputs, but
their returned values did not match the page-provided marker. A text label
and an `input` of type `hidden` were omitted from the form structure.
[Android Autofill service guidance](https://developer.android.com/reference/android/service/autofill/AutofillService)

A separate loopback test Autofilled a synthetic identifier on the first step
and moved to the password field on the same page. All second requests carried
the first response's client state.

| What the page did to the identifier | Same Autofill field ID | Exact Autofilled value returned |
| --- | --- | --- |
| Retained the input | Yes | Yes |
| Made the same input read-only | Yes | Yes |
| Hid the same text input | Yes | Yes |
| Replaced the input with a new one containing the same value | No | No |
| Edited the value in the same input | Yes | No |

The protected Android handoff returned the same two field IDs and the same
identifier value in the first three cases. The disposable activity canceled
each handoff without returning a dataset. The fixture withheld the protected
offer when the identifier was replaced or edited.

This isolates Android's account evidence from website identity. The fixture
used HTTP loopback and the Android Study website rules still require HTTPS.
Password delivery on each live staged form requires its own two-request capture.
Qualify the exact host, form, and fields, and verify the same account at the
password request and protected handoff. Check an edited or replaced account field as a
rejection case. Keep the opaque continuation bound to the first request and
the saved account version.

On the Pixel 9 API 36 emulator's main display, stock Chrome 158 opened
`/v3/signin/identifier` using the URL configured by the Google Account directory action.
Touching the blank identifier returned an unnamed HTTPS form at
`accounts.google.com` with three ordered fields. Chrome reported the visible
`identifierId` text input named `identifier` with the `username` and `webauthn`
hints, an invisible password helper named `hiddenPassword`, and an invisible
`ca` text helper with the `off` hint. The matching recipe requires all three
fields on the exact host and assigns a fill role only to the identifier. The
enrolled origin remains `https://accounts.google.com`.

The Study build offered the protected identifier action on the live form.
With outbound requests blocked in each test tab, cancellation kept all three
fields blank and unlocking filled the exact saved synthetic identifier while
both helpers stayed blank. The test closed both tabs without submitting the
form. Gmail's landing page on the same emulator published a sign-in link at
`accounts.google.com` with `service=mail`. It reached the same identifier form.
The Study build repeated the cancellation and synthetic fill checks on that
route with outbound requests blocked. The later `Passwd` field documented by
the study registry needs separate Android evidence after the account is selected.
[Google sign-in guidance](https://support.google.com/accounts/answer/76194?hl=en) · [Qualification build and reporting](android-browser-study-parity.md#overleaf-metadata-preflight)

`testDebugUnitTest` and `testStudyUnitTest` passed 279 tests each.
`testQualificationUnitTest` passed 23, `assembleStudy` succeeded, and all eight
mobile security gates and their fixture controls passed. Temporarily allowing
`mail.google.com` to match the Google Account recipe made the exact-host test fail.

On stock Chrome 158, Google's public signup returned Android Autofill metadata
from `https://accounts.google.com` on the name and basic-information screens.
Overleaf produced callbacks before and after that metadata check. Opening the
basic-information URL in a fresh tab redirected to Google's signup error page.
In a separate device run, entering synthetic names and confirming the selected
month and gender and the exact day and year let **Next** advance from basic
information to `/lifecycle/steps/signup/username`. The check stopped before
choosing a Gmail address. Qualifying the new-password form still requires a
live Android Autofill request from the later step.

A fresh signed-out Chrome 158.0.8127.107 profile on the Pixel 9 API 36
emulator selected a Google-suggested Gmail address through the ordinary
signup screen. **Next** opened `/lifecycle/steps/signup/password` on
`https://accounts.google.com`. The page showed blank `Passwd` and
`PasswdAgain` inputs with `autocomplete=off`. The selected Gmail address
was absent from the visible page. The earlier probe produced no report on
the mobile password form. The same profile and probe reported Overleaf's
paired sign-in fields in a separate control. The test stopped before password
entry.

A follow-up on Chrome 158.0.8127.107 used **Desktop site** from the start of
signup. Focusing the blank **Confirm** field produced an Android Autofill
callback from `accounts.google.com` with both password controls eligible.
The callback omitted the address that Google collected on the preceding step
and reported a third, hidden CAPTCHA response field. The exact signup recipe
matches all three controls and fills only the two password fields for a new
pending record. The participant enters the email they chose on Google in the
protected UpSPA signup sheet.

On the Pixel 9 API 36 emulator, the regular Study APK filled both Google
password fields in Chrome Desktop site mode. A per-run HMAC confirmed that
both matched the Rust-derived password. The CAPTCHA field's fingerprint was
identical before and after, and the vault held one confirmable pending record
for `https://accounts.google.com`. A separate cancellation check left both
fields and the empty vault untouched. The tab stayed offline during the fill
and the test ended before submission.
[Google Account signup guidance](https://support.google.com/accounts/answer/27441)

For Google sign-in, two authorized test addresses each stayed at
`/v3/signin/identifier` after the normal **Next** action. Chrome displayed an
identifier-screen error and exposed no current-password control. The later
password step still needs an existing password-enabled Google test account.

On 2026-12-06, two additional authorized study addresses each reached the
same identifier error after one **Next** action in independent Chrome tabs.
The no-fill Android probe captured the exact Google HTTPS origin, the focused
`identifierId` field with `username` and `webauthn` hints, and an invisible
password helper. Neither address reached a visible password editor.

A subsequent authorized signup in stock Chrome 158 used the supplied study
profile and a disposable external address. It reached Google's
`/lifecycle/steps/signup/verifyemail` page with a blank code field. The prompt
matched the intended address. The code was absent from that signed-in Proton
mailbox's Inbox, Spam, and All Mail when checked. The account and the
sign-in password stage remain unverified.
[Google Account signup guidance](https://support.google.com/accounts/answer/27441)

A separate Chrome tab followed Google's new Gmail-address path with the
authorized profile and reached its ordinary paired new-password screen. After
that step, Google required scanning a verification QR code with a phone. The
page offered no alternate verification action, and the check stopped there.
[Google account verification guidance](https://support.google.com/accounts/answer/114129)

The maintainer deferred further Google account creation and password sign-in
qualification on 2026-12-06. The previously verified Google signup Autofill
recipe remains available for the study.

n11's `/giris-yap` groups `email` and `password` into one unnamed Chrome
form. The first request fills the email while the password is hidden. The site
reveals the password locally for an email address and retains the same input
element. A fresh Android request must carry the first protected response's
one-use continuation and report both original Autofill field IDs and the selected email.
The continuation also binds the signed Chrome activity, exact HTTPS hostname,
form name, browser version, and saved record version. UpSPA checks the protected
handoff again before filling only the password. The phone and one-time-code
paths have no recipe. [n11 sign-in](https://www.n11.com/giris-yap)

Chrome's Android form entry retains the password's initial `visibility` flag
when the page reveals it. Chrome separately reports current focusability in
the Android view structure. The n11 password recipe requires the exact
combination observed after the transition, including the focused, newly
focusable password field. [Chromium form serialization](https://github.com/chromium/chromium/blob/main/components/android_autofill/browser/java/src/org/chromium/components/autofill/FormData.java#L85-L104) · [Chromium field state](https://github.com/chromium/chromium/blob/main/components/android_autofill/browser/java/src/org/chromium/components/autofill/FormFieldData.java#L57-L62)

The [metadata probe](android-browser-study-parity.md#overleaf-metadata-preflight)
reported `IDENTIFIER_ONLY` on Proton's public `loginForm` with Chrome 158 on
the Pixel 9 API 36 emulator. The subsequent Overleaf control still reported
`LOGIN_SAME_FORM`. The 20 qualification JVM tests passed and the qualification
APK built. Removing the iframe exclusion in an isolated copy failed the Proton
regression. The Proton password screen still requires a live capture with a
disposable account. No form was submitted during this device check.

The first step on `account.proton.me` has one visible `username` field with
the `username` hint in `loginForm`. UpSPA can unlock and fill the username or
email from a saved Proton Account record, such as one enrolled through the
native Proton Mail app. Rust returns the identifier alone and Android receives
no continuation for a password request.

Proton's published web client sends the identifier to its account-type check
to select password or SSO sign-in. Its password screen creates a separate
hidden username input. On the Pixel 9 API 36 emulator, a temporary probe filled a
reserved synthetic identifier through Android Autofill in Chrome 158. The test
allowed one publisher account-type lookup, which returned HTTP 200. The blank
password step appeared in a new `loginForm` request at the same HTTPS host.
Android reported a hidden username, a focused `current-password` field, and a
new username Autofill ID. It returned neither the first response's client state
nor the exact synthetic identifier. At that checkpoint UpSPA offered only
username fill. The test ended before password entry or submission.
Overleaf produced its expected form request before and after the check.
[Proton account-type check](https://raw.githubusercontent.com/ProtonMail/WebClients/2c6b60879b9819e4cf20f9e2faab52d12ed1e5d0/applications/account/src/app/public-app/sign-in/steps/credentials/state-machine/credentialsActors.ts) · [Proton password screen](https://raw.githubusercontent.com/ProtonMail/WebClients/2c6b60879b9819e4cf20f9e2faab52d12ed1e5d0/applications/account/src/app/public-app/sign-in/steps/credentials/screens/AutoPasswordScreen.tsx)

On a follow-up with an authorized disposable Proton account, stock Chrome
158.0.8127.107 showed the blank password step without an inbox challenge. The
signed Chrome request on Pixel 9 API 36 contained one window and one
`loginForm` at `https://account.proton.me`. It contained a hidden `username`
helper followed by the visible, focused `password` field with the
`current-password` hint. Android supplied no Autofill value for the
hidden username. No password was entered or submitted during this check.

On the same Android and Chrome versions, the regular Study APK opened the
protected sheet for the exact Proton password form. Canceling at unlock or
after selecting the only saved Proton account left the current-password field
blank. Selecting the account and then confirming it in a fresh request filled
only the current-password field. A per-run HMAC verified the exact Rust-derived
password. The username helper and other inputs in the verified form stayed
unchanged. The QA tab was offline during delivery, and the test cleared the
password before reconnecting.

Both Android app variants passed 314 unit tests each, 27 fixture tests passed,
and the Study APK assembled with both native ABIs. All eight security gates
passed on tracked sources. Removing the exact Proton hostname requirement in
an isolated source copy failed the form rejection test.

The Pixel 9 API 36 device check in Chrome 158 filled the exact saved synthetic
identifier on the public first step. Cancellation left the form blank. A
pending Proton record and a saved record for another origin were both
excluded. The check cleared the field by reopening the page before submission.
Overleaf still offered protected Autofill for its paired sign-in form. Both
Android app variants passed 236 JVM tests each, the qualification suite passed
20, and the Rust mobile FFI suite passed 45. The Study APK built and passed all
eight mobile security gates and their fixture controls. Removing the hostname
check in an isolated copy failed the new rejection test. The signed native
fixture also filled both steps after separate protected unlocks on the emulator.

The later Proton password-form regression passed with 259 tests in each Android
app variant and 23 fixture qualification tests. The Study APK built, and all
eight mobile security gates and their fixture controls passed. An isolated
change allowing an identifier offer on the observed two-field password form
failed the new regression. The emulator returned to the regular Study provider
after the device checks.

The standard Box sign-in and Adobe sign-in use identifier-only delivery. On the
Pixel 9 API 36 emulator, Chrome 158 showed `login-form` at `account.box.com` with the single
`login-email` field. Box's published `app.box.com/login` link produced the same
first-step form at that separate host. The enabled recipe uses the enrolled
`account.box.com` origin. For Adobe, the Study URL and Acrobat's **Sign in**
action both reported `EmailForm` at `auth.services.adobe.com`, with the visible
`EmailPage-EmailField` and an explicitly hidden `passwd` control. Only the email
field is fillable in the Adobe recipe. Its password step still needs a separate
two-request capture.
[Box sign-in guide](https://support.box.com/hc/en-us/articles/20727423579155-Getting-Started-Box-User-Basics) · [Adobe Acrobat sign-in guide](https://helpx.adobe.com/acrobat/web/get-set-up/access-the-app/access-acrobat-on-web.html)

Device checks filled the exact saved synthetic identifier for each service and
left Adobe's hidden password field empty. Cancellation and reopening the pages
left the forms blank. UpSPA declined the matching form on `app.box.com`.
Both Android app variants passed 238 JVM tests each, the qualification suite
passed 20, and the Study APK passed all eight security gates and their fixture
controls. Adding the other Box hostname and dropping Adobe's hidden-field
requirement in an isolated copy failed both corresponding regressions.

A follow-up Study build included the pending Amazon, Adobe, and eBay
returning-sign-in matchers. The Debug and Study suites passed 410 tests each,
`:app:assembleStudy` succeeded, and all eight mobile security gates passed. On
Pixel 9 API 36 with Chrome 158.0.8127.107, the exact Adobe identifier form still
opened the protected **Fill email** action at `auth.services.adobe.com`.
Canceling returned to Chrome with the identifier and hidden password blank.
The later returning-password forms still need live device verification.

## Allowlisted form recipes

Chrome matches the named form and ordered controls from the same form node.
The listed routes are preflight entry points. Each recipe uses the site's exact
enrolled origin for the account record and credential derivation.

### Overleaf

| Preflight route | Chrome form name | First field `(id, name, type, hint)` | Second field `(id, name, type, hint)` |
| --- | --- | --- | --- |
| `/login` | `loginForm` | `email`, `email`, `email`, `username` | `password`, `password`, `password`, `current-password` |
| `/register` | `registerForm` | `email`, `email`, `email`, `username` | `password`, `password`, `password`, `new-password` |

The anonymous Overleaf pages expose these identifiers and autocomplete tokens.
They also contain a separate support form and federated sign-in choices.
The browser study's Overleaf signup policy uses 16–20 characters with uppercase
and lowercase letters and digits, and excludes spaces. The participant submits
the website form and confirms creation in UpSPA after the site accepts it.
Overleaf can reject common passwords and passwords similar to the email address.
[Overleaf sign-in](https://www.overleaf.com/login) · [Overleaf signup](https://www.overleaf.com/register) · [Overleaf login options](https://docs.overleaf.com/accounts-and-security/email-address-and-login-options/login-options)

### Additional study forms

| Site | Implemented recipes | Evidence |
| --- | --- | --- |
| Biletinial | `frmLogin` and `frmRegister` at `biletinial.com`. Signup requires the expected profile controls and fills only email and both new-password fields. The signup policy generates 16–20 uppercase and lowercase letters. | Chrome 158 filled signup and saved sign-in from a disposable QA profile. Each password field matched the same Rust derivation. [Biletinial sign-in](https://biletinial.com/tr-tr/WebLogin) · [Biletinial signup](https://biletinial.com/tr-tr/WebLogin/Register?lang=tr) |
| Stack Overflow | Both `login-form` variants at `stackoverflow.com`. The `current-password` and `new-password` hints distinguish sign-in from signup. Signup uses an email of up to 100 characters and the browser study's 16–20 character policy. | Chrome 158 filled both forms with synthetic values. The sign-in password matched the local Rust derivation. [Stack Overflow sign-in](https://stackoverflow.com/users/login) · [Stack Overflow signup](https://stackoverflow.com/users/signup) |
| D&R | Named `login` and explicitly unnamed signup at `www.dr.com.tr`. The optional anonymous hidden text and observed reCAPTCHA controls receive no field values. Signup fills only email and new password. | Chrome 158 filled both forms from a disposable QA profile. Both passwords matched the same Rust derivation. [D&R sign-in](https://www.dr.com.tr/login) · [D&R signup](https://www.dr.com.tr/uyeol) |
| GitHub | Unnamed sign-in and signup at `github.com`. The signup form has three credential controls followed by a hidden country filter and two hidden verification fields. Signup fills email and new password. The participant chooses the username. | Chrome 158 filled the synthetic email and exact Rust-derived password. Cancellation left the form blank and staged no account. [GitHub sign-in](https://github.com/login) · [GitHub signup](https://github.com/signup?source=login) |
| LinkedIn | Two explicitly unnamed forms at `www.linkedin.com`. Sign-in requires the identifier with `username` and `webauthn` hints and the paired current-password field. Signup requires the visible email and new-password fields shown together in Desktop site mode. The hidden first- and last-name fields receive no values. | The alternate sign-in offered the protected entry in Chrome 158. Desktop site signup passed a synthetic fill. [LinkedIn sign-in](https://www.linkedin.com/uas/connect/user-signin) · [LinkedIn signup](https://www.linkedin.com/signup) |
| n11 | Unnamed signup and two-step sign-in at `www.n11.com`. Signup matches the five observed controls and fills only the password. Enter the same email in UpSPA and the website during enrollment. Sign-in fills the saved email and password in separate requests. | Chrome 158 filled the exact Rust-derived synthetic password on signup. See the staged sign-in evidence below. [n11 signup](https://www.n11.com/uye-ol) · [n11 sign-in](https://www.n11.com/giris-yap) |
| eBay | Named `create-personal-account-with-email` at `signup.ebay.com` fills the email and new password. The name inputs and hidden email suggestion receive no values. Named `signin-form` at `signin.ebay.com` fills only the identifier. Both recipes use the enrolled origin `https://signin.ebay.com`. | Chrome 158 filled a synthetic signup record and the saved identifier on the first sign-in step. The later password screen still needs qualification. [eBay signup](https://signup.ebay.com/pa/crte) · [eBay sign-in](https://signin.ebay.com/signin) |
| Box | `login-form` on `/login/popup` at `account.box.com` requires the visible `login` and `password` controls and the hidden `_pw_sql` control. Personal signup requires the exact ordered full name, email, new password, and two hidden challenge controls. Only the email and appropriate password receive values. | Chrome 158 filled the synthetic email and exact Rust-derived password on both routes. Cancellation left both forms blank. [Box sign-in](https://account.box.com/login/popup) · [Box personal signup](https://account.box.com/signup/n/personal) |
| Amazon | `register` at `www.amazon.com` supports KDP and retail signup. The KDP `signIn` accordion fills the saved email and password. The sign-in forms with hidden password helpers fill the saved email. | Chrome 158 matched the Rust-derived password on both signup forms. Chrome 145 on Android 17 filled the exact saved synthetic email and Rust-derived password on the expanded KDP sign-in form. [KDP account page](https://kdp.amazon.com/signup) · [Amazon sign-in options](https://digprjsurvey.amazon.com/csad/help/node/GAM5QWMWMTFCHEQT) |
| Adobe | `Form-SignupIntroduction` at `auth.services.adobe.com`. Requires the observed email, hidden current-password auxiliary field, and new-password field, in that order. Only email and new password receive values. | Chrome 158 filled the synthetic email and exact Rust-derived password after **Create a free account** on Acrobat's web landing page. [Adobe Acrobat entry and account instructions](https://helpx.adobe.com/acrobat/web/get-set-up/access-the-app/access-acrobat-on-web.html) |
| Quora | Explicitly unnamed sign-in at `www.quora.com`. Chrome reports one synthesized form containing `email` with `username` and `password` with `current-password`. | The normal Study build offered protected sign-in and a disposable QA installation filled both fields in Chrome 158. [Quora sign-in](https://www.quora.com/login) |
| Reddit | Unnamed sign-in at `www.reddit.com`. Chrome reports the username and password from Reddit's web components together with two hidden one-time-code fields and a hidden reCAPTCHA textarea. Only the visible sign-in pair can receive values. | Chrome 158 on the Pixel 9 API 36 emulator offered protected unlock and filled a disposable QA record. [Reddit sign-in](https://www.reddit.com/login/) |
| Steam | Unnamed sign-in at `store.steampowered.com`. Requires the observed Unicode identifiers Chrome uses for both the field ID and its Autofill name. | Chrome 158 filled a synthetic account name and the exact Rust-derived password after protected unlock. Cancellation left both fields blank. [Steam sign-in](https://store.steampowered.com/login/) |
| Spotify | Unnamed sign-in at `accounts.spotify.com` with the visible `username` and `password` fields and the `username` and `current-password` hints. Protected Autofill fills an email and the saved password together. | Chrome 158 on the Pixel 9 API 36 emulator filled the selected synthetic email and exact Rust-derived password in the offline form. [Spotify sign-in](https://accounts.spotify.com/login) |
| Facebook | Named `login_form` and two measured unnamed signup layouts at `www.facebook.com`. The sign-in recipe requires the exact identifier and password, including the identifier's `username` and `webauthn` hints. Signup fills only the email and new password. | Chrome 158 filled both Desktop site forms using the same disposable record. Both passwords matched the Rust derivation. [Facebook sign-in](https://www.facebook.com/login/) · [Facebook signup](https://www.facebook.com/r.php) |
| Instagram | Unnamed sign-in and signup at `www.instagram.com`. Mobile sign-in groups the standalone `username` and `password` inputs, both with an empty HTML ID and the `on` hint. Desktop site signup matches one of two exact ordered field sets and fills only the email and new password. | Chrome 158 filled both forms using the same disposable record. Both passwords matched the Rust derivation. [Instagram sign-in](https://www.instagram.com/accounts/login/) · [Instagram signup](https://www.instagram.com/accounts/emailsignup/) |
| Netflix | Unnamed signup form at `www.netflix.com`. Accepts the exact ordered email and password fields in two observed layouts. Both controls have absent Autofill hints. | Chrome 158 filled the synthetic email and exact Rust-derived password on the Pixel 9 API 36 emulator. [Netflix signup](https://www.netflix.com/signup/regform) · [Netflix signup guide](https://help.netflix.com/en/node/112419) |

The Stack Overflow signup smoke test used a separate disposable Study profile on
the Pixel 9 API 36 emulator with Chrome 158. After protected unlock, both fields
filled. The test compared the email with the synthetic input and checked that the
password followed the configured policy. It then cleared both fields without
submitting the form. A separate synthetic saved record also went through the
public sign-in form on the same emulator and Chrome version. Protected unlock
filled the expected email and exact Rust-derived password. Reopening sign-in
cleared both fields. The tests stopped before account creation or authentication.

On the Pixel 9 API 36 emulator, Biletinial signup filled the synthetic email
and the same Rust-derived password in both password fields. Name, phone, birth
date, city, gender, consent, and CAPTCHA controls kept their defaults. UpSPA
staged a confirmable record at `https://biletinial.com`. After local-only
confirmation of that disposable record, the protected sign-in flow filled
the same email and password. Reloads cleared both forms. Neither website
form was submitted. [Biletinial signup](https://biletinial.com/tr-tr/WebLogin/Register?lang=tr) · [Biletinial sign-in](https://biletinial.com/tr-tr/WebLogin)

For LinkedIn, the updated Study APK offered the protected entry on the alternate
publisher form. Both Android app JVM suites passed 167 tests. Removing the exact
hint check in an isolated copy failed the LinkedIn regression. The eight mobile
security gates and their fixture controls passed.

The LinkedIn signup smoke test used a disposable Study profile on the Pixel 9
API 36 emulator with Chrome 158. UpSPA declined the mobile signup because its
password field was hidden. With **Desktop site** enabled, protected unlock filled
the synthetic email and a password that satisfied the browser study's 16–20
character policy. Both name fields stayed empty. The test cleared the form
without submitting and restored the original Chrome setting. LinkedIn account
creation and authentication remain unverified. The four signup regression tests
passed, and a scratch change allowing hidden passwords failed the regression.

D&R's research configuration permits six characters. Its Android signup policy
uses 8–16 characters with lowercase letters and digits, the subset supported by
the maintained encoder and the site. The recorded policy and exact enrolled
origin determine password derivation for the new Android account.

On the Pixel 9 API 36 emulator, Chrome 158 filled the synthetic email and the
exact Rust-derived password on D&R signup. Name and consent controls stayed
untouched. The anonymous hidden control kept its publisher default, and
reCAPTCHA stayed blank. The local record remained pending and confirmable at
`https://www.dr.com.tr`. QA instrumentation then confirmed the synthetic record
locally and verified that the password derived for the saved record matched the
signup value. The protected sign-in flow filled that same email and password.
Reloads cleared both forms. The test submitted neither form to D&R.
[D&R signup](https://www.dr.com.tr/uyeol) · [D&R sign-in](https://www.dr.com.tr/login)

The n11 signup check used a disposable profile in Chrome 158 on the Pixel 9
API 36 emulator. After protected unlock, the password matched the Rust
derivation and satisfied the configured policy. First name, last name, email,
phone, and consent stayed untouched. UpSPA held one confirmable pending
record for the synthetic account at `https://www.n11.com`. A reload cleared
the password. The test submitted no form data and left enrollment unconfirmed.
[n11 signup](https://www.n11.com/uye-ol)

On the Pixel 9 API 36 emulator, Chrome 158 reported the same n11 two-control
form in the first and second requests, with the password becoming visible
only in the second. A temporary protected probe verified that Android carried
the continuation, the same email field ID, and the exact autofilled synthetic
email into the password request and its protected handoff. With tab requests
blocked, the email transition made zero requests. The check stopped at the
blank password field and reloaded the page.

The disposable Study APK then filled the saved n11 email and exact Rust-derived
password on the public form in two protected requests. A one-use comparison
verified the password without printing it. Canceling the second unlock left
the password blank. UpSPA refused the password request when the email was
entered without a protected first step and when it changed after the first fill.
Reloading cleared both fields. The test ended before the website's final
sign-in action.
[n11 sign-in](https://www.n11.com/giris-yap)

On Steam's blank signup page, the named `create_account` form contained email,
email confirmation, country and challenge controls. Chrome rendered no password
field in this step. Account-name and password entry after email verification
still need qualification. [Steam signup](https://store.steampowered.com/join/) · [Steam Support](https://help.steampowered.com/en/faqs/view/1DED-79C6-0568-A72C)

A fresh check found a visible CAPTCHA and an unchecked combined age and
agreement checkbox before the email verification request. Android reported
the two blank email inputs, country selector, and hidden CAPTCHA helpers in
`create_account`. The check stopped at that page. Steam's eventual account
name is separate from the contact email entered here.

On 2026-12-06, a tester completed the visible challenge on the Pixel 9 API 36
emulator. Chrome showed a completed challenge response. Steam rejected it
when the signup form was submitted. The page stayed on the contact email form,
with email verification and password entry still unreached. A later recheck
found the same visible error, an empty challenge response and no Steam
verification message in the study inbox.

A separate inspection opened the public completion URL without a signup token
in desktop Chrome 158 with an Android user agent. The named `create_account`
form showed an editable `accountname` text field and two password fields,
`password` and `reenter_password`. All three fields advertised a maximum of
64 characters, and both password fields used `autocomplete=off`. The public
page lets QA inspect the blank form. Normal account creation still requires
Steam's challenge and email verification. [Steam signup completion](https://store.steampowered.com/join/completesignup)

On Pixel 9 API 36, stock Chrome `158.0.8127.107` reported one signed
request at the same public completion page. The exact HTTPS form contained
the account name, a hidden `choose_accountname` list, and the two visible
password fields. The participant enters the same Steam account name in
UpSPA. Valve's client accepts 3–64 ASCII letters, digits or underscores.
UpSPA leaves both account controls alone and offers only the two generated
password fields. The pending record uses the Steam Store origin and the
browser study's 16–20 character alphanumeric policy.
[Steam signup validation](https://store.fastly.steamstatic.com/public/shared/javascript/joinsteam.js)

An isolated Study build on Pixel 9 API 36 showed the protected offer on the
public completion form. Canceling left both passwords blank and created no
pending record. A fresh offline request filled the same password into both
controls, and a one-time comparison matched the shared Rust derivation.
The account name, hidden chooser and search field stayed blank. Rust
inspection verified one confirmable pending record at
`https://store.steampowered.com`. QA closed the filled tab before restoring
Wi-Fi and cellular data. Neither check submitted the Steam form.
[Chrome third-party Autofill settings](https://support.google.com/chrome/answer/142893?co=GENIE.Platform%3DAndroid)

On the Pixel 9 API 36 emulator, a disposable Study build opened protected
sign-in at the Steam Store's exact enrolled host. Canceling the first request
left both fields blank. A fresh request filled the synthetic account name
and a password that matched the local Rust derivation in a one-use comparison.
Reopening the form cleared both fields. The test stopped before submission.
[Steam Store sign-in](https://store.steampowered.com/login/)

eBay's help links its personal signup and sign-in hosts to the same account
flow. The Digital Asset Links statement at `www.ebay.com` names both exact HTTPS
hosts for credential sharing. The Android recipe uses the approved pair for
this signup form only. Chrome reported the signup suggestion as hidden and
ineligible, and the sign-in password remained hidden on the identifier step.
[eBay registration guide](https://www.ebay.com/help/account/account-getting-started/setup-verify?id=4191) · [eBay sign-in guide](https://www.ebay.com/help/account/signing-account/signing-account?id=4189) · [eBay publisher associations](https://www.ebay.com/.well-known/assetlinks.json)

On the Pixel 9 API 36 emulator, the normal Study build offered protected signup
at `signup.ebay.com`. A disposable QA installation filled a synthetic email and
a password matching the configured policy. The name fields stayed empty, and a
reload cleared the test inputs. Local QA inspection found the pending,
confirmable record only at `https://signin.ebay.com`. No form data was submitted
to eBay. The later password step still needs qualification before participant
sign-in can be tested. Both Android app suites passed 205 JVM tests each, the
qualification suite passed 13, and the Study APK and all eight security gates
passed. An isolated mutation that stored the signup origin failed the binding
regression.

A follow-up on the Pixel 9 API 36 in Chrome 158 accepted an authorized
disposable email in the usual `signin-form`. After **Continue**, the page
kept the email field visible and the password hidden. A separate signed-out
visit to the published signup URL opened eBay's security challenge at
`www.ebay.com/splashui/captcha` before the registration form. The check
stopped there. It established neither a new account nor a password request.
[eBay sign-in guide](https://www.ebay.com/help/account/signing-account/signing-account?id=4189) · [eBay registration guide](https://www.ebay.com/help/account/account-getting-started/setup-verify?id=4191)

On 2026-12-06, the UK help center's personal-registration link opened
`signup.ebay.co.uk/pa/crte` in stock Chrome on the Pixel 9 API 36 emulator.
It redirected to `www.ebay.co.uk/splashui/captcha` before the registration
form. The check stopped at the challenge without entering account details.
This route left the eBay.com returning-account password step unqualified.
[eBay UK personal registration guide](https://www.ebay.co.uk/help/account/signing-ebay-account/signing-ebay-account?id=4191)

On a separate Pixel 9 API 36 emulator, the eBay.com personal registration
form at `signup.ebay.com/pa/crte` rendered all four fields. After one authorized
disposable signup submission, eBay replaced it with the
`create-personal-account-with-phone-verify` form. Its phone input stayed blank,
and the SMS-code action was disabled until a phone number was entered. The
public form exposed no email verification or skip action. The registration
session stopped there. A separate eBay.com sign-in opened the site's security
challenge before any identifier or password could be entered.
[eBay.com registration guide](https://www.ebay.com/help/account/account-getting-started/setup-verify?id=4191)

For Reddit, the normal Study APK opened the protected sign-in sheet on the blank
page. A separate QA installation filled the expected synthetic identifier and a
password of the configured length. Both one-time-code fields remained empty and a
reload cleared both sign-in fields. The test submitted no form data. Participant
enrollment and authentication still need live account testing. Each Android app
suite passed 193 JVM tests, the qualification suite passed 13, and the Study APK
built. All eight mobile security gates and their fixture controls passed. An
isolated change that accepted a visible CAPTCHA failed the new regression test.

For Quora, the site’s public **Login** action opened `/login`. On the Pixel 9
API 36 emulator, the normal Study APK offered protected unlock on the blank
pair and a disposable QA installation filled the expected synthetic identifier
and a password of the configured length. Reloading cleared both fields. No
form data was submitted. Both Android app variants passed 207 JVM tests each,
the qualification suite passed 13, and the Study APK and all eight security
gates passed. Changing an expressly empty form-name requirement to allow missing
names failed the scratch regression.

For Instagram, the Pixel 9 API 36 emulator reported exactly two eligible
fields in a synthesized Chrome 158 form. The regular Study build offered
protected sign-in for `www.instagram.com`. A separate QA profile filled the
synthetic account identifier and the exact Rust-derived password. Reloading
cleared both controls. The test submitted no form and used a locally seeded
record. Both Android app suites passed 211 tests at this checkpoint. A scratch change
that ignored the hidden-password check failed the new regression.
[Instagram sign-in](https://www.instagram.com/accounts/login/)

Instagram opens an identifier-only signup step in mobile Chrome. On the signup
site, turn on **Desktop site** in Chrome and reopen the signup link. Chrome groups
email, new password, full name, username and the language selector in one unnamed
form. The recipe requires the complete ordered group and recognizes two observed
sets of field IDs. UpSPA fills the email and generated password and stages a
record at `https://www.instagram.com` for confirmation after signup. The
participant supplies their full name and username and can change the language.
Turn **Desktop site** off before using the mobile sign-in recipe.
[Instagram signup](https://www.instagram.com/accounts/emailsignup/)

On the Pixel 9 API 36 emulator, a disposable Study build filled the synthetic
email and exact Rust-derived password in Chrome 158. Name, username and the
language selection stayed untouched. After confirming the pending record
locally, the same record filled the mobile sign-in. Reloading cleared each
form. The test submitted neither form. Website account creation and live
authentication still need verification. The debug and Study suites passed 215
JVM tests each, the qualification suite passed 17, and the Study APK built.
Removing the exact-host check in an isolated copy failed the alias-rejection
test. All eight mobile security gates passed with their fixture controls.

For Facebook on the web, turn on **Desktop site** in Chrome and reopen the
signup or sign-in link. In mobile mode, these links redirected to
`m.facebook.com`, which is outside the qualified recipe. In Desktop site
mode, Chrome reported the four signup text and password controls in one
unnamed form. The recipe requires one complete observed layout, preserves the
enrolled origin `https://www.facebook.com`, and leaves the first and last name,
birthday, gender, and consent controls to the participant.
[Facebook signup](https://www.facebook.com/r.php) · [Facebook sign-in](https://www.facebook.com/login/)

On the Pixel 9 API 36 emulator, Chrome 158 filled synthetic signup, left the
other controls untouched, and cleared both credential fields after reloading.
After local confirmation of the disposable record, Desktop site sign-in filled
the same email and exact Rust-derived password. Reloading cleared both inputs.
The test submitted neither form. Website account creation and live authentication
still need verification. Both Android app variants passed 220 JVM tests, the
qualification suite passed 17, and the Study APK built. Removing the signup
hostname check in an isolated copy failed the alias-rejection regression. All
eight mobile security gates and their fixture controls passed.

Netflix signup opens the public registration sequence. Continue through the
plan and introductory screens in mobile Chrome until **Create a password to
start your membership** shows blank email and password fields. UpSPA uses the
browser study's 16–20 character policy with uppercase and lowercase letters
and digits. The recipe requires the complete field-ID pair from the initial
navigation or the reloaded page. The language selector is outside the
credential form. Account submission, verification, and payment are separate
participant actions.
[Netflix signup](https://www.netflix.com/signup/regform)

On the Pixel 9 API 36 emulator, a disposable Study installation filled both
layouts with a synthetic email and the exact Rust-derived password. The
language selection stayed untouched. Both runs left a pending record at
`https://www.netflix.com` and cleared the credential fields after reloading.
On the regular Study build, canceling protected signup left the reloaded form
empty. The tests stopped before account submission or payment. Both Android
app variants passed 224 JVM tests, the qualification suite passed 17, and all
eight mobile security gates and their fixture controls passed. Removing the
hostname check in an isolated copy failed the alias-rejection regression.

Account settings and password changes still need coverage. The initial
Netflix and WordPress.com sign-in screens both include a password input
before the user can enter a password. Chrome 158 reported the WordPress.com
password as initially invisible. It marked the Netflix password as eligible,
but the page's hit test could only reach the identifier. Android reported
the focused `userLoginId` and the unfocused `password` control together in an
unnamed HTTPS form at `www.netflix.com`. The Netflix recipe checks the exact
form and opens **Fill email or phone number** on the identifier. The password
control has no fill role and the request issues no password continuation.

On 2026-12-05, stock Chrome 158.0.8127.107 on a disposable Pixel 9 API 36
emulator opened the real sign-in form in two fresh tabs. The test blocked
outbound requests and put each tab offline before focusing the identifier.
The protected sheet showed `www.netflix.com`. Direct DOM checks found
both fields blank after canceling. Unlock filled the exact saved synthetic
email and left the password blank. The test closed both tabs before
**Continue**.

Netflix documents **Use password instead** after the participant continues
with a primary email or phone number. It sends a sign-in code at that stage
even when the user later chooses password sign-in. The password step needs
its own live form and account-binding checks.
[Netflix sign-in guide](https://help.netflix.com/en/node/311830241325668)

The anonymous Netflix login client advertises a generic password input
component. The browser-study adapter's generic password selector can also
match the helper on the first screen. Neither source establishes the later
Android form or its account value. To qualify it, reach **Get Help → Use
password instead** with a recognized primary account and capture the blank
focused field, its form and HTTPS host, and whether Android supplies the
account identifier. The capture does not require a password submission.
[Netflix's sign-in page](https://www.netflix.com/login)

A follow-up Chrome 158 test at `/tr-en/login` advanced once with an authorized
study address. Netflix opened **Review to continue** with a marketing opt-out
and no editable password field. **Get Help** offered support links. The test
stopped at the review page. A later test needs a registered study account and
the documented password sign-in route.

On 2026-12-06, stock Chrome on a separate Pixel 9 API 36 emulator opened
Netflix's normal Android website signup and reached the email and password
form before payment. The disposable credential form was submitted once.
The page remained on the same form with no account confirmation, verification
prompt, or payment step. A fresh visit to the official account area returned
to signed-out sign-in. The test established no active Netflix account and
started no subscription. The existing signup Autofill qualification is
independent of this account-creation check.
[Netflix Android signup guidance](https://help.netflix.com/en/node/112419)

In a follow-up on Pixel 9 API 36, Chrome Desktop site mode reached **Review
to continue** after entering an authorized study email. The test opted out
of marketing and continued. Netflix sent a signup link to the verified test
mailbox. Opening the publisher link reached a signed-in Netflix homepage
with a **Finish Sign-Up** action. The test stopped before that action or any
paid step. After signing out and entering the verified email on the normal
Chrome sign-in page, Netflix again sent a signup link. Its **Get Help** menu
did not expose a password setup or password sign-in option in that session.
A password-enabled Netflix account is still needed for the sign-in capture.
[Netflix signup-link and password guidance](https://help.netflix.com/en/node/529303577956964)

Netflix documents an alternate test route. A new account started through
**Profile Transfer** can sign in with an email and password before the
transfer is finished. This would require an authorized existing study
membership with an eligible disposable profile and profile transfers enabled.
For Autofill qualification, stop the transfer setup before billing and
capture the blank sign-in password field in a fresh Chrome session. This route
has not been exercised on the study emulator.
[Netflix profile transfer guidance](https://help.netflix.com/en/node/122698)

A separate disposable signup submitted the email and a test password on
`/signup/regform` in Chrome 158 on Pixel 9 API 36. Netflix advanced to a
payment step. After clearing the disposable Netflix session, entering the
same email on `/tr-en/login` triggered a signup link, and **Get Help** showed
support actions with no password option. The test ended before entering any
payment details. The returning-account password form remains unqualified.
[Netflix signup guidance](https://help.netflix.com/en/node/112419) · [Netflix sign-in guidance](https://help.netflix.com/en/node/311830241325668)

The public Tudum sign-in uses Netflix's normal login with a Tudum return
destination. The public TV entry prompts for a device activation code.
Neither entry supplies an independent password form for a new account.
[Tudum](https://www.netflix.com/tudum) · [Netflix TV sign-in](https://www.netflix.com/tv2)

Both app variants passed 281 unit tests each and the fixture qualification
suite passed 24. The Study APK built. All eight mobile security gates and
their fixture controls passed. Assigning a password role to the initial
control in an isolated build failed the new regression. The focused test
passed after restoring the identifier-only recipe.

The alternate WordPress.com `/wp-login.php` redirected to the same identifier
step at `/log-in`. The publisher's signup guide describes email, username and
password fields. On Pixel 9 API 36 with stock Chrome `158.0.8127.107`, its
`/start` link redirected to the browser study's `/setup/onboarding/user`
alternative. The only blank editable field was `signup-email`. No password
editor appeared, and the public form was left unsubmitted.
The publisher's source selects passwordless registration for the user step.
Submitting this form can create an account and send an activation email. Any
later password creation and the existing-account password sign-in step require
separate qualification. [WordPress.com signup guide](https://wordpress.com/support/create-multiple-websites/#sign-up-to-wordpress-com) · [WordPress.com user step](https://github.com/Automattic/wp-calypso/blob/trunk/client/signup/steps/user/index.jsx#L507) · [Passwordless account creation](https://github.com/Automattic/wp-calypso/blob/trunk/client/blocks/signup-form/passwordless.jsx#L97)

WooCommerce's marketplace guide describes a WordPress.com registration
form with a password. An anonymous request to the official marketplace
login redirected to WordPress.com with WooCommerce's production OAuth
client and no signup override. WordPress.com returned HTTP 403 after
the redirect. The pinned Calypso source routes that client to
`/start/wpcc` and uses the shared passwordless user step. This supplies
routing evidence only. The first-password flow still needs a request
that identifies the account and distinguishes initial setup.
[WooCommerce marketplace guide](https://woocommerce.com/document/log-into-woocommerce-com-with-wordpress-com/) · [Calypso signup routing](https://github.com/Automattic/wp-calypso/blob/88abd02d27c34bd433aa50c01b794e05526e06aa/client/lib/login/index.js#L120-L130) · [Calypso passwordless user step](https://github.com/Automattic/wp-calypso/blob/88abd02d27c34bd433aa50c01b794e05526e06aa/client/signup/steps/user/index.jsx#L559-L604)

On Android 17 with signed Chrome `145.0.7632.218`, Akismet's **Log in →
Create an account** reached `wordpress.com/start/account/user-social`
with only the blank `signup-email` input. Gravatar's **Get Started Now**
reached `wordpress.com/log-in/link` with only `usernameOrEmail`.
Neither public form exposed a password input, and the checks submitted
no user data. [Akismet account guide](https://akismet.com/support/account-management/log-into-account/) · [Gravatar signup guide](https://support.gravatar.com/basic/account-signup/)

The WordPress.com invitation guide describes password instructions for new
users. The pinned hosted-site invitation component sets `isPasswordless`,
prefills the invited email, and hides the username. The P2 invitation
component also sets `isPasswordless`. The signup form in either invitation
flow has no first-password field. The legacy `/signup/` entries on
`signup.wordpress.com` and `en.wordpress.com` redirected to the already
checked `/start` flow. This check sent no invitations.
[WordPress.com invite guide](https://wordpress.com/support/invite-people/#add-users-to-your-site) · [Hosted-site invitation source](https://github.com/Automattic/wp-calypso/blob/88abd02d27c34bd433aa50c01b794e05526e06aa/client/my-sites/invites/invite-accept-logged-out/index.jsx#L239-L255) · [P2 invitation source](https://github.com/Automattic/wp-calypso/blob/88abd02d27c34bd433aa50c01b794e05526e06aa/client/my-sites/invites/p2/invite-accept-logged-out.jsx#L23-L33)

The pinned WordPress Studio browser flow recognizes its production OAuth
client and creates new accounts by sending an activation link to the entered
email. Its password option opens ordinary sign-in for an existing account.
Source inspection found no first-password editor in that enrollment flow.
[Studio OAuth client](https://github.com/Automattic/wp-calypso/blob/88abd02d27c34bd433aa50c01b794e05526e06aa/client/lib/oauth2-clients.js#L78-L81) · [Studio enrollment form](https://github.com/Automattic/wp-calypso/blob/88abd02d27c34bd433aa50c01b794e05526e06aa/client/login/magic-login/index.jsx#L287-L324)

A follow-up on the official `/log-in` form advanced once with an authorized
study address. WordPress.com reported **User does not exist** and kept the
password hidden and blank. The test stopped at that message. A registered
WordPress.com study account is needed to reach its password step.

The official account-only entry `/start/account/user/` redirected to
`/start/account/user-social`. Chrome displayed only the email field for the
standalone signup. The authorized test submitted that stage once and reached
the WordPress.com homepage. A fresh attempt on 2026-12-06 delivered an
official confirmation email. The test confirmed the disposable account
without publishing a site, then used the publisher's password reset flow to
set its first password. The live email-only signup sequence itself showed
no new-password control.
[WordPress.com email confirmation](https://wordpress.com/support/confirm-your-email-address/)

The publisher's separate password settings link at
`https://my.wordpress.com/me/security/password` redirected both signed-out
Chrome 158 test sessions to the WordPress.com sign-in form. The test requested
one sign-in email for an existing disposable account and found only an older
matching message in the test inbox. The authenticated settings form and its
Android Autofill request still need qualification.
[WordPress.com password setup](https://wordpress.com/support/passwords/) · [WordPress.com email sign-in](https://wordpress.com/support/login-link/)

A separate disposable address followed the account-only route on the same
date. WordPress.com redirected the browser to `/log-in` with the address
prefilled, then to `/log-in/link` after Continue. The page reported that a
sign-in link had been sent. No matching message appeared in the test inbox
during the check. No password editor appeared in either stage.

After setting a password, the disposable account reached the blank
current-password field on `https://wordpress.com/log-in` in stock Chrome
`158.0.8127.107` on Pixel 9 API 36. Android reported one unnamed HTTPS form
with an invisible `usernameOrEmail` input and the focused `password` input.
The hidden identifier had no Autofill value. A second check selected a
temporary email-only dataset on the first step. The later password request
carried neither the first request's client state nor the account value. The
probe left the password blank. UpSPA uses a fresh password request and asks
the participant to confirm the WordPress.com username or email before filling.
[WordPress.com password sign-in](https://wordpress.com/support/log-in-to-wordpress-com/) · [WordPress.com password setup](https://wordpress.com/support/passwords/)

On Pixel 9 API 36 with Chrome `158.0.8127.107`, the isolated Study build
required selection followed by confirmation even with one matching WordPress.com
account. Cancellation left the password blank. A fresh request filled the
exact Rust-derived password and preserved the entered identifier. Wi-Fi
and mobile data were disabled during both requests. The test closed the
filled tab before restoring connectivity.

The public `/wp-login.php?action=register` and `/wp-signup.php` entries also
redirected to `/start`. The pinned publisher source uses an email-only
passwordless submit for both the legacy account step and the email layouts of
the onboarding step. These routes supplied no signup password editor.
[Legacy signup source](https://github.com/Automattic/wp-calypso/blob/dc1045278497074332c23d3e882d2233c92201a1/client/signup/steps/user/index.jsx#L559-L593) · [Onboarding signup source](https://github.com/Automattic/wp-calypso/blob/dc1045278497074332c23d3e882d2233c92201a1/client/blocks/signup-form/signup-form-social-first.tsx#L243-L272)

The Study website card opens the tested account-only `/start/account/user/`
entry. After following the email confirmation link, the participant can use
**Open account settings in Chrome** to set a password on WordPress.com.
The publisher's current signup component uses its passwordless email form.
Both versions of the authenticated account dashboard use one new-password
control and submit the same account settings update for a first password
and later changes. The publisher also offers a separate recovery flow for
any account. The existing qualified password sign-in remains available.
On Pixel 9 API 36 with signed Chrome 158, a fresh email-only account opened
the authenticated password settings. The probe received one window and one
context with an unnamed form at `https://my.wordpress.com`. Its only
field was the focused blank password, with no Autofill hint or identifier.
After WordPress set the account's first password with its built-in
generator, the same blank settings view produced the same observed request
structure. The no-fill probe returned no dataset in both cases. The settings
editor validates passwords remotely as they change. UpSPA leaves the settings
field for the participant. Generated first-password Autofill needs a
trustworthy account identifier and a signal that distinguishes first setup.
The regular Study APK opened the exact settings URL from the website
card, declined the signed settings request and left the password blank.
[Signup component](https://github.com/Automattic/wp-calypso/blob/e1ac9359d3cbce78ca6af0790cb3b7b70dd4e78a/client/blocks/signup-form/index.jsx#L751-L812) · [Dashboard password settings](https://github.com/Automattic/wp-calypso/blob/e1ac9359d3cbce78ca6af0790cb3b7b70dd4e78a/client/dashboard/me/security-password/index.tsx#L22-L81) · [Legacy password settings](https://github.com/Automattic/wp-calypso/blob/e1ac9359d3cbce78ca6af0790cb3b7b70dd4e78a/client/me/account-password/index.jsx#L109-L152) · [Password recovery](https://wordpress.com/support/passwords/#reset-a-lost-password)

The tested first-password link opened `resetpassform` at `wordpress.com`.
The form identifies its account in the HTML-hidden `user_login` field.
Chromium excludes HTML-hidden inputs from Autofill form extraction. The
reset form also serves existing accounts, so UpSPA cannot tell from the
form whether it is setting the first password or replacing one. A later
password setup flow needs an account identifier that the publisher exposes
in a verified Android Autofill request.
[WordPress reset form](https://github.com/WordPress/wordpress-develop/blob/trunk/src/wp-login.php#L919-L970) · [Chromium field extraction](https://github.com/chromium/chromium/blob/main/components/autofill/content/renderer/form_autofill_util.cc#L2247-L2307)

Jetpack 28.1 offers a native password editor under **Me → Account Settings**.
The username and email appear in the settings preferences. The password
dialog is separate, and its callback updates the active account using the
new password alone. The same action sets or replaces a password. This
route supplies neither the account identifier in the password dialog nor
a distinct first-password action for Study signup.
[Jetpack account settings](https://github.com/wordpress-mobile/WordPress-Android/blob/28.1/WordPress/src/main/java/org/wordpress/android/ui/prefs/accountsettings/AccountSettingsFragment.kt#L240-L255) · [Password editor](https://github.com/wordpress-mobile/WordPress-Android/blob/28.1/WordPress/src/main/java/org/wordpress/android/ui/prefs/SummaryEditTextPreference.java#L105) · [Password update](https://github.com/wordpress-mobile/WordPress-Android/blob/28.1/WordPress/src/main/java/org/wordpress/android/ui/prefs/accountsettings/usecase/PushAccountSettingsUseCase.kt#L46-L49)

The Epic Games and WordPress.com identifier steps each appear as an unnamed
Chrome form with the identifier and a password control. The password still
carries the initial `visibility=invisible` metadata even though Chrome reports
it as focusable. Epic's password sits outside the viewport on the initial page.
UpSPA matches each exact two-control structure and delivers only the saved
identifier. The initial recipes issue no password continuation. Epic's client
checks whether the email belongs to an account before it advances. The
WordPress.com client requests the account's authentication options before it
chooses between password and passwordless sign-in. Qualifying either later step
requires a disposable account that can reach a blank password prompt.
[Epic sign-in guide](https://www.epicgames.com/help/c-45487929/c-40721840/a26578797) · [WordPress.com account lookup source](https://github.com/Automattic/wp-calypso/blob/trunk/client/state/data-layer/wpcom/users/auth-options/index.js)

On the Pixel 9 API 36 emulator, the protected entry was offered on both public
sign-in pages in Chrome 158. Canceling kept both fields empty. The Epic Games
Store and WordPress apps each opened the corresponding Chrome Custom Tab and
filled the exact saved synthetic identifier. Both password fields stayed blank.
The tests closed the tabs before continuing to the account checks.

Epic's guided signup begins at `https://www.epicgames.com/id/login`. The test
selected **Sign Up**, answered **No** when asked about previous play, completed
the age screen, and selected **Continue with email**. In stock Chrome
158.0.8127.107 on Pixel 9 API 36, Android reported an unnamed form at
`www.epicgames.com` with the ordered `email`, `name`, `lastName`, `password`, and
`displayName` inputs. The recipe authorizes the email and new password only.
The other fields help identify the form. The participant supplies profile
details, reviews the terms and submits the form. UpSPA uses the browser study's
16–20 character policy and keeps the saved record bound to
`https://www.epicgames.com`. The form capture used a synthetic age and blocked
outbound form submissions.
[Epic signup guide](https://www.epicgames.com/help/c-45487929/a22838604)

The disposable Study build opened the protected sheet with the verified
`www.epicgames.com` hostname. After unlocking and selecting a prepared pending
signup, Android filled the synthetic email and the exact Rust-derived password
in Chrome. The browser check confirmed that the profile and consent fields
stayed unchanged. The local record was confirmable and remained tied to
`https://www.epicgames.com`. The test closed the tab with outbound submissions
blocked.

On 2026-12-05, the standard Study APK on a disposable Pixel 9 API 36
opened signup through **Add account → Create a website account → Epic Games →
Open signup in Chrome**. The guarded test completed the age screen with a
synthetic date and took Chrome 158.0.8127.107 offline before focusing the
blank signup form. Canceling the protected sheet left the fields, consent
choices and vault unchanged.

In a fresh tab, protected unlock opened the new account details and password
settings. **Fill out the form** delivered the reserved synthetic email and
the exact Rust-derived password. A per-run HMAC verified the password
against the shared engine. The name, display name and consent choices
stayed unchanged. The vault held one new confirmable pending record at
`https://www.epicgames.com`; the nine existing records matched their pretest
fingerprint. The test closed the tab before signup submission.
[Epic Games Store Custom Tab verification](android-browser-study-parity.md#epic-games-store-browser-handoff)

On 2026-12-05, a separate live enrollment in stock Chrome 158.0.8127.107
on a disposable Pixel 9 API 36 emulator followed the same guided route.
After submitting the form with an authorized study email and optional marketing
mail disabled, Epic showed six blank email verification code inputs at
`https://www.epicgames.com/id/register`. The check stopped at email verification,
pending entry of the code through the emulator. Epic's documented flow completes
enrollment after verification and the platform-linking choice. Qualifying password
sign-in still requires observing the blank password step for the verified account
and checking whether Android Autofill retains the exact email binding.
[Epic enrollment guide](https://www.epicgames.com/help/c-45487929/a22838604) · [Epic sign-in guide](https://www.epicgames.com/help/c-45487929/c-40721840/a26578797)

A second disposable Pixel 9 API 36 emulator used a fresh, signed-out Chrome
158.0.8127.107 profile to try the same study email at `/id/login`. Android
Autofill reported the focused email and an invisible password field on the
initial form. The test approved an email-only Autofill dataset. After
**Continue**, Epic reported **No account found** and stayed on the email step.
The test reached no password screen and submitted no password. It left the
original signup session open for email verification.

On 2026-12-06, a new disposable Epic account completed email verification. In
stock Chrome 158.0.8127.107 on Pixel 9 API 36, a signed-out profile used a
protected QA dataset to fill only that account's email, then continued to the
blank password step at `https://www.epicgames.com/id/login`. Android sent a fresh
single-window request for the exact HTTPS hostname and unnamed form. The ordered
`email` and `password` nodes remained present, with `username` and
`current-password` hints and a maximum length of 1000 for each field. Android
reported the email as visible and unfocused even though the page no longer showed
an editable email field. The password was focused.

The same browser component received the password request in the same tab and
session. The framework provided different form and field IDs, omitted the client
state token, and withheld the email's value. The email-only dataset was the
positive control. The follow-up probe preserved the blank password field and
returned no Autofill data because it could not bind the request to the same
account.

UpSPA now offers account confirmation on that exact password form. When Chrome
withholds the identifier's value, UpSPA shows saved Epic Games emails and
requires selection followed by confirmation even with one matching record. The
request must have the password field focused. Only the password is fillable, and
the derivation stays bound to `https://www.epicgames.com`. In stock Chrome 158 on
Pixel 9 API 36, canceling after account selection left the blank password and
readonly email unchanged. Confirming filled the exact Rust-derived password and
preserved the email. Wi-Fi and mobile data were off for both checks. The tab
closed before sending a password to Epic Games.

Both app JVM variants passed 361 tests. The fixture qualification suite passed
27 tests, the signed Study and qualification APKs assembled, and all eight
security gates passed with their seeded controls. Changing the Epic email
field's expected maximum length in an isolated source copy failed the
returning-sign-in regression. The browser delivery used the same Study source
with a separate application ID to isolate its vault.

Spotify's public signup entry showed only an email field. The signup client
posts the entered email to its account validation and address reachability
endpoints before continuing to the password step. Both checks returned HTTP
400 for a reserved synthetic address on the Pixel 9 API 36 emulator. Chrome
stayed on the email step, with outbound account submissions blocked. The later
password form still needs device evidence from a disposable study address.
The browser study policy also uses any letter and either a digit or a symbol.
The maintained encoder represents required character classes individually.
Spotify's native Android sign-in qualification covers the first email step.
[Spotify signup](https://www.spotify.com/signup) · [Spotify signup client](https://www-growth.scdn.co/_next/static/chunks/pages/%5Blocale%5D/signup-7b736c00ee8cbd20.js) · [Native app coverage](android-browser-study-parity.md#native-app-coverage)

The signup client starts its reachability check after the participant enters an
address, before **Next**. A second Chrome 158 test allowed only the two email
checks once the blank signup page loaded. With an address at the reserved
`example.com` domain, account validation returned HTTP 200 and reachability
returned HTTP 400. Android Autofill still reported just the focused email field.
The Overleaf control returned its expected sign-in callback before and after
the check, and the original Autofill provider was restored.
[Spotify signup client](https://www-growth.scdn.co/_next/static/chunks/pages/%5Blocale%5D/signup-7b736c00ee8cbd20.js) · [IANA example domains](https://www.iana.org/help/example-domains)

On 2026-12-05, both Spotify email checks returned HTTP 200 for an authorized
study inbox in Chrome 158.0.8127.107 on an isolated Pixel 9 API 36 emulator.
After **Next**, the same HTTPS host reported an unnamed form with two fields.
Android Autofill reported `username` as an invisible email field and
`new-password` as a visible, focused password field. Desktop Chrome showed
that the hidden email control retained the validated address in the DOM.
The Android probe recorded field metadata and issued no dataset. The Overleaf
control produced the expected login callback before and after Spotify.

A second device run approved a one-use Android Autofill dataset for the
authorized email only. The page accepted that exact email and opened the same
blank password step. The new Android request still identified the same signed
Chrome activity and HTTPS host. Both the form and email Autofill IDs changed.
The request did not carry the previous client state, and the hidden field did not
provide the exact nonempty email through Android Autofill. Both checks ended
before account creation.
[Spotify signup](https://www.spotify.com/signup)

The standalone password recipe uses the exact `www.spotify.com` form and fills
only the visible new password. The participant re-enters the same email in
UpSPA because Android withholds the email from the earlier step. The vault
record uses `https://accounts.spotify.com` for sign-in and derivation. Spotify's
publisher statements identify these two exact sites for credential sharing.
Spotify's browser-study policy accepts any letter and either a digit or a symbol.
The maintained Rust encoder has separate required character classes. New Android
records use an allowed 10–20-character lowercase-and-digit policy. These records
carry that policy for later derivation.
[Signup-host statement](https://www.spotify.com/.well-known/assetlinks.json) · [Sign-in-host statement](https://accounts.spotify.com/.well-known/assetlinks.json)

On the Pixel 9 API 36 emulator with signed Chrome 158.0.8127.107, the regular
Study APK offered UpSPA on the live blank Spotify password form. Canceling
left the password blank and the vault empty. In a fresh tab, the test entered
the same authorized study email on Spotify and in the protected UpSPA sheet.
Only the new password was filled, the hidden email was unchanged, and a one-run
HMAC matched the canonical Rust password. The vault contained one confirmable
pending record for that email with the exact policy. The test closed the tab
with outgoing requests still paused. Spotify account submission and sign-in
password delivery remain outside this check.

Chrome 158.0.8127.107 on the Pixel 9 API 36 emulator showed the same editable
`username` field with `autocomplete=username` at both Spotify's `/login` and
`/en/login`. The web player home page showed no credential form. Asana's
`/-/login` showed an email input named `e` in `loginEmailForm`, also with
`autocomplete=username`. These checks inspected the public pages with blank
fields. Qualifying either sign-in requires observing the password screen reached
by a disposable account and verifying how it retains the selected identifier.
[Spotify account sign-in](https://accounts.spotify.com/login) · [Asana sign-in](https://app.asana.com/-/login)

Android Autofill reported Spotify's unnamed HTTPS form at
`accounts.spotify.com` with one focused text field. Chrome reported
`username` as its ID, name, and hint. Spotify requires email sign-in from
2026-09-01, so the recipe opens **Fill email** and offers saved email-shaped
identifiers enrolled at the exact same origin. Legacy username records remain
in the Study vault and are excluded from this Autofill request.
[Spotify sign-in change](https://support.spotify.com/us/article/changing-how-you-log-into-spotify/) · [Spotify sign-in change for Türkiye](https://support.spotify.com/tr-en/article/changing-how-you-log-into-spotify/)

On 2026-12-05, stock Chrome 158.0.8127.107 on a disposable Pixel 9 API 36
emulator loaded Spotify's real `/login` entry. After blocking outbound requests
and switching the tab offline, the Study profile held both a synthetic email
and a legacy username. The protected **Fill email** sheet showed
`accounts.spotify.com`. Cancel left the page blank. Unlock filled the exact
saved email, and the password fields stayed untouched. The test closed the
tabs without submitting the form. This qualified the initial identifier step.

On 2026-12-06, the authorized Spotify study account reached the email-code
step after **Continue** in signed Chrome 158 on two Pixel 9 API 36
emulators. **Log in with a password** returned to an unnamed form at
`accounts.spotify.com`. Browser inspection found an editable `username` input
containing the exact study email and an editable, blank `password` input with
`current-password` autocomplete. The manual Android Autofill action reported
both fields with exact HTTPS evidence at `accounts.spotify.com` and the
password field focused. The second Android window was the framework floating
toolbar. For this exact form in stock Chrome on Android 16, UpSPA validates the
toolbar's bounds, compiled marker and lack of editable or web content. It
binds the request to the focused password field. The exact Quora and Asana
signup forms also allow that verified toolbar, with the new-password field focused.

The regular signed Study APK showed `accounts.spotify.com` in the protected
prompt and Cancel returned to Chrome with the password field blank. On the
isolated emulator, the form went offline before unlock and received both the
exact synthetic email and a password that matched the local Rust derivation
in a one-use comparison. The test closed the offline tab without submitting.
The native Spotify app also supports password Autofill with explicit account
confirmation. [Spotify native sign-in verification](android-browser-study-parity.md#spotify-and-instagram-play-releases)

On the same emulator Android Autofill reported one field in Asana's
`loginEmailForm`. The form and focused `lui_0` input both reported HTTPS and
`app.asana.com`. The recipe fills only a saved email for
`https://app.asana.com` and issues no automatic password continuation.

A disposable Study profile filled the exact saved synthetic email on the real
Asana page in Chrome 158. A separate cancellation left the field blank. The
test stopped before **Continue**. The Overleaf sign-in control passed before
and after the Asana check. Both Android app variants passed 247 JVM tests and
the qualification suite passed 20. The confirmed Study APK was installed on
the Pixel 9 using incremental installation. All eight security gates and
their controls passed. Changing the Asana hostname in an isolated source copy
failed the form-recipe regression.

The individual Asana signup route at `https://asana.com/create-account` reported
one unnamed HTTPS form with a visible, focused `email-input` field, name `email`,
type `email`, and empty Autofill hints in Chrome 158. The ordinary email advance
opened `/thankyou` and displayed a six-digit email verification field with
`autocomplete=one-time-code`. The check stopped at the blank verification field.
[Asana account signup guide](https://help.asana.com/s/article/your-asana-account?language=en_US)

The first two challenges did not deliver a message during the checks. A fresh
request on 2026-12-06 delivered the code, which opened
`https://app.asana.com/app/asana/-/register`. Stock Chrome `158.0.8127.107`
reported an exact HTTPS `dialog_form` with the hidden email, visible name and
focused password fields. UpSPA asks for the same verified email and uses the
browser study's 16–20-character alphanumeric policy. The new password is the
only value sent to the form.

On Pixel 9 API 36, cancellation left the password blank and the disposable
vault empty. A new protected request filled the exact Rust-derived password
while the tab was offline and left the email and name fields unchanged. A
one-use comparison verified the password and the pending signup record. The
test closed the tab before final registration submission.

Both Android app variants passed 356 unit tests each and the fixture
qualification suite passed 27. The Study APK built. All eight mobile security
gates and their fixture controls passed on isolated tracked sources. Making
the name field fillable in an isolated copy failed two signup regressions.

A separate disposable registration completed through Asana's email
verification link. The same account reached the blank sign-in password field
in a fresh Chrome `158.0.8127.107` session. Android reported one unnamed
HTTPS form at `app.asana.com` with the hidden username input and the focused
current-password input. Android supplied no value for the hidden username.
The no-fill probe left the password blank. UpSPA verifies the fresh password
request independently and requires the participant to confirm the saved
Asana email before releasing the password.

In signed Chrome `158.0.8127.107`, canceling after selecting the only saved
Asana account left the password and retained email unchanged. Confirming in a
fresh request filled the exact Rust-derived password while the tab was
offline. The test closed the tab with the network blocked.

The Asana and WordPress.com confirmation checkpoint passed 359 unit tests
in each Android app variant and 27 fixture qualification tests. The signed
Study APK built. All eight mobile security gates and their fixture controls
passed against the tracked-source copy. A temporary change assigning a username
role to the hidden identifier failed the form regression.

On the Pixel 9 API 36 emulator, stock Chrome 158 redirected Proton's documented
`/signin` entry to `/login`. The blank `loginForm` exposed one editable
username in mobile and Desktop site modes. Opening `account.proton.me/account`,
`account.proton.me/mail`, and `mail.proton.me` from a signed-out browser also
reached the username step at the enrolled host. The Chrome session exposed no
signup fields at GitHub's `/signup` route and showed a browser error document
at Discord's `/login`. A later check
on the same emulator reached Chrome's certificate error page for both the
Discord homepage and `/app`. A host-side HTTPS check also failed certificate
validation. The device checks stopped at those errors.
[Proton sign-in guidance](https://proton.me/support/device-data-recovery) · [GitHub signup](https://github.com/signup) · [Discord sign-in](https://discord.com/login)

A follow-up normal HTTPS check from the development host found a certificate
hostname mismatch on Discord's `/login`, `/register`, and the legacy
`discordapp.com/register` entry. [Discord registration](https://discord.com/register)

A stock Chrome 158 retry on the disposable Pixel 9 API 36 emulator still
reported a certificate name error at `/login`. The registration check also
failed to load a trusted page. The Overleaf control showed both editable
sign-in fields on the same device. [Discord sign-in](https://discord.com/login) · [Discord registration](https://discord.com/register) · [Overleaf sign-in](https://www.overleaf.com/login)

A later check opened fresh tabs for both exact Discord URLs in the signed
Chrome client. Both tabs displayed privacy warnings and returned browser error
documents. Neither tab advanced past the warning.

The official Discord Public Test Build and Canary web routes also failed to
display a trusted editable login form on the disposable emulator. The stable
route stayed at Chrome's security warning. [Discord testing channels](https://support.discord.com/hc/en-us/articles/360035675191-Discord-Testing-Clients)

### Discord sign-in and signup

On the disposable Pixel 9 API 36 emulator, Android Private DNS resolved the
previous certificate mismatch. Stock Chrome `158.0.8127.107` opened `/login` and
`/register` over HTTPS with normal certificate validation. Both unnamed forms
exposed generated `uid_` field IDs whose numeric suffixes changed across loads.
The recipe checks the exact `discord.com` host and the ordered field names,
types, and Autofill hints. Sign-in uses the saved email and current password.
Signup uses the browser study's 16–20 character alphanumeric policy and fills
only the email and new password.
[Discord sign-in](https://discord.com/login) · [Discord signup](https://discord.com/register)

The regular Study APK showed a protected offer on each live form. Canceling
left the email and password empty. In a separate Study vault, each form
received the expected synthetic email and a password that matched the shared
Rust derivation in a one-use comparison. Signup left the display name and
username blank and created one confirmable pending record at
`https://discord.com`. Autofill ran offline and neither form was submitted.

For this checkpoint, the Debug and Study unit suites passed 376 tests each,
and the fixture Qualification suite passed 27. The Study and Qualification
APKs assembled. All eight mobile security gates and their positive and
negative fixtures passed. Removing the Discord hostname check in an
isolated copy caused the lookalike-form rejection test to fail.

### Proton mixed-origin form

Stock Chrome 158 reported one `account-form` when the blank Proton signup
password was focused on `/signup` and `/mail/signup`. Chrome grouped a hidden
username placeholder and the visible new-password field at
`https://account.proton.me` with a visible input at
`https://account-api.proton.me`. Desktop site mode showed the same separate
iframe host. The configured `/start` route exposed a framed control and no
top-level password. The regular Study build offered Autofill on the Overleaf
positive control and declined the mixed-origin Proton signup form. The
native Proton Mail recipes are independently qualified.
[Proton account signup](https://account.proton.me/signup) · [Proton signup guide](https://proton.me/support/create-a-free-email-account-address) · [Native Proton Mail verification](android-browser-study-parity.md#proton-mail-in-the-study-app)

On Pixel 9 API 36 with signed Chrome 158.0.8127.107, three fresh requests
across `/mail/signup` and `/signup` reported the same ordered `account-form`.
Chrome reported an explicitly HTTPS `account.proton.me` form with a hidden
same-host username placeholder, a visible username from explicit HTTPS
`account-api.proton.me`, and a visible, focused `new-password` field from
`account.proton.me`. The probe read no field values and offered no fill.
Overleaf reported its expected same-host form in the same browser session.

The regular Study APK's directory opened Proton Mail's `/mail/signup` in signed
Chrome 158.0.8127.107 on the Pixel 9 API 36 emulator. Canceling the protected sheet
left the password blank and the test vault empty. In a fresh request, UpSPA
filled only the visible new-password field and staged one confirmable local
record for the synthetic signup. The result matched a one-time HMAC of the
canonical Rust derivation and contained 16–20 alphanumeric characters. The hidden
same-host username and the visible framed username stayed blank. The test
blocked outgoing requests during delivery and closed the tab before those
requests could resume. Proton account submission and verification remain outside
this device check.

Proton documents signup with an existing email address. On Chrome 158, `/start`
showed a framed account control and did not show **Use your current email**.
The Proton Drive and Pass signup routes showed a top-level new-password field,
a hidden email input and visible frames from `account-api.proton.me`. These
routes did not establish a same-origin email and new-password form.
[Proton accounts with an existing email](https://proton.me/support/external-accounts) · [Proton Drive signup](https://account.proton.me/drive/signup) · [Proton Pass signup](https://account.proton.me/pass/signup)

Proton's free Lumo plan also links to the shared account signup host. Chrome
158 reported a hidden email placeholder and a visible new-password field at
`account.proton.me`, along with the visible email field in the
`account-api.proton.me` frame. The no-fill probe received the expected Overleaf
callbacks before and after this check. The Lumo route supplies the same
mixed-origin form evidence as the other Proton signup routes.
[Official free-plan signup entry](https://proton.me/lumo/pricing)

The Wallet and Calendar signup links at `account.proton.me` were also
checked with a temporary desktop Chrome profile. Both pages placed the
visible new-password control in the top-level document and a visible text
control in an `account-api.proton.me` frame. The check found no top-level
identifier paired with the password and ended before entering any data.
[Proton Wallet signup](https://account.proton.me/wallet/signup) · [Proton Calendar signup](https://account.proton.me/calendar/signup)

Following GitHub's published **Create an account** link from sign-in opened
`/signup?source=login` in stock Chrome 158. Android reported the three visible
credential fields and three explicitly hidden ancillary fields. The last field
name changes on reload within the observed `required_field_` pattern.

The disposable Study build opened protected signup on the Pixel 9 API 36
emulator. Canceling left both fields blank and created no pending record.
On a later visit through **Create an account**, protected unlock filled the
synthetic email and exact Rust-derived password. The username and country
filter kept their original values. UpSPA held one pending, confirmable account
at `https://github.com`. The test returned to sign-in without submitting signup.
GitHub sometimes served a verification page before displaying signup. Those
visits stopped at the verification page.

Both Android app variants passed 230 tests, the qualification suite passed 20,
and the Study APK built. The captured layout test confirmed that focus on the
username cannot open protected signup. Removing the signup host check in an
isolated copy failed the foreign-host regression. A disposable Rust provider
test used the Android signup policy and derived the same password after local
confirmation.

The browser-study policy allows any character classes within 15–20 characters.
The maintained encoder requires enabled character classes to build the generation
alphabet, so Android uses 15–20 uppercase and lowercase letters and digits for
new GitHub accounts. This satisfies GitHub's published length requirement and
keeps the derivation inputs stable for each saved account.
[GitHub signup link](https://github.com/signup?source=login) · [GitHub password guidance](https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/creating-a-strong-password)

On Apple's public `https://account.apple.com/account` page, Chrome 158
reported an `appleid.apple.com` frame and no visible credential controls in
the top-level document. The earlier same-host verifier declined that form.
The legacy Apple Account creation link redirected to that same framed page.
The **Sign In** action on iCloud opened an `idmsa.apple.com` frame. The Apple
TV activation page exposed only an activation code field.
[Apple Account creation guide](https://support.apple.com/en-us/108647) · [iCloud](https://www.icloud.com/) · [Apple TV activation](https://activate.apple.com/)

In a temporary desktop Chrome profile, the US and Türkiye Apple Store
account links redirected to `secure9.store.apple.com` and loaded an
`idmsa.apple.com` sign-in frame with one visible identifier. The US store's
**Create Your Apple Account** link pointed to the same
`https://account.apple.com/account` signup entry. The Store route provided
no separate signup form. The check stopped before entering any data.
[Apple Store account help](https://www.apple.com/shop/help/your_account)

The documented signup entry loaded its password fields from
`appleid.apple.com/widget/account/`. Opening the exact frame URL as a
top-level page in a temporary desktop Chrome profile redirected to
`account.apple.com/widget/account/` with no credential fields. The old
`setup.icloud.com/setup/create_account_ui` page exposed legacy account
markup but no visible credential controls in that profile. This leaves
the documented signup entry dependent on the mixed-host frame.
[Apple Account creation guide](https://support.apple.com/en-us/108647)

On the Pixel 9 API 36 emulator, tapping the blank signup email field gave the
no-fill probe one Chrome form node with HTTPS host `account.apple.com` and
12 direct field nodes with HTTPS host `appleid.apple.com`. The embedded form
contains email, new password and confirmation alongside name, date of birth,
country, phone and CAPTCHA controls. Chrome reported the controls in the same
order as the browser's `create` form, with generated IDs on the text inputs
and dropdowns. Chromium serializes the form URL's origin and the individual
field origins separately. The regular Study provider declined the Apple
request under its same-host check and offered Autofill on the Overleaf
control. The no-fill probe also observed Overleaf before and after the Apple
checks.
[Chromium form origin serialization](https://chromium.googlesource.com/chromium/src/+/main/components/android_autofill/browser/form_data_android_bridge_impl.cc) · [Chromium field origin serialization](https://chromium.googlesource.com/chromium/src/+/main/components/android_autofill/browser/form_field_data_android_bridge_impl.cc)

Two fresh requests in stock Chrome 158.0.8127.107, focused on the blank email
and new-password controls, reproduced the same exact origins and ordered
12-field layout. Android reported an empty form name. In an isolated
metadata-only authentication probe, the protected Activity rechecked signed
Chrome and the one-use request, then verified the same two origins, field
order and Autofill IDs. It canceled without delivering any field values.

The regular Study APK offered **Unlock UpSPA** on the live Apple signup form in
signed Chrome 158.0.8127.107 on Pixel 9 API 36. The sheet identified the
recipient as `appleid.apple.com via account.apple.com`. Canceling left both
password fields blank and the pending Study record unfilled. In a fresh request,
the test selected a synthetic pending record. With both frames offline,
the new password and confirmation each matched a one-time HMAC of the canonical
Rust derivation. The pending record became confirmable, and the email, phone,
CAPTCHA and other inputs stayed unchanged. The test cleared both password fields
before restoring connectivity. Apple account submission and verification remain
outside this device check.

Apple Developer's **Account** entry redirected to
`https://idmsa.apple.com/IDMSWebAuth/signin`. Stock Chrome 158.0.8127.107
on the disposable Pixel 9 API 36 reported one unnamed HTTPS form with two
direct, visible text Autofill controls at `idmsa.apple.com`. The two requests
reported focus on the identifier and password respectively. The recipe
requires the observed `account_name_text_field` and `password_text_field`
controls and binds them to the saved `https://account.apple.com` record.
This sign-in route needs a compatible Apple Account Study record.
[Apple Developer Account sign-in](https://developer.apple.com/help/account/access/sign-in-to-your-developer-account/)

The Study website card opened the verified request page in Chrome. With
Chrome started through its normal launcher and a synthetic Study record
seeded on the disposable emulator, canceling the protected sheet left both
fields blank. Unlocking filled the seeded identifier and the Rust-derived
password. The check compared the password through a one-time HMAC and kept
the tab offline during delivery. It ended at the filled form.

The Study APK assembled. The Debug and Study unit suites each passed 277
tests. The qualification fixture suite passed 23 tests, and all eight mobile
security gates passed with their positive and negative controls. Replacing
the Apple recipe host or accepting any declared Chrome alias target in
isolated copies caused the corresponding binding tests to fail.

```sh
./apps/android/gradlew -p apps/android --offline --no-daemon --console=plain \
  -PupspaStudyFixtureCertSha256="$fixture_cert_sha256" \
  :app:testDebugUnitTest :app:testStudyUnitTest :app:assembleStudy \
  :fixtures:testQualificationUnitTest
python3 tools/security-gates/run_gates.py .
python3 tools/security-gates/test_positive_fixtures.py
python3 tools/security-gates/test_negative_fixtures.py
```

On Chrome 158, the public Apple TV and Apple Music **Sign In** actions
also opened an `idmsa.apple.com` frame. Neither top-level page exposed a
password field. The Apple TV activation page had no password field either.
The Overleaf control displayed its blank email and password fields on the
same temporary emulator display. [Apple TV](https://tv.apple.com/) · [Apple Music](https://music.apple.com/) · [Apple TV activation](https://activate.apple.com/)

Both the signed-out Adobe Account entry and the browser registry's direct
`#/register` link reached the email-first sign-in form on Chrome 158, including
in Desktop site mode. Acrobat's **Create a free account** action opened the
signup form on the exact enrolled host `auth.services.adobe.com`. The action was
available in mobile and Desktop site mode. The no-fill probe observed the
ordered fields in one HTTPS form. The browser study's policy generates 16–20
characters with uppercase and lowercase letters and digits. Adobe evaluates
password strength during signup. Sign-in still needs a verified password step.
[Adobe signup guide](https://helpx.adobe.com/account/individual/manage-your-account/create-adobe-account-email.html) · [Acrobat on the web](https://helpx.adobe.com/acrobat/web/get-set-up/access-the-app/access-acrobat-on-web.html)

In a separate blank-form check, Acrobat's **Sign in** action opened
`https://auth.services.adobe.com/en_US/index.html` in Chrome 158 on the
Pixel 9 API 36 emulator. The page exposed `EmailForm` with the editable
`EmailPage-EmailField` (`username`, `email webauthn`) and a hidden `passwd`
control (`current-password`). The check ended at the email step without
submitting a form. Adobe sign-in remains pending capture of the later password
step and its account binding.

The signed-out Adobe Account entry, `https://account.adobe.com`, redirected to
`auth.services.adobe.com/en_US/deeplink.html` on the Pixel 9 API 36 emulator
with stock Chrome 158.0.8127.107. One attempt with a reserved synthetic email
left the page on `EmailForm`. The **Continue** button became disabled and the
current-password control stayed hidden. This attempt did not establish the
shape of an existing account's password screen.
[Adobe account sign-in guide](https://helpx.adobe.com/account/individual/sign-in-and-security/sign-in-methods/sign-in-to-adobe-account.html)

On 2026-12-06 the same official route kept three authorized disposable
addresses on the email step after **Continue**, each tested in its own Chrome
tab. The `passwd` helper in `EmailForm` stayed blank and could not be reached
by a tap. The checks found no editable password or one-time-code field. An
existing password-enabled Adobe account is still needed to qualify the later
step.

An approved free signup through Acrobat used the study profile and reached
Adobe's signed-in account page. The profile matched the chosen display name
and disposable address. A separate signed-out Chrome session recognized the
account and offered email verification before password entry. Adobe reported
sending one code and displayed a single code field. The message had not
appeared in the study inbox when checked, and no password field was exposed.
[Adobe two-step verification](https://helpx.adobe.com/account/individual/sign-in-and-security/security-and-recovery/set-up-two-step-verification.html)

A later signed-out attempt with the same verified test account reached the
email-code prompt again. The test requested one code for the masked account
address. Adobe reported successful delivery. The verified test inbox, Spam,
and All Mail had no Adobe message during the check. The blank code field
remained open and Adobe had still supplied no password editor.

The same Chrome profile later opened the confirmed disposable Adobe
account, signed out through the profile menu, and returned to Adobe Account
sign-in. Adobe recognized the address and again required an email code
before exposing the password. This check used the browser that had just
completed an authenticated session. Adobe reported sending one code, and
the test kept the verification form blank. The confirmed test account's
Inbox, All Mail, and Spam views showed no matching Adobe message during
the delivery check.

The official Adobe Developer Console opened `auth.services.adobe.com` at
`/en_US/index.html` in signed Chrome 158.0.8127.107 on the isolated Pixel 9
API 36 emulator. Continuing once with the existing study address reached
Adobe's identity-verification page again. It offered no editable password
or alternative verification method. The check ended at that page.
[Adobe Developer Console sign-in](https://developer.adobe.com/developer-console/docs/guides/getting-started)

The signed-in profile also exposed a separate reauthentication prompt under
**Security → Password → Change**. Chrome 158 displayed the account identifier
as page text. In the Android request, `PasswordChangeCurrentPassword` contained
only the focused, blank `PasswordChange-PasswordField` at the exact HTTPS host.
Android reported a `current-password` hint, one fill context, and no client
state or account field. The test returned no dataset and left the password blank.
[Adobe password reset guidance](https://helpx.adobe.com/account/individual/sign-in-and-security/security-and-recovery/reset-adobe-password.html)

Adobe's published returning-account component declares a separate
`PasswordForm` with a read-only username helper and the editable
`PasswordPage-PasswordField`. The Study matcher requires the opaque handle
from the initial `EmailForm` fill. UpSPA claims the handle before
revalidating the original context by request ID, browser identity, and
field IDs. It checks the deadline again after revalidation. The matcher
requires a fresh
password-focused request with the same saved email and binds that current
form independently for delivery. If Android omits the original context or it
fails revalidation, UpSPA consumes the handle and offers no password. The
settings reauthentication form remains excluded. This implementation still
needs a live device capture of the returning request.
[Adobe sign-in client](https://auth.services.adobe.com/assets/index-CfsYlVPi.js)

On the disposable Android 17 emulator, signed Chrome 145.0.7632.218 exposed
the same ordered `EmailForm` fields. The Adobe-only Study APK opened the
protected **Fill email** prompt. Canceling left the email empty. A separate
standard **Continue** action with the authorized Adobe study account
reached **Verify your identity** without an editable password field.
The returning-password request still needs live qualification.
[Adobe sign-in guidance](https://helpx.adobe.com/account/individual/sign-in-and-security/sign-in-methods/sign-in-to-adobe-account.html) · [Adobe verification guidance](https://helpx.adobe.com/account/individual/sign-in-and-security/security-and-recovery/set-up-two-step-verification.html)

On 2026-12-07, signing in directly to the confirmed disposable Proton
inbox found no Adobe verification messages from the earlier attempts.
A fresh Adobe Account sign-in on the Android 17 emulator recognized the
account and offered only email verification. The test requested one code.
Adobe reported sending it and exposed one code field. Inbox, All Mail, and
Spam still showed no Adobe message on the follow-up. To resume the live
test, use a code delivered for the current challenge or an already
password-enabled Adobe study account that reaches the password form.

On Android 17 in signed Chrome `145.0.7632.218`, Adobe Stock Contributor's
**Link my Adobe ID** opened `auth.services.adobe.com` with the same blank
`EmailPage-EmailField` and no editable password. This alternate entry
exercised only the first step. The test submitted no account information
and closed the sign-in tab before any account linking.
[Adobe Stock Contributor](https://contributor.stock.adobe.com/)

The isolated checkpoint passed `:app:testDebugUnitTest :app:testStudyUnitTest
:app:assembleStudy` with 421 tests per variant, using the existing native
libraries from the unchanged Rust sources. The continuation regression
failed when the temporary store left the handle available during
revalidation. Restoring consumption passed all eight continuation tests,
all eight static gates, and both gate fixture suites.

On the Pixel 9 API 36 emulator, the Study vault's Adobe signup action opened
Acrobat in Chrome 158. The protected flow filled a synthetic email and the
exact Rust-derived password, left the hidden field unchanged and staged one
confirmable record at `https://auth.services.adobe.com`. A separate cancellation
check left the form and vault blank. Both tests ended before submission. The
hostname regression detected a removed Adobe host check in an isolated source
copy. The standard Study APK built, both Android app variants passed 234 JVM
tests each, the qualification suite passed 20, and all eight mobile security
gates passed with their fixture controls.

On Chrome 158 in the Pixel 9 API 36 emulator, Quora's **Sign up with email**
opened name and email fields. Android reported those two fields in a single
unnamed HTTPS form. A repeat with outbound requests blocked stayed on the same
step after synthetic input. The separate `/login` form still showed the
qualified email and current-password fields. Both `www.reddit.com/register/`
and the Old Reddit registration entry displayed email first and kept the
verification code, username, and new-password inputs hidden. Reddit documents
email verification before password creation. Asana's public signup page showed
one editable email field in the signup form. Zoom's Desktop site sign-in exposed
the email step and kept the password hidden. Its Desktop site signup exposed the
birth year field. These checks ended with all fields blank. The later password
steps still need qualification.
[Quora email signup](https://www.quora.com/) · [Reddit signup guide](https://support.reddithelp.com/hc/en-us/articles/360060420092-How-do-I-sign-up-for-a-Reddit-account) · [Asana signup](https://asana.com/create-account) · [Zoom signup guidance](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0061316)

On 2026-12-06, the Quora signup modal in stock Chrome 158 reported the
`profile-name` and `email` inputs in one unnamed HTTPS form at `www.quora.com`.
The test used a permitted study display name and an authorized email address.
After one **Next** action, the same two fields remained visible. No verification
code or new-password field appeared, and account creation remains unverified.
[Quora profile name policy](https://help.quora.com/hc/en-us/articles/360000470706-Platform-Policies#profile-names)

A fresh Quora signup with an authorized study address reached the visible
`confirmation-code` input. After Quora accepted the emailed code, its blank
new-password field became editable. The manual Android **Autofill** action on
Chrome `158.0.8127.107` reported one unnamed HTTPS form at `www.quora.com`
with the hidden confirmation field and the focused new-password field. Its
second window was the verified Android floating toolbar. UpSPA asks for the
same email used in Quora and generates a password with the browser study's
16–20-character alphanumeric policy. Only the new-password field receives a value.

On Pixel 9 API 36, cancellation preserved the blank password and the empty
disposable vault. A fresh protected request filled the exact Rust-derived
password while the tab was offline. A one-use comparison confirmed the
password and matching pending record. The verification field remained hidden
and populated. The QA tab closed before the final signup submission.

Both app variants passed 353 unit tests each, and the fixture qualification
suite passed 27. The Study APK built. All eight mobile security gates and
their fixture controls passed on an isolated copy of the source. Assigning
an email role to the hidden code failed the password-only and focus regressions.

A subsequent authorized Reddit signup at `www.reddit.com/register/` reached
one visible six-digit `one-time-code` input after the email step. The code
was absent from the study Inbox, Spam, and All Mail checks. A second attempt
in Chrome `158.0.8127.107` with a separate authorized study inbox reached the
same blank code input. The inbox and All Mail showed no Reddit verification
message during that check. A retry with the study mailbox that received the
native app's code received a fresh website code. After verification, signed
Chrome `158.0.8127.107` reported one unnamed HTTPS form at `www.reddit.com`
with editable username and new-password fields and five hidden controls.
Only the username and password receive values. UpSPA uses the browser study's
16–20-character alphanumeric policy and enrolls the chosen Reddit username.

On the Pixel 9 API 36 emulator, canceling the protected offer left the website
password blank and the disposable vault empty. A fresh protected request
filled the chosen synthetic username and the exact Rust-derived password
while the tab was offline. A one-use HMAC comparison confirmed the password
and the expected pending record. The signup form was never submitted with
the generated password.

Both app variants passed 346 unit tests each, the fixture qualification suite
passed 27, and the Study APK built. All eight mobile security gates and both
fixture controls passed on an isolated copy of tracked source. Removing the
username role in the isolated copy failed the exact-dataset regression.

A neutral delivery control from another authorized Proton test account
arrived in Inbox and All Mail for the same recipient used in the Adobe,
Reddit, and WordPress.com checks. The cause of the missing provider messages
remains unresolved.

Reddit's business signup link redirected to `https://ads.reddit.com/register/`.
Chrome 158 showed an email field and an unrelated search field. The check
focused the blank email field. The published client can send an invitation
when the participant continues, so the test stopped at the blank form. The
password form still needs Android evidence.
[Reddit account setup for Ads](https://business.reddithelp.com/articles/Knowledge/Create-and-manage-your-Reddit-Ads-account) · [Published signup client](https://www.redditstatic.com/campaign-management/2686.181f19c.737d01458b74293b.js)

On the Pixel 9 API 36 emulator, Chrome 158 reported an unnamed HTTPS form at
`zoom.us` with the focused `email` text input named `account` and the hidden
`password` control. Both fields reported the `off` hint. The recipe targets
the saved email from the same enrolled origin used by Zoom Workplace. The
hidden control receives no value and the request issues no password
continuation. The signup birth-year field has no recipe.

On the emulator's main display, dismissing Zoom's cookie panel exposed the email
field. The regular Study build showed the locked Autofill offer. The device
test opened the live form in two fresh Chrome tabs and blocked outbound requests
before focusing the email input. Cancelling the protected action left the email
and hidden password blank. Unlocking with a synthetic Study record filled the
exact saved email and left the hidden password blank. The test closed each tab
without submitting the form.
[Zoom sign-in](https://zoom.us/signin) · [Zoom Workplace coverage](android-browser-study-parity.md#native-app-coverage)

A later live Zoom Basic setup on the disposable emulator advanced through
the birth-year step and the email step at `https://zoom.us/signup`. Chrome
rendered the age field as `year` with `bday-year`, then a distinct `email`
input, then Zoom's email-code screen for an authorized study inbox.
The device check stopped at verification. The signup password form remains
unqualified.
[Zoom Basic signup steps](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0061316)

On 2026-12-06 the retained signup tab reopened at the email step. One request
advanced to the verification screen for the authorized study address. The
verification message was absent from Inbox and Spam when checked. The test
stopped at the blank verification screen. Zoom also documents restrictions on
consecutive characters, which need to be reconciled with the browser study's
password policy before enabling signup Autofill.
[Zoom password requirements](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0061483)

A follow-up on the Pixel 9 API 36 with Chrome 158 verified the email and
reached Zoom's Basic signup password screen. Chrome's **Autofill using another
service** setting was needed separately from Android's selected provider.
After Chrome restarted, the probe received the initial email form. On the
verified account-details screen, Chrome's DOM had the two name fields and
prefilled email in one form and the blank `new-password` field in a second
form. Focusing and holding the password produced no request for that field
from Android. The test created a free disposable Zoom account with a
temporary password and reached Zoom's onboarding screen. Website password
Autofill for this signup remains unqualified.
[Chrome Autofill settings](https://support.google.com/chrome/answer/142893?co=GENIE.Platform%3DAndroid) · [Zoom Basic signup](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0061316)

On 2026-12-06, a separate stock Chrome 158 tab in Desktop site mode reached
Zoom's email verification screen through `/signup`. A check of the authorized
inbox, Spam and All Mail found no matching message. The session stayed at code
verification, and the Desktop site password form still needs inspection.
[Zoom Basic signup steps](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0061316)

The next signup check needs a fresh verified email session in Desktop site
mode. Focus the blank password and capture the signed Chrome request before
submitting the form. The form recipe needs evidence of the focused password
field and the associated account controls. Compare Zoom's consecutive-character
requirement against the canonical encoder policy before enabling generation.
[Zoom password requirements](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0061483)

A fresh Desktop site request reached the code prompt again. No matching
message appeared in the confirmed test account's Inbox, All Mail, or Spam
during the check. Zoom's public signup bootstrap gives no numeric threshold for the
consecutive-character rule. The published client applies that threshold to
repeated, sequential, and keyboard-ordered character runs. Capture the
threshold on the verified blank password form. UpSPA's existing Box signup
logic shows how to validate a candidate before creating a pending record
while preserving the shared password policy and derivation.
[Zoom signup client](https://st1.zoom.us/fe-static/fe-signup-login-active-v3/js/ui.DHI-Q89p.js) · [Zoom password requirements](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0061483)

On 2026-12-07, stock Chrome 158.0.8127.107 in Desktop site mode reached the
verification screen on a disposable Pixel 9 API 36 emulator. A metadata-only
Autofill provider received a single-window request for the initial email form
with explicit HTTPS and `zoom.us` on both the form and email field. The code
did not arrive in the authorized inbox, including Spam and All Mail, after
one normal resend. Resume with a delivered verification code or a fresh verified
Desktop site session to capture the actual new-password request.

The Study provider rejects ASCII whitespace when generating a signup password
for the exact Zoom enrolled origin, including when a portable policy permits
whitespace. The check runs before the provider creates a pending record.
[Zoom password requirements](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0061483)

Zoom's Virtual Agent accepted the authorized test address through its
documented activation-email recovery action and reported refreshing delivery
and sending a test email. The confirmed Proton inbox showed no Zoom message
in the first delivery checks. The test left signup at verification and
requested no additional signup code.
[Zoom email delivery troubleshooting](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0060106)

A follow-up on the isolated Pixel 9 API 36 emulator used Chrome 158 and a
fresh Proton forwarding alias. Zoom accepted the address and opened its
email-code screen. Proton's alias notice arrived. The subsequent All Mail
and Spam checks found no matching Zoom code, so the run did not reach the
password form. The request remains available for a late delivery. The
website recipe still needs a signed Android capture of the password form
and an offline protected-fill check.
[Proton forwarding aliases](https://proton.me/support/pass-email-alias) · [Zoom email delivery troubleshooting](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0060106)

A separate authorized inbox received the Zoom Basic signup code. After verifying
it, stock Chrome 158.0.8127.107 in Desktop site mode reached the blank password
screen on the isolated Pixel 9 API 36 emulator. A metadata-only provider captured
one normal request with a single window and one context. The form and its four
controls reported HTTPS and the exact `zoom.us` host. Chrome reported the
`password-form` owner, `firstName` and `lastName` text controls, an unfocused
`username` helper without an Autofill value, and the focused `new-password`
control. A separate request showed focus on the last-name control. The probe
returned no dataset in either run.

With the Study provider, a native touch focused the password and opened the
protected UpSPA prompt. The earlier Desktop site replay had missed the field.
An offline cancellation left the name and password fields blank and created no
pending record. In a fresh request, UpSPA asked for the email verified on Zoom.
It filled only the password. A one-time HMAC matched the exact Rust-derived
value from the new pending record. The verified email and both name fields
were preserved. The test closed the signup tab before restoring connectivity.
No form submission or account activation was part of this check.

The Debug and Study suites each passed 404 tests, `:app:assembleStudy`
succeeded, and all eight security gates passed. Removing the exact host
condition in an isolated source copy failed the regression for changed signup
landmarks. Restoring the condition returned all five focused tests to passing.

A separate signed-out sign-in in Chrome 158 on Pixel 9 API 36 advanced with
the disposable Zoom account. Zoom showed the same email above the blank
password field in the browser. The metadata probe received a fresh,
single-window request with one context. Chrome reported an unnamed HTTPS form
at `zoom.us` with two ordered fields. The hidden `account` text input had
no ID or Autofill value. The focused `password` had ID and name `password`,
a maximum length of 99, and no Autofill value. Both fields reported the
`off` hint and the exact HTTPS hostname. The probe returned no dataset and
the password remained blank.

UpSPA matches that exact password form and asks the participant to select
and confirm the saved Zoom email. On Pixel 9 API 36 with Chrome
`158.0.8127.107`, both checks showed the verified `zoom.us` hostname and
required separate selection and confirmation even with a single saved
account. Canceling at confirmation left the password blank. Confirming
filled the password, which matched the shared Rust derivation in a one-time
HMAC comparison. The checks used a disposable Study vault with the emulator
offline. Neither form was submitted.

The Debug and Study suites passed 379 unit tests each. The Qualification
suite passed 27, and both APKs assembled. All eight mobile security gates and
their fixture controls passed. Moving the Zoom recipe to a different hostname
in an isolated copy failed two of the three focused confirmation tests.
[Zoom web sign-in](https://zoom.us/signin)

In separate Chrome tabs, the test blocked outbound requests before entering
a reserved synthetic identifier and activating **Next** or **Continue**.
Zoom, eBay, and Dropbox retained the original identifier field without
revealing a visible password. The test observed blocked requests in all
three tabs. The Overleaf control produced Android Autofill callbacks before
and after the inspection. Password qualification still needs a callback
after each service accepts a disposable account identifier.

`testDebugUnitTest` and `testStudyUnitTest` passed 250 tests each.
`testQualificationUnitTest` passed 22 and `assembleStudy` succeeded. All eight
mobile security gates and their positive and negative controls passed.
Moving the Zoom recipe to a different host in an isolated copy failed the
regression. The device test restored the regular Study provider after using
disposable packages.

Box's personal signup link redirected on the same host to
`https://account.box.com/signup/personal`. Stock Chrome 158 reported the three
visible controls and two explicitly hidden challenge textareas in the same
HTTPS form. Their generated IDs changed on reload, while their names, roles and
order stayed constant.

The study provider uses the browser-compatible policy and encoder. For new
Box accounts it checks each candidate for at least two digits, at least eight
characters, no prohibited characters and no email local part. It tries up to
16 fresh registrations before staging any record. The selected registration
material and the unchanged encoder reproduce the same password after local
confirmation. Resume also checks pending Box records before any password fill.
Box applies its own strength rating when the participant submits signup.
[Box personal signup](https://account.box.com/signup/n/personal) · [Box password requirements](https://support.box.com/hc/en-us/articles/52271591320979-Password-requirements-for-Box-accounts)

On the Pixel 9 API 36 emulator, cancellation left the form blank and the
disposable vault empty. A fresh protected signup filled only the synthetic email
and the exact Rust-derived password, with both challenge values and the name
unchanged. The local record remained pending and confirmable at
`https://account.box.com`. Reopening the form cleared the fields. The test did
not submit the form. Both Android app variants passed 226 JVM tests each, the
qualification suite passed 20, and the 45 Rust mobile FFI tests passed. The
Study APK built. Removing the host check or weakening the digit requirement
in isolated copies caused the corresponding regression tests to fail.

A follow-up opened signup from the Study vault's Box directory entry. Chrome
retained `tc=annual` through the redirect and exposed the same five-control form
as the link without the plan parameter. The first run declined the Autofill
request. A repeat from the directory offered protected signup and filled the
synthetic email and exact Rust-derived password, leaving the name and challenge
fields alone. The record stayed pending and confirmable in the disposable vault.
The test ended before submission and restored the regular Study provider.

The Study website directory opens Box's public `/login/popup` page in Chrome.
It shows both credential controls together and posts to `/login` on the same
Box host. The matcher checks all three reported inputs and excludes the hidden
control from the dataset. Saved accounts from Box signup keep the enrolled
origin `https://account.box.com`. [Box paired sign-in form](https://account.box.com/login/popup)

On the Pixel 9 API 36 emulator, protected unlock in Chrome 158 filled the
saved synthetic email and the exact Rust-derived password. The hidden control
stayed blank. A separate cancellation left all three controls blank. The test
ended before submission and restored the regular Study provider. It used a
compact disposable APK to fit the emulator's available storage.

The standard Study APK built. Both Android app variants passed 262 unit tests
each, and the qualification suite passed 23. All eight mobile security gates
and their fixture controls passed. An isolated change accepting `app.box.com`
failed the new host rejection test.

Amazon's previous directory registration route rendered the `signIn` form with a
visible identifier and a hidden password hint. Direct loads of `/ap/signin`
and `/ap/register` exposed no editable credential fields in that initial test.
On a follow-up with Chrome 158, **Sign in securely** on the retail home page
and the published Kindle **Create an Amazon Account** link each reached the
identifier step with the password hidden. Amazon Developer and Payment
Services initially included hidden registration controls. Selecting **Create
an account** from the developer entry opened the developer site and showed
no editable password field. The checks ended before any identifier was entered.
[Amazon sign-in guidance](https://digprjsurvey.amazon.com/csad/help/node/GAM5QWMWMTFCHEQT) · [Kindle account setup](https://digprjsurvey.amazon.com/csad/help/node/TsL8upN90bk0D62a9E) · [Amazon developer account guide](https://www.developer.amazon.com/docs/app-submission/manage-account-and-permissions) · [Amazon Payment Services](https://paymentservices.amazon.com/support-center/faq?kw=payment-method)

A separate blank Chrome profile followed Amazon's current Kindle and Business
links. Kindle account creation reached `/ax/claim` on `www.amazon.com` with
`ap_email_login` and the hidden `auth-credential-autofill-hint` field.
Business sign-in reached `/ap/signin` with `ap_email` and a different hidden
password hint. Business signup showed a work email field. The checks stopped
before entering any account details. Amazon's guide describes both password
and passwordless accounts. A disposable password-enabled account is needed
to verify the later sign-in request on Android.
[2026 Kindle setup](https://digprjsurvey.amazon.com/csad/help/node/TzQnxbovrIfFuBiCrA) · [Amazon Business accounts](https://business.amazon.com/en/register) · [Amazon sign-in options](https://digprjsurvey.amazon.com/csad/help/node/GAM5QWMWMTFCHEQT)

In stock Chrome 158 on the disposable Pixel 9 API 36 emulator, **Check your
Amazon Pay orders**, **Sign in** from Associates Central, and **Sign in**
from KDP each reached `https://www.amazon.com/ap/signin`. The Pay and
Associates routes rendered an editable `ap_email_login` text input and a
hidden password helper. KDP rendered an editable email input with the same
ID, a hidden password helper, and a hidden registration form. The checks
read the blank pages before entering any account details. The initial
step exposed only the identifier for editing.
[Amazon Pay account guidance](https://pay.amazon.com/help/201754680) · [Associates Central](https://affiliate-program.amazon.com/) · [KDP](https://kdp.amazon.com/)

Amazon Music's **Sign in** link opens `https://www.amazon.com/ap/signin`.
In Chrome Desktop site mode, Android reported two inputs in the HTTPS
`signIn` form. The email `ap_email` was visible and focused, with the
`webauthn` hint and a 128-character limit. The password helper
`ap-credential-autofill-hint` was invisible and unfocused, with no hints and a
1,024-character limit. UpSPA fills the saved email for `https://www.amazon.com`.
The helper receives no value, and the request issues no password continuation.
[Amazon Music](https://music.amazon.com/)

Amazon Photos settings also redirected to the exact Amazon.com `/ap/signin`
route on stock Chrome 158. The signed-out page showed a blank
`ap_email_login` field in `ap_login_form`. The check ended before entering
an identifier. This entry also requires a verified account to reach and
qualify the returning password form.
[Amazon Photos settings](https://www.amazon.com/photos/settings)

On the Pixel 9 API 36 emulator, the normal Study build tested two Amazon Music
handoffs in Chrome 158.0.8127.107. Each tab went offline before the protected
action. Canceling left both controls blank. Unlocking filled the exact reserved
synthetic email from the local vault and left the helper blank. Both checks
preserved the single saved record and ended before **Continue**.

In an isolated copy of `3f51193`, both Android app variants passed 331 unit
tests, the fixture qualification suite passed 27 and the Study APK built.
All eight mobile security gates passed with their fixture controls. An isolated
change accepting `music.amazon.com` failed the new host rejection test. The
focused tests passed after restoring the exact host check.

The KDP signup link reached `https://www.amazon.com/ap/register` in Chrome 158
on the Pixel 9 API 36 emulator. Amazon documents that this route uses the same
credentials as an Amazon customer account. Android reported a named `register`
form containing the visible name, email, and new-password inputs. Study checks
the three exact controls, accepts an email of up to 64 characters, and uses the
browser study's 16–20 character alphanumeric password policy. The saved origin
is `https://www.amazon.com`. [KDP signup](https://kdp.amazon.com/signup) · [Shared Amazon account credentials](https://kdp.amazon.com/en_US/help/topic/G200634350)

The protected signup test filled the exact stored synthetic email and the
Rust-derived password. The name stayed blank. Cancellation in a fresh tab left
all three inputs blank. After a local-only confirmation of the disposable record,
the retail and KDP sign-in forms each received the saved email. The hidden
country selector and password control kept their initial values. The tests
ended before any form submission and restored the regular Study provider.
The later Amazon sign-in password still needs a separate account-binding check.

The publisher's device-link route `https://www.amazon.com/code` returned
HTTP 503 on the first Chrome 158 visit on Pixel 9 API 36. A normal retry
reached `/ap/signin` at the enrolled host. The only editable credential
control was the blank email field `ap_email_login` in `ap_login_form`.
The check stopped before entering an identifier or device code. The next
qualification still needs a recognized password-enabled study account to
reach the returning password form.
[Fire TV setup](https://digprjsurvey.amazon.com/csad/help/node/GFH3K8GVLXYTBZ63) · [Amazon code-based linking](https://developer.amazon.com/docs/login-with-amazon/documentation-overview.html#login-with-amazon-for-tvs-game-consoles-and-other-devices)

The official Goodreads **Continue with Amazon** action opened
`https://na.account.amazon.com/ap/signin` in Chrome 158 on the same emulator.
It exposed a blank identifier and no editable password. The origin differs
from the enrolled Amazon.com origin. The check ended with the identifier blank.
[Goodreads sign-in help](https://help.goodreads.com/s/article/I-m-having-trouble-accessing-my-account)


On Android 17 (API 37) with Chrome 145.0.7632.218, KDP's public account
page reached `https://www.amazon.com/ap/register`. Choosing **Sign in with
your Amazon login** expanded the named `signIn` form and exposed two editable
fields, `ap_email_login` and `ap_password`. Focusing the password opened the
protected **Sign in** action in the Study APK. Canceling left both fields
blank. The KDP Bookshelf sign-in link opens a separate identifier-only form at
`/ap/signin` with a hidden password helper. Canceling its protected identifier
action left the email blank. [KDP account page](https://kdp.amazon.com/signup)

The paired matcher requires exact HTTPS host evidence, both editable fields,
and a focused current-password field in the same request. UpSPA binds the two
field IDs and fills both from one saved Amazon email record. The isolated
regression caught removal of the password-focus check. The Study suite
passed again after restoring the check.

On the same emulator, a separate Study installation used a synthetic record
at `https://www.amazon.com`. After the paired form opened, the test took the
tab offline. Unlocking filled the saved email and current password. A
one-time comparison matched the password to the shared Rust engine, and the
hidden registration password field stayed blank. The test closed the tab
without submitting the form. Signing in to a real Amazon study account and
Autofill on the retail password step still need device checks.

The isolated checkpoint built the Study APK using the existing native Rust
libraries. Debug and Study each passed 424 tests. The fixture qualification
suite passed 27 tests. The eight static security gates passed on the submitted
source with their positive and negative controls.

On 2026-12-06, Amazon retail sign-in accepted an authorized study address and
offered **Proceed to create an account** on `/ax/claim/intent`. Chrome 158 on
Pixel 9 API 36 then reported a different `register` form at
`https://www.amazon.com/ap/register`. Its only Autofill fields were the blank
name and the focused, blank new password. Amazon displayed the email from the
previous step. The UpSPA sheet prompts for that same email and fills just the
new password. Cancel left the form unchanged. A fresh offline request filled a
password that matched the Rust derivation in a one-use comparison. Amazon's
original email, the blank name and the existing vault records were preserved.
The offline test closed the tab before submission.

A separate authorized retail registration reached **Verify email address** after
Amazon's device verification step. The code field remained blank. The
confirmed study inbox showed no matching code after the original request and
one standard resend. This check left the web session at email verification.
An active Amazon account and the later password sign-in form remain unverified.

The KDP signup entry also reached the free Amazon.com registration form on
Pixel 9 API 36. An authorized disposable registration submitted the name,
email, and password once. Amazon opened a security puzzle in its own
verification frame. After a participant completed the puzzle, Amazon showed
**Verify email address** with one blank verification-code field. The test
requested one replacement code and checked Inbox, Spam, and All Mail in the
authorized test mailbox. No Amazon message appeared during those checks.
A later recheck confirmed the active mailbox address in Proton's account menu
and found no Amazon email in Inbox, All Mail, or Spam. The verification form
remained open. Password sign-in still needs a verified Amazon account.
[Amazon KDP account signup](https://kdp.amazon.com/en_US/help/topic/G200620010)

On 2026-12-06, a separate signup through Amazon Türkiye used the publisher's
**Create account** link. In Chrome 158, the authorized study email led to
the account-creation choice, then to a name-only form. After that form was
submitted, Amazon showed a blank verification-code field. The test saw no
password input and found no corresponding Amazon message in Inbox, Spam, or
All Mail during the check. The session stopped at verification. This route
did not establish a password-enabled test account for the Amazon.com
sign-in check. [Amazon password and passwordless sign-in](https://digprjsurvey.amazon.com/csad/help/node/GAM5QWMWMTFCHEQT)

On 2026-12-05, the standard Study APK on a disposable Pixel 9 API 36
opened Amazon KDP signup from **Add account → Create a website account →
Amazon → Open signup in Chrome**. The publisher route reached Amazon's blank
`/ap/register` form in Chrome 158.0.8127.107. The tab went offline before
the protected action. Canceling left all three inputs blank and created no
Amazon vault record.

A fresh tab on the same route opened protected account review. Entering the
reserved synthetic email and choosing **Fill out the form** filled the exact
email and Rust-derived password. The name stayed blank. A per-run HMAC
matched the delivered password to the shared engine, and the vault held one
new confirmable pending record at `https://www.amazon.com` with the original
eight records unchanged. The test closed the tab before submitting signup.
[KDP signup](https://kdp.amazon.com/signup)

The standard Study APK built. Both Android app variants passed 267 unit tests
each, and 23 fixture qualification tests passed. All eight mobile security
gates passed with their controls. An isolated signup-host match allowing
`kdp.amazon.com` failed the new rejection test.

On the Pixel 9 API 36 emulator, stock Chrome 158 reported `signin-form` on
the current eBay `/signin/` route and the legacy `/ws/eBayISAPI.dll?SignIn`
route. Both forms at `signin.ebay.com` had a visible `userid` field and a
hidden `pass` field. The no-fill probe received the expected Overleaf
callbacks before and after both cases. A separate disposable Study APK
filled the exact saved synthetic identifier on the directory route and left
the hidden password blank. Canceling left both fields empty. Reloading
cleared the filled identifier. The tests stopped before **Continue**.
Qualifying the password step requires an accepted disposable account
identifier and evidence linking the subsequent request to that account.
[eBay sign-in guide](https://www.ebay.com/help/account/signing-account/signing-account?id=4189) · [eBay legacy sign-in guidance](https://www.edp.ebay.com/support/knowledge-base/1350)

In the isolated candidate APK, the first eBay request still opened the
protected **Fill username or email** action at `signin.ebay.com`. On Pixel 9
API 36 with Chrome 158.0.8127.107, canceling kept the identifier and hidden
password blank. The check stopped before **Continue**. The candidate's
Debug and Study suites each passed 411 tests and `:app:assembleStudy`
succeeded. A regression covers matching both Chrome snapshots and rejects
replacement of either field ID. Removing the continuation target check in
an isolated JVM test copy failed the regression. The test passed after
restoring the check.

The staged Chrome matcher now supports the exact `signin-form` through the
existing continuation mechanism. Its password branch requires the same
two field IDs, a visible and focused `pass` control, and an exact identifier
value matching the saved account selected on the first step. If Chrome
replaces the form, withholds the identifier or drops the continuation,
UpSPA declines the password request. Live evidence of the returning form
and its account binding still needs to be captured before qualification.

The eBay source checkpoint passed 422 tests per app variant and 27 fixture
qualification tests. The Study APK built with the unchanged Rust libraries,
and all eight mobile security gates passed on the isolated checkpoint. An
isolated change removing the saved account comparison failed the eBay
regression. The full Study suite passed again after restoring the comparison.
On Android 17 (API 37) with Chrome 145.0.7632.218, the blank `userid` field
opened the protected **Fill username or email** action. Canceling left the
field blank, and the check stopped before **Continue**.

The public eBay Partner Network entry loaded in Chrome 145 on Android 17.
**Sign in with eBay** redirected to `https://signin.ebay.com/signin`. eBay
displayed an error before exposing any editable fields. The publisher guide
documents a password prompt when the browser remembers an existing eBay
account. The production password check still needs an accepted study account
and a fresh Autofill request that identifies that account. The test ended on
the error page without entering any account information.
[eBay Partner Network sign-in guidance](https://partnernetwork.ebay.com/solutions/joining-the-ebay-partner-network)

On 2026-12-07, eBay's official **Get help signing in** route,
`https://accounts.ebay.com/acctxs/user`, opened in Chrome 145 on Android 17.
Continuing once with an authorized address previously used for registration
produced HTTP 400 from the account-help request. The page stayed on the
identifier field without a verification choice or password editor. The check
stopped before recovery or a password change. This response did not establish
whether the earlier signup created a usable account. eBay's registration
guide also lists a telephone number for its Facebook, Google, and Apple routes.
[eBay recovery guide](https://www.ebay.com/help/account/account-account-settings/password?id=4197) · [eBay registration guide](https://www.ebay.com/help/account/account-getting-started/setup-verify?id=4191)

A follow-up signed in to the remaining authorized disposable mailbox on
the isolated Android 17 emulator. All Mail and Spam showed no eBay messages
there or in the other checked study inbox. The check opened no messages and
sent no new verification requests. The previously observed SMS step remains
the prerequisite for finishing that registration.

After hydration, Dropbox's registration page showed one email
input in mobile and Desktop site modes, with a generated field ID, the name
`susi_email`, and the `username webauthn` hints. The blank check stopped at
that step. Dropbox Basic's **Sign up for free** and **Already have an account?
Sign in** links point to the same public `/register` and `/login` routes.
[Dropbox Basic](https://www.dropbox.com/basic) · [Dropbox registration](https://www.dropbox.com/register) · [Dropbox signup guide](https://help.dropbox.com/account-access/create-account)

Android Autofill on the Pixel 9 API 36 emulator reported that Dropbox's
`/login` also uses an unnamed form at `www.dropbox.com`. It includes the
focused `susi_email` and a hidden password control. A separate blank Chrome
profile rendered the same initial fields at both `/login` and `/register`.
Both pages generated a `susi_email` ID and included the hidden
`credential-autofill-hint` input named `autofill-password`. The legacy
`/m/login` URL redirected to `/login`. Since Android's Chrome form evidence
omits the path, UpSPA uses the same **Fill saved email** action on both
initial screens. It matches the exact HTTPS host and the complete two-field
form, including the generated decimal email ID and the hidden password
helper. Only the focused email can receive a value. The protected action
offers finalized email records enrolled at `https://www.dropbox.com` and
issues no password continuation. Dropbox's published client uses distinct
`login_password` and `password` inputs at the later steps. The sign-in
password form places the selected email in a separate hidden text input.
A later Android check must establish whether its request carries that email
and binds it to the selected saved record.
[Dropbox login](https://www.dropbox.com/login) · [Dropbox registration](https://www.dropbox.com/register) · [Dropbox public sign-in client](https://cfl.dropboxstatic.com/static/atlas/signup_signin/login_page_edison_rspb_fallback/e_atlas__signup_signin__static__login_page_edison-vflliS9Bl.js)

After creating and signing out of a disposable Dropbox Basic account, Chrome
opened the live `/login` password step. The page DOM exposed a blank, visible
`login_password` input with `current-password` and a hidden `autofill-email`
input with `username`. The hidden input had a value in the page. On the same
Pixel 9 API 36 emulator, Android Autofill reported the focused password and
its hidden email helper together in an unnamed HTTPS form, with the exact
Dropbox host on both fields. The framework reported no text value for the
hidden email. UpSPA still needs evidence that binds this password request to
the saved account.

A separate fresh Pixel 9 API 36 emulator repeated the check in Chrome
158.0.8127.107. An approved QA Autofill request filled the exact disposable
email on the first step. Dropbox accepted **Continue** and opened the blank
password field. The next Autofill request came from the same Chrome activity
with new form and field IDs. The request carried no client state from the
first request and no filled account value on the current form. The probe
returned no password dataset.

The Study app has a separate confirmation action for that exact password
form. Its fresh request must identify signed Chrome, the enrolled Dropbox
host, the hidden identifier helper without an account value, and the focused
current-password control. After unlock, the participant selects a saved
Dropbox email and confirms it is the one entered on the website. The app
checks the request again and fills only the password. One saved email still
requires both actions.

On Pixel 9 API 36 with signed Chrome 158.0.8127.107, the regular Study APK
opened the protected Dropbox sheet on the live password form. Canceling
after selecting an email left the password blank. In a fresh request,
confirming the selected email delivered the exact Rust-derived password,
checked by per-run HMAC. The hidden identifier helper and all other visible
editable controls stayed unchanged. Chrome's temporary education popup produced a
second Android window and the provider declined that request. Dismissing
the popup and starting a fresh request allowed the single-window check to
pass. The tab stayed offline during the fills and the test ended before
submission.

On 2026-12-05, Chrome 158.0.8127.107 on a disposable Pixel 9 API 36
opened fresh tabs at both `/login` and `/register`. With outbound requests
blocked and the tabs offline, each route passed cancellation and fill checks.
Cancel left both inputs blank. Unlock filled the exact finalized synthetic
email and left the hidden password helper blank. The existing pending
Dropbox signup stayed in the vault, and the complete test roster remained
unchanged. The test closed all four tabs before continuing.

The Study APK built, both Android app variants passed 282 unit tests each,
and the fixture qualification suite passed 24. All eight mobile security
gates and their fixture controls passed. Deliberately assigning a password
role to the hidden helper in an isolated build failed the new regression.
The focused test passed after restoring the identifier-only recipe.

On the Pixel 9 API 36 emulator, all three public checks for the reserved
synthetic email succeeded. Signed Chrome 158.0.8127.107 then reported a new
unnamed HTTPS form at `www.dropbox.com` with `email`, `fname`, `lname`, and
`password` in that order. Each input ID had its field name followed by generated
decimal digits. The email was editable and the password reported `new-password`.
UpSPA matches the complete second form and authorizes the email and password.
The first form's saved-email request and the later signup request run separately.

An earlier device test resumed a prepared pending signup and verified its
email and exact Rust-derived password. On 2026-12-05, the standard Study APK
on a disposable Pixel 9 API 36 also exercised a fresh signup from
**Add account → Create a website account → Dropbox → Open signup in Chrome**.
The cancellation and fresh-signup checks began with a blank email form in
Chrome 158.0.8127.107. Each
allowed one request to each of the same three Dropbox address and routing
checks for a reserved test address. The tab went offline before UpSPA offered
protected signup.

Canceling left the checked email, blank password, names and consent unchanged,
and the vault had no Dropbox record. In a fresh tab, protected unlock reached
the account details and password settings. Entering the same checked email and
choosing **Fill out the form** filled the signup form with the exact
Rust-derived password and preserved the other controls. UpSPA held one new
pending, confirmable record at `https://www.dropbox.com`. The seven existing
synthetic records matched their pretest fingerprint. The test compared the
browser password against the shared engine using a per-run HMAC, then closed
the tab before submitting registration.
[Dropbox account creation guide](https://help.dropbox.com/account-access/create-account)

The Dropbox signup checkpoint passed 258 JVM tests in each app variant and 23
fixture qualification tests. `:app:assembleStudy` succeeded. All eight mobile
security gates passed with their controls. Allowing a lookalike host in an
isolated copy failed the new Dropbox signup regression.

For each candidate, record the Android version,
Chrome version and exact form observed on the study device. Check wrong or missing
host evidence, unexpected fields, focus loss, cancellation and expiry. Use a
disposable account and manual form submission to verify generated signup and saved
sign-in. The signed fixture remains available for the full study flow during
qualification. [Android study parity and device evidence](android-browser-study-parity.md)

### Samsung Galaxy S24 FE verification (December 2026)

On 18 December 2026, a Samsung Galaxy S24 FE (SM-S721B) with Android 17 (API 37)
and Play Store Chrome 159.0.8154.81 ran the Study build from `mobile-dev` at
`4d14b66`, with UpSPA Study as the Autofill service. Each website used a
disposable account at one Gmail address with `+` aliases. Evidence is
`adb logcat -s UpspaAutofill:I`; Chrome's reported field metadata came from a
local, uncommitted variant of the qualification probe that logs structural
attributes and reads no values.

| Website | Signup | Sign-in | Notes |
| --- | --- | --- | --- |
| GitHub | Filled email and new password; account created and confirmed | Filled username and password; signed in | No change needed. |
| Spotify | Filled the new password; email entered in UpSPA | Filled email and password | No change needed. |
| Amazon | KDP signup filled email and new password; the email code arrived and the account was created | KDP **Sign in with your Amazon login** filled email and password | On mobile, **Show password** starts checked, which reports the password as `text` and no recipe matches. Clear it before focusing the form. |
| Proton Mail | Needed the confirmation-field profile in its own change | Username step filled; the password step filled the account chosen in UpSPA | Android withholds the username on the password step, so an edited username is not detected there. |
| Facebook | Needed a new Desktop site profile | Needed a new Desktop site profile | Chrome 159 reports new React IDs and new hints. |
| Netflix | The reloaded page filled email and new password; the navigated page needed a new ID pair | The email step filled | The password step requires a paid membership and was not tested. Netflix ignores `+` tags, so one address allows one account. |
| Turkey e-Devlet | Detection only | Blank and synthetic identifier focus both returned `unverified-study-target` | Nothing was submitted. This is the same response as for an unknown site. |

Of the three candidate websites, Slack's signup at `slack.com` asked for an email and
a six-digit code and opened a workspace at its own `*.slack.com` host without a
password step, so no UpSPA signup is possible there. Airbnb and TikTok reached
password forms, which their own changes cover. TikTok sent no email verification
code during the device session, so its sign-in recipe is based on the measured form
only.

## Verification

The Spotify signup checkpoint passed 327 tests in each Android app variant and
27 qualification fixture tests. The Study APK signature verified and both native
ABIs were present. All eight source gates and their controls passed on a
tracked-source snapshot. Removing the exact signup hostname in an isolated copy
failed the origin regression while the valid form control still passed.

The Apple and Proton mixed-host signup checkpoint passed 324 app unit tests in
each Android variant and 27 qualification fixture tests. APK verification
found both native ABIs. All eight source gates passed with their positive and
negative controls on the tracked-source snapshot. Removing the Apple field-host
check or replacing the Proton ordered-host comparison with a field count in an
isolated copy failed the relevant regression tests. The original checks passed
in both app variants.

```sh
./apps/android/gradlew -p apps/android --offline --no-daemon --console=plain \
  -PupspaStudyFixtureCertSha256="$fixture_cert_sha256" \
  :app:testDebugUnitTest :app:testStudyUnitTest :app:assembleStudy \
  :fixtures:testQualificationUnitTest
./apps/android/gradlew -p apps/android --offline --no-daemon --console=plain \
  :ffi:verifyAndroidNative \
  -PupspaArtifact=app/build/outputs/apk/study/app-study.apk
python3 tools/security-gates/run_gates.py .
python3 tools/security-gates/test_negative_fixtures.py
python3 tools/security-gates/test_positive_fixtures.py
```

### e-Devlet detection-only device check

On the isolated Android 17 (API 37) emulator with Chrome `145.0.7632.218`
and the regular Study Autofill service selected, focusing the blank e-Devlet
password field produced `study no response reason=unverified-study-target`
in `adb logcat -s UpspaAutofill:I`. UpSPA offered no credential fill.
The blank Steam Store sign-in field on the same emulator produced a locked
response. The protected sheet showed `store.steampowered.com`, and **Cancel**
returned to Chrome with the field still blank. Both checks stopped before
credential entry or submission.
[e-Devlet sign-in](https://giris.turkiye.gov.tr/Giris/gir) · [Steam Store sign-in](https://store.steampowered.com/login/)

For the route directory checkpoint, the entries and all configured URLs were
compared with the pinned browser registry. Both Android app suites passed 96 tests
each, and the Study APK built.
The mobile security gates and their fixture controls passed on an isolated
tracked-source copy. In a temporary Kotlin source copy, removing the detection-only
check caused the e-Devlet launch regression to fail.

The HTTPS hostname checkpoint passed 111 JVM tests in each of the debug and Study
variants, with no skipped tests. The debug, Study, and fixture APKs built and all
eight mobile static gates passed on a tracked-source copy. In isolated copies,
removing Chrome's signer check failed the signer regression. Removing the exact
field comparison failed three tests covering password role, field identity, and
input shape. The valid sign-in and signup remained accepted in the field control.

The Pixel 9 API 36 emulator was updated from Chrome `133.0.6943.137` to
`158.0.8127.107` through Google Play. The installed APK's current signer matched
the pinned release certificate. Chrome's third-party mode reported
`HTTPS_HOST_ONLY` and the expected login and signup field pairs on the public
Overleaf forms. The Study diagnostic build traced a rejection to Chrome's
`maxlength="-1"` value. Chromium sends that value for a field without an
explicit maximum. The provider accepts that sentinel and continues checking all
positive limits against the recipe. [Chromium renderer](https://chromium.googlesource.com/chromium/src/+/refs/tags/158.0.8127.107/components/autofill/content/renderer/form_autofill_util.cc#1776) · [Chromium Android serialization](https://chromium.googlesource.com/chromium/src/+/refs/tags/158.0.8127.107/components/android_autofill/browser/java/src/org/chromium/components/autofill/FormData.java#132)

The fixed Study build offered the protected entry on Overleaf sign-in. A separate
Study QA installation with the same fix used a disposable profile to unlock on
the live signup page and fill both fields. A read-only browser check confirmed
the synthetic email and a password of the expected length. The page stayed
unsubmitted, and both fields were reset after verification. End-to-end account
creation and website authentication are still pending.

The updated debug and Study JVM suites passed 138 tests each. The qualification
suite passed 12 tests. Both the Study and qualification APKs built. In an
isolated copy, removing the Chrome length-sentinel handling caused the new
regression to fail. The mobile gates and their fixture controls passed.

The follow-up recipe checkpoint passed 151 JVM tests in each app variant and
12 in the qualification suite. Both APKs built and the eight mobile security
gates passed with their positive and negative fixtures. In an isolated copy,
accepting a visible D&R reCAPTCHA control failed the new regression test. The
identifier-first regression failed after restoring the unsafe Netflix
candidate. The focused n11 and Steam tests also caught deliberately weakened
field or form requirements in isolated copies. The final Study build was
installed on the Pixel 9 API 36 emulator and declined the initial Netflix and
WordPress.com requests. These checks did not submit signup or sign-in forms.

The n11 and eBay checkpoint passed 241 JVM tests in each Android app variant,
20 qualification tests, the Study build, and all eight mobile security gates
with their positive and negative controls. An isolated mutation that selected
the password field as the second-step identifier failed the field continuity
regression. On the emulator, Overleaf still offered its paired sign-in and the
signed fixture filled both steps. The regular Study APK was installed again and
remained selected as the Autofill provider. Physical-phone qualification is pending.

The Epic Games and WordPress.com checkpoint passed 242 JVM tests in each Android
app variant, 20 qualification tests, the Study and qualification builds, and all
eight mobile security gates with their controls. An isolated mutation allowing
an unapproved login subdomain failed the origin rejection regression. Overleaf's
paired sign-in remained a positive device control.

The Epic Games signup checkpoint passed 254 JVM tests in each Android app
variant and 23 fixture qualification tests. The standard Study APK built, and
all eight mobile security gates passed with their controls. Allowing an
unapproved hostname in an isolated copy failed the Epic signup regression.
The Gradle invocation ran `:app:testDebugUnitTest`, `:app:testStudyUnitTest`,
`:app:assembleStudy`, and `:fixtures:testQualificationUnitTest` offline.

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
./apps/android/gradlew -p apps/android :app:testDebugUnitTest :app:testStudyUnitTest :app:assembleStudy :fixtures:testQualificationUnitTest :fixtures:assembleQualification "-PupspaStudyFixtureCertSha256=$fixture_cert_sha256" --offline --no-daemon --console=plain
python3 tools/security-gates/run_gates.py .
python3 tools/security-gates/test_negative_fixtures.py
python3 tools/security-gates/test_positive_fixtures.py
```
