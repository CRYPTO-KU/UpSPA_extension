package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.pm.PackageManager
import android.content.res.Resources
import android.view.View
import android.view.autofill.AutofillId
import androidx.annotation.RequiresApi
import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val AMAZON_SHOPPING_PACKAGE = "com.amazon.mShop.android.shopping"
internal const val AMAZON_SHOPPING_VERSION = 1243262206L
internal const val AMAZON_SHOPPING_SIGNER = "2f19adeb284eb36f7f07786152b9a1d14b21653203ad0b04ebbf9c73ab6d7625"
internal const val BOX_PACKAGE = "com.box.android"
internal const val BOX_VERSION = 7070687L
internal const val BOX_SIGNER = "5e6e4b828299ca01d7a492211fcc88fa68050baaa25a50ea69596fd2a3e6b366"
internal const val QUORA_PACKAGE = "com.quora.android"
internal const val QUORA_VERSION = 30295L
internal const val QUORA_SIGNER = "a0e40ba626dd2e403e2463cc82f3caaf02bb59943b3b1f06eafabaaa8d43984c"

private const val WEB_VIEW = "android.webkit.WebView"
private val formAttributes = setOf("id", "name", "type", "autocomplete", "maxlength", "visibility")
private val incompatibleBoxEmailHints = setOf(
    "off", "password", "passwordauto", "current-password", "newpassword", "new-password", "one-time-code", "smsotpcode",
)
private val quoraWebViewPath = listOf(
    "action_bar_root", "quora_content", "main_content", "pages_hook", "actionview_wrapper",
    "actionview_content", "qwvf", "swiperefresh", "webview",
)
private val quoraBackgroundWebViewPath = listOf(
    "action_bar_root", "quora_content", "main_content", "root_hook", "content", "qwvf",
    "swiperefresh", "webview",
)

internal data class StudyWebViewInput(
    val id: String,
    val name: String,
    val type: String,
    val hints: List<String>?,
    val visibility: Int = View.VISIBLE,
    val autofillType: Int = View.AUTOFILL_TYPE_TEXT,
    val maxLength: String? = "-1",
) {
    val attributes = buildMap {
        put("id", id)
        put("name", name)
        put("type", type)
        maxLength?.let { put("maxlength", it) }
    }
}

private val amazonSignupEditors = listOf(
    StudyWebViewInput("ap_customer_name", "customerName", "text", listOf("name"), maxLength = "50"),
    StudyWebViewInput("ap_password", "password", "password", listOf("new-password"), maxLength = "1024"),
)

