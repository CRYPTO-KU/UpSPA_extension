package com.upspa.mobile.autofill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinkedInSignupWindowsTest {
    private val activity = LinkedInSignupWindow(LinkedInSignupWindowKind.ACTIVITY, 0, 0, 0, 1080, 2424)
    private val handle = LinkedInSignupWindow(LinkedInSignupWindowKind.HANDLE, 0, 2, 1049, 105, 105)
    private val toolbar = LinkedInSignupWindow(LinkedInSignupWindowKind.TOOLBAR, 0, 0, 818, 286, 168)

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

    @Test
    fun `the Chrome toolbar check is qualified on API 36 and the measured API 37 device only`() {
        assertEquals(listOf(36, 37), (30..40).filter(::isQualifiedChromeToolbarSdk))
    }

    @Test
    fun `the floating toolbar measured on Android 17 is recognized with its window bounds`() {
        // Samsung Galaxy S24 FE, Chrome 159, 2026-12-18: manual Autofill from the password field.
        val galaxyActivity = LinkedInSignupWindow(LinkedInSignupWindowKind.ACTIVITY, 0, 0, 0, 1080, 2340)
        val galaxyToolbar = LinkedInSignupWindow(LinkedInSignupWindowKind.TOOLBAR, 0, 0, 1222, 465, 181)
        assertEquals(true, galaxyActivity.isActivityBounds())
        assertEquals(true, galaxyToolbar.isCompactInside(galaxyActivity))
        val item = node(
            "android.widget.LinearLayout",
            node("android.widget.ImageView", visibleAndSized = false).copy(
                evidence = LinkedInSignupPopupEvidence("android.widget.ImageView", hasId = true, visibleAndSized = false),
            ),
            Node(toolbarText),
            focusable = true,
        )
        val container = Node(
            LinkedInSignupPopupEvidence("android.widget.RelativeLayout", hasId = true, focusable = true),
            listOf(node("android.widget.LinearLayout", item)),
        )
        val tree = popup(node("android.widget.FrameLayout", node("android.widget.LinearLayout", container)))
        assertEquals(LinkedInSignupWindowKind.TOOLBAR, popupKind(tree))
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
