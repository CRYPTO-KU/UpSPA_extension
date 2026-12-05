package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

private const val DROPBOX_HOST = "www.dropbox.com"
internal const val DROPBOX_ORIGIN = "https://$DROPBOX_HOST"

private val dropboxIdSuffix = Regex("[0-9]{1,22}")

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
        val name = field.name ?: return null
        val id = field.id ?: return null
        if (!id.startsWith(name) || !dropboxIdSuffix.matches(id.removePrefix(name))) return null
        field.copy(id = null)
    }
    if (normalized != dropboxSignUpFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(DROPBOX_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.EMAIL, Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW),
    )
}
