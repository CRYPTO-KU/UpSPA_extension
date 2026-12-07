package com.upspa.mobile.autofill

import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi

internal const val REDDIT_PACKAGE = "com.reddit.frontpage"
internal const val REDDIT_ORIGIN = "https://www.reddit.com"
internal const val REDDIT_VERSION_2026_48_1 = 2648030L
internal const val REDDIT_VERSION_2026_48_2 = 2648040L
internal const val REDDIT_SIGNER = "970b91143813b4c9d5f3634f672c9fcaa5621b4efaaedafd6c235cbbb869736f"
private const val REDDIT_LOGIN_ACTIVITY = "com.reddit.auth.login.screen.AuthActivityKt"

@RequiresApi(Build.VERSION_CODES.P)
@Suppress("DEPRECATION")
internal fun PackageManager.hasQualifiedRedditLogin(component: ComponentName): Boolean {
    if (component.packageName != REDDIT_PACKAGE || component.className != REDDIT_LOGIN_ACTIVITY) return false
    val activity = getActivityInfo(component, 0)
    if (!matchesRedditLoginActivity(
            activity.packageName, activity.name, activity.enabled, activity.applicationInfo.enabled,
            activity.exported, activity.targetActivity,
        )
    ) return false

    val info = getPackageInfo(REDDIT_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = info.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint()
    return matchesRedditInstallation(info.packageName, info.longVersionCode, signer)
}

internal fun matchesRedditLoginActivity(
    packageName: String,
    className: String,
    activityEnabled: Boolean,
    applicationEnabled: Boolean,
    exported: Boolean,
    targetActivity: String?,
): Boolean = packageName == REDDIT_PACKAGE && className == REDDIT_LOGIN_ACTIVITY &&
    activityEnabled && applicationEnabled && exported && targetActivity == null

internal fun matchesRedditInstallation(packageName: String, version: Long, currentSigner: String?): Boolean =
    packageName == REDDIT_PACKAGE && (version == REDDIT_VERSION_2026_48_1 || version == REDDIT_VERSION_2026_48_2) &&
        currentSigner == REDDIT_SIGNER

/** Matches the observed native sign-in fields after the caller verifies the app and native window. */
internal fun redditSignInForm(result: FieldClassifier.Result): VerifiedStudyForm? {
    val fields = result.fields
    if (result.intent != FieldClassifier.ScreenIntent.LOGIN || fields.size != 2 ||
        fields.any { it.tier != 1 || it.htmlAutocomplete != null }
    ) return null

    val (password, identifier) = fields
    if (password.role != FieldClassifier.Role.PASSWORD_CURRENT || !password.passwordInput ||
        password.hints != listOf("password") || identifier.role != FieldClassifier.Role.USERNAME ||
        identifier.passwordInput || identifier.hints != listOf("username", "emailAddress")
    ) return null
    return VerifiedStudyForm(StudyDestination(REDDIT_ORIGIN, StudyFillPurpose.SIGN_IN), result)
}
