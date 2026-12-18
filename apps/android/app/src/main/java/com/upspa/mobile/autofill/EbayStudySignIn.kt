package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

private const val EBAY_SIGN_IN_HOST = "signin.ebay.com"
internal const val EBAY_ORIGIN = "https://$EBAY_SIGN_IN_HOST"
private const val EBAY_SIGN_IN_FORM = "signin-form"
private const val SIGN_IN_FIELD_LIMIT = 64

private val identifier = ChromeFormField(
    "userid", "userid", "text", listOf("username", "webauthn"), maxLength = SIGN_IN_FIELD_LIMIT.toLong(),
)
// eBay also serves this field without the webauthn token. No other hint is accepted.
private val identifierHintsWithoutPasskey = listOf("username")
private val password = ChromeFormField(
    "pass", "pass", "password", listOf("current-password"), maxLength = SIGN_IN_FIELD_LIMIT.toLong(),
)
private val hiddenPassword = password.copy(eligible = false, explicitlyHidden = true)
private val hiddenIdentifier = identifier.copy(eligible = false, explicitlyHidden = true)
private val revealedPassword = password.copy(eligible = false, revealedAfterSnapshot = true)

internal fun matchEbayStudySignIn(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != EBAY_SIGN_IN_HOST || formName != EBAY_SIGN_IN_FORM || fields.size != 2) return null
    val (reportedAccountField, passwordField) = fields
    val accountField = if (reportedAccountField.hints == identifierHintsWithoutPasskey) {
        reportedAccountField.copy(hints = identifier.hints)
    } else {
        reportedAccountField
    }
    if (accountField == identifier && passwordField == hiddenPassword) {
        return VerifiedChromeStudyRecipe(
            StudyDestination(EBAY_ORIGIN, StudyFillPurpose.USERNAME_STEP),
            listOf(Role.USERNAME, Role.UNKNOWN),
            stagedIdentifierIndex = 0,
        )
    }
    if (accountField != identifier && accountField != hiddenIdentifier) return null
    if (passwordField != password && passwordField != revealedPassword) return null

    // Chrome may retain the hidden identifier. The protected request still requires its exact
    // account value and both original field IDs from the first step.
    return VerifiedChromeStudyRecipe(
        StudyDestination(EBAY_ORIGIN, StudyFillPurpose.PASSWORD_STEP),
        listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT),
        stagedIdentifierIndex = 0,
        revealedFieldIndex = 1.takeIf { passwordField == revealedPassword },
        requiredFocusedFieldIndex = 1,
    )
}

internal fun isEbayStudySignInIdentifier(value: String): Boolean =
    value.length in 1..SIGN_IN_FIELD_LIMIT && value.none { it.isWhitespace() || it.isISOControl() || it == '|' }
