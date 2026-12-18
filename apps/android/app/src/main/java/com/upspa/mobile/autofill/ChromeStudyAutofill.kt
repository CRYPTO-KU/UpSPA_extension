package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.ComponentName
import android.content.pm.PackageManager
import android.view.View
import android.view.autofill.AutofillId
import androidx.annotation.RequiresApi

internal const val STUDY_CHROME_PACKAGE = "com.android.chrome"
internal const val STUDY_CHROME_SIGNER = "f0fd6c5b410f25cb25c3b53346c8972fae30f8ee7411df910480ad6b2d60db83"
private const val CHROME_MAIN_ALIAS = "com.google.android.apps.chrome.Main"
private const val CHROME_TABBED_ACTIVITY = "org.chromium.chrome.browser.ChromeTabbedActivity"
private const val MIN_CHROME_AUTOFILL_VERSION = 135
private const val MAX_HTML_ATTRIBUTES = 32
private const val MAX_AUTOFILL_HINTS = 8
private val recipeAttributes = setOf("name", "id", "type", "autocomplete", "visibility", "maxlength")

/** Android provides this identity for a form without asserting its origin's port or URL path. */
internal data class ChromeStudyIdentity(
    val hostname: String,
    val formName: String,
    val browserVersion: Long,
    val boundFieldIds: List<AutofillId>? = null,
    val mixedSignup: ChromeMixedSignup<AutofillId>? = null,
    val signupAccountId: String? = null,
) {
    val displayHostname: String
        get() = mixedSignup?.recipientHost?.takeIf { it != hostname }?.let { "$it via $hostname" } ?: hostname

    fun matchesSignupAccount(accountId: String): Boolean = signupAccountId == null || signupAccountId == accountId
}

/** Bind a mixed signup's full ordered host evidence and its one focused password field. */
internal data class ChromeMixedSignup<Id : Any>(
    val fieldHosts: List<String>,
    val recipientHost: String,
    val focusedFieldId: Id,
)

internal fun isStudyChrome(packageName: String, signer: String?, majorVersion: Int?): Boolean =
    packageName == STUDY_CHROME_PACKAGE && signer == STUDY_CHROME_SIGNER &&
        majorVersion != null && majorVersion >= MIN_CHROME_AUTOFILL_VERSION

