package com.upspa.mobile.fixtures.qualification

import android.app.assist.AssistStructure
import android.os.Build
import android.os.CancellationSignal
import android.text.InputType
import android.view.View

internal const val ZOOM_QUALIFICATION_PACKAGE = "us.zoom.videomeetings"
private const val MAX_NODES = 512
private const val MAX_DEPTH = 32
private const val MAX_TEXT_FIELDS = 16
private const val MAX_HINTS = 8

private val zoomFormActivities = setOf("com.zipow.videobox.LoginActivity", "com.zipow.videobox.SignupActivity")
private val zoomFieldIds = setOf("inputView", "txtPassword")

/** Reports compiled Android identifiers and field types on the opt-in qualification build. */
internal fun inspectNativeQualification(structure: AssistStructure, signal: CancellationSignal): String? {
    if (structure.activityComponent?.packageName != ZOOM_QUALIFICATION_PACKAGE) return null
    val activity = structure.activityComponent?.className ?: return null
    if (activity !in zoomFormActivities) return "native result=OTHER_ACTIVITY"
    if (structure.windowNodeCount != 1) return "native result=WINDOW_COUNT"
    val fields = mutableListOf<String>()
    var visited = 0
    var web = false
    fun visit(node: AssistStructure.ViewNode, depth: Int): Boolean {
        if (signal.isCanceled || ++visited > MAX_NODES || depth > MAX_DEPTH) return false
        val childCount = node.childCount
        if (childCount !in 0..(MAX_NODES - visited)) return false
        val webScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) node.webScheme else null
        if (node.webDomain != null || webScheme != null || node.htmlInfo != null || node.className == "android.webkit.WebView") {
            web = true
        }
        if (node.autofillType == View.AUTOFILL_TYPE_TEXT && node.visibility == View.VISIBLE && node.isEnabled) {
            if (fields.size == MAX_TEXT_FIELDS) return false
            val hints = node.autofillHints.orEmpty()
            if (hints.size > MAX_HINTS) return false
            val id = node.idEntry?.takeIf { node.idPackage == ZOOM_QUALIFICATION_PACKAGE && it in zoomFieldIds } ?: "other"
            val roles = hints.map { hint ->
                when (hint) {
                    "emailAddress", "username", "password", "newPassword" -> hint
                    else -> "other"
                }
            }.joinToString(",").ifEmpty { "none" }
            val input = nativeInputType(node.inputType)
            fields += "$id/$input/$roles"
        }
        return (0 until childCount).all { visit(node.getChildAt(it), depth + 1) }
    }
    val root = structure.getWindowNodeAt(0).rootViewNode ?: return null
    if (!visit(root, 0)) return if (signal.isCanceled) null else "native result=TRAVERSAL_LIMIT"
    return "native activity=$activity web=$web fields=${fields.joinToString("|").ifEmpty { "none" }}"
}

internal fun nativeInputType(inputType: Int): String =
    when (inputType and (InputType.TYPE_MASK_CLASS or InputType.TYPE_MASK_VARIATION)) {
        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS -> "email"
        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD -> "password"
        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD -> "visible-password"
        InputType.TYPE_CLASS_TEXT -> "text"
        else -> "other"
    }
