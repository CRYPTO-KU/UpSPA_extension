package com.upspa.mobile.autofill

import uniffi.upspa_mobile_ffi.NormalizedPasswordPolicy

internal const val STACK_OVERFLOW_ORIGIN = "https://stackoverflow.com"
internal const val STACK_OVERFLOW_SIGNUP_EMAIL_MAX_LENGTH = 100

internal val stackOverflowStudySignupPolicy: NormalizedPasswordPolicy
    get() = NormalizedPasswordPolicy(
        minLen = 16u,
        maxLen = 20u,
        requireUpper = true,
        requireLower = true,
        requireDigit = true,
        requireSymbol = false,
        allowedSymbols = "!@#\$%^&*",
        forbidWhitespace = true,
        forbiddenSubstrings = emptyList(),
    )

// The public signup and sign-in pages share a form id. The exact password hint selects signup.
private val stackOverflowSignUpFields = listOf(
    ChromeFormField("email", "email", "email", emptyList(), maxLength = STACK_OVERFLOW_SIGNUP_EMAIL_MAX_LENGTH.toLong()),
    ChromeFormField("password", "password", "password", listOf("new-password")),
)

/** Matches the signup form observed at /users/signup after the caller verifies its Chrome request. */
internal fun matchStackOverflowStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != "stackoverflow.com" || formName != "login-form" || fields != stackOverflowSignUpFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(STACK_OVERFLOW_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(FieldClassifier.Role.EMAIL, FieldClassifier.Role.PASSWORD_NEW),
    )
}
