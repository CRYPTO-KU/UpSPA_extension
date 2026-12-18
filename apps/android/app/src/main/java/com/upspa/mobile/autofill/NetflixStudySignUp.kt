package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val NETFLIX_HOST = "www.netflix.com"
internal const val NETFLIX_ORIGIN = "https://$NETFLIX_HOST"
internal const val NETFLIX_SIGNUP_MAX_PASSWORD_LENGTH = 20

// Chrome reports an exact pair of IDs when navigating to the signup step and
// a distinct pair after reload. Neither layout has autocomplete hints.
private val signupProfiles = listOf(
    signupFields("_r_j_", "_r_n_"),
    signupFields("_R_5akqlalalalalemim_", "_R_5alalalalalalemim_"),
    // Measured on Chrome 159 (Android 17) on 2026-12-18 after navigating to the step: a new pair.
    signupFields("_r_4_", "_r_8_"),
)

private fun signupFields(emailId: String, passwordId: String) = listOf(
    ChromeFormField(emailId, "email", "email", emptyList()),
    ChromeFormField(passwordId, "password", "password", emptyList()),
)

internal fun matchNetflixStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != NETFLIX_HOST || formName != "") return null
    if (fields.map { it.copy(maxLength = null) } !in signupProfiles) return null
    if ((fields[1].maxLength ?: Long.MAX_VALUE) < NETFLIX_SIGNUP_MAX_PASSWORD_LENGTH) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(NETFLIX_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.EMAIL, Role.PASSWORD_NEW),
    )
}
