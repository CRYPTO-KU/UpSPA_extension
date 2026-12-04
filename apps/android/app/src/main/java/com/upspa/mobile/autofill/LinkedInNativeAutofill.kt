package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi

internal const val LINKEDIN_PACKAGE = "com.linkedin.android"
internal const val LINKEDIN_VERSION = 218800L
internal const val LINKEDIN_SIGNER = "3b6a403ca91d56ab854517720203176640816d3f923f92cca16138f5cc3d0727"
internal const val LINKEDIN_LOGIN_ACTIVITY = "com.linkedin.android.infra.navigation.MainActivity"
private const val LOGIN_CONTAINER = "growth_login_fragment_container"
private const val LOGIN_BUTTON = "growth_login_fragment_sign_in"
private const val LOGIN_EMAIL = "growth_login_join_fragment_email_address"
private const val LOGIN_PASSWORD = "growth_login_join_fragment_password"

@RequiresApi(Build.VERSION_CODES.P)
@Suppress("DEPRECATION")
internal fun PackageManager.hasQualifiedLinkedInLogin(component: ComponentName): Boolean {
    if (component.packageName != LINKEDIN_PACKAGE || component.className != LINKEDIN_LOGIN_ACTIVITY) return false
    val activity = getActivityInfo(component, 0)
    if (activity.packageName != LINKEDIN_PACKAGE || activity.name != LINKEDIN_LOGIN_ACTIVITY ||
        !activity.enabled || !activity.applicationInfo.enabled || !activity.exported || activity.targetActivity != null
    ) return false
    val info = getPackageInfo(LINKEDIN_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = info.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint()
    return matchesLinkedInInstallation(info.packageName, info.longVersionCode, signer)
}

internal fun matchesLinkedInInstallation(packageName: String, version: Long, currentSigner: String?): Boolean =
    packageName == LINKEDIN_PACKAGE && version == LINKEDIN_VERSION && currentSigner == LINKEDIN_SIGNER

/** The caller bounds the native tree and verifies the package before checking its installed resources. */
internal fun hasLinkedInLoginLayout(
    root: AssistStructure.ViewNode,
    resources: Resources,
    fields: List<FieldClassifier.Field>,
): Boolean {
    if (fields.size != 2) return false
    val container = root.visibleNodes().compiledNodes(resources, LOGIN_CONTAINER).singleOrNull() ?: return false
    val loginNodes = container.visibleNodes().toList()
    if (loginNodes.asSequence().compiledNodes(resources, LOGIN_BUTTON).singleOrNull() == null) return false
    val email = loginNodes.asSequence().compiledNodes(resources, LOGIN_EMAIL).singleOrNull() ?: return false
    val password = loginNodes.asSequence().compiledNodes(resources, LOGIN_PASSWORD).singleOrNull() ?: return false
    return email.autofillId != null && email.autofillId == fields[0].autofillId &&
        password.autofillId != null && password.autofillId == fields[1].autofillId &&
        email.autofillId != password.autofillId && email.isFocused != password.isFocused
}

private fun AssistStructure.ViewNode.visibleNodes(): Sequence<AssistStructure.ViewNode> = sequence {
    if (!isEnabled || visibility != View.VISIBLE) return@sequence
    yield(this@visibleNodes)
    for (index in 0 until childCount) yieldAll(getChildAt(index).visibleNodes())
}

private fun Sequence<AssistStructure.ViewNode>.compiledNodes(
    resources: Resources,
    name: String,
): Sequence<AssistStructure.ViewNode> = filter { node ->
    node.idPackage == LINKEDIN_PACKAGE && node.idEntry == name &&
        resources.getResourceName(node.id) == "$LINKEDIN_PACKAGE:id/$name"
}

internal fun linkedInSignInForm(result: FieldClassifier.Result, hasLoginLayout: Boolean): VerifiedStudyForm? {
    val fields = result.fields
    if (!hasLoginLayout || result.intent != FieldClassifier.ScreenIntent.LOGIN || fields.size != 2 ||
        fields.any { it.tier != 2 || it.htmlAutocomplete != null }
    ) return null
    val (email, password) = fields
    if (email.debugKey != LOGIN_EMAIL || email.role != FieldClassifier.Role.EMAIL || email.passwordInput ||
        email.hints.isNotEmpty() || password.debugKey != LOGIN_PASSWORD ||
        password.role != FieldClassifier.Role.PASSWORD_CURRENT || !password.passwordInput ||
        password.hints != listOf("passwordAuto")
    ) return null
    return VerifiedStudyForm(StudyDestination(LINKEDIN_ORIGIN, StudyFillPurpose.SIGN_IN), result)
}
