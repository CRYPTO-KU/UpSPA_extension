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

class SpotifyNativeConfirmedPasswordTest {
    private val editor = "android.widget.EditText"
    private val passwordInput = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
    private val password = FieldClassifier.Field(
        null, editor, listOf("password"), null, true, "", Role.PASSWORD_CURRENT, 1,
    )
    private val observed = FieldClassifier.Result(listOf(password), ScreenIntent.LOGIN)

    @Test
    fun `signed Spotify password form requires explicit confirmation of a saved email`() {
        val form = checkNotNull(match())
        assertEquals(StudyDestination(SPOTIFY_ORIGIN, StudyFillPurpose.CONFIRM_PASSWORD), form.destination)
        assertEquals(listOf(Role.PASSWORD_CURRENT), form.classified.fillable.map { it.role })
        assertTrue(form.destination.acceptsAccountIdentifier("study@example.test"))
        assertFalse(form.destination.acceptsAccountIdentifier("studyUser"))
    }

    @Test
    fun `rejects other layouts and a password without focus`() {
        assertNull(match(focused = false))
        assertNull(match(exactLayout = false))
        assertNull(match(treeSize = 12))
        assertNull(match(viewClass = "android.widget.TextView"))
        assertNull(match(inputType = InputType.TYPE_CLASS_TEXT))
        assertNull(match(importance = View.IMPORTANT_FOR_AUTOFILL_YES))
    }

    @Test
    fun `rejects signup and any request with more than one field`() {
        val newPassword = password.copy(role = Role.PASSWORD_NEW, hints = listOf("newPassword"))
        val email = password.copy(role = Role.EMAIL, hints = listOf("emailAddress"), passwordInput = false)
        assertNull(match(result = observed.copy(fields = listOf(newPassword), intent = ScreenIntent.REGISTRATION)))
        assertNull(match(result = observed.copy(fields = listOf(email, password))))
        assertNull(match(result = observed.copy(fields = listOf(password.copy(tier = 2)))))
        assertNull(match(result = observed.copy(fields = listOf(password.copy(htmlAutocomplete = "current-password")))))
    }

    private fun match(
        result: FieldClassifier.Result = observed,
        viewClass: String = editor,
        inputType: Int = passwordInput,
        importance: Int = View.IMPORTANT_FOR_AUTOFILL_AUTO,
        focused: Boolean = true,
        exactLayout: Boolean = true,
        treeSize: Int = 9,
    ) = matchSpotifyNativeConfirmedPassword(result, viewClass, inputType, importance, focused, exactLayout, treeSize)
}
