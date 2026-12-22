# Android site status: Chrome website support (Ahmet)

Status on 2026-12-18 for ten assigned websites in UpSPA Study on Chrome for Android.

| Item | Value |
| --- | --- |
| Baseline commit | `4d14b6655240f9028d1ce621e3671bbb3b68324c` (`mobile-dev`, PR #38) |
| Assignee | Ahmet Rustu Yigit (`sundanc`) |
| Android version | Pending on-device run |
| Chrome version | Pending on-device run (requires >= 135) |
| Phone model | Pending on-device run |

## Status summary

Statuses follow this round only: `PASS`, `FAIL`, `FIXED needs device check`, `BLOCKED` with the step, `NOT RUN`, `N/A`.
No Android device or emulator was available on the Linux host, so every on-device check is `NOT RUN`. `BLOCKED` marks a step that has no usable recipe or has not been verified on a device. Live headless Chrome probes (Pixel 9, Android 15, Chrome 135 mobile UA, 412x915 viewport) were run against all ten sites to inspect current DOM structures and flag suspected recipe drift before on-device testing.

| Site | Type | Signup | Sign-in | Local change | Blocker / live DOM finding |
| --- | --- | --- | --- | --- | --- |
| Adobe | Registry, verify | NOT RUN | BLOCKED at PasswordForm step 2 | None | Sign-in step 1 (`EmailForm`) matches `AdobeStudySignIn.kt` on live DOM. Step 2 (`PasswordForm`) remains unverified on-device because the study account hit email verification before the password screen (`docs/android-website-form-coverage.md` L97). |
| WordPress.com | Registry, verify | NOT RUN (passwordless) | NOT RUN | None | Live `/log-in` returns HTTP 403 to headless Chrome (matches `form-coverage.md` L78); requires real phone check. `/start/account/user/` redirects to `/start/account/user-social` (email-only passwordless signup); password is set afterward at `my.wordpress.com/me/security/password`. |
| Apple Account / iCloud | Registry, verify | NOT RUN | NOT RUN (suspected hint drift) | None | Live signup (`account.apple.com/account` -> `appleid.apple.com/widget/account/`) matches `AppleStudySignUp.kt` (12 fields, mixed host, generated IDs). On live sign-in (`idmsa.apple.com` iframe), headless DOM showed `account_name_text_field` with `autocomplete="off"` vs `listOf("username", "webauthn")` in `AdditionalChromeStudySignIn.kt` L17. Kept untouched pending real Android Chrome AssistStructure capture. |
| Reddit | Registry, verify | NOT RUN | NOT RUN | None | Live `/login/` (after JS challenge) and `/register/` shadow-DOM fields match `RedditStudySignIn.kt` and `RedditStudySignUp.kt`. Verify JS challenge and post-email-verification visibility flags on phone. |
| Discord | Registry, verify | NOT RUN | NOT RUN | None | Live `/login` and `/register` match `DiscordStudyWebForms.kt` exactly (`uid_*` IDs, `global_name` maxLength 32, autocomplete tokens). Verify authenticated behavior of `passwordSettingsUrl` (`discord.com/channels/@me`) on phone. |
| Biletinial | Registry, verify | NOT RUN (suspected hint drift) | NOT RUN | None | Live `/tr-tr/WebLogin` (`frmLogin`) matches `AdditionalChromeStudySignIn.kt` exactly. On live `/tr-tr/WebLogin/Register?lang=tr` (`frmRegister`), `BirthDate` now has `autocomplete="bday"` and `maxlength="10"`, whereas `BiletinialStudySignUp.kt` L21 expects `hints = emptyList()`. Kept untouched pending real Android Chrome AssistStructure capture. |
| Box | Registry, verify | NOT RUN | NOT RUN | None | Live `/login/popup`, standard `/login`, and `/signup/n/personal?tc=annual` (redirects to `/signup/personal?tc=annual`) match `BoxStudySignIn.kt`, `ChromeStudyIdentifier.kt`, and `BoxStudySignUp.kt` exactly. |
| Notion | Investigate | BLOCKED (passwordless signup, no recipe) | BLOCKED (no recipe yet) | Added to `StudyWebsites.kt` (`formsUnqualified = true`) | `notion.so/login` redirects to `app.notion.com/login`. Tapping Email opens an unnamed form with email (React ID `:r*:`, `autocomplete="username"`) and password (`autocomplete="current-password"`). Signup at `app.notion.com/signup` is email-code / passwordless first. Sign-in recipe is feasible after Android AssistStructure capture on `app.notion.com`. |
| Twitch | Investigate | BLOCKED (no recipe yet) | BLOCKED (no recipe yet) | Added to `StudyWebsites.kt` (`formsUnqualified = true`) | `www.twitch.tv/login` (and `m.twitch.tv/login` redirect) renders `login-submit-form` with `id="login-username"` (`autocomplete="username webauthn"`). `www.twitch.tv/signup` renders `SocialAuthInitForm` with `id="email-input"`. High feasibility for identifier and two-step password recipes after capturing step 2 on-device and checking verification/CAPTCHA gates. |
| Yahoo Mail | Investigate | BLOCKED (no recipe yet) | BLOCKED (no recipe yet) | Added to `StudyWebsites.kt` (`formsUnqualified = true`) | `login.yahoo.com/` renders `challenge-form` with `id="username"` `name="username"` (two-step sign-in). `login.yahoo.com/account/create` renders a multi-step wizard starting with `firstName`/`lastName` (max 32) and requires phone/SMS verification. Medium feasibility for sign-in (Yahoo often routes to push/code/passkey); low-to-medium feasibility for signup. |

## Suspected recipe drifts (held pending on-device AssistStructure capture)

`ChromeStudyAutofill.kt` requires `input.hints == listOf(autocomplete)` whenever Chrome exposes an `autocomplete` attribute in `htmlInfo`, and each site matcher requires exact field equality. Because headless Linux Chrome DOM attributes can differ from Android Chrome's `AssistStructure.ViewNode.autofillHints` (for example, WebAuthn hints when no platform authenticator is present), neither recipe was changed speculatively:

1. Biletinial signup (`apps/android/app/src/main/java/com/upspa/mobile/autofill/BiletinialStudySignUp.kt` L21):
   - Current recipe: `ChromeFormField("BirthDate", "BirthDate", "text", emptyList())`
   - Live mobile DOM on 2026-12-18: `id="BirthDate" name="BirthDate" type="text" autocomplete="bday" maxlength="10"`
   - Candidate fix if confirmed on Android Chrome: update `birthDate` hints to `listOf("bday")` (or accept both if Chrome varies by version) and update `BiletinialStudySignUpTest.kt`.

2. Apple Account sign-in (`apps/android/app/src/main/java/com/upspa/mobile/autofill/AdditionalChromeStudySignIn.kt` L17):
   - Current recipe: `ChromeFormField("account_name_text_field", "account_name_text_field", "text", listOf("username", "webauthn"))`
   - Live headless DOM on 2026-12-18: `id="account_name_text_field" name="" type="text" autocomplete="off"`
   - Candidate fix if confirmed on Android Chrome: check whether real Android Chrome with WebAuthn enabled still exposes `listOf("username", "webauthn")`. Only update `AdditionalChromeStudySignIn.kt` and `AdditionalChromeStudySignInTest.kt` if on-device AssistStructure confirms `listOf("off")` or `emptyList()`.

## Phone verification checklist

Run on an Android phone with Chrome >= 135 and UpSPA Study set as the active Autofill service:

| Flow | Action on phone | Expected result |
| --- | --- | --- |
| Adobe signup | Open Acrobat link, tap Create a free account, tap email field. | Email and new password fill on `Form-SignupIntroduction`. |
| Adobe sign-in | Fill email on `EmailForm`, complete verification if prompted, capture `PasswordForm`. | Email fills on step 1; record AssistStructure for `PasswordForm` step 2. |
| WordPress.com signup | Enter email on `/start/account/user/`, confirm link, then open `my.wordpress.com/me/security/password`. | Passwordless signup completes; check password setup form. |
| WordPress.com sign-in | Fill identifier at `/log-in`, then confirm the same saved account in UpSPA on the password screen. | Identifier fills, then current password fills after confirmation. |
| Apple signup | Fill name/date/email on `account.apple.com/account`, tap password field, enter same email in UpSPA. | New password and confirm password fill. |
| Apple sign-in | Open Apple Developer sign-in (`idmsa.apple.com`), tap account name field. | Username and password fill (or capture AssistStructure if hint drifted). |
| Reddit signup | Verify email on `/register/`, then open UpSPA on username and password step. | Username and new password fill. |
| Reddit sign-in | Pass JS challenge on `/login/`, tap username field. | Username and current password fill; hidden OTP/CAPTCHA nodes stay empty. |
| Discord signup | Open `/register`, tap email field; enter display name, username, birth date yourself. | Email and new password fill. |
| Discord sign-in | Open `/login`, tap email field. | Email and current password fill. |
| Biletinial signup | Open `/tr-tr/WebLogin/Register?lang=tr`, tap email field. | Email and both new password fields fill (or capture `BirthDate` hints if rejected). |
| Biletinial sign-in | Open `/tr-tr/WebLogin`, tap email field. | Email and current password fill. |
| Box signup | Open personal signup, tap email field; fill name and CAPTCHA yourself. | Email and new password fill. |
| Box sign-in | Open `/login/popup` (and test standard `/login` identifier step). | Both fields fill on `/login/popup`; email fills on `/login`. |
| Notion signup and sign-in | Open links from Study directory; tap Email on `app.notion.com/login`. | Links open with unqualified-form notice; UpSPA offers nothing. Capture AssistStructure for sign-in steps. |
| Twitch signup and sign-in | Open links from Study directory; proceed past username/email step. | Links open with unqualified-form notice; UpSPA offers nothing. Capture AssistStructure for step-2 password forms. |
| Yahoo Mail signup and sign-in | Open links from Study directory; proceed past username step. | Links open with unqualified-form notice; UpSPA offers nothing. Capture AssistStructure and note phone/passkey gates. |

## Tests in this round

| Check | Result |
| --- | --- |
| `python3 tools/security-gates/run_gates.py .` | Passed: 8 gates, 0 FAIL, 3 INFO |
| `python3 tools/security-gates/test_negative_fixtures.py` | Passed: 8/8 isolated negative fixtures |
| `python3 tools/security-gates/test_positive_fixtures.py` | Passed: 1/1 positive fixture clean |
| `./apps/android/gradlew -p apps/android :app:testDebugUnitTest --no-daemon` | Passed: 64 test classes, 428 tests, 0 failures, 0 errors, 0 skipped (StudyWebsitesTest: 17/17, StudyAndroidAppsTest: 22/22) |
| `./apps/android/gradlew -p apps/android :app:testStudyUnitTest --no-daemon` | Passed: 64 test classes, 428 tests, 0 failures, 0 errors, 0 skipped (StudyWebsitesTest: 17/17, StudyAndroidAppsTest: 22/22) |
| `./apps/android/gradlew -p apps/android :app:assembleDebug --no-daemon` | Passed (BUILD SUCCESSFUL) |
| On-device Chrome Autofill checks | NOT RUN on this host (no Android device or emulator) |
