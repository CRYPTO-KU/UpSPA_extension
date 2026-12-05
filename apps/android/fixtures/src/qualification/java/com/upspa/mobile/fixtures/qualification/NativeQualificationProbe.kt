package com.upspa.mobile.fixtures.qualification

import android.app.assist.AssistStructure
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import android.os.CancellationSignal
import android.text.InputType
import android.view.View
import java.security.MessageDigest

private const val MAX_NODES = 512
private const val MAX_DEPTH = 32
private const val MAX_TEXT_FIELDS = 16
private const val MAX_HINTS = 8
private const val MAX_REPORTED_PARENTS = 3

private val zoomFieldIds = setOf("inputView", "txtPassword")
private val compiledActivityName = Regex("[A-Za-z_][A-Za-z0-9_.$]{0,159}")
private val compiledResourceName = Regex("[A-Za-z_][A-Za-z0-9_]{0,63}")

/** Qualification scope only. These signers grant no credential delivery. */
internal enum class NativeQualificationCandidate(
    val packageName: String,
    val label: String,
    private val signers: Set<String>,
    private val activities: Set<String> = emptySet(),
) {
    ZOOM(
        "us.zoom.videomeetings", "zoom", emptySet(),
        setOf("com.zipow.videobox.LoginActivity", "com.zipow.videobox.SignupActivity"),
    ),
    DROPBOX(
        "com.dropbox.android", "dropbox",
        setOf("3467b909be2a577043bb77406388320df882276c937d09689c4d894193984c01"),
        setOf(
            "com.dropbox.dbapp.auth.login.DbappLoginActivity",
            "com.dropbox.dbapp.auth.login.DbappLoginModalActivity",
        ),
    ),
    SPOTIFY(
        "com.spotify.music", "spotify",
        setOf("6505b181933344f93893d586e399b94616183f04349cb572a9e81a3335e28ffd"),
    ),
    INSTAGRAM(
        "com.instagram.android", "instagram",
        setOf(
            "5f3e50f435583c9ae626302a71f7340044087a7e2c60adacfc254205a993e305",
            "3a10c50c18ba937506c2875e9047be74f8fd8b86fae2ff9feaa50a81fcb4c014",
        ),
    );

    fun acceptsSigners(currentSigners: List<String>): Boolean = currentSigners.singleOrNull() in signers

    fun acceptsActivity(activity: String): Boolean = activities.isEmpty() || activity in activities
}

internal fun nativeQualificationCandidate(packageName: String?): NativeQualificationCandidate? =
    NativeQualificationCandidate.entries.firstOrNull { it.packageName == packageName }

/** Reports compiled Android identifiers and field types on the opt-in qualification build. */
internal fun inspectNativeQualification(
    structure: AssistStructure,
    signal: CancellationSignal,
    packages: PackageManager,
): String? {
    val component = structure.activityComponent ?: return null
    val candidate = nativeQualificationCandidate(component.packageName) ?: return null
    val prefix = "native candidate=${candidate.label}"
    if (!candidate.acceptsActivity(component.className)) return "$prefix result=OTHER_ACTIVITY"
    val resources = if (candidate == NativeQualificationCandidate.ZOOM) {
        null
    } else {
        verifiedQualificationResources(packages, component, candidate) ?: return "$prefix result=UNVERIFIED_APP"
    }
    if (structure.windowNodeCount != 1) return "$prefix result=WINDOW_COUNT"
    val fields = mutableListOf<String>()
    val reportParents = candidate == NativeQualificationCandidate.DROPBOX
    var visited = 0
    var web = false
    fun visit(node: AssistStructure.ViewNode, depth: Int, parents: List<String> = emptyList()): Boolean {
        if (signal.isCanceled || ++visited > MAX_NODES || depth > MAX_DEPTH) return false
        val childCount = node.childCount
        if (childCount !in 0..(MAX_NODES - visited)) return false
        val webScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) node.webScheme else null
        if (node.webDomain != null || webScheme != null || node.htmlInfo != null || node.className == "android.webkit.WebView") {
            web = true
        }
        val compiledId = if (reportParents) nativeResourceId(node, candidate.packageName, resources) else null
        if (node.autofillType == View.AUTOFILL_TYPE_TEXT && node.visibility == View.VISIBLE && node.isEnabled) {
            if (fields.size == MAX_TEXT_FIELDS) return false
            val hints = node.autofillHints.orEmpty()
            if (hints.size > MAX_HINTS) return false
            val id = compiledId ?: nativeResourceId(node, candidate.packageName, resources)
            val roles = hints.map { hint ->
                when (hint) {
                    "emailAddress", "username", "password", "newUsername", "newPassword",
                    "phoneNumber", "smsOTPCode" -> hint
                    else -> "other"
                }
            }.joinToString(",").ifEmpty { "none" }
            val input = nativeInputType(node.inputType)
            val focus = if (node.isFocused) "/focused" else ""
            val ancestry = if (reportParents) "/parents=${parents.joinToString(",").ifEmpty { "none" }}" else ""
            fields += "$id/$input/$roles$focus$ancestry"
        }
        val nextParents = if (compiledId == null || compiledId == "other") parents
            else parents.takeLast(MAX_REPORTED_PARENTS - 1) + compiledId
        return (0 until childCount).all { visit(node.getChildAt(it), depth + 1, nextParents) }
    }
    val root = structure.getWindowNodeAt(0).rootViewNode ?: return null
    if (!visit(root, 0)) return if (signal.isCanceled) null else "$prefix result=TRAVERSAL_LIMIT"
    return "$prefix activity=${component.className} web=$web fields=${fields.joinToString("|").ifEmpty { "none" }}"
}

@Suppress("DEPRECATION")
private fun verifiedQualificationResources(
    packages: PackageManager,
    component: ComponentName,
    candidate: NativeQualificationCandidate,
): Resources? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || !compiledActivityName.matches(component.className)) return null
    return try {
        val installed = packages.getPackageInfo(candidate.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val signers = installed.signingInfo?.apkContentsSigners.orEmpty().map { signer ->
            MessageDigest.getInstance("SHA-256").digest(signer.toByteArray()).joinToString("") { "%02x".format(it) }
        }
        if (installed.packageName != candidate.packageName || !candidate.acceptsSigners(signers)) return null
        val activity = packages.getActivityInfo(component, 0)
        if (activity.packageName != candidate.packageName || activity.name != component.className) return null
        packages.getResourcesForApplication(candidate.packageName)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}

private fun nativeResourceId(node: AssistStructure.ViewNode, packageName: String, resources: Resources?): String {
    if (node.idPackage != packageName) return "other"
    if (resources == null) return node.idEntry?.takeIf { it in zoomFieldIds } ?: "other"
    return try {
        if (resources.getResourcePackageName(node.id) != packageName || resources.getResourceTypeName(node.id) != "id") {
            return "other"
        }
        safeCompiledNativeId(node.idEntry, resources.getResourceEntryName(node.id))
    } catch (_: Resources.NotFoundException) {
        "other"
    }
}

internal fun safeCompiledNativeId(reportedId: String?, installedId: String): String =
    installedId.takeIf { it == reportedId && compiledResourceName.matches(it) } ?: "other"

internal fun nativeInputType(inputType: Int): String =
    when (inputType and (InputType.TYPE_MASK_CLASS or InputType.TYPE_MASK_VARIATION)) {
        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS -> "email"
        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD -> "password"
        InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD -> "visible-password"
        InputType.TYPE_CLASS_PHONE -> "phone"
        InputType.TYPE_CLASS_TEXT -> "text"
        else -> "other"
    }
