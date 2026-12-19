package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.res.Resources
import android.os.Build
import android.text.InputType
import android.view.View
import androidx.annotation.RequiresApi

internal const val ZOOM_PASSWORD_ACTIVITY = "com.zipow.videobox.login.ZmAuthActivity"
private const val PASSWORD_FIELD = "txtPassword"
private const val ACCOUNT_TITLE = "zm_display_title"
private const val NATIVE_TREE_SIZE = 18
private val compiledPasswordType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD or
    InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS

/** Matches the password screen of the pinned release after its separate email step. */
@RequiresApi(Build.VERSION_CODES.P)
internal fun matchZoomNativePasswordForm(
    root: AssistStructure.ViewNode,
    resources: Resources,
    result: FieldClassifier.Result,
): VerifiedStudyForm? {
    val fieldId = result.fields.singleOrNull()?.autofillId ?: return null
    val passwordPaths = mutableListOf<List<AssistStructure.ViewNode>>()
    val titlePaths = mutableListOf<List<AssistStructure.ViewNode>>()
    var treeSize = 0

    fun visit(node: AssistStructure.ViewNode, parents: List<AssistStructure.ViewNode>): Boolean {
        if (++treeSize > NATIVE_TREE_SIZE) return false
        val path = parents + node
        if (node.autofillId == fieldId) passwordPaths.add(path)
        if (node.idEntry == ACCOUNT_TITLE) titlePaths.add(path)
        return (0 until node.childCount).all { visit(node.getChildAt(it), path) }
    }

    if (!visit(root, emptyList())) return null
    val passwordPath = passwordPaths.singleOrNull() ?: return null
    val titlePath = titlePaths.singleOrNull() ?: return null
    if (passwordPath.size != 7 || titlePath.size != 7 ||
        passwordPath.dropLast(2) != titlePath.dropLast(2) ||
        (passwordPath + titlePath).any { !it.isEnabled || it.visibility != View.VISIBLE }
    ) return null

    val password = passwordPath.last()
    val title = titlePath.last()
    val passwordPanel = passwordPath[5]
    val titlePanel = titlePath[5]
    val exactLayout =
        passwordPanel.hasCompiledStudyId(resources, ZOOM_PACKAGE, "zm_sign_password_layout") &&
            passwordPanel.className == "android.widget.LinearLayout" && passwordPanel.childCount == 4 &&
            titlePanel.hasCompiledStudyId(resources, ZOOM_PACKAGE, "topNamePanel") &&
            titlePanel.className == "android.widget.LinearLayout" && titlePanel.childCount == 2 &&
            password.hasCompiledStudyId(resources, ZOOM_PACKAGE, PASSWORD_FIELD) &&
            password.childCount == 0 && password.autofillType == View.AUTOFILL_TYPE_TEXT && password.isFocusable &&
            title.hasCompiledStudyId(resources, ZOOM_PACKAGE, ACCOUNT_TITLE) &&
            title.className == "android.widget.TextView" && title.childCount == 0 &&
            title.autofillType == View.AUTOFILL_TYPE_NONE && !title.isFocusable
    // The account selector is used only when Android omits the displayed account.
    val accountOmitted = title.text.isNullOrEmpty() && title.contentDescription.isNullOrEmpty() && title.autofillValue == null
    return matchZoomNativeConfirmedPassword(
        result, password.className, password.inputType, password.importantForAutofill,
        password.isFocused, exactLayout, accountOmitted, treeSize,
    )?.copy(requiredRequestFocus = fieldId)
}

internal fun matchZoomNativeConfirmedPassword(
    result: FieldClassifier.Result,
    viewClass: String?,
    inputType: Int,
    importance: Int,
    focused: Boolean,
    exactLayout: Boolean,
    accountOmitted: Boolean,
    treeSize: Int,
): VerifiedStudyForm? {
    val field = result.fields.singleOrNull() ?: return null
    if (!focused || !exactLayout || !accountOmitted || treeSize != NATIVE_TREE_SIZE ||
        viewClass != "android.widget.EditText" || inputType != compiledPasswordType ||
        importance != View.IMPORTANT_FOR_AUTOFILL_YES || result.intent != FieldClassifier.ScreenIntent.LOGIN ||
        field.debugKey != PASSWORD_FIELD || field.role != FieldClassifier.Role.PASSWORD_CURRENT ||
        field.tier != 2 || !field.passwordInput || field.hints != listOf("passwordAuto") || field.htmlAutocomplete != null
    ) return null
    return VerifiedStudyForm(StudyDestination(ZOOM_ORIGIN, StudyFillPurpose.CONFIRM_PASSWORD), result)
}