internal enum class StudyWebViewForm(
    val association: StudyNativeAssociation,
    val activity: String,
    val version: Long,
    val layoutPath: List<String>,
    val inputs: List<StudyWebViewInput>,
    val roles: List<Role>,
    val purpose: StudyFillPurpose,
    val backgroundWebViewPath: List<String>? = null,
    val acceptsFieldOrigins: Boolean = false,
) {
    AMAZON_SHOPPING(
        StudyNativeAssociation.AMAZON_SHOPPING, "com.amazon.identity.auth.device.AuthPortalUIActivity",
        AMAZON_SHOPPING_VERSION, listOf("apparentlayout", "apwebview"),
        listOf(
            StudyWebViewInput(
                "claim-input-dropdown-select-element", "claim-input-dropdown-select-element", "select-one",
                listOf("off"), View.INVISIBLE, View.AUTOFILL_TYPE_LIST, maxLength = null,
            ),
            StudyWebViewInput("ap_email_login", "email", "text", listOf("webauthn")),
            StudyWebViewInput(
                "auth-credential-autofill-hint", "password", "password", emptyList(), View.INVISIBLE,
                maxLength = "1024",
            ),
        ),
        listOf(Role.UNKNOWN, Role.EMAIL, Role.UNKNOWN), StudyFillPurpose.IDENTIFIER_ONLY,
        acceptsFieldOrigins = true,
    ),
    AMAZON_SHOPPING_SIGNUP(
        StudyNativeAssociation.AMAZON_SHOPPING, "com.amazon.identity.auth.device.AuthPortalUIActivity",
        AMAZON_SHOPPING_VERSION, listOf("apparentlayout", "apwebview"),
        amazonSignupEditors + StudyWebViewInput(
            "auth-register-show-password-checkbox", "auth-register-show-password-checkbox", "checkbox",
            emptyList(), autofillType = View.AUTOFILL_TYPE_TOGGLE, maxLength = null,
        ),
        listOf(Role.UNKNOWN, Role.PASSWORD_NEW, Role.UNKNOWN), StudyFillPurpose.SIGN_UP,
        acceptsFieldOrigins = true,
    ),
    AMAZON_SHOPPING_SIGNUP_TWO_FIELDS(
        StudyNativeAssociation.AMAZON_SHOPPING, "com.amazon.identity.auth.device.AuthPortalUIActivity",
        AMAZON_SHOPPING_VERSION, listOf("apparentlayout", "apwebview"),
        amazonSignupEditors, listOf(Role.UNKNOWN, Role.PASSWORD_NEW), StudyFillPurpose.SIGN_UP,
        acceptsFieldOrigins = true,
    ),
    BOX(
        StudyNativeAssociation.BOX, "$BOX_PACKAGE.activities.login.CustomOAuthActivity", BOX_VERSION,
        listOf("action_bar_root", "oauth_container", "oauthview"),
        listOf(
            StudyWebViewInput("", "login", "text", listOf("username"), View.INVISIBLE),
            StudyWebViewInput("password-login", "password", "password", listOf("current-password")),
            StudyWebViewInput("", "_pw_sql", "text", listOf("off"), View.INVISIBLE),
        ),
        listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT, Role.UNKNOWN), StudyFillPurpose.CONFIRM_PASSWORD,
        acceptsFieldOrigins = true,
    ),
    BOX_IDENTIFIER(
        StudyNativeAssociation.BOX, "$BOX_PACKAGE.activities.login.CustomOAuthActivity", BOX_VERSION,
        listOf("action_bar_root", "oauth_container", "oauthview"),
        listOf(
            StudyWebViewInput("login-email", "login", "email", hints = null, maxLength = null),
            StudyWebViewInput("", "_pw_sql", "text", emptyList(), View.INVISIBLE, maxLength = null),
            StudyWebViewInput("", "dummy-password", "password", emptyList(), View.INVISIBLE, maxLength = null),
        ),
        listOf(Role.EMAIL, Role.UNKNOWN, Role.UNKNOWN), StudyFillPurpose.IDENTIFIER_ONLY,
        acceptsFieldOrigins = true,
    ),
    BOX_SIGNUP(
        StudyNativeAssociation.BOX, "$BOX_PACKAGE.activities.login.CustomOAuthActivity", BOX_VERSION,
        listOf("action_bar_root", "oauth_container", "oauthview"),
        listOf(
            StudyWebViewInput("", "fullName", "text", emptyList()),
            StudyWebViewInput("", "email", "text", emptyList()),
            StudyWebViewInput("", "password", "password", listOf("new-password")),
            StudyWebViewInput("", "g-recaptcha-response", "textarea", emptyList(), View.INVISIBLE),
            StudyWebViewInput("", "h-captcha-response", "textarea", emptyList(), View.INVISIBLE),
        ),
        listOf(Role.UNKNOWN, Role.EMAIL, Role.PASSWORD_NEW, Role.UNKNOWN, Role.UNKNOWN), StudyFillPurpose.SIGN_UP,
        acceptsFieldOrigins = true,
    ),
    QUORA(
        StudyNativeAssociation.QUORA, "$QUORA_PACKAGE.components.activities.FullScreenActivity", QUORA_VERSION,
        quoraWebViewPath,
        listOf(
            StudyWebViewInput("email", "email", "email", listOf("username")),
            StudyWebViewInput("password", "password", "password", listOf("current-password")),
        ),
        listOf(Role.EMAIL, Role.PASSWORD_CURRENT), StudyFillPurpose.SIGN_IN,
        backgroundWebViewPath = quoraBackgroundWebViewPath,
        acceptsFieldOrigins = true,
    ),
    QUORA_SIGNUP(
        StudyNativeAssociation.QUORA, "$QUORA_PACKAGE.components.activities.FullScreenActivity", QUORA_VERSION,
        quoraWebViewPath,
        listOf(
            StudyWebViewInput("confirmation-code", "confirmationCode", "text", emptyList(), View.INVISIBLE),
            StudyWebViewInput("password", "password", "password", listOf("new-password")),
        ),
        listOf(Role.UNKNOWN, Role.PASSWORD_NEW), StudyFillPurpose.SIGN_UP,
        backgroundWebViewPath = quoraBackgroundWebViewPath,
        acceptsFieldOrigins = true,
    );

    val focusedFieldIndex: Int
        get() = roles.indexOf(when (purpose) {
            StudyFillPurpose.IDENTIFIER_ONLY -> Role.EMAIL
            StudyFillPurpose.SIGN_UP -> Role.PASSWORD_NEW
            else -> Role.PASSWORD_CURRENT
        })

    val destination: StudyDestination
        get() = StudyDestination(
            association.origin, purpose, emailOnly = association == StudyNativeAssociation.AMAZON_SHOPPING || this == BOX_SIGNUP,
        )

    fun matchesInstallation(packageName: String, activityName: String, installedVersion: Long, signer: String?) =
        packageName == association.packageName && activityName == activity &&
            installedVersion == version && signer == association.signer
}

