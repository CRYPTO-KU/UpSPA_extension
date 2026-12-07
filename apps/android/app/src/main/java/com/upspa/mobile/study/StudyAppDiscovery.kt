package com.upspa.mobile.study

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.upspa.mobile.BuildConfig
import com.upspa.mobile.autofill.ADOBE_ORIGIN
import com.upspa.mobile.autofill.AMAZON_ORIGIN
import com.upspa.mobile.autofill.AMAZON_SHOPPING_PACKAGE
import com.upspa.mobile.autofill.AMAZON_SHOPPING_SIGNER
import com.upspa.mobile.autofill.AMAZON_SHOPPING_VERSION
import com.upspa.mobile.autofill.BILETINIAL_ORIGIN
import com.upspa.mobile.autofill.BOX_ORIGIN
import com.upspa.mobile.autofill.BOX_PACKAGE
import com.upspa.mobile.autofill.BOX_SIGNER
import com.upspa.mobile.autofill.BOX_VERSION
import com.upspa.mobile.autofill.DISCORD_ACTIVITY
import com.upspa.mobile.autofill.DISCORD_LAUNCHER
import com.upspa.mobile.autofill.DISCORD_ORIGIN
import com.upspa.mobile.autofill.DISCORD_PACKAGE
import com.upspa.mobile.autofill.DISCORD_SIGNER
import com.upspa.mobile.autofill.DISCORD_VERSION
import com.upspa.mobile.autofill.DR_ORIGIN
import com.upspa.mobile.autofill.DROPBOX_ORIGIN
import com.upspa.mobile.autofill.DROPBOX_PACKAGE
import com.upspa.mobile.autofill.DROPBOX_SIGNER
import com.upspa.mobile.autofill.DROPBOX_VERSION
import com.upspa.mobile.autofill.EBAY_ORIGIN
import com.upspa.mobile.autofill.EBAY_PACKAGE
import com.upspa.mobile.autofill.EBAY_SIGNER
import com.upspa.mobile.autofill.EBAY_VERSION
import com.upspa.mobile.autofill.EPIC_GAMES_ORIGIN
import com.upspa.mobile.autofill.FACEBOOK_LITE_ACTIVITY
import com.upspa.mobile.autofill.FACEBOOK_LITE_PACKAGE
import com.upspa.mobile.autofill.FACEBOOK_LITE_SIGNER
import com.upspa.mobile.autofill.FACEBOOK_LITE_VERSION
import com.upspa.mobile.autofill.FACEBOOK_ORIGIN
import com.upspa.mobile.autofill.FACEBOOK_PACKAGE
import com.upspa.mobile.autofill.FACEBOOK_SIGNER
import com.upspa.mobile.autofill.FACEBOOK_VERSION
import com.upspa.mobile.autofill.GOOGLE_ACCOUNT_ORIGIN
import com.upspa.mobile.autofill.INSTAGRAM_ORIGIN
import com.upspa.mobile.autofill.LINKEDIN_LOGIN_ACTIVITY
import com.upspa.mobile.autofill.LINKEDIN_ORIGIN
import com.upspa.mobile.autofill.LINKEDIN_PACKAGE
import com.upspa.mobile.autofill.LINKEDIN_SIGNER
import com.upspa.mobile.autofill.LINKEDIN_VERSION
import com.upspa.mobile.autofill.N11_ORIGIN
import com.upspa.mobile.autofill.N11_PACKAGE
import com.upspa.mobile.autofill.N11_SIGNER
import com.upspa.mobile.autofill.N11_VERSION
import com.upspa.mobile.autofill.NETFLIX_ORIGIN
import com.upspa.mobile.autofill.PROTON_ACCOUNT_ORIGIN
import com.upspa.mobile.autofill.PROTON_MAIL_PACKAGE
import com.upspa.mobile.autofill.QUORA_ORIGIN
import com.upspa.mobile.autofill.QUORA_PACKAGE
import com.upspa.mobile.autofill.QUORA_SIGNER
import com.upspa.mobile.autofill.QUORA_VERSION
import com.upspa.mobile.autofill.REDDIT_ORIGIN
import com.upspa.mobile.autofill.REDDIT_PACKAGE
import com.upspa.mobile.autofill.REDDIT_SIGNER
import com.upspa.mobile.autofill.REDDIT_VERSION_2026_48_1
import com.upspa.mobile.autofill.REDDIT_VERSION_2026_48_2
import com.upspa.mobile.autofill.SPOTIFY_ORIGIN
import com.upspa.mobile.autofill.SPOTIFY_PACKAGE
import com.upspa.mobile.autofill.SPOTIFY_SIGNER
import com.upspa.mobile.autofill.SPOTIFY_VERSION
import com.upspa.mobile.autofill.STUDY_FIXTURE_LABEL
import com.upspa.mobile.autofill.STUDY_FIXTURE_ORIGIN
import com.upspa.mobile.autofill.STUDY_FIXTURE_PACKAGE
import com.upspa.mobile.autofill.ZOOM_ORIGIN
import com.upspa.mobile.autofill.ZOOM_PACKAGE
import com.upspa.mobile.autofill.ZOOM_SIGNER
import com.upspa.mobile.autofill.ZOOM_VERSION
import com.upspa.mobile.autofill.hasQualifiedProtonMailPackage
import com.upspa.mobile.autofill.hasVerifiedFixtureForms
import com.upspa.mobile.autofill.matchesStudyFixtureSigner
import com.upspa.mobile.autofill.sha256Fingerprint
import com.upspa.mobile.autofill.studyFixtureSigner

