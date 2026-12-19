package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val FACEBOOK_WEB_HOST = "www.facebook.com"
internal const val FACEBOOK_SIGNUP_MAX_PASSWORD_LENGTH = 20

// Desktop Chrome groups these standalone inputs in an unnamed form. The two complete
// layouts were measured after switching to Desktop site and opening the route directly.
private val signupProfiles = listOf(
    signupFields("_r_7_", "_r_a_", "_r_16_", "_r_19_"),
    signupFields(
        "_R_1cl2r4jikacppb6amH1_",
        "_R_1kl2r4jikacppb6amH1_",
        "_R_6ad8r4jikacppb6amH1_",
        "_R_clar4jikacppb6amH1_",
    ),
)

private val signupRoles = listOf(Role.UNKNOWN, Role.UNKNOWN, Role.EMAIL, Role.PASSWORD_NEW)

private fun signupFields(firstName: String, lastName: String, contact: String, password: String) = listOf(
    ChromeFormField(firstName, firstName, "text", listOf("given-name")),
    ChromeFormField(lastName, lastName, "text", listOf("family-name")),
    ChromeFormField(contact, contact, "text", listOf("off")),
    ChromeFormField(password, password, "password", listOf("new-password")),
)

internal fun matchFacebookStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != FACEBOOK_WEB_HOST || formName != "") return null
    if (fields.map { it.copy(maxLength = null) } !in signupProfiles) return null
    if ((fields.last().maxLength ?: Long.MAX_VALUE) < FACEBOOK_SIGNUP_MAX_PASSWORD_LENGTH) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(FACEBOOK_ORIGIN, StudyFillPurpose.SIGN_UP),
        signupRoles,
    )
}
