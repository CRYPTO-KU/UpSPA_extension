package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val ADOBE_HOST = "auth.services.adobe.com"
internal const val ADOBE_ORIGIN = "https://$ADOBE_HOST"

internal val adobeHiddenPassword = ChromeFormField(
    "", "passwd", "password", listOf("current-password"), eligible = false, explicitlyHidden = true,
)

private val signupFields = listOf(
    ChromeFormField("Signup-EmailField", "username", "email", listOf("email", "webauthn")),
    adobeHiddenPassword,
    ChromeFormField("Signup-PasswordField", "password", "password", listOf("new-password")),
)

internal fun matchAdobeStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != ADOBE_HOST || formName != "Form-SignupIntroduction" || fields != signupFields) return null

    return VerifiedChromeStudyRecipe(
        StudyDestination(ADOBE_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.EMAIL, Role.UNKNOWN, Role.PASSWORD_NEW),
    )
}
