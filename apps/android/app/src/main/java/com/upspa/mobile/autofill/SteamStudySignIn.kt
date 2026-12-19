package com.upspa.mobile.autofill

internal const val STEAM_HOST = "store.steampowered.com"
internal const val STEAM_ORIGIN = "https://$STEAM_HOST"

// Exact IDs from Valve's /login/ page. Chromium uses each DOM id as the field name when name is absent.
private val steamSignInFields = listOf(
    ChromeFormField("«R6mp3dbaa»", "«R6mp3dbaa»", "text", emptyList()),
    ChromeFormField("«R6mp3dbaaH1»", "«R6mp3dbaaH1»", "password", emptyList()),
)

/** Matches the Steam Store password form after the caller verifies Chrome and its request. */
internal fun matchSteamStudySignIn(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != STEAM_HOST || formName != "" || fields != steamSignInFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(STEAM_ORIGIN, StudyFillPurpose.SIGN_IN),
        listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.PASSWORD_CURRENT),
    )
}
