package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import android.text.InputType
import android.view.View
import android.view.autofill.AutofillId
import androidx.annotation.RequiresApi

internal const val LINKEDIN_PACKAGE = "com.linkedin.android"
internal const val LINKEDIN_VERSION = 218800L
internal const val LINKEDIN_SIGNER = "3b6a403ca91d56ab854517720203176640816d3f923f92cca16138f5cc3d0727"
internal const val LINKEDIN_LOGIN_ACTIVITY = "com.linkedin.android.infra.navigation.MainActivity"
private const val LOGIN_CONTAINER = "growth_login_fragment_container"
private const val LOGIN_BUTTON = "growth_login_fragment_sign_in"
private const val LOGIN_EMAIL = "growth_login_join_fragment_email_address"
private const val LOGIN_PASSWORD = "growth_login_join_fragment_password"
private const val SIGNUP_SCROLL = "growth_join_split_form_scrollview"
private const val SIGNUP_CONTAINER = "growth_join_split_form_constraintlayout"
private const val SIGNUP_BUTTON = "growth_join_split_form_join_button"
private const val SIGNUP_EMAIL_CONTAINER = "growth_join_split_form_email_address_container"
private const val SIGNUP_EMAIL = "growth_join_split_form_email_address"
private const val SIGNUP_PASSWORD_CONTAINER = "growth_join_split_form_password_container"
private const val SIGNUP_PASSWORD = "growth_join_split_form_password"
private const val SIGNUP_PREFILL = "growth_join_split_form_prefill_lockup"
private const val SIGNUP_PASSWORDLESS = "growth_join_split_form_constraintlayout_passwordless"

@RequiresApi(Build.VERSION_CODES.P)
@Suppress("DEPRECATION")
internal fun PackageManager.hasQualifiedLinkedInAuthActivity(component: ComponentName): Boolean {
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
    node.hasCompiledStudyId(resources, LINKEDIN_PACKAGE, name)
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

/** LinkedIn reuses these editors on earlier screens under hidden field containers. */
internal fun linkedInSignupFocusedField(
    root: AssistStructure.ViewNode,
    resources: Resources,
    fields: List<FieldClassifier.Field>,
): AutofillId? {
    if (fields.size != 2) return null
    val scroll = root.visibleNodes().compiledNodes(resources, SIGNUP_SCROLL).singleOrNull() ?: return null
    val form = scroll.visibleChild(resources, SIGNUP_CONTAINER) ?: return null
    val button = form.visibleChild(resources, SIGNUP_BUTTON) ?: return null
    if (button.className != "android.widget.Button" || form.visibleNodes().any {
            it.hasCompiledStudyId(resources, LINKEDIN_PACKAGE, SIGNUP_PREFILL) ||
                it.hasCompiledStudyId(resources, LINKEDIN_PACKAGE, SIGNUP_PASSWORDLESS)
        }
    ) return null

    val email = form.visibleChild(resources, SIGNUP_EMAIL_CONTAINER)
        ?.visibleChild(resources, SIGNUP_EMAIL) ?: return null
    val password = form.visibleChild(resources, SIGNUP_PASSWORD_CONTAINER)
        ?.visibleChild(resources, SIGNUP_PASSWORD) ?: return null
    if (email.className != "android.widget.AutoCompleteTextView" ||
        email.inputType != InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
        password.className != "android.widget.EditText" ||
        password.inputType != (InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
    ) return null
    if (listOf(email, password).any {
            it.childCount != 0 || !it.isFocusable || it.autofillType != View.AUTOFILL_TYPE_TEXT
        }
    ) return null
    val emailId = email.autofillId ?: return null
    val passwordId = password.autofillId ?: return null
    if (emailId == passwordId || emailId != fields[0].autofillId || passwordId != fields[1].autofillId) return null
    return root.visibleNodes().singleOrNull { it.isFocused }
        ?.takeIf { it === email || it === password }?.autofillId
}

private fun AssistStructure.ViewNode.visibleChild(resources: Resources, name: String): AssistStructure.ViewNode? =
    (0 until childCount).asSequence().map(::getChildAt)
        .filter { it.isEnabled && it.visibility == View.VISIBLE && it.width > 0 && it.height > 0 }
        .compiledNodes(resources, name)
        .singleOrNull()

internal fun linkedInSignupForm(result: FieldClassifier.Result, hasSignupLayout: Boolean): VerifiedStudyForm? {
    val fields = result.fields
    if (!hasSignupLayout || result.intent != FieldClassifier.ScreenIntent.LOGIN || fields.size != 2 ||
        fields.any { it.tier != 2 || it.htmlAutocomplete != null }
    ) return null
    val (email, password) = fields
    if (email.debugKey != SIGNUP_EMAIL || email.role != FieldClassifier.Role.EMAIL || email.passwordInput ||
        email.hints.isNotEmpty() || password.debugKey != SIGNUP_PASSWORD ||
        password.role != FieldClassifier.Role.PASSWORD_CURRENT || !password.passwordInput ||
        password.hints != listOf("passwordAuto")
    ) return null

    // The signed signup view uses the same generic password hint as the login layout.
    val signup = FieldClassifier.Result(
        listOf(email, password.copy(role = FieldClassifier.Role.PASSWORD_NEW)),
        FieldClassifier.ScreenIntent.REGISTRATION,
    )
    return VerifiedStudyForm(StudyDestination(LINKEDIN_ORIGIN, StudyFillPurpose.SIGN_UP), signup)
}
