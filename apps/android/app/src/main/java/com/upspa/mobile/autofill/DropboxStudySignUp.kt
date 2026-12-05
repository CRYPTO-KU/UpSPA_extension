package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

private const val DROPBOX_HOST = "www.dropbox.com"
internal const val DROPBOX_ORIGIN = "https://$DROPBOX_HOST"

private val dropboxIdSuffix = Regex("[0-9]{1,22}")

private val dropboxInitialEmail = ChromeFormField(null, "susi_email", "email", listOf("username", "webauthn"))
private val dropboxInitialPasswordHelper = ChromeFormField(
    "credential-autofill-hint", "autofill-password", "password", emptyList(),
    eligible = false, explicitlyHidden = true,
)

/** Dropbox uses this first form for both entry points. Only the known email field can receive a value. */
internal fun matchDropboxStudyIdentifier(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != DROPBOX_HOST || formName != "" || fields.size != 2) return null
    val (email, passwordHelper) = fields
    if (!email.hasDropboxGeneratedId() || email.copy(id = null) != dropboxInitialEmail ||
        passwordHelper != dropboxInitialPasswordHelper
    ) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(DROPBOX_ORIGIN, StudyFillPurpose.IDENTIFIER_ONLY),
        listOf(Role.EMAIL, Role.UNKNOWN),
    )
}

// Chrome reports this unnamed form after Dropbox completes the email checks.
// The input IDs use their field names followed by generated decimal digits.
private val dropboxSignUpFields = listOf(
    ChromeFormField(null, "email", "email", listOf("username")),
    ChromeFormField(null, "fname", "text", listOf("given-name")),
    ChromeFormField(null, "lname", "text", listOf("family-name")),
    ChromeFormField(null, "password", "password", listOf("new-password")),
)

internal fun matchDropboxStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != DROPBOX_HOST || formName != "" || fields.size != dropboxSignUpFields.size) return null
    val normalized = fields.map { field ->
        if (!field.hasDropboxGeneratedId()) return null
        field.copy(id = null)
    }
    if (normalized != dropboxSignUpFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(DROPBOX_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.EMAIL, Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW),
    )
}

private fun ChromeFormField.hasDropboxGeneratedId(): Boolean {
    val prefix = name ?: return false
    val fieldId = id ?: return false
    return fieldId.startsWith(prefix) && dropboxIdSuffix.matches(fieldId.removePrefix(prefix))
}

private val dropboxPasswordEmailHelper = ChromeFormField(
    "credential-autofill-hint", "autofill-email", "text", listOf("username"),
    eligible = false, explicitlyHidden = true,
)
private val dropboxCurrentPassword = ChromeFormField(null, "login_password", "password", listOf("current-password"))

/** Dropbox's separate password form allows a protected, explicit account choice. */
internal fun matchDropboxStudyConfirmedPassword(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != DROPBOX_HOST || formName != "" || fields.size != 2) return null
    val (emailHelper, password) = fields
    if (emailHelper != dropboxPasswordEmailHelper || !password.hasDropboxGeneratedId() ||
        password.copy(id = null, maxLength = null) != dropboxCurrentPassword ||
        (password.maxLength ?: Long.MAX_VALUE) < DROPBOX_STUDY_MAX_PASSWORD_LENGTH
    ) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(DROPBOX_ORIGIN, StudyFillPurpose.CONFIRM_PASSWORD),
        listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT),
        stagedIdentifierIndex = 0,
    )
}
