package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.res.Resources
import android.os.Build
import android.text.InputType
import android.text.TextUtils
import android.view.Display
import android.view.View

private const val ACTIVITY_TITLE = "$LINKEDIN_PACKAGE/$LINKEDIN_LOGIN_ACTIVITY"
private const val QUALIFIED_POPUP_SDK = 36

// The Chrome toolbar check below was measured on API 36 (Pixel emulator) and on API 37
// (Samsung Galaxy S24 FE, One UI on Android 17, Chrome 159) on 2026-12-18 with the same tree.
// The LinkedIn native popup selection above stays limited to API 36.
private val qualifiedChromeToolbarSdks = setOf(36, 37)

internal fun isQualifiedChromeToolbarSdk(sdk: Int): Boolean = sdk in qualifiedChromeToolbarSdks
private const val MAX_WINDOW_EXTENT = 8192
private const val MAX_POPUP_NODES = 16
private const val MAX_POPUP_DEPTH = 8
private const val FRAME_LAYOUT = "android.widget.FrameLayout"
private const val TEXT_VIEW = "android.widget.TextView"
private const val FRAMEWORK_VIEW = "android.view.View"
private const val TOOLBAR_TEXT_ID = "floating_toolbar_menu_item_text"
private val popupTitle = Regex("PopupWindow:[a-f0-9]{1,8}")
private val toolbarClasses = setOf(
    FRAME_LAYOUT,
    TEXT_VIEW,
    FRAMEWORK_VIEW,
    "android.view.ViewGroup",
    "android.widget.LinearLayout",
    "android.widget.RelativeLayout",
    "android.widget.ImageView",
    "android.widget.ImageButton",
    "android.widget.Button",
)

/**
 * Selects the one LinkedIn activity tree containing focus. The caller must first verify the exact
 * installed release and must match the signup form against this root before authorizing any fields.
 */
internal fun linkedInSignupFormRoot(structure: AssistStructure): AssistStructure.ViewNode? {
    val component = structure.activityComponent ?: return null
    if (component.packageName != LINKEDIN_PACKAGE || component.className != LINKEDIN_LOGIN_ACTIVITY) return null
    val count = structure.windowNodeCount
    val allowPopups = Build.VERSION.SDK_INT == QUALIFIED_POPUP_SDK
    if (count !in 1..3 || (!allowPopups && count != 1)) return null

    val windows = List(count) { structure.getWindowNodeAt(it) }
    val titles = windows.map { it.title ?: return null }
    if (titles.indices.any { index -> (0 until index).any { TextUtils.equals(titles[it], titles[index]) } }) return null
    val roots = windows.map { it.rootViewNode ?: return null }
    val evidence = windows.mapIndexed { index, window ->
        val root = roots[index]
        val title = titles[index]
        val kind = when {
            TextUtils.equals(ACTIVITY_TITLE, title) -> {
                if (!hasLinkedInActivityFocus(root)) return null
                LinkedInSignupWindowKind.ACTIVITY
            }
            allowPopups && popupTitle.matches(title) -> linkedInSignupPopupKind(
                root,
                evidence = { it.popupEvidence() },
                childCount = { it.childCount },
                childAt = { node, child -> node.getChildAt(child) },
            ) ?: return null
            else -> return null
        }
        LinkedInSignupWindow(kind, window.displayId, window.left, window.top, window.width, window.height)
    }
    return selectLinkedInSignupWindow(evidence)?.let(roots::get)
}

private fun hasLinkedInActivityFocus(root: AssistStructure.ViewNode): Boolean {
    if (root.className != FRAME_LAYOUT || root.id != View.NO_ID || root.visibility != View.VISIBLE) return false
    var focusCount = 0
    return hasBoundedStudyTree(
        root,
        acceptsNode = { node ->
            !node.hasLinkedInWindowWebContext() && (!node.isFocused ||
                (++focusCount == 1 && node.visibility == View.VISIBLE && node.isEnabled &&
                    node.width > 0 && node.height > 0 && node.autofillType == View.AUTOFILL_TYPE_TEXT &&
                    node.autofillId != null))
        },
        childCount = { it.childCount },
        childAt = { node, index -> node.getChildAt(index) },
    ) && focusCount == 1
}

private fun AssistStructure.ViewNode.hasLinkedInWindowWebContext(): Boolean =
    webDomain != null || htmlInfo != null || className == "android.webkit.WebView" ||
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && webScheme != null)

internal enum class LinkedInSignupWindowKind { ACTIVITY, TOOLBAR, HANDLE }

internal data class LinkedInSignupWindow(
    val kind: LinkedInSignupWindowKind,
    val display: Int,
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
) {
    private val bounded
        get() = display == Display.DEFAULT_DISPLAY && width in 1..MAX_WINDOW_EXTENT && height in 1..MAX_WINDOW_EXTENT

    fun isActivityBounds(): Boolean = bounded && left == 0 && top == 0

    fun isCompactInside(activity: LinkedInSignupWindow): Boolean =
        bounded && width <= activity.width / 2 && height <= activity.height / 3 &&
            left in 0..(activity.width - width) && top in 0..(activity.height - height)

    fun overlaps(other: LinkedInSignupWindow): Boolean =
        left < other.left + other.width && other.left < left + width &&
            top < other.top + other.height && other.top < top + height
}

