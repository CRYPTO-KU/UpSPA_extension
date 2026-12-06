package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.pm.PackageManager
import android.content.res.Resources
import android.view.View
import android.view.autofill.AutofillId
import androidx.annotation.RequiresApi
import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val BOX_PACKAGE = "com.box.android"
internal const val BOX_VERSION = 7070687L
internal const val BOX_SIGNER = "5e6e4b828299ca01d7a492211fcc88fa68050baaa25a50ea69596fd2a3e6b366"
internal const val QUORA_PACKAGE = "com.quora.android"
internal const val QUORA_VERSION = 30295L
internal const val QUORA_SIGNER = "a0e40ba626dd2e403e2463cc82f3caaf02bb59943b3b1f06eafabaaa8d43984c"

private const val WEB_VIEW = "android.webkit.WebView"
private val formAttributes = setOf("id", "name", "type", "autocomplete", "maxlength", "visibility")

internal data class StudyWebViewInput(
    val id: String,
    val name: String,
    val type: String,
    val hints: List<String>,
    val visibility: Int = View.VISIBLE,
) {
    val attributes = mapOf("id" to id, "name" to name, "type" to type, "maxlength" to "-1")
}

internal enum class StudyWebViewSignIn(
    val association: StudyNativeAssociation,
    val activity: String,
    val version: Long,
    val layoutPath: List<String>,
    val inputs: List<StudyWebViewInput>,
    val roles: List<Role>,
    val purpose: StudyFillPurpose,
    val backgroundWebViewPath: List<String>? = null,
) {
    BOX(
        StudyNativeAssociation.BOX, "$BOX_PACKAGE.activities.login.CustomOAuthActivity", BOX_VERSION,
        listOf("action_bar_root", "oauth_container", "oauthview"),
        listOf(
            StudyWebViewInput("", "login", "text", listOf("username"), View.INVISIBLE),
            StudyWebViewInput("password-login", "password", "password", listOf("current-password")),
            StudyWebViewInput("", "_pw_sql", "text", listOf("off"), View.INVISIBLE),
        ),
        listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT, Role.UNKNOWN), StudyFillPurpose.CONFIRM_PASSWORD,
    ),
    QUORA(
        StudyNativeAssociation.QUORA, "$QUORA_PACKAGE.components.activities.FullScreenActivity", QUORA_VERSION,
        listOf(
            "action_bar_root", "quora_content", "main_content", "pages_hook", "actionview_wrapper",
            "actionview_content", "qwvf", "swiperefresh", "webview",
        ),
        listOf(
            StudyWebViewInput("email", "email", "email", listOf("username")),
            StudyWebViewInput("password", "password", "password", listOf("current-password")),
        ),
        listOf(Role.EMAIL, Role.PASSWORD_CURRENT), StudyFillPurpose.SIGN_IN,
        backgroundWebViewPath = listOf(
            "action_bar_root", "quora_content", "main_content", "root_hook", "content", "qwvf",
            "swiperefresh", "webview",
        ),
    );

    val passwordIndex: Int get() = roles.indexOf(Role.PASSWORD_CURRENT)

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
    val autofillType: Int = View.AUTOFILL_TYPE_NONE,
    val hasAccountValue: Boolean = false,
    val children: List<StudyWebViewNode<Id>> = emptyList(),
)

