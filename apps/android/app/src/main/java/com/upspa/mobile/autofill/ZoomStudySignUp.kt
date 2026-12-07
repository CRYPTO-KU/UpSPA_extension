package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

private const val ZOOM_SIGNUP_HOST = "zoom.us"
private const val ZOOM_SIGNUP_FORM = "password-form"

// Chromium groups the nested password control with the outer Zoom activation form.
// The email helper is a script-focusable, 1px input, so Chrome can report its HTML
// visibility as invisible while leaving the Android node visible.
private val zoomSignupFields = listOf(
    ChromeFormField("firstName", "firstName", "text", listOf("off"), maxLength = 64),
    ChromeFormField("lastName", "lastName", "text", listOf("off"), maxLength = 63),
    ChromeFormField("", "username", "text", listOf("username"), eligible = false, revealedAfterSnapshot = true),
    ChromeFormField("", "password", "password", listOf("new-password"), maxLength = 99),
)

/** Matches the full post-verification form described by Zoom and Chromium's published source. */
internal fun matchZoomStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != ZOOM_SIGNUP_HOST || formName != ZOOM_SIGNUP_FORM || fields != zoomSignupFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(ZOOM_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW),
        requiredFocusedFieldIndex = 3,
        signupIdentifierIndex = 2,
    )
}
