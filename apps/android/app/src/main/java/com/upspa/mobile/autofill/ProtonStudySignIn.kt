package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

private const val PROTON_WEB_HOST = "account.proton.me"
private const val PROTON_PASSWORD_CAPACITY = 20L

private val hiddenProtonUsername = ChromeFormField(
    "username", "username", "text", emptyList(),
    eligible = false,
    explicitlyHidden = true,
)
private val protonCurrentPassword = ChromeFormField(
    "password", "password", "password", listOf("current-password"),
)

// Proton creates a new hidden username field on the password step. Only the password can be filled.
internal fun matchProtonStudyConfirmedPassword(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != PROTON_WEB_HOST || formName != "loginForm" || fields.size != 2) return null
    val (username, password) = fields
    if (username != hiddenProtonUsername ||
        password.copy(maxLength = null) != protonCurrentPassword ||
        (password.maxLength ?: Long.MAX_VALUE) < PROTON_PASSWORD_CAPACITY
    ) return null

    return VerifiedChromeStudyRecipe(
        StudyDestination(PROTON_ACCOUNT_ORIGIN, StudyFillPurpose.CONFIRM_PASSWORD),
        listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT),
        stagedIdentifierIndex = 0,
    )
}
