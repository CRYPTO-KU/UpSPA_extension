package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val EPIC_GAMES_HOST = "www.epicgames.com"
internal const val EPIC_GAMES_ORIGIN = "https://$EPIC_GAMES_HOST"

// Chrome reports this form after the age check and the Continue with email action.
// The name and display-name fields identify the form and remain under participant control.
private val epicGamesSignUpFields = listOf(
    ChromeFormField("email", "email", "email", listOf("email"), maxLength = 1000),
    ChromeFormField("name", "name", "text", listOf("given-name"), maxLength = 1000),
    ChromeFormField("lastName", "lastName", "text", listOf("family-name"), maxLength = 1000),
    ChromeFormField("password", "password", "password", listOf("new-password"), maxLength = 1000),
    ChromeFormField("displayName", "displayName", "text", listOf("nickname"), maxLength = 16),
)

internal fun matchEpicGamesStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != EPIC_GAMES_HOST || formName != "" || fields != epicGamesSignUpFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(EPIC_GAMES_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.EMAIL, Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW, Role.UNKNOWN),
    )
}
