package com.upspa.mobile.autofill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkedInSignupWindowsTest {
    private val activity = LinkedInSignupWindow(LinkedInSignupWindowKind.ACTIVITY, 0, 0, 0, 1080, 2424)
    private val handle = LinkedInSignupWindow(LinkedInSignupWindowKind.HANDLE, 0, 2, 1049, 105, 105)
    private val toolbar = LinkedInSignupWindow(LinkedInSignupWindowKind.TOOLBAR, 0, 0, 818, 286, 168)

    @Test
    fun `Chrome manual requests are limited to the supported Android versions`() {
        for (sdk in 31..36) assertTrue(isChromeToolbarSdk(sdk))
        for (sdk in listOf(26, 30, 37)) assertFalse(isChromeToolbarSdk(sdk))
    }

    @Test
    fun `selects only the activity with the observed toolbar and optional handle`() {
        assertEquals(0, selectLinkedInSignupWindow(listOf(activity)))
        assertEquals(0, selectLinkedInSignupWindow(listOf(activity, toolbar)))
        assertEquals(0, selectLinkedInSignupWindow(listOf(activity, handle, toolbar)))
        assertEquals(1, selectLinkedInSignupWindow(listOf(toolbar, activity, handle)))
    }

    @Test
    fun `requires a unique activity and one toolbar when popups are present`() {
        for (windows in listOf(
            emptyList(),
            listOf(toolbar),
            listOf(activity, handle),
            listOf(activity, activity),
            listOf(activity, toolbar, toolbar),
            listOf(activity, toolbar, handle, handle),
        )) {
            assertNull(selectLinkedInSignupWindow(windows))
        }
    }

    @Test
    fun `rejects unqualified displays, dimensions and overlapping popups`() {
        assertNull(selectLinkedInSignupWindow(listOf(activity.copy(display = 1))))
        assertNull(selectLinkedInSignupWindow(listOf(activity.copy(left = 1))))
        for (badToolbar in listOf(
            toolbar.copy(display = 1),
            toolbar.copy(left = -1),
            toolbar.copy(top = Int.MAX_VALUE),
            toolbar.copy(width = 0),
            toolbar.copy(width = 541),
            toolbar.copy(height = 809),
            toolbar.copy(left = 900),
        )) {
            assertNull(selectLinkedInSignupWindow(listOf(activity, badToolbar)))
        }
        assertNull(selectLinkedInSignupWindow(listOf(activity, toolbar, handle.copy(top = 900))))
        assertNull(selectLinkedInSignupWindow(listOf(activity, toolbar, handle.copy(height = 104))))
    }

    @Test
    fun `recognizes the exact inert handle and compiled framework toolbar label`() {
        assertEquals(LinkedInSignupWindowKind.HANDLE, popupKind(popup(node("android.view.View"))))
        assertEquals(LinkedInSignupWindowKind.TOOLBAR, popupKind(toolbarTree()))
        assertNull(popupKind(popup(node("android.widget.TextView"))))
        assertNull(popupKind(toolbarTree(marker = toolbarText.copy(hasFrameworkToolbarTextId = false))))
        assertNull(popupKind(toolbarTree(marker = toolbarText.copy(visibleAndSized = false))))
        assertNull(popupKind(popup(node("android.widget.FrameLayout", Node(toolbarText), visibleAndSized = false))))
    }

    @Test
    fun `rejects inert lookalikes containing input, web context or hidden focus`() {
        val hiddenInput = node("android.view.View", visibleAndSized = false, canReceiveInput = true)
        val hiddenEditor = node("android.widget.EditText", visibleAndSized = false)
        val webView = node("android.webkit.WebView")
        val foreignResource = Node(LinkedInSignupPopupEvidence("android.view.View", hasForeignResource = true))
        for (unsafe in listOf(hiddenInput, hiddenEditor, webView, foreignResource, node("example.CustomOverlay"))) {
            assertNull(popupKind(toolbarTree(extra = unsafe)))
        }
        assertNull(popupKind(toolbarTree(extra = Node(toolbarText))))
        assertNull(popupKind(popup(node("android.view.View", canReceiveInput = true))))
    }

    @Test
    fun `rejects unexpected root or handle structure and oversized toolbar trees`() {
        assertNull(popupKind(popup(node("android.view.View")).let {
            it.copy(evidence = it.evidence.copy(hasId = true))
        }))
        assertNull(popupKind(popup(node("android.view.View")).let {
            it.copy(evidence = it.evidence.copy(clickable = true))
        }))
        assertNull(popupKind(popup(node("android.view.View", focusable = true))))
        assertNull(popupKind(popup(node("android.view.View", node("android.view.View")))))
        assertNull(popupKind(popup(node("android.widget.LinearLayout", *Array(16) { node("android.view.View") }))))
    }

    private val toolbarText = LinkedInSignupPopupEvidence(
        "android.widget.TextView",
        hasId = true,
        hasFrameworkToolbarTextId = true,
    )

    private fun toolbarTree(marker: LinkedInSignupPopupEvidence = toolbarText, extra: Node = node("android.widget.ImageView")) =
        popup(node("android.widget.FrameLayout", node("android.widget.LinearLayout", Node(marker), extra)))

    private fun popup(content: Node) = node("android.widget.FrameLayout", content)

    private fun popupKind(root: Node): LinkedInSignupWindowKind? = linkedInSignupPopupKind(
        root,
        evidence = { it.evidence },
        childCount = { it.children.size },
        childAt = { node, index -> node.children.getOrNull(index) },
    )

    private fun node(
        name: String,
        vararg children: Node,
        visibleAndSized: Boolean = true,
        canReceiveInput: Boolean = false,
        focusable: Boolean = false,
    ) = Node(
        LinkedInSignupPopupEvidence(
            name,
            visibleAndSized = visibleAndSized,
            canReceiveInput = canReceiveInput,
            focusable = focusable,
        ),
        children.toList(),
    )

    private data class Node(val evidence: LinkedInSignupPopupEvidence, val children: List<Node> = emptyList())
}
