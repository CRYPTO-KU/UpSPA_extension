package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import android.util.Patterns
import android.view.Display
import android.view.View
import android.view.autofill.AutofillId
import com.upspa.mobile.BuildConfig
import java.security.MessageDigest
import uniffi.upspa_mobile_ffi.StudyFormV1

internal const val STUDY_FIXTURE_ORIGIN = "https://study-fixture.upspa.invalid"
internal const val STUDY_FIXTURE_LABEL = "Study fixture"
internal const val STUDY_FIXTURE_PACKAGE = "com.upspa.mobile.fixtures"
private const val ORIGIN_METADATA = "$STUDY_FIXTURE_PACKAGE.STUDY_ORIGIN"
private const val STAGED_FIXTURE = "$STUDY_FIXTURE_PACKAGE.StudyStagedSignInActivity"
private const val MAX_STUDY_TREE_NODES = 512
private const val MAX_STUDY_TREE_DEPTH = 32

internal enum class StudyFillPurpose(val screenIntent: FieldClassifier.ScreenIntent, val engineForm: StudyFormV1) {
    SIGN_IN(FieldClassifier.ScreenIntent.LOGIN, StudyFormV1.SIGN_IN),
    SIGN_UP(FieldClassifier.ScreenIntent.REGISTRATION, StudyFormV1.SIGN_UP),
    IDENTIFIER_ONLY(FieldClassifier.ScreenIntent.LOGIN, StudyFormV1.USERNAME_STEP),
    USERNAME_STEP(FieldClassifier.ScreenIntent.LOGIN, StudyFormV1.USERNAME_STEP),
    PASSWORD_STEP(FieldClassifier.ScreenIntent.LOGIN, StudyFormV1.PASSWORD_STEP),
    CONFIRM_PASSWORD(FieldClassifier.ScreenIntent.LOGIN, StudyFormV1.PASSWORD_STEP),
}

/** The exact enrolled HTTPS origin and operation authorized for this verified form. */
internal data class StudyDestination(
    val origin: String,
    val purpose: StudyFillPurpose,
    private val emailOnly: Boolean = false,
) {
    val requiresEmailIdentifier: Boolean
        get() = emailOnly || when (purpose) {
            StudyFillPurpose.IDENTIFIER_ONLY,
            StudyFillPurpose.CONFIRM_PASSWORD -> origin == ASANA_ORIGIN || origin == DROPBOX_ORIGIN ||
                origin == BOX_ORIGIN || origin == EPIC_GAMES_ORIGIN || origin == SPOTIFY_ORIGIN || origin == ZOOM_ORIGIN ||
                origin == "https://auth.uber.com"
            StudyFillPurpose.SIGN_UP -> origin == ASANA_ORIGIN || origin == DISCORD_ORIGIN ||
                origin == QUORA_ORIGIN || origin == SPOTIFY_ORIGIN || origin == ZOOM_ORIGIN
            StudyFillPurpose.SIGN_IN -> origin == DISCORD_ORIGIN || origin == DROPBOX_ORIGIN ||
                origin == QUORA_ORIGIN || origin == SPOTIFY_ORIGIN ||
                origin == "https://www.figma.com" || origin == "https://www.pinterest.com"
            StudyFillPurpose.USERNAME_STEP, StudyFillPurpose.PASSWORD_STEP -> origin == ADOBE_ORIGIN
            else -> false
        }

    fun acceptsAccountIdentifier(accountId: String): Boolean {
        if (purpose == StudyFillPurpose.USERNAME_STEP || purpose == StudyFillPurpose.PASSWORD_STEP) {
            return when (origin) {
                EBAY_ORIGIN -> isEbayStudySignInIdentifier(accountId)
                ADOBE_ORIGIN, N11_ORIGIN -> accountId.length in 1..320 && Patterns.EMAIL_ADDRESS.matcher(accountId).matches()
                STUDY_FIXTURE_ORIGIN -> isSyntheticStagedAccount(accountId)
                else -> false
            }
        }
        if (purpose == StudyFillPurpose.SIGN_UP && origin == REDDIT_ORIGIN) return isRedditStudySignupUsername(accountId)
        if (purpose == StudyFillPurpose.SIGN_UP && origin == STEAM_ORIGIN) return isSteamStudySignupAccountName(accountId)
        if (purpose == StudyFillPurpose.SIGN_IN && origin == EBAY_ORIGIN) return isEbayStudySignInIdentifier(accountId)
        if (purpose == StudyFillPurpose.SIGN_UP && origin == ZOOM_ORIGIN &&
            (accountId.length > 320 || '|' in accountId)
        ) return false
        if (purpose == StudyFillPurpose.SIGN_IN && origin == AMAZON_ORIGIN &&
            (accountId.length > AMAZON_SIGN_IN_EMAIL_MAX_LENGTH || '|' in accountId)
        ) return false
        if (!requiresEmailIdentifier) return true
        val separator = accountId.indexOf('@')
        return separator in 1 until accountId.lastIndex && separator == accountId.lastIndexOf('@') &&
            accountId.none { it.isWhitespace() || it.isISOControl() }
    }
}

