package com.upspa.mobile.autofill

private const val LINKEDIN_HOST = "www.linkedin.com"
private const val LINKEDIN_ORIGIN = "https://www.linkedin.com"

// Chrome exposes the rendered identifier and WebAuthn autocomplete tokens as separate hints.
private val linkedInSignInFields = listOf(
    ChromeFormField("username", "session_key", "email", listOf("username", "webauthn")),
    ChromeFormField("password", "session_password", "password", listOf("current-password")),
)

internal fun matchLinkedInStudySignIn(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != LINKEDIN_HOST || formName != "" || fields != linkedInSignInFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(LINKEDIN_ORIGIN, StudyFillPurpose.SIGN_IN),
        listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.PASSWORD_CURRENT),
    )
}
