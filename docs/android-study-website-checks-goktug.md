# UpSPA Study on Android Chrome — Göktuğ

Tested on a Pixel 7 emulator running Android 17 (API 37) and Chrome 145.0.7632.218.
Baseline `mobile-dev` at `4d14b6655240f9028d1ce621e3671bbb3b68324c`.

**UpSPA offered Autofill in 12 of 20 flows**, including email-only steps.
Signup and return sign-in passed on the local fixture. No live site had both verified end to end.

## Website results

**Prompt** means UpSPA offered Autofill. It does not confirm that the site accepted the credentials.

| Website | Signup | Sign-in | Fix or remaining blocker |
| --- | --- | --- | --- |
| Steam | Stopped at email confirmation | Prompt | Updated sign-in field IDs. CAPTCHA and email verification remain. |
| Epic Games | Stopped at prior gameplay question | Rejected on email focus | Android reported the off-screen password field as visible in the mobile form. |
| Instagram | Prompt in Desktop site mode | Prompt in mobile mode | Added the observed signup field IDs and retested both modes. |
| Zoom | Stopped at birth year in Desktop site mode | Email prompt only | Updated signup guidance. Email verification remains. |
| D&R | Reached phone verification | Prompt | UpSPA filled both fields. The password was manually replaced before submission. |
| Stack Overflow | Filled, then rate-limited | Prompt | Check account status before retrying signup. |
| Asana | Stopped at work email | Email prompt only | Added the observed email field ID. Requires an approved inbox. |
| Figma | Stopped at email | Prompt | Added sign-in matching only. |
| Pinterest | Stopped at email | Prompt | Added sign-in matching only. |
| Uber | Signup branch untested | Shared email prompt only | Added email matching. Neither branch was tested beyond the shared screen. |

Figma, Pinterest and Uber require an approved saved account to verify filling.

## Local checks

Debug and Study each passed 433 JVM tests. All 48 Rust FFI tests and eight security gates passed.
Removing the Steam host check in an isolated copy caused two tests to fail as expected.
