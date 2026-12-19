package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import uniffi.upspa_mobile_ffi.NormalizedPasswordPolicy

internal const val APPLE_SIGNUP_FORM_HOST = "account.apple.com"
internal const val APPLE_SIGNUP_FIELD_HOST = "appleid.apple.com"
private const val APPLE_SIGNUP_MAX_PASSWORD_LENGTH = 20

internal val appleStudySignupPolicy
    get() = NormalizedPasswordPolicy(
        minLen = 8u,
        maxLen = APPLE_SIGNUP_MAX_PASSWORD_LENGTH.toUInt(),
        requireUpper = true,
        requireLower = true,
        requireDigit = true,
        requireSymbol = false,
        allowedSymbols = "!@#\$%^&*",
        forbidWhitespace = true,
        forbiddenSubstrings = emptyList(),
    )

private val appleTextId = Regex("form-textbox-[0-9]{13}-[0-9]{1,2}")
private val appleSelectId = Regex("form-dropdown-[0-9]{13}-[0-9]{1,2}")
private val birthDateField = ChromeFormField(
    null, null, "select-one", emptyList(), platformType = View.AUTOFILL_TYPE_LIST,
)

private val appleSignupFields = listOf(
    ChromeFormField(null, "firstName", "text", emptyList()) to Role.UNKNOWN,
    ChromeFormField(null, "lastName", "text", emptyList()) to Role.UNKNOWN,
    birthDateField.copy(name = "countrySelect") to Role.UNKNOWN,
    birthDateField to Role.UNKNOWN,
    birthDateField to Role.UNKNOWN,
    birthDateField to Role.UNKNOWN,
    ChromeFormField(null, "appleId", "email", emptyList()) to Role.UNKNOWN,
    ChromeFormField(null, "password", "password", listOf("new-password")) to Role.PASSWORD_NEW,
    ChromeFormField(null, "confirmPassword", "password", emptyList()) to Role.PASSWORD_NEW,
    birthDateField.copy(name = "phoneCode") to Role.UNKNOWN,
    ChromeFormField(null, "phoneNumber", "tel", listOf("tel")) to Role.UNKNOWN,
    ChromeFormField(null, "captcha", "text", emptyList()) to Role.UNKNOWN,
)

/** Chrome reports an unnamed form at Apple Account with all twelve direct fields at Apple ID. */
internal fun matchAppleStudySignUp(
    host: String,
    formName: String?,
    fieldHosts: List<String?>,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != APPLE_SIGNUP_FORM_HOST || formName != "" ||
        fields.size != appleSignupFields.size || fieldHosts.size != fields.size ||
        fieldHosts.any { it != APPLE_SIGNUP_FIELD_HOST }
    ) return null
    if (fields.map { it.id }.toSet().size != fields.size) return null

    for ((index, field) in fields.withIndex()) {
        val (expected, role) = appleSignupFields[index]
        val id = field.id ?: return null
        val idPattern = if (expected.platformType == View.AUTOFILL_TYPE_LIST) appleSelectId else appleTextId
        if (!idPattern.matches(id)) return null
        // Chrome uses the generated DOM ID as the native name for the three unnamed date dropdowns.
        if (expected.name == null && field.name != id) return null
        val capacity = field.maxLength
        if (role == Role.PASSWORD_NEW && (capacity ?: Long.MAX_VALUE) < APPLE_SIGNUP_MAX_PASSWORD_LENGTH) {
            return null
        }
        val normalized = field.copy(
            id = null,
            name = if (expected.name == null) null else field.name,
            maxLength = if (role == Role.PASSWORD_NEW) null else capacity,
        )
        if (normalized != expected) return null
    }
    return VerifiedChromeStudyRecipe(
        StudyDestination(APPLE_ACCOUNT_ORIGIN, StudyFillPurpose.SIGN_UP),
        appleSignupFields.map { it.second },
    )
}
