package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyWebViewSignInTest {
    private val box = StudyWebViewSignIn.BOX
    private val quora = StudyWebViewSignIn.QUORA

    @Test
    fun `the Box form binds all inputs and returns only a confirmed password role`() {
        assertEquals(listOf("account", "current", "helper"), matchStudyWebViewFields(box, boxTree()))
        assertEquals(StudyFillPurpose.CONFIRM_PASSWORD, box.purpose)
        assertEquals(listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT, Role.UNKNOWN), box.roles)
        assertTrue(StudyDestination(BOX_ORIGIN, box.purpose).acceptsAccountIdentifier("study@example.invalid"))
        assertFalse(StudyDestination(BOX_ORIGIN, box.purpose).acceptsAccountIdentifier("study"))
    }

    @Test
    fun `the Quora form binds the paired email and current password and discards hidden native inputs`() {
        assertEquals(listOf("email", "current"), matchStudyWebViewFields(quora, quoraTree()))
        assertEquals(StudyFillPurpose.SIGN_IN, quora.purpose)
        assertEquals(listOf(Role.EMAIL, Role.PASSWORD_CURRENT), quora.roles)
        assertTrue(quora.matchesInstallation("com.quora.android", "com.quora.android.components.activities.FullScreenActivity",
            30295L, "a0e40ba626dd2e403e2463cc82f3caaf02bb59943b3b1f06eafabaaa8d43984c"))
        assertFalse(quora.matchesInstallation("com.quora.android", quora.activity, 30296L, QUORA_SIGNER))
        assertFalse(quora.matchesInstallation("com.quora.android", quora.activity, 30295L, BOX_SIGNER))
        assertFalse(quora.matchesInstallation("com.quora.android", "com.quora.android.LauncherActivity", 30295L, QUORA_SIGNER))
        assertFalse(quora.matchesInstallation("com.box.android", quora.activity, 30295L, QUORA_SIGNER))
    }

    @Test
    fun `missing conflicting or additional origin and layout evidence is rejected`() {
        val invalidBoxForms = listOf(
            boxForm.copy(hostname = "account.box.com:443"),
            boxForm.copy(hostname = "other.box.com"),
            boxForm.copy(scheme = "http"),
            boxForm.copy(scheme = null),
            boxForm.copy(resource = "other"),
            boxForm.copy(tag = "iframe"),
            boxForm.copy(children = listOf(boxFields.first().copy(hostname = "account.box.com")) + boxFields.drop(1)),
        )
        invalidBoxForms.forEach { assertNull(matchStudyWebViewFields(box, boxTree(it))) }
        val extraWrapper = StudyWebViewNode(resource = "unqualified_container", children = listOf(boxForm))
        assertNull(matchStudyWebViewFields(box, boxTree(extraWrapper)))
        val twoOrigins = boxTree().copy(children = boxTree().children + quoraForm)
        assertNull(matchStudyWebViewFields(box, twoOrigins))
        assertNull(matchStudyWebViewFields(quora, quoraTree().copy(children = quoraTree().children + boxForm)))
    }

    @Test
    fun `Quora allows its exact empty background WebView and rejects unexpected content or layout`() {
        for (changed in listOf(
            backgroundWebView.copy(children = listOf(StudyWebViewNode(id = "extra"))),
            backgroundWebView.copy(focused = true),
            backgroundWebView.copy(resource = "unverified_webview"),
            backgroundWebView.copy(tag = "form"),
        )) {
            assertNull(matchStudyWebViewFields(quora, quoraTree(background = changed)))
        }
    }

    @Test
    fun `changed fields or a different focused control cannot authorize password delivery`() {
        val (account, password, helper) = boxFields
        val rejected = listOf(
            listOf(account.copy(hasAccountValue = true), password, helper),
            listOf(account.copy(visibility = View.VISIBLE), password, helper),
            listOf(account, password.copy(focused = false), helper),
            listOf(account, password.copy(visibility = View.INVISIBLE), helper),
            listOf(account, password.copy(hints = listOf("new-password")), helper),
            listOf(account, password.copy(attributes = password.attributes + ("id" to "different")), helper),
            listOf(account, password.copy(id = account.id), helper),
            listOf(password, account, helper),
            listOf(account, password),
        )
        rejected.forEach { assertNull(matchStudyWebViewFields(box, boxTree(boxForm.copy(children = it)))) }
        val duplicate = boxTree().copy(children = boxTree().children + StudyWebViewNode(id = "current"))
        assertNull(matchStudyWebViewFields(box, duplicate))
        val (email, quoraPassword) = quoraFields
        assertNull(matchStudyWebViewFields(quora, quoraTree(quoraForm.copy(children = listOf(
            email.copy(focused = true), quoraPassword.copy(focused = false),
        )))))
        val otherEditor = StudyWebViewNode(id = "search", autofillType = View.AUTOFILL_TYPE_TEXT)
        assertNull(matchStudyWebViewFields(quora, quoraTree().copy(children = quoraTree().children + otherEditor)))
    }

    private val boxFields = listOf(
        input("account", "", "login", "text", "username", visibility = View.INVISIBLE),
        input("current", "password-login", "password", "password", "current-password", focused = true),
        input("helper", "", "_pw_sql", "text", "off", visibility = View.INVISIBLE),
    )
    private val boxForm = StudyWebViewNode(
        resource = "oauthview", className = "android.webkit.WebView", tag = "form",
        hostname = "account.box.com", scheme = "https", children = boxFields,
    )

    private fun boxTree(form: StudyWebViewNode<String> = boxForm) = wrap(listOf("action_bar_root", "oauth_container"), form)

    private val quoraFields = listOf(
        input("email", "email", "email", "email", "username"),
        input("current", "password", "password", "password", "current-password", focused = true),
    )
    private val quoraForm = StudyWebViewNode(
        resource = "webview", className = "android.webkit.WebView", tag = "form", hostname = "www.quora.com", scheme = "https",
        children = quoraFields,
    )

    private val backgroundWebView = StudyWebViewNode<String>(resource = "webview", className = "android.webkit.WebView")

    private fun quoraTree(
        form: StudyWebViewNode<String> = quoraForm,
        background: StudyWebViewNode<String> = backgroundWebView,
    ): StudyWebViewNode<String> {
        val login = wrap(listOf("pages_hook", "actionview_wrapper", "actionview_content", "qwvf", "swiperefresh"), form)
        val home = wrap(listOf("root_hook", "content", "qwvf", "swiperefresh"), background)
        val dormantSearch = StudyWebViewNode(id = "search", visibility = View.GONE, autofillType = View.AUTOFILL_TYPE_TEXT)
        val content = StudyWebViewNode(resource = "main_content", children = listOf(login, home, dormantSearch))
        return wrap(listOf("action_bar_root", "quora_content"), content)
    }

    private fun wrap(resources: List<String>, leaf: StudyWebViewNode<String>) =
        resources.foldRight(leaf) { resource, child -> StudyWebViewNode(resource = resource, children = listOf(child)) }

    private fun input(
        fieldId: String,
        htmlId: String,
        name: String,
        type: String,
        hint: String,
        visibility: Int = View.VISIBLE,
        focused: Boolean = false,
    ) = StudyWebViewNode(
        id = fieldId, tag = "input", autofillType = View.AUTOFILL_TYPE_TEXT,
        attributes = listOf("name" to name, "type" to type, "id" to htmlId, "maxlength" to "-1"),
        hints = listOf(hint), visibility = visibility, focused = focused,
    )
}
