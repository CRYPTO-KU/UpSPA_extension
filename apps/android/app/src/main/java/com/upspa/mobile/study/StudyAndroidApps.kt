package com.upspa.mobile.study

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.upspa.mobile.autofill.AMAZON_SHOPPING_PACKAGE
import com.upspa.mobile.autofill.BOX_PACKAGE
import com.upspa.mobile.autofill.DISCORD_PACKAGE
import com.upspa.mobile.autofill.DROPBOX_PACKAGE
import com.upspa.mobile.autofill.EBAY_PACKAGE
import com.upspa.mobile.autofill.FACEBOOK_LITE_PACKAGE
import com.upspa.mobile.autofill.FACEBOOK_PACKAGE
import com.upspa.mobile.autofill.LINKEDIN_PACKAGE
import com.upspa.mobile.autofill.N11_PACKAGE
import com.upspa.mobile.autofill.QUORA_PACKAGE
import com.upspa.mobile.autofill.REDDIT_PACKAGE
import com.upspa.mobile.autofill.STUDY_CHROME_PACKAGE
import com.upspa.mobile.study.StudyWebsiteAction.PASSWORD_SETTINGS
import com.upspa.mobile.study.StudyWebsiteAction.SIGN_IN
import com.upspa.mobile.study.StudyWebsiteAction.SIGN_UP

internal const val EPIC_GAMES_PACKAGE = "com.epicgames.ega"
internal const val EPIC_GAMES_STORE_PACKAGE = "com.epicgames.portal"
internal const val ACROBAT_READER_PACKAGE = "com.adobe.reader"
internal const val ADOBE_EXPRESS_PACKAGE = "com.adobe.spark.post"
internal const val INSTAGRAM_LITE_PACKAGE = "com.instagram.lite"
internal const val GMAIL_PACKAGE = "com.google.android.gm"
internal const val JETPACK_PACKAGE = "com.jetpack.android"
internal const val ASANA_PACKAGE = "com.asana.app"
internal const val NETFLIX_PACKAGE = "com.netflix.mediaclient"
internal const val STEAM_CHAT_PACKAGE = "com.valvesoftware.android.steam.friendsui"
private const val GOOGLE_PLAY_PACKAGE = "com.android.vending"

internal enum class StudyAndroidAppStatus(val label: String) {
    PUBLISHER_LISTING("Publisher listing"),
    QUALIFIED_RELEASE("Autofill on qualified release"),
    CHROME_SIGN_IN("Sign in with UpSPA in Chrome"),
    CHROME_SIGN_UP_AND_SIGN_IN("Sign up and sign in with UpSPA in Chrome"),
    CHROME_SIGN_IN_VIA_STORE("Steam Store Autofill in Chrome"),
    NATIVE_SIGN_IN("Sign in with UpSPA"),
    VERIFIED_LAUNCHER("Verified launcher on approved release"),
    DETECTION_ONLY("Detection only"),
}

internal data class StudyAndroidAppRelease(
    val id: String,
    val packageName: String,
    val label: String,
    val publisherUrl: String,
    val publisherLabel: String,
    val opensInPlayStore: Boolean = false,
)

internal data class StudyAndroidService(
    val id: String,
    val label: String,
    val status: StudyAndroidAppStatus,
    val releases: List<StudyAndroidAppRelease>,
    val websiteActions: List<StudyWebsiteAction>,
)

private val chromeAccountActions = listOf(SIGN_UP, SIGN_IN)

