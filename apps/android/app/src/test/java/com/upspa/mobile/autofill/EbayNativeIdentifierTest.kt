package com.upspa.mobile.autofill

import android.text.InputType
import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EbayNativeIdentifierTest {
    private val title = "com.ebay.mobile/com.ebay.mobile.identity.user.signin.easy.EasySignInActivity"
    private val frame = EbayIdentifierBounds(0, 0, 480, 1_000)
    private val zero = EbayIdentifierBounds(0, 0, 0, 0)
    private val hints = listOf("username", "emailAddress")
    private val passiveLayout = node(
        "android.widget.LinearLayout",
        node("android.view.View").copy(bounds = zero, visibility = View.GONE),
        node("android.view.ViewGroup").copy(bounds = zero),
        node("android.widget.LinearLayout"),
    )
    private val passive = EbayIdentifierWindow(title, 0, frame, node("android.widget.FrameLayout", passiveLayout))
    private val editor = node("android.widget.EditText").copy(
        bounds = EbayIdentifierBounds(20, 690, 440, 50),
        focused = true,
        focusable = true,
        clickable = true,
        autofillType = View.AUTOFILL_TYPE_TEXT,
        hints = hints,
        autofillId = "identifier",
    )
    private val label = node("android.widget.TextView").copy(
        bounds = EbayIdentifierBounds(20, 620, 120, 27),
        hints = hints,
    )
    private val group = node("android.view.ViewGroup", editor, label).copy(focused = true)
    private val active = EbayIdentifierWindow(title, 0, frame, node("android.widget.FrameLayout", group))
    private val classifier = FieldClassifier(FieldClassifier.Policy.DEFAULT)

    @Test
    fun `pins the exact eBay installation on Android 16 and 17`() {
        val packageName = "com.ebay.mobile"
        val version = 6284002L
        val signer = "85b4015497154dfa89de308771a9fc61a64b19af1a3fb03256e8cc3a795567e5"
        for (sdk in listOf(36, 37)) {
            assertTrue(matchesEbayIdentifierInstallation(sdk, packageName, version, signer))
            assertFalse(matchesEbayIdentifierInstallation(sdk, "com.ebay.mobile.beta", version, signer))
            assertFalse(matchesEbayIdentifierInstallation(sdk, packageName, version + 1, signer))
            assertFalse(matchesEbayIdentifierInstallation(sdk, packageName, version, null))
            assertFalse(matchesEbayIdentifierInstallation(sdk, packageName, version, "0".repeat(64)))
        }
        assertFalse(matchesEbayIdentifierInstallation(35, packageName, version, signer))
        assertFalse(matchesEbayIdentifierInstallation(38, packageName, version, signer))
    }

    @Test
    fun `targets the only editor in the verified active window`() {
        assertEquals("identifier", ebayIdentifierField(listOf(passive, active)))
    }

    @Test
    fun `rejects other windows titles and bounds`() {
        for (windows in listOf(
            listOf(active, passive),
            listOf(active),
            listOf(passive, active, passive),
            listOf(passive.copy(title = "PopupWindow:123"), active),
            listOf(passive, active.copy(title = null)),
            listOf(passive.copy(display = 1), active),
            listOf(passive, active.copy(bounds = frame.copy(height = frame.height - 1))),
            listOf(passive, active.copy(root = active.root.copy(bounds = zero))),
        )) {
            assertNull(ebayIdentifierField(windows))
        }
    }

    @Test
    fun `rejects unexpected nodes and any input in the auxiliary window`() {
        val (gone, spacer, full) = passiveLayout.children
        for (layout in listOf(
            passiveLayout.copy(children = listOf(gone, spacer, full, node("android.view.View"))),
            passiveLayout.copy(children = listOf(gone, spacer.copy(focused = true), full)),
            passiveLayout.copy(children = listOf(gone, spacer, full.copy(hasWebContextOrBlock = true))),
            passiveLayout.copy(children = listOf(gone.copy(hints = hints), spacer, full)),
            passiveLayout.copy(children = listOf(gone, spacer, full.copy(autofillType = View.AUTOFILL_TYPE_TEXT))),
            passiveLayout.copy(children = listOf(gone, spacer, full.copy(autofillId = "identifier"))),
        )) {
            assertNull(ebayIdentifierField(listOf(passive.copy(root = passive.root.copy(children = listOf(layout))), active)))
        }
        assertNull(target(group.copy(children = group.children + node("android.view.View"))))
        assertNull(target(group.copy(children = group.children.reversed())))
    }

    @Test
    fun `requires the exact editor and non-input label metadata`() {
        for (unexpected in listOf(
            editor.copy(focused = false),
            editor.copy(focusable = false),
            editor.copy(clickable = false),
            editor.copy(enabled = false),
            editor.copy(visibility = View.INVISIBLE),
            editor.copy(hasResourceEntry = true),
            editor.copy(bounds = editor.bounds.copy(left = frame.width)),
            editor.copy(autofillId = null),
            editor.copy(autofillType = View.AUTOFILL_TYPE_NONE),
            editor.copy(importance = View.IMPORTANT_FOR_AUTOFILL_YES),
            editor.copy(inputType = InputType.TYPE_TEXT_VARIATION_PASSWORD),
            editor.copy(hints = hints.reversed()),
        )) {
            assertNull(target(group.copy(children = listOf(unexpected, label))))
        }
        assertNull(target(group.copy(children = listOf(editor, label.copy(focused = true)))))
        assertNull(target(group.copy(children = listOf(editor, label.copy(hints = emptyList())))))
        assertNull(target(group.copy(focused = false)))
    }

    @Test
    fun `authorizes the exact classified identifier at the eBay origin`() {
        val classified = classifier.classifyScreen(
            TestNodes.field("android.widget.EditText", hints = hints, inputType = InputType.TYPE_NULL),
        )
        val form = checkNotNull(ebayIdentifierForm(classified))
        assertEquals(StudyDestination("https://signin.ebay.com", StudyFillPurpose.IDENTIFIER_ONLY), form.destination)
        assertEquals(StudyNativeAssociation.EBAY, form.nativeAssociation)
        assertEquals(listOf(Role.USERNAME), form.classified.fillable.map { it.role })
        assertEquals(listOf(1), form.classified.fillable.map { it.tier })
        assertNull(form.stagedAccountId)

        val field = classified.fields.single()
        for (unexpected in listOf(
            field.copy(role = Role.EMAIL),
            field.copy(tier = 2),
            field.copy(hints = hints.reversed()),
            field.copy(passwordInput = true),
            field.copy(htmlAutocomplete = "username"),
        )) {
            assertNull(ebayIdentifierForm(classified.copy(fields = listOf(unexpected))))
        }
        assertNull(ebayIdentifierForm(classified.copy(fields = listOf(field, field))))
    }

    @Test
    fun `paired sign-in requires the captured layout and password focus`() {
        val account = TestNodes.field("android.widget.EditText", hints = hints, inputType = InputType.TYPE_NULL)
        val password = TestNodes.password("android.widget.EditText", hints = listOf("password"))
        val classified = classifier.classifyScreen(account, password)
        val form = checkNotNull(ebayNativeSignInForm(classified, 12, hasCompiledLayout = true, passwordFocused = true))
        assertEquals(StudyDestination("https://signin.ebay.com", StudyFillPurpose.SIGN_IN), form.destination)
        assertEquals(listOf(Role.USERNAME, Role.PASSWORD_CURRENT), form.classified.fillable.map { it.role })
        assertTrue(form.destination.acceptsAccountIdentifier("pilot@example.invalid"))
        assertFalse(form.destination.acceptsAccountIdentifier("wrong account"))
        assertNull(ebayNativeSignInForm(classified, 11, hasCompiledLayout = true, passwordFocused = true))
        assertNull(ebayNativeSignInForm(classified, 12, hasCompiledLayout = false, passwordFocused = true))
        assertNull(ebayNativeSignInForm(classified, 12, hasCompiledLayout = true, passwordFocused = false))
        assertNull(ebayNativeSignInForm(
            classifier.classifyScreen(account, password.copy(hints = listOf("newPassword"))),
            12, hasCompiledLayout = true, passwordFocused = true,
        ))
    }

    private fun node(className: String, vararg children: EbayIdentifierNode<String>) =
        EbayIdentifierNode(className, frame, children = children.toList())

    private fun target(container: EbayIdentifierNode<String>): String? =
        ebayIdentifierField(listOf(passive, active.copy(root = active.root.copy(children = listOf(container)))))
}
