package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.res.Resources
import android.text.InputType
import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import com.upspa.mobile.autofill.FieldClassifier.ScreenIntent

private const val EDITOR = "android.widget.EditText"
private const val PAIRED_SIGN_IN_NODE_COUNT = 12
private val signInLayout = listOf("action_bar_root", "decor_layout_coordinatorlayout", "decor_layout_content_container")

/** The consumer email/password screen reached through the signed app's alternate sign-in route. */
internal fun matchEbayNativeSignIn(
    root: AssistStructure.ViewNode,
    resources: Resources,
    result: FieldClassifier.Result,
): VerifiedStudyForm? {
    val ids = result.fields.map { it.autofillId ?: return null }
    if (ids.size != 2 || ids[0] == ids[1] || root.className != "android.widget.FrameLayout") return null
    val paths = ids.associateWith { mutableListOf<List<AssistStructure.ViewNode>>() }
    var nodeCount = 0
    fun visit(node: AssistStructure.ViewNode, parents: List<AssistStructure.ViewNode>): Boolean {
        if (++nodeCount > PAIRED_SIGN_IN_NODE_COUNT || node.isAssistBlocked) return false
        val path = parents + node
        paths[node.autofillId]?.add(path)
        return (0 until node.childCount).all { visit(node.getChildAt(it), path) }
    }
    if (!visit(root, emptyList())) return null
    val fieldPaths = ids.map { paths.getValue(it).singleOrNull() ?: return null }
    val editors = fieldPaths.map { it.last() }
    val (identifier, password) = editors
    if (identifier.inputType != InputType.TYPE_NULL ||
        password.inputType != (InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD) ||
        editors.any {
            it.className != EDITOR || it.idEntry != null || it.childCount != 0 || !it.isFocusable ||
                it.autofillType != View.AUTOFILL_TYPE_TEXT || it.importantForAutofill != View.IMPORTANT_FOR_AUTOFILL_AUTO
        }
    ) return null

    val hasCompiledLayout = fieldPaths.all { path ->
        val ancestors = path.dropLast(1).filter { it.idEntry in signInLayout }
        path.all { it.isEnabled && it.visibility == View.VISIBLE } && ancestors.size == signInLayout.size &&
            ancestors.zip(signInLayout).all { (node, id) -> node.hasCompiledStudyId(resources, EBAY_PACKAGE, id) }
    }
    return ebayNativeSignInForm(result, nodeCount, hasCompiledLayout, !identifier.isFocused && password.isFocused)
        ?.copy(requiredRequestFocus = ids[1], matchedFormFieldIds = ids)
}

internal fun ebayNativeSignInForm(
    result: FieldClassifier.Result,
    nodeCount: Int,
    hasCompiledLayout: Boolean,
    passwordFocused: Boolean,
): VerifiedStudyForm? {
    val fields = result.fields
    if (nodeCount != PAIRED_SIGN_IN_NODE_COUNT || !hasCompiledLayout || !passwordFocused ||
        result.intent != ScreenIntent.LOGIN || fields.size != 2 ||
        fields.any { it.debugKey != EDITOR || it.tier != 1 || it.htmlAutocomplete != null }
    ) return null
    val (identifier, password) = fields
    if (identifier.role != Role.USERNAME || identifier.passwordInput || identifier.hints != listOf("username", "emailAddress") ||
        password.role != Role.PASSWORD_CURRENT || !password.passwordInput || password.hints != listOf("password")
    ) return null
    return VerifiedStudyForm(StudyDestination(EBAY_ORIGIN, StudyFillPurpose.SIGN_IN), result)
}
