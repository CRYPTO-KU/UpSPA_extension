package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.res.Resources
import android.os.Build
import android.text.InputType
import android.view.View
import androidx.annotation.RequiresApi
import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val ZOOM_SIGNUP_ACTIVITY = "com.zipow.videobox.CreateAccountActivity"
private val signupEditors = listOf("txtFirstName", "txtLastName", "txtPassword")
private const val FRAME_LAYOUT = "android.widget.FrameLayout"
private const val LINEAR_LAYOUT = "android.widget.LinearLayout"
private const val EDIT_TEXT = "android.widget.EditText"
private const val BUTTON = "android.widget.Button"
private const val PASSWORD_INPUT = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD

/** The signed activity is opened after Zoom verifies the signup email. Only the password is filled. */
@RequiresApi(Build.VERSION_CODES.P)
internal fun matchZoomNativeSignupForm(
    root: AssistStructure.ViewNode,
    resources: Resources,
    classified: FieldClassifier.Result,
): VerifiedStudyForm? {
    if (!root.isVisibleContainer(FRAME_LAYOUT, 1)) return null
    val content = root.getChildAt(0)
    if (!content.isVisibleContainer(LINEAR_LAYOUT, 2) || content.getChildAt(0).childCount != 0) return null
    val form = content.getChildAt(1)
    if (!form.isVisibleContainer(FRAME_LAYOUT, 8)) return null
    val titleBar = form.getChildAt(0)
    if (!titleBar.isVisibleContainer(LINEAR_LAYOUT, 1) ||
        !titleBar.getChildAt(0).isZoomSignupControl(resources, "txtTitle", "android.widget.TextView") ||
        !form.getChildAt(5).isZoomSignupControl(resources, "zm_signup_pwd_show_btn", BUTTON) ||
        !form.getChildAt(7).isZoomSignupControl(resources, "btnCreateAccount", BUTTON) ||
        form.getChildAt(7).isEnabled || form.getChildAt(1).childCount != 0 || form.getChildAt(6).childCount != 0
    ) return null

    val editors = (2..4).map(form::getChildAt)
    val editorIds = editors.map { it.autofillId ?: return null }
    if (editorIds.distinct().size != editors.size || classified.fields.map { it.autofillId } != editorIds) return null
    for ((index, editor) in editors.withIndex()) {
        val isPassword = index == editors.lastIndex
        val expectedInputType = if (isPassword) PASSWORD_INPUT else InputType.TYPE_CLASS_TEXT
        if (!editor.isZoomSignupControl(resources, signupEditors[index], EDIT_TEXT) ||
            !editor.isEnabled || !editor.isFocusable || editor.inputType != expectedInputType ||
            editor.autofillType != View.AUTOFILL_TYPE_TEXT || editor.importantForAutofill != View.IMPORTANT_FOR_AUTOFILL_YES ||
            editor.isFocused != isPassword
        ) return null
    }
    val existingPassword = editors.last().autofillValue
    if (existingPassword != null && (!existingPassword.isText || !existingPassword.textValue.isNullOrEmpty())) return null

    return zoomNativeSignupResult(classified)?.let { result ->
        VerifiedStudyForm(
            StudyDestination(ZOOM_ORIGIN, StudyFillPurpose.SIGN_UP),
            result,
            requiredRequestFocus = editorIds.last(),
            matchedFormFieldIds = editorIds,
        )
    }
}

internal fun zoomNativeSignupResult(classified: FieldClassifier.Result): FieldClassifier.Result? {
    val fields = classified.fields
    if (fields.map { it.debugKey } != signupEditors || fields.any { it.htmlAutocomplete != null } ||
        fields.take(2).any { it.passwordInput || it.hints.isNotEmpty() }
    ) return null
    val password = fields.last()
    if (!password.passwordInput || password.hints != listOf("passwordAuto") ||
        password.role != Role.PASSWORD_CURRENT || password.tier != 2
    ) return null
    return FieldClassifier.Result(listOf(password.copy(role = Role.PASSWORD_NEW)), FieldClassifier.ScreenIntent.REGISTRATION)
}

@RequiresApi(Build.VERSION_CODES.P)
private fun AssistStructure.ViewNode.isVisibleContainer(expectedClass: String, expectedChildren: Int) =
    isEnabled && visibility == View.VISIBLE && className == expectedClass &&
        autofillType == View.AUTOFILL_TYPE_NONE && childCount == expectedChildren

@RequiresApi(Build.VERSION_CODES.P)
private fun AssistStructure.ViewNode.isZoomSignupControl(resources: Resources, name: String, expectedClass: String) =
    visibility == View.VISIBLE && className == expectedClass && childCount == 0 &&
        hasCompiledStudyId(resources, ZOOM_PACKAGE, name)