/** Match the one publisher-signed WebView form whose exact HTTPS hostname Android reports. */
internal fun <Id : Any> matchStudyWebViewFields(recipe: StudyWebViewSignIn, root: StudyWebViewNode<Id>): List<Id>? {
    val paths = mutableListOf<List<StudyWebViewNode<Id>>>()
    fun visit(node: StudyWebViewNode<Id>, ancestors: List<StudyWebViewNode<Id>>) {
        val path = ancestors + node
        paths.add(path)
        node.children.forEach { visit(it, path) }
    }
    visit(root, emptyList())
    val originPath = paths.singleOrNull { it.last().hostname != null || it.last().scheme != null } ?: return null
    val form = originPath.last()
    if (form.hostname != recipe.association.origin.removePrefix("https://") || form.scheme != "https" ||
        form.className != WEB_VIEW || form.tag != "form" || !form.enabled ||
        originPath.any { it.visibility != View.VISIBLE } || originPath.mapNotNull { it.resource } != recipe.layoutPath ||
        form.children.size != recipe.inputs.size
    ) return null

    val fields = form.children
    val ids = fields.map { it.id ?: return null }
    if (ids.distinct().size != ids.size) return null
    val nodes = paths.map { it.last() }
    if (ids.any { id -> nodes.count { it.id == id } != 1 }) return null

    // Quora keeps an empty background WebView behind the active sign-in form.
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
                        (node.visibility == View.VISIBLE || node.focused))
                )
        }
    ) return null
    for ((index, field) in fields.withIndex()) {
        val expected = recipe.inputs[index]
        if (field.tag != "input" || field.className != null || field.resource != null || field.children.isNotEmpty() ||
            !field.enabled || field.autofillType != View.AUTOFILL_TYPE_TEXT || field.visibility != expected.visibility ||
            field.hints != expected.hints || field.attributes.size != expected.attributes.size ||
            field.attributes.toMap() != expected.attributes || field.focused != (index == recipe.passwordIndex) ||
            field.hasAccountValue
        ) return null
    }
    return ids
}

@RequiresApi(31)
@Suppress("DEPRECATION")
internal fun verifyStudyWebViewSignIn(packageManager: PackageManager, structure: AssistStructure): VerifiedStudyForm? {
    val component = structure.activityComponent ?: return null
    val recipe = StudyWebViewSignIn.entries.singleOrNull {
        component.packageName == it.association.packageName && component.className == it.activity
    } ?: return null
    if (structure.windowNodeCount != 1) return null
    val activity = packageManager.getActivityInfo(component, 0)
    if (activity.name != component.className || activity.packageName != component.packageName ||
        !activity.enabled || !activity.applicationInfo.enabled || activity.targetActivity != null
    ) return null
    val app = packageManager.getPackageInfo(component.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = app.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint()
    if (!recipe.matchesInstallation(app.packageName, component.className, app.longVersionCode, signer)) return null

    val root = structure.getWindowNodeAt(0).rootViewNode ?: return null
    if (!hasBoundedStudyTree(
            root,
            acceptsNode = { it.htmlInfo?.attributes.orEmpty().size <= 32 && it.autofillHints.orEmpty().size <= 8 },
            childCount = { it.childCount },
            childAt = { node, index -> node.getChildAt(index) },
        )
    ) return null
    val resources = packageManager.getResourcesForApplication(component.packageName)
    val ids = matchStudyWebViewFields(recipe, root.studyWebViewSnapshot(recipe, resources)) ?: return null
    val fields = ids.zip(recipe.roles).map { (id, role) ->
        FieldClassifier.Field(id, "", emptyList(), null, role == Role.PASSWORD_CURRENT, "", role, 1)
    }
    return VerifiedStudyForm(
        StudyDestination(recipe.association.origin, recipe.purpose),
        FieldClassifier.Result(fields, FieldClassifier.ScreenIntent.LOGIN),
        nativeAssociation = recipe.association,
        requiredRequestFocus = ids[recipe.passwordIndex],
        webViewFieldIds = ids,
    )
}

@RequiresApi(31)
private fun AssistStructure.ViewNode.studyWebViewSnapshot(
    recipe: StudyWebViewSignIn,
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
    return StudyWebViewNode(
        id = autofillId, resource = compiledResource, className = className,
        hostname = webDomain, scheme = webScheme, tag = html?.tag, attributes = attributes,
        hints = autofillHints.orEmpty().map { it.orEmpty() }, visibility = visibility, enabled = isEnabled,
        focused = isFocused, autofillType = autofillType,
        hasAccountValue = recipe == StudyWebViewSignIn.BOX && html?.tag == "input" &&
            ("name" to "login") in attributes && autofillValue != null,
        children = (0 until childCount).map { getChildAt(it).studyWebViewSnapshot(recipe, resources) },
    )
}
