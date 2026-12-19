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
import android.util.Pair
import android.view.View

/** Opt-in inspection of structural evidence. Each fill request receives an empty response. */
class OverleafQualificationService : AutofillService() {
    override fun onFillRequest(request: FillRequest, signal: CancellationSignal, callback: FillCallback) {
        val manual = (request.flags and FillRequest.FLAG_MANUAL_REQUEST) != 0
        val receipt = "callbackReceived=true manualRequest=$manual"
        try {
            if (signal.isCanceled) {
                Log.i(TAG, "result=CANCELED $receipt")
                return
            }
            val structure = request.fillContexts.lastOrNull()?.structure
            val component = structure?.activityComponent
            when {
                structure == null || component == null -> Log.i(TAG, "result=NO_STRUCTURE $receipt")
                component.packageName == CHROME_PACKAGE -> {
                    val report = if (hasQualificationChrome(packageManager, component)) {
                        inspect(structure, signal)
                    } else "browser result=UNVERIFIED_CHROME"
                    val outcome = if (signal.isCanceled) "browser result=CANCELED" else report
                    Log.i(TAG, "${outcome ?: "browser result=NO_WEB_EVIDENCE"} $receipt")
                }
                else -> {
                    val report = inspectNativeQualification(structure, signal, packageManager)
                    if (report != null && !signal.isCanceled) Log.i(TAG, report)
                }
            }
        } catch (_: RuntimeException) {
            val outcome = if (signal.isCanceled) "CANCELED" else "UNAVAILABLE"
            Log.i(TAG, "result=$outcome $receipt")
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
        val github = if (windows == 1) GitHubSignupEvidence() else null
        val stagedSignIns = if (windows == 1) {
            StagedSignInSite.entries.associateWith(::StagedSignInEvidence)
        } else emptyMap()
        val pending = ArrayDeque<Node>()
        for (index in 0 until windows) {
            pending.addLast(Node(structure.getWindowNodeAt(index).rootViewNode, 0))
        }
        var visited = 0

        while (pending.isNotEmpty()) {
            if (signal.isCanceled) return null
            val (view, depth, inheritedScope, inheritedGitHub, inheritedSignIns) = pending.removeLast()
            visited += 1
            val children = view.childCount
            if (children > MAX_NODES - visited - pending.size || (children != 0 && depth == MAX_DEPTH)) {
                return "result=TRAVERSAL_LIMIT"
            }

            val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) view.webScheme else null
            val domain = view.webDomain
            val origin = originEvidence(scheme, domain)
            if (origin != OriginEvidence.ABSENT) evidence.origins += origin

            val githubOrigin = github?.let { githubOriginEvidence(scheme, domain) }
            val inspectGitHubTag = githubOrigin != null && inheritedGitHub.inspectTag(githubOrigin)
            val stagedOrigins = stagedSignIns.keys.associateWith { it.observeOrigin(scheme, domain) }
            val inspectStagedTag = stagedOrigins.any { (site, observed) ->
                (inheritedSignIns[site] ?: StagedSignInScope()).inspectTag(observed)
            }
            val inspectOverleaf = origin.inspectFields || (origin == OriginEvidence.ABSENT && inheritedScope != null)
            val html = if (inspectOverleaf || inspectGitHubTag || inspectStagedTag) view.htmlInfo else null
            val tag = html?.tag
            val scope = evidence.scope(inheritedScope, origin, tag)

            // Tag observation stops at frames. Attribute comparisons require a scoped form.
            val githubFormAttributes = if (tag == "form" && inspectGitHubTag &&
                (githubOrigin?.isGitHubHttps == true || inheritedGitHub.origin != null)
            ) html?.attributes.orEmpty() else emptyList()
            if (githubFormAttributes.size > MAX_ATTRIBUTES) return "result=METADATA_LIMIT"
            val githubScope = if (github != null && githubOrigin != null) {
                val usable = inheritedGitHub.usable && view.visibility == View.VISIBLE && view.isEnabled &&
                    view.importantForAutofill != View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS &&
                    view.importantForAutofill != View.IMPORTANT_FOR_AUTOFILL_YES_EXCLUDE_DESCENDANTS
                github.scope(inheritedGitHub.copy(usable = usable), githubOrigin, tag) {
                    attributeEvidence(githubFormAttributes, "name") { it.isEmpty() } == AttributeEvidence.MATCH
                }
            } else inheritedGitHub

            val signInScopes = stagedSignIns.mapValues { (site, signIn) ->
                val inherited = inheritedSignIns[site] ?: StagedSignInScope()
                val observed = stagedOrigins.getValue(site)
                val attributes = if (inherited.inspectTag(observed) && tag == "form") {
                    html?.attributes.orEmpty()
                } else emptyList()
                if (attributes.size > MAX_ATTRIBUTES) return "result=METADATA_LIMIT"
                signIn.scope(inherited, observed, tag) {
                    site.acceptsForm { name, matches -> attributeEvidence(attributes, name, matches) }
                }
            }
            val githubInput = tag == "input" && githubScope.form != null
            val stagedInputs = if (tag == "input") signInScopes.values.mapNotNull { it.form } else emptyList()
            if (scope != null || githubInput || stagedInputs.isNotEmpty()) {
                val hints = view.autofillHints.orEmpty()
                if (hints.size > MAX_HINTS) return "result=METADATA_LIMIT"
                val recognizedHints = hints.mapNotNull(::platformHint)
                if (scope != null) evidence.hints += recognizedHints
                if (tag == "input") {
                    val attributes = html?.attributes.orEmpty()
                    if (attributes.size > MAX_ATTRIBUTES) return "result=METADATA_LIMIT"
                    val lookup: AttributeLookup = { name, matches -> attributeEvidence(attributes, name, matches) }
                    val field = if (scope != null) htmlField({ name, expected ->
                        lookup(name) { it == expected }
                    }, recognizedHints) else null
                    if (scope != null && field != null) {
                        evidence.fields += field
                        scope.form?.include(field)
                    }
                    if (githubInput) {
                        val visibility = lookup("visibility") { it == "visible" }
                        githubScope.form?.include(
                            lookup,
                            focused = view.isFocused,
                            eligible = githubScope.usable && view.autofillType == View.AUTOFILL_TYPE_TEXT &&
                                view.importantForAutofill != View.IMPORTANT_FOR_AUTOFILL_NO &&
                                (visibility == AttributeEvidence.ABSENT || visibility == AttributeEvidence.MATCH),
                            hasHints = hints.isNotEmpty(),
                        )
                    }
                    if (stagedInputs.isNotEmpty()) {
                        val visibility = lookup("visibility") { it == "visible" }
                        val visible = view.visibility == View.VISIBLE &&
                            lookup("hidden") { true } == AttributeEvidence.ABSENT &&
                            (visibility == AttributeEvidence.ABSENT || visibility == AttributeEvidence.MATCH)
                        val eligible = view.isEnabled && view.autofillType == View.AUTOFILL_TYPE_TEXT &&
                            view.importantForAutofill != View.IMPORTANT_FOR_AUTOFILL_NO &&
                            view.importantForAutofill != View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                        stagedInputs.forEach { form ->
                            form.include(lookup, visible, view.isFocused, recognizedHints, eligible = eligible) {
                                view.autofillValue?.isText == true
                            }
                        }
                    }
                }
            }

            for (index in children - 1 downTo 0) {
                pending.addLast(Node(view.getChildAt(index), depth + 1, scope, githubScope, signInScopes))
            }
        }
        github?.report()?.let { return it }
        val signInReports = stagedSignIns.values.mapNotNull { it.report() }
        return when (signInReports.size) {
            0 -> if (evidence.origins.isNotEmpty()) evidence.report() else "browser result=NO_WEB_EVIDENCE"
            1 -> signInReports.single()
            else -> "result=MULTIPLE_STAGED_SIGN_IN_ORIGINS"
        }
    }

    private fun attributeEvidence(
        attributes: List<Pair<String, String>>,
        name: String,
        matches: (String) -> Boolean,
    ): AttributeEvidence {
        var result = AttributeEvidence.ABSENT
        for (attribute in attributes) {
            if (attribute.first != name) continue
            if (result != AttributeEvidence.ABSENT) return AttributeEvidence.DUPLICATE
            result = if (attribute.second?.let(matches) == true) AttributeEvidence.MATCH else AttributeEvidence.OTHER
        }
        return result
    }

    private data class Node(
        val view: AssistStructure.ViewNode,
        val depth: Int,
        val scope: DocumentScope? = null,
        val githubScope: GitHubDocumentScope = GitHubDocumentScope(),
        val stagedSignIns: Map<StagedSignInSite, StagedSignInScope> = emptyMap(),
    )

    private companion object {
        const val TAG = "UpSPAQualification"
        const val MAX_WINDOWS = 4
        const val MAX_NODES = 512
        const val MAX_DEPTH = 32
        const val MAX_ATTRIBUTES = 32
        const val MAX_HINTS = 8
    }
}
