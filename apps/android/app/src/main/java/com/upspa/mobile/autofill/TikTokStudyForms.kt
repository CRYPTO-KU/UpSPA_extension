package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import uniffi.upspa_mobile_ffi.NormalizedPasswordPolicy

internal const val TIKTOK_HOST = "www.tiktok.com"
internal const val TIKTOK_ORIGIN = "https://$TIKTOK_HOST"
internal const val TIKTOK_MAX_PASSWORD_LENGTH = 20

// TikTok asks for 8–20 characters with letters, numbers and special characters.
internal val tiktokStudySignupPolicy: NormalizedPasswordPolicy
    get() = NormalizedPasswordPolicy(
        minLen = 16u,
        maxLen = TIKTOK_MAX_PASSWORD_LENGTH.toUInt(),
        requireUpper = true,
        requireLower = true,
        requireDigit = true,
        requireSymbol = true,
        allowedSymbols = "!@#\$%^&*",
        forbidWhitespace = true,
        forbiddenSubstrings = emptyList(),
    )

// Measured on Chrome 159 (Android 17) on 2026-12-18. After the email step, TikTok shows one unnamed
// password input in an unnamed form. The participant enters the same email in the UpSPA sheet.
internal val tiktokSignupPassword = ChromeFormField("", "", "password", listOf("new-password"))

internal fun matchTikTokStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != TIKTOK_HOST || formName != "" || fields.size != 1) return null
    val password = fields.single()
    if (password.copy(maxLength = null) != tiktokSignupPassword ||
        (password.maxLength ?: Long.MAX_VALUE) < TIKTOK_MAX_PASSWORD_LENGTH
    ) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(TIKTOK_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.PASSWORD_NEW),
    )
}
