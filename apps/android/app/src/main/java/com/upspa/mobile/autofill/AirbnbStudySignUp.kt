package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

// Chrome in Turkey is redirected from www.airbnb.com to this host. The recipe and the enrolled
// origin use the host that the measured signup form reported.
internal const val AIRBNB_HOST = "www.airbnb.com.tr"
internal const val AIRBNB_ORIGIN = "https://$AIRBNB_HOST"
internal const val AIRBNB_SIGNUP_MAX_PASSWORD_LENGTH = 20

private const val AIRBNB_SIGNUP_FORM_NAME = "signup-form"

// Measured on Chrome 159 (Android 17) on 2026-12-18 after email verification with Airbnb's code.
// The verified email is not part of this form; the participant enters it in the UpSPA sheet.
private val airbnbSignupFields = listOf(
    ChromeFormField("firstName", "firstName", "text", listOf("off")),
    ChromeFormField("lastName", "lastName", "text", listOf("off")),
    ChromeFormField("dob", "dob", "date", listOf("off")),
    ChromeFormField("password", "password", "password", listOf("new-password")),
)

/** Matches Airbnb's signup details form. Only the new password can receive a value. */
internal fun matchAirbnbStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != AIRBNB_HOST || formName != AIRBNB_SIGNUP_FORM_NAME || fields.size != airbnbSignupFields.size) return null
    val password = fields.last()
    if (fields.dropLast(1) != airbnbSignupFields.dropLast(1) ||
        password.copy(maxLength = null) != airbnbSignupFields.last() ||
        (password.maxLength ?: Long.MAX_VALUE) < AIRBNB_SIGNUP_MAX_PASSWORD_LENGTH
    ) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(AIRBNB_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW),
    )
}

private const val AIRBNB_SIGN_IN_PASSWORD_FORM_NAME = "login-password"
private val airbnbCurrentPassword = ChromeFormField("password", "password", "password", listOf("current-password"))

/**
 * Airbnb's password sign-in step, reached from the email code screen. The form has no identifier node,
 * so the participant explicitly confirms the saved email in UpSPA before the password is filled.
 */
internal fun matchAirbnbStudyConfirmedPassword(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != AIRBNB_HOST || formName != AIRBNB_SIGN_IN_PASSWORD_FORM_NAME || fields.size != 1) return null
    val password = fields.single()
    if (password.copy(maxLength = null) != airbnbCurrentPassword ||
        (password.maxLength ?: Long.MAX_VALUE) < AIRBNB_SIGNUP_MAX_PASSWORD_LENGTH
    ) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(AIRBNB_ORIGIN, StudyFillPurpose.CONFIRM_PASSWORD),
        listOf(Role.PASSWORD_CURRENT),
        requiredFocusedFieldIndex = 0,
        passwordOnlyConfirmation = true,
    )
}
