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
private val drHiddenCaptcha = ChromeFormField(
    "g-recaptcha-response", "g-recaptcha-response", "textarea", emptyList(),
    eligible = false, explicitlyHidden = true,
)
private val drCaptchaIds = setOf("g-recaptcha-response", "g-recaptcha-response-1", "g-recaptcha-response-2")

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
    val required = recipe.fields.map { it.first }
    if (fields.take(required.size) != required) return null
    val trailing = fields.drop(required.size)
    val remaining = if (trailing.firstOrNull() == drHiddenTail) trailing.drop(1) else trailing
    if (remaining.isNotEmpty()) {
        val captcha = remaining.singleOrNull() ?: return null
        if (captcha.id !in drCaptchaIds || captcha.copy(id = drHiddenCaptcha.id) != drHiddenCaptcha) return null
    }
    return VerifiedChromeStudyRecipe(
        StudyDestination(DR_ORIGIN, recipe.purpose),
        recipe.fields.map { it.second } + List(trailing.size) { FieldClassifier.Role.UNKNOWN },
    )
}
