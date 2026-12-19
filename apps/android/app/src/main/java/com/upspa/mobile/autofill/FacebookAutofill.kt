package com.upspa.mobile.autofill

import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi

internal const val FACEBOOK_PACKAGE = "com.facebook.katana"
internal const val FACEBOOK_ORIGIN = "https://www.facebook.com"
internal const val FACEBOOK_VERSION = 707827228L
internal const val FACEBOOK_SIGNER = "911d604446084ca7f4760b775bfc160fa8702441240a7258645d7a72c4312d27"
private const val FACEBOOK_LOGIN_ACTIVITY = "com.facebook.bloks.facebook.loggedout.FbExperimentalLoggedOutBloksActivity"
private const val FACEBOOK_LOGIN_PERMISSION = "com.facebook.permission.prod.FB_APP_COMMUNICATION"

@RequiresApi(Build.VERSION_CODES.P)
@Suppress("DEPRECATION")
internal fun PackageManager.hasQualifiedFacebookLogin(component: ComponentName): Boolean {
    if (component.packageName != FACEBOOK_PACKAGE || component.className != FACEBOOK_LOGIN_ACTIVITY) return false
    val activity = getActivityInfo(component, 0)
    if (!matchesFacebookLoginActivity(
            activity.packageName, activity.name, activity.enabled, activity.applicationInfo.enabled,
            activity.exported, activity.targetActivity, activity.permission,
        )
    ) return false

    val info = getPackageInfo(FACEBOOK_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = info.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint()
    return matchesFacebookInstallation(info.packageName, info.longVersionCode, signer)
}

internal fun matchesFacebookLoginActivity(
    packageName: String,
    className: String,
    activityEnabled: Boolean,
    applicationEnabled: Boolean,
    exported: Boolean,
    targetActivity: String?,
    permission: String?,
): Boolean = packageName == FACEBOOK_PACKAGE && className == FACEBOOK_LOGIN_ACTIVITY &&
    activityEnabled && applicationEnabled && !exported && targetActivity == null &&
    permission == FACEBOOK_LOGIN_PERMISSION

internal fun matchesFacebookInstallation(packageName: String, version: Long, currentSigner: String?): Boolean =
    packageName == FACEBOOK_PACKAGE && version == FACEBOOK_VERSION && currentSigner == FACEBOOK_SIGNER

/** Matches the native, paired existing-profile login on the measured Play release. */
internal fun facebookSignInForm(result: FieldClassifier.Result): VerifiedStudyForm? {
    val fields = result.fields
    if (result.intent != FieldClassifier.ScreenIntent.LOGIN || fields.size != 2 ||
        fields.any { it.tier != 1 || it.htmlAutocomplete != null }
    ) return null

    val (identifier, password) = fields
    if (identifier.role != FieldClassifier.Role.EMAIL || identifier.passwordInput ||
        identifier.hints != listOf("emailAddress") || password.role != FieldClassifier.Role.PASSWORD_CURRENT ||
        !password.passwordInput || password.hints != listOf("password", "passwordAuto")
    ) return null
    return VerifiedStudyForm(StudyDestination(FACEBOOK_ORIGIN, StudyFillPurpose.SIGN_IN), result)
}
