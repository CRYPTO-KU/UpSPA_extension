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

/** Matches the measured signup form. The frame and the hidden username receive no data. */
internal fun matchProtonStudySignUp(
    host: String,
    formName: String?,
    fieldHosts: List<String?>,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != PROTON_SIGNUP_HOST || formName != PROTON_SIGNUP_FORM_NAME ||
        fieldHosts != protonSignupFieldHosts || fields != protonSignupFields
    ) return null

    return VerifiedChromeStudyRecipe(
        StudyDestination(PROTON_ACCOUNT_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW),
    )
}
