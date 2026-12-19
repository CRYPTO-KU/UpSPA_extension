package com.upspa.mobile.autofill

// The desktop signup page shows the email and password before revealing the name fields.
private val linkedInSignUpFields = listOf(
    ChromeFormField("email-address", "email-address", "email", emptyList()),
    ChromeFormField("password", "password", "password", listOf("new-password")),
    ChromeFormField("first-name", "first-name", "text", listOf("on"), eligible = false, explicitlyHidden = true),
    ChromeFormField("last-name", "last-name", "text", listOf("on"), eligible = false, explicitlyHidden = true),
)

internal fun matchLinkedInStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != LINKEDIN_HOST || formName != "" || fields != linkedInSignUpFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(LINKEDIN_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(
            FieldClassifier.Role.EMAIL,
            FieldClassifier.Role.PASSWORD_NEW,
            FieldClassifier.Role.UNKNOWN,
            FieldClassifier.Role.UNKNOWN,
        ),
    )
}
