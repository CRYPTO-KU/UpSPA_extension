package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.res.Resources
import android.os.Build
import android.text.InputType
import android.view.View
import androidx.annotation.RequiresApi
import com.upspa.mobile.autofill.FieldClassifier.Role

private const val EDIT_TEXT = "android.widget.EditText"
private const val SIGN_IN_TREE_SIZE = 8
private val signInAncestors = listOf(
    "action_bar_root" to "android.widget.LinearLayout",
    "rootView" to "android.view.ViewGroup",
    "fragment_container" to "android.widget.FrameLayout",
)
private val signInAncestorNames = signInAncestors.map { it.first }.toSet()

internal data class DropboxSignInField(
    val inputType: Int,
    val importance: Int,
    val focusable: Boolean,
    val focused: Boolean,
)

private val signInFields = listOf(
    DropboxSignInField(InputType.TYPE_NULL, View.IMPORTANT_FOR_AUTOFILL_AUTO, focusable = true, focused = false),
    DropboxSignInField(
        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
        View.IMPORTANT_FOR_AUTOFILL_AUTO,
        focusable = true,
        focused = true,
    ),
)

/** This matches the paired shape only. It does not establish the previously selected account. */
@RequiresApi(Build.VERSION_CODES.P)
internal fun dropboxNativeSignInForm(
    root: AssistStructure.ViewNode,
    resources: Resources,
    result: FieldClassifier.Result,
): VerifiedStudyForm? {
    val ids = result.fields.map { it.autofillId ?: return null }
    if (ids.size != signInFields.size || ids.toSet().size != ids.size) return null
    val paths = ids.associateWith { mutableListOf<List<AssistStructure.ViewNode>>() }
    var treeSize = 0

    // The caller has already verified a single native, bounded window for the pinned activity.
    fun visit(node: AssistStructure.ViewNode, parents: List<AssistStructure.ViewNode>): Boolean {
        if (++treeSize > SIGN_IN_TREE_SIZE) return false
        val path = parents + node
        paths[node.autofillId]?.add(path)
        return (0 until node.childCount).all { visit(node.getChildAt(it), path) }
    }

    if (!visit(root, emptyList())) return null
    val fieldPaths = ids.map { paths.getValue(it).singleOrNull() ?: return null }
    val parents = fieldPaths.first().dropLast(1)
    if (parents != fieldPaths.last().dropLast(1)) return null
    val compiledParents = parents.filter { it.idEntry in signInAncestorNames }
    if (compiledParents.size != signInAncestors.size || compiledParents.zip(signInAncestors).any { (node, expected) ->
            node.className != expected.second || !node.hasCompiledStudyId(resources, DROPBOX_PACKAGE, expected.first)
        }
    ) return null

    val fields = fieldPaths.map { path ->
        val node = path.last()
        if (path.any { !it.isEnabled || it.visibility != View.VISIBLE } ||
            node.className != EDIT_TEXT || node.childCount != 0 || node.autofillType != View.AUTOFILL_TYPE_TEXT ||
            node.idEntry != null
        ) return null
        DropboxSignInField(node.inputType, node.importantForAutofill, node.isFocusable, node.isFocused)
    }
    return dropboxNativeSignInForm(result, treeSize, fields)
}

internal fun dropboxNativeSignInForm(
    result: FieldClassifier.Result,
    treeSize: Int,
    fields: List<DropboxSignInField>,
): VerifiedStudyForm? {
    if (treeSize != SIGN_IN_TREE_SIZE || fields != signInFields ||
        result.intent != FieldClassifier.ScreenIntent.LOGIN || result.fields.size != signInFields.size ||
        result.fields.any { it.debugKey != EDIT_TEXT || it.tier != 1 || it.htmlAutocomplete != null }
    ) return null
    val (email, password) = result.fields
    if (email.role != Role.EMAIL || email.passwordInput || email.hints != listOf("emailAddress") ||
        password.role != Role.PASSWORD_CURRENT || !password.passwordInput || password.hints != listOf("password")
    ) return null
    return VerifiedStudyForm(StudyDestination(DROPBOX_ORIGIN, StudyFillPurpose.SIGN_IN), result)
}
