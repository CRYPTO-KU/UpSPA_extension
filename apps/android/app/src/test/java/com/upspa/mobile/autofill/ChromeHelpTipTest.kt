package com.upspa.mobile.autofill

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChromeHelpTipTest {
    private val message = ChromeHelpTipNode("android.widget.TextView", "com.android.chrome", "message")
    private val hiddenButton = ChromeHelpTipNode("android.widget.Button", visible = false)
    private val tip = ChromeHelpTipNode(
        "android.widget.FrameLayout", children = listOf(message, hiddenButton, hiddenButton),
    )

    @Test
    fun `accepts the observed Chrome help tip`() {
        assertTrue(isChromeHelpTipTree(tip))
    }

    @Test
    fun `rejects any other content in the popup`() {
        val rejected = listOf(
            tip.copy(children = listOf(message)),
            tip.copy(children = tip.children + hiddenButton),
            tip.copy(children = listOf(hiddenButton, message, hiddenButton)),
            tip.copy(children = listOf(message, hiddenButton, hiddenButton.copy(visible = true))),
            tip.copy(children = listOf(message, hiddenButton, message)),
            tip.copy(children = listOf(message.copy(children = listOf(message)), hiddenButton, hiddenButton)),
            tip.copy(children = listOf(message, hiddenButton, ChromeHelpTipNode("android.widget.EditText", visible = false))),
            tip.copy(className = "android.widget.LinearLayout"),
            tip.copy(idPackage = "com.android.chrome", idEntry = "dialog"),
            tip.copy(visible = false),
        )
        for (variant in rejected) assertFalse(isChromeHelpTipTree(variant))
    }

    @Test
    fun `rejects a message that is hidden, foreign or able to take input`() {
        val rejected = listOf(
            message.copy(visible = false),
            message.copy(idPackage = "android"),
            message.copy(idPackage = "com.example.overlay"),
            message.copy(idPackage = null, idEntry = null),
            message.copy(idEntry = "title"),
            message.copy(className = "android.widget.EditText"),
            message.copy(acceptsInputOrWeb = true),
        )
        for (variant in rejected) assertFalse(isChromeHelpTipTree(tip.copy(children = listOf(variant, hiddenButton, hiddenButton))))
        assertFalse(isChromeHelpTipTree(tip.copy(acceptsInputOrWeb = true)))
        assertFalse(isChromeHelpTipTree(tip.copy(children = listOf(message, hiddenButton.copy(acceptsInputOrWeb = true), hiddenButton))))
    }

    @Test
    fun `requires a small popup inside the activity on the same display`() {
        val activity = ChromeHelpTipBounds(0, 0, 0, 1080, 2400)
        val popup = ChromeHelpTipBounds(0, 152, 300, 775, 161)
        assertTrue(activity.isActivity())
        assertTrue(popup.isSmallInside(activity))
        for (bad in listOf(
            popup.copy(display = 1), popup.copy(width = 1081), popup.copy(height = 801), popup.copy(height = 0),
            popup.copy(left = -1), popup.copy(left = 306), popup.copy(top = 2240),
        )) assertFalse(bad.isSmallInside(activity))
        assertFalse(activity.copy(display = 1).isActivity())
        assertFalse(activity.copy(top = 1).isActivity())
    }
}