/** Public distribution links. Installed Autofill eligibility is checked by StudyAppDiscovery. */
internal val studyAndroidServices = listOf(
    androidService(
        "google",
        playRelease("Gmail", GMAIL_PACKAGE),
        status = StudyAndroidAppStatus.VERIFIED_LAUNCHER,
        websiteActions = listOf(SIGN_UP),
    ),
    androidService(
        "facebook",
        playRelease("Facebook", FACEBOOK_PACKAGE),
        playRelease("Facebook Lite", FACEBOOK_LITE_PACKAGE),
        status = StudyAndroidAppStatus.QUALIFIED_RELEASE,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "instagram",
        playRelease("Instagram", "com.instagram.android"),
        playRelease("Instagram Lite", INSTAGRAM_LITE_PACKAGE),
        status = StudyAndroidAppStatus.VERIFIED_LAUNCHER,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "linkedin",
        playRelease("LinkedIn", LINKEDIN_PACKAGE),
        status = StudyAndroidAppStatus.QUALIFIED_RELEASE,
        websiteActions = listOf(SIGN_UP),
    ),
    androidService(
        "github",
        playRelease("GitHub", "com.github.android"),
        status = StudyAndroidAppStatus.CHROME_SIGN_IN,
        websiteActions = listOf(SIGN_UP),
    ),
    androidService(
        "n11",
        playRelease("n11", N11_PACKAGE),
        status = StudyAndroidAppStatus.VERIFIED_LAUNCHER,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "biletinial",
        playRelease("Biletinial", "com.DijitalSahne.Biletinial"),
        status = StudyAndroidAppStatus.VERIFIED_LAUNCHER,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "reddit",
        playRelease("Reddit", REDDIT_PACKAGE),
        status = StudyAndroidAppStatus.QUALIFIED_RELEASE,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "discord",
        playRelease("Discord", DISCORD_PACKAGE),
        status = StudyAndroidAppStatus.QUALIFIED_RELEASE,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "zoom",
        playRelease("Zoom Workplace", "us.zoom.videomeetings"),
        StudyAndroidAppRelease(
            id = "zoom-direct",
            packageName = "us.zoom.videomeetings",
            label = "Zoom Workplace",
            publisherUrl = "https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0060407",
            publisherLabel = "Zoom website",
        ),
        status = StudyAndroidAppStatus.QUALIFIED_RELEASE,
    ),
    androidService(
        "dropbox",
        playRelease("Dropbox", DROPBOX_PACKAGE),
        status = StudyAndroidAppStatus.QUALIFIED_RELEASE,
        websiteActions = listOf(SIGN_UP),
    ),
    androidService(
        "box",
        playRelease("Box", BOX_PACKAGE),
        status = StudyAndroidAppStatus.QUALIFIED_RELEASE,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "adobe",
        playRelease("Adobe Acrobat Reader", ACROBAT_READER_PACKAGE),
        playRelease("Adobe Express", ADOBE_EXPRESS_PACKAGE),
        StudyAndroidAppRelease(
            id = "acrobat-reader-direct",
            packageName = ACROBAT_READER_PACKAGE,
            label = "Adobe Acrobat Reader",
            publisherUrl = "https://get.adobe.com/jp/reader/otherversions/",
            publisherLabel = "Adobe website",
        ),
        status = StudyAndroidAppStatus.VERIFIED_LAUNCHER,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "spotify",
        playRelease("Spotify", "com.spotify.music"),
        status = StudyAndroidAppStatus.QUALIFIED_RELEASE,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "netflix",
        playRelease("Netflix", NETFLIX_PACKAGE),
        status = StudyAndroidAppStatus.VERIFIED_LAUNCHER,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "amazon",
        playRelease("Amazon Shopping", AMAZON_SHOPPING_PACKAGE),
        status = StudyAndroidAppStatus.QUALIFIED_RELEASE,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "ebay",
        playRelease("eBay", EBAY_PACKAGE),
        status = StudyAndroidAppStatus.NATIVE_SIGN_IN,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "dr",
        playRelease("D&R", "tr.com.dr.android"),
        status = StudyAndroidAppStatus.VERIFIED_LAUNCHER,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "proton",
        playRelease("Proton Mail", "ch.protonmail.android"),
        status = StudyAndroidAppStatus.QUALIFIED_RELEASE,
    ),
    androidService(
        "wordpress",
        playRelease("Jetpack", JETPACK_PACKAGE),
        playRelease("WordPress", "org.wordpress.android"),
        StudyAndroidAppRelease(
            id = "jetpack-direct",
            packageName = JETPACK_PACKAGE,
            label = "Jetpack",
            publisherUrl = "https://github.com/wordpress-mobile/WordPress-Android/releases/tag/28.1",
            publisherLabel = "Automattic releases",
        ),
        status = StudyAndroidAppStatus.CHROME_SIGN_IN,
        websiteActions = listOf(SIGN_UP, PASSWORD_SETTINGS, SIGN_IN),
    ),
    androidService("edevlet", status = StudyAndroidAppStatus.DETECTION_ONLY),
    androidService(
        "quora",
        playRelease("Quora", QUORA_PACKAGE),
        status = StudyAndroidAppStatus.QUALIFIED_RELEASE,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "steam",
        playRelease("Steam", "com.valvesoftware.android.steam.community"),
        StudyAndroidAppRelease(
            id = "steam-direct",
            packageName = "com.valvesoftware.android.steam.community",
            label = "Steam Mobile",
            publisherUrl = "https://store.steampowered.com/mobile/?show=steamapp",
            publisherLabel = "Steam website",
        ),
        playRelease("Steam Chat", STEAM_CHAT_PACKAGE),
        StudyAndroidAppRelease(
            id = "steam-chat-direct",
            packageName = STEAM_CHAT_PACKAGE,
            label = "Steam Chat",
            publisherUrl = "https://store.steampowered.com/mobile/",
            publisherLabel = "Steam website",
        ),
        status = StudyAndroidAppStatus.CHROME_SIGN_IN_VIA_STORE,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "epicgames",
        playRelease("Epic Games", EPIC_GAMES_PACKAGE),
        StudyAndroidAppRelease(
            id = "epic-games-store",
            packageName = EPIC_GAMES_STORE_PACKAGE,
            label = "Epic Games Store",
            publisherUrl = "https://store.epicgames.com/mobile/android",
            publisherLabel = "Epic Games website",
        ),
        status = StudyAndroidAppStatus.CHROME_SIGN_UP_AND_SIGN_IN,
        websiteActions = chromeAccountActions,
    ),
    androidService(
        "asana",
        playRelease("Asana", ASANA_PACKAGE),
        status = StudyAndroidAppStatus.CHROME_SIGN_UP_AND_SIGN_IN,
        websiteActions = chromeAccountActions,
    ),
)