internal data class StudyWebViewNode<Id : Any>(
    val id: Id? = null,
    val resource: String? = null,
    val className: String? = null,
    val hostname: String? = null,
    val scheme: String? = null,
    val tag: String? = null,
    val attributes: List<Pair<String, String>> = emptyList(),
    val hints: List<String> = emptyList(),
    val visibility: Int = View.VISIBLE,
    val enabled: Boolean = true,
    val focused: Boolean = false,
    val focusable: Boolean = false,
    val autofillType: Int = View.AUTOFILL_TYPE_NONE,
    val hasExistingValue: Boolean = false,
    val children: List<StudyWebViewNode<Id>> = emptyList(),
)

/** Match the one publisher-signed WebView form whose exact HTTPS hostname Android reports. */
internal fun <Id : Any> matchStudyWebViewFields(recipe: StudyWebViewForm, root: StudyWebViewNode<Id>): List<Id>? {
    val paths = mutableListOf<List<StudyWebViewNode<Id>>>()
    fun visit(node: StudyWebViewNode<Id>, ancestors: List<StudyWebViewNode<Id>>) {
        val path = ancestors + node
        paths.add(path)
        node.children.forEach { visit(it, path) }
    }
    visit(root, emptyList())
    val originPaths = paths.filter { it.last().hostname != null || it.last().scheme != null }
    val host = recipe.association.origin.removePrefix("https://")
    val quoraSignup = recipe == StudyWebViewForm.QUORA_SIGNUP
    val originPath = originPaths.singleOrNull { it.last().className == WEB_VIEW } ?: return null
    val form = originPath.last()
    val hasFieldOrigins = originPaths.size > 1
    val validContainerOrigin = if (quoraSignup) {
        // This signup container has an empty domain. Each control must establish its HTTPS origin.
        form.hostname == "" && form.scheme == null && hasFieldOrigins
    } else {
        form.hostname == host && form.scheme == "https"
    }
    if (!validContainerOrigin || form.tag != "form" || !form.enabled ||
        originPath.any { it.visibility != View.VISIBLE } || originPath.mapNotNull { it.resource } != recipe.layoutPath ||
        form.children.size != recipe.inputs.size
    ) return null

    val fields = form.children
    // The two-editor snapshot was measured only with the explicit per-field origins.
    if (recipe == StudyWebViewForm.AMAZON_SHOPPING_SIGNUP_TWO_FIELDS && !hasFieldOrigins) return null
    if (hasFieldOrigins && (!recipe.acceptsFieldOrigins || originPaths.size != fields.size + 1 ||
            fields.any { it.hostname != host || it.scheme != "https" })
    ) return null
    val ids = fields.map { it.id ?: return null }
    if (ids.distinct().size != ids.size) return null
    val nodes = paths.map { it.last() }
    val boxIdentifier = recipe == StudyWebViewForm.BOX_IDENTIFIER
    val boxSignup = recipe == StudyWebViewForm.BOX_SIGNUP
    val strictBoxLayout = boxIdentifier || boxSignup || (recipe == StudyWebViewForm.BOX && hasFieldOrigins)
    val boxSignupIds = if (boxSignup) fields.map { field ->
        field.attributes.singleOrNull { it.first == "id" }?.second
    } else emptyList()
    val amazonFormName = when (recipe) {
        StudyWebViewForm.AMAZON_SHOPPING -> "signIn"
        StudyWebViewForm.AMAZON_SHOPPING_SIGNUP, StudyWebViewForm.AMAZON_SHOPPING_SIGNUP_TWO_FIELDS -> "register"
        else -> null
    }
    // Amazon's forms are direct children of the signed portal's fixed, single WebView layout.
    if (amazonFormName != null && (
            nodes.size != 5 + fields.size || originPath.size != 3 || originPath[1].className != "android.widget.RelativeLayout" ||
                originPath.any { !it.enabled } ||
                form.attributes != listOf("name" to amazonFormName)
        )
    ) return null
    if (strictBoxLayout && (nodes.size != 5 + fields.size || originPath.size != 4 || originPath.any { !it.enabled } ||
            originPath[1].className != "android.widget.FrameLayout" ||
            originPath[2].className != "android.widget.FrameLayout")
    ) return null
    if (boxSignup && (form.attributes != listOf("name" to "") || !matchesBoxSignupIds(boxSignupIds))) return null
    if (ids.any { id -> nodes.count { it.id == id } != 1 }) return null

    // Quora keeps an empty background WebView behind the active form.
    val backgroundWebViews = paths.filter { it.last() !== form && it.last().className == WEB_VIEW }
    if (backgroundWebViews.size > 1 || backgroundWebViews.any { path ->
            val node = path.last()
            path.mapNotNull { it.resource } != recipe.backgroundWebViewPath || node.tag != null ||
                node.children.isNotEmpty() || node.focused || node.autofillType != View.AUTOFILL_TYPE_NONE
        }
    ) return null
    // The inner WebView owns every HTML field. Native editors outside it must be hidden and unfocused.
    if (nodes.any { node ->
            node !== form && fields.none { it === node } && (
                node.tag != null ||
                    (node.autofillType != View.AUTOFILL_TYPE_NONE &&
                        (strictBoxLayout || node.visibility == View.VISIBLE || node.focused))
                )
        }
    ) return null
    for ((index, field) in fields.withIndex()) {
        val expected = recipe.inputs[index]
        // Box's first-step capture identifies the email by its exact HTML input. The probe
        // redacted its autocomplete hint and did not record HTML maxlength for this form.
        val attributes = if (boxIdentifier && !hasFieldOrigins) {
            if (field.attributes.count { it.first == "maxlength" } > 1) return null
            field.attributes.filterNot { it.first == "maxlength" }
        } else field.attributes
        val expectedHints = expected.hints
        val validHints = when {
            expectedHints != null -> field.hints == expectedHints
            hasFieldOrigins -> field.hints == listOf("email")
            else -> field.hints.singleOrNull()?.lowercase()?.let { it.isNotBlank() && it !in incompatibleBoxEmailHints } == true
        }
        val baseAttributes = when {
            boxSignup -> expected.attributes + ("id" to boxSignupIds[index])
            boxIdentifier && hasFieldOrigins -> expected.attributes + ("maxlength" to "-1")
            else -> expected.attributes
        }
        val expectedAttributes = if (hasFieldOrigins) {
            // Newer WebView includes its HTML visibility alongside the Android view flag.
            val htmlVisibility = if (expected.visibility == View.VISIBLE) "visible" else "invisible"
            baseAttributes + ("visibility" to htmlVisibility)
        } else baseAttributes
        if (field.tag != "input" || field.className != null || field.resource != null || field.children.isNotEmpty() ||
            !field.enabled || field.autofillType != expected.autofillType || field.visibility != expected.visibility ||
            !validHints || attributes.size != expectedAttributes.size || attributes.toMap() != expectedAttributes ||
            ((strictBoxLayout || hasFieldOrigins) && field.focusable) ||
            field.focused != (index == recipe.focusedFieldIndex) ||
            field.hasExistingValue
        ) return null
    }
    return ids
}

