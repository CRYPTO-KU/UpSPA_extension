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
private const val MAX_STUDY_TREE_NODES = 512
private const val MAX_STUDY_TREE_DEPTH = 32

internal enum class StudyFillPurpose(val screenIntent: FieldClassifier.ScreenIntent) {
    SIGN_IN(FieldClassifier.ScreenIntent.LOGIN),
    SIGN_UP(FieldClassifier.ScreenIntent.REGISTRATION),
}

/** The exact enrolled HTTPS origin and operation authorized for this verified form. */
internal data class StudyDestination(val origin: String, val purpose: StudyFillPurpose)

internal data class VerifiedStudyForm(
    val destination: StudyDestination,
    val classified: FieldClassifier.Result,
    val chromeIdentity: ChromeStudyIdentity? = null,
)

internal data class StudyForm(
    val destination: StudyDestination,
    val fields: List<Pair<String, FieldClassifier.Role>>,
) {
    fun qualify(
        windows: Int,
        native: () -> Boolean,
        classify: () -> FieldClassifier.Result,
    ): VerifiedStudyForm? {
        if (windows != 1 || !native()) return null
        val result = classify()
        if (result.intent != destination.purpose.screenIntent ||
            result.fields.map { it.debugKey to it.role } != fields
        ) return null
        return VerifiedStudyForm(destination, result)
    }
}

private val studyForms = mapOf(
    "$STUDY_FIXTURE_PACKAGE.StudySignInActivity" to StudyForm(
        StudyDestination(STUDY_FIXTURE_ORIGIN, StudyFillPurpose.SIGN_IN),
        listOf(
            "login_username" to FieldClassifier.Role.USERNAME,
            "login_password" to FieldClassifier.Role.PASSWORD_CURRENT,
        ),
    ),
    "$STUDY_FIXTURE_PACKAGE.StudySignUpActivity" to StudyForm(
        StudyDestination(STUDY_FIXTURE_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(
            "registration_email" to FieldClassifier.Role.EMAIL,
            "registration_new_password" to FieldClassifier.Role.PASSWORD_NEW,
            "registration_confirm_password" to FieldClassifier.Role.PASSWORD_NEW,
        ),
    ),
)

/** Matches approved native routes. The protected activity checks live associations before release. */
internal fun verifyStudyForm(
    context: Context,
    structure: AssistStructure,
): VerifiedStudyForm? {
    // API 31 added an authentication result that the framework fills once without caching.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    return try {
        val component = structure.activityComponent ?: return null
        val packageManager = context.packageManager
        if (component.packageName == STUDY_CHROME_PACKAGE) return verifyChromeStudyForm(packageManager, structure)
        if (component.packageName == PROTON_MAIL_PACKAGE) {
            val purpose = packageManager.protonMailPurpose(component) ?: return null
            if (structure.windowNodeCount != 1 || !hasOnlyNativeStudyNodes(structure.getWindowNodeAt(0).rootViewNode)) {
                return null
            }
            return protonMailForm(purpose, FieldClassifier.classify(structure))
        }
        if (component.packageName != STUDY_FIXTURE_PACKAGE || component.className !in studyForms) return null
        val form = packageManager.verifiedFixtureForm(component, packageManager.studyFixtureSigner()) ?: return null
        form.qualify(
            structure.windowNodeCount,
            native = { hasOnlyNativeStudyNodes(structure.getWindowNodeAt(0).rootViewNode) },
            classify = { FieldClassifier.classify(structure) },
        )
    } catch (_: PackageManager.NameNotFoundException) {
        null
    } catch (_: RuntimeException) {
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
    if (packageName != STUDY_FIXTURE_PACKAGE) return null
    val form = studyForms[className] ?: return null
    if (declaredOrigin != form.destination.origin) return null
    if (!matchesStudyFixtureSigner(expectedSigner, actualSigner)) return null
    return form
}

internal fun matchesStudyFixtureSigner(expected: String, actual: String?): Boolean =
    expected.length == 64 && expected.equals(actual, ignoreCase = true)

@Suppress("DEPRECATION")
internal fun PackageManager.studyFixtureSigner(): String? {
    val certificate = getPackageInfo(STUDY_FIXTURE_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
        .signingInfo?.apkContentsSigners?.singleOrNull() ?: return null
    return certificate.toByteArray().sha256Fingerprint()
}

internal fun ByteArray.sha256Fingerprint(): String =
    MessageDigest.getInstance("SHA-256").digest(this).joinToString("") { "%02x".format(it) }

private fun hasOnlyNativeStudyNodes(root: AssistStructure.ViewNode?): Boolean =
    hasBoundedStudyTree(
        root,
        acceptsNode = { node ->
            node.webDomain == null && node.htmlInfo == null && node.className != "android.webkit.WebView" &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || node.webScheme == null)
        },
        childCount = { it.childCount },
        childAt = { node, index -> node.getChildAt(index) },
    )

/** The classifier only runs after this pass bounds the depth and size of the platform tree. */
internal fun <Node : Any> hasBoundedStudyTree(
    root: Node?,
    acceptsNode: (Node) -> Boolean,
    childCount: (Node) -> Int,
    childAt: (Node, Int) -> Node?,
): Boolean {
    var remaining = MAX_STUDY_TREE_NODES
    fun visit(node: Node, depth: Int): Boolean {
        if (remaining == 0 || !acceptsNode(node)) return false
        remaining -= 1
        val children = childCount(node)
        if (children !in 0..remaining || (children > 0 && depth == MAX_STUDY_TREE_DEPTH)) return false
        return (0 until children).all { index ->
            val child = childAt(node, index) ?: return false
            visit(child, depth + 1)
        }
    }
    return root != null && visit(root, 0)
}
