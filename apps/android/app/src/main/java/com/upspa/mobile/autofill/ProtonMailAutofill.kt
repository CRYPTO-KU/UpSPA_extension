package com.upspa.mobile.autofill

import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi

internal const val PROTON_MAIL_PACKAGE = "ch.protonmail.android"
internal const val PROTON_ACCOUNT_ORIGIN = "https://account.proton.me"
internal const val PROTON_MAIL_VERSION = 19338L
internal const val PROTON_MAIL_SIGNER = "dcc9439ec1a6c6a8d0203f3423ee42bcc8b970628e53cb73a0393f398dd5b853"

private const val LOGIN_ACTIVITY = "me.proton.android.core.auth.presentation.login.LoginActivity"
private const val SIGNUP_ACTIVITY = "me.proton.android.core.auth.presentation.signup.SignUpActivity"

/** Limit this recipe to the publisher-signed release whose native forms were inspected. */
@RequiresApi(Build.VERSION_CODES.P)
internal fun PackageManager.protonMailPurpose(component: ComponentName): StudyFillPurpose? {
    if (component.packageName != PROTON_MAIL_PACKAGE) return null
    val purpose = when (component.className) {
        LOGIN_ACTIVITY -> StudyFillPurpose.SIGN_IN
        SIGNUP_ACTIVITY -> StudyFillPurpose.SIGN_UP
        else -> return null
    }
    val activity = getActivityInfo(component, 0)
    if (!activity.enabled || !activity.applicationInfo.enabled || activity.targetActivity != null ||
        activity.name != component.className || activity.packageName != PROTON_MAIL_PACKAGE
    ) return null
    return purpose.takeIf { hasQualifiedProtonMailPackage() }
}

@RequiresApi(Build.VERSION_CODES.P)
@Suppress("DEPRECATION")
internal fun PackageManager.hasQualifiedProtonMailPackage(): Boolean {
    val info = getPackageInfo(PROTON_MAIL_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = info.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint()
    return matchesProtonMailInstallation(info.longVersionCode, signer)
}

internal fun matchesProtonMailInstallation(version: Long, currentSigner: String?): Boolean =
    version == PROTON_MAIL_VERSION && currentSigner == PROTON_MAIL_SIGNER

/**
 * Proton's native Compose semantics declare username/email and password for sign-in,
 * and new password and confirmation together on the signup password screen.
 */
internal fun protonMailForm(purpose: StudyFillPurpose, result: FieldClassifier.Result): VerifiedStudyForm? {
    val fields = result.fields
    if (fields.size != 2 || fields.any { it.tier != 1 || it.htmlAutocomplete != null }) return null
    val (first, second) = fields
    if (second.hints != listOf("password") || second.role != FieldClassifier.Role.PASSWORD_CURRENT) return null

    val classified = when (purpose) {
        StudyFillPurpose.SIGN_IN -> {
            // The tested platform exported only emailAddress from Proton's combined identifier hint.
            val identifierHints = first.hints
            val expectedIdentifier = identifierHints == listOf("emailAddress") ||
                (identifierHints.size == 2 && identifierHints.toSet() == setOf("username", "emailAddress"))
            if (result.intent != FieldClassifier.ScreenIntent.LOGIN ||
                !expectedIdentifier ||
                first.role !in setOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.EMAIL)
            ) return null
            result
        }
        StudyFillPurpose.SIGN_UP -> {
            // This release's signup activity has one two-password screen. On the tested
            // Android version, Compose reported a generic password hint for both fields.
            val newPassword = first.hints == listOf("newPassword") && first.role == FieldClassifier.Role.PASSWORD_NEW
            val genericPassword =
                first.hints == listOf("password") && first.role == FieldClassifier.Role.PASSWORD_CURRENT
            if (!newPassword && !genericPassword) return null
            FieldClassifier.Result(
                fields.map { it.copy(role = FieldClassifier.Role.PASSWORD_NEW) },
                FieldClassifier.ScreenIntent.REGISTRATION,
            )
        }
        StudyFillPurpose.IDENTIFIER_ONLY, StudyFillPurpose.USERNAME_STEP, StudyFillPurpose.PASSWORD_STEP,
        StudyFillPurpose.CONFIRM_PASSWORD -> return null
    }
    return VerifiedStudyForm(StudyDestination(PROTON_ACCOUNT_ORIGIN, purpose), classified)
}
