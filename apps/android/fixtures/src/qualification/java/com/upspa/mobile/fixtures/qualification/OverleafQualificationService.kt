package com.upspa.mobile.fixtures.qualification

import android.app.assist.AssistStructure
import android.os.Build
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.util.Log

/** Opt-in inspection of structural evidence. Each fill request receives an empty response. */
class OverleafQualificationService : AutofillService() {
    override fun onFillRequest(request: FillRequest, signal: CancellationSignal, callback: FillCallback) {
        try {
            if (signal.isCanceled) return
            val structure = request.fillContexts.lastOrNull()?.structure ?: return
            val report = when (structure.activityComponent?.packageName) {
                CHROME_PACKAGE -> inspect(structure, signal)
                ZOOM_QUALIFICATION_PACKAGE -> inspectNativeQualification(structure, signal)
                else -> null
            }
            if (report != null && !signal.isCanceled) Log.i(TAG, report)
        } catch (_: RuntimeException) {
            if (!signal.isCanceled) Log.i(TAG, "result=UNAVAILABLE")
        } finally {
            callback.onSuccess(null)
        }
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        callback.onFailure("The qualification probe does not save data.")
    }

    private fun inspect(structure: AssistStructure, signal: CancellationSignal): String? {
        val windows = structure.windowNodeCount
        if (windows !in 1..MAX_WINDOWS) return "result=TRAVERSAL_LIMIT"
        val evidence = ProbeEvidence()
        val pending = ArrayDeque<Node>()
        for (index in 0 until windows) {
            pending.addLast(Node(structure.getWindowNodeAt(index).rootViewNode, 0, null))
        }
        var visited = 0

        while (pending.isNotEmpty()) {
            if (signal.isCanceled) return null
            val (view, depth, inheritedScope) = pending.removeLast()
            visited += 1
            val children = view.childCount
            if (children > MAX_NODES - visited - pending.size || (children != 0 && depth == MAX_DEPTH)) {
                return "result=TRAVERSAL_LIMIT"
            }

            val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) view.webScheme else null
            val origin = originEvidence(scheme, view.webDomain)
            if (origin != OriginEvidence.ABSENT) evidence.origins += origin

            // Inspect metadata only within a scoped Overleaf document. Never read text or values.
            val html = if (origin.inspectFields || (origin == OriginEvidence.ABSENT && inheritedScope != null)) {
                view.htmlInfo
            } else null
            val scope = evidence.scope(inheritedScope, origin, html?.tag)
            if (scope != null) {
                val hints = view.autofillHints.orEmpty()
                if (hints.size > MAX_HINTS) return "result=METADATA_LIMIT"
                val recognizedHints = hints.mapNotNull(::platformHint)
                evidence.hints += recognizedHints
                if (html?.tag == "input") {
                    val attributes = html.attributes.orEmpty()
                    if (attributes.size > MAX_ATTRIBUTES) return "result=METADATA_LIMIT"
                    val field = htmlField({ key, expected ->
                        var result = AttributeEvidence.ABSENT
                        for (attribute in attributes) {
                            if (attribute.first != key) continue
                            if (result != AttributeEvidence.ABSENT) return@htmlField AttributeEvidence.DUPLICATE
                            result = if (attribute.second == expected) AttributeEvidence.MATCH else AttributeEvidence.OTHER
                        }
                        result
                    }, recognizedHints)
                    if (field != null) {
                        evidence.fields += field
                        scope.form?.include(field)
                    }
                }
            }

            for (index in children - 1 downTo 0) {
                pending.addLast(Node(view.getChildAt(index), depth + 1, scope))
            }
        }
        return evidence.report()
    }

    private data class Node(
        val view: AssistStructure.ViewNode,
        val depth: Int,
        val scope: DocumentScope?,
    )

    private companion object {
        const val CHROME_PACKAGE = "com.android.chrome"
        const val TAG = "UpSPAQualification"
        const val MAX_WINDOWS = 4
        const val MAX_NODES = 512
        const val MAX_DEPTH = 32
        const val MAX_ATTRIBUTES = 32
        const val MAX_HINTS = 8
    }
}
