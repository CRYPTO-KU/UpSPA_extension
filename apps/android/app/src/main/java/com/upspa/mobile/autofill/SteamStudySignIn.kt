package com.upspa.mobile.autofill

internal const val STEAM_HOST = "store.steampowered.com"
internal const val STEAM_ORIGIN = "https://$STEAM_HOST"

// Exact IDs from Valve's /login/ page. Chromium uses each DOM id as the field name when name is absent.
private fun steamSignInFields(account: String, password: String) = listOf(
    ChromeFormField(account, account, "text", emptyList()),
    ChromeFormField(password, password, "password", emptyList()),
)

private val steamSignInForms = listOf(
    steamSignInFields("«R6mp3dbaa»", "«R6mp3dbaaH1»"),
    steamSignInFields("_R_qr4dlbaa_", "_R_qr4dlbaaH1_"),
)

/** Matches the Steam Store password form after the caller verifies Chrome and its request. */
internal fun matchSteamStudySignIn(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != STEAM_HOST || formName != "" || fields !in steamSignInForms) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(STEAM_ORIGIN, StudyFillPurpose.SIGN_IN),
        listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.PASSWORD_CURRENT),
    )
}
