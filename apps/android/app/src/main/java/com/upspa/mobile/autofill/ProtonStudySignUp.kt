package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

private const val PROTON_SIGNUP_HOST = "account.proton.me"
private const val PROTON_SIGNUP_IDENTIFIER_HOST = "account-api.proton.me"
private const val PROTON_SIGNUP_FORM_NAME = "account-form"

private val protonSignupFieldHosts = listOf(PROTON_SIGNUP_HOST, PROTON_SIGNUP_IDENTIFIER_HOST, PROTON_SIGNUP_HOST)
private val protonSignupUsername = ChromeFormField("username", "username", "text", listOf("off"))
private val protonSignupFields = listOf(
    protonSignupUsername.copy(eligible = false, explicitlyHidden = true),
    protonSignupUsername,
    ChromeFormField("password", "password", "password", listOf("new-password")),
)

// After the first password is entered, Proton adds a same-host confirmation field to the form.
private val protonSignupConfirmFieldHosts = protonSignupFieldHosts + PROTON_SIGNUP_HOST
private val protonSignupConfirmFields = protonSignupFields +
    ChromeFormField("password-confirm", "password-confirm", "password", listOf("new-password"))

/**
 * Matches the measured signup form, before or after Proton adds its confirmation field.
 * The frame and the hidden username receive no data. Both password fields receive the same new password.
 */
internal fun matchProtonStudySignUp(
    host: String,
    formName: String?,
    fieldHosts: List<String?>,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != PROTON_SIGNUP_HOST || formName != PROTON_SIGNUP_FORM_NAME) return null
    val roles = when {
        fieldHosts == protonSignupFieldHosts && fields == protonSignupFields ->
            listOf(Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW)
        fieldHosts == protonSignupConfirmFieldHosts && fields == protonSignupConfirmFields ->
            listOf(Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW, Role.PASSWORD_NEW)
        else -> return null
    }

    return VerifiedChromeStudyRecipe(
        StudyDestination(PROTON_ACCOUNT_ORIGIN, StudyFillPurpose.SIGN_UP),
        roles,
    )
}
