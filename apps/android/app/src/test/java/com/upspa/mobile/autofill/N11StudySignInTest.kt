package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class N11StudySignInTest {
    @Test
    fun `each observed stage authorizes only its focused field and preserves the email id`() {
        val first = checkNotNull(matchFocusedChromeStudyForm(form(passwordVisible = false)))
        assertEquals(StudyDestination(N11_ORIGIN, StudyFillPurpose.USERNAME_STEP), first.recipe.destination)
        assertEquals(listOf(Role.EMAIL, Role.UNKNOWN), first.recipe.fieldRoles)
        assertEquals("email-id", first.stagedIdentifierId)

        val second = checkNotNull(matchFocusedChromeStudyForm(form(passwordVisible = true)))
        assertEquals(StudyDestination(N11_ORIGIN, StudyFillPurpose.PASSWORD_STEP), second.recipe.destination)
        assertEquals(listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT), second.recipe.fieldRoles)
        assertEquals(first.stagedIdentifierId, second.stagedIdentifierId)
    }

    @Test
    fun `password stage requires the exact host unnamed form and visible email evidence`() {
        val second = form(passwordVisible = true)
        val (email, password) = second.children
        val changes = listOf(
            second.copy(host = "m.n11.com", children = second.children.map { it.copy(host = "m.n11.com") }),
            second.copy(attributes = emptyList()),
            second.copy(attributes = listOf("name" to "login")),
            second.copy(children = listOf(email.copy(focused = true), password.copy(focused = false))),
            second.copy(children = listOf(email.copy(visible = false), password)),
            second.copy(children = listOf(email, password.copy(visible = false))),
            second.copy(children = listOf(email, password.copy(enabled = false))),
            second.copy(children = listOf(email.copy(host = "m.n11.com"), password)),
            second.copy(children = listOf(email, password.copy(id = email.id))),
            second.copy(children = listOf(password)),
        )
        for (changed in changes) assertNull(matchFocusedChromeStudyForm(changed))
    }

    private fun form(passwordVisible: Boolean) = ChromeStudyNode(
        host = "www.n11.com",
        scheme = "https",
        tag = "form",
        attributes = listOf("name" to ""),
        children = listOf(
            input("email", "text", visible = true, focused = !passwordVisible),
            input("password", "password", visible = passwordVisible, focused = passwordVisible),
        ),
    )

    private fun input(name: String, type: String, visible: Boolean, focused: Boolean) = ChromeStudyNode(
        host = "www.n11.com",
        scheme = "https",
        tag = "input",
        attributes = listOf(
            "name" to name, "id" to name, "type" to type, "maxlength" to "-1",
            "visibility" to if (type == "password") "invisible" else "visible",
        ),
        id = "$name-id",
        autofillType = View.AUTOFILL_TYPE_TEXT,
        visible = visible,
        focused = focused,
    )
}
