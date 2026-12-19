package com.upspa.mobile.autofill

import android.view.View
import uniffi.upspa_mobile_ffi.NormalizedPasswordPolicy

internal const val BILETINIAL_ORIGIN = "https://biletinial.com"
private const val MAX_GENERATED_PASSWORD_LENGTH = 20u

internal val biletinialStudySignupPolicy: NormalizedPasswordPolicy
    get() = NormalizedPasswordPolicy(
        minLen = 16u,
        maxLen = MAX_GENERATED_PASSWORD_LENGTH,
        requireUpper = true,
        requireLower = true,
        requireDigit = false,
        requireSymbol = false,
        allowedSymbols = "!@#\$%^&*",
        forbidWhitespace = true,
        forbiddenSubstrings = emptyList(),
    )

private val birthDate = ChromeFormField("BirthDate", "BirthDate", "text", emptyList())

// The public frmRegister form at https://biletinial.com/tr-tr/WebLogin/Register?lang=tr.
// Profile controls are part of the signature and are never assigned credential roles.
private val biletinialSignUpFields = listOf(
    ChromeFormField("", "Email", "email", listOf("off")) to FieldClassifier.Role.EMAIL,
    ChromeFormField("", "FirstName", "text", emptyList()) to FieldClassifier.Role.UNKNOWN,
    ChromeFormField("", "LastName", "text", emptyList()) to FieldClassifier.Role.UNKNOWN,
    ChromeFormField("phone", "GsmNumber", "tel", listOf("off")) to FieldClassifier.Role.UNKNOWN,
    birthDate to FieldClassifier.Role.UNKNOWN,
    ChromeFormField("CityId", "CityId", "select-one", emptyList(), platformType = View.AUTOFILL_TYPE_LIST) to
        FieldClassifier.Role.UNKNOWN,
    ChromeFormField("Gender", "Gender", "select-one", emptyList(), platformType = View.AUTOFILL_TYPE_LIST) to
        FieldClassifier.Role.UNKNOWN,
    ChromeFormField("new_password_input", "Password", "password", emptyList()) to
        FieldClassifier.Role.PASSWORD_NEW,
    ChromeFormField("new_password_confirm", "PasswordApprove", "password", emptyList()) to
        FieldClassifier.Role.PASSWORD_NEW,
)

/** Matches the signup structure after the caller verifies Chrome, origin evidence, and scope. */
internal fun matchBiletinialStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != "biletinial.com" || formName != "frmRegister" || fields.size != biletinialSignUpFields.size) {
        return null
    }
    for ((index, field) in fields.withIndex()) {
        val (expected, role) = biletinialSignUpFields[index]
        // The datepicker's readonly field may still be focusable. It must remain present in either case.
        val readonlyDatepicker = expected == birthDate
        val identity = field.copy(
            maxLength = null,
            eligible = field.eligible || readonlyDatepicker,
            explicitlyHidden = field.explicitlyHidden && !readonlyDatepicker,
        )
        if (identity != expected) return null
        if (role == FieldClassifier.Role.PASSWORD_NEW &&
            (field.maxLength ?: Long.MAX_VALUE) < MAX_GENERATED_PASSWORD_LENGTH.toLong()
        ) return null
    }
    return VerifiedChromeStudyRecipe(
        StudyDestination(BILETINIAL_ORIGIN, StudyFillPurpose.SIGN_UP),
        biletinialSignUpFields.map { it.second },
    )
}
