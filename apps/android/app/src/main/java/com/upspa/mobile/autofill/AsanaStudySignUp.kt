package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val ASANA_HOST = "app.asana.com"
internal const val ASANA_ORIGIN = "https://$ASANA_HOST"

private val asanaSignupFields = listOf(
    ChromeFormField(
        "email_input", "email_input", "email", emptyList(),
        eligible = false, explicitlyHidden = true,
    ),
    ChromeFormField("name_input", "name", "text", emptyList()),
    ChromeFormField("password_input", "p", "password", emptyList(), maxLength = 72),
)

/** Chrome reports this registration form after Asana verifies the email. */
internal fun matchAsanaStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != ASANA_HOST || formName != "dialog_form" || fields != asanaSignupFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(ASANA_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW),
    )
}
