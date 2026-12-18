package com.upspa.mobile.study

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.upspa.mobile.autofill.APPLE_ACCOUNT_ORIGIN
import com.upspa.mobile.autofill.BOX_ORIGIN
import com.upspa.mobile.autofill.DROPBOX_ORIGIN
import com.upspa.mobile.autofill.EPIC_GAMES_ORIGIN
import com.upspa.mobile.autofill.GOOGLE_ACCOUNT_ORIGIN
import com.upspa.mobile.autofill.STUDY_CHROME_PACKAGE

private const val AMAZON_KDP_ACCOUNT_ENTRY = "https://kdp.amazon.com/signup"
private const val UNQUALIFIED_FORM_NOTICE = "UpSPA cannot fill this website's forms yet. Use this link only to check the form."

internal enum class StudyWebsiteAction(val label: String) {
    SIGN_IN("Open sign-in in Chrome"),
    SIGN_UP("Open signup in Chrome"),
    PASSWORD_SETTINGS("Open account settings in Chrome"),
}

internal data class StudyWebsite(
    val id: String,
    val label: String,
    val loginUrl: String,
    val signupUrl: String? = null,
    val passwordSettingsUrl: String? = null,
    val detectionOnly: Boolean = false,
    val signupRequiresDesktop: Boolean = false,
    val signInRequiresDesktop: Boolean = false,
    /** The route opens for investigation, but no Autofill recipe accepts its forms. */
    val formsUnqualified: Boolean = false,
) {
    val signupInstructions: String?
        get() = when {
            formsUnqualified -> UNQUALIFIED_FORM_NOTICE
            id == "google" && signupRequiresDesktop ->
                "Turn on Desktop site in Chrome, reopen signup, then tap the Confirm password field to show UpSPA."
            signupRequiresDesktop -> "Turn on Desktop site in Chrome, then open signup again."
            id == "github" -> "Choose Create an account on the GitHub sign-in page."
            id == "adobe" -> "Choose Create a free account on Adobe Acrobat's page."
            id == "epicgames" -> "Choose Sign Up, complete the age check, then choose Continue with email."
            id == "asana" -> "Verify your email on Asana. Touch and hold the password field, then tap Autofill."
            id == "reddit" -> "Verify your email on Reddit, then open UpSPA on the username and password screen."
            id == "quora" -> "Choose Sign up with email and verify the code from Quora. Touch and hold the password field, then tap Autofill."
            id == "n11" -> "If you delete the filled password, touch and hold the password field, then tap Autofill to fill it again."
            id == "spotify" -> "Enter your email and tap Next. Open UpSPA on the Create a password screen."
            id == "netflix" -> "Follow Netflix’s signup steps to the Create a password screen, then open UpSPA."
            id == "steam" -> "Complete Steam’s CAPTCHA and email verification. Use UpSPA on the signup password form."
            id == "wordpress" ->
                "Confirm your email on WordPress.com. Then open account settings in Chrome and set your WordPress password there."
            else -> null
        }

    val signInInstructions: String?
        get() = when {
            formsUnqualified -> UNQUALIFIED_FORM_NOTICE
            signInRequiresDesktop -> "Turn on Desktop site in Chrome, then open sign-in again."
            id == "apple" -> "Sign in with your Apple Account on Apple Developer."
            id == "instagram" -> "Turn off Desktop site in Chrome for Instagram sign-in."
            id == "adobe" -> "Use UpSPA to fill your saved email. Complete the remaining sign-in steps on Adobe."
            id == "amazon" -> "Choose Sign in with your Amazon login on the KDP page, then tap the password field to use UpSPA."
            id == "netflix" -> "Use UpSPA to fill your saved email. Complete the remaining sign-in steps on Netflix."
            id == "ebay" -> "Use UpSPA to fill your saved email or username. Enter your password yourself on eBay."
            id == "n11" ->
                "Use UpSPA to fill your saved email, then tap Giriş Yap. Use UpSPA again when the password field appears."
            id == "asana" || id == "epicgames" ->
                "Continue with your email. In UpSPA, confirm the same saved email on the password screen."
            id == "wordpress" -> "Continue with your username or email. Confirm the same saved account in UpSPA on the password screen."
            id == "spotify" -> "Continue with your email and choose Log in with a password. Touch and hold the password field, then tap Autofill."
            else -> null
        }

    fun urlFor(action: StudyWebsiteAction): String? {
        if (detectionOnly) return null
        return when (action) {
            StudyWebsiteAction.SIGN_IN -> loginUrl
            StudyWebsiteAction.SIGN_UP -> signupUrl
            StudyWebsiteAction.PASSWORD_SETTINGS -> passwordSettingsUrl
        }
    }
}

