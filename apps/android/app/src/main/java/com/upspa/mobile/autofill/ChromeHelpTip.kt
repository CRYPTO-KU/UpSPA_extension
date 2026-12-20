package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.os.Build
import android.text.InputType
import android.view.Display
import android.view.View

private const val HELP_TIP_ROOT = "android.widget.FrameLayout"
private const val HELP_TIP_TEXT = "android.widget.TextView"
private const val HELP_TIP_BUTTON = "android.widget.Button"
private const val HELP_TIP_MESSAGE_ID = "message"
private const val HELP_TIP_BUTTON_COUNT = 2
private val helpTipTitle = Regex("PopupWindow:[a-f0-9]{1,8}")

internal data class ChromeHelpTipNode(
    val className: String?,
    val idPackage: String? = null,
    val idEntry: String? = null,
    val visible: Boolean = true,
    val acceptsInputOrWeb: Boolean = false,
    val children: List<ChromeHelpTipNode> = emptyList(),
)

internal data class ChromeHelpTipBounds(val display: Int, val left: Int, val top: Int, val width: Int, val height: Int) {
    fun isActivity(): Boolean = display == Display.DEFAULT_DISPLAY && left == 0 && top == 0 && width > 0 && height > 0

    fun isSmallInside(activity: ChromeHelpTipBounds): Boolean =
        display == activity.display && width in 1..activity.width && height in 1..activity.height / 3 &&
            left in 0..(activity.width - width) && top in 0..(activity.height - height)
}

/**
 * Chrome can keep a one-message help tip open beside a page. The caller has already verified
 * Chrome's signer and activity. This accepts only the structure observed on Chrome 149: one visible
 * message owned by Chrome and two hidden buttons. The tip never selects or describes a form.
 */
internal fun isChromeHelpTip(activity: AssistStructure.WindowNode, popup: AssistStructure.WindowNode): Boolean {
    if (!helpTipTitle.matches(popup.title ?: return false)) return false
    val activityBounds = activity.helpTipBounds()
    if (!activityBounds.isActivity() || !popup.helpTipBounds().isSmallInside(activityBounds)) return false
    val root = popup.rootViewNode ?: return false
    if (root.childCount != 1 + HELP_TIP_BUTTON_COUNT) return false
    return isChromeHelpTipTree(root.helpTipNode(depth = 0))
}

internal fun isChromeHelpTipTree(root: ChromeHelpTipNode): Boolean {
    if (root.className != HELP_TIP_ROOT || root.idEntry != null || !root.visible || root.acceptsInputOrWeb) return false
    if (root.children.size != 1 + HELP_TIP_BUTTON_COUNT || root.children.any { it.children.isNotEmpty() || it.acceptsInputOrWeb }) {
        return false
    }
    val message = root.children.first()
    return message.className == HELP_TIP_TEXT && message.visible &&
        message.idPackage == STUDY_CHROME_PACKAGE && message.idEntry == HELP_TIP_MESSAGE_ID &&
        root.children.drop(1).all { it.className == HELP_TIP_BUTTON && it.idEntry == null && !it.visible }
}

private fun AssistStructure.WindowNode.helpTipBounds() = ChromeHelpTipBounds(displayId, left, top, width, height)

// Grandchildren are kept as a marker only, so an unexpected deeper tree is rejected without a full walk.
private fun AssistStructure.ViewNode.helpTipNode(depth: Int): ChromeHelpTipNode = ChromeHelpTipNode(
    className = className,
    idPackage = idPackage,
    idEntry = idEntry,
    visible = visibility == View.VISIBLE && width > 0 && height > 0,
    acceptsInputOrWeb = isFocused || autofillType != View.AUTOFILL_TYPE_NONE || inputType != InputType.TYPE_NULL ||
        !autofillHints.isNullOrEmpty() || webDomain != null || htmlInfo != null ||
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && webScheme != null),
    children = when {
        depth == 0 -> List(childCount) { getChildAt(it).helpTipNode(depth = 1) }
        childCount > 0 -> listOf(ChromeHelpTipNode(className = null))
        else -> emptyList()
    },
)
