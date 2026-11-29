package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import com.upspa.mobile.BuildConfig
import java.security.MessageDigest

internal const val STUDY_FIXTURE_ORIGIN = "https://study-fixture.upspa.invalid"
private const val FIXTURE_PACKAGE = "com.upspa.mobile.fixtures"
private const val ORIGIN_METADATA = "$FIXTURE_PACKAGE.STUDY_ORIGIN"

internal enum class StudyFillPurpose { SIGN_IN, SIGN_UP }

internal data class StudyDestination(val origin: String, val purpose: StudyFillPurpose)

internal data class VerifiedStudyForm(
    val destination: StudyDestination,
    val classified: FieldClassifier.Result,
)

internal data class StudyForm(
    val purpose: StudyFillPurpose,
    val intent: FieldClassifier.ScreenIntent,
    val fields: List<Pair<String, FieldClassifier.Role>>,
) {
    fun qualify(
        windows: Int,
        native: () -> Boolean,
        classify: () -> FieldClassifier.Result,
    ): VerifiedStudyForm? {
        if (windows != 1 || !native()) return null
        val result = classify()
        if (result.intent != intent || result.fields.map { it.debugKey to it.role } != fields) return null
        return VerifiedStudyForm(StudyDestination(STUDY_FIXTURE_ORIGIN, purpose), result)
    }
}

private val studyForms = mapOf(
    "$FIXTURE_PACKAGE.StudySignInActivity" to StudyForm(
        StudyFillPurpose.SIGN_IN,
        FieldClassifier.ScreenIntent.LOGIN,
        listOf(
            "login_username" to FieldClassifier.Role.USERNAME,
            "login_password" to FieldClassifier.Role.PASSWORD_CURRENT,
        ),
    ),
    "$FIXTURE_PACKAGE.StudySignUpActivity" to StudyForm(
        StudyFillPurpose.SIGN_UP,
        FieldClassifier.ScreenIntent.REGISTRATION,
        listOf(
            "registration_email" to FieldClassifier.Role.EMAIL,
            "registration_new_password" to FieldClassifier.Role.PASSWORD_NEW,
            "registration_confirm_password" to FieldClassifier.Role.PASSWORD_NEW,
        ),
    ),
)

/** Only the pinned native fixture is qualified here. Public web origins require full OS evidence. */
internal fun verifyStudyForm(
    context: Context,
    structure: AssistStructure,
): VerifiedStudyForm? {
    // API 31 added an authentication result that the framework fills once without caching.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val component = structure.activityComponent ?: return null
    if (component.packageName != FIXTURE_PACKAGE || component.className !in studyForms) return null
    val packageManager = context.packageManager
    return try {
        val activity = packageManager.getActivityInfo(component, PackageManager.GET_META_DATA)
        if (activity.exported || activity.targetActivity != null) return null
        val form = studyFormForIdentity(
            component.packageName,
            component.className,
            activity.metaData?.getString(ORIGIN_METADATA),
            BuildConfig.STUDY_FIXTURE_CERT_SHA256,
            packageManager.fixtureSigner()?.sha256(),
        ) ?: return null
        form.qualify(
            structure.windowNodeCount,
            native = { structure.getWindowNodeAt(0).rootViewNode.hasOnlyNativeNodes() },
            classify = { FieldClassifier.classify(structure) },
        )
    } catch (_: PackageManager.NameNotFoundException) {
        null
    } catch (_: SecurityException) {
        null
    }
}

/** Permission and shape checks separated from Android PackageManager for regression tests. */
internal fun studyFormForIdentity(
    packageName: String,
    className: String,
    declaredOrigin: String?,
    expectedSigner: String,
    actualSigner: String?,
): StudyForm? {
    if (packageName != FIXTURE_PACKAGE || declaredOrigin != STUDY_FIXTURE_ORIGIN) return null
    if (expectedSigner.length != 64 || !expectedSigner.equals(actualSigner, ignoreCase = true)) {
        return null
    }
    return studyForms[className]
}

@Suppress("DEPRECATION")
private fun PackageManager.fixtureSigner(): Signature? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        getPackageInfo(FIXTURE_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
            .signingInfo?.apkContentsSigners?.singleOrNull()
    } else {
        getPackageInfo(FIXTURE_PACKAGE, PackageManager.GET_SIGNATURES).signatures?.singleOrNull()
    }

private fun Signature.sha256(): String = MessageDigest.getInstance("SHA-256")
    .digest(toByteArray()).joinToString("") { "%02x".format(it) }

private fun AssistStructure.ViewNode.hasOnlyNativeNodes(): Boolean {
    if (webDomain != null || htmlInfo != null || className == "android.webkit.WebView" ||
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && webScheme != null)
    ) return false
    return (0 until childCount).all { getChildAt(it).hasOnlyNativeNodes() }
}