/** Android can report the Main alias as the caller while AssistStructure reports its target. */
@Suppress("DEPRECATION")
internal fun isVerifiedChromeStudyCallerAlias(
    packageManager: PackageManager,
    caller: ComponentName,
    target: ComponentName,
    identity: ChromeStudyIdentity?,
): Boolean = matchesChromeStudyCallerAlias(caller.flattenToString(), target.flattenToString(), identity) {
    try {
        val alias = packageManager.getActivityInfo(caller, 0)
        alias.targetActivity.takeIf {
            alias.packageName == caller.packageName && alias.name == caller.className &&
                alias.enabled && alias.applicationInfo.enabled
        }
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}

internal fun matchesChromeStudyCallerAlias(
    caller: String,
    target: String,
    identity: ChromeStudyIdentity?,
    declaredTarget: () -> String?,
): Boolean = identity != null &&
    caller == "$STUDY_CHROME_PACKAGE/$CHROME_MAIN_ALIAS" &&
    target == "$STUDY_CHROME_PACKAGE/$CHROME_TABBED_ACTIVITY" &&
    declaredTarget() == CHROME_TABBED_ACTIVITY

@RequiresApi(31)
@Suppress("DEPRECATION")
internal fun verifyChromeStudyForm(packageManager: PackageManager, structure: AssistStructure): VerifiedStudyForm? {
    val component = structure.activityComponent ?: return null
    val windowCount = structure.windowNodeCount
    if (component.packageName != STUDY_CHROME_PACKAGE || windowCount !in 1..2) return null
    val activity = packageManager.getActivityInfo(component, 0)
    if (!activity.enabled || !activity.applicationInfo.enabled || activity.packageName != component.packageName ||
        activity.name != component.className
    ) return null

    val info = packageManager.getPackageInfo(component.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = info.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint()
    if (!isStudyChrome(info.packageName, signer, info.versionName?.substringBefore('.')?.toIntOrNull())) return null

    val window = structure.getWindowNodeAt(0)
    if (windowCount == 2 &&
        (component.className != CHROME_TABBED_ACTIVITY || !isStudyFrameworkToolbar(window, structure.getWindowNodeAt(1)))
    ) return null
    val root = window.rootViewNode ?: return null
    if (!hasBoundedStudyTree(
            root,
            acceptsNode = {
                it.htmlInfo?.attributes.orEmpty().size <= MAX_HTML_ATTRIBUTES &&
                    it.autofillHints.orEmpty().size <= MAX_AUTOFILL_HINTS
            },
            childCount = { it.childCount },
            childAt = { node, index -> node.getChildAt(index) },
        )
    ) return null
    val match = matchFocusedChromeStudyForm(root.chromeStudySnapshot()) ?: return null
    val fields = match.ids.zip(match.recipe.fieldRoles).map { (id, role) ->
        FieldClassifier.Field(
            autofillId = id,
            debugKey = "",
            hints = emptyList(),
            htmlAutocomplete = null,
            passwordInput = role in setOf(FieldClassifier.Role.PASSWORD_CURRENT, FieldClassifier.Role.PASSWORD_NEW),
            attributeCorpus = "",
            role = role,
            tier = 1,
        )
    }
    val destination = match.recipe.destination
    val toolbarPassword = if (windowCount == 2) {
        val passwordRole = chromeToolbarPasswordRole(destination) ?: return null
        val passwordId = fields.singleOrNull { it.role == passwordRole }?.autofillId ?: return null
        if (root.findUniqueChromeIdentifier(passwordId)?.isFocused != true) return null
        passwordId
    } else null
    val identifierId = match.stagedIdentifierId
    val passwordOnlyConfirmation = destination.purpose == StudyFillPurpose.CONFIRM_PASSWORD &&
        match.recipe.passwordOnlyConfirmation && identifierId == null
    val identifierValue = if (passwordOnlyConfirmation) {
        null
    } else if (destination.purpose == StudyFillPurpose.PASSWORD_STEP ||
        destination.purpose == StudyFillPurpose.CONFIRM_PASSWORD
    ) {
        val identifier = root.findUniqueChromeIdentifier(identifierId ?: return null) ?: return null
        identifier.autofillValue
    } else null
    val stagedAccount = when (destination.purpose) {
        StudyFillPurpose.PASSWORD_STEP -> {
            val value = identifierValue?.takeIf { it.isText } ?: return null
            value.textValue?.toString()?.takeIf(destination::acceptsAccountIdentifier) ?: return null
        }
        StudyFillPurpose.CONFIRM_PASSWORD -> {
            if (identifierValue != null) return null
            null
        }
        else -> null
    }
    val signupAccount = match.signupIdentifierId?.let { id ->
        val identifier = root.findUniqueChromeIdentifier(id) ?: return null
        identifier.autofillValue?.let { value ->
            if (!value.isText) return null
            val accountId = value.textValue?.toString() ?: return null
            if (!destination.acceptsAccountIdentifier(accountId)) return null
            accountId
        }
    }
    val requiredFocus = when {
        toolbarPassword != null -> toolbarPassword
        match.mixedSignup != null -> match.mixedSignup.focusedFieldId
        match.requiredFocusedFieldId != null -> match.requiredFocusedFieldId
        destination.purpose == StudyFillPurpose.CONFIRM_PASSWORD -> fields
            .singleOrNull { it.role != FieldClassifier.Role.UNKNOWN }
            ?.takeIf { it.role == FieldClassifier.Role.PASSWORD_CURRENT }?.autofillId ?: return null
        else -> null
    }
    return VerifiedStudyForm(
        destination,
        FieldClassifier.Result(fields, destination.purpose.screenIntent),
        ChromeStudyIdentity(
            match.hostname,
            match.formName,
            info.longVersionCode,
            boundFieldIds = match.boundFieldIds,
            mixedSignup = match.mixedSignup,
            signupAccountId = signupAccount,
        ),
        stagedAccountId = stagedAccount,
        requiredRequestFocus = requiredFocus,
    )
}

internal fun chromeToolbarPasswordRole(destination: StudyDestination): FieldClassifier.Role? = when (destination) {
    StudyDestination(SPOTIFY_ORIGIN, StudyFillPurpose.SIGN_IN) -> FieldClassifier.Role.PASSWORD_CURRENT
    StudyDestination(AIRBNB_ORIGIN, StudyFillPurpose.SIGN_UP),
    StudyDestination(ASANA_ORIGIN, StudyFillPurpose.SIGN_UP),
    StudyDestination(QUORA_ORIGIN, StudyFillPurpose.SIGN_UP) -> FieldClassifier.Role.PASSWORD_NEW
    else -> null
}

// Inspect only the matched identifier after checking the signed browser and exact form.
private fun AssistStructure.ViewNode.findUniqueChromeIdentifier(identifierId: AutofillId): AssistStructure.ViewNode? {
    var identifier: AssistStructure.ViewNode? = null
    val unique = hasBoundedStudyTree(
        this,
        acceptsNode = { node ->
            when {
                node.autofillId != identifierId -> true
                identifier != null -> false
                else -> {
                    identifier = node
                    true
                }
            }
        },
        childCount = { it.childCount },
        childAt = { node, index -> node.getChildAt(index) },
    )
    return identifier.takeIf { unique }
}

internal data class ChromeStudyNode<Id : Any>(
    val host: String? = null,
    val scheme: String? = null,
    val tag: String? = null,
    val attributes: List<Pair<String, String>> = emptyList(),
    val hints: List<String> = emptyList(),
    val id: Id? = null,
    val autofillType: Int = View.AUTOFILL_TYPE_NONE,
    val focused: Boolean = false,
    val visible: Boolean = true,
    val enabled: Boolean = true,
    val importance: Int = View.IMPORTANT_FOR_AUTOFILL_AUTO,
    val children: List<ChromeStudyNode<Id>> = emptyList(),
)

@RequiresApi(28)
private fun AssistStructure.ViewNode.chromeStudySnapshot(): ChromeStudyNode<AutofillId> {
    val html = htmlInfo
    return ChromeStudyNode(
        host = webDomain,
        scheme = webScheme,
        tag = html?.tag,
        attributes = html?.attributes.orEmpty().mapNotNull { attribute ->
            val name = attribute.first ?: return@mapNotNull null
            if (name in recipeAttributes) name to attribute.second.orEmpty() else null
        },
        hints = autofillHints.orEmpty().map { it.orEmpty() },
        id = autofillId,
        autofillType = autofillType,
        focused = isFocused,
        visible = visibility == View.VISIBLE,
        enabled = isEnabled,
        importance = importantForAutofill,
        children = (0 until childCount).map { getChildAt(it).chromeStudySnapshot() },
    )
}

internal data class FocusedChromeStudyForm<Id : Any>(
    val hostname: String,
    val formName: String,
    val ids: List<Id>,
    val recipe: VerifiedChromeStudyRecipe,
    val mixedSignup: ChromeMixedSignup<Id>? = null,
) {
    val stagedIdentifierId: Id? get() = recipe.stagedIdentifierIndex?.let(ids::get)
    val signupIdentifierId: Id? get() = recipe.signupIdentifierIndex?.let(ids::get)
    val requiredFocusedFieldId: Id? get() = recipe.requiredFocusedFieldIndex?.let(ids::get)
    val boundFieldIds: List<Id>?
        get() = ids.takeIf {
            stagedIdentifierId != null || signupIdentifierId != null || mixedSignup != null || requiredFocusedFieldId != null
        }
}

/** Select a single focused form from Chrome's reported form and direct field nodes. */
internal fun <Id : Any> matchFocusedChromeStudyForm(root: ChromeStudyNode<Id>): FocusedChromeStudyForm<Id>? {
    val forms = mutableListOf<FocusedChromeStudyForm<Id>>()
    var focusedHtmlInputs = 0
    fun visit(node: ChromeStudyNode<Id>, ancestors: List<ChromeStudyNode<Id>>, usable: Boolean) {
        val nodeUsable = usable && node.visible && node.enabled && node.tag != "frame" && node.tag != "iframe" &&
            node.importance != View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS &&
            node.importance != View.IMPORTANT_FOR_AUTOFILL_YES_EXCLUDE_DESCENDANTS
        if (node.tag == "input" && node.focused) focusedHtmlInputs += 1
        if (node.tag == "form" && nodeUsable && ancestors.none { it.tag == "form" }) {
            matchChromeFormNode(node, ancestors)?.let(forms::add)
        }
        node.children.forEach { visit(it, ancestors + node, nodeUsable) }
    }
    visit(root, emptyList(), true)
    return forms.singleOrNull()?.takeIf { focusedHtmlInputs == 1 }
}

private fun <Id : Any> matchChromeFormNode(
    form: ChromeStudyNode<Id>,
    ancestors: List<ChromeStudyNode<Id>>,
): FocusedChromeStudyForm<Id>? {
    val host = form.host ?: return null
    if (form.scheme != "https" || ancestors.any { ancestor ->
            (ancestor.host != null || ancestor.scheme != null) &&
                (ancestor.host != host || ancestor.scheme != "https")
        }
    ) return null
    val name = form.attributes.singleOrNull { it.first == "name" }?.second ?: return null
    val inputs = form.children
    if (inputs.count { it.focused } != 1) return null
    val ids = inputs.map { input ->
        if (input.tag != "input" || input.scheme != "https" || input.children.isNotEmpty() ||
            (input.autofillType != View.AUTOFILL_TYPE_TEXT && input.autofillType != View.AUTOFILL_TYPE_LIST)
        ) return null
        input.id ?: return null
    }
    if (ids.distinct().size != ids.size) return null
    val fieldHosts = inputs.map { it.host ?: return null }
    val mixedHosts = fieldHosts.takeIf { hosts -> hosts.any { it != host } }
    val metadata = inputs.map { input ->
        val attributes = input.attributes.filter { it.first in recipeAttributes }
        val byName = attributes.toMap()
        if (byName.size != attributes.size) return null
        val visibility = byName["visibility"]
        if (visibility != null && visibility != "visible" && visibility != "invisible") return null
        val autocomplete = byName["autocomplete"]
        if (autocomplete != null && input.hints != listOf(autocomplete)) return null
        // Chromium passes the renderer's unsigned no-limit sentinel through a Java int.
        val maxLength = byName["maxlength"]?.takeUnless { it == "-1" }?.let { value ->
            value.toLongOrNull()?.takeIf { it > 0 } ?: return null
        }
        val explicitlyHidden = !input.visible && visibility != "visible"
        val frameworkEligible = input.visible && input.enabled &&
            input.importance != View.IMPORTANT_FOR_AUTOFILL_NO &&
            input.importance != View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        ChromeFormField(
            byName["id"], byName["name"], byName["type"], input.hints, maxLength,
            platformType = input.autofillType,
            eligible = frameworkEligible && visibility != "invisible",
            explicitlyHidden = explicitlyHidden,
            revealedAfterSnapshot = frameworkEligible && visibility == "invisible",
        )
    }
    val recipe = if (mixedHosts == null) {
        matchChromeStudyForm(host, name, metadata)
    } else {
        matchAppleStudySignUp(host, name, mixedHosts, metadata)
            ?: matchProtonStudySignUp(host, name, mixedHosts, metadata)
    } ?: return null
    if (recipe.fieldRoles.size != ids.size) return null
    recipe.requiredFocusedFieldIndex?.let { index ->
        if (inputs.getOrNull(index)?.focused != true) return null
    }
    for (index in inputs.indices) {
        val role = recipe.fieldRoles[index]
        val field = metadata[index]
        if (role == FieldClassifier.Role.UNKNOWN) {
            if (inputs[index].focused) return null
        } else {
            val focusedRevealedField = index == recipe.revealedFieldIndex &&
                inputs[index].focused && field.revealedAfterSnapshot
            if ((!field.eligible && !focusedRevealedField) || field.platformType != View.AUTOFILL_TYPE_TEXT) return null
        }
    }
    val mixedSignup = if (mixedHosts != null) {
        if (recipe.destination.purpose != StudyFillPurpose.SIGN_UP ||
            recipe.fieldRoles.any { it != FieldClassifier.Role.UNKNOWN && it != FieldClassifier.Role.PASSWORD_NEW }
        ) return null
        val recipientHost = recipe.fieldRoles.mapIndexedNotNull { index, role ->
            mixedHosts[index].takeIf { role == FieldClassifier.Role.PASSWORD_NEW }
        }.distinct().singleOrNull() ?: return null
        val focusedId = ids[inputs.indexOfFirst { it.focused }]
        ChromeMixedSignup(mixedHosts, recipientHost, focusedId)
    } else null
    return FocusedChromeStudyForm(host, name, ids, recipe, mixedSignup)
}
