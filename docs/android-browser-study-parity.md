# Android support for browser-study services

The implementation starts on `ozan/mobile-prototype` at `4b29ed1`.
The service reference is `UpSPA_Extension_User_Study_Version` at
`5a3480bff9e0555865d314ec5813c853ab26ac49`, using
`packages/extension/src/shared/supportedSites.ts`, `docs/SUPPORTED_SITES.md`,
and the live pilot in `docs/USER_STUDY.md`.

## Implementation status

The source contains password matchers for 51 of 54 website flows. Device
checks verified 49 flows, including paired Amazon sign-in on the KDP account
page. Both counts cover the 27 password services among the 28 browser-study entries.
The directory also lists three [unqualified additions](android-site-status-ahmet.md).
e-Devlet remains detection-only. Android password Autofill is implemented
and verified for 16 of 24 services with Android integrations. This includes
Acrobat Reader signup on a managed device. The unmanaged count is 15.

| Surface | Status |
| --- | --- |
| Android study app | Local study setup, protected unlock, the vault, pending signup confirmation and master-password rotation are implemented. |
| Signed fixture | Android Autofill implements signup and sign-in for the pinned fixture. Automated checks and emulator verification are recorded in the facilitator guide. |
| Study websites | Apple Account, Amazon, Proton Mail, Overleaf, Biletinial, D&R, Stack Overflow, LinkedIn, Instagram, Facebook, GitHub, n11, Box, Dropbox, Spotify, Reddit, Quora, Asana, Epic Games, Discord, Steam, and Zoom have device-verified forms for both flows. Asana, Dropbox, Epic Games, Proton Mail, WordPress.com, and Zoom require explicit account confirmation on the password screen. Facebook uses Chrome's Desktop site mode for both forms. Google Account, LinkedIn, Instagram, and Zoom signup also use it. Steam signup Autofill passed on the public completion form. The CAPTCHA and email transition still need verification. WordPress.com has a sign-in recipe. Apple Account and Amazon sign-in were verified with seeded Study records. eBay, Netflix, Adobe, and Google Account have signup recipes. Amazon, Proton, Adobe, Asana, Dropbox, eBay, Epic Games, Google Account, Netflix, Spotify, WordPress.com, and Zoom have identifier Autofill on the first sign-in step. See device results for each form and route. [Website form coverage and verification](android-website-form-coverage.md) |
| Official Android apps | 16 of 24 services with Android app integrations have verified password Autofill, including managed Acrobat Reader signup through Chrome. 15 are verified on unmanaged devices. Proton Mail, Dropbox, LinkedIn, Discord, and Zoom Workplace have native signup and sign-in recipes. Facebook, Facebook Lite, Reddit, and Spotify have native password sign-in recipes. Amazon Shopping has signup password generation in its signed app WebView. Box supports signup and password sign-in in its signed app WebView. Quora supports both in its signed app WebView on the qualified Android 17 configuration. Sign-in from GitHub Mobile, WordPress, and Jetpack uses Chrome Autofill. Asana and both Epic Games releases use Chrome Autofill for signup and sign-in. The Study vault can open 30 verified app releases. Its Android directory covers 25 services, including one detection-only entry. See [native app coverage](#native-app-coverage). |
| Existing account and record refresh | The study app disables both actions pending independent review of the device storage boundary. This affects pilot parity for Gmail. |

[Study facilitator guide](android-study-facilitator.md) · [Overleaf supported browsers](https://docs.overleaf.com/troubleshooting-and-support/supported-browsers)

The WordPress.com website card guides participants through the publisher's
passwordless signup at `/start/account/user/`. WordPress.com handles email confirmation.
Password settings and the qualified password sign-in are separate actions.
The signup guidance is outside the password Autofill count.
[WordPress.com signup and password verification](android-website-form-coverage.md#additional-study-forms)

## Coverage

The registry defines 28 candidate services. Each of the 27 password services has a signup and a sign-in flow, for 54 website flows. D&R signup and sign-in and Gmail import
and sign-in are the browser pilot's live tasks. Gmail password change is optional.
Overleaf is the first Android website candidate and Spotify is the next candidate with
distinct signup and login origins. e-Devlet remains detection-only with synthetic inputs.

The origin in this table describes the browser study's enrollment namespace. Match and
qualify each live form separately, including when signup, sign-in and password change
occur at different origins. Reuse the maintained Rust encoder and validation contracts.
The browser study supplies flow and policy evidence. Existing generated records from that
study require a separate compatibility decision before reuse.

For website password flows, **Verified** means Autofill was exercised on a live
form. **Implemented** means a password matcher exists and still needs a live
device check. **Pending** means the password matcher still needs form or
account-binding evidence. The Android columns show which app flows have
implemented and device-verified password Autofill. Counts are per password
service and include matching native forms, in-app WebViews, and Chrome tabs
opened by the app's own account flow.

| Android password flows | Implemented | Device-verified |
| --- | --- | --- |
| Signup | 12 of 24 | 11 of 24 |
| Sign-in | 16 of 24 | 14 of 24 |
| Both signup and sign-in | 10 of 24 | 9 of 24 |

The implemented count includes n11's grant-gated native matchers. Managed
Acrobat Reader contributes one verified signup. The two Steam apps can open
the qualified Steam Store form, but that form signs in to the Store. The Steam
Android sign-in count requires a password form that authenticates the app.

### Open Android password flows

The checklist tracks the 13 signup and 10 sign-in flows outside the 25
device-verified app flows. The open total includes two deferred Gmail flows,
leaving 12 signup and nine sign-in flows in active scope. Each service and
direction counts once. A verified Chrome fill counts toward app coverage only
when the official app launches the flow for its own account operation.

| App integration | Signup | Sign-in |
| --- | --- | --- |
| Gmail | Deferred. The Google Account system component and its association need qualification. | Deferred. The Google Account system component and its association need qualification. |
| [Facebook and Lite](#facebook-play-release) | Needs a signup-specific password form or a framework continuation tied to the verified email. The captured password requests lacked both. | Verified in both apps. |
| [Instagram and Lite](#spotify-and-instagram-play-releases) | Both apps reached their blank signup password. Their requests still need trustworthy destination and account evidence. | The shared Meta forms need evidence distinguishing the Instagram account origin from Facebook. |
| [GitHub Mobile](#github-mobile-play-release) | The pinned app disables signup on its OAuth handoff. The Study card opens qualified standalone Chrome signup. | Verified app Chrome handoff. |
| [n11](#n11-play-release) | Matcher implemented for the pinned signup layout. Delivery requires a publisher credential-sharing statement. | Email and password matchers are implemented for the pinned two-step form. Delivery requires publisher credential sharing. The protected password step asks the participant to confirm the same saved email. |
| [Biletinial](#biletinial-play-release) | Needs a publisher credential-sharing statement or a qualified app-owned Chrome route. | Needs a publisher credential-sharing statement or an app-owned Chrome route. Inspecting the Wallet handoff requires an authorized account. |
| [Reddit](#reddit-play-release) | Android returned no Autofill request for the blank signup password on either tested release. | Native Autofill verified on 2026.48.1. The exact 2026.48.2 release uses the same matcher and still needs delivery verification. |
| [Acrobat Reader and Express](#acrobat-reader-direct-release) | Verified managed Acrobat Reader Chrome handoff. Express still needs a qualified route. | The Study provider accepted the first email request from [managed Reader's Chrome tab](#managed-acrobat-reader-sign-in). The returning-password matcher is implemented. Device verification needs a recognized account to clear Adobe’s email challenge. The native routes need an exact authentication-host association. |
| [Spotify](#spotify-and-instagram-play-releases) | Needs an Autofill-enabled signup password editor and evidence binding it to the verified email. | Verified native on the pinned release. |
| [Netflix](#native-app-coverage) | Needs a password form and publisher credential sharing or a qualified app-owned Chrome handoff. | Needs an app-authenticating password form. The last captured routes exposed an identifier or returned to Home. |
| [Amazon Shopping](#ebay-and-amazon-shopping-preflight) | Verified in the app WebView. | Identifier implemented and verified in the app WebView. The latest study signup passed email verification and requires phone verification before Amazon recognizes the account. |
| [eBay](#ebay-and-amazon-shopping-preflight) | The native email check returned a network error. The signup password remains unobserved. | Native identifier verified. A separate native form exposes both editors and opened protected unlock. Password delivery still needs qualification. |
| [D&R](#dr-play-release) | Needs publisher credential sharing or a qualified app-owned Chrome handoff. | Needs publisher credential sharing or a qualified app-owned Chrome handoff. |
| [WordPress and Jetpack](#wordpress-play-release) | The observed signup route uses email activation. A qualified app-linked first-password form is still needed. | Verified app Chrome handoff in both apps. |
| [Steam Mobile and Chat](#steam-mobile-sign-in-preflight) | The Chrome completion-form matcher is implemented. The app-owned signup route still needs a verified transition through Steam's CAPTCHA and email check. | Needs an app-authenticating password flow. The verified Chrome Store fill authenticates the Store. |

The December 7 follow-up checked Inbox, Spam, and All Mail after switching to
each requested account and confirming which mailbox was active. Earlier
Reddit, Instagram Lite, and managed Acrobat checks had confirmed the intended
account was listed in the Proton menu while a different account's folder was
active. The corrected mailboxes showed no fresh matching verification messages
for those earlier requests or for the pending Amazon signup.

### Coverage by service

| Service | Browser-study enrolled origin | Website signup | Website sign-in | First-party Android candidate | Android signup | Android sign-in |
| --- | --- | --- | --- | --- | --- | --- |
| Google / Gmail | `https://accounts.google.com` | Verified | Pending, deferred | Gmail [`com.google.android.gm`](https://play.google.com/store/apps/details?id=com.google.android.gm) | Pending | Pending |
| Apple Account / iCloud | `https://account.apple.com` | Verified | Verified | Apple documents browser access. [Apple Support](https://support.apple.com/en-us/111001) | Website only | Website only |
| Facebook | `https://www.facebook.com` | Verified | Verified | [Facebook](https://play.google.com/store/apps/details?id=com.facebook.katana) and [Facebook Lite](https://play.google.com/store/apps/details?id=com.facebook.lite) | Pending in both apps | Verified native in both apps |
| Instagram | `https://www.instagram.com` | Verified | Verified | [Instagram](https://play.google.com/store/apps/details?id=com.instagram.android) and [Instagram Lite](https://play.google.com/store/apps/details?id=com.instagram.lite) | Pending in both apps | Pending in both apps |
| Overleaf | `https://www.overleaf.com` | Verified | Verified | Overleaf directs mobile users to its website. [Overleaf mobile guidance](https://www.overleaf.com/learn/how-to/Can_I_use_Overleaf_on_an_iPad_or_other_mobile_devices%3F) | Website only | Website only |
| LinkedIn | `https://www.linkedin.com` | Verified | Verified | [`com.linkedin.android`](https://play.google.com/store/apps/details?id=com.linkedin.android) | Verified native | Verified native |
| GitHub | `https://github.com` | Verified | Verified | [`com.github.android`](https://play.google.com/store/apps/details?id=com.github.android) | Separate website route | Verified app Chrome handoff |
| n11 | `https://www.n11.com` | Verified | Verified | [`com.dmall.mfandroid`](https://play.google.com/store/apps/details?id=com.dmall.mfandroid) | Matcher implemented, publisher grant pending | Matchers implemented, publisher grant pending |
| Biletinial | `https://biletinial.com` | Verified | Verified | [`com.DijitalSahne.Biletinial`](https://play.google.com/store/apps/details?id=com.DijitalSahne.Biletinial) | Pending | Pending |
| Stack Overflow | `https://stackoverflow.com` | Verified | Verified | Former Android app discontinued. [Stack Exchange](https://meta.stackexchange.com/questions/154797/do-stack-overflow-and-other-stack-exchange-sites-have-an-app-i-can-use) | Website only | Website only |
| Reddit | `https://www.reddit.com` | Verified | Verified | [`com.reddit.frontpage`](https://play.google.com/store/apps/details?id=com.reddit.frontpage) | Pending | Verified native |
| Discord | `https://discord.com` | Verified | Verified | [`com.discord`](https://play.google.com/store/apps/details?id=com.discord) | Verified native | Verified native |
| Zoom | `https://zoom.us` | Verified | Verified | Zoom Workplace [`us.zoom.videomeetings`](https://play.google.com/store/apps/details?id=us.zoom.videomeetings) | Verified native | Verified native |
| Dropbox | `https://www.dropbox.com` | Verified | Verified | [`com.dropbox.android`](https://play.google.com/store/apps/details?id=com.dropbox.android) | Verified native | Verified native |
| Box | `https://account.box.com` | Verified | Verified | [`com.box.android`](https://play.google.com/store/apps/details?id=com.box.android) | Verified in-app WebView | Verified in-app WebView |
| Adobe | `https://auth.services.adobe.com` | Verified | Implemented | Several products, including [Acrobat Reader](https://play.google.com/store/apps/details?id=com.adobe.reader) and [Express](https://play.google.com/store/apps/details?id=com.adobe.spark.post). Select and qualify each relevant product independently. | Verified managed Acrobat Reader Chrome handoff. Express pending | Pending in both apps |
| Spotify | `https://accounts.spotify.com` | Verified | Verified | [`com.spotify.music`](https://play.google.com/store/apps/details?id=com.spotify.music) | Pending | Verified native |
| Netflix | `https://www.netflix.com` | Verified | Pending | [`com.netflix.mediaclient`](https://play.google.com/store/apps/details?id=com.netflix.mediaclient) | Pending | Pending |
| Amazon | `https://www.amazon.com` | Verified | Verified | Amazon Shopping [`com.amazon.mShop.android.shopping`](https://play.google.com/store/apps/details?id=com.amazon.mShop.android.shopping) | Verified in-app WebView | In-app email step only |
| eBay | `https://signin.ebay.com` | Verified | Implemented | [`com.ebay.mobile`](https://play.google.com/store/apps/details?id=com.ebay.mobile) | Pending | Native identifier verified. Paired native form implemented. |
| D&R | `https://www.dr.com.tr` | Verified | Verified | [`tr.com.dr.android`](https://play.google.com/store/apps/details?id=tr.com.dr.android) | Pending | Pending |
| Proton Mail | `https://account.proton.me` | Verified | Verified | [`ch.protonmail.android`](https://play.google.com/store/apps/details?id=ch.protonmail.android) | Verified native | Verified native |
| WordPress.com | `https://wordpress.com` | Pending first password | Verified | [Jetpack](https://play.google.com/store/apps/details?id=com.jetpack.android) and [WordPress](https://play.google.com/store/apps/details?id=org.wordpress.android). Confirm the relevant WordPress.com flow per app. [WordPress.com guidance](https://wordpress.com/support/apps/) | Pending first password | Verified app Chrome handoff in both apps |
| Turkey e-Devlet | `https://giris.turkiye.gov.tr` | Detection only | Detection only | [`tr.gov.turkiye.edevlet.kapisi`](https://play.google.com/store/apps/details?id=tr.gov.turkiye.edevlet.kapisi). Detection only on all Android surfaces. | Detection only | Detection only |
| Quora | `https://www.quora.com` | Verified | Verified | [`com.quora.android`](https://play.google.com/store/apps/details?id=com.quora.android) | Verified in-app WebView on Android 17 | Verified in-app WebView |
| Steam | `https://store.steampowered.com` | Verified on password form | Verified | [Steam Mobile](https://play.google.com/store/apps/details?id=com.valvesoftware.android.steam.community) and [Steam Chat](https://play.google.com/store/apps/details?id=com.valvesoftware.android.steam.friendsui) | Pending | Verified Steam Store fill in Chrome. App sign-in pending |
| Epic Games | `https://www.epicgames.com` | Verified | Verified | [Epic Games](https://play.google.com/store/apps/details?id=com.epicgames.ega) and [Epic Games Store](https://store.epicgames.com/mobile/android) are separate publisher distributions. Confirm each flow independently. | Verified app Chrome handoff for both releases | Verified app Chrome handoff for both releases |
| Asana | `https://app.asana.com` | Verified | Verified | [`com.asana.app`](https://play.google.com/store/apps/details?id=com.asana.app) | Verified app Chrome handoff | Verified app Chrome handoff |

Aliases, signed-in dashboards, reset links, federated buttons, consent, CAPTCHA and
OTP are distinct surfaces. The presence of a route in the browser adapter does not
qualify Android to fill it. App links above identify publishers' distributions for
preflight and convey no Autofill eligibility.

- **Overleaf** uses `/login` and `/register` at its enrolled origin.
- **D&R** uses `/uyeol` and `/login` in the pilot. Qualify the app on device
  and leave name, phone, consent and challenge fields to the participant.
- **Gmail** has pilot import and two-step sign-in. Review `myaccount.google.com` separately
  for the optional password change. The account sign-in flow on Android can involve
  system UI, which requires qualification separate from the Gmail app listing.
- For **Spotify**, qualify its staged flows, `www.spotify.com` signup and the official app
  separately. Each needs evidence for its relationship to the login origin.
- For **n11**, signup Autofill and the email-to-password sign-in path are verified in Chrome
  on the emulator. The registry has no validated password-change route.
- **eBay** uses an approved signup host for the exact personal-account form. Its
  pending records use the sign-in origin. The later sign-in password step and
  account settings need qualification.
- **Asana** supports signup and sign-in in the Chrome tabs opened by the
  signed app. Account-settings forms still need qualification.
- Qualify each **Adobe** product independently. Adobe Account Access provides
  passwordless approval. [Adobe Account Access](https://helpx.adobe.com/account/individual/sign-in-and-security/sign-in-methods/set-up-passwordless-sign-in-with-adobe-account-access-app.html)

### Initial Android association evidence

On 2026-12-03, direct HTTPS requests without redirects returned JSON from the two
Spotify origins, D&R and Google Accounts. These are public statements for use during
qualification. The installed APK signer and delivery surfaces still need device evidence.

| Origin | Published result | Consequence |
| --- | --- | --- |
| `https://accounts.spotify.com` and `https://www.spotify.com` | Both list `get_login_creds` for `com.spotify.music` with the same certificate digest. | The tested Play APK matches the published signer. A staged native sign-in recipe still needs account binding and password-step evidence. [Login origin statement](https://accounts.spotify.com/.well-known/assetlinks.json) · [Signup origin statement](https://www.spotify.com/.well-known/assetlinks.json) |
| `https://www.dr.com.tr` | Lists `handle_all_urls` for `tr.com.dr.android`. | Browser pilot candidate. The published relation permits link handling. [D&R statement](https://www.dr.com.tr/.well-known/assetlinks.json) |
| `https://accounts.google.com` | Returns no direct password-sharing statement for the Gmail Android package. | Qualify the surface Android actually uses for Google account sign-in. [Google Accounts statement](https://accounts.google.com/.well-known/assetlinks.json) |
| `https://www.overleaf.com` | The DAL endpoint returned HTTP 404. | Start with the website. [Overleaf mobile guidance](https://www.overleaf.com/learn/how-to/Can_I_use_Overleaf_on_an_iPad_or_other_mobile_devices%3F) |
| `https://account.proton.me` | Lists `get_login_creds` for `ch.protonmail.android`. The certificate matches the single signer of the official 7.12.4 APK (version code 19338). | First Study app integration, with an installed signer and current statement check. [Proton's Android release](https://github.com/ProtonMail/android-mail/releases/tag/7.12.4%2819338%29) · [Proton Account statement](https://account.proton.me/.well-known/assetlinks.json) |

## Native app coverage

**Vault → Add account → Find installed apps** separates verified installed
releases from publisher listings. The directory covers 25 of the 28 browser-study
services. It has 35 publisher links because some services have multiple products or
distribution channels. Apple Account, Overleaf, and Stack Overflow have no current
Android app in the roster. e-Devlet is detection-only and has no directory actions.

Apple documents Apple Account sign-in in the Android versions of Apple Music
and Apple TV. The Study roster covers iCloud through its website. Direct
HTTPS requests found no verified credential-sharing relation for them. The
Account and former Apple ID endpoints returned HTTP 403, the `idmsa.apple.com`
and iCloud endpoints returned HTTP 404, and the Apple Music and TV endpoints
published link handling only.
[Apple Account sign-in guidance](https://support.apple.com/en-us/111001) · [Apple Music association](https://music.apple.com/.well-known/assetlinks.json) · [Apple TV association](https://tv.apple.com/.well-known/assetlinks.json)

Apple's China product page links to Xiaomi and Tencent, which both listed
Apple Music 7.0.3 during the 2026-12-05 check. Xiaomi's public download
control produced no file on the test connection. Tencent's publisher package
endpoint returned HTTP 567 over HTTPS. Installed-signer and account-form
checks still need an available release from an Apple-linked store.
[Apple's Android download links](https://www.apple.com.cn/apple-music/) · [Xiaomi listing](https://app.mi.com/details?id=com.apple.android.music) · [Tencent listing](https://sj.qq.com/appdetail/com.apple.android.music)

| Capability | Services |
| --- | --- |
| Native Autofill on the approved release | Proton Mail 7.12.4 (19338), Dropbox 501.2.2 (50120200), LinkedIn 4.1.1280 (218800), and Discord 356.11 Stable (356011) for signup and sign-in. Reddit 2026.48.1 (2648030), Facebook 589.0.0.103.55 (707827228), Facebook Lite 540.0.0.10.104 (517602160), and Spotify 9.2.4.2659 (148916405) for sign-in. Zoom Workplace 7.2.5.45052 (6702050) supports [signup](#zoom-workplace-password-signup) and [sign-in](#zoom-workplace-password-sign-in). See the [Proton Mail](#proton-mail-in-the-study-app), [Dropbox](#dropbox-play-release), [Reddit](#reddit-play-release), [LinkedIn](#linkedin-play-release), [Facebook](#facebook-play-release), [Facebook Lite](#facebook-lite-play-listed-release), [Spotify](#spotify-and-instagram-play-releases), [Zoom Workplace](#zoom-workplace-password-sign-in), and [Discord](#discord-launcher) verification notes. |
| Password Autofill in a WebView inside the approved app | Box 7.7.687 (7070687) for personal signup and password sign-in after explicit email confirmation. Quora 3.2.47 (30295) for paired email and password sign-in, and signup password generation after email verification on Android 17 with WebView 145. Amazon Shopping 32.20.2.100 (1243262206) for signup password generation. See [Amazon Shopping](#ebay-and-amazon-shopping-preflight), [Box](#box-android-preflight) and [Quora](#quora-play-release). |
| Password Autofill in a Chrome tab opened by an approved app | GitHub Mobile 1.287.0 (958) for GitHub.com sign-in. WordPress 28.0 (280030284) and Jetpack 28.1 (281030402) for sign-in with account confirmation. Asana 26.27.2 (26270201) for signup and sign-in. Epic Games Store 1.7.6 (50115) and Epic Games Play 1.7.4 (3113) for signup and sign-in. Epic sign-in uses account confirmation. See [Asana](#asana-launcher), [GitHub Mobile](#github-mobile-play-release), [WordPress](#wordpress-play-release), [Jetpack](#jetpack-direct-release), [Epic Games Store](#epic-games-store-browser-handoff), and [Epic Games Play](#epic-games-play-app-browser-handoff). |
| Password Autofill in a Chrome tab opened by an approved app on a managed device | Acrobat Reader 25.12.1.42780 (1931242780) for Adobe Account signup. See [managed Acrobat Reader signup](#managed-acrobat-reader-signup). |
| First-step identifier Autofill in a Chrome tab opened by an approved app | Epic Games Store 1.7.6 (50115). See [Epic Games Store](#epic-games-store-browser-handoff). |
| First-step native identifier Autofill on the approved release | eBay 6.284.0.2 (6284002) on Android 16 and 17. The separate paired form reached protected unlock on Android 16. Password delivery still needs qualification. |
| First-step identifier Autofill in a WebView inside the approved app | Amazon Shopping 32.20.2.100 (1243262206). The exact embedded Amazon.com email form fills the saved address. Its password step still needs qualification. |
| Verified Steam Store sign-in in Chrome | Steam Mobile 3.10.11 (10928360) and Steam Chat 1.1 (10167321) open the Steam Store from their account creation links. The Store's **Sign in** action and the Study cards' direct browser route lead to the verified Chrome form. Native Autofill and returning an authenticated session to the apps still need qualification. See [Steam Mobile sign-in preflight](#steam-mobile-sign-in-preflight). |
| Verified launcher on an approved release | Gmail 2025.03.02.732962214.Release (65012164), Instagram 457.0.0.55.73 (386314341), Instagram Lite 540.0.0.10.104 (1123078070), Adobe Acrobat Reader 25.12.1.42780 (1931242780), Adobe Express 32.1.2 (967), eBay 6.284.0.2 (6284002), n11 19.11.2 (363), D&R 4.4.2 (4420), Biletinial 3.2.2 (534), Asana 26.27.2 (26270201), and Netflix 9.95.0 build 3 (74836). |
| Launcher implemented for a newer release | Steam Mobile 3.10.14 (11248354) and Facebook Lite 541.0.0.4.111 (517701969). Launch through the Study directory still needs device verification. Facebook Lite 541 uses the existing Chrome account routes. |
| Detection only | Turkey e-Devlet. |

The installed-app directory identifies signup and sign-in in Chrome for Asana
and Epic Games. It identifies Chrome sign-in for WordPress and Jetpack. The
WordPress and Jetpack cards also offer public signup, password settings,
and the standalone WordPress.com sign-in page in Chrome. The apps' own
sign-in buttons are the entry points for the in-app browser handoffs.
Publisher listings in the Android directory expose the same catalogued
Chrome actions as verified installed cards so participants can use an
available route before installing an eligible app release.

On Pixel 9 API 36, instrumentation against the regular Study APK discovered
the pinned Epic Games Play, Asana, WordPress and Jetpack releases. For each
release it checked the directory status and sent the exact sign-in URL to
Chrome without credential extras. An unknown website ID started no activity.
`:app:testDebugUnitTest` and `:app:testStudyUnitTest` each passed 373 tests.
`:fixtures:testQualificationUnitTest` passed 27 tests. The Study and fixture
qualification APKs assembled, and all eight mobile security gates and their
fixture controls passed.

The verified Facebook and LinkedIn app cards open their qualified signup forms
through **Open signup in Chrome**. The cards show the Desktop site requirement
and offer the official app launcher for subsequent native sign-in. Signup and
sign-in use the same enrolled origin for each service. In Pixel 9 API 36 tests,
both app cards opened their publisher's exact signup page in Chrome 158.
The protected sheet showed each verified hostname, and canceling left both
forms blank. Both app launch actions opened the verified publisher package.
Facebook reached protected native sign-in and returned to blank inputs on cancel.
LinkedIn resumed an earlier signup screen. After restarting LinkedIn, the
regular Study provider verified the native sign-in origin and cancellation
returned to blank inputs.

Verified installed cards for D&R, n11, Biletinial, Instagram, and Quora open
their qualified website signup and sign-in forms in Chrome. Steam Mobile and
Steam Chat open both Store routes in Chrome. The signup card directs the
participant through Steam's CAPTCHA and email verification before using
UpSPA on the qualified password completion form. The verification
transition still needs an end-to-end check. The approved eBay release's card
shows how to open the paired native sign-in form. Instagram's signup card gives
the Desktop site instruction. UpSPA uses the saved account for the exact origin
shown on the card. **Open app** launches the verified native release.
[Qualified website forms](android-website-form-coverage.md#allowlisted-form-recipes)

On Pixel 9 API 36, the regular Study APK showed both Chrome actions on
each signed Steam card and opened the exact Store signup URL from both.
This smoke test stopped at the public signup page.


On the Pixel 9 API 36 emulator, an empty-vault test build used the actual
installed-app picker with the pinned D&R release. Its two actions opened
`https://www.dr.com.tr/uyeol` and `https://www.dr.com.tr/login` in stock
Chrome 158 and displayed their blank password forms. The same build opened
both n11 and Biletinial website routes and the Instagram, Quora, and Steam
website sign-in routes from the verified cards. Instagram's signup action
displayed the blank password form after enabling Desktop site and reopening
it from the card. The test restored the previous Chrome setting. The checks
stopped before Autofill or submission. Both app unit suites passed 251 tests
each, and the qualification suite passed 23. The Study APK built. All eight
mobile security gates and their controls passed. Removing the D&R sign-in action in
an isolated copy failed the directory routing regression.

The launcher checks the exact installed package, version, current publisher
certificate, and enabled exported component before opening and sends no account
data. The Android SDK verified the app-signing identity for each tested release.
The verification notes record the distribution source. Epic Games Store uses
`com.epicgames.portal`, which is a
separate distribution from the Epic Games Play package.
[Zoom installers](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0060407) · [Steam Mobile](https://store.steampowered.com/mobile/?show=steamapp) · [Epic Games Store on Android](https://store.epicgames.com/mobile/android)

Zoom's current direct APK certificate matches the `get_login_creds` statement
at the exact enrolled origin, `https://zoom.us`. On the Pixel 9 emulator the
metadata probe observed `LoginActivity` with one native identifier field
(`inputView`) and no explicit Autofill hints. The recipe checks that the focused
field and its `viewLogin` and `edtUserName` containers match the signed app's
compiled resources. Zoom documents a separate identifier and password sequence.
The signed APK contains a `txtPassword` field, a `zm_sign_password_layout`
container and a `topNamePanel` identifier panel. Those are compiled resources.
The live password-stage check later verified those resources and the exact
activity on the pinned version. [Zoom credential association](https://zoom.us/.well-known/assetlinks.json) · [Zoom sign-in guidance](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0083521) · [Zoom sign-in device check](#zoom-workplace-password-sign-in)

Zoom's archived Android release 6.6.11.35438 (6606110) has the same
credential-sharing signer as the qualified release. On a fresh Android API 36
emulator, **Sign in** opened `LoginActivity` and Android Autofill reported
one focused native `inputView` under `viewLogin`, `viewLogin` and
`edtUserName`. The archived package defines its account password field in
`zm_fragment_password_login`, a separate layout. The device check stopped at
the blank identifier screen. Qualifying the older release would still require
a live password callback and account-binding evidence.
[Zoom release notes](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0061222) · [Zoom credential association](https://zoom.us/.well-known/assetlinks.json)

Steam, GitHub and Asana publish link-handling associations at the enrolled
origins. The Epic Games origin rejected the anonymous association request.
Facebook, Instagram, Spotify, Dropbox, WordPress and Jetpack publish credential-sharing
statements at the applicable enrolled origins. The [WordPress Play release](#wordpress-play-release)
and [Jetpack direct release](#jetpack-direct-release) have separate signer and launcher pins.
[Steam association](https://store.steampowered.com/.well-known/assetlinks.json) · [GitHub association](https://github.com/.well-known/assetlinks.json) · [Asana association](https://app.asana.com/.well-known/assetlinks.json) · [Facebook association](https://www.facebook.com/.well-known/assetlinks.json) · [Instagram association](https://www.instagram.com/.well-known/assetlinks.json) · [Spotify association](https://accounts.spotify.com/.well-known/assetlinks.json) · [Dropbox association](https://www.dropbox.com/.well-known/assetlinks.json) · [WordPress association](https://wordpress.com/.well-known/assetlinks.json)

### Current publisher evidence for the remaining apps

On 2026-12-05, direct HTTPS requests to the 24 enrolled origins returned a
`get_login_creds` statement for the listed Android package for 13 services.
Nine of those services had qualified app-hosted password recipes at that point.
The table lists remaining cases where an Android sign-in surface was captured.

| Apps | Evidence still needed |
| --- | --- |
| Instagram | Identify the exact password surface. Instagram’s generic activity is shared across account experiences. |
| Amazon Shopping | The embedded Amazon.com email step is verified. The app's later password step still needs qualification. |
| eBay | The signed ARM64 release exposes the paired sign-in form. Qualify password delivery with a recognized test account. Signup still stops at the initial email check. |

The statements for D&R, Steam, Netflix and Asana gave their official packages
link-handling permission only. GitHub Mobile uses its separately verified Chrome
tab. The Google Accounts response had no password-sharing relation for Gmail.
Biletinial returned HTTP 404. n11, Adobe and Epic returned HTTP 403. The Discord
request returned no HTTP response. These results refer to the exact enrolled
origins and do not establish the behavior of another origin or release.
[Netflix statement](https://www.netflix.com/.well-known/assetlinks.json) · [Google Accounts statement](https://accounts.google.com/.well-known/assetlinks.json) · [Biletinial statement](https://biletinial.com/.well-known/assetlinks.json)

On Pixel 9 API 36 with validated Private DNS, both Android HTTPS clients
returned the same result for four remaining publishers. n11 and D&R returned
HTTP 200 JSON with link handling for their respective Android packages and no
`get_login_creds` relation. Biletinial returned HTTP 404, and Adobe's exact
enrolled authentication origin returned HTTP 403. These are direct endpoint
checks with redirects disabled. Coverage still needs a qualified Android
sign-in path for these services.
[n11 statement](https://www.n11.com/.well-known/assetlinks.json) · [D&R statement](https://www.dr.com.tr/.well-known/assetlinks.json) · [Biletinial statement](https://biletinial.com/.well-known/assetlinks.json) · [Adobe authentication statement](https://auth.services.adobe.com/.well-known/assetlinks.json)

The Netflix 9.95.0 build 3 (74836) ARM64 split set passed Android SDK
signature verification for API 36. Its APK signing lineage includes two older
signers Netflix publishes for the app's link handling. The active API 36
signer is absent from that app's statement, which grants link handling only.
On the disposable Pixel 9 API 36 emulator, the release resumed its exported
`com.netflix.mediaclient.ui.launch.UIWebViewActivity` before Chrome returned to
the foreground. No Netflix sign-in form or Netflix URL was observed in Chrome.
The check removed the test release and confirmed the Study Autofill provider
remained selected. [Netflix statement](https://www.netflix.com/.well-known/assetlinks.json)

A new cold launch on Pixel 9 API 36 opened the signed-out Netflix welcome
screen. The same package resolved to the enabled, exported
`com.netflix.mediaclient.ui.launch.UIWebViewActivity`. Android SDK verification
confirmed the current signer for the base and ARM64, English and density
splits and verified its lineage to the publisher's earlier keys. The Study
vault exposed one **Open Netflix** action for that signer, version and entry
point. Instrumentation using the regular Study APK opened Netflix without
account entry. Native Netflix sign-in still needs qualification.

On 2026-12-06, the same pinned release reached its welcome screen in
`SignupNativeActivity`. On the Pixel 9 API 36 emulator, tapping the native
**Sign In** control returned to Android Home before an editable sign-in form
appeared. The regular Study service and a scoped no-fill probe received no
Autofill request during their respective runs. These checks entered no account
information and restored the regular Study provider.

The same pinned Play release also exposed **Get Started**. Selecting it
on the isolated Pixel 9 API 36 emulator opened Netflix's signup activity.
The Netflix process then exited and Android returned to the existing
Chrome tabs. The device showed no editable signup email field and opened
no Netflix tab. This run entered no account data. Netflix documents a
browser continuation by email on the Play release. A Play-certified
physical Android device is the next check for that handoff.
[Netflix Android signup guidance](https://help.netflix.com/en/node/112419)

Netflix also documents in-app signup for its Galaxy Store release. The
earlier Pixel emulator checks used the Play release. On a Samsung test device, install
Netflix from the Galaxy Store and follow **Get Started** to the blank
password form before entering payment information. Capture the installed
signer, version, and Android Autofill request. The current Netflix Digital
Asset Links statement grants link handling. Credential release still requires
verified evidence for the app and the password form's destination.
[Netflix Android signup guidance](https://help.netflix.com/en/node/112419) · [Netflix on the Galaxy Store](https://galaxystore.samsung.com/detail/com.netflix.mediaclient?langCd=en)

On Android 17, a publisher-signed APK matching the Galaxy Store's listed
version 9.84.0 build 3 (74629) opened `UIWebViewActivity`, briefly resumed
`SignupNativeActivity`, and returned to the previous app. No usable
credential form or Chrome handoff was observed. This test used the archived
APK on a Pixel emulator. The documented signup route still needs a device
with an actual Galaxy Store installation.
[Galaxy Store version listing](https://galaxystore.samsung.com/detail/com.netflix.mediaclient?langCd=en) · [Matching APK archive metadata](https://www.apkmirror.com/apk/netflix-inc/netflix/netflix-9-84-0-build-3-74629-release/netflix-9-84-0-build-3-74629-android-apk-download/)

The retained Play release's base, ARM64, English, and density APKs also
verified against its pinned current signer for API 37. On the disposable
Android 17 emulator, the app's launcher resolved to `UIWebViewActivity`.
The process exited before an editable form appeared. Android recorded
`SIGNALED` with status 9 for the Netflix process and provided no cause
description. This check used a signed-out installation and entered no
account or payment information. A fresh direct publisher check still listed
only the link-handling relation for the Android package.

The earlier Netflix Play release `9.93.0 build 8 (74808)` reached the
welcome screen on the same Android 17 emulator. `apksigner verify` confirmed
the pinned current Netflix signer and Google Play source stamp on the base,
ARM64, English, and density splits. Android resolved the same launcher.
Selecting **Sign In** entered another Netflix activity. Neither that activity
nor the welcome screen exposed editable fields before Android returned to
the existing Chrome session. `adb shell dumpsys activity exit-info com.netflix.mediaclient`
reported `SIGNALED`, status 9, without a cause. Chrome had no Netflix tab.
The test entered no account information and removed the test installation.
[Netflix Android sign-in guidance](https://help.netflix.com/en/node/311830241325668)

The pinned Netflix manifest declares the public paths `/yourAccountLite`,
`/oAuth2Login`, and `/account/signup`. A signed-out request to the first
redirected to the standard `/login` page. The latter two returned a
not-found page outside the app flow. The current publisher statement
grants link handling only. A recognized, password-enabled study account
is still needed to capture the blank Chrome password form via
**Get Help → Use password instead**.
[Netflix sign-in guidance](https://help.netflix.com/en/node/311830241325668) · [Netflix statement](https://www.netflix.com/.well-known/assetlinks.json)

The verified Netflix card also offers **Open signup in Chrome**. It uses the
existing Netflix signup route and shows where to invoke UpSPA in the browser.
On Pixel 9 API 36, instrumentation against the regular Study APK found the
installed launcher, rejected an unknown website ID, and sent
`https://www.netflix.com/signup/regform` to Chrome without credential data. Chrome
opened that exact route. A separate device run unlocked the Study vault, found the
Netflix card, confirmed that both the native launch and Chrome signup buttons were
visible, and tapped the latter. Android opened the same URL in Chrome. The test
stopped before form entry or subscription steps.
[Netflix signup form verification](android-website-form-coverage.md#additional-study-forms)

The card also offers **Open sign-in in Chrome** for Netflix's first-step email
Autofill. On Pixel 9 API 36, instrumentation against the regular Study APK
found the pinned Netflix release, rejected an unknown site ID, and launched
the exact Netflix sign-in URL in Chrome without credential extras. Focusing
the blank email field opened the protected **Fill email or phone number**
sheet. Canceling returned to an empty form. The Chrome password step and
native Netflix sign-in still need qualification.

The Debug and Study app variants passed 316 tests each, and the fixture
qualification suite passed 27. The Study APK contained both native ABIs.
The eight security gates and their test controls passed. Substituting the
legacy Netflix signer in an isolated build failed both the current-signer
positive test and the prior-key rejection test. Both passed after restoration.

### Discord launcher

The Play-listed Discord 356.11 Stable release (356011) cold-launched through
the enabled, exported `com.discord.main.MainDefault` alias on the Pixel 9
API 36 emulator. The alias targets `com.discord.main.MainActivity`. Android
SDK verification confirmed the same current signing key for the base, ARM64,
English, and display-density splits. Google's Digital Asset Links service
reported the examined key for the `com.discord` package at `discord.com`
with credential-sharing and link-handling relations. The launcher pins the
examined signer, version, alias, and target.
[Discord on Google Play](https://play.google.com/store/apps/details?id=com.discord) · [Release split transport](https://androidpot.net/apps/com.discord/download/356011) · [Digital Asset Links query](https://digitalassetlinks.googleapis.com/v1/statements:list?source.web.site=https%3A%2F%2Fdiscord.com&relation=delegate_permission%2Fcommon.get_login_creds)

The normal **Log in** action opened a native screen with blank email or phone
and password fields. Focusing the password gave Android Autofill one native
window with 16 nodes and two visible editors under the compiled
`action_bar_root`. The identifier reported `username`, and the password
reported `password` and `passwordAuto`.
Android reported `MainActivity` as the form owner and `MainDefault` as the caller
in an Autofill handoff that returned no values. The Study recipe binds this
specific activity pair, release signer, layout, focused editor, and the saved
Discord email and password. The protected activity requires a direct
`get_login_creds` statement from `https://discord.com` before showing unlock.
The direct publisher endpoint failed TLS validation on the test connection.
On the Pixel 9 API 36, the normal Study APK offered the protected entry.
The association error kept the unlock control hidden and both Discord fields
blank on that connection.
[Discord sign-in guidance](https://support.discord.com/hc/en-us/articles/360057027354-How-to-Log-In-to-your-Discord-Account) · [Discord publisher statement](https://discord.com/.well-known/assetlinks.json)

On the same Pixel 9 API 36 test environment, changing Private DNS allowed
Chrome 158 to fetch the direct publisher statement over valid HTTPS. The
regular Study APK still displayed an association failure. A diagnostic in a
separate Study installation used Android's HTTPS client to request the same
URL without redirects. It encountered a socket error with both the regular
two-second timeout and an eight-second diagnostic timeout. Canceling the
regular Study prompt left both native fields blank.
[Discord website verification](android-website-form-coverage.md#discord-sign-in-and-signup)

The Study build uses Android's `HttpEngine` for Discord's direct publisher
request on Android 14 and later. It requires a fresh 200 JSON response from
the exact `.well-known/assetlinks.json` URL. It refuses redirects and cached
responses, caps the body at 64 KiB, and cancels after two seconds. The existing
verifier still checks the installed package and signer against the publisher's
credential-sharing relation. Android 13 and earlier use the original HTTPS
client. The Study manifest declares the network-state permission required by
the Android HTTP engine. [Android HTTP engine reference](https://developer.android.com/reference/android/net/http/HttpEngine)

On Pixel 9 API 36 with validated Private DNS, the Android HTTP engine fetched
the live Discord statement and matched the APK signer. The same protected
flow opened from the regular Study APK, and cancellation left both inputs blank.
Under the emulator's default DNS, the protected lookup rejected Discord's
certificate and never displayed an unlock field. The Spotify statement was a
successful control for both HTTPS clients under both DNS configurations.

An isolated Study vault using the live publisher verifier filled the exact
synthetic email in the pinned Discord release after unlock. The password field
showed a masked value of the Rust-derived length. The test disabled Wi-Fi and
mobile data after the live verification, then stopped Discord before restoring
connectivity. No sign-in was submitted. The app card lists the qualified native
sign-in and offers the qualified Chrome signup and sign-in routes.
[Discord website verification](android-website-form-coverage.md#discord-sign-in-and-signup)

Instrumentation against the regular Study APK found the pinned release,
launched Discord through its verified alias, and captured both exact Chrome
intents without credential extras. The Debug and Study unit suites each passed
379 tests, the Qualification fixture suite passed 27, and both APKs assembled.
All eight mobile security gates and their fixture controls passed. Removing the
exact response URL and redirect-chain check in a temporary copy caused the
lookalike-response regression to fail.

An earlier isolated build used a fixture response for the direct association. With
Wi-Fi and mobile data disabled, the official app received the exact synthetic
email and showed a masked password of the Rust-derived length. Discord kept
the password masked, so the test could not compare its characters. The test
stopped the app before restoring connectivity and sent no sign-in submission.

The normal **Register** action started on the phone tab. On the email tab, an
authorized disposable address advanced to the display-name step. After
dismissing the keyboard's stylus tutorial and entering a synthetic display
name, Discord showed blank username and new-password fields in the same signed
activity. On Android 16, a no-fill probe received one context with no client
state and one native window with 13 nodes. The focused username reported the
`username` hint, and the new password reported `newPassword` and `passwordAuto`.
Both were under the compiled `action_bar_root`. The request contained no
value or label matching the earlier email. The probe returned no dataset, and
the test left both fields blank and restored the previous Autofill service.
This initial check did not establish the signup email in the password request.

In a separate run, a temporary Android provider offered the same disposable
email as an email-only dataset and attached a random client-state marker. The
test selected the dataset and checked that Discord received that exact address
before continuing. At the username and new-password stage, the fresh request
had one fill context, no client state, and no previous email field, value, or
label. Autofilling the first step therefore supplied no account binding on the
later screen. The probe sent no password and was removed after the check.
[Android Autofill client state](https://developer.android.com/reference/android/service/autofill/FillRequest#getClientState())

The native signup matcher now recognizes the measured two-editor layout when
the new-password field is focused. It uses the existing protected signup flow
and publisher association check for the pinned Discord release. Both field IDs
must match when the protected activity rechecks the request. On that screen,
enter or select the same email used on Discord's earlier step. Autofill writes
only the generated password and leaves the Discord username to the participant.
Android's request does not establish the earlier email, so the participant
matches it explicitly. The verified installed-app card explains how to reach
this form through **Register → Email**.

A fresh password-focused request on the pinned release reported 12 nodes.
Both editors shared the compiled `action_bar_root` layout. The username
reported input type `0x80090`, which lacks Android's text-class bit and
must be treated as a username based on its explicit hint. The new password
reported `0x81`. Study accepts the measured 12- and 13-node requests and
still requires the exact second editor to match Android's request focus.
The corrected APK offered UpSPA and opened the protected activity in a
disposable emulator with the pinned publisher APK. The live publisher
association could not be verified on the emulator's original DNS settings
or after one retry with the resolver used in the earlier Discord check.
An independent direct HTTPS request from the host also failed certificate
verification before it received the publisher statement.
Those attempts stopped before unlock and left both fields blank.

The follow-up used the same pinned APK splits on a disposable Pixel 9 API 36
emulator. Android validated Private DNS before Study started. A fresh
`HttpEngine` request received the direct HTTPS statement, including the exact
Discord signer and `get_login_creds` grant. Selecting the UpSPA offer opened
the protected password sheet. The device then went offline before unlocking
Study and generating a 20-character password. A redacted comparison confirmed
that only the password editor changed. The Study engine found the corresponding
pending Discord record and confirmed it was eligible for local confirmation.
The test ended before submitting Discord's form. The device settings were
restored and the disposable emulator was shut down.

Debug and Study unit suites passed 398 tests each in the working tree with the
current website candidates, and the Study APK built. The isolated Discord
checkpoint passed its focused matcher tests. When the synthetic username input
was interpreted as a password, the measured-form regression failed. The test
passed again after restoring the exact matcher. The isolated source passed all
eight mobile security gates.

The standard Study APK found the exact installed release and opened Discord
through the enabled alias. The test passed a candidate that named `MainActivity`
directly and verified that Study rejected it. Debug and Study passed 341 tests
each, and the qualification suite passed 27. The signed APK contained both
native ABIs. Replacing the examined signer with Discord's other published key
in an isolated copy failed the measured release and signer rejection tests.
All eight mobile security gates and their fixture controls passed.

The paired-form checkpoint passed 372 tests in each Android app variant and
27 qualification tests. The Study and qualification APKs built. All eight
mobile security gates and their fixture controls passed. Broadening the
allowed launcher alias in an isolated build failed the new caller-mapping
regression. The focused suite passed with the exact matcher restored.

### Asana launcher

The Asana 26.27.2 (26270201) ARM64 release resolves `com.asana.app` to the
enabled exported `com.asana.ui.activities.LaunchActivity` on the Pixel 9 API 36
emulator. The base and installed splits matched the current API 36 signer
`86b99d70d3695c1708e53b10ee185b55a94e1ad0353f9e140192cb8f33bb9769`.
Android SDK signature and lineage verification traced this key to Asana's
earlier `ed4354b8965ea5c2b84a17e826c7cae97f99916a3df26252c421ce77eb738987`
signer. Asana's direct association lists that earlier signer for link handling.
Study discovery requires the exact current signer, version and launcher, and
the installed card offers **Open Asana**. The initial launcher check stopped
at the signed-out screen.
[Asana Android distribution](https://asana.com/download) · [Asana App Links statement](https://app.asana.com/.well-known/assetlinks.json) · [Android signing lineage](https://developer.android.com/tools/apksigner)

The installed card offers **Open signup in Chrome** and **Open sign-in in
Chrome**. Signup begins at `https://asana.com/create-account`. After email
verification, UpSPA can generate and fill the password on the registration
form. At `https://app.asana.com/-/login`, UpSPA can fill the saved email.
On the following password screen in full Chrome, the participant confirms
the same saved email in UpSPA before filling the password.
[Asana website form coverage](android-website-form-coverage.md#form-requirements-by-service)

On the regular Study APK, device instrumentation found one launch-only
Asana entry and verified that **Open Asana** brought the signed package to
the foreground. The Debug and Study JVM suites passed 314 tests each and
the fixture qualification suite passed 27. The APK assembled with both
native ABIs. All eight security gates passed on tracked sources. Replacing
the current signer pin with the older key in an isolated copy failed the
launcher regressions.

On 2026-12-06, the standard Study APK discovered the exact signed Asana
release on Pixel 9 API 36. Its sign-in action opened the blank email field
at the expected URL in stock Chrome 158. The absence of the pinned app kept
the card out of verified discovery, and an unknown website ID opened no
browser intent. Debug and Study passed 339 tests each, the fixture suite
passed 27, and the signed APK contained both native ABIs. Removing the new
action in an isolated copy failed both relevant card tests. All eight mobile
security gates and their fixture controls passed.

The signed app's own **Sign in** control opened `https://app.asana.com/-/login`
in stock Chrome 158.0.8127.107 `CustomTabActivity` on the same Android API
level. Android reported one window and one focused email input in
`loginEmailForm`, with the exact HTTPS host on both the form and field. The
regular Study APK built from `3d441dc` offered **Unlock UpSPA** and showed
`app.asana.com` in the protected prompt. **Cancel** returned to the original
tab with the email field still blank. The independent identifier-fill test
used the same recipe in a regular Chrome tab.

On 2026-12-06, the installed Asana 26.27.2 release matched the pinned API 36
signer. Its own **Sign in** button opened stock Chrome 158.0.8127.107 as a
Custom Tab. A password-enabled disposable account reached the qualified
`/-/login` password form. With Wi-Fi and mobile data off, canceling after
account selection preserved the entered email and the blank password.
Confirming filled the exact Rust-derived password and preserved the email.
The test closed the tab before any sign-in submission. It used Study source
with a separate application ID to isolate the local vault.

The signed app's **Sign up** action opened `https://asana.com/create-account`
in a Chrome Custom Tab. A disposable address passed Asana's email verification
and reached the same registration form used by full Chrome. The Custom Tab's
Android request included a second, Chrome-owned popup with focusable
controls. UpSPA's window checks do not authorize password delivery on that
request. The card's **Open signup in Chrome** action can open the verified
signup form directly.
[Asana Android sign-in guide](https://help.asana.com/s/article/android-basics?language=en_US) · [Asana website form verification](android-website-form-coverage.md#form-requirements-by-service)

On 2026-12-07, the same signed release accepted a fresh disposable email
verification on the Pixel 9 API 36 emulator. The verified registration opened
in Chrome 158.0.8127.107 with a prefilled, disabled email and a blank
`password_input` field. The Custom Tab's **Open in browser** action moved the
verified session into full Chrome and preserved the registration form. The
offline check did not surface a protected UpSPA offer after the handoff, so
password delivery and the return to Asana remain unverified for this route.
On a later run on 2026-12-07, the pinned Asana 26.27.2 release opened the
registration form in signed Chrome 158.0.8127.107 after normal email
verification. The test initialized the isolated Study vault before requesting
Autofill, then focused the blank `password_input` in the original Custom Tab.
With the tab offline and its requests blocked, cancellation left the password
blank and the vault empty. A fresh request filled the exact Rust-derived
password and staged one pending record at `https://app.asana.com`. A one-use
HMAC comparison confirmed the password and checked that the verified email and
blank name stayed unchanged. The test closed the tab before submitting the
form. The authenticated return to Asana remains unverified.

### Android Credential Manager check

On the Pixel 9 API 36 emulator, an enabled disposable password provider received
and answered the control app's framework request before and after the device
checks. Quora's signed-out path opened Google Play services' assisted sign-in
activity. Dropbox opened its Google credential chooser and then its **Log in**
tab. The probe received no third-party password callback on either tested path.
The checks stopped before entering an identifier or choosing a Google account.
The original provider selections were restored and the probe was removed.
[Android credential-provider guide](https://developer.android.com/identity/sign-in/credential-provider) · [Android migration from Smart Lock for Passwords](https://developer.android.com/identity/sign-in/smart-lock-migration)

### Google account setup on Android

The Study vault can open Gmail 2025.03.02.732962214.Release (65012164) from
the Pixel 9 API 36 Google Play system image. The Android SDK verified the APK's
single current Google signer and the exported `ConversationListActivityGmail`
alias to `com.google.android.gm.ui.MailActivityGmail`. The ordinary Study build
discovered the launch-only candidate and opened Gmail to its account setup screen.

The verified Gmail card also offers **Open signup in Chrome** for Google Account
signup. Turn on **Desktop site**, reopen signup from the card, and focus
**Confirm password** when it appears. On Pixel 9 API 36, instrumentation against
the regular Study APK verified the pinned Gmail candidate and sent the signup
URL `https://accounts.google.com/signup` to Chrome without credential data.
From the visible card, **Open Gmail** opened the signed native release. A
separate tap on **Open signup in Chrome** opened Google's blank name step in
stock Chrome 158.0.8127.107. The test stopped before entering account details.
[Google signup form verification](android-website-form-coverage.md#staged-sign-in-evidence-in-chrome)

In Gmail, **Add an email address → Google** handed off to Google Play services'
`com.google.android.gms/.auth.uiflows.minutemaid.MinuteMaidActivity`. The earlier
Settings-based add-account check reached the same activity, where focusing the
blank identifier sent Android Autofill metadata to the no-fill probe. Overleaf
provided the expected Chrome callbacks before and after that check. The
enrolled origin `https://accounts.google.com` publishes no credential-sharing
relation for Gmail or Google Play services. Gmail's Android account-setup form
still needs a verified credential destination before UpSPA can fill it.
[Gmail account setup](https://support.google.com/mail/answer/8494?co=GENIE.Platform%3DAndroid&hl=en-3) · [Android add-account intent](https://developer.android.com/reference/android/provider/Settings.html#ACTION_ADD_ACCOUNT) · [Google Accounts statement](https://accounts.google.com/.well-known/assetlinks.json)

The Gmail launcher checkpoint built `assembleStudy` and passed 279 tests in
each Android app variant, 24 qualification tests, and all eight mobile security
gates with their fixture controls. Replacing the Gmail certificate pin in an
isolated source copy caused the launcher regression to fail.

### Epic Games Store browser handoff

On the Pixel 9 API 36 emulator, **Get started** in the pinned Epic Games Store
release `1.7.6 (50115)` opened a Custom Tab owned by stock Chrome 158. It
rendered `https://www.epicgames.com/id/login` with an editable email input and a
password input outside the viewport. Epic documents a separate password step
after the participant enters their email. UpSPA fills the saved email from this
first-step Custom Tab. In a disposable Study profile, the official app's tab
received the exact synthetic email and the password stayed blank. The later
password request uses the [verified account confirmation flow](#epic-games-play-app-browser-handoff).
[Epic Android sign-in guidance](https://www.epicgames.com/help/c-32735058/c-34235392/how-do-i-troubleshoot-android-login-issues-a23245414) · [Epic account sign-in](https://www.epicgames.com/help/c-45487929/c-40721840/a26578797)

On 2026-12-06, the installed publisher-signed Store release opened its sign-in
Custom Tab in Chrome `158.0.8127.107`. In the disposable profile with an existing
Epic session, the tab advanced to Epic's one-time-code challenge. This run
did not reach a password screen. The website password flow was verified
separately in a signed-out regular Chrome tab. [Epic website password flow](android-website-form-coverage.md#form-requirements-by-service)

The same signed release reached **Continue with email** during signup in its
Chrome Custom Tab. The emulator test allowed the public client configuration
read for the client ID and callback from the app's own launch request. It
blocked outbound submissions. After protected unlock, the test selected a
prepared pending signup from the disposable profile. Chrome received the exact
Rust-derived password and synthetic email while the profile and consent fields
stayed unchanged. The test closed the tab before submitting and verified that
the local pending record remained tied to `https://www.epicgames.com`.

On 2026-12-05, the signed Epic Games Store 1.7.6 (50115) on a disposable
Pixel 9 API 36 opened the same signup form through its own **Get started**
action and stock Chrome Custom Tab. The guarded test took the tab offline
before opening protected signup. Choosing **Create another account** with
a separate reserved email filled the exact Rust-derived password and left
the profile and consent controls unchanged. A per-run HMAC verified the
password against the shared engine. The new record was pending and
confirmable at `https://www.epicgames.com`, and the ten existing records,
including the pending signup from the website test, remained unchanged.
The test closed the tab before Epic received a signup submission. The
authenticated return to the Android app remains unverified.
[Epic account creation guide](https://www.epicgames.com/help/c-45487929/a22838604)

The verified Epic Games Store and Epic Games Play cards in the Study vault
offer **Open signup in Chrome** and **Open sign-in in Chrome**. Both actions
open `https://www.epicgames.com/id/login`. For signup, choose **Sign Up** and
follow Epic's email signup steps. For sign-in, continue with the account email,
then confirm the same saved email in UpSPA on the password screen. The two
actions use the qualified stock Chrome forms. They open in Chrome directly,
without an Epic app callback. [Epic Games website form coverage](android-website-form-coverage.md#form-requirements-by-service)

On Pixel 9 API 36, test instrumentation ran the installed-app card's
discovery and navigation functions in the signed Study APK. It found each
pinned Epic release, rejected an absent release and an unknown website ID,
and delivered the exact sign-in URL to stock Chrome 158 without credential
data in the intent. In a signed-out Chrome profile, each action reached the
Epic email and password fields with both blank. The route test submitted no
form. Debug and Study passed 372 unit tests each, the fixture suite passed
27, and both APKs built. All eight mobile security gates and their fixture
controls passed.

The app card checkpoint passed 255 tests in each app JVM variant and 23 fixture
qualification tests. The standard Study APK built and all eight security gates
passed with their controls. Substituting the publisher entry ID for the installed
package in an isolated copy failed the app-card regression.

### Epic Games Play app browser handoff

The Google Play **Epic Games** app is a separate account, chat, and authenticator
client. Android SDK verification matched the base, ARM64, English, and density
splits for `com.epicgames.ega` 1.7.4 (3113) against Epic's HTTPS App Links
statement. The published relation permits link handling. The Study vault pins
that package, version, signer, and exported `com.epicgames.portal.ui.MainActivity`
for launch. The separate Epic Games Store release uses its own signer and
package pin.
[Epic Games on Google Play](https://play.google.com/store/apps/details?id=com.epicgames.ega) · [Epic App Links statement](https://store.epicgames.com/.well-known/assetlinks.json)

On the Pixel 9 API 36 emulator, **Get started** in the Play app opened a stock
Chrome 158 Custom Tab at `https://www.epicgames.com/id/login`. The form showed
a blank email input and kept its password input outside the viewport. The
regular Study provider offered protected identifier Autofill when the email
field received focus. This check entered no values.

From the Play app's Custom Tab, **Create an account** and **Continue with
email** reached the password signup form at
`https://www.epicgames.com/id/register`. Focusing the blank password field
displayed **Unlock UpSPA**. The protected sheet showed
`www.epicgames.com`. Cancel returned to the same Custom Tab with its
email and password fields blank.

On a fresh Pixel 9 API 36 emulator with Chrome 158.0.8127.107 and the regular
Study APK, the Play app opened the same signup form. The test took the Custom
Tab offline before protected unlock. UpSPA filled the synthetic email and new
password. A one-use comparison matched the exact Rust-derived password to the
pending signup at `https://www.epicgames.com`. The verification also compared
the original profile and consent controls and the original empty vault roster.
The offline tab closed without submitting the form. Both Epic release cards
identify the Chrome signup support. An authenticated return to the Play app
still needs verification.
[Epic website form coverage](android-website-form-coverage.md#form-requirements-by-service)

On 2026-12-06, the signed Play release's Chrome Custom Tab opened the Epic
email step. Submitting the verified disposable account's email produced a
publisher retry error, which repeated once. The password step stayed
unavailable. The test submitted only the email.

In a later check on the same Pixel 9 API 36 emulator, **Get started** in each
signed Epic release opened its own stock Chrome `158.0.8127.107` Custom Tab.
After **Continue** with the verified disposable account, the tab showed the
account email as read-only and an empty current-password field at
`https://www.epicgames.com/id/login`. The regular Study APK offered protected
unlock on the Play release. Canceling left the password blank.

An isolated Study build required the tester to select and confirm the saved
email in each app's Custom Tab. On the Play release, canceling after selection
preserved the account and left the password blank. In fresh requests, a
one-use HMAC verified that each form received the exact Rust-derived password
and preserved Epic's read-only email. Wi-Fi and mobile data were off during
delivery. Each filled tab closed before connectivity was restored. The checks
ended at Autofill, before password submission or the authenticated return to
either app.

The final signed Study APK discovered the installed Play release, rejected
an unverified activity, and opened its pinned launcher. Both app suites passed
341 tests each, and the fixture qualification suite passed 27. Replacing the
Play signer with the Store signer in an isolated copy failed two launcher
regressions. All eight mobile security gates and both gate fixture suites passed.

### Steam Mobile sign-in preflight

The pinned Steam Mobile release on the Pixel 9 API 36 emulator displayed blank
account-name and password fields inside the app's `MainActivity`. The check
stopped before entering either field. Valve's direct HTTPS statements at the
store and community origins declare link handling for the Steam Mobile
package. The help and login origins returned HTTP 404. Credential sharing still
needs verification, so the Android app remains launch-only.
[Steam Mobile guide](https://help.steampowered.com/en/faqs/view/6891-E071-C9D9-0134) · [Steam store association](https://store.steampowered.com/.well-known/assetlinks.json) · [Steam community association](https://steamcommunity.com/.well-known/assetlinks.json)

On Android 17, the Valve-signed Steam Mobile 3.10.11 (10928360) still
showed its native account-name and password fields. **I need help signing
in** opened stock Chrome 145 at `help.steampowered.com/en/wizard/HelpWithLogin`.
The support site's **Sign in** link reached its own blank password form at
`help.steampowered.com/en/login/`. UpSPA declined the focused form at
that origin. **Don't have a Steam account? → Sign in** still opened the
Steam Store in Chrome. UpSPA showed the protected Store origin, and
canceling left its fields blank. Neither check submitted an account.
Valve's Store and Community association files still list link handling
only, and the Help and Login files returned HTTP 404. Steam Link uses
Remote Play pairing with a computer running Steam.
[Steam Support sign-in](https://help.steampowered.com/en/login/) · [Steam Remote Play](https://store.steampowered.com/remoteplay)

On 2026-12-05, Valve's standalone Steam Mobile 3.10.11 (10928360) on a
disposable Pixel 9 API 36 opened `https://store.steampowered.com/join/`
in stock Chrome when the tester chose **Don't have a Steam account?**.
The Steam Store's own **Sign in** link reached the qualified blank paired
form at `/login/`. With the tab offline, focusing the password showed
UpSPA's protected sheet for `store.steampowered.com`. Cancel returned to
Chrome with both fields blank. The browser path is verified from the
app's signed-out screen. Native password Autofill and a browser sign-in
that returns an authenticated session to the app still need evidence.
[Valve's standalone Android download](https://store.steampowered.com/mobile/) · [Steam Store sign-in](https://store.steampowered.com/login/)

On Android 17, Steam Mobile 3.10.14 (11248354) matched the pinned Valve
signer and the exact archived APK digest. Its signed-out screen again
showed native account-name and password editors. **Don't have a Steam
account?** opened `https://store.steampowered.com/join` in Chrome, with a
CAPTCHA and no editable password. The device check stopped at that screen.
The Store and Community association files still grant link handling only.
[Steam release listing](https://www.apkmirror.com/apk/valve-corporation/steam/steam-3-10-14-release/steam-3-10-14-android-apk-download/) · [Steam Store association](https://store.steampowered.com/.well-known/assetlinks.json) · [Steam Community association](https://steamcommunity.com/.well-known/assetlinks.json)

The Study launcher accepts 3.10.14 alongside 3.10.11 and rechecks the exact
Valve signer and exported `MainActivity` at launch. The newer launcher entry
still needs a Study-device check.

Valve's separate Steam Chat 1.1 APK (10167321) also has a signed-out password
screen. Android verified the publisher-signed download. On the disposable Pixel
9 API 36 emulator, its own `com.valvesoftware.android.steam.friendsui.MainActivity`
showed two editable fields, including a password, with no embedded web view or
browser sign-in action on that screen. Neither the enrolled Store origin nor
the Community origin delegates credential sharing to Steam Chat. The check
left both inputs blank. [Valve's Steam Chat download](https://store.steampowered.com/mobile/) · [Steam Store association](https://store.steampowered.com/.well-known/assetlinks.json) · [Steam Community association](https://steamcommunity.com/.well-known/assetlinks.json)

Steam Chat's **Create a new account** opened the Steam Store signup page in
stock Chrome 158. The Store's **Sign in** link reached the qualified paired
form at `https://store.steampowered.com/login/`. With the tab offline, the
protected sheet showed `store.steampowered.com`. Cancel returned to both
blank fields. The browser route is verified through cancellation. Steam Chat
session authentication still needs a device check. [Steam Store sign-in](https://store.steampowered.com/login/)

On 2026-12-06, Android SDK verified a fresh copy of Valve's Steam Chat APK for
API 36. Its single current signer is
`5dff6b05761447a5bdf919ea88fc6fdf20d301e30b2315415c4d368ec0fbda45`.
The Study vault lists Steam Chat under **Find installed apps** when the checked
release is installed. On a Pixel 9 API 36 emulator, **Open Steam Chat** opened
the exported `com.valvesoftware.android.steam.friendsui.MainActivity` from the
regular Study APK. The card also offers **Open sign-in in Chrome** for the
qualified Steam Store form. Starting from Steam Chat's **Create a new account**
action and choosing **Sign in** on the Steam Store reached the same form in
stock Chrome 158. With the tab offline, UpSPA displayed the Steam Store host.
Cancel returned to Chrome with both fields blank. The check left the existing
Study vault records untouched. The native form still requires a publisher
credential-sharing association. [Valve's Android downloads](https://store.steampowered.com/mobile/) · [Steam Chat Play listing](https://play.google.com/store/apps/details?id=com.valvesoftware.android.steam.friendsui)

On 2026-12-06, device checks completed Autofill from both publisher app links
on Pixel 9 API 36 with Chrome `158.0.8127.107`. From Steam Mobile's
**Don't have a Steam account?** and Steam Chat's **Create a new account**,
each test followed the Steam Store's own **Sign in** link to the qualified
form. The test took each tab offline and blocked outbound requests before
opening the protected UpSPA sheet. Each form received the exact synthetic
Steam account name and a password that matched the Rust derivation in a
one-use HMAC comparison. Both tabs closed before submission. The Study build
used a separate application ID for the disposable vault. The checks qualify
the Store browser flow reached from the two apps. Native app authentication
and an authenticated return to either app remain unverified.
[Steam Store sign-in](https://store.steampowered.com/login/) · [Steam Guard sign-in](https://help.steampowered.com/en/faqs/view/7EFD-3CAE-64D3-1C31)

The two app JVM suites passed 328 tests each, the qualification suite passed
27, and the Study APK built. All eight mobile security gates and their
fixture controls passed. Changing just the Steam Chat signer in an isolated
copy failed the launcher identity regression.

### eBay and Amazon Shopping preflight

The exact enrolled origins, `https://signin.ebay.com` and `https://www.amazon.com`,
each returned a direct HTTPS credential-sharing statement for their official Play
package. Each statement lists two publisher fingerprints. The installed release
would still need to match one of them and expose a verified password form.
On the Pixel 9 API 36 emulator, Google Play reported the eBay release as
incompatible. Google Play stopped Amazon Shopping installation at the storage
prompt. Neither app was installed during this check.
[eBay Play listing](https://play.google.com/store/apps/details?id=com.ebay.mobile) · [eBay association](https://signin.ebay.com/.well-known/assetlinks.json) · [Amazon Shopping Play listing](https://play.google.com/store/apps/details?id=com.amazon.mShop.android.shopping) · [Amazon association](https://www.amazon.com/.well-known/assetlinks.json)

The first eBay 6.284.0.2 (6284002) archive contained the ARM32 split. A second
archive of the same release contained ARM64. Android SDK signature verification
matched all 11 APKs against the current credential-sharing signer published at
`signin.ebay.com` and `www.ebay.com`. The disposable Pixel 9 API 36 emulator
installed the base, ARM64, English and density APKs and opened the exported
`com.ebay.mobile.home.impl.main.MainActivity`.

**Sign in** opened the native `EasySignInActivity`. On the blank first screen,
Android Autofill reported two windows. One had no editable fields. The other
had one focused native field with `username` and `emailAddress` hints and no
compiled resource ID. It matched Android's triggering field. The disposable
Credential Manager provider received its password control request before and
after the check, with no eBay password request in between. **Create an account**
opened the native `SignInActivity` with three initial editable fields. In the
signed release, the **Continue with email** action validates the address with
eBay before it opens the password screen. These checks entered no values,
restored the original provider configuration and removed the test APKs. Native
password Autofill still needs a verified password request and account binding.
[eBay sign-in association](https://signin.ebay.com/.well-known/assetlinks.json) · [eBay website association](https://www.ebay.com/.well-known/assetlinks.json)

In the Study vault, **Add an account → Find installed apps → eBay** opens the
verified eBay release. **Open signup in Chrome** opens the qualified personal
registration form at `signup.ebay.com`. On the disposable emulator, the
regular Study build rejected the absent app and the private sign-in activity
as a launcher. It opened the exported `MainActivity` and reached the blank
name, email, and password fields through the Chrome action. Both app JVM
suites passed 283 tests each, the qualification suite passed 24, and the Study
APK built. All eight mobile security gates passed with their controls. In an
isolated build, replacing the launcher with the private sign-in activity
failed both launcher regressions.

The verified eBay card also offers **Open sign-in in Chrome**. It opens
`https://signin.ebay.com/`, where UpSPA fills a saved email or username
on the verified first step. Enter the password on eBay. The Debug and Study
suites passed 380 tests each, the Qualification suite passed 27, and the
Study APK built. Removing the Chrome sign-in action failed the card and
route regressions. The returning-account password step remains unqualified.
[eBay website form coverage](android-website-form-coverage.md#form-requirements-by-service)

In a follow-up on the same disposable emulator, the native signup form was
replaced by eBay's network error before any fields were entered. In Chrome,
the verified registration form stayed open after one authorized disposable
signup attempt. The field-validation request returned HTTP 403, and a fresh
eBay sign-in tab displayed an error in place of the form. Account creation
remained unconfirmed. The two temporary Chrome tabs were closed.

On 2026-12-05, the pinned eBay release on a fresh Pixel 9 API 36 emulator
opened its native **EasySignInActivity** through **My eBay → Sign in**. The
emulator reported a validated Internet connection. The test continued once
with an authorized study email. eBay displayed **No network found** and
stayed on the identifier screen. The Android probe observed the focused
identifier and no password request. Anonymous HTTPS checks on the host
returned HTTP 200 for eBay sign-in and both publisher association files, and
HTTP 403 for personal registration. The test submitted no password and did
not establish whether an eBay account exists for the address.
[eBay sign-in guide](https://www.ebay.com/help/account/signing-account/signing-account?id=4189)

On a read-only Pixel 9 API 36 emulator, Android validated Private DNS
before a fresh launch of the same signer-verified eBay release. Dismissing
the startup network banner exposed **Create an account**. One ordinary
**Continue with email** action returned the same network error. The no-fill
probe observed a single 13-node window in the app's native `SignInActivity`
with email and name editors and no password control. No password or full
registration was submitted. Qualification needs the app to advance to its
blank password form after eBay accepts the email step.

The same signer-verified release on the disposable Android 17 emulator
opened its native identifier form. Its no-fill probe received the focused
email or username field in the same two-window layout. Continuing once
with an authorized study address returned **No network found** and kept
the identifier form open. The app needs to accept an identifier and show
the blank password form before that step can be bound to a Study account.
[eBay sign-in guide](https://www.ebay.com/help/account/signing-account/signing-account?id=4189)

For eBay's first native sign-in screen on Android 16 or 17, select UpSPA in
the **Email or username** field and unlock to use a saved eBay record. The
protected sheet verifies the publisher's credential association at
`https://signin.ebay.com`. It fills the saved identifier in the exact signed
release's verified sign-in window. Android's request focus must match that
field. The password step remains unqualified and receives no continuation.
The installed-app card explains this distinction before opening eBay.

On the disposable Pixel 9 API 36 emulator, cancellation returned to an empty
eBay identifier. In a fresh session, UpSPA verified the same publisher
association before the test disconnected the emulator. Protected unlock then
filled the exact saved synthetic identifier. The app remained on its initial
sign-in screen and the test submitted no form.

On the disposable Android 17 emulator, eBay 6.284.0.2 opened the same
form through **My eBay → Sign in**. The regular Study APK with the updated
platform check offered **Unlock UpSPA** in the blank identifier. The protected
prompt opened after checking the publisher association. Canceling returned to
the blank form. Early Android 17 delivery checks were interrupted by the
app's network banner or did not confirm a populated field after unlock.

On 2026-12-07, dismissing the network banner exposed the blank identifier
on the same signed eBay release. A separate Study application ID and vault
held a single synthetic eBay record. After the publisher check and
protected unlock, the native editor contained the exact saved identifier.
No password field was exposed. The test closed the app before **Sign in**
and restored the regular Study provider after removing the QA profile.

A public release tracker lists a newer Android build, eBay 6.285.0.2. The
archive search did not produce a verifiable APK, and the exact Google Play
listing opened the signed-out Play screen on the isolated emulator. Retesting
the newer app requires acquiring and verifying the publisher-signed build.
[Release history](https://appdashboard.app/app/com.ebay.mobile) · [eBay on Google Play](https://play.google.com/store/apps/details?id=com.ebay.mobile)

On the signed-in Play Store on Android 16, the official eBay listing reported
the emulator as incompatible. The same emulator ran the independently verified,
signer-pinned eBay 6.284.0.2 release. Native signup still returned **No network
found** after the email check.

From the signed app's **Create account → Already a member? Sign in → Use email
or username** route, the blank password field triggered Android Autofill in the
non-exported `SignInActivity`. The single native window contained 12 nodes. Both
editors matched the compiled layout and the password editor matched the framework
focus. Study pins the exact release, private activity, layout and both field IDs.
The protected prompt rechecked the publisher association for `https://signin.ebay.com`.
Canceling returned to the form. Focusing the separate signup email editor in the
same activity produced no offer.

An isolated Study vault supplied one synthetic eBay record. The app received
the exact saved identifier. Online, eBay reported that it could not find the
test account. Offline after publisher verification, eBay reported no network.
Neither run showed a populated password after the app response. The tester
did not tap eBay's sign-in button. A recognized study account is still needed
to qualify password delivery and authentication on this route.

The eBay checkpoint passed 427 tests in each Android app variant, 27 fixture
qualification tests, and Study APK assembly. Removing the paired form's
compiled layout check in a disposable source copy failed its regression.
All eight mobile gates and their fixture controls passed on the submission
sources.

Both Android app variants passed 424 tests each and the fixture qualification
suite passed 27. The Study APK built using the existing Rust libraries. All
eight security gates passed with their controls. Expanding the platform
allowlist to API 38 in an isolated copy failed the eBay installation regression.
The full Study suite passed again after restoring the check.

The Study APK assembled, both app variants passed 304 JVM tests each, and the
fixture qualification suite passed 24. All eight mobile security gates and
their fixture controls passed. In an isolated build, removing the window-title
check failed the eBay rejection regression. The focused tests passed again
after restoring the check.

Amazon Shopping 32.20.2.100 (1243262206) passed signature verification for its
base, ARM64, and density APKs. Android opened the exported
`com.amazon.mShop.home.HomeActivity` launcher alias. On the disposable Pixel 9
API 36 emulator, **Already a customer? Sign in** and **New to Amazon.com?
Create an account** each reached an identifier screen in
`com.amazon.identity.auth.device.AuthPortalUIActivity`. This check used
Amazon.com as the marketplace. In both requests, the WebView root reported
`https://www.amazon.com`. Android exposed a visible `ap_email_login` input
and an invisible `auth-credential-autofill-hint` password helper. Both inputs
lacked independent host or scheme evidence. The test stopped before entering
an identifier.

In the Study vault, **Add an account → Find installed apps → Amazon Shopping**
offers **Open Amazon Shopping** for the verified release. Study checks the
launcher alias and its exact target, `com.amazon.mShop.splashscreen.StartupActivity`.
**Open signup in Chrome** and **Open sign-in in Chrome** open KDP's publisher
account page. For sign-in, choose **Sign in with your Amazon login**, then tap
the password field to use the paired Chrome form. The embedded Amazon Shopping
sign-in page supports the email step. Its current-password step needs separate
device evidence.
[Amazon website form coverage](android-website-form-coverage.md#form-requirements-by-service)

On the disposable emulator, the regular Study build found the signed release,
rejected the direct startup target and launched the exported alias. The
Chrome action reached the blank name, email, and new-password fields of the
Amazon registration form at `https://www.amazon.com/ap/register`. Both app
JVM suites passed 283 tests each, the qualification suite passed 24, and
the Study APK built. All eight mobile security gates passed with their fixture
controls. Substituting the main activity as the alias target in an isolated
copy failed the launcher regression.

On 2026-12-06, the standard Study APK found the Amazon Shopping card on a
disposable Pixel 9 API 36 emulator after verifying the three APK signers.
The sign-in action delivered the exact configured retailer URL to stock
Chrome 158. Chrome reached the blank `/ap/signin` email field with the
password helper hidden and empty. Removing the app kept the card out of
verified discovery. An unknown website ID opened no browser intent.
Debug and Study passed 339 tests each, the qualification suite passed 27,
and the Study APK contained both native ABIs. Removing the sign-in action in
an isolated copy failed the two card regressions. All eight mobile security
gates and their fixture controls passed.

The official Login with Amazon Android SDK sample was built with the
publisher's example configuration and tested on a read-only Pixel 9 API 36
emulator. Its **Login with Amazon** button opened stock Chrome 158 at
`https://na.account.amazon.com/ap/signin`. Android's signed-browser request
reported an explicit HTTPS `signIn` form with three ordered fields. The
focused, blank `ap_email_login` email field had the `webauthn` hint. The
country selector and `ap-credential-autofill-hint` password helper were both
invisible. The page exposed no editable password. The probe returned no
datasets, and the test stopped before account entry or consent.

Amazon describes this SDK browser flow as using Amazon.com account
credentials. The handoff host's direct credential association endpoint
returned HTTP 404. The enrolled `www.amazon.com` statement names the apex
`amazon.com` as a web credential target and grants credential sharing to
Amazon Shopping. It has no web credential relation for `na.account.amazon.com`.
The sample identifies a separate browser handoff. Amazon Shopping's embedded
password form and the sample's later password step remain unqualified.
[Amazon's Android SDK browser flow](https://www.developer.amazon.com/docs/login-with-amazon/customer-experience-android.html) · [Amazon's sample guide](https://www.developer.amazon.com/docs/login-with-amazon/run-sample-app-android.html) · [Regional association endpoint](https://na.account.amazon.com/.well-known/assetlinks.json) · [Enrolled origin statement](https://www.amazon.com/.well-known/assetlinks.json)

On Android 17 with the pinned Amazon Shopping release installed, the same
SDK sample opened `AuthPortalUIActivity` inside Shopping. A no-fill
request reported an HTTPS `signIn` WebView and three controls at
`na.account.amazon.com`. Only the identifier was visible. The regional
association endpoint returned HTTP 404. Amazon.com's direct statement
granted credential sharing to Shopping and supplied no regional web grant.
The regular Study provider declined the regional request and left its
identifier blank. On the direct Amazon.com form, the regular provider
offered Autofill and opened the protected prompt after verifying the
publisher association. Canceling left the direct identifier blank.

Opening Shopping directly and choosing **Already a customer? Sign in**
produced the enrolled `https://www.amazon.com` form. Continuing once with
the disposable address previously used for Amazon registration reached
**Proceed to create an account**. Amazon offered to sign in with a
different email or mobile number and exposed no password field. The check
ended before account creation. A recognized, password-enabled Amazon
study account is still needed to qualify the returning field.

A follow-up checked All Mail and Spam in three already signed-in disposable
study inboxes. No Amazon messages were visible in the checked folders. The
check sent no new code requests and did not open any messages.

The Study matcher supports the Amazon Shopping identifier step for
the pinned release and `AuthPortalUIActivity`. It requires the exact HTTPS
`www.amazon.com` WebView, its compiled layout, and the three ordered controls.
The protected activity verifies the publisher association before filling the
focused email field. The country picker and hidden password helper have no
fill role. On an isolated arm64 Android 16 emulator, protected unlock filled
the exact saved synthetic email into the pinned app's only visible editor.
After the tester entered a different address, the service logged a locked
response on refocus. Android presented no selectable UpSPA action and the
typed value stayed intact. Neither check submitted the form. The returning
password step remains unqualified. The focused WebView, publisher association and app discovery
tests passed in a separate source checkout. Removing the Amazon signer
check there failed its regression, which passed again after restoration.

On the same pinned Amazon Shopping release, **New to Amazon.com? Create an
account → Continue → Proceed to create an account** opened the embedded
signup form in `AuthPortalUIActivity`. Android reported one eight-node
window and the exact `register` form at `https://www.amazon.com` under
`apparentlayout` and `apwebview`. Its three ordered controls were the
name editor, the `ap_password` editor with the `new-password` hint, and
the password-visibility checkbox. Android did not expose the email shown
on the page as a credential field. The protected Study sheet asks the
participant to enter or choose that same email.

The regular Study APK offered signup on the focused password editor and
verified the Amazon publisher association. The attempt that disconnected
after unlock reached the pending vault state, but Android dropped the
original Autofill session before applying the dataset. A fresh request with
stable connectivity filled a masked 20-character QA password in the exact
publisher form. The name, displayed email, and unchecked visibility
control were preserved. A local check found the matching confirmable
pending record. The test stopped without submitting registration.

On the isolated Android 17 emulator, the signed Amazon Shopping release
opened the same embedded signup form. The regular Study service returned a
locked response when the blank password field received focus. A separate live
registration attempt supplied the approved study email and test profile
directly in Amazon's form. Submitting the free signup advanced to Amazon's
**Start Puzzle** account security screen. The test stopped at that screen
before email verification or account confirmation.

Android reported `SECURE` for Amazon's puzzle window, and the user observed
that its app content was blank in the screen mirror. A second signup used
the same signer-verified release on the visible Android 16 study emulator
and a separate approved disposable address. That attempt advanced directly
to **Verify email address** with a blank `cvf-input-code` field. One **Resend
code** action kept the form open. No Amazon message appeared in Inbox,
All Mail, or Spam during the bounded recheck. The visible device was left at
email verification. The account and returning password form remain unverified.
[Android secure-window behavior](https://developer.android.com/security/fraud-prevention/activities#flag_secure)

On the isolated Android 17 emulator, the signed-out browse menu offered
**Sign In**. The regular Study provider accepted the focused blank email
request in the same embedded Amazon.com form. A previously unused study
address reached free account creation. After device verification,
Amazon sent an email code to the confirmed study inbox. The check
verified its sender, address, and delivery time before submitting it.
Amazon accepted the code and displayed **Add mobile number** with a blank
phone field and no skip action. A separate Amazon.com sign-in attempt in
Chrome still offered account creation for the same address and supplied no
returning password field. The signup needs a verified study phone number
before the app's returning-password flow can be captured.

Amazon documents **Menu → Settings → Switch Accounts → Add Account** as a
separate entry point for existing accounts. This remains a candidate for the
blank returning password capture after a disposable account is recognized.
The probe must still confirm the exact HTTPS origin and account binding.
[Amazon Switch Accounts help](https://digprjsurvey.amazon.co.uk/csad/help/node/GVJHDP5AF9RB7R4R)

The isolated checkpoint passed 393 tests in each Android app variant. With
the pending website candidates, both app suites passed 401 tests, and the
Study APK built. The isolated WebView suite passed 11 tests. Removing the occupied-password evidence check from only the Amazon
signup matcher failed its regression, and restoring it passed all 11.
All eight security gates and both fixture control suites passed in the
isolated source checkout. Android may redact the value of a typed field,
so the rejection check relies on the existing-value evidence it supplies.

On the disposable Android 17 emulator, System WebView 145.0.7632.218
reported the exact HTTPS origin on the Amazon.com container and every
control in both the identifier and signup forms. This included the hidden
sign-in helper and the signup visibility checkbox. The updated matcher
checks each reported origin and HTML visibility marker before considering
the form. The identifier opened the protected prompt and stayed blank
after cancellation. The first no-fill signup capture contained three
controls. The Study provider initially declined the live signup request
because Android supplied only the name and new-password fields.

On the same emulator, a no-fill diagnostic verified the seven-node
`register` form, its exact HTTPS origin and compiled layout, and the
matching visibility and origin of both inputs. The new recipe requires
that exact snapshot and fills only the blank, focused password control.
The original three-control recipe remains available. With the rebuilt
Study APK, selecting **Unlock UpSPA** reached the protected prompt after
publisher verification. A separate synthetic-vault check reached the
password-settings review and canceled there. Both checks left the name
and password blank. Live delivery on this variant remains unverified.
The returning-account password step still needs its own form capture and
account binding.

The working-tree run of
`:app:testDebugUnitTest :app:testStudyUnitTest :app:assembleStudy`
passed with 421 tests per variant. Removing the required two-field
origin evidence in the isolated copy failed the new regression.
Restoring it passed all 24 focused WebView tests, eight mobile security
gates, and both gate fixture suites.

### Box Android preflight

The exact enrolled origin `https://account.box.com` returned direct HTTPS
credential-sharing and link-handling statements for `com.box.android`.
The statement names signer
`5e6e4b828299ca01d7a492211fcc88fa68050baaa25a50ea69596fd2a3e6b366`.
Google Play stopped the attempted installation on the Pixel 9 emulator at
the storage prompt. A later attempt with about 510 MB free on the 6 GiB data
partition reached the same prompt and stopped before cleanup. A separate
disposable Pixel 9 emulator had about 5 GB available and reached the Google
Play sign-in prompt. The device check then used a
Box 7.7.687 (7070687) archive retrieved via APKPure Lite. Android SDK signature
verification matched the base APK and all three installed splits to the single
publisher certificate in Box's direct statement. Android resolved the
enabled, exported `com.box.android.auth.AuthenticationActivity` launcher.
[Box Play listing](https://play.google.com/store/apps/details?id=com.box.android) · [Box association](https://account.box.com/.well-known/assetlinks.json) · [Box enterprise SSO guidance](https://support.box.com/hc/en-us/articles/360043694534-Safari-View-Controller-and-Chrome-Custom-Tabs-Support)

On the disposable Pixel 9 API 36 emulator, **Log in** opened
`com.box.android.activities.login.CustomOAuthActivity`. Android Autofill
reported an embedded WebView at `https://account.box.com` with one visible
`login-email` input and hidden `_pw_sql` and `dummy-password` helpers. The
fields carried no independent host or scheme. The check stopped at the blank
identifier screen. Box documents Custom Tabs separately for organizations
whose enterprise SSO configuration has that option enabled.
[Box enterprise SSO guidance](https://support.box.com/hc/en-us/articles/360043694534-Safari-View-Controller-and-Chrome-Custom-Tabs-Support)

A follow-up on Android 16 reproduced the blank form twice. The SDK verified
the four signed splits against Box's direct HTTPS credential-sharing statement.
`CustomOAuthActivity` is unexported. Each request had one window and one focused
email control in the HTTPS `account.box.com` WebView, alongside the two hidden
helpers. Android reported the scheme and host of the WebView.

The first-step matcher now offers UpSPA for the blank email field in that
exact signed WebView. It matches the compiled layout and three ordered
controls. The two hidden helpers receive no value. On an isolated arm64
API 36 emulator, the current Study APK showed the locked offer from the
pinned Box release and opened the protected prompt. Cancel returned to the
same blank email field. A fresh request unlocked with a synthetic Study
record and filled the exact reserved email. Replacing it with a different
test address and requesting Autofill again produced no offer, and the
address stayed intact. The check stopped before **Next**. The focused
native WebView tests passed in a separate source
checkout. Removing the host check in that checkout failed the Box
rejection test, which passed again after restoration.

On 2026-12-06, the same verified Box release advanced after **Next** with a
reserved synthetic email. A fresh Autofill request from the blank password
screen contained one window and eight nodes. The signed `CustomOAuthActivity`
used its compiled `oauthview` WebView, which reported `https` and
`account.box.com` without a port. The focused `password-login` editor appeared
with hidden `login` and `_pw_sql` controls. Each child lacked its own origin
metadata. The activity exposed Back and password reset. The personal sign-in
screen showed no browser handoff action. The test entered no password and
restored the regular Study provider. Box documents external browser
authentication as an enterprise SSO setting.
[Box enterprise browser authentication](https://support.box.com/hc/en-us/articles/360044195153-Logging-in-with-Single-Sign-On-SSO)

In the Study vault, **Add an account → Find installed apps → Box** opens the
verified Box release. Its **Open signup in Chrome** and **Open sign-in in
Chrome** actions use the qualified Box web forms at the same enrolled origin.
[Box website coverage](android-website-form-coverage.md#form-requirements-by-service)

On 2026-12-06, the approved Box 7.7.687 sign-in form passed device testing on
Pixel 9 API 36. UpSPA verified the direct HTTPS publisher association before
opening the protected sheet. The participant selected the same saved email
and confirmed it separately. Cancellation left the original email and blank
password intact. In a second isolated vault on the same Android API level,
confirmation filled only the password while Wi-Fi and mobile data were off.
A one-use HMAC matched the exact value in the Box password field to the Rust
derivation, and the entered email stayed unchanged. The test closed Box before
restoring connectivity.

On 2026-12-07, **Create a free account** in the same signed Box release
opened its personal signup form in `CustomOAuthActivity`. The disposable
Pixel 9 API 36 emulator initially showed a certificate warning. After
Android validated Private DNS, Box opened the form with certificate
validation enabled. Android Autofill reported one window and ten nodes,
with a single HTTPS form at `account.box.com` in the compiled
`oauthview` layout. It reported the three visible inputs in order,
including a focused new-password control, and two hidden challenge
controls.

UpSPA verifies this Box package, release, signer, and direct HTTPS
credential association through its existing protected flow. The signup
recipe targets only the email and new password. It refuses an occupied
email or password when Android reports a value. On the emulator,
canceling left all three visible inputs blank and created no pending
record. On a fresh request, UpSPA filled a reserved synthetic email and
an exact Rust-derived password. A one-use HMAC matched that password to
the pending record. The full-name field stayed blank and the form was
left unsubmitted.
[Box personal signup](https://account.box.com/signup/personal)

The isolated checkout passed 395 tests in each Android app variant
and 27 fixture qualification tests. The Study APK assembled for both
ABIs. All eight mobile security gates and their fixture controls passed.
Removing the Box signup form-name check in the isolated copy failed the
rejection test. The Study suite passed after restoring the check.

On the emulator, device instrumentation exercised the regular Study build's
discovery and launcher. It found the pinned Box release, opened Box's
`StartScreenActivity`, and verified the exact Chrome intents for both website
actions. The two app JVM suites passed 283 tests each and the qualification
suite passed 24. The Study APK built and all eight mobile security gates passed
with their fixture controls. Replacing the Box signer in an isolated source
copy failed the launcher regression.

On Android 17 with System WebView 145.0.7632.218, the pinned Box release
reported the HTTPS origin on the container and every control of the
identifier, returning-password and personal signup forms. The updated
matcher requires all reported origins to agree and checks WebView's HTML
visibility markers against the Android view flags. Box's direct publisher
association, compiled activity and layout, and account-confirmation rules
continue to apply. The Box identifier and returning-password checks each
opened the protected prompt. Canceling kept the tested field blank. Box
personal signup also opened the protected prompt. Canceling kept the name,
email and password blank.

The working-tree run of
`:app:testDebugUnitTest :app:testStudyUnitTest :app:assembleStudy` passed,
with 419 tests in each Android variant. Removing the shared field-hostname
check in the isolated source tree failed the Box and Amazon regressions.
After restoring the check, all 22 focused WebView tests and all eight
mobile security gates passed. Both security gate fixture suites passed.

### Acrobat Reader direct release

Adobe's download page lists the ARM64 Acrobat Reader 25.12.1.42780 APK
(`com.adobe.reader`, `1931242780`). The Android SDK verified the package's single
current signer `b6dd0562256487fcd6c98cde137858ef50d9adb9f9cd2f1ca58c5357efdf0faf`.
On a disposable Pixel 9 API 36 emulator, Android resolved and opened the exact
launcher `com.adobe.reader.AdobeReader`.
[Adobe's download page](https://get.adobe.com/jp/reader/otherversions/) · [Adobe APK](https://ardownload3.adobe.com/pub/adobe/reader/android/25.x/25.12.1/arm64/AdobeReader-arm64-v8a-release.apk)

**Sign in with Adobe** opened an embedded WebView in
`com.adobe.creativesdk.foundation.internal.auth.AdobeAuthSignInActivity` under
the Reader package. The first sign-in screen showed an email field. **Create an
account** showed the email and new-password pair in the same activity. Both
checks used blank forms. The exact enrolled origin `auth.services.adobe.com`
returned HTTP 403 for its credential association. The `www.adobe.com`
statement lists the examined signer for credential sharing at that origin.
Reader's native identity and embedded account form still need qualification
together at the enrolled origin.
[Adobe's Android guide](https://www.adobe.com/devnet-docs/acrobat/android/en/index.html#sign-in) · [Adobe credential statement](https://www.adobe.com/.well-known/assetlinks.json)

The Study directory pins the examined Reader launcher and offers **Open signup
in Chrome**. Both actions passed from the vault card in the normal Study build
on the disposable emulator. The launcher opened the exact Reader activity and
the signup action opened `acrobat.adobe.com` in signed Chrome 158. On the Acrobat
website, **Create a free account** opens the already qualified Adobe signup
form at the enrolled origin.
[Adobe website form evidence](android-website-form-coverage.md#form-requirements-by-service)

The Android build passed 271 Debug, 271 Study and 23 fixture qualification JVM
tests. The Study APK assembled and all eight mobile security gates passed. A
temporary build that replaced the Reader signing fingerprint failed the pinned
launcher test, while the unchanged fingerprint passed.

For Acrobat Reader's verified signer, Google's Digital Asset Links lookup
confirmed the credential-sharing statement at `https://www.adobe.com` and
returned a fetch error for the exact enrolled origin
`https://auth.services.adobe.com`. The publisher's direct endpoint for the
enrolled origin returned HTTP 403. [Google's association lookup](https://developers.google.com/digital-asset-links/reference/rest/v1/assetlinks/check) · [Adobe's credential statement](https://www.adobe.com/.well-known/assetlinks.json)

Adobe Express 32.1.2 (967) passed Android SDK signature verification against
the Adobe Express App Links statement. The Android test used the base,
ARM64, English, and density APKs retrieved via APKPure Lite. Its
`com.adobe.express.app.view.RoutingActivity` launcher reached
`AdobeDataUsageNoticeActivity` on the disposable Pixel 9 API 36 emulator.
The check stopped at the notice that continuing agrees to share app activity
and crash data. The Adobe ID form's owning activity and origin still need capture.
The Express statement grants link handling for this signer.
[Adobe Express App Links](https://express.adobe.com/.well-known/assetlinks.json) · [Adobe Express Android sign-in](https://helpx.adobe.com/express/mobile/get-started/install.html)

The Study vault lists this exact Express release under **Find installed apps**.
On the Pixel 9 API 36 emulator, **Open Adobe Express** launched the verified app
and **Open signup in Chrome** opened `https://acrobat.adobe.com/` in signed
Chrome 158. That separate website action uses the existing Adobe signup route.
The device checks stopped before accepting app terms or entering credentials.
Both app JVM suites passed 305 tests each and the fixture suite passed 24.
The Study APK built and all eight mobile security gates and their controls
passed in a tracked-source copy. Substituting the Reader signer for the Express
signer in a separate copy failed the launcher regressions.

The verified Acrobat Reader and Adobe Express cards also offer **Open sign-in
in Chrome**. This opens `https://auth.services.adobe.com/en_US/deeplink.html#/signin`
and uses the existing Adobe `EmailForm` matcher to fill the saved email. The
participant completes Adobe's remaining verification and password steps in
Chrome. Both cards still offer **Open signup in Chrome** through Acrobat.
[Adobe form verification](android-website-form-coverage.md#form-requirements-by-service)

On Pixel 9 API 36, the standard Study APK discovered both exact signed
releases. Each card action opened the configured Adobe URL in Chrome 158 and
reached the blank email form. An unknown site ID opened no intent. No
credentials were entered during these routing checks. Debug and Study passed
341 tests each, the qualification suite passed 27, and the signed APK contained
both native ABIs. Removing the sign-in action in an isolated copy failed both
card regressions. All eight security gates and their fixture controls passed.

On a fresh Pixel 9 API 36 emulator, the same Express release opened a signed
Chrome 158.0.8127.107 Custom Tab through **Sign in → Continue with Apple**.
The tab displayed `appleid.apple.com` and asked for an email or phone number
to sign in to Adobe. It showed no editable password field at this step. The
qualified Apple Account Chrome recipe covers the distinct `idmsa.apple.com`
form reached from Apple Developer. The test stopped at the blank Apple form.
It submitted no credentials and did not exercise the authenticated return to
Express. [Apple sign-in for other platforms](https://developer.apple.com/documentation/signinwithapple/incorporating-sign-in-with-apple-into-other-platforms)

The first-party **Sign in** link under **Continue with email** in Express
32.1.2 (967) opened `AdobeAuthSignInActivity` in the signed app. On Pixel 9
API 36, a probe that returned no datasets observed one window and a WebView
reporting `https://auth.services.adobe.com`. Its sign-in form had a visible
`EmailPage-EmailField` and an invisible `passwd` password helper. **Create an
account** showed a visible `Signup-EmailField`, the same invisible helper,
and a visible `Signup-PasswordField`. The signup request had 14 nodes. The
child controls on both forms supplied no independent origin metadata.

Stock Chrome 158 on the QA emulator and a separate direct HTTPS check each
received HTTP 403 for the exact authentication host's association file.
`express.adobe.com` published link handling for the Express package. The
`www.adobe.com` file contained no Express credential association. The regular
Study APK returned `unverified-study-target` on the embedded signup form,
and the password stayed blank. On a separate sign-in attempt, the authorized
disposable email reached Adobe's verification-code entry. The code did not
appear in Inbox, Spam, or All Mail during the check, and the app exposed no
editable current-password field. The test restored the original provider and
removed the disposable probe.
[Adobe Express mobile sign-in](https://helpx.adobe.com/express/mobile/get-started/install.html) · [Adobe authentication host association](https://auth.services.adobe.com/.well-known/assetlinks.json) · [Adobe Express App Links](https://express.adobe.com/.well-known/assetlinks.json)

Inspection of the two pinned APKs found that Express opts into the Adobe
SDK's Custom Tab only for **Continue with Apple**. Acrobat Reader can use
the SDK's first-party Adobe Account Custom Tab when its app-management
check recognizes Intune or an Android device or profile owner. To qualify
that route, use an authorized managed test profile, capture the actual
password form and Chrome's origin evidence, then verify Acrobat's return.
The unmanaged consumer test used the embedded sign-in surface.
[Adobe's Android Intune enrollment guide](https://helpx.adobe.com/acrobat/mobile/preferences/enroll-in-intune.html)

#### Managed Acrobat Reader signup

On 2026-12-07, the pinned Acrobat Reader 25.12.1.42780 release ran on a
disposable Pixel 9 API 36 emulator with an Android device owner and no admin
policies. **Sign in with Adobe → Create an account** opened a Custom Tab owned
by signed Chrome 158.0.8127.107 at `https://auth.services.adobe.com`. The
ordinary Study APK accepted the same exact signup form as the website route.

With the emulator offline, cancellation returned to the same Custom Tab and
left both signup fields blank and the test vault empty. A fresh request filled
the synthetic email and the exact Rust-derived password, left the hidden
helper unchanged, and staged a pending record at the Adobe enrollment origin.
A one-use HMAC comparison verified the filled password. The test stopped
Chrome while offline without submitting the form. Returning to Acrobat with an
authenticated account and first-party signup in unmanaged Acrobat or Adobe
Express still require qualification.

#### Managed Acrobat Reader sign-in

On the disposable managed Pixel 9 API 36 emulator, **Sign in with Adobe**
opened a Chrome 158.0.8127.107 Custom Tab at `https://auth.services.adobe.com`.
The regular Study provider returned a locked response for the focused, blank
email in `EmailForm`. A separate manual submission with the recognized study
account reached **Verify your identity** in the same tab. Adobe presented an
email-code field after one normal code request. The study inbox and spam
contained no fresh Adobe message during the replay. The account's returning
`PasswordForm` and authenticated return to Reader still need device evidence.
[Adobe verification guidance](https://helpx.adobe.com/account/individual/sign-in-and-security/security-and-recovery/set-up-two-step-verification.html)

A separate Android 17 check used the same Adobe-signed APK in an isolated
work profile with a test-only profile owner. **Sign in with Adobe** launched
Chrome's first-run activity as that work-profile user. This confirms the
cross-app handoff under a profile owner. After continuing without a Google
account, the work-profile Custom Tab displayed an Adobe hostname but no
editable form. A cold Reader retry opened another work-profile Custom Tab
with the same result. No account data was entered. The returning password
request still needs a working Adobe form in the app-owned tab.

### WordPress Play release

Google Play installed `org.wordpress.android` 28.0 (280030284) on the Pixel 9
API 36 emulator. The Android SDK verified the APK's single current signer,
`b026087f08da58ef18573241cc81107aa2aa9783a38051f6d6f0eb01544e146e`.
It matches the direct WordPress.com credential-sharing statement. The verified
app picker opens `org.wordpress.android.ui.WPLaunchActivity` on this release.
[WordPress Play listing](https://play.google.com/store/apps/details?id=org.wordpress.android) · [WordPress association](https://wordpress.com/.well-known/assetlinks.json)

**Log in or sign up with WordPress.com** opens a Chrome 158 Custom Tab on
`https://wordpress.com/log-in`. The page has a visible `usernameOrEmail` input
and a hidden `password` input with the `current-password` hint. A disposable
Study profile filled the saved synthetic identifier in that tab and left the
password blank. The app's separate **Enter your existing site address** action
opens the site's own login.
[WordPress.com sign-in guidance](https://wordpress.com/support/log-in-to-wordpress-com/)

On 2026-12-06, the complete `wpandroid-28.0.apk` from Automattic's GitHub release
matched its published SHA-256 checksum, the Play package and version code, and
the same single signer on API 36. The app's **Log in or sign up with
WordPress.com** opened Chrome `158.0.8127.107` as a Custom Tab. A password-enabled
disposable account reached the blank WordPress.com password field. After account
selection, canceling left the identifier and password fields unchanged.
Confirming delivered the exact Rust-derived password and preserved the entered
identifier. Wi-Fi and mobile data were disabled for both checks. The filled tab
closed before any sign-in submission. The test used the Study source with a
separate application ID to isolate its vault.
[WordPress 28.0 release assets](https://github.com/wordpress-mobile/WordPress-Android/releases/expanded_assets/28.0)

The Study APK built. Both app variants passed 234 JVM tests each, the
qualification suite passed 20, and all eight mobile security gates and their
fixture controls passed. Substituting the WordPress signer in an isolated copy
failed the launcher identity regression.

### Jetpack direct release

Automattic's Jetpack 28.1 APK has package `com.jetpack.android` and version code
`281030402`. The asset hash matched the publisher release. The Android SDK
verified one current signer on API 36, matching the exact WordPress.com
credential-sharing statement. The Study vault pins that signer, version and
direct launcher `org.wordpress.android.ui.WPLaunchActivity`. On the disposable
Pixel 9 the ordinary Study build discovered and opened the launch-only candidate.
[Jetpack publisher release](https://github.com/wordpress-mobile/WordPress-Android/releases/tag/28.1) · [WordPress.com association](https://wordpress.com/.well-known/assetlinks.json)

Jetpack's **Continue with WordPress.com** opened a Chrome 158 Custom Tab at
`https://wordpress.com/log-in`. With the tab's outbound requests blocked, the
Study provider showed the protected action for `wordpress.com`. Cancelling
left the identifier and hidden password blank. Unlocking filled the exact
saved synthetic identifier and left the hidden password blank. Both checks
closed the tab at the identifier step. The **Enter your existing site address**
action is a separate sign-in path.
[Jetpack login implementation](https://github.com/wordpress-mobile/WordPress-Android/blob/28.1/WordPress/src/main/java/org/wordpress/android/ui/accounts/LoginActivity.java#L590) · [WordPress.com sign-in guidance](https://wordpress.com/support/log-in-to-wordpress-com/)

On 2026-12-06, the signed Jetpack 28.1 release opened the password-enabled
study account's sign-in in Chrome `158.0.8127.107` on Pixel 9 API 36.
After the participant selected and confirmed the saved account, UpSPA filled
the exact Rust-derived password in the app-opened Custom Tab and preserved the
entered identifier. Wi-Fi and mobile data were disabled before confirmation.
The test closed the tab before submitting credentials to WordPress.com. In
a fresh app-opened tab, canceling after account selection left the blank
password and entered identifier unchanged.

`testDebugUnitTest` and `testStudyUnitTest` passed 279 tests each.
`testQualificationUnitTest` passed 24, `assembleStudy` succeeded, and all
eight mobile security gates and their fixture controls passed. Substituting
the WordPress signer for Jetpack's in an isolated copy failed the launcher
regression.

### Spotify and Instagram Play releases

On 2026-12-04, Google Play installed both releases on the Pixel 9 API 36 emulator.
The Android SDK verified both base APKs and their exported launcher aliases. Android
resolved both aliases and opened their publisher screens. The launcher pins below
use the single current signer on the tested Android version.

A temporary instrumentation harness also ran the Study app's discovery code
on that emulator and returned both Play releases as launch-only.

| App | Package | Launcher alias → target | SHA-256 of current signer |
| --- | --- | --- | --- |
| Spotify | `com.spotify.music` | `com.spotify.music.MainActivity` → `com.spotify.music.SpotifyMainActivity` | `6505b181933344f93893d586e399b94616183f04349cb572a9e81a3335e28ffd` |
| Instagram | `com.instagram.android` | `com.instagram.android.activity.MainTabActivity` → `com.instagram.mainactivity.InstagramMainActivity` | `3a10c50c18ba937506c2875e9047be74f8fd8b86fae2ff9feaa50a81fcb4c014` |

- Spotify's `com.spotify.login.loginflowimpl.LoginActivity` exposed a single blank,
  focused field with the `emailAddress` hint and no web metadata. The accessibility
  tree reported `username_text`, which the probe could not match to an installed
  compiled resource identifier. The recipe checks the signed app's compiled
  `login_activity_root` and `zero_navigation_container` hierarchy around its
  focused email field. Spotify requires the account email for sign-in. UpSPA
  offers only saved email-shaped identifiers from `https://accounts.spotify.com`
  for this field. The password step requires a separate observation and
  evidence tying it to the selected account. [Spotify Play listing](https://play.google.com/store/apps/details?id=com.spotify.music) · [Spotify credential association](https://accounts.spotify.com/.well-known/assetlinks.json) · [Spotify sign-in change](https://support.spotify.com/us/article/changing-how-you-log-into-spotify/)
- Instagram's blank login exposed a text input with `emailAddress` and one focused
  password input with a `password` hint and one other hint category. Android's
  Autofill callback identified `com.instagram.modal.ModalActivity`, with no web
  metadata or compiled field IDs. Both Instagram and Facebook publish credential
  associations for the Instagram package and signer. The generic modal and fields
  leave the account origin unresolved. The APK's legacy signer for
  Android API 32 and earlier was outside this device check. [Instagram Play listing](https://play.google.com/store/apps/details?id=com.instagram.android) · [Instagram credential association](https://www.instagram.com/.well-known/assetlinks.json) · [Facebook credential association](https://www.facebook.com/.well-known/assetlinks.json) · [Meta Account rollout](https://about.fb.com/news/2026/04/meta-account/)

On 2026-12-05, Spotify 9.2.4.2659 (148916405) on a disposable Pixel 9 API 36
emulator opened the protected **Fill email** sheet from the signed-out app.
UpSPA verified Spotify's publisher association and displayed
`https://accounts.spotify.com`. Cancel returned to the blank field. In a
fresh app session, the same Study profile held a synthetic email and a legacy
username. After verifying the association, the emulator switched offline.
Unlock filled the exact saved email without selecting **Continue**. The test
cleared the disposable Spotify app data before restoring connectivity. The
website identifier check used the same saved email.
[Spotify Chrome verification](android-website-form-coverage.md#form-requirements-by-service)

On 2026-12-05, a fresh Pixel 9 API 36 installation of the same Play-signed
Spotify release followed **Sign up free → What's your email? → Continue**
with an authorized study email. The app reached **Create a password** in
`com.spotify.login.loginflowimpl.LoginActivity`. An Android Autofill probe
that returned no dataset reported one editable native `input_password`
field with the `newPassword` hint. It matched the request's focused field.
The newest form reported no editable email or label with the exact study
email. Returning to the preceding screen recovered the email in its editor.
Repeating **Continue** reproduced the password-only callback. The current
request provides no account binding for native signup Autofill. The test
left the password blank and stopped before account creation.
[Spotify signup guidance](https://support.spotify.com/dm/article/getting-started/)

On a fresh API 36 replay, the same signed Spotify release marked its compiled
`input_password` editor `IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS`.
The ordinary show-password control preserved that exclusion on the blank
editor. With the regular Study provider restored, a fresh request declined
the editor and left the password field blank. The verified Spotify card offers
**Open signup in Chrome** and **Open sign-in in Chrome**, which open Spotify's
qualified browser password forms. **Open Spotify** opens the signed native app.
[Spotify website form evidence](android-website-form-coverage.md#additional-study-forms)

On 2026-12-07, the newer Spotify 9.2.6.2785 (149179431) APK matched Spotify's
published signer and carried a verified Google Play source stamp. On the
isolated Android 17 emulator, the email signup route advanced to the blank
**Create a password** screen in the same activity. The current Autofill
request exposed one focused native `input_password` field with the
`newPassword` hint. The field still excluded itself and descendants from
Autofill, and the password screen exposed no email-shaped value. Android
provided no continuation state to the metadata-only provider. Keep the
Chrome signup route for the study until Spotify exposes an eligible
password field and account-binding evidence. The check left the password
blank and restored the regular Study provider.
[Spotify signup association](https://www.spotify.com/.well-known/assetlinks.json)

Spotify also supports phone signup with an SMS code. Its documented
password setup happens from the account page after adding an email address.
The phone signup route has no native password field to qualify.
[Spotify phone signup and password setup](https://support.spotify.com/in-en/article/phone-number-login-help/)

The regular Study APK displayed both buttons and the signup instructions on its
verified Spotify card in a disposable Pixel 9 API 36 emulator. The signup button
sent `https://www.spotify.com/signup` to signed Chrome 158. Spotify redirected to
the localized `/tr-tr/signup` page with the email field blank. The app button
foregrounded the pinned `com.spotify.music/.MainActivity` route. Both Android app
unit suites passed 327 tests each and the qualification suite passed 27. The
Study APK built with both native ABIs, and all eight security gates passed with
their controls on tracked sources. Removing the new route in an isolated source
copy failed the installed-app signup regression.

A separate sign-in attempt with a study email reached Spotify's message that
the address had no account. The ordinary **Create account** action led to
email and password entry, then to the date-of-birth screen. The disposable
signup session stopped there for the tester to complete the requested profile
information. Account creation remained pending.
[Spotify signup guidance](https://support.spotify.com/us/article/getting-started/) · [Spotify terms](https://www.spotify.com/legal/end-user-agreement/)

On 2026-12-06, the pinned Spotify `9.2.4.2659 (148916405)` Android release
accepted the authorized study profile through its registration steps. One free
signup submission with both optional preferences unchecked returned **Account
wasn't created**. A separate signup in signed Chrome 158 used Spotify's own
`/tr-tr/signup` flow with the same study profile and optional choices unchecked.
Chrome reached Spotify's Android download page after submission. The exact
pinned app then accepted the study email in a fresh signed-out session and
displayed its email-code step and **Log in with a password**. The password
option opened directly. The test left the password field blank.
[Spotify signup guidance](https://support.spotify.com/us/article/getting-started/) · [Spotify login methods](https://support.spotify.com/us/article/login-methods/)

The password request came from the signed `LoginActivity` with one native
window, nine nodes and one fill context. Its focused password editor was a
virtual text input below `login_activity_root` and `zero_navigation_container`.
Android reported input type `0x81`, Autofill importance `AUTO`, the `password`
hint and the matching request focus. The editor lacked a compiled ID and the
request carried no client state. A second no-fill request checked for the chosen
email in view text, content descriptions and Autofill values. The exact match
and email-shape checks were empty. Spotify's direct HTTPS credential association
still matched the tested package and current signer. The restored Study provider
returned `unverified-study-target` on this password step and left it blank.
That earlier checkpoint qualified the native identifier step and the separate
Chrome signup and sign-in.
[Spotify credential association](https://accounts.spotify.com/.well-known/assetlinks.json)

A follow-up on a fresh Pixel 9 API 36 emulator used the same signed release and
selected a protected Android Autofill dataset for the blank email field. The
probe verified that Spotify received the exact disposable email. Its one-use
authentication result carried random opaque client state. After **Continue**
and **Log in with a password**, focusing the blank password editor produced a
fresh request while the probe's continuation was still active. The request had
one fill context and no client state. Its nine-node structure contained neither
the original email field's Autofill ID nor the exact email as a framework value
or label. The probe returned no dataset for the password. Android therefore
provided no account binding for native password fill even after successful
identifier Autofill.

The maintainer approved participant confirmation for Spotify's native password
step on 2026-12-06. In the pinned app, choose **Log in with a password** after
entering the account email. Open UpSPA on the blank password field and unlock.
Select the same saved Spotify email and confirm it on the next screen. UpSPA
verifies the app and its publisher credential association, then fills only the
current password. It requires confirmation even with one matching saved account.

On the Pixel 9 API 36 emulator, canceling returned to the blank password
field. In a fresh session, UpSPA verified the protected origin online. After
the emulator lost its default network, the tester selected the only saved
email and confirmed it in a separate action. The exact Rust-derived password
filled the official Spotify app. A one-use HMAC comparison verified the result.
The app was stopped before restoring connectivity, with no sign-in submission.

Both Android app variants passed 349 unit tests each, the fixture qualification
suite passed 27, and the Study APK built. All eight security gates and both
fixture controls passed on an isolated copy of the source. Changing the expected
native tree size in that copy broke the valid form and wrong-layout regressions.

The email rule passed 280 unit tests in each app variant and 24 in the fixture
qualification suite. The Study APK built. All eight mobile security gates and
their fixture controls passed. Deliberately allowing legacy usernames in an
isolated build failed the Spotify regression. The focused test passed again
after restoring the rule.

The follow-up probe on the same Instagram release found no compiled form
landmark in the login request. The ordinary Play launcher reached the generic
modal, which also opened Instagram's signup screen.

On 2026-12-06, the SDK verified the base and density APKs for full Instagram
`457.0.0.55.73 (386314341)` with the pinned API 33+ signer. The launcher briefly
showed `BloksSignedOutFragmentActivity`. Two fresh Autofill requests came from
the unexported `com.instagram.modal.ModalActivity`, which declared no activity
permission or alias. Each request had one native window and 28 nodes. The
identifier and password editors lacked compiled IDs and origin metadata.
Android reported `emailAddress` on the identifier and `password` on the
password editor, and the framework focus matched the editor selected on each
run. The compiled `action_bar_root`, `layout_container_parent`, and
`layout_container_main` surrounded both editors. **Create new account** opened
a Meta Account phone-number step in the same component and compiled containers.
Both Instagram and Facebook still published credential sharing for the exact
full and Lite package signers. Meta also documents that users can keep separate
Facebook and Instagram accounts. The native login request supplied no evidence
to identify the account origin. All controls stayed blank and the regular Study
provider was restored.
[Instagram credential association](https://www.instagram.com/.well-known/assetlinks.json) · [Facebook credential association](https://www.facebook.com/.well-known/assetlinks.json) · [Meta Account rollout](https://about.fb.com/news/2026/04/meta-account/)

A second no-fill check on Pixel 9 API 36 used the same signed release in a
read-only QA emulator. Cold launch briefly opened `BloksSignedOutFragmentActivity`.
Focusing the blank password field triggered Autofill in the private
`com.instagram.modal.ModalActivity`. **Create new account** opened a Meta
Account phone field inside that same activity. **I already have an account →
Log in** returned to the same native sign-in form. Both login requests showed
the same compiled containers and the two editors with `emailAddress` and
`password` plus `passwordAuto` hints. The return added two request contexts
and still supplied no field resource IDs or website origin. The clean
signed-out screen showed no Facebook sign-in action. **Forgot password?**
opened **Find your profile** in the same modal and yielded a single
identifier field after the tester declined the contacts and phone permissions.

As a control, signed Chrome reported an explicit HTTPS form at
`www.instagram.com` and matching HTTPS evidence on both blank fields. The
native flows still lack evidence to bind a password to the Instagram origin.
The probe returned no datasets, and the test submitted no forms or passwords.
[Instagram web sign-in](https://www.instagram.com/accounts/login/)

The APK manifest's `LoginViaAppIgActivity` and `LoginViaAppIgOwnTaskActivity`
entries are disabled on the pinned release. Their configured handoff paths
include Facebook as well as Instagram. The distinct next device check is
**Add account → Log into an existing account** from an authenticated
disposable Instagram profile. Capture the blank password request and look
for explicit Instagram origin metadata or a signed Chrome handoff.
[Instagram account-switching guidance](https://business.facebook.com/business/news/instagram/como-adicionar-e-trocar-de-contas-no-instagram/?locale=pt_BR)

On a disposable Pixel 9 API 36 emulator, the pinned app's **Create new
account → Sign up with email** action reached a confirmation-code screen.
Chrome's Desktop site email signup reached the same stage after its birthday
step. No matching message appeared in the confirmed disposable mailbox during
the bounded checks of Inbox, Spam, and All Mail. Both attempts stopped at
verification. The signed-in **Add account** check can resume when a
disposable Instagram session is available.

A later run on the isolated Pixel 9 API 36 emulator used the same signed
Instagram `457.0.0.55.73 (386314341)` release and another authorized study
mailbox. The official confirmation email arrived and the app accepted its
code. The blank **Create a password** screen produced one window and one
Autofill context in private `com.instagram.modal.ModalActivity`. It contained
one focused password editor with `newPassword` and `passwordAuto` hints
under `action_bar_root/layout_container_parent/layout_container_main`.
Android reported no compiled editor ID or web origin. The probe returned
no dataset. Both Instagram and Facebook still published credential sharing
for the installed Instagram signer.

The free signup advanced through password and profile setup. The final
submission displayed **Try Again Later** with a signup rate-limit message.
Dismissing the alert returned to the signup agreement. The study mailbox
contained no welcome message during the follow-up check. Resume the
**Add account** capture with an authenticated disposable profile or after
Instagram allows signup for the study profile.
[Instagram credential association](https://www.instagram.com/.well-known/assetlinks.json) · [Facebook credential association](https://www.facebook.com/.well-known/assetlinks.json)

On the Android 17 emulator, the official Instagram Desktop site signup in
signed Chrome delivered a confirmation email to a different authorized study
inbox. After the code was submitted, the signup page reported **Password is
invalid**. The normal **Back** action returned to the same form with its password
field cleared. A single correction using a manually entered 20-character
alphanumeric test password triggered a fresh official email. Submitting the
new code produced the same error and left the confirmation form open. This
check did not observe an authenticated profile. Chrome's mobile mode was
restored and the test signup tab was closed. The app's **Add account** route
still needs an existing authenticated disposable Instagram profile.
[Instagram signup](https://www.instagram.com/accounts/emailsignup/)

In the earlier Pixel 9 API 36 check, Google Play installed Instagram Lite
`540.0.0.10.104 (1123078070)`. Its APK
verified with one current signer on API 36. Both the Instagram and Facebook
credential-sharing statements list that signer for `com.instagram.lite`.
The direct, exported launcher is `com.facebook.lite.MainActivity`. The Android
SDK verified the installed release's current signer fingerprint,
`5f3e50f435583c9ae626302a71f7340044087a7e2c60adacfc254205a993e305`.
[Instagram Lite Play listing](https://play.google.com/store/apps/details?id=com.instagram.lite) · [Instagram credential association](https://www.instagram.com/.well-known/assetlinks.json) · [Facebook credential association](https://www.facebook.com/.well-known/assetlinks.json)

The cached Play APK opened a blank username and password form after **Log in**
on a disposable Pixel 9 API 36 emulator. Focusing the password produced an
Autofill request from `com.facebook.lite.MainActivity`. Android reported one
text field without a hint and one password field with `passwordAuto` under
the generic `root_layout` and `main_layout` containers. Both lacked compiled
field IDs and web origins. The adjacent **Create new account** action opened
a Meta Account contact step. Overleaf produced expected Autofill callbacks
before and after the Lite probe. Lite's native credential destination remains
ambiguous, so its Study card opens the signed app and provides separate Chrome
signup and sign-in actions for the qualified Instagram website forms.
With the normal Study provider restored, focusing the blank native password
field returned `unverified-study-target` and displayed no UpSPA offer.

On 2026-12-07, the same publisher-signed Instagram Lite release on the
isolated Android 17 emulator advanced through **Create new account → Sign up
with email** to **Enter confirmation code**. The signup screen described the
address as a Meta Account credential. The authorized inbox and spam had no
fresh matching message before or after **I didn't get the code**. The replay
stopped at the blank code field. A fresh verification message is needed to
reach the password screen and inspect its credential destination.

An alternate authorized mailbox received a fresh email verification message
for the same signed Lite release on Android 17. Instagram accepted the code
and opened **Create a password**. The no-fill probe received one native
window with two blank editable nodes under the generic Lite layout. The
focused node was a password editor. The request carried no web origin or
client state. Android's manual Autofill action produced a three-window
snapshot, which the no-fill probe rejected. The test left the password blank.

On the disposable emulator, the card opened the exact Lite launcher, the
Instagram sign-in page in mobile Chrome and the email signup page with
Chrome's Desktop site mode enabled. In mobile mode, Instagram redirected the
signup route to its phone signup page. The card gives the mode instructions
beside the corresponding actions.

The Study APK assembled and the Debug and Study unit suites each passed
278 tests. The qualification fixture suite passed 23 tests. All eight mobile
security gates passed with their positive and negative fixture controls.
Replacing the Lite signer with the full Instagram app's signer in an
isolated copy failed the two launcher identity regressions.

```sh
./apps/android/gradlew -p apps/android --offline --no-daemon --console=plain \
  -PupspaStudyFixtureCertSha256="$fixture_cert_sha256" \
  :app:testDebugUnitTest :app:testStudyUnitTest :app:assembleStudy \
  :fixtures:testQualificationUnitTest
python3 tools/security-gates/run_gates.py .
python3 tools/security-gates/test_positive_fixtures.py
python3 tools/security-gates/test_negative_fixtures.py
```

The probe received these callbacks with empty inputs and returned empty responses.
The emulator's Study Autofill provider was restored afterward.

For Spotify and Zoom Workplace, a protected identifier request fetches the
direct publisher statement from the enrolled origin, checks the exact package
and signer, then offers **Fill username or email** for saved records from that
origin. The Rust engine returns the identifier alone. Password delivery requires
a separately qualified request with evidence from both steps.

On the Pixel 9 API 36 emulator, the approved releases each received the exact
saved synthetic email after UpSPA verified the live association and unlocked
the disposable vault. The tests stopped before the participant's **Continue**
or **Next** action. Canceling the protected sheet left the identifier field
blank in both apps. The password screens still require separate device evidence.

The checkpoint passed 246 JVM tests in each Android app variant, 20 fixture
qualification tests, the Study and qualification APK builds, and all eight
mobile security gates with their controls. A disposable mutation that skipped
the compiled layout check failed the native form rejection test.
The emulator had 316 MiB of free data space when Android rejected the regular
APK update. The installed Study provider was restored after the disposable
tests. Physical-phone qualification is pending.

```bash
./apps/android/gradlew -p apps/android --offline --no-daemon --console=plain \
  "-PupspaStudyFixtureCertSha256=$fixture_cert_sha256" \
  :app:testDebugUnitTest :app:testStudyUnitTest :app:assembleStudy :fixtures:testQualificationUnitTest
python3 tools/security-gates/run_gates.py .
python3 tools/security-gates/test_negative_fixtures.py
python3 tools/security-gates/test_positive_fixtures.py
```

### Dropbox Play release

Google Play installed Dropbox `501.2.2 (50120200)` on the Pixel 9 API 36 emulator.
The SDK verified its base APK, `com.dropbox.android`, with the single current signer
`3467b909be2a577043bb77406388320df882276c937d09689c4d894193984c01`. This signer
matches the Dropbox credential association. Android resolved the exported
`com.dropbox.android.activity.DropboxBrowser` launcher using `ACTION_MAIN` and
`CATEGORY_LAUNCHER` and opened the signed-out app. The Study directory uses this
exact package, version, signer, and direct launcher. [Dropbox Play listing](https://play.google.com/store/apps/details?id=com.dropbox.android) · [Dropbox credential association](https://www.dropbox.com/.well-known/assetlinks.json)

After the Google Play Services account chooser was dismissed, the blank Dropbox
sign-in produced one native `emailAddress` field in
`com.dropbox.dbapp.auth.login.DbappLoginActivity`. The probe found no compiled
field ID or web metadata. The same callback was reproduced on a temporary
secondary display. The Overleaf control passed before and after the Dropbox
check. The direct credential-sharing statement still matched the installed
signer. [Dropbox sign-in guidance](https://help.dropbox.com/account-access/sign-in-out) · [Dropbox credential association](https://www.dropbox.com/.well-known/assetlinks.json)

On 2026-12-05, a metadata-only probe on the same signed release captured the
blank native email field after both **Log in** and **Sign up** on a disposable
Pixel 9 API 36. Each request had one native window with seven nodes, one
focused `android.widget.EditText` with the `emailAddress` hint and no
compiled field ID, and the compiled `action_bar_root`, `rootView` and
`fragment_container` ancestors. The identifier recipe verifies the pinned
activity, signer, release, native tree and publisher association before
offering **Fill saved email** for a finalized `https://www.dropbox.com`
record. It issues no password continuation.

On the same disposable emulator, protected cancellation left the email
blank on both native routes. For each fill, UpSPA first verified the Dropbox
credential association and displayed `https://www.dropbox.com`. The
emulator then went offline. Unlock filled the exact saved synthetic email.
The test stopped before **Continue** and cleared the disposable Dropbox
app data before restoring connectivity.

The Study APK built. Both app variants passed 283 unit tests each and the
fixture qualification suite passed 24. All eight mobile security gates
and their controls passed. Removing the native tree-size check in an
isolated build failed the new regression. The focused test passed after
restoring the check.

The qualification APK recognizes the exact Dropbox Play signer and the named
`DbappLoginActivity` and `DbappLoginModalActivity` screens. It can report up to
three compiled parent resource IDs for each input. In the signed APK,
`auth_enter_password_fragment` contains a `login_password_text_view` input with
the `password` hint under `enter_password_input`.

A separate live check created an authorized disposable account from the
qualified Dropbox form in Chrome. **Continue with Basic** reached Dropbox
onboarding. In the signed Android app, **Log in** accepted the same address
and opened a blank password field while keeping the entered email visible.
Android reported one native window in `DbappLoginActivity` with eight nodes.
Two virtual editable fields shared the compiled `action_bar_root`, `rootView`,
and `fragment_container` ancestors. The email announced `emailAddress`. The
focused password announced `password` and used input type `0x81`. The signed
app submits the current email and password together. Study matches that exact
pair and fills both fields from the selected saved account after fresh unlock
and live Dropbox credential-sharing verification. The initial email-only
form remains available on both entry routes.
[Dropbox signup guidance](https://help.dropbox.com/account-access/create-account) · [Dropbox sign-in guidance](https://help.dropbox.com/account-access/sign-in-out)

On the disposable Pixel 9 API 36 emulator, canceling the protected sign-in
kept the password blank. A second request verified `https://www.dropbox.com`
before disconnecting the emulator. Protected unlock filled the exact email
from the synthetic vault record and a nonempty masked password in the same
form. The device check ended before sign-in submission. The test cleared the
app data while offline and restored connectivity. The Study APK built, both
Android app variants passed 287 JVM tests each, and the fixture qualification
suite passed 24. All eight mobile security gates passed with their controls.
Weakening the paired field metadata check in an isolated build failed the
targeted regression.

On the Pixel 9 API 36 emulator, **Sign up** followed by **Continue with email**
and an address from a reserved domain reached **Sign up for Dropbox** after
the email lookup. The qualification callback came from
`com.dropbox.dbapp.auth.login.DbappLoginActivity` and reported no web metadata.
It reported the following compiled input IDs in order, each under
`new_account_scroll_view`, `container`, and its input-specific parent.

| Input ID | Input-specific parent ID |
| --- | --- |
| `new_account_first_name_edit` | `new_account_first_name` |
| `new_account_last_name_edit` | `new_account_last_name` |
| `signup_email_text_view` | `new_account_email` |
| `signup_password_text_view` | `new_account_password` |

The password field received focus and stayed empty. The probe returned an empty
Autofill response, and the test stopped before **Agree and Sign up**. The regular
Study provider was restored. The signed APK's submit validator requires at least
eight characters, including a letter, a decimal digit, and a punctuation
character or symbol. The Android recipe uses the existing Rust encoder with a
16–20 character policy that requires a symbol. Chrome signup still uses the
browser study's alphanumeric policy. UpSPA compares the stored policy before
offering or resuming a pending Dropbox signup on either form. Both use
`https://www.dropbox.com` for enrollment and derivation.

The direct HTTPS Dropbox association returned `get_login_creds` for the
pinned Play signer. On the Pixel 9 API 36 emulator the disposable Study APK
returned a locked response for the native signup form. Selecting it opened
protected unlock. A diagnostic build verified the live association and the
request binding, while the secondary display continued showing **Verifying
Dropbox**.

A separate Pixel 9 API 36 emulator with fresh user data ran the standard Study
APK and the same Dropbox Play-signed base APK and splits. On its main display,
the protected unlock showed `https://www.dropbox.com`. Canceling returned to the
native form with an empty password and no pending UpSPA record. A fresh request
filled the exact reserved email and Rust-derived password, and both name fields
stayed blank. The record was pending and confirmable at the enrolled origin
with the native symbol-bearing policy. The test stopped before **Agree and Sign
up**. Native password sign-in still needs live form and account-binding checks.

To exercise native signup on the qualified release, open Dropbox from
**Verified installed apps**, choose **Sign up → Continue with email**, and
continue past the address check. Focus the password field on **Sign up for
Dropbox** and choose **Unlock UpSPA**. Use the same disposable address in the
UpSPA signup details, review the password settings, and choose **Fill out the
form**. The participant supplies the name fields and submits the Dropbox form.

The standard Study APK built. Both Android variants passed 271 unit tests each
and the fixture qualification suite passed 23. All eight mobile security gates
and their controls passed. An isolated build with the native symbol requirement
removed failed the policy separation regression.

The verified installed Dropbox card also offers **Open signup in Chrome**.
On the Pixel 9 API 36 emulator, the app card action opened
`https://www.dropbox.com/register` in stock Chrome. Protected password
Autofill was verified on that website after Dropbox checked the synthetic
email.
[Dropbox website form coverage](android-website-form-coverage.md#form-requirements-by-service)

`testQualificationUnitTest` passed all 23 tests. `assembleQualification` and
`assembleDebug` succeeded. The probe service runs only in the qualification
APK. All eight mobile security gates and their
positive and negative controls passed. Substituting Spotify's signer in an
isolated copy failed the Dropbox qualification test.

The launcher change passed 16 directory and discovery tests. Substituting another
signer from the Dropbox association in an isolated copy failed the expected test.

### Reddit Play release

Google Play installed Reddit `2026.48.1 (2648030)` on the Pixel 9 API 36 emulator.
The Android SDK verified `com.reddit.frontpage` with one current APK signer,
`970b91143813b4c9d5f3634f672c9fcaa5621b4efaaedafd6c235cbbb869736f`.
Android opened the literal `launcher.default` alias for `ACTION_MAIN` and
`CATEGORY_LAUNCHER`. The alias targets `com.reddit.launch.main.MainActivity`.
[Reddit Play listing](https://play.google.com/store/apps/details?id=com.reddit.frontpage)

The verified Reddit card offers **Open Reddit**, **Open sign-in in Chrome**,
and **Open signup in Chrome**.
On the Pixel 9 API 36 emulator, instrumentation against the regular Study APK
found the qualified installed release and opened `https://www.reddit.com/login/`
in Chrome. The same check rejected an unknown website ID. The Chrome actions use the qualified website sign-in and signup recipes.
[Reddit website form verification](android-website-form-coverage.md#additional-study-forms)

From the signed-out screen, select **I already have an account → Use email or
username**. The observed native `com.reddit.auth.login.screen.AuthActivityKt`
Autofill request exposes the current password first, with `password`, followed by
the identifier, with `username` and `emailAddress`. Study requires this exact
pair, the installed release and signer, and a fresh HTTPS `get_login_creds`
statement from `https://www.reddit.com`. On the emulator, the blank form offered
**Unlock UpSPA**, displayed the verified origin in the protected sign-in sheet,
and stayed empty when canceled. The separate email-only signup received no UpSPA
offer. A disposable Study installation with a locally seeded synthetic Reddit
record then filled the expected identifier and a masked password on the official
app. The test restarted Reddit and confirmed both fields were blank without
submitting the form. A participant needs an enrolled Reddit record to use native
sign-in. Reddit account enrollment and authentication on the live service are
still pending. [Reddit credential association](https://www.reddit.com/.well-known/assetlinks.json)

On 2026-12-06, the same signed native release accepted an authorized email
verification code. Continuing with Reddit's suggested username opened
**Set a password** in `AuthActivityKt`. Focusing and holding the blank password
field produced no Android Autofill request and no **Autofill** action. The
same temporary provider received requests from a synthetic Android password
field on the same device. The check restored the previous provider and left
the Reddit password blank. Native signup remains unqualified. [Reddit signup guide](https://support.reddithelp.com/hc/en-us/articles/360060420092-How-do-I-sign-up-for-a-Reddit-account)

On 2026-12-07, Reddit 2026.48.2 (2648040) on the isolated Android 17 emulator
advanced through **Get started → Continue with email** to **Verify your
email**. The base and three installed splits matched Reddit's published
signer and carried verified Google Play source stamps. After one retry,
the authorized inbox and spam still showed no matching verification
message. The check did not reach the password form on this release. A fresh
Reddit verification message is needed to continue the replay.
[Reddit's publisher association](https://www.reddit.com/.well-known/assetlinks.json)

An alternate authorized inbox received a verification message for a fresh
request on Reddit 2026.48.2. The test verified the sender, recipient, and
delivery time before entering the code. Reddit accepted it and advanced
through its suggested username to **Set a password**. Focusing and holding
the blank password editor produced no Android Autofill callback, no active
Autofill session, and zero manual Autofill targets. The test left the password
blank. The same probe received both blank fields from the normal sign-in
form on that release, confirming that the probe could receive Reddit
requests. Native signup needs Reddit to expose its signup password field
to Android Autofill.

Google Play delivered the same 2026.48.2 release to the Android 16 study
emulator. All four installed APKs matched the publisher signer and carried
verified Play source stamps. Its `launcher.default` alias and exported
`AuthActivityKt` match the declarations used by Study. The implementation
accepts exact releases 2026.48.1 and 2026.48.2 for discovery and native sign-in.
Protected fill with the newer release remains unverified.

For accounts created by phone, Reddit documents **Add password** in
account settings after an email address is added. That action sends a
password-creation email. This path would require a separate qualification
of the password form reached from the email.
[Reddit password setup for phone-created accounts](https://support.reddithelp.com/hc/en-us/articles/14569307734804)

The Reddit checkpoint passed 181 JVM tests in each Android app variant and 13 in
the qualification suite. The Study APK built and all eight security gates and
their fixture controls passed. Changing the credential relation to the
link-handling relation in a scratch copy failed four association tests.
Prefixing `launcher.default` with the package name failed the exact-alias test.

### LinkedIn Play release

Google Play installed LinkedIn `4.1.1280 (218800)` on the Pixel 9 API 36 emulator.
The Android SDK verified `com.linkedin.android` with one current APK signer,
`3b6a403ca91d56ab854517720203176640816d3f923f92cca16138f5cc3d0727`.
Android opened the enabled `com.linkedin.android.authenticator.LaunchActivityDefault`
alias, which targets `com.linkedin.android.infra.navigation.MainActivity`.
[LinkedIn Play listing](https://play.google.com/store/apps/details?id=com.linkedin.android)

Select **Sign in with Email** on the signed-out screen. The native Autofill request
has a compiled login container, a sign-in button, and exactly the two observed
editable controls. The email field reports no Autofill hints. The
password field reports `passwordAuto`. The recipe checks the compiled resource
identities, eligible fields, and focus. The protected activity
fetches a fresh `get_login_creds` association for `https://www.linkedin.com`
and requires the exact consumer app package, since LinkedIn's sibling apps use
the same signer.
[LinkedIn credential association](https://www.linkedin.com/.well-known/assetlinks.json)

The signed-out **Join now** action opened first- and last-name controls in
`MainActivity`. The no-fill probe also reported `growth_join_split_form_email_address`
and `growth_join_split_form_password` while the device still showed only the two
name fields. After the disposable emulator disconnected, synthetic names
advanced to an email-only screen. Continuing with a reserved synthetic email
left that screen open with **No Internet connection**.

On 2026-12-05, a fresh Pixel 9 API 36 emulator ran the same signed LinkedIn
release. The offline names screen exposed the compiled email and password
nodes to the metadata probe, but both were hidden and had no size under their
parent containers. After entering a reserved synthetic email and reconnecting,
the ordinary **Continue** action reached **Set your password** in `MainActivity`.
The screen showed the synthetic email, a blank password field, and a separate
**Remember me** checkbox. Long-press the password field and choose Android's
**Autofill** action if tapping the field does not show the UpSPA suggestion.
In the observed request, the signed activity had the two visible editors and
the only focused Autofill ID. Android also reported its floating toolbar and
selection handle as separate windows. The signup recipe recognizes those two
compact framework popups on API 36 only and rejects additional windows with
editable fields, Autofill metadata, focus, or web content. The app still
matches the exact signed release and compiled signup fields and verifies
LinkedIn's credential association before protected unlock.

The regular Study APK offered **Unlock UpSPA** on the native signup form.
Canceling left the original email and blank password in place. With the protected
origin verified online, a second run disconnected the emulator, then filled the
synthetic email and a masked derived password. **Remember me** stayed unchanged.
The local vault held one confirmable pending signup for the exact synthetic
account and `https://www.linkedin.com`. The test ended before LinkedIn
submission or vault confirmation.
Both Android app unit suites passed 297 tests each, and the qualification
suite passed 24. The Study APK built. All eight security gates and their fixture
controls passed in the isolated source checkout. Removing the popup input veto
in a scratch copy failed the inert-window rejection test.

After a cold boot restored the emulator's DNS, the normal Study APK opened the
protected sheet with the verified `https://www.linkedin.com` origin. A separate
QA build used a disposable local record and filled the expected synthetic email
and a masked password in the official app. The test restarted LinkedIn and
confirmed both fields were blank. Live LinkedIn account creation and sign-in
were outside this test.

During an emulator DNS outage, the original protected sheet stayed in
verification for over 20 seconds. The updated Study build rejected the request
at the six-second lookup deadline, within 9.4 seconds including UI observation.
The test then canceled the request. A late resolver result cannot authorize
the expired lookup.

The LinkedIn checkpoint passed 188 JVM tests in each Android app variant and 13
in the qualification suite. The Study APK built and all eight security gates
and their fixture controls passed. Removing the sign-in layout requirement in
a scratch copy failed the new rejection test.

### Facebook Play release

Google Play installed Facebook `589.0.0.103.55 (707827228)` on the Pixel 9
API 36 emulator. The Android SDK verified the current APK signer for API 33 and
later, `911d604446084ca7f4760b775bfc160fa8702441240a7258645d7a72c4312d27`.
Study opens the enabled `com.facebook.katana.LoginActivity` alias to
`com.facebook.katana.activity.FbMainTabActivity`. The legacy signer used by
that APK on API 32 and earlier falls outside this qualification.
[Facebook Play listing](https://play.google.com/store/apps/details?id=com.facebook.katana)

Select **I already have a profile** on the signed-out welcome screen. The native
Autofill request came from the nonexported
`com.facebook.bloks.facebook.loggedout.FbExperimentalLoggedOutBloksActivity`.
Its two eligible fields appeared in order with `emailAddress`, then `password`
and `passwordAuto`. Before protected unlock, Study requires a fresh credential
association for exact `https://www.facebook.com`, the pinned app and signer, and
this activity's declared app communication permission. Facebook account
enrollment and authentication on the live service still need verification.
[Facebook credential association](https://www.facebook.com/.well-known/assetlinks.json)

Facebook's **Get started** signup action opened the same private activity as
sign-in. Focusing the first editor returned two native text controls with the
`personGivenName` and `personFamilyName` hints. The screen stayed on the name
step after **Next** with synthetic names and no network. The password screen's
form and account evidence still need a live capture. Both signup checks used
the metadata-only probe and cleared the disposable app state before reconnecting.

On 2026-12-05, a fresh Pixel 9 API 36 emulator ran the same signed release
with a network connection. **Get started** led from the name step to the mobile
number step, where **Sign up with email** exposed one focused native email
field with `emailAddress`. The authorized study email advanced to the birthday
form. The form asks participants to enter their own birthday. A local test with
a synthetic adult date on the disconnected emulator stayed at the birthday
step after **Next**. The signup test ended there, and the app's data was cleared
before the emulator reconnected. The live password form still needs qualification.

On a read-only Pixel 9 API 36 emulator with the same publisher-signed
release, the online signup advanced past the birthday and profile steps to
**Create a password**. Two no-fill requests came from the same private
activity used for sign-in. Android reported one window with 15 nodes and a
single blank, focused password editor with input type `0x80081`, Autofill
importance `YES`, and ordered hints `newPassword` and `passwordAuto`.
The signup title was visible in the app UI. Android's Autofill snapshot
supplied no copy of that title, verified resource ID, account value, or
client state. The new-password hint alone cannot distinguish this step from
password reset in the same activity. The test stopped at the blank editor
without submitting the form. A signup-specific structure or verified
account continuation is still needed.

On 2026-12-07, a no-fill probe tested Android's client-state continuation on
the same signed release and emulator model. It issued an opaque marker on
the native names screen. The normal signup then reached the blank password
field after the email, birthday, and profile steps. The password request
contained one window and one fill context. It carried neither the marker nor
the earlier name or email context. The test ended without filling or submitting
the password. Resume when a signed release preserves the signup context and
verified account, or exposes an independently verifiable signup form.

On Android 17, the same publisher-signed Facebook 589.0.0.103.55 APK and
density split were installed for a follow-up. **Create new account** opened
Facebook's **Page isn't available right now** screen. One **Refresh** stayed
inside the same activity and exposed no editable signup fields. The
email-only test provider returned no dataset. The continuation check still
requires the live signup flow to reach the email editor.

The installed Study APK opened protected unlock with the verified Facebook
origin, and a separate QA build filled a synthetic identifier and masked
password. Restarting Facebook cleared both inputs. The test submitted no form
data. An earlier request stopped at publisher verification and released nothing.

The website follow-up used one disposable Facebook record created through
Chrome signup and confirmed locally. The same record filled the official
Facebook Android sign-in after the fresh publisher check. The app showed the
expected synthetic email and a masked 20-character password, and restarting
cleared the form. The test submitted no form data.
[Facebook website results](android-website-form-coverage.md#additional-study-forms)

Both Android app variants passed 201 JVM tests and the qualification suite
passed 13. The Study APK built, and all eight mobile security gates and their
fixture controls passed. Removing the private-activity requirement or substituting
the legacy signer in scratch copies failed the relevant regressions.

### Facebook Lite Play-listed release

On Pixel 9 API 36, Android verified one current signer on the tested Facebook Lite
APK `540.0.0.10.104 (517602160)`,
`e3f9e1e0cf99d0e56a055ba65e241b3399f7cea524326b0cdd6ec1327ed0fdc1`.
Study opens the enabled direct launcher `com.facebook.lite.MainActivity` and
checks Facebook's current credential-sharing statement for that package and
signer at the existing enrolled origin `https://www.facebook.com`.
[Facebook Lite Play listing](https://play.google.com/store/apps/details?id=com.facebook.lite) · [Facebook credential association](https://www.facebook.com/.well-known/assetlinks.json)

The signed-out native login exposed exactly two eligible editors at the measured
positions in the signed layout. Two blank requests captured focus on the
identifier and password separately. Study checks the signed layout and both
framework field IDs again at protected authentication. The installed Study APK
offered the exact Facebook origin, and canceling left both editors blank.
**Forgot password? → Find your account** started the same signed activity. A
request from its blank mobile-number field produced an unverified-target refusal.
Facebook Lite signup remains available through the qualified Facebook website in
Chrome Desktop site mode.

The pinned Lite app's **Create new account** flow reached **Create a
password** through email signup on Pixel 9 API 36. Its one-window Autofill
request contained 28 nodes beneath the signed `root_layout` and
`main_layout`. The sole focused editor used input type `0x80081`, ordered
hints `newPassword` and `passwordAuto`, and generated view ID `0x1b`.
Android's snapshot supplied neither the signup title nor an account field.
On a follow-up, a scoped provider filled the exact disposable email and
issued an opaque client-state marker. The password request carried two
contexts, with no matching earlier email request or marker. The test left
the password blank. Lite signup needs trusted signup and account-binding
evidence before password delivery can be enabled.

On Android 17, the pinned Facebook Lite release verified against the same
current signer. The scoped provider filled the authorized disposable email
and attached an opaque marker. After the birthday and profile steps,
the blank **Create a password** editor generated an Autofill request with
two contexts. It carried neither the marker nor a matching earlier email
field ID. The test left the password blank, stopped before signup
submission, and restored the normal Study provider. Password delivery still
requires evidence linking the new-password request to a specific signup and
email, such as a signed release that preserves both pieces of context.

An archived ARM64 APK for Facebook Lite 541.0.0.4.111 (517701969) matched
the release hash and the pinned publisher signer on Android 17. The
launcher opened `MainActivity`, but the initial launch and one cold retry
exposed no editable fields or signup controls. The scoped provider received
no signup request. The exact email-continuation check can resume on a
device where this release loads the signed-out entry.
[Versioned APK metadata](https://apkpure.net/facebook-lite-app/com.facebook.lite/download/541.0.0.4.111) · [ARM64 archive record](https://aapks.com/apk/facebook-lite/version/77735115/)

Study checks Facebook Lite 541's exact version, signer and launcher before
opening it. Native sign-in Autofill remains pinned to 540. The 541 card offers
both Facebook account actions in Chrome, with Desktop site instructions.

After the protected publisher check, the test disconnected the emulator before
unlocking the disposable local Study profile. Autofill populated the synthetic
account and current password in the signed Lite app. A one-use HMAC matched
the password independently derived by the shared Rust engine. The test stopped
the app while disconnected and submitted no sign-in.

Both Android variants passed 337 JVM tests each and the qualification suite
passed 27. The Study APK built and all eight mobile security gates and their
fixture checks passed. Moving the expected password position in an isolated
copy failed the specific layout regression.

### Quora Play release

Google Play installed Quora `3.2.47 (30295)` on the Pixel 9 API 36 emulator.
The Android SDK verified one APK signer,
`a0e40ba626dd2e403e2463cc82f3caaf02bb59943b3b1f06eafabaaa8d43984c`, matching
Quora's public credential statement for `com.quora.android`. Android resolved
and opened the direct `com.quora.android.components.activities.LauncherActivity`
launcher. [Quora Play listing](https://play.google.com/store/apps/details?id=com.quora.android) · [Quora credential association](https://www.quora.com/.well-known/assetlinks.json)

Quora's **Login** action puts the email and password controls in WebViews owned
by `com.quora.android.components.activities.FullScreenActivity`. Focusing the
blank email produced an unverified-target refusal on the Study build. A later
no-fill probe on the same installed release captured separate requests focused
on email and password. Both controls belonged to the same form in the same
inner WebView and inherited `https` and `www.quora.com`. The framework supplied
no port in either request. The direct HTTPS credential statement still matched
the installed signer. Overleaf's known Chrome form produced its expected
result before and after the Quora checks.

The installed-app picker offers the verified Quora launcher and the qualified
Chrome signup and sign-in routes. The initial embedded-browser test used
blank fields and restored the regular Study Autofill service. [Android WebView Autofill guidance](https://developer.android.com/reference/android/service/autofill/AutofillService#web-security)

A follow-up used Android 16's default HTTPS stack to fetch Quora's direct
credential-sharing statement. Its sole exact `com.quora.android` signer matched
the verified Play base APK for 3.2.47. The base APK requires a matching density
split.

On 2026-12-06, the Android SDK verified the base and density APKs for
`3.2.47 (30295)` against that signer. Both installed successfully on the
disposable Pixel 9 API 36 emulator. The regular Study provider declined the
blank embedded login request. An independent probe observed one window with
62 nodes. The inner WebView supplied `https` and `www.quora.com` without a port.
The visible email and password inputs had no origin metadata of their own.
Two hidden native search controls also appeared in the request. Quora's **Login**
and **Forgot password?** actions stayed inside its signed `FullScreenActivity`.
The password-help panel opened an additional embedded email input. The test
left all inputs blank and restored the regular Study provider.
[Quora credential association](https://www.quora.com/.well-known/assetlinks.json)

The later password test identified a separate empty background WebView in
the exact compiled home layout. The approved sign-in recipe ignores that
inert view and rejects changes to its layout or the presence of another
reported origin. On Pixel 9 API 36, the signed release opened the exact
paired email and current-password form. UpSPA verified the direct HTTPS
publisher association. With Wi-Fi and mobile data off, canceling left both
fields blank. Unlocking filled the exact synthetic email and the exact
Rust-derived password, verified with a one-use HMAC in the destination field.
The app closed before connectivity was restored. The Study card offers
the separate Chrome route for Quora signup.

A separate device check opened **Sign up with email** in the pinned Quora
app. Its name and email form and the subsequent confirmation-code screen
remained in the embedded WebView in `FullScreenActivity`. Android reported
the focused confirmation-code editor below the compiled Quora WebView
layout. The probe did not establish exact HTTPS evidence for that signup
request. The authorized study mailbox showed no matching Quora message in
Inbox, All Mail, or Spam after the one request. The native signup password
step still needs a verified email session and a fresh form capture.

On 2026-12-07, the same signed Quora release accepted a fresh code
delivered to the disposable mailbox that had worked in Chrome. The signup
reached its blank password field on Pixel 9 API 36 with Android System
WebView 133.0.6943.137. The fresh Android request from
`FullScreenActivity` had one window and 53 nodes. The active WebView
contained a hidden confirmation-code control and the focused
`new-password` input. Android reported no HTTPS scheme or recognizable
Quora host for that WebView or either input. Long-pressing the password
did not expose Android's manual Autofill action. The check stopped before
entering a password or submitting signup.

The same signed release on a separate Android 17 (API 37) emulator used
Google System WebView 145.0.7632.218. A metadata-only Autofill provider
observed the HTTPS scheme and exact `www.quora.com` host on the profile
name, email, and confirmation-code inputs. The active WebView container
still reported an empty domain and supplied no HTTPS scheme. No dataset
was returned. The first verification request reached the blank code form,
and the code did not appear in the authorized test inbox, All Mail, or Spam
during that check.

On Android 17, WebView 145 supplied `https://www.quora.com` on the
sign-in container and both inputs, plus an HTML visibility marker on each
input. The earlier Study APK declined this request. The updated matcher
accepts the complete set of matching origins and checks that each HTML
visibility marker agrees with the Android view flag. It also accepts the
original sign-in form with only the container origin.
[Chromium WebView visibility metadata](https://chromium.googlesource.com/chromium/src/%2B/8cc2538023..f91b69e16f)

The rebuilt Study APK showed one **Unlock UpSPA** suggestion on the blank
Quora sign-in form. Selecting it reached the protected master-password
prompt after the publisher association check. Canceling left both Quora
fields blank. The APK also declined the blank signup name and email form.
Both Android variants passed 415 tests and `:app:assembleStudy` succeeded.
The isolated sign-in regression failed when the container hostname check
was removed, and all 18 focused tests passed after restoration.

In-app signup matches the post-verification layout of the pinned Quora
release. It requires exact `https://www.quora.com` evidence
on both the hidden code input and the focused blank new-password input,
with matching HTML visibility, an empty container domain, and no other
origin-bearing controls.
The request uses the existing publisher association check and protected
prompt for the same verified email. Only the password input is eligible
for a generated value.

On 2026-12-07, a fresh email code advanced the same signed Quora release on
Android 17 and WebView 145 to the blank password form. The regular Study
provider offered **Unlock UpSPA** on that form. Selecting it opened the
protected unlock prompt after verifying the publisher association. Canceling
left the password field blank.

A fresh signup session on the same emulator used a separate Study
application ID and a synthetic local vault. After Quora accepted its
email code, the Study provider unlocked, asked for the same verified
email, and offered **Fill out the form** after password settings review.
The generated password reached Quora's single password field. An
in-memory HMAC comparison matched the value against the Rust-derived
password for the same email and enrollment origin. The record was pending
and confirmable. The test closed Quora before final signup submission,
removed the temporary QA vault, and restored the regular Study provider.

On this qualified configuration, use **Sign up with email** in Quora,
complete email verification, then select **Unlock UpSPA** in the password
field. The installed Quora card explains the in-app steps and retains
**Open signup in Chrome** for devices where the WebView does not provide
the required HTTPS origin.

With Android Studio's Java 21 runtime, the focused
`:app:testDebugUnitTest --tests com.upspa.mobile.autofill.StudyWebViewFormTest`
run passed all 17 tests. `:app:testDebugUnitTest :app:testStudyUnitTest
:app:assembleStudy` passed on the working tree with 414 tests in each
variant. The isolated copy failed the origin regression when the field
hostname check was removed. Restoring the check passed all 17 tests.
All eight mobile gates passed on the isolated Android and Rust sources,
and the positive and negative gate fixtures passed. The workspace-wide
scan also visited an ignored research app and reported its existing
exported-component and logging findings.

The Box and Quora checkpoint used a separate application ID and synthetic
vault for the device checks. Both app JVM variants passed 366 tests. The
fixture qualification suite passed 27 tests, the Study APK assembled, and
all eight mobile security gates passed with their seeded controls. In isolated
copies, removing the hostname check and removing Quora's background-layout
check each failed its corresponding regression.

The earlier discovery check returned the exact Quora package, launcher,
and enrolled origin before in-app password sign-in was qualified. The focused discovery suites
passed 17 tests. Replacing the pinned launcher with another signed activity in a
scratch copy failed the route regression.

### GitHub Mobile Play release

Google Play installed GitHub Mobile `1.287.0 (958)` on the Pixel 9 API 36
emulator. The Android SDK verified one APK signer,
`df08c9f2d809189d9d506497c15745a7395a41536efb433e3aee1aedbe11b261`, matching
GitHub's link-handling association. The verified launcher is
`com.github.android.main.MainActivity`. [Google Play](https://play.google.com/store/apps/details?id=com.github.android) · [GitHub publisher association](https://github.com/.well-known/assetlinks.json)

On the signed-out screen, **Sign in to GitHub.com** opened the standard
GitHub.com login form in a Custom Tab owned by stock Chrome 158. Study used the
existing GitHub website Autofill recipe and showed the protected sign-in prompt.
A separate QA installation filled both fields from a synthetic GitHub record.
Reopening the app's sign-in page produced blank fields. The test submitted no
form and did not exercise GitHub authentication or authorization. Enterprise
accounts and native GitHub credential fields are outside this qualification.
[GitHub Mobile documentation](https://docs.github.com/en/get-started/using-github/github-mobile)

The app's signed-out Custom Tab did not expose GitHub's public signup link.
Inspection of the publisher-signed Play APK confirmed that this release sets
`allow_signup=false` when constructing its OAuth request. The publisher needs
to offer signup in that handoff before this route can qualify as app signup.
[GitHub OAuth signup setting](https://docs.github.com/en/apps/oauth-apps/building-oauth-apps/authorizing-oauth-apps#1-request-a-users-github-identity)

The verified installed GitHub card in UpSPA Study now offers **Open signup in
Chrome**. It opens the standard GitHub sign-in page, where **Create an account**
leads to the qualified signup form. After creating and confirming the account,
return to GitHub Mobile and sign in through its Chrome tab.
[GitHub's public sign-in page](https://github.com/login)

On the Pixel 9 API 36 emulator with Chrome 158, that directory action reached
signup. Canceling left the form blank and the disposable vault empty. A fresh
request filled the synthetic email and exact Rust-derived password and staged
one confirmable account at `https://github.com`. The test ended before form
submission. The standard Study APK built, 231 JVM tests passed in each app
variant, and 20 qualification tests passed. The new directory regression
failed when the signup action was disabled in an isolated copy. All eight
mobile security gates and their controls passed.

Device instrumentation found the exact launcher through Study discovery and
opened it through the normal launch function. Each Android app JVM suite passed
208 tests and the qualification suite passed 13. An isolated change that accepted
GitHub's internal sign-in activity as a launcher failed the new regression.

### n11 Play release

Google Play installed n11 `19.11.2 (363)` on the Pixel 9 API 36 emulator. The
Android SDK verified its single current APK signer,
`04c1e76b55c9e097d4a2a2163bda2fc49569a5211e2ab192a6bbaca9c0087ba5`.
Study pins the enabled, exported
`com.dmall.mfandroid.activity.base.AppIconDefault` launcher alias and its exact
target, `com.dmall.mfandroid.activity.base.SplashActivity`. The publisher
association endpoint returned HTTP 403 in the anonymous check. Native sign-in
and credential sharing still need qualification.
[n11 Play listing](https://play.google.com/store/apps/details?id=com.dmall.mfandroid) · [n11 exact association endpoint](https://www.n11.com/.well-known/assetlinks.json)

On the disposable Pixel 9 API 36 emulator, **Hesabım → Giriş Yap** opened
`com.dmall.mfandroid.ui.loginandregister.presentation.LoginAndRegisterActivity`.
Android reported one focused identifier under `et_email` and a hidden
`et_password` container. **Üye Ol** used the same activity and reported a
visible password under `et_password`, alongside name, surname, email and
phone controls. The name and surname inputs also carried the `passwordAuto`
hint, so that hint alone cannot distinguish the password. Neither request
reported a website origin. The fields stayed blank, and the separate Overleaf
control returned its expected Chrome metadata. The publisher endpoint again
returned HTTP 403. Native credential release still needs a direct
`get_login_creds` association for this signed package, and native sign-in
needs evidence linking the later password step to the selected account.

On the pinned release, selecting **Giriş Yap** after entering a disposable
email revealed the blank password in the signed app. The password request
identified the focused editor under `et_password`. It also contained an
actual form editor and a separate onboarding editor under `et_email`.
Android did not supply the actual form's email value, though n11 still
showed the address on-screen. The probe returned no dataset and no password
was entered. A direct publisher check returned HTTP 403.
The n11 card's Chrome sign-in instructions show the two protected steps
that work on the website. Autofill fills the email before **Giriş Yap**,
then the password when the subsequent field appears.

On Android 17, the pinned n11 release opened **Hesabım → Yardım** in its
own `NHomeActivity`. The FAQ appeared in an embedded WebView with a search
field. No Chrome activity or editable sign-in form opened during that
navigation. The public **Destek Merkezi** page links to the qualified Chrome
sign-in form. The app's visible help path stayed inside `NHomeActivity`, and
the exact credential-association endpoint returned HTTP 403 again.
[n11 support center](https://www.n11.com/destek-merkezi) · [n11 association endpoint](https://www.n11.com/.well-known/assetlinks.json)

On 2026-12-07, a fresh direct request still returned HTTP 403. Google's
Digital Asset Links index listed the n11 package for link handling and
returned zero credential-sharing statements for `https://www.n11.com`.
[Link-handling query](https://digitalassetlinks.googleapis.com/v1/statements:list?source.web.site=https%3A%2F%2Fwww.n11.com&relation=delegate_permission%2Fcommon.handle_all_urls) · [Credential-sharing query](https://digitalassetlinks.googleapis.com/v1/statements:list?source.web.site=https%3A%2F%2Fwww.n11.com&relation=delegate_permission%2Fcommon.get_login_creds)

Study has native matchers for these three captured n11 layouts. They require the
exact signed release and private account activity, a single native window, the
compiled form and field containers, and matching framework focus. Signup fills
the password only. Sign-in fills the saved email on the first screen and asks
the participant to confirm that same email on the later password screen. The
separate onboarding email editor is ineligible for fill. All three routes check
the direct publisher `get_login_creds` statement before protected unlock. The
missing publisher grant still prevents native fill. The new matchers have not
been exercised on a device.

On the emulator, Study discovery returned the exact n11 candidate and the
normal launch function opened it. Both Android app JVM suites passed 208
tests and the qualification suite passed 13. The Study APK built.

### D&R Play release

Google Play installed D&R `4.4.2 (4420)` on the Pixel 9 API 36 emulator.
The Android SDK verified its single current APK signer,
`2f89d81ab5c44dd6fc2f018e7a9c83bb59d831ca821c59fc439153c4db19fca8`.
Study pins the direct exported `tr.com.dr.android.MainActivity` launcher.
From the signed-out app, **Hesabım** opened both an email and a password
field in the D&R activity. The enrolled origin publishes Android link
handling for the exact signer. Native Autofill still needs a
`get_login_creds` association for that installed release. The blank native
password input showed no UpSPA offer during this check.
[D&R Play listing](https://play.google.com/store/apps/details?id=tr.com.dr.android) · [D&R association](https://www.dr.com.tr/.well-known/assetlinks.json)

On the pinned release in the Pixel 9 API 36 emulator, **Giriş Yap / Üye Ol
→ Üye Ol** opened four blank editors, including one password, inside
`tr.com.dr.android.MainActivity`. Android exposed no WebView or Chrome
handoff. The regular Study provider declined the native password request.
The current direct publisher statement matched the pinned signing
certificate and granted link handling only. The blank test entered no
account data.

D&R documents a separate partner sign-in for its e-books in Kobo Books.
The Turkish Kobo web store's **More sign-in options → D&R** link opened
`authorize.kobo.com/tr/en/signin/signin/dandr` in Chrome 158. The address stayed
on Kobo's HTTPS origin and the page rendered the blank Kobo username and
password fields. The direct D&R control returned its paired form at the enrolled
`https://www.dr.com.tr` origin.
[D&R e-book guide](https://www.dr.com.tr/e-kitap-yardim) · [Kobo partner sign-in](https://help.kobo.com/hc/en-us/articles/360043718533-Link-and-unlink-your-Kobo-account-to-a-partner-bookstore)

On 2026-12-07, neither emulator could install Kobo from the Play listing
without signing in to Google Play. A copy of Kobo Books `11.2 (40460)`
from a public APK archive supplied the base, ARM64, density, English, and
Turkish splits. Android SDK `apksigner verify --verbose --print-certs`
verified one exact Kobo signer and the Google Play source stamp on all five
splits before installation on the disposable Android 17 emulator.
[Kobo Play listing](https://play.google.com/store/apps/details?id=com.kobobooks.android) · [Kobo 11.2 archive](https://apkpure.net/kobo-books-ebooks-audiobooks/com.kobobooks.android/download/11.2)

**Continue with Kobo → Sign in with D&R** opened Kobo's `SignInActivity`.
A no-fill probe received one window with a WebView form at exactly
`https://authorize.kobo.com`. Android reported the same HTTPS host on the
blank `LogInModel.UserName` and `LogInModel.Password` controls, as well as
two invisible challenge helpers. The password was the focused control.
The host's own association returned HTTP 403. The D&R origin's direct file
listed link handling for the retail app and no credential-sharing relation
to Kobo. The restored Study provider returned `unverified-study-target`.
Both fields stayed blank. The check removed the probe, Kobo installation,
and temporary APK files.
[Kobo association endpoint](https://authorize.kobo.com/.well-known/assetlinks.json) · [D&R association](https://www.dr.com.tr/.well-known/assetlinks.json)

The direct D&R website served as a positive control on the same Android 17
emulator with signed Chrome `145.0.7632.218`. Focusing the blank password
at `https://www.dr.com.tr/login` produced `study locked response`. UpSPA's
protected sheet displayed `www.dr.com.tr`. Canceling returned to the blank
password field without entering account data.
[D&R website sign-in](https://www.dr.com.tr/login)

The pinned D&R APK registers `/login/` as an inbound HTTPS App Link. Its
app router opens the native login screen, whose email and password continue
through the native API. The token-based path in that same APK refreshes a
local session. The inspected APK supplied no first-party browser return for
D&R password login. The publisher documents Kobo Books as a separate e-book
integration that ends in Kobo's library. D&R password Autofill inside the
retail app still needs a publisher credential grant or a verified D&R-owned
browser handoff.
[D&R account guide](https://www.dr.com.tr/islem-rehberi) · [D&R e-book guide](https://www.dr.com.tr/e-kitap-yardim)

The Debug and Study app suites passed 208 tests each, and the qualification
suite passed 13. Device instrumentation discovered and opened the launcher
through the normal Study functions. A scratch build that bypassed D&R's signer
check failed the launcher regression.

### Biletinial Play release

Google Play installed Biletinial `3.2.2 (534)` on the Pixel 9 API 36 emulator.
The Android SDK verified its single current APK signer,
`6e04cda86b12b01ba1d9455c7b44fbccf842a5e20564d8c48fc7f91885ca2b37`.
Study pins the exact-case package `com.DijitalSahne.Biletinial` and its
direct exported launcher `com.pickaseat.pickaseatapp.MainActivity`.
After choosing a city manually, the signed-out app opened its login and
registration screens inside the same Android activity. The login screen
had an identifier and a password. The exact enrolled origin returned
HTTP 404 for its association file. Native Autofill still needs a
credential-sharing association and Android Autofill form evidence.
[Biletinial Play listing](https://play.google.com/store/apps/details?id=com.DijitalSahne.Biletinial) · [Biletinial association endpoint](https://biletinial.com/.well-known/assetlinks.json)

The signed APK contains the publisher's Wallet URL. Opening that URL in a
signed-out browser redirects to `/tr-tr/WebLogin`, which has the qualified
website sign-in form. The app first displayed a temporary service error on
the disposable emulator. A fresh launch after Android validated Private DNS
reached the signed-out home after manual city selection. **Profil** opened
the blank native login, and the checked public menu showed no Wallet control.
An authenticated test session is needed to check whether the in-app Wallet
opens the qualified form in signed Chrome.
[Biletinial Wallet](https://biletinial.com/tr-tr/MyWallet)

The pinned release also declares the publisher's football-card App Link.
An earlier Android 17 run stopped at an unresponsive location permission
prompt. On 2026-12-07, the signed base and configuration APKs were
installed on the disposable Android 17 emulator with location denied
before launch. Selecting Ankara manually and continuing as a guest
reached **Futbol**. **Dijital Taraftar Kart Nedir?** opened a WebView
inside `MainActivity`. **Dijital Taraftar Kart Başvur** opened a native
**Taraftar Girişi** form for a Turkish identity number and mobile number,
followed by telephone verification. The test left both editors blank.
Both the consumer and football-card credential association files returned
HTTP 404. This route supplies no account password control.
[Biletinial fan card](https://taraftarkart.biletinial.com/tr) · [Consumer association endpoint](https://biletinial.com/.well-known/assetlinks.json) · [Football-card association endpoint](https://taraftarkart.biletinial.com/.well-known/assetlinks.json)

A separate positive control opened the public Wallet URL in signed
Chrome 145 on the same emulator. Its redirect reached the enrolled
`frmLogin` form and displayed the protected UpSPA prompt. Canceling
left the email and password blank. The in-app Wallet handoff still
requires an authenticated Biletinial test session.

A signed-out checkout preflight used the same verified Android release on the
isolated Pixel 9 API 36 emulator. Selecting Ankara manually and continuing as
a guest opened the public cinema catalog. The **Biletler** tab on a movie detail
opened its public showtimes. Tapping a showtime displayed a blank email and
password sheet in the same native `MainActivity`, before any seat selection.
The screen exposed no WebView or Chrome activity. The check entered no values
and made no reservation. This checkout entry still needs either a publisher
credential-sharing statement for the native app or a distinct publisher handoff
to signed Chrome.
[Biletinial checkout guidance](https://cdn.biletinial.com/tr-tr/sayfa/nasil-bilet-alinir) · [Biletinial association endpoint](https://biletinial.com/.well-known/assetlinks.json)

The public account form's client stops registration before submission unless
the entered phone number passes its validation. A study email alone cannot
establish the authenticated session for the Wallet check. That check needs
an existing authorized Biletinial account or a phone number reserved for a
disposable study account.
[Biletinial registration](https://biletinial.com/tr-tr/WebLogin/Register?lang=tr)

Device instrumentation discovered and opened the exact launcher through the
normal Study functions. Both Android app JVM suites passed 209 tests each,
and the qualification suite passed 13. An isolated change allowing a
different package case failed the Biletinial identity regression.

### Directory and launcher verification

```bash
# Set fixture_cert_sha256 from the signed fixture as described in the facilitator guide.
./apps/android/gradlew -p apps/android :app:testDebugUnitTest :app:testStudyUnitTest :app:assembleStudy :fixtures:testQualificationUnitTest :fixtures:assembleQualification "-PupspaStudyFixtureCertSha256=$fixture_cert_sha256" --offline --no-daemon --console=plain
python3 tools/security-gates/run_gates.py .
python3 tools/security-gates/test_negative_fixtures.py
python3 tools/security-gates/test_positive_fixtures.py
```

The previous directory checkpoint passed 118 tests per Android app suite and nine
tests in the qualification suite.
The Study and qualification APKs built. All eight mobile gates and fixture controls
passed on a tracked-source copy. On the emulator, a temporary instrumentation
harness ran the Study discovery code and found all four verified packages.
Android opened the Zoom, Steam and Epic launcher activities. Isolated mutations
of the pinned signer and the directory's service-to-publisher check each caused the
expected regression to fail. The emulator's previous Autofill provider was restored.

The Spotify and Instagram launcher update passed 140 tests in each Android app
suite. The Study APK built with visibility limited to the two added package names.
Removing the alias-target check in an isolated copy caused the expected regression
failure. All eight mobile security gates and their fixture controls passed.

## Proton Mail in the Study app

Use the normal `app-study.apk` and select **UpSPA Study** as the Android Autofill service.
In the Study vault, open **Add account → Find installed apps** to launch the approved build.
Discovery checks the installed certificate and exact exported launcher alias again when the
participant taps **Open Proton Mail**. The launcher stays available after a Proton account is
saved. The installed `7.12.4` package and launcher were confirmed on the Pixel 9 emulator.
The Proton integration applies to the official version `7.12.4 (19338)`. It checks the
Android-reported package, current APK signer and exact native activity. The login form
must expose an identifier and a current password. The separate signup password screen
must expose a new password and its confirmation. Keep the username, recovery and
verification stages under participant control.

After the participant chooses **Unlock UpSPA**, the protected activity fetches
`https://account.proton.me/.well-known/assetlinks.json` and uses the repository's DAL
verifier for the direct credential-sharing relation. The lookup uses platform TLS,
refuses redirects, limits response size and stays inside that Autofill request's
lifetime. The initial Android Autofill callback performs local checks. The protected
result rechecks the installed route, fields and one-use token. The HTTPS permission
is scoped to the Study variant. The lookup sends no account data.

1. Install and open the [official Proton Mail APK](https://proton.me/mail/download) on a
   dedicated test device. The current recipe is for version `7.12.4 (19338)`.
2. Start a fresh signup. At the password step, select **Unlock UpSPA**. Enter the
   username or email chosen in the preceding step when prompted inside UpSPA.
3. Complete Proton's own submission and verification yourself. After Proton confirms
   account creation, confirm the pending signup in the UpSPA vault.
4. Sign out of Proton Mail, reopen its native sign-in and choose **Unlock UpSPA**.
   Verify the saved account fills the correct two fields and submit manually.

The exact enrolled origin used by the existing Rust study engine is
`https://account.proton.me`. The package check authenticates the Android request
independently. Keep release-specific native form evidence and proof of the end-to-end
participant flow in the qualification record.

### Proton device and build verification

On the Pixel 9 API 36 emulator, the official 7.12.4 APK exposed an email hint and a
password hint for login. It exposed two generic password hints on its native signup
password screen. The publisher's source defines that pair on the signup password
stage alone. UpSPA inspected the exact signed release and accepted only those two
shapes for the associated activities. [Proton login source](https://github.com/ProtonMail/android-mail/blob/ed068ecb89ecdea65b223512e156dcfb251a5d2e/shared/core/auth/presentation/src/main/kotlin/me/proton/android/core/auth/presentation/login/LoginScreen.kt) · [Proton signup routes](https://github.com/ProtonMail/android-mail/blob/ed068ecb89ecdea65b223512e156dcfb251a5d2e/shared/core/auth/presentation/src/main/kotlin/me/proton/android/core/auth/presentation/signup/SignUpRoutes.kt)

The Study build showed its protected unlock with the exact origin and filled both
Proton signup password fields from a disposable local profile. The test stopped
before the Proton **Next** action. Proton sign-in offered the locked entry, and a
fresh association check on that form declined the request without filling.
Proton account creation, final signup confirmation, and authentication against a
created account still need a participant test.

```bash
# Set fixture_cert_sha256 from the signed fixture as described in the facilitator guide.
./apps/android/gradlew -p apps/android :app:testDebugUnitTest :app:testStudyUnitTest :app:assembleStudy "-PupspaStudyFixtureCertSha256=$fixture_cert_sha256" --offline --no-daemon
python3 tools/security-gates/run_gates.py .
python3 tools/security-gates/test_negative_fixtures.py
python3 tools/security-gates/test_positive_fixtures.py
```

Both Android suites passed 91 tests each and the Study APK assembled with both
native ABIs. The mobile gates and their positive and negative fixture controls
passed on an isolated tracked-source copy with this checkpoint applied.

## Overleaf metadata preflight

The fixtures module provides a separate opt-in APK with the **UpSPA Study Metadata
Probe** service. It inspects metadata in the latest Chrome Autofill structure and
reports a closed vocabulary for origin representation, field selectors, hints and form
shape. The service supplies an empty response and reads no field contents. Use a dedicated
test emulator or phone. Leave credentials blank unless the specific check calls for a
disposable study account.

Chrome reports form and field origins through Android's domain API and sends HTML
autocomplete tokens as Autofill hints. The probe records structural evidence categories
even when the framework reports roles as hints. It reports a pair only within an
explicit form grouping. [Chromium Autofill structure](https://github.com/chromium/chromium/blob/main/components/android_autofill/browser/java/src/org/chromium/components/autofill/FormData.java)

Build and install from the repository root. Use `adb devices` to get the test device serial.

```bash
./apps/android/gradlew -p apps/android :fixtures:testQualificationUnitTest :fixtures:assembleQualification
adb -s DEVICE_SERIAL install -r apps/android/fixtures/build/outputs/apk/qualification/fixtures-qualification.apk
```

1. Record Android and Chrome versions. Use a Chrome version within Overleaf's browser
   support window. Google introduced its native third-party Autofill setting in Chrome
   135. [Chrome's rollout announcement](https://android-developers.googleblog.com/2025/02/chrome-3p-autofill-services-update.html) · [Overleaf browser requirements](https://docs.overleaf.com/troubleshooting-and-support/supported-browsers)
2. Select **UpSPA Study Metadata Probe** as the preferred Autofill service in Android
   Settings. In Chrome's Autofill services settings, select **Autofill using another
   service** and restart Chrome if prompted. [Chrome Autofill settings](https://support.google.com/chrome/answer/142893?co=GENIE.Platform%3DAndroid)
3. Run the filtered diagnostic below. Open `https://www.overleaf.com/login`, focus each
   field, then repeat on `https://www.overleaf.com/register`. Record the categories
   for each page and whether a callback arrived. Leave the fields empty.
4. Restore the previous preferred Autofill service after the test.

```bash
adb -s DEVICE_SERIAL logcat -T 1 -s UpSPAQualification:I '*:S'
```

`HTTPS_HOST_ONLY` shows that a node carries the expected HTTPS host with no observed
port. It cannot establish the request's full origin. An observed port, a form shape
or a matching field hint is also diagnostic evidence and must go through an independently
qualified identity path before credential release. Keep callback absence separate from
missing form or origin fields in a received callback.

For GitHub signup, open [GitHub sign-in](https://github.com/login) and follow the
published **Create an account** link. If the signup form shows blank email,
password, and username controls, focus a credential field and check the same
filtered log. The probe checks the current Chrome signer and version and reports
only fixed categories for the exact HTTPS `github.com` host, form grouping,
field order, focus, and eligibility. It reads no field values and returns an
empty response. Keep a missing callback separate from a callback with no
candidate form. [GitHub signup route](https://github.com/signup?source=login)

The qualification APK preserved the Overleaf `LOGIN_SAME_FORM` observation
on the Pixel 9 API 36 emulator with Chrome 158. Its 17 JVM tests passed.
Removing the Chrome signer requirement in a scratch copy failed the GitHub
probe regression. A follow-up captured the live GitHub signup callback and
verified a protected synthetic fill. [GitHub signup device results](android-website-form-coverage.md#additional-study-forms)

For [Proton sign-in](https://account.proton.me/login), use the same probe and
filtered log. Confirm the `candidate=proton-sign-in` entry when you focus the
account field. On a dedicated test device, advance manually with a disposable
Proton account and stop at the password screen. Focus the empty password field.
Record whether the report says `PASSWORD_ONLY` or `PASSWORD_WITH_IDENTIFIER`.
The latter can show whether Android reported an identifier value of type text.
The probe never reads that text or the password. It does not compare field IDs
across requests. Before enabling fill, qualify account continuity separately
with the [staged sign-in checks](android-website-form-coverage.md#staged-sign-in-evidence-in-chrome).

For Google Account signup, open [Create a Google Account](https://support.google.com/accounts/answer/27441)
and advance with a disposable profile until both password fields are blank.
Focus each field and record whether the probe reports a callback. A Chrome
callback includes `callbackReceived=true` and whether Android marked it as
manual. `NO_WEB_EVIDENCE` means a callback arrived without a recognized site
or form. `candidate=google-signup stage=PASSWORD_PAIR` reports the paired
password and confirmation controls, their focus, eligibility and autocomplete
categories. The probe leaves the fields blank. Stop before entering a password
or submitting the form. Repeat the Overleaf control on the same profile.

For native preflight, use the same metadata probe with the official Zoom, Spotify,
Instagram, or Dropbox APK. Open signed-out sign-in and focus the relevant blank
field. The probe checks the installed signer against the pinned publisher
certificate and validates resource identifiers against the installed APK.
The Zoom and Dropbox reports include the nearest compiled parent IDs at their
named activities. The probe reports field types, focus and the presence of web
nodes. It reads no field values and returns an empty Autofill response. Restore
the previous Android Autofill service after the check.
[Spotify association](https://accounts.spotify.com/.well-known/assetlinks.json) · [Instagram association](https://www.instagram.com/.well-known/assetlinks.json) · [Dropbox association](https://www.dropbox.com/.well-known/assetlinks.json)

On the disposable Pixel 9 API 36 emulator, Zoom Workplace 7.2.5.45052 returned
one focused `inputView` field at `LoginActivity`. The probe reported the compiled
parents `fragment_container`, `viewLogin` and `edtUserName` with no web nodes.
To capture the next step, advance with an existing disposable Zoom account and
focus the blank password. Record the filtered metadata and check on the device
whether the account shown is the same sign-in identifier. The test reached
the initial blank step. An isolated build with the wrong signer pin reported
`UNVERIFIED_APP` for the same screen and failed the signer regression. The
verified probe and Study Autofill provider were restored after the check.
`testQualificationUnitTest` passed 24 tests and `assembleQualification`
succeeded. All eight mobile security gates passed with their fixture controls.

On 2026-12-06, the publisher-signed Zoom Workplace release opened its native
signup flow on a separate Pixel 9 API 36 emulator. After the age and email
steps, Zoom opened `VerificationActivity` with a code prompt. The authorized
test mailbox had no Zoom message in Inbox, Spam, or All Mail at the time of the
check. The blank verification screen was left open.

#### Zoom Workplace password signup

On 2026-12-07, Zoom Workplace 7.2.5.45052 accepted the email verification
code on Pixel 9 API 36 and opened the signed `CreateAccountActivity`.
Android reported a single native window with 13 nodes. It exposed the
compiled `txtFirstName`, `txtLastName`, and focused `txtPassword` editors,
alongside the compiled show-password button and disabled Create account
button. The password used input type `0x81`, the `passwordAuto` hint, and
Autofill importance `YES`. The preceding activity handled email verification.
[Zoom mobile signup guidance](https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0063582)

UpSPA verifies the pinned release, its signing certificate, and the direct
publisher association before opening the protected sheet. The participant
enters the same email they verified in Zoom. UpSPA binds the three editor
IDs to the request and fills only the new password. In the isolated
Study build, canceling left the name and password fields blank and
created no pending record. Focusing the first-name field showed no
UpSPA offer. A fresh password request filled the exact Rust-derived
value for the pending account. A one-use HMAC verified the value with
the emulator offline. The name fields stayed blank, and the test
closed Zoom before restoring connectivity. The app's signup form was
left unsubmitted.

Both Android app suites passed 398 tests each, the fixture suite passed
27, and the Study APK built for both ABIs. All eight security gates and
their fixture controls passed on an isolated checkout. Removing the
signup password-hint check failed the dedicated rejection test. The
Study suite and APK build passed after restoring the check.

#### Zoom Workplace password sign-in

On Pixel 9 API 36, Zoom Workplace `7.2.5.45052 (6702050)` accepted the
disposable Zoom Basic email in `LoginActivity` and opened the native
`com.zipow.videobox.login.ZmAuthActivity` password screen. The official app
showed the entered email above the password. Android delivered one native
window with 18 nodes, a compiled `topNamePanel` and `zm_display_title`,
and a single focused `txtPassword` editor under `zm_sign_password_layout`.
The editor reported the `passwordAuto` hint, input type `0x80081`, and
Autofill importance `YES`. The account title had no text or Autofill value
in the request. The public `zoom.us` credential association matched the
installed release's current signer. [Zoom credential association](https://zoom.us/.well-known/assetlinks.json)

The maintainer approved account confirmation for this screen. On a blank
password field, choose **Unlock UpSPA**. The protected sheet verifies
`https://zoom.us` and asks the participant to choose and then confirm the
same saved Zoom email before returning only the current password. A request
with a visible account value, a second window, or a different compiled form
is refused. The Study build opened the protected sheet on the official app.
Canceling returned to a blank password field.

In an isolated Study package with a single seeded Zoom account, the protected
sheet still required two separate actions to select and confirm it. The test
verified the association online, disabled Wi-Fi and mobile data, and confirmed
the selection. A one-use HMAC matched the password in the official app to the
exact Rust-derived value. The app was stopped before restoring connectivity.
The test did not submit the sign-in form.

The Study directory identifies the signed Zoom Workplace release as qualified
for in-app Autofill. On the Pixel 9 API 36 emulator, instrumentation against
the regular Study APK found the pinned version and signer, refused an unknown
activity, and opened the exact Zoom Workplace launcher. Both app variants
passed 373 unit tests, the fixture suite passed 27, and both APKs assembled.
All eight security gates and their fixture controls passed.

The Debug and Study suites passed 369 JVM tests each. The qualification suite
reported 27 passing tests, and both the Study and qualification APKs built.
All eight mobile security gates and the positive and negative fixture controls
passed on an isolated copy of tracked source. Removing the check that requires
Android to omit the account failed the new regression. Restoring the check
made all three focused Zoom tests pass.

The connected Pixel 9 API 36 emulator still had Chrome `133.0.6943.137` on 2026-12-03.
The public page check used that emulator. Probe delivery on a supported Chrome build
and participant test results are pending.

### Verification for this checkpoint

```bash
./apps/android/gradlew -p apps/android :fixtures:testQualificationUnitTest :fixtures:assembleQualification :fixtures:assembleDebug --offline --no-daemon
./apps/android/gradlew -p apps/android :app:testDebugUnitTest :app:testStudyUnitTest --offline --no-daemon
python3 tools/security-gates/run_gates.py .
python3 tools/security-gates/test_negative_fixtures.py
python3 tools/security-gates/test_positive_fixtures.py
```

Eight qualification regressions passed and both APKs assembled. The debug and study
app suites reported 75 passing tests each. The APK manifests showed a distinct
qualification package, the Android-bound service in that package alone and no network
permission in either APK. The roster's 28 labels and enrolled origins match the pinned
browser source, and local documentation links resolve.

The security gates and both fixture runners passed against an isolated copy of the
tracked source with this change applied. In a disposable copy, starting a new form
scope whenever Chrome repeated an origin caused the repeated-origin regression to fail.

## Checkpoints

1. **Qualify evidence without credentials.** Record the target phone, Android build,
   browser or app version, package and exact form. Start with Overleaf login and signup.
   Exercise a valid observation and an intentionally incorrect matcher or evidence case.
   Inventory first-party Android packages in parallel. Keep this work outside the study
   app's credential path.
2. **Qualify the first website.** Verify that the OS path authenticates the full request
   origin, including scheme, host and port, and identifies the intended form and fields.
   Standard Android Autofill's `webScheme` and `webDomain` expose scheme and domain.
   Study a separate privileged Credential Manager browser path if the target form
   invokes it and the browser supplies verified origin evidence. If no path meets the
   requirement, keep the site disabled and record the observed API limitation.
   Keep Chrome as the study browser. Once qualified, bind the verified request,
   form and field IDs to the protected one-use
   handoff and revalidate them before filling. Run disposable signup, confirmation
   and sign-in end to end. [Android Autofill web security](https://developer.android.com/reference/android/service/autofill/AutofillService#web-security) · [Android request origin fields](https://developer.android.com/reference/android/app/assist/AssistStructure.ViewNode#getWebDomain()) · [Credential Manager caller origin](https://developer.android.com/reference/androidx/credentials/provider/CallingAppInfo#getOrigin(java.lang.String))
3. **Qualify the first official Android app.** Confirm the publisher and package, and
   acquire the Android-reported signing evidence from the installed distribution.
   Reuse the existing DAL verifier with the exact HTTPS origin and
   `delegate_permission/common.get_login_creds`. Establish the evidence source, expiry,
   revocation and rotation policy before wiring any live credential release. Confirm
   activity and field mappings through the platform. Treat native and WebView forms
   according to the evidence each actually supplies. Android App Links routing alone
   conveys the separate `handle_all_urls` relation. [DAL relation definitions](https://developers.google.com/digital-asset-links/v1/relation-strings) · [Repository verifier](../upspa-assetlink-verifier/README.md)
4. **Complete the pilot and staged flows.** Qualify D&R and Gmail, then Spotify. Bind
   each identifier and password step to a fresh Android request and verify continued
   account selection. Review any association across origins before enabling release.
   Preserve manual submission and pending signup recovery. Independently review exact
   import and refresh before enabling them for participant accounts. [Mobile identity and storage rules](mobile-architecture.md#identity-and-derivation)
5. **Expand the matrix.** Add one verified service and surface at a time. Record
   website-only, app-only and unsupported cases, including published apps whose
   relevant forms hand off to the browser or use other authentication methods.
   Repeat qualification after material changes to the browser, app, signers or forms.

Each enablement goes through the real provider entry point. Verify a valid fill,
missing or conflicting identity, wrong scheme or port, mismatched signer or relation,
unexpected fields, account mismatch, cancellation, expiry and process death as applicable.
Bugs in one case must fail an isolated fault control without shipping the fault.
Record physical-device results separately from simulator or emulator observations.

The maintainer needs to settle new trust decisions before implementation depends on them.
These include acquiring and refreshing live association evidence, aliasing distinct
origins and any new browser identity mechanism. Existing Android release, storage and
request-binding rules apply throughout. [Repository architecture](mobile-architecture.md) · [Approved study build and verification](android-study-facilitator.md)
