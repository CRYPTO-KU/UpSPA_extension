package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import uniffi.upspa_mobile_ffi.NormalizedPasswordPolicy

private const val SPOTIFY_SIGNUP_HOST = "www.spotify.com"
private const val SPOTIFY_SIGNUP_MAX_PASSWORD_LENGTH = 20

// Lowercase letters and digits satisfy Spotify's letter and digit-or-symbol rules.
internal val spotifyStudySignupPolicy
    get() = NormalizedPasswordPolicy(
        minLen = 10u,
        maxLen = SPOTIFY_SIGNUP_MAX_PASSWORD_LENGTH.toUInt(),
        requireUpper = false,
        requireLower = true,
        requireDigit = true,
        requireSymbol = false,
        allowedSymbols = "!@#\$%^&*",
        forbidWhitespace = true,
        forbiddenSubstrings = emptyList(),
    )

private val signupIdentifier = ChromeFormField(
    "username", "username", "email", listOf("username"), eligible = false, explicitlyHidden = true,
)
private val signupPassword = ChromeFormField("new-password", "new-password", "password", listOf("new-password"))

/** Chrome replaces the identifier step. The participant enters the same email in UpSPA. */
internal fun matchSpotifyStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != SPOTIFY_SIGNUP_HOST || formName != "" || fields.size != 2 || fields[0] != signupIdentifier) {
        return null
    }
    val password = fields[1]
    if (password.copy(maxLength = null) != signupPassword ||
        (password.maxLength ?: Long.MAX_VALUE) < SPOTIFY_SIGNUP_MAX_PASSWORD_LENGTH
    ) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(SPOTIFY_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.UNKNOWN, Role.PASSWORD_NEW),
    )
}
