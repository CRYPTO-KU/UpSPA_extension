package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

private const val REDDIT_SIGNUP_HOST = "www.reddit.com"
private val redditSignupUsername = Regex("[A-Za-z0-9_-]{3,20}")

internal fun isRedditStudySignupUsername(value: String): Boolean = redditSignupUsername.matches(value)

private fun hiddenRedditVerificationField(id: String) = ChromeFormField(
    id, "g-recaptcha-response", "textarea", emptyList(), eligible = false, explicitlyHidden = true,
)

// After email verification, Chrome leaves the earlier steps and CAPTCHA helpers in this form.
private val redditSignUpFields = listOf(
    ChromeFormField("", "email", "email", listOf("email"), eligible = false, explicitlyHidden = true),
    ChromeFormField(
        "", "code", "text", listOf("one-time-code"), maxLength = 6, eligible = false, explicitlyHidden = true,
    ),
    hiddenRedditVerificationField("g-recaptcha-response-1"),
    ChromeFormField("", "username", "text", listOf("username"), maxLength = 20),
    ChromeFormField("", "password", "password", listOf("new-password")),
    hiddenRedditVerificationField("g-recaptcha-response"),
    hiddenRedditVerificationField("g-recaptcha-response-100000"),
)

internal fun matchRedditStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != REDDIT_SIGNUP_HOST || formName != "" || fields != redditSignUpFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(REDDIT_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(
            Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN, Role.USERNAME, Role.PASSWORD_NEW, Role.UNKNOWN, Role.UNKNOWN,
        ),
    )
}
