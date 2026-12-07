package com.upspa.mobile.autofill

import android.text.InputType
import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import com.upspa.mobile.autofill.FieldClassifier.ScreenIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoomNativeConfirmedPasswordTest {
    private val password = FieldClassifier.Field(
        null, "txtPassword", listOf("passwordAuto"), null, true, "txtPassword", Role.PASSWORD_CURRENT, 2,
    )
    private val observed = FieldClassifier.Result(listOf(password), ScreenIntent.LOGIN)
    private val passwordInput = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD or
        InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS

    @Test
    fun `a verified Zoom password request requires confirmation of a saved email`() {
        val form = checkNotNull(match())
        assertEquals(StudyDestination("https://zoom.us", StudyFillPurpose.CONFIRM_PASSWORD), form.destination)
        assertEquals(listOf(Role.PASSWORD_CURRENT), form.classified.fillable.map { it.role })
        assertTrue(form.destination.acceptsAccountIdentifier("study@example.invalid"))
        assertFalse(form.destination.acceptsAccountIdentifier("study"))
    }

    @Test
    fun `rejects other native layouts and a request that supplies the account`() {
        assertNull(match(focused = false))
        assertNull(match(exactLayout = false))
        assertNull(match(accountOmitted = false))
        assertNull(match(treeSize = 17))
        assertNull(match(treeSize = 19))
        assertNull(match(viewClass = "android.widget.TextView"))
        assertNull(match(inputType = InputType.TYPE_CLASS_TEXT))
        assertNull(match(importance = View.IMPORTANT_FOR_AUTOFILL_AUTO))
    }

    @Test
    fun `rejects signup conflicting hints and extra fields`() {
        val newPassword = password.copy(role = Role.PASSWORD_NEW, hints = listOf("newPassword"))
        val email = password.copy(debugKey = "inputView", role = Role.EMAIL, passwordInput = false)
        assertNull(match(result = observed.copy(fields = listOf(newPassword), intent = ScreenIntent.REGISTRATION)))
        assertNull(match(result = observed.copy(fields = listOf(email, password))))
        assertNull(match(result = observed.copy(fields = listOf(password.copy(hints = listOf("passwordAuto", "username"))))))
        assertNull(match(result = observed.copy(fields = listOf(password.copy(htmlAutocomplete = "current-password")))))
    }

    private fun match(
        result: FieldClassifier.Result = observed,
        viewClass: String = "android.widget.EditText",
        inputType: Int = passwordInput,
        importance: Int = View.IMPORTANT_FOR_AUTOFILL_YES,
        focused: Boolean = true,
        exactLayout: Boolean = true,
        accountOmitted: Boolean = true,
        treeSize: Int = 18,
    ) = matchZoomNativeConfirmedPassword(result, viewClass, inputType, importance, focused, exactLayout, accountOmitted, treeSize)
}