/**
 * Browser-study navigation destinations, with publisher routes for qualified Android forms.
 * Entries marked [StudyWebsite.formsUnqualified] are Android additions still under investigation.
 * Opening a route conveys no evidence that a subsequent Autofill request came from it.
 */
internal val studyWebsites = listOf(
    StudyWebsite(
        id = "google",
        label = "Google / Gmail",
        loginUrl = "$GOOGLE_ACCOUNT_ORIGIN/signin",
        signupUrl = "$GOOGLE_ACCOUNT_ORIGIN/signup",
        passwordSettingsUrl = "https://myaccount.google.com/signinoptions/password",
        signupRequiresDesktop = true,
    ),
    StudyWebsite(
        id = "apple",
        label = "Apple Account / iCloud",
        loginUrl = "https://developer.apple.com/account",
        signupUrl = "$APPLE_ACCOUNT_ORIGIN/account",
        passwordSettingsUrl = "$APPLE_ACCOUNT_ORIGIN/account/manage",
    ),
    StudyWebsite(
        id = "facebook",
        label = "Facebook",
        loginUrl = "https://www.facebook.com/login/",
        signupUrl = "https://www.facebook.com/r.php",
        passwordSettingsUrl = "https://www.facebook.com/settings?tab=security",
        signupRequiresDesktop = true,
        signInRequiresDesktop = true,
    ),
    StudyWebsite(
        id = "instagram",
        label = "Instagram",
        loginUrl = "https://www.instagram.com/accounts/login/",
        signupUrl = "https://www.instagram.com/accounts/emailsignup/",
        passwordSettingsUrl = "https://www.instagram.com/accounts/password/change/",
        signupRequiresDesktop = true,
    ),
    StudyWebsite(
        id = "overleaf",
        label = "Overleaf",
        loginUrl = "https://www.overleaf.com/login",
        signupUrl = "https://www.overleaf.com/register",
        passwordSettingsUrl = "https://www.overleaf.com/user/settings",
    ),
    StudyWebsite(
        id = "linkedin",
        label = "LinkedIn",
        loginUrl = "https://www.linkedin.com/uas/connect/user-signin",
        signupUrl = "https://www.linkedin.com/signup",
        passwordSettingsUrl = "https://www.linkedin.com/psettings/change-password",
        signupRequiresDesktop = true,
    ),
    StudyWebsite(
        id = "github",
        label = "GitHub",
        loginUrl = "https://github.com/login",
        signupUrl = "https://github.com/login",
        passwordSettingsUrl = "https://github.com/settings/security",
    ),
    StudyWebsite(
        id = "n11",
        label = "n11",
        loginUrl = "https://www.n11.com/giris-yap",
        signupUrl = "https://www.n11.com/uye-ol",
    ),
    StudyWebsite(
        id = "biletinial",
        label = "Biletinial",
        loginUrl = "https://biletinial.com/tr-tr/WebLogin",
        signupUrl = "https://biletinial.com/tr-tr/WebLogin/Register?lang=tr",
        passwordSettingsUrl = "https://biletinial.com/tr-tr/WebLogin/ChangePassword",
    ),
    StudyWebsite(
        id = "stackoverflow",
        label = "Stack Overflow",
        loginUrl = "https://stackoverflow.com/users/login",
        signupUrl = "https://stackoverflow.com/users/signup",
        passwordSettingsUrl = "https://stackoverflow.com/users/account-info",
    ),
    StudyWebsite(
        id = "reddit",
        label = "Reddit",
        loginUrl = "https://www.reddit.com/login/",
        signupUrl = "https://www.reddit.com/register/",
        passwordSettingsUrl = "https://www.reddit.com/settings/account",
    ),
    StudyWebsite(
        id = "discord",
        label = "Discord",
        loginUrl = "https://discord.com/login",
        signupUrl = "https://discord.com/register",
        passwordSettingsUrl = "https://discord.com/channels/@me",
    ),
    StudyWebsite(
        id = "zoom",
        label = "Zoom",
        loginUrl = "https://zoom.us/signin",
        signupUrl = "https://zoom.us/signup",
        passwordSettingsUrl = "https://zoom.us/profile",
    ),
    StudyWebsite(
        id = "dropbox",
        label = "Dropbox",
        loginUrl = "$DROPBOX_ORIGIN/login",
        signupUrl = "$DROPBOX_ORIGIN/register",
        passwordSettingsUrl = "$DROPBOX_ORIGIN/account/security",
    ),
    StudyWebsite(
        id = "box",
        label = "Box",
        loginUrl = "$BOX_ORIGIN/login/popup",
        signupUrl = "https://account.box.com/signup/n/personal?tc=annual",
        passwordSettingsUrl = "https://account.box.com/account",
    ),
    StudyWebsite(
        id = "adobe",
        label = "Adobe",
        loginUrl = "https://auth.services.adobe.com/en_US/deeplink.html#/signin",
        signupUrl = "https://acrobat.adobe.com/",
        passwordSettingsUrl = "https://account.adobe.com/security",
    ),
    StudyWebsite(
        id = "spotify",
        label = "Spotify",
        loginUrl = "https://accounts.spotify.com/login",
        signupUrl = "https://www.spotify.com/signup",
        passwordSettingsUrl = "https://www.spotify.com/account/change-password/",
    ),
    StudyWebsite(
        id = "netflix",
        label = "Netflix",
        loginUrl = "https://www.netflix.com/login",
        signupUrl = "https://www.netflix.com/signup/regform",
        passwordSettingsUrl = "https://www.netflix.com/password",
    ),
    StudyWebsite(
        id = "amazon",
        label = "Amazon",
        loginUrl = AMAZON_KDP_ACCOUNT_ENTRY,
        signupUrl = AMAZON_KDP_ACCOUNT_ENTRY,
        passwordSettingsUrl = "https://www.amazon.com/ap/cnep",
    ),
    StudyWebsite(
        id = "ebay",
        label = "eBay",
        loginUrl = "https://signin.ebay.com/",
        signupUrl = "https://signup.ebay.com/pa/crte",
        passwordSettingsUrl = "https://accountsettings.ebay.com/profile",
    ),
    StudyWebsite(
        id = "dr",
        label = "D&R",
        loginUrl = "https://www.dr.com.tr/login",
        signupUrl = "https://www.dr.com.tr/uyeol",
        passwordSettingsUrl = "https://www.dr.com.tr/sifredegistir",
    ),
    StudyWebsite(
        id = "proton",
        label = "Proton Mail",
        loginUrl = "https://account.proton.me/login",
        signupUrl = "https://account.proton.me/mail/signup",
        passwordSettingsUrl = "https://account.proton.me/u/0/mail/security",
    ),
    StudyWebsite(
        id = "wordpress",
        label = "WordPress.com",
        loginUrl = "https://wordpress.com/log-in",
        signupUrl = "https://wordpress.com/start/account/user/",
        passwordSettingsUrl = "https://my.wordpress.com/me/security/password",
    ),
    StudyWebsite(
        id = "edevlet",
        label = "Turkey e-Devlet",
        loginUrl = "https://giris.turkiye.gov.tr/Giris/gir",
        detectionOnly = true,
    ),
    StudyWebsite(
        id = "quora",
        label = "Quora",
        loginUrl = "https://www.quora.com/login",
        signupUrl = "https://www.quora.com/",
        passwordSettingsUrl = "https://www.quora.com/settings",
    ),
    StudyWebsite(
        id = "steam",
        label = "Steam",
        loginUrl = "https://store.steampowered.com/login/",
        signupUrl = "https://store.steampowered.com/join/",
        passwordSettingsUrl = "https://store.steampowered.com/account/",
    ),
    StudyWebsite(
        id = "epicgames",
        label = "Epic Games",
        loginUrl = "$EPIC_GAMES_ORIGIN/id/login",
        signupUrl = "$EPIC_GAMES_ORIGIN/id/login",
        passwordSettingsUrl = "$EPIC_GAMES_ORIGIN/account/password",
    ),
    StudyWebsite(
        id = "asana",
        label = "Asana",
        loginUrl = "https://app.asana.com/-/login",
        signupUrl = "https://asana.com/create-account",
        passwordSettingsUrl = "https://app.asana.com/-/profile_settings",
    ),
    StudyWebsite(
        id = "microsoft",
        label = "Microsoft / Outlook",
        loginUrl = "https://login.live.com/",
        signupUrl = "https://signup.live.com/signup",
        formsUnqualified = true,
    ),
    StudyWebsite(
        id = "canva",
        label = "Canva",
        loginUrl = "https://www.canva.com/login",
        signupUrl = "https://www.canva.com/signup",
        formsUnqualified = true,
    ),
    StudyWebsite(
        id = "booking",
        label = "Booking.com",
        loginUrl = "https://account.booking.com/sign-in",
        signupUrl = "https://account.booking.com/register",
        formsUnqualified = true,
    ),
)

internal fun studyWebsiteUrl(websiteId: String, action: StudyWebsiteAction): String? =
    studyWebsites.firstOrNull { it.id == websiteId }?.urlFor(action)

internal fun openStudyWebsite(context: Context, websiteId: String, action: StudyWebsiteAction): Boolean {
    val url = studyWebsiteUrl(websiteId, action) ?: return false
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        .addCategory(Intent.CATEGORY_BROWSABLE)
        .setPackage(STUDY_CHROME_PACKAGE)
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
