package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import android.text.InputType
import android.view.View
import androidx.annotation.RequiresApi

internal const val SPOTIFY_ORIGIN = "https://accounts.spotify.com"
internal const val SPOTIFY_PACKAGE = "com.spotify.music"
internal const val SPOTIFY_VERSION = 148916405L
internal const val SPOTIFY_SIGNER = "6505b181933344f93893d586e399b94616183f04349cb572a9e81a3335e28ffd"
internal const val ZOOM_ORIGIN = "https://zoom.us"
internal const val ZOOM_PACKAGE = "us.zoom.videomeetings"
internal const val ZOOM_VERSION = 6702050L
internal const val ZOOM_SIGNER = "60b75724b34686e52bde944969de120f16bd6d959788d54384494caedd4e445d"

private const val EDIT_TEXT = "android.widget.EditText"

/** Matches independently verified native email entry forms. */
internal enum class NativeStudyIdentifier(
    val association: StudyNativeAssociation,
    private val version: Long,
    val activity: String,
    private val fieldResource: String?,
    private val ancestorResources: List<String>,
    private val inputType: Int,
    private val importance: Int,
    private val hints: List<String>,
    private val tier: Int,
    private val treeSize: Int? = null,
) {
    SPOTIFY(
        StudyNativeAssociation.SPOTIFY, SPOTIFY_VERSION, "com.spotify.login.loginflowimpl.LoginActivity",
        null, listOf("login_activity_root", "zero_navigation_container"), InputType.TYPE_NULL,
        View.IMPORTANT_FOR_AUTOFILL_AUTO, listOf("emailAddress"), 1,
    ),
    ZOOM(
        StudyNativeAssociation.ZOOM, ZOOM_VERSION, "com.zipow.videobox.LoginActivity",
        "inputView", listOf("viewLogin", "edtUserName"), InputType.TYPE_CLASS_TEXT,
        View.IMPORTANT_FOR_AUTOFILL_YES, emptyList(), 2,
    ),
    DROPBOX(
        StudyNativeAssociation.DROPBOX, DROPBOX_VERSION, DROPBOX_AUTH_ACTIVITY,
        null, listOf("action_bar_root", "rootView", "fragment_container"), InputType.TYPE_NULL,
        View.IMPORTANT_FOR_AUTOFILL_AUTO, listOf("emailAddress"), 1,
        treeSize = 7,
    );

    fun matchesInstallation(packageName: String, installedVersion: Long, currentSigner: String?): Boolean =
        packageName == association.packageName && installedVersion == version && currentSigner == association.signer

    /** The caller has already checked the installed identity and bounded the native tree. */
    @RequiresApi(Build.VERSION_CODES.P)
    fun matchForm(
        root: AssistStructure.ViewNode,
        resources: Resources,
        result: FieldClassifier.Result,
    ): VerifiedStudyForm? {
        val fieldId = result.fields.singleOrNull()?.autofillId ?: return null
        val paths = mutableListOf<List<AssistStructure.ViewNode>>()
        var nodeCount = 0
        fun visit(node: AssistStructure.ViewNode, ancestors: List<AssistStructure.ViewNode>) {
            nodeCount += 1
            val path = ancestors + node
            if (node.autofillId == fieldId) paths.add(path)
            for (index in 0 until node.childCount) visit(node.getChildAt(index), path)
        }
        visit(root, emptyList())
        val path = paths.singleOrNull() ?: return null
        val node = path.last()
        if (path.any { !it.isEnabled || it.visibility != View.VISIBLE } ||
            node.autofillType != View.AUTOFILL_TYPE_TEXT || node.childCount != 0
        ) return null

        val ancestors = path.dropLast(1).filter { it.idEntry in ancestorResources }
        val exactLayout = ancestors.size == ancestorResources.size && ancestors.zip(ancestorResources).all { (parent, name) ->
            parent.hasCompiledStudyId(resources, association.packageName, name)
        }
        val exactField = if (fieldResource == null) {
            node.idEntry == null
        } else {
            node.hasCompiledStudyId(resources, association.packageName, fieldResource)
        }
        val identifier = matchIdentifier(
            result, node.className, node.inputType, node.importantForAutofill, node.isFocused, exactLayout && exactField,
            nodeCount,
        )
        if (identifier != null || this != SPOTIFY) return identifier
        return matchSpotifyNativeConfirmedPassword(
            result, node.className, node.inputType, node.importantForAutofill, node.isFocused, exactLayout && exactField,
            nodeCount,
        )?.copy(requiredRequestFocus = fieldId)
    }

    internal fun matchIdentifier(
        result: FieldClassifier.Result,
        viewClass: String?,
        actualInputType: Int,
        actualImportance: Int,
        focused: Boolean,
        exactCompiledLayout: Boolean,
        actualTreeSize: Int? = null,
    ): VerifiedStudyForm? {
        val field = result.fields.singleOrNull() ?: return null
        if (treeSize != null && actualTreeSize != treeSize) return null
        if (!focused || !exactCompiledLayout || viewClass != EDIT_TEXT || actualInputType != inputType ||
            actualImportance != importance || result.intent != FieldClassifier.ScreenIntent.LOGIN ||
            field.debugKey != (fieldResource ?: EDIT_TEXT) || field.role != FieldClassifier.Role.EMAIL ||
            field.tier != tier || field.passwordInput || field.hints != hints || field.htmlAutocomplete != null
        ) return null
        return VerifiedStudyForm(StudyDestination(association.origin, StudyFillPurpose.IDENTIFIER_ONLY), result)
    }
}

@RequiresApi(Build.VERSION_CODES.P)
@Suppress("DEPRECATION")
internal fun PackageManager.verifiedNativeStudyIdentifier(component: ComponentName): NativeStudyIdentifier? {
    val recipe = NativeStudyIdentifier.entries.singleOrNull {
        it.association.packageName == component.packageName && it.activity == component.className
    } ?: return null
    return recipe.takeIf { hasVerifiedStudyNativeActivity(component, it) }
}

@RequiresApi(Build.VERSION_CODES.P)
@Suppress("DEPRECATION")
internal fun PackageManager.hasVerifiedStudyNativeActivity(
    component: ComponentName,
    release: NativeStudyIdentifier,
): Boolean {
    if (component.packageName != release.association.packageName) return false
    val activity = getActivityInfo(component, 0)
    if (activity.packageName != component.packageName || activity.name != component.className || !activity.enabled ||
        !activity.applicationInfo.enabled || activity.exported || activity.targetActivity != null
    ) return false
    val app = getPackageInfo(component.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = app.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint()
    return release.matchesInstallation(app.packageName, app.longVersionCode, signer)
}