internal data class StudyAppCandidate(
    val label: String,
    val origin: String,
    val launcherPackage: String,
    val launcherClass: String,
    val launchOnly: Boolean = false,
)

private val fixture = StudyAppCandidate(
    STUDY_FIXTURE_LABEL,
    STUDY_FIXTURE_ORIGIN,
    STUDY_FIXTURE_PACKAGE,
    "$STUDY_FIXTURE_PACKAGE.FixtureMenuActivity",
)

private val protonMail = StudyAppCandidate(
    "Proton Mail",
    PROTON_ACCOUNT_ORIGIN,
    PROTON_MAIL_PACKAGE,
    "$PROTON_MAIL_PACKAGE.RoutingActivity",
)

private data class PinnedStudyLauncher(
    val app: StudyAppCandidate,
    val version: Long,
    val signer: String,
    val aliasTarget: String? = null,
    val additionalVersions: Set<Long> = emptySet(),
)

// These identities authorize opening the publisher launchers. Autofill verifies its own destinations.
private val pinnedLaunchers = listOf(
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Gmail", GOOGLE_ACCOUNT_ORIGIN, GMAIL_PACKAGE,
            "$GMAIL_PACKAGE.ConversationListActivityGmail", launchOnly = true,
        ),
        65012164L,
        "f0fd6c5b410f25cb25c3b53346c8972fae30f8ee7411df910480ad6b2d60db83",
        aliasTarget = "$GMAIL_PACKAGE.ui.MailActivityGmail",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Zoom Workplace", ZOOM_ORIGIN, ZOOM_PACKAGE,
            "com.zipow.videobox.LauncherActivity",
        ),
        ZOOM_VERSION,
        ZOOM_SIGNER,
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Steam Mobile", "https://store.steampowered.com", "com.valvesoftware.android.steam.community",
            "com.valvesoftware.android.steam.community.MainActivity", launchOnly = true,
        ),
        10928360L,
        "5dff6b05761447a5bdf919ea88fc6fdf20d301e30b2315415c4d368ec0fbda45",
        additionalVersions = setOf(11248354L),
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Steam Chat", "https://store.steampowered.com", STEAM_CHAT_PACKAGE,
            "$STEAM_CHAT_PACKAGE.MainActivity", launchOnly = true,
        ),
        10167321L,
        "5dff6b05761447a5bdf919ea88fc6fdf20d301e30b2315415c4d368ec0fbda45",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Epic Games Store", EPIC_GAMES_ORIGIN, EPIC_GAMES_STORE_PACKAGE,
            "$EPIC_GAMES_STORE_PACKAGE.ui.MainActivity", launchOnly = true,
        ),
        50115L,
        "67699a6b3d315dee51536a67b4f1c6e7e2175f984b096bc2976e512d22940871",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Epic Games", EPIC_GAMES_ORIGIN, EPIC_GAMES_PACKAGE,
            "com.epicgames.portal.ui.MainActivity", launchOnly = true,
        ),
        3113L,
        "0cca73428a178651a02ba8d27bdfdab212c3186f6ab7040945c9a103e28850fb",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Spotify", SPOTIFY_ORIGIN, SPOTIFY_PACKAGE,
            "com.spotify.music.MainActivity", launchOnly = false,
        ),
        SPOTIFY_VERSION,
        SPOTIFY_SIGNER,
        aliasTarget = "com.spotify.music.SpotifyMainActivity",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Instagram", INSTAGRAM_ORIGIN, "com.instagram.android",
            "com.instagram.android.activity.MainTabActivity", launchOnly = true,
        ),
        386314341L,
        "3a10c50c18ba937506c2875e9047be74f8fd8b86fae2ff9feaa50a81fcb4c014",
        aliasTarget = "com.instagram.mainactivity.InstagramMainActivity",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Instagram Lite", INSTAGRAM_ORIGIN, INSTAGRAM_LITE_PACKAGE,
            "com.facebook.lite.MainActivity", launchOnly = true,
        ),
        1123078070L,
        "5f3e50f435583c9ae626302a71f7340044087a7e2c60adacfc254205a993e305",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Dropbox", DROPBOX_ORIGIN, DROPBOX_PACKAGE,
            "$DROPBOX_PACKAGE.activity.DropboxBrowser",
        ),
        DROPBOX_VERSION,
        DROPBOX_SIGNER,
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Box", BOX_ORIGIN, BOX_PACKAGE,
            "$BOX_PACKAGE.auth.AuthenticationActivity",
        ),
        BOX_VERSION,
        BOX_SIGNER,
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Amazon Shopping", AMAZON_ORIGIN, AMAZON_SHOPPING_PACKAGE,
            "com.amazon.mShop.home.HomeActivity",
        ),
        AMAZON_SHOPPING_VERSION,
        AMAZON_SHOPPING_SIGNER,
        aliasTarget = "com.amazon.mShop.splashscreen.StartupActivity",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "eBay", EBAY_ORIGIN, EBAY_PACKAGE,
            "$EBAY_PACKAGE.home.impl.main.MainActivity", launchOnly = true,
        ),
        EBAY_VERSION,
        EBAY_SIGNER,
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Adobe Acrobat Reader", ADOBE_ORIGIN, ACROBAT_READER_PACKAGE,
            "$ACROBAT_READER_PACKAGE.AdobeReader", launchOnly = true,
        ),
        1931242780L,
        "b6dd0562256487fcd6c98cde137858ef50d9adb9f9cd2f1ca58c5357efdf0faf",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Adobe Express", ADOBE_ORIGIN, ADOBE_EXPRESS_PACKAGE,
            "com.adobe.express.app.view.RoutingActivity", launchOnly = true,
        ),
        967L,
        "e0831db4e1b3c30c5bee1594388b662d447fe7f967212ec8a92db5a038efcfaf",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Reddit", REDDIT_ORIGIN, REDDIT_PACKAGE,
            "launcher.default", launchOnly = false,
        ),
        REDDIT_VERSION_2026_48_1,
        REDDIT_SIGNER,
        aliasTarget = "com.reddit.launch.main.MainActivity",
        additionalVersions = setOf(REDDIT_VERSION_2026_48_2),
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "LinkedIn", LINKEDIN_ORIGIN, LINKEDIN_PACKAGE,
            "com.linkedin.android.authenticator.LaunchActivityDefault", launchOnly = false,
        ),
        LINKEDIN_VERSION,
        LINKEDIN_SIGNER,
        aliasTarget = LINKEDIN_LOGIN_ACTIVITY,
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Facebook", FACEBOOK_ORIGIN, FACEBOOK_PACKAGE,
            "com.facebook.katana.LoginActivity", launchOnly = false,
        ),
        FACEBOOK_VERSION,
        FACEBOOK_SIGNER,
        aliasTarget = "com.facebook.katana.activity.FbMainTabActivity",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate("Facebook Lite", FACEBOOK_ORIGIN, FACEBOOK_LITE_PACKAGE, FACEBOOK_LITE_ACTIVITY),
        FACEBOOK_LITE_VERSION,
        FACEBOOK_LITE_SIGNER,
    ),
    PinnedStudyLauncher(
        StudyAppCandidate("Facebook Lite", FACEBOOK_ORIGIN, FACEBOOK_LITE_PACKAGE, FACEBOOK_LITE_ACTIVITY, launchOnly = true),
        517701969L,
        FACEBOOK_LITE_SIGNER,
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Quora", QUORA_ORIGIN, QUORA_PACKAGE,
            "$QUORA_PACKAGE.components.activities.LauncherActivity",
        ),
        QUORA_VERSION,
        QUORA_SIGNER,
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "GitHub", "https://github.com", "com.github.android",
            "com.github.android.main.MainActivity", launchOnly = true,
        ),
        958L,
        "df08c9f2d809189d9d506497c15745a7395a41536efb433e3aee1aedbe11b261",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "n11", N11_ORIGIN, N11_PACKAGE,
            "$N11_PACKAGE.activity.base.AppIconDefault", launchOnly = true,
        ),
        N11_VERSION,
        N11_SIGNER,
        aliasTarget = "$N11_PACKAGE.activity.base.SplashActivity",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "D&R", DR_ORIGIN, "tr.com.dr.android",
            "tr.com.dr.android.MainActivity", launchOnly = true,
        ),
        4420L,
        "2f89d81ab5c44dd6fc2f018e7a9c83bb59d831ca821c59fc439153c4db19fca8",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Biletinial", BILETINIAL_ORIGIN, "com.DijitalSahne.Biletinial",
            "com.pickaseat.pickaseatapp.MainActivity", launchOnly = true,
        ),
        534L,
        "6e04cda86b12b01ba1d9455c7b44fbccf842a5e20564d8c48fc7f91885ca2b37",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Jetpack", "https://wordpress.com", JETPACK_PACKAGE,
            "org.wordpress.android.ui.WPLaunchActivity", launchOnly = true,
        ),
        281030402L,
        "f2d7acc12614750009514a0932bf0b0aa9c11829a66e862ce4572bced344e76e",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "WordPress", "https://wordpress.com", "org.wordpress.android",
            "org.wordpress.android.ui.WPLaunchActivity", launchOnly = true,
        ),
        280030284L,
        "b026087f08da58ef18573241cc81107aa2aa9783a38051f6d6f0eb01544e146e",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Asana", "https://app.asana.com", ASANA_PACKAGE,
            "com.asana.ui.activities.LaunchActivity", launchOnly = true,
        ),
        26270201L,
        "86b99d70d3695c1708e53b10ee185b55a94e1ad0353f9e140192cb8f33bb9769",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Netflix", NETFLIX_ORIGIN, NETFLIX_PACKAGE,
            "com.netflix.mediaclient.ui.launch.UIWebViewActivity", launchOnly = true,
        ),
        74836L,
        "86e17577ebe94bd64ff61590651863fb5a2d125f405fcbbf76ba0fe483a31d91",
    ),
    PinnedStudyLauncher(
        StudyAppCandidate(
            "Discord", DISCORD_ORIGIN, DISCORD_PACKAGE, DISCORD_LAUNCHER,
        ),
        DISCORD_VERSION,
        DISCORD_SIGNER,
        aliasTarget = DISCORD_ACTIVITY,
    ),
).groupBy { it.app.launcherPackage }

