package com.upspa.mobile.autofill

import uniffi.upspa_mobile_ffi.NormalizedPasswordPolicy

internal const val DR_ORIGIN = "https://www.dr.com.tr"
private const val DR_HOST = "www.dr.com.tr"
private const val DR_SIGNUP_MAX_LENGTH = 16L

internal val drStudySignupPolicy: NormalizedPasswordPolicy
    get() = NormalizedPasswordPolicy(
        minLen = 8u,
        maxLen = DR_SIGNUP_MAX_LENGTH.toUInt(),
        requireUpper = false,
        requireLower = true,
        requireDigit = true,
        requireSymbol = false,
        allowedSymbols = "!@#\$%^&*",
        forbidWhitespace = true,
        forbiddenSubstrings = emptyList(),
    )

private data class DrFormRecipe(
    val purpose: StudyFillPurpose,
    val fields: List<Pair<ChromeFormField, FieldClassifier.Role>>,
)

// Both public routes include sign-in and signup. Match the focused form's complete ordered shape.
private val drSignIn = DrFormRecipe(
    StudyFillPurpose.SIGN_IN,
    listOf(
        ChromeFormField("email", "email", "email", listOf("off")) to FieldClassifier.Role.EMAIL,
        ChromeFormField("password", "password", "password", emptyList(), maxLength = 40) to
            FieldClassifier.Role.PASSWORD_CURRENT,
    ),
)

private val drSignUp = DrFormRecipe(
    StudyFillPurpose.SIGN_UP,
    listOf(
        ChromeFormField("firstName", "firstName", "text", emptyList()) to FieldClassifier.Role.UNKNOWN,
        ChromeFormField("lastName", "lastName", "text", emptyList()) to FieldClassifier.Role.UNKNOWN,
        ChromeFormField("email", "email", "email", emptyList()) to FieldClassifier.Role.EMAIL,
        ChromeFormField("passwordNew", "password", "password", emptyList(), maxLength = DR_SIGNUP_MAX_LENGTH) to
            FieldClassifier.Role.PASSWORD_NEW,
    ),
)

private val drHiddenTail = ChromeFormField("", "", "text", emptyList(), eligible = false, explicitlyHidden = true)

internal fun matchDrStudyForm(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != DR_HOST) return null
    val recipe = when (formName) {
        "login" -> drSignIn
        "" -> drSignUp
        else -> return null
    }
    val hasHiddenTail = fields.lastOrNull() == drHiddenTail
    val visibleFields = if (hasHiddenTail) fields.dropLast(1) else fields
    if (visibleFields != recipe.fields.map { it.first }) return null
    val roles = recipe.fields.map { it.second }
    return VerifiedChromeStudyRecipe(
        StudyDestination(DR_ORIGIN, recipe.purpose),
        if (hasHiddenTail) roles + FieldClassifier.Role.UNKNOWN else roles,
    )
}
