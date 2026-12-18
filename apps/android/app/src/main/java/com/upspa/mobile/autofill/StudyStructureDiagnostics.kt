package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.util.Log
import android.view.View

private const val DIAGNOSTIC_TAG = "UpspaStructure"
private const val MAX_DIAGNOSTIC_NODES = 400
private val diagnosticAttributes = setOf("name", "id", "type", "autocomplete", "visibility", "maxlength")

/**
 * Test branch only. Logs the form structure Chrome reports for a declined request.
 * Field text and Autofill values are never read. Do not merge this file.
 */
internal fun logDeclinedChromeStructure(structure: AssistStructure) {
    if (structure.activityComponent?.packageName != STUDY_CHROME_PACKAGE) return
    var remaining = MAX_DIAGNOSTIC_NODES
    fun visit(node: AssistStructure.ViewNode, depth: Int) {
        if (remaining == 0 || depth > 40) return
        remaining -= 1
        val html = node.htmlInfo
        if (html != null) {
            val attributes = html.attributes.orEmpty()
                .filter { it.first in diagnosticAttributes }
                .joinToString(",") { "${it.first}=${it.second}" }
            Log.i(
                DIAGNOSTIC_TAG,
                "node tag=${html.tag} host=${node.webDomain} scheme=${node.webScheme} [$attributes] " +
                    "hints=${node.autofillHints.orEmpty().joinToString("+")} type=${node.autofillType} " +
                    "visible=${node.visibility == View.VISIBLE} enabled=${node.isEnabled} " +
                    "focused=${node.isFocused} important=${node.importantForAutofill} children=${node.childCount}",
            )
        }
        for (index in 0 until node.childCount) visit(node.getChildAt(index), depth + 1)
    }
    Log.i(DIAGNOSTIC_TAG, "begin windows=${structure.windowNodeCount} activity=${structure.activityComponent.className}")
    for (index in 0 until structure.windowNodeCount) {
        val root = structure.getWindowNodeAt(index).rootViewNode ?: continue
        Log.i(DIAGNOSTIC_TAG, "window $index root=${root.className} children=${root.childCount}")
        visit(root, 0)
    }
    Log.i(DIAGNOSTIC_TAG, "end")
}
