package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

private val boxSignInFields = listOf(
    ChromeFormField("", "login", "text", emptyList()),
    ChromeFormField("", "password", "password", emptyList()),
    ChromeFormField("", "_pw_sql", "text", emptyList(), eligible = false, explicitlyHidden = true),
)

internal fun matchBoxStudySignIn(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != BOX_HOST || formName != "login-form") return null
    if (fields.map { it.copy(maxLength = null) } != boxSignInFields) return null
    val passwordCapacity = fields[1].maxLength ?: Long.MAX_VALUE
    if (passwordCapacity < BOX_SIGNUP_MAX_PASSWORD_LENGTH.toLong()) return null

    return VerifiedChromeStudyRecipe(
        StudyDestination(BOX_ORIGIN, StudyFillPurpose.SIGN_IN),
        listOf(Role.USERNAME, Role.PASSWORD_CURRENT, Role.UNKNOWN),
    )
}
