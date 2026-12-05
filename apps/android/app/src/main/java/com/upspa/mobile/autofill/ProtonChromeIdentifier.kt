package com.upspa.mobile.autofill

// Chrome exposes one focused username field on the public first step of Proton sign-in.
private val protonIdentifierFields = listOf(
    ChromeFormField("username", "username", "text", listOf("username")),
)

internal fun matchProtonChromeIdentifier(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != "account.proton.me" || formName != "loginForm" || fields != protonIdentifierFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(PROTON_ACCOUNT_ORIGIN, StudyFillPurpose.IDENTIFIER_ONLY),
        listOf(FieldClassifier.Role.USERNAME),
    )
}
