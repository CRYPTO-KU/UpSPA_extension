package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

private data class IdentifierForm(
    val origin: String,
    val name: String,
    val fields: List<Pair<ChromeFormField, Role>>,
)

private val identifierForms = mapOf(
    "account.proton.me" to IdentifierForm(
        PROTON_ACCOUNT_ORIGIN,
        "loginForm",
        listOf(ChromeFormField("username", "username", "text", listOf("username")) to Role.USERNAME),
    ),
    "account.box.com" to IdentifierForm(
        BOX_ORIGIN,
        "login-form",
        listOf(ChromeFormField("login-email", "login", "text", listOf("username")) to Role.USERNAME),
    ),
    "auth.services.adobe.com" to IdentifierForm(
        ADOBE_ORIGIN,
        "EmailForm",
        listOf(
            ChromeFormField("EmailPage-EmailField", "username", "email", listOf("email", "webauthn")) to Role.EMAIL,
            adobeHiddenPassword to Role.UNKNOWN,
        ),
    ),
)

/** Independently verified first steps that deliver an identifier without authorizing a later password fill. */
internal fun matchChromeStudyIdentifier(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    val form = identifierForms[host] ?: return null
    if (formName != form.name || fields != form.fields.map { it.first }) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(form.origin, StudyFillPurpose.IDENTIFIER_ONLY),
        form.fields.map { it.second },
    )
}
