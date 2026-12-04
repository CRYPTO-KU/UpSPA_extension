package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

private const val REDDIT_WEB_HOST = "www.reddit.com"

// Chrome reports the two hidden verification inputs and the hidden CAPTCHA textarea in this form.
private val redditSignInFields = listOf(
    ChromeFormField("", "username", "text", listOf("username", "webauthn")),
    ChromeFormField("", "password", "password", listOf("current-password")),
    ChromeFormField("", "appOtp", "tel", listOf("one-time-code"), maxLength = 6, eligible = false, explicitlyHidden = true),
    ChromeFormField("", "backupOtp", "text", listOf("one-time-code"), eligible = false, explicitlyHidden = true),
    ChromeFormField(
        "g-recaptcha-response-100000", "g-recaptcha-response", "textarea", emptyList(),
        eligible = false, explicitlyHidden = true,
    ),
)

internal fun matchRedditStudySignIn(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != REDDIT_WEB_HOST || formName != "" || fields != redditSignInFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(REDDIT_ORIGIN, StudyFillPurpose.SIGN_IN),
        listOf(Role.USERNAME, Role.PASSWORD_CURRENT, Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN),
    )
}
