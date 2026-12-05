package com.upspa.mobile.autofill

import uniffi.upspa_mobile_ffi.NormalizedPasswordPolicy

internal const val N11_ORIGIN = "https://www.n11.com"
internal const val N11_HOST = "www.n11.com"
private const val N11_SIGNUP_MAX_LENGTH = 15L

internal val n11StudySignupPolicy: NormalizedPasswordPolicy
    get() = NormalizedPasswordPolicy(
        minLen = 8u,
        maxLen = N11_SIGNUP_MAX_LENGTH.toUInt(),
        requireUpper = true,
        requireLower = true,
        requireDigit = true,
        requireSymbol = false,
        allowedSymbols = "!@#\$%^&*",
        forbidWhitespace = true,
        forbiddenSubstrings = emptyList(),
    )

// Chrome reports the unnamed form in order. The initially readonly email is entered manually.
private val n11SignUpFields = listOf(
    ChromeFormField("firstName", "firstName", "text", emptyList(), maxLength = 50),
    ChromeFormField("lastName", "lastName", "text", emptyList(), maxLength = 50),
    ChromeFormField("email", "email", "text", emptyList()),
    ChromeFormField("gsmNumber", "gsmNumber", "tel", emptyList()),
    ChromeFormField("password", "password", "password", emptyList()),
)

internal fun matchN11StudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != N11_HOST || formName != "" || fields.size != n11SignUpFields.size) return null
    val structure = fields.map { field ->
        when (field.id) {
            "email" -> field.copy(eligible = true)
            "password" -> field.copy(maxLength = null)
            else -> field
        }
    }
    if (structure != n11SignUpFields) return null
    if ((fields.last().maxLength ?: Long.MAX_VALUE) < N11_SIGNUP_MAX_LENGTH) return null

    return VerifiedChromeStudyRecipe(
        StudyDestination(N11_ORIGIN, StudyFillPurpose.SIGN_UP),
        List(n11SignUpFields.lastIndex) { FieldClassifier.Role.UNKNOWN } + FieldClassifier.Role.PASSWORD_NEW,
    )
}