@RequiresApi(31)
@Suppress("DEPRECATION")
internal fun verifyStudyWebViewForm(packageManager: PackageManager, structure: AssistStructure): VerifiedStudyForm? {
    val component = structure.activityComponent ?: return null
    val recipes = StudyWebViewForm.entries.filter {
        component.packageName == it.association.packageName && component.className == it.activity
    }
    if (recipes.isEmpty() || structure.windowNodeCount != 1) return null
    val activity = packageManager.getActivityInfo(component, 0)
    if (activity.name != component.className || activity.packageName != component.packageName ||
        !activity.enabled || !activity.applicationInfo.enabled || activity.targetActivity != null
    ) return null
    val app = packageManager.getPackageInfo(component.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = app.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint()
    val installedRecipes = recipes.filter {
        it.matchesInstallation(app.packageName, component.className, app.longVersionCode, signer)
    }
    if (installedRecipes.isEmpty()) return null

    val root = structure.getWindowNodeAt(0).rootViewNode ?: return null
    if (!hasBoundedStudyTree(
            root,
            acceptsNode = { it.htmlInfo?.attributes.orEmpty().size <= 32 && it.autofillHints.orEmpty().size <= 8 },
            childCount = { it.childCount },
            childAt = { node, index -> node.getChildAt(index) },
        )
    ) return null
    val resources = packageManager.getResourcesForApplication(component.packageName)
    val (recipe, ids) = installedRecipes.mapNotNull { candidate ->
        matchStudyWebViewFields(candidate, root.studyWebViewSnapshot(candidate, resources))?.let { candidate to it }
    }.singleOrNull() ?: return null
    val fields = ids.zip(recipe.roles).map { (id, role) ->
        val passwordInput = role == Role.PASSWORD_CURRENT || role == Role.PASSWORD_NEW
        FieldClassifier.Field(id, "", emptyList(), null, passwordInput, "", role, 1)
    }
    return VerifiedStudyForm(
        recipe.destination,
        FieldClassifier.Result(fields, recipe.purpose.screenIntent),
        nativeAssociation = recipe.association,
        requiredRequestFocus = ids[recipe.focusedFieldIndex],
        matchedFormFieldIds = ids,
    )
}

@RequiresApi(31)
private fun AssistStructure.ViewNode.studyWebViewSnapshot(
    recipe: StudyWebViewForm,
    resources: Resources,
): StudyWebViewNode<AutofillId> {
    val html = htmlInfo
    val attributes = html?.attributes.orEmpty().mapNotNull { attribute ->
        val name = attribute.first
        if (name != null && name in formAttributes) name to attribute.second.orEmpty() else null
    }
    val compiledResource = idEntry?.takeIf { entry ->
        id != View.NO_ID && hasCompiledStudyId(resources, recipe.association.packageName, entry)
    }
    val protectedInputId = when (recipe) {
        StudyWebViewForm.BOX_IDENTIFIER -> "login-email"
        StudyWebViewForm.AMAZON_SHOPPING -> "ap_email_login"
        StudyWebViewForm.AMAZON_SHOPPING_SIGNUP, StudyWebViewForm.AMAZON_SHOPPING_SIGNUP_TWO_FIELDS -> "ap_password"
        StudyWebViewForm.QUORA_SIGNUP -> "password"
        else -> null
    }
    val hasExistingValue = html?.tag == "input" && if (recipe == StudyWebViewForm.BOX) {
        ("name" to "login") in attributes && autofillValue != null
    } else {
        val isBoxSignupInput = recipe == StudyWebViewForm.BOX_SIGNUP &&
            (("name" to "email") in attributes || ("name" to "password") in attributes)
        (isBoxSignupInput || (protectedInputId != null && ("id" to protectedInputId) in attributes)) &&
            autofillValue?.let { !it.isText || !it.textValue.isNullOrEmpty() } == true
    }
    return StudyWebViewNode(
        id = autofillId, resource = compiledResource, className = className,
        hostname = webDomain, scheme = webScheme, tag = html?.tag, attributes = attributes,
        hints = autofillHints.orEmpty().map { it.orEmpty() }, visibility = visibility, enabled = isEnabled,
        focused = isFocused, focusable = isFocusable, autofillType = autofillType,
        hasExistingValue = hasExistingValue,
        children = (0 until childCount).map { getChildAt(it).studyWebViewSnapshot(recipe, resources) },
    )
}