internal data class VerifiedStudyForm(
    val destination: StudyDestination,
    val classified: FieldClassifier.Result,
    val chromeIdentity: ChromeStudyIdentity? = null,
    val stagedAccountId: String? = null,
    val nativeAssociation: StudyNativeAssociation? = null,
    val requiredRequestFocus: AutofillId? = null,
    val matchedFormFieldIds: List<AutofillId>? = null,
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
        if (component.packageName == BOX_PACKAGE || component.packageName == QUORA_PACKAGE ||
            component.packageName == AMAZON_SHOPPING_PACKAGE
        ) {
            return verifyStudyWebViewForm(packageManager, structure)
        }
        if (component.packageName == PROTON_MAIL_PACKAGE) {
            val purpose = packageManager.protonMailPurpose(component) ?: return null
            return verifyAssociatedNativeForm(structure, StudyNativeAssociation.PROTON_MAIL) { _, result ->
                protonMailForm(purpose, result)
            }
        }
        if (component.packageName == REDDIT_PACKAGE) {
            if (!packageManager.hasQualifiedRedditLogin(component)) return null
            return verifyAssociatedNativeForm(structure, StudyNativeAssociation.REDDIT) { _, result ->
                redditSignInForm(result)
            }
        }
        if (component.packageName == LINKEDIN_PACKAGE) {
            if (!packageManager.hasQualifiedLinkedInAuthActivity(component)) return null
            return verifyLinkedInNativeForm(structure, packageManager.getResourcesForApplication(LINKEDIN_PACKAGE))
        }
        if (component.packageName == DISCORD_PACKAGE) {
            if (!packageManager.hasQualifiedDiscordAuth(component)) return null
            val resources = packageManager.getResourcesForApplication(DISCORD_PACKAGE)
            return verifyAssociatedNativeForm(structure, StudyNativeAssociation.DISCORD) { root, result ->
                matchDiscordNativeAuth(root, resources, result)
            }
        }
        if (component.packageName == FACEBOOK_PACKAGE) {
            if (!packageManager.hasQualifiedFacebookLogin(component)) return null
            return verifyAssociatedNativeForm(structure, StudyNativeAssociation.FACEBOOK) { _, result ->
                facebookSignInForm(result)
            }
        }
        if (component.packageName == FACEBOOK_LITE_PACKAGE) {
            if (!packageManager.hasQualifiedFacebookLiteLogin(component)) return null
            return verifyAssociatedNativeForm(structure, StudyNativeAssociation.FACEBOOK_LITE) { root, result ->
                val form = facebookSignInForm(result) ?: return@verifyAssociatedNativeForm null
                val resources = packageManager.getResourcesForApplication(FACEBOOK_LITE_PACKAGE)
                val focus = facebookLiteFocusedField(root, resources, result.fields)
                    ?: return@verifyAssociatedNativeForm null
                form.copy(requiredRequestFocus = focus)
            }
        }
        if (component.packageName == DROPBOX_PACKAGE) {
            if (!packageManager.hasQualifiedDropboxAuthActivity(component)) return null
            return verifyAssociatedNativeForm(structure, StudyNativeAssociation.DROPBOX) { root, result ->
                val resources = packageManager.getResourcesForApplication(DROPBOX_PACKAGE)
                NativeStudyIdentifier.DROPBOX.matchForm(root, resources, result)
                    ?: dropboxNativeSignInForm(root, resources, result)
                    ?: dropboxNativeSignupForm(result, hasDropboxSignupLayout(root, resources, result.fields))
            }
        }
        if (component.packageName == EBAY_PACKAGE) {
            if (!packageManager.hasQualifiedEbayAuthActivity(component)) return null
            if (component.className == EBAY_IDENTIFIER_ACTIVITY) return verifyEbayNativeIdentifier(structure)
            if (structure.windowNodeCount != 1 || structure.getWindowNodeAt(0).displayId != Display.DEFAULT_DISPLAY) {
                return null
            }
            val resources = packageManager.getResourcesForApplication(EBAY_PACKAGE)
            return verifyAssociatedNativeForm(structure, StudyNativeAssociation.EBAY) { root, result ->
                matchEbayNativeSignIn(root, resources, result)
            }
        }
        if (component.packageName == N11_PACKAGE) {
            if (!packageManager.hasPinnedN11AccountActivity(component)) return null
            val resources = packageManager.getResourcesForApplication(N11_PACKAGE)
            return verifyAssociatedNativeForm(structure, StudyNativeAssociation.N11) { root, result ->
                matchN11NativeAccountForm(root, resources, result)
            }
        }
        if (component.packageName == ZOOM_PACKAGE && component.className == ZOOM_PASSWORD_ACTIVITY) {
            if (!packageManager.hasVerifiedStudyNativeActivity(component, NativeStudyIdentifier.ZOOM)) return null
            val resources = packageManager.getResourcesForApplication(ZOOM_PACKAGE)
            return verifyAssociatedNativeForm(structure, StudyNativeAssociation.ZOOM) { root, result ->
                matchZoomNativePasswordForm(root, resources, result)
            }
        }
        if (component.packageName == ZOOM_PACKAGE && component.className == ZOOM_SIGNUP_ACTIVITY) {
            if (!packageManager.hasVerifiedStudyNativeActivity(component, NativeStudyIdentifier.ZOOM)) return null
            val resources = packageManager.getResourcesForApplication(ZOOM_PACKAGE)
            return verifyAssociatedNativeForm(structure, StudyNativeAssociation.ZOOM) { root, result ->
                matchZoomNativeSignupForm(root, resources, result)
            }
        }
        if (component.packageName == SPOTIFY_PACKAGE || component.packageName == ZOOM_PACKAGE) {
            val recipe = packageManager.verifiedNativeStudyIdentifier(component) ?: return null
            return verifyAssociatedNativeForm(structure, recipe.association) { root, result ->
                recipe.matchForm(root, packageManager.getResourcesForApplication(component.packageName), result)
            }
        }
        if (component.packageName != STUDY_FIXTURE_PACKAGE) return null
        if (component.className == STAGED_FIXTURE) {
            return verifyStagedFixture(packageManager, component, structure)
        }
        if (component.className !in studyForms) return null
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

private fun verifyLinkedInNativeForm(structure: AssistStructure, resources: Resources): VerifiedStudyForm? {
    val association = StudyNativeAssociation.LINKEDIN
    val signIn = verifyAssociatedNativeForm(structure, association) { root, result ->
        linkedInSignInForm(result, hasLinkedInLoginLayout(root, resources, result.fields))
    }
    if (signIn != null) return signIn

    val signupRoot = linkedInSignupFormRoot(structure) ?: return null
    if (!hasOnlyNativeStudyNodes(signupRoot)) return null
    val result = FieldClassifier.classify(signupRoot)
    val focus = linkedInSignupFocusedField(signupRoot, resources, result.fields)
    return linkedInSignupForm(result, hasSignupLayout = focus != null)
        ?.copy(nativeAssociation = association, requiredRequestFocus = focus)
}

private fun verifyAssociatedNativeForm(
    structure: AssistStructure,
    association: StudyNativeAssociation,
    match: (AssistStructure.ViewNode, FieldClassifier.Result) -> VerifiedStudyForm?,
): VerifiedStudyForm? {
    if (structure.activityComponent?.packageName != association.packageName || structure.windowNodeCount != 1) return null
    val root = structure.getWindowNodeAt(0).rootViewNode ?: return null
    if (!hasOnlyNativeStudyNodes(root)) return null
    val form = match(root, FieldClassifier.classify(structure)) ?: return null
    return form.takeIf { it.destination.origin == association.origin }?.copy(nativeAssociation = association)
}

internal fun PackageManager.hasVerifiedFixtureForms(actualSigner: String?): Boolean =
    studyForms.keys.all { className ->
        verifiedFixtureForm(ComponentName(STUDY_FIXTURE_PACKAGE, className), actualSigner) != null
    }

private fun PackageManager.verifiedFixtureForm(component: ComponentName, actualSigner: String?): StudyForm? {
    val activity = verifiedFixtureActivity(component) ?: return null
    return studyFormForIdentity(
        activity.packageName,
        activity.name,
        activity.metaData?.getString(ORIGIN_METADATA),
        BuildConfig.STUDY_FIXTURE_CERT_SHA256,
        actualSigner,
    )
}

private fun PackageManager.verifiedFixtureActivity(component: ComponentName): ActivityInfo? {
    val activity = getActivityInfo(component, PackageManager.GET_META_DATA)
    if (activity.name != component.className || activity.packageName != component.packageName ||
        !activity.enabled || !activity.applicationInfo.enabled || activity.exported || activity.targetActivity != null
    ) {
        return null
    }
    return activity
}

private fun verifyStagedFixture(
    packageManager: PackageManager,
    component: ComponentName,
    structure: AssistStructure,
): VerifiedStudyForm? {
    val activity = packageManager.verifiedFixtureActivity(component) ?: return null
    if (activity.metaData?.getString(ORIGIN_METADATA) != STUDY_FIXTURE_ORIGIN ||
        !matchesStudyFixtureSigner(BuildConfig.STUDY_FIXTURE_CERT_SHA256, packageManager.studyFixtureSigner()) ||
        structure.windowNodeCount != 1
    ) return null
    val root = structure.getWindowNodeAt(0).rootViewNode
    if (!hasOnlyNativeStudyNodes(root)) return null

    val classified = FieldClassifier.classify(structure)
    val field = classified.fields.singleOrNull() ?: return null
    if (classified.intent != FieldClassifier.ScreenIntent.LOGIN) return null
    val focused = fixtureNodes(root, field.debugKey).singleOrNull() ?: return null
    if (!focused.isFocused || focused.autofillId != field.autofillId) return null
    val evidence = fixtureNodes(root, "staged_login_account")
    val purpose = when (field.debugKey to field.role) {
        "staged_login_username" to FieldClassifier.Role.USERNAME -> StudyFillPurpose.USERNAME_STEP
        "staged_login_password" to FieldClassifier.Role.PASSWORD_CURRENT -> StudyFillPurpose.PASSWORD_STEP
        else -> return null
    }
    val account = if (purpose == StudyFillPurpose.PASSWORD_STEP) {
        val display = evidence.singleOrNull() ?: return null
        if (display.visibility != View.VISIBLE || display.isFocusable || display.isFocused ||
            display.autofillType != View.AUTOFILL_TYPE_NONE
        ) return null
        // This synthetic-only display is owned by the pinned fixture. General form values remain unread.
        display.text?.toString()?.takeIf(::isSyntheticStagedAccount) ?: return null
    } else {
        if (evidence.isNotEmpty()) return null
        null
    }
    return VerifiedStudyForm(StudyDestination(STUDY_FIXTURE_ORIGIN, purpose), classified, stagedAccountId = account)
}

internal fun isSyntheticStagedAccount(value: String): Boolean =
    value.length <= 320 && SYNTHETIC_STAGED_ACCOUNT.matches(value)

private val SYNTHETIC_STAGED_ACCOUNT = Regex("[A-Za-z0-9._+\\-]{1,64}@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*\\.invalid")

private fun fixtureNodes(root: AssistStructure.ViewNode, entry: String): List<AssistStructure.ViewNode> {
    val matches = mutableListOf<AssistStructure.ViewNode>()
    fun visit(node: AssistStructure.ViewNode) {
        if (node.idPackage == STUDY_FIXTURE_PACKAGE && node.idEntry == entry) matches += node
        repeat(node.childCount) { visit(node.getChildAt(it)) }
    }
    visit(root)
    return matches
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

internal fun AssistStructure.ViewNode.hasCompiledStudyId(resources: Resources, packageName: String, name: String): Boolean =
    idPackage == packageName && idEntry == name && resources.getResourceName(id) == "$packageName:id/$name"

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