internal fun selectLinkedInSignupWindow(windows: List<LinkedInSignupWindow>): Int? {
    if (windows.size !in 1..3) return null
    val activityIndex = windows.indices.singleOrNull { windows[it].kind == LinkedInSignupWindowKind.ACTIVITY }
        ?: return null
    val activity = windows[activityIndex]
    if (!activity.isActivityBounds()) return null
    if (windows.size == 1) return activityIndex

    val toolbar = windows.singleOrNull { it.kind == LinkedInSignupWindowKind.TOOLBAR } ?: return null
    if (!toolbar.isCompactInside(activity)) return null
    if (windows.size == 3) {
        val handle = windows.singleOrNull { it.kind == LinkedInSignupWindowKind.HANDLE } ?: return null
        if (!handle.isCompactInside(activity) || handle.width != handle.height ||
            handle.width > activity.width / 4 || handle.overlaps(toolbar)
        ) return null
    }
    return activityIndex
}

internal data class LinkedInSignupPopupEvidence(
    val className: String?,
    val hasId: Boolean = false,
    val hasForeignResource: Boolean = false,
    val hasFrameworkToolbarTextId: Boolean = false,
    val visibleAndSized: Boolean = true,
    val canReceiveInput: Boolean = false,
    val focusable: Boolean = false,
    val clickable: Boolean = false,
)

private fun AssistStructure.ViewNode.popupEvidence(): LinkedInSignupPopupEvidence = LinkedInSignupPopupEvidence(
    className = className,
    hasId = id != View.NO_ID || idPackage != null || idEntry != null,
    hasForeignResource = idPackage != null && idPackage != "android",
    hasFrameworkToolbarTextId = idPackage == "android" && idEntry == TOOLBAR_TEXT_ID &&
        hasCompiledStudyId(Resources.getSystem(), "android", TOOLBAR_TEXT_ID),
    visibleAndSized = visibility == View.VISIBLE && isEnabled && width > 0 && height > 0,
    canReceiveInput = isFocused || autofillType != View.AUTOFILL_TYPE_NONE || inputType != InputType.TYPE_NULL ||
        !autofillHints.isNullOrEmpty() || hasLinkedInWindowWebContext(),
    focusable = isFocusable,
    clickable = isClickable,
)

/** A compact Android 16 floating toolbar may accompany a manual Autofill request. */
internal fun isStudyFrameworkToolbar(
    activity: AssistStructure.WindowNode,
    popup: AssistStructure.WindowNode,
): Boolean {
    if (!isQualifiedChromeToolbarSdk(Build.VERSION.SDK_INT) || !popupTitle.matches(popup.title ?: return false)) return false
    val activityBounds = LinkedInSignupWindow(
        LinkedInSignupWindowKind.ACTIVITY, activity.displayId, activity.left, activity.top, activity.width, activity.height,
    )
    val popupBounds = LinkedInSignupWindow(
        LinkedInSignupWindowKind.TOOLBAR, popup.displayId, popup.left, popup.top, popup.width, popup.height,
    )
    if (!activityBounds.isActivityBounds() || !popupBounds.isCompactInside(activityBounds)) return false
    return linkedInSignupPopupKind(
        popup.rootViewNode ?: return false,
        evidence = { it.popupEvidence() },
        childCount = { it.childCount },
        childAt = { node, index -> node.getChildAt(index) },
    ) == LinkedInSignupWindowKind.TOOLBAR
}

/** Checks all popup descendants, including hidden nodes. Popup titles alone establish no trust. */
internal fun <Node : Any> linkedInSignupPopupKind(
    root: Node,
    evidence: (Node) -> LinkedInSignupPopupEvidence,
    childCount: (Node) -> Int,
    childAt: (Node, Int) -> Node?,
): LinkedInSignupWindowKind? {
    val rootEvidence = evidence(root)
    if (rootEvidence.className != FRAME_LAYOUT || rootEvidence.hasId || !rootEvidence.visibleAndSized ||
        rootEvidence.focusable || rootEvidence.clickable || childCount(root) != 1
    ) return null
    var nodes = 0
    var toolbarMarkers = 0
    fun visit(node: Node, depth: Int, presentedAncestor: Boolean): Boolean {
        if (++nodes > MAX_POPUP_NODES || depth > MAX_POPUP_DEPTH) return false
        val attributes = evidence(node)
        if (attributes.className !in toolbarClasses || attributes.hasForeignResource || attributes.canReceiveInput) {
            return false
        }
        val count = childCount(node)
        if (count !in 0..(MAX_POPUP_NODES - nodes)) return false
        val presented = presentedAncestor && attributes.visibleAndSized
        if (attributes.hasFrameworkToolbarTextId) {
            if (attributes.className != TEXT_VIEW || !presented || count != 0) return false
            toolbarMarkers++
        }
        return (0 until count).all { index -> childAt(node, index)?.let { visit(it, depth + 1, presented) } == true }
    }
    if (!visit(root, 0, true)) return null
    if (toolbarMarkers == 1) return LinkedInSignupWindowKind.TOOLBAR
    if (toolbarMarkers != 0 || nodes != 2) return null
    val leaf = childAt(root, 0)?.let(evidence) ?: return null
    return LinkedInSignupWindowKind.HANDLE.takeIf {
        leaf.className == FRAMEWORK_VIEW && !leaf.hasId && leaf.visibleAndSized && !leaf.focusable && !leaf.clickable
    }
}
