package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val EBAY_ORIGIN = "https://signin.ebay.com"
internal const val EBAY_SIGNUP_EMAIL_MAX_LENGTH = 64
private const val EBAY_SIGNUP_HOST = "signup.ebay.com"
private const val EBAY_SIGNUP_FORM = "create-personal-account-with-email"

private val ebaySignUpFields = listOf(
    ChromeFormField("firstname", "firstname", "text", listOf("given-name"), maxLength = 63),
    ChromeFormField("lastname", "lastname", "text", listOf("family-name"), maxLength = 63),
    ChromeFormField("Email", "Email", "text", listOf("email"), maxLength = EBAY_SIGNUP_EMAIL_MAX_LENGTH.toLong()),
    ChromeFormField("suggestion", "suggestion", "text", emptyList(), eligible = false, explicitlyHidden = true),
    ChromeFormField("password", "password", "password", listOf("new-password"), maxLength = 64),
)

internal fun matchEbayStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != EBAY_SIGNUP_HOST || formName != EBAY_SIGNUP_FORM || fields != ebaySignUpFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(EBAY_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.UNKNOWN, Role.UNKNOWN, Role.EMAIL, Role.UNKNOWN, Role.PASSWORD_NEW),
    )
}
