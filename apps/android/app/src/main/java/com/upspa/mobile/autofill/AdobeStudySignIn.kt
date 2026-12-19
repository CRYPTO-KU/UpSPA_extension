package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

private val adobeIdentifierFields = listOf(
    ChromeFormField("EmailPage-EmailField", "username", "email", listOf("email", "webauthn")),
    adobeHiddenPassword,
)

private val adobePasswordFields = listOf(
    ChromeFormField("", "username", "email", listOf("username"), eligible = false, explicitlyHidden = true),
    ChromeFormField("PasswordPage-PasswordField", "password", "password", listOf("current-password")),
)

/**
 * Adobe's two returning-account forms. The hidden identifier on PasswordForm checks
 * the account from an already established sign-in continuation.
 */
internal fun matchAdobeStudySignIn(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != ADOBE_HOST) return null
    val (purpose, roles) = when {
        formName == "EmailForm" && fields == adobeIdentifierFields ->
            StudyFillPurpose.USERNAME_STEP to listOf(Role.EMAIL, Role.UNKNOWN)
        formName == "PasswordForm" && fields == adobePasswordFields ->
            StudyFillPurpose.PASSWORD_STEP to listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT)
        else -> return null
    }
    return VerifiedChromeStudyRecipe(
        StudyDestination(ADOBE_ORIGIN, purpose),
        roles,
        stagedIdentifierIndex = 0,
        requiredFocusedFieldIndex = 1.takeIf { purpose == StudyFillPurpose.PASSWORD_STEP },
    )
}
