package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubStudySignUpTest {
    private val fields = listOf(
        ChromeFormField("email", "user[email]", "email", listOf("off")),
        ChromeFormField("password", "user[password]", "password", listOf("off")),
        ChromeFormField("login", "user[login]", "text", listOf("off")),
        ChromeFormField("country-dropdown-panel-filter", "filter", "search", listOf("off"),
            eligible = false, explicitlyHidden = true),
        ChromeFormField("", "octocaptcha-token", "text", emptyList(), eligible = false, explicitlyHidden = true),
        ChromeFormField("", "required_field_1ffa", "text", emptyList(), eligible = false, explicitlyHidden = true),
    )

    @Test fun `fills email and new password while leaving other GitHub signup controls alone`() {
        val expected = VerifiedChromeStudyRecipe(
            StudyDestination(GITHUB_ORIGIN, StudyFillPurpose.SIGN_UP),
            listOf(Role.EMAIL, Role.PASSWORD_NEW, Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN),
        )
        assertEquals(expected, matchChromeStudyForm(GITHUB_HOST, "", fields))
        val reloaded = fields.dropLast(1) + fields.last().copy(name = "required_field_5d34")
        assertEquals(expected, matchChromeStudyForm(GITHUB_HOST, "", reloaded))
    }

    @Test fun `declines foreign hosts incomplete layouts and visible ancillary fields`() {
        assertNull(matchChromeStudyForm("www.github.com", "", fields))
        assertNull(matchChromeStudyForm("github.com.example.invalid", "", fields))
        assertNull(matchChromeStudyForm(GITHUB_HOST, "signup", fields))
        assertNull(matchChromeStudyForm(GITHUB_HOST, "", fields.dropLast(1)))
        assertNull(matchChromeStudyForm(GITHUB_HOST, "", fields.reversed()))
        for ((index, altered) in listOf(
            0 to fields[0].copy(eligible = false),
            1 to fields[1].copy(hints = listOf("current-password")),
            2 to fields[2].copy(name = "login"),
            3 to fields[3].copy(eligible = true, explicitlyHidden = false),
            4 to fields[4].copy(eligible = true, explicitlyHidden = false),
            5 to fields[5].copy(name = "required_field_anything"),
        )) {
            val changed = fields.toMutableList().apply { this[index] = altered }
            assertNull(matchChromeStudyForm(GITHUB_HOST, "", changed))
        }
    }

    @Test fun `the measured Chrome layout binds only the signup email and password as credential targets`() {
        val form = ChromeStudyNode(
            host = GITHUB_HOST,
            scheme = "https",
            tag = "form",
            attributes = listOf("name" to ""),
            children = fields.mapIndexed { index, field ->
                ChromeStudyNode(
                    id = index,
                    host = GITHUB_HOST,
                    scheme = "https",
                    tag = "input",
                    attributes = listOf(
                        "id" to requireNotNull(field.id), "name" to requireNotNull(field.name),
                        "type" to requireNotNull(field.type), "maxlength" to "-1",
                        "visibility" to if (field.explicitlyHidden) "invisible" else "visible",
                    ),
                    hints = field.hints,
                    visible = !field.explicitlyHidden,
                    focused = index == 1,
                    autofillType = View.AUTOFILL_TYPE_TEXT,
                )
            },
        )
        val root = ChromeStudyNode(children = listOf(form))
        val result = requireNotNull(matchFocusedChromeStudyForm(root))
        assertEquals(StudyDestination(GITHUB_ORIGIN, StudyFillPurpose.SIGN_UP), result.recipe.destination)
        assertEquals(listOf(0, 1), result.ids.zip(result.recipe.fieldRoles)
            .filter { (_, role) -> role != Role.UNKNOWN }.map { (id, _) -> id })

        val usernameFocused = form.copy(children = form.children.map { it.copy(focused = it.id == 2) })
        assertNull(matchFocusedChromeStudyForm(root.copy(children = listOf(usernameFocused))))
    }
}
