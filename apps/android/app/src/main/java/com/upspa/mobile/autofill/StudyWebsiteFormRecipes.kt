package com.upspa.mobile.autofill

import android.view.View

internal data class ChromeFormField(
    val id: String?,
    val name: String?,
    val type: String?,
    val hints: List<String>,
    val maxLength: Long? = null,
    val platformType: Int = View.AUTOFILL_TYPE_TEXT,
    val eligible: Boolean = true,
    val explicitlyHidden: Boolean = false,
    /** Chrome made the field focusable after recording its initial visibility. */
    val revealedAfterSnapshot: Boolean = false,
)

/** A structural recipe match. The caller establishes the browser and destination identity. */
internal data class VerifiedChromeStudyRecipe(
    val destination: StudyDestination,
    /** One role per input, in the order supplied by the caller. */
    val fieldRoles: List<FieldClassifier.Role>,
    /** Identifier field whose framework value the password step must check. */
    val stagedIdentifierIndex: Int? = null,
    /** Index of the one initially hidden field that the verified second step can reveal. */
    val revealedFieldIndex: Int? = null,
    /** Index of the field that must have focus before the form can receive credentials. */
    val requiredFocusedFieldIndex: Int? = null,
    /** Signup helper whose value, if reported, identifies the verified signup account. */
    val signupIdentifierIndex: Int? = null,
    /**
     * A confirmation step whose form has no identifier node at all. The participant explicitly
     * chooses the saved account in the protected sheet, as on forms where Android withholds it.
     */
    val passwordOnlyConfirmation: Boolean = false,
)

private data class ChromeStudyFormRecipe(
    val name: String,
    val purpose: StudyFillPurpose,
    val fields: List<Pair<ChromeFormField, FieldClassifier.Role>>,
)

private const val OVERLEAF_HOST = "www.overleaf.com"
internal const val OVERLEAF_ORIGIN = "https://www.overleaf.com"
internal const val OVERLEAF_MAX_PASSWORD_LENGTH = 20

// Verified against the public Overleaf /login and /register HTML. Chrome exposes the form
// name and input id/name/type in HtmlInfo, and the autocomplete tokens as Autofill hints.
private val overleafEmail = ChromeFormField("email", "email", "email", listOf("username"))
private val overleafForms = listOf(
    ChromeStudyFormRecipe(
        name = "loginForm",
        purpose = StudyFillPurpose.SIGN_IN,
        fields = listOf(
            overleafEmail to FieldClassifier.Role.EMAIL,
            ChromeFormField("password", "password", "password", listOf("current-password")) to
                FieldClassifier.Role.PASSWORD_CURRENT,
        ),
    ),
    ChromeStudyFormRecipe(
        name = "registerForm",
        purpose = StudyFillPurpose.SIGN_UP,
        fields = listOf(
            overleafEmail to FieldClassifier.Role.EMAIL,
            ChromeFormField("password", "password", "password", listOf("new-password")) to
                FieldClassifier.Role.PASSWORD_NEW,
        ),
    ),
)

/** Matches the complete ordered list of text inputs from one eligible Chrome form node. */
internal fun matchChromeStudyForm(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != OVERLEAF_HOST) {
        return matchAdditionalChromeStudySignIn(host, formName, fields)
            ?: matchChromeStudyIdentifier(host, formName, fields)
            ?: matchChromeStudyConfirmedPassword(host, formName, fields)
            ?: matchProtonStudyConfirmedPassword(host, formName, fields)
            ?: matchAmazonStudyIdentifier(host, formName, fields)
            ?: matchAmazonStudySignIn(host, formName, fields)
            ?: matchAdobeStudySignIn(host, formName, fields)
            ?: matchAdobeStudySignUp(host, formName, fields)
            ?: matchAmazonStudySignUp(host, formName, fields)
            ?: matchAirbnbStudySignUp(host, formName, fields)
            ?: matchAirbnbStudyConfirmedPassword(host, formName, fields)
            ?: matchAsanaStudySignUp(host, formName, fields)
            ?: matchStackOverflowStudySignUp(host, formName, fields)
            ?: matchBiletinialStudySignUp(host, formName, fields)
            ?: matchBoxStudySignIn(host, formName, fields)
            ?: matchBoxStudySignUp(host, formName, fields)
            ?: matchDiscordStudyWebForm(host, formName, fields)
            ?: matchDrStudyForm(host, formName, fields)
            ?: matchDropboxStudyIdentifier(host, formName, fields)
            ?: matchDropboxStudyConfirmedPassword(host, formName, fields)
            ?: matchDropboxStudySignUp(host, formName, fields)
            ?: matchEbayStudySignIn(host, formName, fields)
            ?: matchEbayStudySignUp(host, formName, fields)
            ?: matchEpicGamesStudySignUp(host, formName, fields)
            ?: matchFacebookStudySignUp(host, formName, fields)
            ?: matchGitHubStudySignIn(host, formName, fields)
            ?: matchGitHubStudySignUp(host, formName, fields)
            ?: matchGoogleStudySignUp(host, formName, fields)
            ?: matchInstagramStudySignUp(host, formName, fields)
            ?: matchLinkedInStudySignIn(host, formName, fields)
            ?: matchLinkedInStudySignUp(host, formName, fields)
            ?: matchN11StudySignIn(host, formName, fields)
            ?: matchN11StudySignUp(host, formName, fields)
            ?: matchNetflixStudySignUp(host, formName, fields)
            ?: matchQuoraStudySignUp(host, formName, fields)
            ?: matchRedditStudySignIn(host, formName, fields)
            ?: matchRedditStudySignUp(host, formName, fields)
            ?: matchSpotifyStudySignUp(host, formName, fields)
            ?: matchSteamStudySignIn(host, formName, fields)
            ?: matchSteamStudySignup(host, formName, fields)
            ?: matchZoomStudySignUp(host, formName, fields)
    }
    val recipe = overleafForms.singleOrNull { it.name == formName } ?: return null
    if (fields.map { it.copy(maxLength = null) } != recipe.fields.map { it.first }) return null
    val shortPasswordField = fields.any { field ->
        field.type == "password" && (field.maxLength ?: Long.MAX_VALUE) < OVERLEAF_MAX_PASSWORD_LENGTH
    }
    if (shortPasswordField) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(OVERLEAF_ORIGIN, recipe.purpose),
        recipe.fields.map { it.second },
    )
}