private val launcherAliases = mapOf(
    fixture to null,
    protonMail to "$PROTON_MAIL_PACKAGE.MainActivity",
) + pinnedLaunchers.values.flatten().associate { it.app to it.aliasTarget }

/** Checks only explicitly approved packages and leaves the profile untouched. */
@Suppress("DEPRECATION")
internal fun discoverStudyApps(context: Context, savedOrigins: Collection<String>): List<StudyAppCandidate> {
    if (!BuildConfig.STUDY_BUILD || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return emptyList()
    val packages = context.packageManager
    val installedFixture = verifiedInstallation {
        installedStudyFixture(
            savedOrigins,
            BuildConfig.STUDY_FIXTURE_CERT_SHA256,
            packages::studyFixtureSigner,
            { packages.hasStudyLaunchRoute(fixture) },
            packages::hasVerifiedFixtureForms,
        )
    }
    val installedProtonMail = verifiedInstallation {
        installedStudyProtonMail(
            packages::hasQualifiedProtonMailPackage,
            { packages.hasStudyLaunchRoute(protonMail) },
        )
    }
    val installedLaunchers = pinnedLaunchers.keys.mapNotNull { packageName ->
        verifiedInstallation {
            val info = packages.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signer = info.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint()
            installedPinnedStudyLauncher(packageName, info.longVersionCode, signer) { packages.hasStudyLaunchRoute(it) }
        }
    }
    return listOfNotNull(installedFixture, installedProtonMail) + installedLaunchers
}

private fun verifiedInstallation(check: () -> StudyAppCandidate?): StudyAppCandidate? = try {
    check()
} catch (_: PackageManager.NameNotFoundException) {
    null
} catch (_: SecurityException) {
    null
}

/** Rechecks the exact signed route at the time of launch and sends no account data to it. */
internal fun launchStudyApp(context: Context, app: StudyAppCandidate): Boolean {
    if (app !in discoverStudyApps(context, emptyList())) return false
    // Start the selected app in its own task so the UpSPA launcher returns to the vault.
    val intent = studyLauncherIntent(app)
        .setComponent(ComponentName(app.launcherPackage, app.launcherClass))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

internal fun installedStudyFixture(
    savedOrigins: Collection<String>,
    expectedSigner: String,
    readSigner: () -> String?,
    hasLaunchRoute: () -> Boolean,
    hasVerifiedForms: (String) -> Boolean,
): StudyAppCandidate? {
    if (fixture.origin in savedOrigins || expectedSigner.isEmpty()) return null
    val signer = readSigner() ?: return null
    if (!matchesStudyFixtureSigner(expectedSigner, signer) || !hasLaunchRoute() || !hasVerifiedForms(signer)) {
        return null
    }
    return fixture
}

internal fun installedStudyProtonMail(
    qualifiedPackage: () -> Boolean,
    hasLaunchRoute: () -> Boolean,
): StudyAppCandidate? {
    if (!qualifiedPackage() || !hasLaunchRoute()) return null
    return protonMail
}

/** Qualifies only the launch route for the exact official APK examined during preflight. */
internal fun installedPinnedStudyLauncher(
    packageName: String,
    version: Long,
    currentSigner: String?,
    hasLaunchRoute: (StudyAppCandidate) -> Boolean,
): StudyAppCandidate? {
    val pinned = pinnedLaunchers[packageName]?.singleOrNull {
        version == it.version || version in it.additionalVersions
    } ?: return null
    return pinned.app.takeIf { currentSigner == pinned.signer && hasLaunchRoute(it) }
}

private fun studyLauncherIntent(app: StudyAppCandidate) = Intent(Intent.ACTION_MAIN)
    .addCategory(Intent.CATEGORY_LAUNCHER)
    .setPackage(app.launcherPackage)

@Suppress("DEPRECATION")
private fun PackageManager.hasStudyLaunchRoute(app: StudyAppCandidate): Boolean = queryIntentActivities(studyLauncherIntent(app), 0)
    .count { resolved ->
        val activity = resolved.activityInfo ?: return@count false
        matchesStudyLauncher(
            app,
            activity.packageName,
            activity.name,
            activity.targetActivity,
            activity.enabled && activity.applicationInfo.enabled,
            activity.exported,
        )
    } == 1

internal fun matchesStudyLauncher(
    app: StudyAppCandidate,
    packageName: String,
    className: String,
    aliasTarget: String?,
    enabled: Boolean,
    exported: Boolean,
): Boolean = app in launcherAliases && packageName == app.launcherPackage && className == app.launcherClass &&
    aliasTarget == launcherAliases[app] && enabled && exported
