package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi
import com.upspa.mobile.autofill.FieldClassifier.Role
import uniffi.upspa_mobile_ffi.NormalizedPasswordPolicy

internal const val DROPBOX_PACKAGE = "com.dropbox.android"
internal const val DROPBOX_VERSION = 50120200L
internal const val DROPBOX_SIGNER = "3467b909be2a577043bb77406388320df882276c937d09689c4d894193984c01"
internal const val DROPBOX_SIGNUP_ACTIVITY = "com.dropbox.dbapp.auth.login.DbappLoginActivity"

internal fun dropboxSignupPolicy(association: StudyNativeAssociation?): NormalizedPasswordPolicy? {
    val requiresSymbol = when (association) {
        null -> false
        StudyNativeAssociation.DROPBOX -> true
        else -> return null
    }
    return NormalizedPasswordPolicy(16u, 20u, true, true, true, requiresSymbol, "!@#\$%^&*", true, emptyList())
}

internal fun matchesDropboxPendingSignupPolicy(
    association: StudyNativeAssociation?,
    storedPolicy: NormalizedPasswordPolicy,
): Boolean = dropboxSignupPolicy(association) == storedPolicy

private val signupFields = listOf(
    "new_account_first_name" to "new_account_first_name_edit",
    "new_account_last_name" to "new_account_last_name_edit",
    "new_account_email" to "signup_email_text_view",
    "new_account_password" to "signup_password_text_view",
)

@RequiresApi(Build.VERSION_CODES.P)
@Suppress("DEPRECATION")
internal fun PackageManager.hasQualifiedDropboxSignup(component: ComponentName): Boolean {
    if (component.packageName != DROPBOX_PACKAGE || component.className != DROPBOX_SIGNUP_ACTIVITY) return false
    val activity = getActivityInfo(component, 0)
    if (activity.packageName != DROPBOX_PACKAGE || activity.name != DROPBOX_SIGNUP_ACTIVITY ||
        !activity.enabled || !activity.applicationInfo.enabled || !activity.exported || activity.targetActivity != null
    ) return false
    val app = getPackageInfo(DROPBOX_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = app.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint()
    return matchesDropboxSignupInstallation(app.packageName, app.longVersionCode, signer)
}

internal fun matchesDropboxSignupInstallation(packageName: String, version: Long, signer: String?): Boolean =
    packageName == DROPBOX_PACKAGE && version == DROPBOX_VERSION && signer == DROPBOX_SIGNER

/** The caller has already bounded the tree and verified that all nodes are native. */
internal fun hasDropboxSignupLayout(
    root: AssistStructure.ViewNode,
    resources: Resources,
    fields: List<FieldClassifier.Field>,
): Boolean {
    val ids = fields.map { it.autofillId ?: return false }
    if (ids.size != signupFields.size || ids.toSet().size != ids.size) return false
    val paths = ids.associateWith { mutableListOf<List<AssistStructure.ViewNode>>() }

    fun visit(node: AssistStructure.ViewNode, parents: List<AssistStructure.ViewNode>) {
        if (!node.isEnabled || node.visibility != View.VISIBLE) return
        val path = parents + node
        paths[node.autofillId]?.add(path)
        for (index in 0 until node.childCount) visit(node.getChildAt(index), path)
    }
    visit(root, emptyList())

    val nodes = ids.zip(signupFields).map { (id, field) ->
        val path = paths.getValue(id).singleOrNull() ?: return false
        val expectedParents = listOf("new_account_scroll_view", "container", field.first)
        val parents = path.dropLast(1).filter { it.idPackage == DROPBOX_PACKAGE }.takeLast(expectedParents.size)
        if (parents.size != expectedParents.size || parents.zip(expectedParents).any { (node, name) ->
                !node.hasCompiledStudyId(resources, DROPBOX_PACKAGE, name)
            }
        ) return false
        val node = path.last()
        if (!node.hasCompiledStudyId(resources, DROPBOX_PACKAGE, field.second) ||
            node.autofillType != View.AUTOFILL_TYPE_TEXT || node.childCount != 0
        ) return false
        node
    }
    return nodes.singleOrNull { it.isFocused } in nodes.takeLast(2)
}

internal fun dropboxNativeSignupForm(
    result: FieldClassifier.Result,
    exactLayout: Boolean,
): VerifiedStudyForm? {
    val fields = result.fields
    if (!exactLayout || result.intent != FieldClassifier.ScreenIntent.REGISTRATION ||
        fields.map { it.debugKey } != signupFields.map { it.second } || fields.any { it.htmlAutocomplete != null }
    ) return null
    val (first, last, email, password) = fields
    if (first.hints != listOf("personGivenName") || first.passwordInput ||
        last.hints != listOf("personFamilyName") || last.passwordInput ||
        email.hints != listOf("newUsername") || email.role != Role.USERNAME || email.tier != 1 || email.passwordInput ||
        password.hints.firstOrNull() != "newPassword" || password.hints.size != 2 ||
        password.role != Role.PASSWORD_NEW || password.tier != 1 || !password.passwordInput
    ) return null

    val classified = result.copy(fields = listOf(email.copy(role = Role.EMAIL), password))
    return VerifiedStudyForm(StudyDestination(DROPBOX_ORIGIN, StudyFillPurpose.SIGN_UP), classified)
}
