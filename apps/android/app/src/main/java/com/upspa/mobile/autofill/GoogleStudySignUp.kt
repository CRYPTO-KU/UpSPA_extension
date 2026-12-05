package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import uniffi.upspa_mobile_ffi.NormalizedPasswordPolicy

private const val GOOGLE_SIGNUP_MAX_PASSWORD_LENGTH = 20

// The browser study uses a 12–20 character policy for Google Account enrollment.
internal val googleStudySignupPolicy
    get() = NormalizedPasswordPolicy(
        minLen = 12u,
        maxLen = GOOGLE_SIGNUP_MAX_PASSWORD_LENGTH.toUInt(),
        requireUpper = true,
        requireLower = true,
        requireDigit = true,
        requireSymbol = false,
        allowedSymbols = "!@#\$%^&*",
        forbidWhitespace = true,
        forbiddenSubstrings = emptyList(),
    )

// Desktop site mode reports the two new-password controls together. Google has already
// collected the account address, so this form authorizes only new passwords.
private val passwordFields = listOf(
    ChromeFormField("", "Passwd", "password", listOf("off")),
    ChromeFormField("", "PasswdAgain", "password", listOf("off")),
)
private val signupChallenge = ChromeFormField(
    "g-recaptcha-response-100000", "g-recaptcha-response", "textarea", emptyList(),
    eligible = false, explicitlyHidden = true,
)

internal fun matchGoogleStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != GOOGLE_ACCOUNT_HOST || formName != "") return null
    if (fields.size != passwordFields.size + 1 || fields.last() != signupChallenge) return null
    val passwords = fields.take(passwordFields.size)
    if (passwords.map { it.copy(maxLength = null) } != passwordFields) return null
    if (passwords.any { (it.maxLength ?: Long.MAX_VALUE) < GOOGLE_SIGNUP_MAX_PASSWORD_LENGTH }) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(GOOGLE_ACCOUNT_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.PASSWORD_NEW, Role.PASSWORD_NEW, Role.UNKNOWN),
    )
}
