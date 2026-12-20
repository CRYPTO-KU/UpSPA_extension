# Android site status: Chrome website support

Status on 2026-12-18 for ten websites in UpSPA Study on Chrome for Android.

| Item | Value |
| --- | --- |
| Baseline commit | `4d14b6655240f9028d1ce621e3671bbb3b68324c` (`mobile-dev`, PR #38) |
| Branch | `android-sites-chrome` |
| Commits | `715e5bb4b16463f33177eead890f47e3df2c39ba` (registry entries and tests), `e02fe71` (this file), `821d6c6` (unit tests in CI), `760db2d` (test results), `8e77358` (eBay fix), `282ce03` (emulator results), `e685316` (second window), `6d16705` (manual Autofill fix), `86a00e3` (phone results), `8e8bc90` (help tip fix), then the commit that records it |
| Android version | 12 |
| Chrome version | 159.0.8154.58 |
| Phone model | |

## Status

`PASS`, `FAIL`, `FIXED needs device check`, `BLOCKED` with the step, `NOT RUN`, `N/A`.
The statuses describe this round only. The table predates the phone test.
[Phone results](#phone-results-on-2026-12-18) and
[emulator results](#emulator-results-on-2026-12-18) are listed separately. `BLOCKED` marks a step that has no usable recipe or
has never been reached on a device. Any earlier steps in that flow are NOT RUN.

| Site | Type | Signup | Sign-in | Fix or commit | Blocker |
| --- | --- | --- | --- | --- | --- |
| Google / Gmail | Registry, verify | NOT RUN | BLOCKED at the password step after **Next** | None | Sign-in: no recipe for the current-password form. Needs a password-enabled study account and an Autofill capture of that form. Signup: earlier runs stopped after the password step at phone QR verification, or at an email code that did not arrive. |
| eBay | Registry, verify | NOT RUN | Username step FIXED needs device check. BLOCKED at the password step after **Continue** | `8e77358` | Sign-in: a password recipe exists, but that screen was never reached on a device. Needs a verified study account. Signup: earlier runs stopped at a CAPTCHA before the form, or at SMS verification after it. |
| LinkedIn | Registry, verify | NOT RUN | NOT RUN | None | None known. Signup needs Desktop site. |
| Dropbox | Registry, verify | NOT RUN | NOT RUN | None | None known. |
| Overleaf | Registry, verify | NOT RUN | NOT RUN | None | None known. |
| n11 | Registry, verify | NOT RUN | NOT RUN | None | None known. |
| Quora | Registry, verify | NOT RUN | NOT RUN | None | None known. The new password appears only after the emailed code. |
| Microsoft / Outlook | Investigate | BLOCKED at form capture | BLOCKED at form capture | Registry entry in `715e5bb` | Needs the Chrome Autofill structure of each step. See below. |
| Canva | Investigate | BLOCKED at form capture | BLOCKED at form capture | Registry entry in `715e5bb` | Needs the Chrome Autofill structure of each step. See below. |
| Booking.com | Investigate | BLOCKED at form capture | BLOCKED at form capture | Registry entry in `715e5bb` | Needs the Chrome Autofill structure of each step. See below. |

Only the eBay sign-in matcher changed. eBay now serves the username field with
`autocomplete="username"`, and the recipe required `username webauthn`. It accepts
exactly those two forms. No other recipe was shown to be wrong.

## Phone results on 2026-12-18

Reported on PR #39 by the tester, on the phone and versions above. The report did not
separate signup from sign-in, so those columns are not filled in from it.

| Site | Reported | Tester's observation | Follow-up |
| --- | --- | --- | --- |
| eBay, Dropbox, Overleaf | Works | None | Confirm which flows were tested |
| n11 | Works | UpSPA does not return after the filled password is deleted | FIXED needs device check, `6d16705`. Touch and hold the field, then tap **Autofill**. |
| Quora | FAIL | An emailed code page comes first, and the password field is not detected | Signup: FIXED needs device check, `6d16705`. The manual request was accepted only on Android 16. |
| LinkedIn | FAIL | Another page opens, and the password field is not detected | Needs the form structure of that page. Signup needs Desktop site. |
| Google / Gmail | FAIL | The password page is not detected | No password-step recipe. Needs a form capture. |
| Microsoft / Outlook | FAIL | Many pages and email confirmations | No recipe. Needs a form capture if a password is requested. |
| Booking.com | FAIL | An emailed code page opens directly | No recipe. UpSPA does not fill emailed codes. N/A if no password is ever requested. |
| Canva | FAIL | Many pages and pop-ups | No recipe. UpSPA does not fill emailed codes. N/A if no password is ever requested. |

## Emulator results on 2026-12-18

Android 17 (API 37) with Chrome 149.0.7827.5, signed out, on a GitHub runner.
Each field was tapped, and nothing was typed, submitted, unlocked or filled.
"Offered" means UpSPA showed its entry. It does not prove a fill.

| Site | Signup | Sign-in |
| --- | --- | --- |
| Google / Gmail | Declined on the name step, as expected | Declined. The fields match. A Chrome help bubble was open. |
| eBay | Error page or CAPTCHA | Declined. A later run showed that the live fields match the fixed recipe. The same popup was open. |
| LinkedIn | Declined, as expected without Desktop site | Declined. The fields match. A Chrome help bubble was open. |
| Dropbox | Offered on the email step | Offered on the email step |
| Overleaf | Declined. The fields match. A Chrome help bubble was open. | No valid result |
| n11 | Offered on the password field | Offered on the email step |
| Quora | Blocked by Cloudflare | Offered |
| Microsoft / Outlook | Declined, as expected without a recipe | Declined, as expected without a recipe |
| Canva | Blocked by Cloudflare | No request reached UpSPA |
| Booking.com | Declined, as expected without a recipe | Declined, as expected without a recipe |

UpSPA declines a request when it cannot verify a second window. On Google, LinkedIn
and Overleaf that window was a Chrome popup holding one text message
(`com.android.chrome:message`) and no page content, which is how Chrome shows a help
tip. In a later run the same popup stayed attached on every form inspected, the script
could not find it on screen to close it, and UpSPA declined every request. The phone
test did not report this. `8e8bc90` accepts exactly that popup: one visible Chrome message,
two hidden buttons, and no input or web content. Any other window still makes UpSPA
decline. FIXED needs device check.

A later run, before that fix, offered on LinkedIn sign-in, Quora sign-in, and both n11
and Dropbox flows. Google sign-in and Overleaf signup were declined with the popup open.

First steps that Chrome reported to Android, each in one unnamed form:

| Page | Fields in order: `name`, `id`, `type`, hints |
| --- | --- |
| Microsoft signup, `signup.live.com` | `email`, `floatingLabelInput4`, `email`, none |
| Microsoft sign-in, `login.live.com` | `usernameEntry`, `usernameEntry`, `email`, `username webauthn` |
| Booking.com signup, `account.booking.com` | `password`, `hidden-password`, `password`, `current-password`; then `username`, `username`, `email`, `username` |
| Booking.com sign-in, `account.booking.com` | The same two fields, with `username webauthn` on the second |

## Where each flow is matched

Registry entries are in `apps/android/app/src/main/java/com/upspa/mobile/study/StudyWebsites.kt`.
Matchers are in `apps/android/app/src/main/java/com/upspa/mobile/autofill/`.

| Site | Signup matcher | Sign-in matcher | Flow shape in the code |
| --- | --- | --- | --- |
| Google / Gmail | `GoogleStudySignUp.kt` | `ChromeStudyIdentifier.kt` | Multi-step. Signup fills both new-password fields in Desktop site mode. Sign-in fills the identifier only. |
| eBay | `EbayStudySignUp.kt` | `EbayStudySignIn.kt` | Signup is on `signup.ebay.com`, saved under `https://signin.ebay.com`. Sign-in has two steps in one form. |
| LinkedIn | `LinkedInStudySignUp.kt` | `LinkedInStudySignIn.kt` | Sign-in is one form. Mobile signup hides the password, so signup needs Desktop site. |
| Dropbox | `DropboxStudySignUp.kt` | `DropboxStudySignUp.kt` | `/login` and `/register` start with the same email form. The later password forms differ. |
| Overleaf | `StudyWebsiteFormRecipes.kt` | `StudyWebsiteFormRecipes.kt` | One form each: `registerForm` and `loginForm`. |
| n11 | `N11StudySignUp.kt` | `N11StudySignIn.kt` | Signup fills only the password. Sign-in has two steps in one form. |
| Quora | `QuoraStudySignUp.kt` | `AdditionalChromeStudySignIn.kt` | Signup verifies an emailed code first. Sign-in is one form. |
| Microsoft / Outlook, Canva, Booking.com | None | None | Unqualified. UpSPA offers nothing on these forms. |

Chrome matching rejects forms inside frames. Except for the Apple and Proton
signup recipes, it also rejects fields from a different host than their form.
Earlier device evidence is in
[Android website form coverage](android-website-form-coverage.md).

## Public page checks on 2026-12-18

Each page was fetched once, signed out, with nothing submitted. The reader
returned text without HTML attributes and did not run page scripts. Field IDs,
names, types, autocomplete values, iframes and shadow DOM are therefore
not covered by this check. The emulator results above cover the first steps it reached.

| Site | Sign-in page | Signup page |
| --- | --- | --- |
| Google / Gmail | "Email or phone" and **Next**, no password field | Error page, no fields |
| eBay | HTTP 403 | HTTP 403 |
| LinkedIn | "Email or phone", "Password", a passkey option | "Email", "Password", "First name", "Last name", a "Security verification" heading |
| Dropbox | Title only | Title only |
| Overleaf | "Email", "Password", reCAPTCHA notice | "Email", "Password", reCAPTCHA notice |
| n11 | HTTP 403 | HTTP 403 |
| Quora | HTTP 403 | HTTP 403 |
| Microsoft / Outlook | Title only | Redirects to `login.live.com`, with a return address on `signup.live.com` |
| Canva | HTTP 403 | HTTP 403 |
| Booking.com | Site name only | Site name only |

The labels seen for Overleaf, LinkedIn and Google sign-in are consistent with
the existing recipes. Labels alone do not prove that a recipe still matches.

## What the three investigation sites need

For every signup and sign-in step, capture on a phone: the form host and name,
then each input in order with its `id`, `name`, `type`, `autocomplete`,
`maxlength`, visibility and focus. Never capture field values.

- **Microsoft / Outlook:** the emulator reached the first step of both flows. The
  page reader saw signup redirect from `signup.live.com` to `login.live.com`. Android reports the host but not the path, so signup and
  sign-in forms on `login.live.com` must be told apart by their fields. Confirm
  whether signup offers a password at all.
- **Canva:** [Canva's help](https://www.canva.com/help/sign-up-log-in/) says signup ends
  with an emailed code and a password can be set later in Settings. Confirm that no
  password is requested at signup. If so, signup is N/A for UpSPA. Sign-in still needs a
  capture from an account with a password.
- **Booking.com:** make the same password or code check. Signup and sign-in
  share `account.booking.com`, so their forms must also differ by fields.

Each site then also needs an enrolled origin, a signup password policy, and
tests that accept the captured form and reject altered ones.

## Phone checklist for Chrome on Android

Before starting: Android 12 or later, Chrome 135 or later, UpSPA Study selected
as the Autofill provider, and Chrome set to use another Autofill service. Fill in
the versions above. Use a study account, type credentials yourself, and keep
them out of notes and screenshots.

UpSPA should still offer while a Chrome help tip is open. If it does not, close the tip,
tap outside the field, then tap the field again. Note it if this happens every time.

For every flow, open the site from **Add an account → Create a website account**.
Check that **Cancel** leaves the fields blank, then repeat and fill. Record PASS,
FAIL or BLOCKED with the exact step.

| Flow | Steps | Pass when |
| --- | --- | --- |
| Google signup | Turn on Desktop site and reopen signup. Choose the address. Tap **Confirm password**. | Both password fields fill. |
| Google sign-in | Tap the email field and fill. Tap **Next**. | The email fills. Then note whether a password field appears. UpSPA should offer nothing there. |
| eBay signup | Tap the email field and fill. | Email and password fill. Names stay blank. Note any CAPTCHA or SMS step. |
| eBay sign-in | Fill the username or email. Tap **Continue**. Tap the password field. | The identifier fills, then the password for the same account fills. |
| LinkedIn signup | Turn on Desktop site and reopen signup. Tap the email field and fill. | Email and password fill. |
| LinkedIn sign-in | Turn off Desktop site. Tap the email field and fill. | Both fields fill. |
| Dropbox signup | Enter the email and continue. On the form with names, tap the password field and fill. | Email and password fill. Names stay unchanged. |
| Dropbox sign-in | Fill the saved email and continue. Tap the password field and confirm the same email in UpSPA. | The email fills, then the password fills. |
| Overleaf signup | Tap the email field and fill. | Email and password fill. |
| Overleaf sign-in | Tap the email field and fill. | Both fields fill. |
| n11 signup | Enter name, email and phone yourself. Tap the password field and enter the same email in UpSPA. | Only the password fills. |
| n11 sign-in | Fill the email. Tap **Giriş Yap**. Tap the password field. | The email fills, then the password fills. |
| Quora signup | Choose **Sign up with email** and verify the code. Touch and hold the password field, then tap **Autofill**. | Only the new password fills. |
| Quora sign-in | Tap the email field and fill. | Both fields fill. |
| Microsoft, Canva and Booking.com signup | Open signup and go through each step. | The link opens and UpSPA offers nothing. Note each step and whether a password is requested. |
| Microsoft, Canva and Booking.com sign-in | Open sign-in and go through each step. | The link opens and UpSPA offers nothing. Note each step and whether a password is requested. |

After any accepted signup, confirm it in UpSPA, sign out, and run that site's
sign-in flow with the same account.

## Tests in this round

| Check | Result |
| --- | --- |
| `python3 tools/security-gates/run_gates.py .` | Passed: 8 gates, 0 FAIL, 2 INFO |
| `python3 tools/security-gates/test_negative_fixtures.py` | Passed |
| `python3 tools/security-gates/test_positive_fixtures.py` | Passed |
| `:app:assembleDebug` | Passed in GitHub CI (`android-jvm`) at `821d6c6` |
| `:app:testDebugUnitTest` | Passed in GitHub CI (`android-jvm`) at `821d6c6`. For the eBay fix `8e77358`, see that check on PR #39. |
| `npm -w upspa-extension test` | Passed locally: 41 tests |
| `npm run test:js` | Passed locally: 5 tests, with WASM mocked |
| Rust core and mobile FFI tests | Passed in GitHub CI (`rust-and-bindings`) at `821d6c6` |
| Go storage provider tests | NOT RUN. Nothing in that component changed. |
| Emulator offer checks | Run on GitHub. See the results above. |
| Phone checks | Run by the tester. See the phone results above. |
