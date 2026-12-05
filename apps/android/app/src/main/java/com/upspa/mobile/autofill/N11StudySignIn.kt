package com.upspa.mobile.autofill

import android.util.Patterns
import com.upspa.mobile.autofill.FieldClassifier.Role

private val emailInput = ChromeFormField("email", "email", "text", emptyList())
private val passwordInput = ChromeFormField("password", "password", "password", emptyList())
private val identifierStep = listOf(emailInput, passwordInput.copy(eligible = false, explicitlyHidden = true))
private val passwordStep = listOf(emailInput, passwordInput.copy(eligible = false, revealedAfterSnapshot = true))

internal fun matchN11StudySignIn(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    // Chrome groups the two inputs into an unnamed form. The email survives the local transition.
    if (host != N11_HOST || formName != "") return null
    return when (fields) {
        identifierStep -> VerifiedChromeStudyRecipe(
            StudyDestination(N11_ORIGIN, StudyFillPurpose.USERNAME_STEP),
            listOf(Role.EMAIL, Role.UNKNOWN),
            stagedIdentifierIndex = 0,
        )
        passwordStep -> VerifiedChromeStudyRecipe(
            StudyDestination(N11_ORIGIN, StudyFillPurpose.PASSWORD_STEP),
            listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT),
            stagedIdentifierIndex = 0,
            revealedFieldIndex = 1,
        )
        else -> null
    }
}

internal fun isN11StudySignInEmail(value: CharSequence): Boolean =
    value.length in 1..320 && Patterns.EMAIL_ADDRESS.matcher(value).matches()