/** Navigation lookup for a package that StudyAppDiscovery has already verified. */
internal fun studyAndroidServiceForInstalledPackage(packageName: String): StudyAndroidService? =
    studyAndroidServices.singleOrNull { service -> service.releases.any { it.packageName == packageName } }

private fun androidService(
    id: String,
    vararg releases: StudyAndroidAppRelease,
    status: StudyAndroidAppStatus = StudyAndroidAppStatus.PUBLISHER_LISTING,
    websiteActions: List<StudyWebsiteAction> = emptyList(),
): StudyAndroidService = StudyAndroidService(
    id = id,
    label = studyWebsites.single { it.id == id }.label,
    status = status,
    releases = releases.toList(),
    websiteActions = websiteActions,
)

private fun playRelease(label: String, packageName: String): StudyAndroidAppRelease = StudyAndroidAppRelease(
    id = packageName,
    packageName = packageName,
    label = label,
    publisherUrl = "https://play.google.com/store/apps/details?id=$packageName",
    publisherLabel = "Google Play",
    opensInPlayStore = true,
)

private fun studyAndroidPublisherRelease(serviceId: String, releaseId: String): StudyAndroidAppRelease? {
    val service = studyAndroidServices.singleOrNull { it.id == serviceId } ?: return null
    if (service.status == StudyAndroidAppStatus.DETECTION_ONLY) return null
    return service.releases.singleOrNull { it.id == releaseId }
}

internal fun studyAndroidPublisherUrl(serviceId: String, releaseId: String): String? =
    studyAndroidPublisherRelease(serviceId, releaseId)?.publisherUrl

internal fun openStudyAndroidPublisher(
    serviceId: String,
    releaseId: String,
    launch: (url: String, packageName: String) -> Boolean,
): Boolean {
    val release = studyAndroidPublisherRelease(serviceId, releaseId) ?: return false
    return (release.opensInPlayStore && launch(release.publisherUrl, GOOGLE_PLAY_PACKAGE)) ||
        launch(release.publisherUrl, STUDY_CHROME_PACKAGE)
}

internal fun openStudyAndroidPublisher(context: Context, serviceId: String, releaseId: String): Boolean =
    openStudyAndroidPublisher(serviceId, releaseId) { url, packageName ->
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .setPackage(packageName)
        try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
