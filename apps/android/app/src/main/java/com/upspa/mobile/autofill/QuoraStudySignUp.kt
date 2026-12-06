package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val QUORA_ORIGIN = "https://www.quora.com"
private const val QUORA_SIGNUP_HOST = "www.quora.com"

private val quoraSignupFields = listOf(
    ChromeFormField(
        "confirmation-code", "confirmationCode", "text", emptyList(),
        eligible = false, explicitlyHidden = true,
    ),
    ChromeFormField("password", "password", "password", listOf("new-password")),
)

/** The email has already been verified on the site. Fill only the new password. */
internal fun matchQuoraStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != QUORA_SIGNUP_HOST || formName != "" || fields != quoraSignupFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(QUORA_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.UNKNOWN, Role.PASSWORD_NEW),
    )
}
