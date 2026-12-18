package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NetflixStudySignUpTest {
    private val host = "www.netflix.com"
    private val email = ChromeFormField("_r_j_", "email", "email", emptyList())
    private val password = ChromeFormField("_r_n_", "password", "password", emptyList())
    private val fields = listOf(email, password)
    private val reloadedFields = listOf(
        email.copy(id = "_R_5akqlalalalalemim_"),
        password.copy(id = "_R_5alalalalalalemim_"),
    )

    private val navigatedFields = listOf(email.copy(id = "_r_4_"), password.copy(id = "_r_8_"))

    @Test
    fun `every measured unnamed signup layout targets email and a new password`() {
        for (layout in listOf(fields, reloadedFields, navigatedFields)) {
            for (focused in layout.indices) assertQualifiedForm(layout, focused)
        }
    }

    private fun assertQualifiedForm(layout: List<ChromeFormField>, focused: Int) {
        val form = ChromeStudyNode(
            host = host,
            scheme = "https",
            tag = "form",
            attributes = listOf("name" to ""),
            children = layout.mapIndexed { index, field ->
                ChromeStudyNode(
                    host = host,
                    scheme = "https",
                    tag = "input",
                    attributes = listOf(
                        "id" to field.id.orEmpty(),
                        "name" to field.name.orEmpty(),
                        "type" to field.type.orEmpty(),
                        "maxlength" to "-1",
                    ),
                    hints = field.hints,
                    id = index,
                    autofillType = field.platformType,
                    focused = index == focused,
                )
            },
        )
        val match = checkNotNull(matchFocusedChromeStudyForm(form))
        assertEquals(host, match.hostname)
        assertEquals(listOf(0, 1), match.ids)
        assertEquals(
            StudyDestination("https://www.netflix.com", StudyFillPurpose.SIGN_UP),
            match.recipe.destination,
        )
        assertEquals(listOf(Role.EMAIL, Role.PASSWORD_NEW), match.recipe.fieldRoles)
    }

    @Test
    fun `signup rejects aliases named forms and mismatched fields`() {
        for (alias in listOf("netflix.com", "help.netflix.com", "www.netflix.com:443")) {
            assertNull(matchChromeStudyForm(alias, "", fields))
        }
        for (otherForm in listOf(null, "login", "registrationForm")) {
            assertNull(matchChromeStudyForm(host, otherForm, fields))
        }
        val otherFields = listOf(
            listOf(email),
            fields.reversed(),
            fields + email,
            listOf(email.copy(name = "userLoginId"), password),
            listOf(email, password.copy(id = "_r_o_")),
            listOf(email, reloadedFields[1]),
            listOf(email, password.copy(hints = listOf("current-password"))),
            listOf(email, password.copy(eligible = false, explicitlyHidden = true)),
        )
        for (other in otherFields) assertNull(matchChromeStudyForm(host, "", other))
    }

    @Test
    fun `the navigated layout requires its exact pair`() {
        val (navigatedEmail, navigatedPassword) = navigatedFields
        for (layout in listOf(
            listOf(navigatedEmail, password),
            listOf(email, navigatedPassword),
            listOf(navigatedEmail, navigatedPassword.copy(id = "_r_9_")),
            listOf(navigatedEmail.copy(hints = listOf("email")), navigatedPassword),
            listOf(navigatedEmail, navigatedPassword.copy(hints = listOf("password"))),
            listOf(navigatedEmail.copy(name = "userLoginId", type = "text"), navigatedPassword),
            listOf(navigatedPassword, navigatedEmail),
            listOf(navigatedEmail),
        )) {
            assertNull(matchChromeStudyForm(host, "", layout))
        }
        assertNull(matchChromeStudyForm("netflix.com", "", navigatedFields))
        assertNull(matchChromeStudyForm(host, "signup", navigatedFields))
        assertNull(matchChromeStudyForm(host, "", listOf(navigatedEmail, navigatedPassword.copy(maxLength = 19))))
    }

    @Test
    fun `signup requires capacity for the generated password`() {
        assertNull(matchChromeStudyForm(host, "", listOf(email, password.copy(maxLength = 19))))
        assertNotNull(matchChromeStudyForm(host, "", listOf(email, password.copy(maxLength = 20))))
    }
}
