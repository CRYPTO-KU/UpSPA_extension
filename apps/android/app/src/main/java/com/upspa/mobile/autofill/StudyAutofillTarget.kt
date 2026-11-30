package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.upspa.mobile.BuildConfig
import java.security.MessageDigest

internal const val STUDY_FIXTURE_ORIGIN = "https://study-fixture.upspa.invalid"
internal const val STUDY_FIXTURE_LABEL = "Study fixture"
internal const val STUDY_FIXTURE_PACKAGE = "com.upspa.mobile.fixtures"
private const val ORIGIN_METADATA = "$STUDY_FIXTURE_PACKAGE.STUDY_ORIGIN"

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
    "$STUDY_FIXTURE_PACKAGE.StudySignInActivity" to StudyForm(
        StudyFillPurpose.SIGN_IN,
        FieldClassifier.ScreenIntent.LOGIN,
        listOf(
            "login_username" to FieldClassifier.Role.USERNAME,
            "login_password" to FieldClassifier.Role.PASSWORD_CURRENT,
        ),
    ),
    "$STUDY_FIXTURE_PACKAGE.StudySignUpActivity" to StudyForm(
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
    if (component.packageName != STUDY_FIXTURE_PACKAGE || component.className !in studyForms) return null
    val packageManager = context.packageManager
    return try {
        val form = packageManager.verifiedFixtureForm(component, packageManager.studyFixtureSigner()) ?: return null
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

internal fun PackageManager.hasVerifiedFixtureForms(actualSigner: String?): Boolean =
    studyForms.keys.all { className ->
        verifiedFixtureForm(ComponentName(STUDY_FIXTURE_PACKAGE, className), actualSigner) != null
    }

private fun PackageManager.verifiedFixtureForm(component: ComponentName, actualSigner: String?): StudyForm? {
    val activity = getActivityInfo(component, PackageManager.GET_META_DATA)
    if (activity.name != component.className || activity.packageName != component.packageName ||
        !activity.enabled || !activity.applicationInfo.enabled || activity.exported || activity.targetActivity != null
    ) {
        return null
    }
    return studyFormForIdentity(
        activity.packageName,
        activity.name,
        activity.metaData?.getString(ORIGIN_METADATA),
        BuildConfig.STUDY_FIXTURE_CERT_SHA256,
        actualSigner,
    )
}

/** Permission and shape checks separated from Android PackageManager for regression tests. */
internal fun studyFormForIdentity(
    packageName: String,
    className: String,
    declaredOrigin: String?,
    expectedSigner: String,
    actualSigner: String?,
): StudyForm? {
    if (packageName != STUDY_FIXTURE_PACKAGE || declaredOrigin != STUDY_FIXTURE_ORIGIN) return null
    if (!matchesStudyFixtureSigner(expectedSigner, actualSigner)) return null
    return studyForms[className]
}

internal fun matchesStudyFixtureSigner(expected: String, actual: String?): Boolean =
    expected.length == 64 && expected.equals(actual, ignoreCase = true)

@Suppress("DEPRECATION")
internal fun PackageManager.studyFixtureSigner(): String? {
    val certificate = getPackageInfo(STUDY_FIXTURE_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
        .signingInfo?.apkContentsSigners?.singleOrNull() ?: return null
    return MessageDigest.getInstance("SHA-256").digest(certificate.toByteArray())
        .joinToString("") { "%02x".format(it) }
}

private fun AssistStructure.ViewNode.hasOnlyNativeNodes(): Boolean {
    if (webDomain != null || htmlInfo != null || className == "android.webkit.WebView" ||
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && webScheme != null)
    ) return false
    return (0 until childCount).all { getChildAt(it).hasOnlyNativeNodes() }
}
