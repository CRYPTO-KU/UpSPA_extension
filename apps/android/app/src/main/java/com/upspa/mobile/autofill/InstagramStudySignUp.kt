package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val INSTAGRAM_ORIGIN = "https://www.instagram.com"
internal const val INSTAGRAM_SIGNUP_MAX_PASSWORD_LENGTH = 20
private const val INSTAGRAM_HOST = "www.instagram.com"

// Desktop site groups four standalone inputs and the language selector. Chrome reports
// these exact sets of React IDs. Do not mix individual fields across profiles.
private val instagramSignupProfiles = listOf(
    signupFields(email = "_r_8_", password = "_r_b_", fullName = "_r_11_", username = "_r_17_"),
    signupFields(email = "_r_9_", password = "_r_c_", fullName = "_r_12_", username = "_r_18_"),
    signupFields(email = "_r_8_", password = "_r_b_", fullName = "_r_12_", username = "_r_18_"),
)

private val signupRoles = listOf(Role.EMAIL, Role.PASSWORD_NEW, Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN)

private fun signupFields(email: String, password: String, fullName: String, username: String) = listOf(
    ChromeFormField(email, email, "text", listOf("off")),
    ChromeFormField(password, password, "password", listOf("off")),
    ChromeFormField(fullName, fullName, "text", listOf("off")),
    ChromeFormField(username, username, "search", listOf("off")),
    ChromeFormField("", "", "select-one", emptyList(), platformType = View.AUTOFILL_TYPE_LIST),
)

internal fun matchInstagramStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != INSTAGRAM_HOST || formName != "") return null
    if (fields.map { it.copy(maxLength = null) } !in instagramSignupProfiles) return null
    if ((fields[1].maxLength ?: Long.MAX_VALUE) < INSTAGRAM_SIGNUP_MAX_PASSWORD_LENGTH) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(INSTAGRAM_ORIGIN, StudyFillPurpose.SIGN_UP),
        signupRoles,
    )
}
