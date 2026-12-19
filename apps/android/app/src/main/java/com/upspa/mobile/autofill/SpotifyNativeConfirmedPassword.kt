package com.upspa.mobile.autofill

import android.text.InputType
import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import com.upspa.mobile.autofill.FieldClassifier.ScreenIntent

/** The signed native sign-in password form omits the email entered on the previous screen. */
internal fun matchSpotifyNativeConfirmedPassword(
    result: FieldClassifier.Result,
    viewClass: String?,
    inputType: Int,
    importance: Int,
    focused: Boolean,
    exactCompiledLayout: Boolean,
    treeSize: Int,
): VerifiedStudyForm? {
    val field = result.fields.singleOrNull() ?: return null
    if (!focused || !exactCompiledLayout || treeSize != 9 || viewClass != "android.widget.EditText" ||
        inputType != (InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD) ||
        importance != View.IMPORTANT_FOR_AUTOFILL_AUTO || result.intent != ScreenIntent.LOGIN ||
        field.debugKey != viewClass || field.role != Role.PASSWORD_CURRENT || field.tier != 1 ||
        !field.passwordInput || field.hints != listOf("password") || field.htmlAutocomplete != null
    ) return null
    return VerifiedStudyForm(StudyDestination(SPOTIFY_ORIGIN, StudyFillPurpose.CONFIRM_PASSWORD), result)
}
