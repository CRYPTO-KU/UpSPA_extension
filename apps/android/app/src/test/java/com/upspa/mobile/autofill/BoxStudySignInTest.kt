package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BoxStudySignInTest {
    private val fields = listOf(
        ChromeFormField("", "login", "text", emptyList()),
        ChromeFormField("", "password", "password", emptyList()),
        ChromeFormField("", "_pw_sql", "text", emptyList(), eligible = false, explicitlyHidden = true),
    )

    @Test
    fun `matches the paired form and leaves the hidden input outside the fill`() {
        val nodes = fields.mapIndexed { index, field ->
            ChromeStudyNode(
                host = BOX_HOST,
                scheme = "https",
                tag = "input",
                attributes = listOf(
                    "id" to checkNotNull(field.id), "name" to checkNotNull(field.name),
                    "type" to checkNotNull(field.type),
                    "visibility" to if (field.explicitlyHidden) "invisible" else "visible",
                    "maxlength" to "-1",
                ),
                id = index,
                autofillType = View.AUTOFILL_TYPE_TEXT,
                visible = !field.explicitlyHidden,
                focused = index == 1,
            )
        }
        val form = ChromeStudyNode(
            host = BOX_HOST, scheme = "https", tag = "form",
            attributes = listOf("name" to "login-form"), children = nodes,
        )
        val match = checkNotNull(matchFocusedChromeStudyForm(ChromeStudyNode(children = listOf(form))))

        assertEquals(StudyDestination(BOX_ORIGIN, StudyFillPurpose.SIGN_IN), match.recipe.destination)
        assertEquals(listOf(0, 1, 2), match.ids)
        assertEquals(listOf(Role.USERNAME, Role.PASSWORD_CURRENT, Role.UNKNOWN), match.recipe.fieldRoles)
        assertNull(match.stagedIdentifierId)
    }

    @Test
    fun `requires the exact Box host and complete eligible controls`() {
        val (identifier, password, hidden) = fields
        assertNull(matchChromeStudyForm("app.box.com", "login-form", fields))
        assertNull(matchChromeStudyForm("$BOX_HOST.example.invalid", "login-form", fields))
        assertNull(matchChromeStudyForm(BOX_HOST, "password-reset", fields))

        for (invalidFields in listOf(
            listOf(identifier, password),
            fields.reversed(),
            listOf(identifier, password, hidden.copy(name = "confirmation")),
            listOf(identifier, password, hidden.copy(eligible = true, explicitlyHidden = false)),
            listOf(identifier, password.copy(hints = listOf("new-password")), hidden),
            listOf(identifier, password.copy(maxLength = 19), hidden),
        )) {
            assertNull(matchChromeStudyForm(BOX_HOST, "login-form", invalidFields))
        }
    }
}
