package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role

private const val AMAZON_HOST = "www.amazon.com"
internal const val AMAZON_ORIGIN = "https://$AMAZON_HOST"
internal const val AMAZON_SIGNUP_EMAIL_MAX_LENGTH = 64
internal const val AMAZON_SIGN_IN_EMAIL_MAX_LENGTH = 128

private val amazonSignupName = ChromeFormField(
    "ap_customer_name", "customerName", "text", listOf("name"), maxLength = 50,
)
private val amazonSignupPassword = ChromeFormField(
    "ap_password", "password", "password", listOf("new-password"), maxLength = 1024,
)
private val amazonSignupFields = listOf(
    amazonSignupName,
    ChromeFormField("ap_email", "email", "email", listOf("email"), maxLength = AMAZON_SIGNUP_EMAIL_MAX_LENGTH.toLong()),
    amazonSignupPassword,
)
// Retail signup carries the email from the previous page outside Chrome's Autofill form.
private val amazonRetailSignupFields = listOf(amazonSignupName, amazonSignupPassword)

private val amazonIdentifierForms = listOf(
    listOf(
        ChromeFormField(
            "claim-input-dropdown-select-element", "claim-input-dropdown-select-element", "select-one", listOf("off"),
            platformType = View.AUTOFILL_TYPE_LIST, eligible = false, explicitlyHidden = true,
        ),
        ChromeFormField("ap_email_login", "email", "text", listOf("webauthn")),
        ChromeFormField(
            "auth-credential-autofill-hint", "password", "password", emptyList(),
            maxLength = 1024, eligible = false, explicitlyHidden = true,
        ),
    ),
    listOf(
        ChromeFormField(
            "auth-country-picker", "countryCode", "select-one", listOf("off"),
            platformType = View.AUTOFILL_TYPE_LIST, eligible = false, explicitlyHidden = true,
        ),
        ChromeFormField("ap_email_login", "email", "email", listOf("webauthn"), maxLength = 128),
        ChromeFormField(
            "ap-credential-autofill-hint", "password", "password", listOf("current-password"),
            maxLength = 1024, eligible = false, explicitlyHidden = true,
        ),
    ),
)

private val amazonMusicDesktopIdentifierFields = listOf(
    ChromeFormField("ap_email", "email", "email", listOf("webauthn"), maxLength = 128),
    ChromeFormField(
        "ap-credential-autofill-hint", "password", "password", emptyList(),
        maxLength = 1024, eligible = false, explicitlyHidden = true,
    ),
)

// Amazon's KDP sign-in form declares these two controls. An offer requires the password
// to have focus and both controls to be eligible in the same signed Chrome request.
private val amazonPairedSignInFields = listOf(
    ChromeFormField(
        "ap_email_login", "email", "email", emptyList(), maxLength = AMAZON_SIGN_IN_EMAIL_MAX_LENGTH.toLong(),
    ),
    ChromeFormField("ap_password", "password", "password", emptyList(), maxLength = 1024),
)

internal fun matchAmazonStudySignIn(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != AMAZON_HOST || formName != "signIn" || fields != amazonPairedSignInFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(AMAZON_ORIGIN, StudyFillPurpose.SIGN_IN, emailOnly = true),
        listOf(Role.EMAIL, Role.PASSWORD_CURRENT),
        requiredFocusedFieldIndex = 1,
    )
}

internal fun matchAmazonStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != AMAZON_HOST || formName != "register") return null
    val roles = when (fields) {
        amazonSignupFields -> listOf(Role.UNKNOWN, Role.EMAIL, Role.PASSWORD_NEW)
        amazonRetailSignupFields -> listOf(Role.UNKNOWN, Role.PASSWORD_NEW)
        else -> return null
    }
    return VerifiedChromeStudyRecipe(
        StudyDestination(AMAZON_ORIGIN, StudyFillPurpose.SIGN_UP),
        roles,
    )
}

internal fun matchAmazonStudyIdentifier(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != AMAZON_HOST || formName != "signIn") return null
    val roles = when (fields) {
        amazonMusicDesktopIdentifierFields -> listOf(Role.EMAIL, Role.UNKNOWN)
        in amazonIdentifierForms -> listOf(Role.UNKNOWN, Role.EMAIL, Role.UNKNOWN)
        else -> return null
    }

    return VerifiedChromeStudyRecipe(
        StudyDestination(AMAZON_ORIGIN, StudyFillPurpose.IDENTIFIER_ONLY),
        roles,
    )
}
