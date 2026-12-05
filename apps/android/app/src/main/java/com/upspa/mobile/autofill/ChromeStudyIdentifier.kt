package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val GOOGLE_ACCOUNT_HOST = "accounts.google.com"
internal const val GOOGLE_ACCOUNT_ORIGIN = "https://$GOOGLE_ACCOUNT_HOST"

private data class IdentifierForm(
    val origin: String,
    val name: String,
    val fields: List<Pair<ChromeFormField, Role>>,
)

private val identifierForms = mapOf(
    "account.proton.me" to IdentifierForm(
        PROTON_ACCOUNT_ORIGIN,
        "loginForm",
        listOf(ChromeFormField("username", "username", "text", listOf("username")) to Role.USERNAME),
    ),
    "account.box.com" to IdentifierForm(
        BOX_ORIGIN,
        "login-form",
        listOf(ChromeFormField("login-email", "login", "text", listOf("username")) to Role.USERNAME),
    ),
    "auth.services.adobe.com" to IdentifierForm(
        ADOBE_ORIGIN,
        "EmailForm",
        listOf(
            ChromeFormField("EmailPage-EmailField", "username", "email", listOf("email", "webauthn")) to Role.EMAIL,
            adobeHiddenPassword to Role.UNKNOWN,
        ),
    ),
    "app.asana.com" to IdentifierForm(
        "https://app.asana.com",
        "loginEmailForm",
        listOf(ChromeFormField("lui_0", "e", "email", listOf("username")) to Role.EMAIL),
    ),
    NETFLIX_HOST to IdentifierForm(
        NETFLIX_ORIGIN,
        "",
        listOf(
            ChromeFormField("_R_2lakqlakqlaklallaqlamlemim_", "userLoginId", "text", listOf("email")) to Role.USERNAME,
            // Android reports the initial password control as eligible even when the page blocks interaction.
            ChromeFormField("_R_2kqlalakqlaklallaqlamlemim_", "password", "password", listOf("password")) to Role.UNKNOWN,
        ),
    ),
    GOOGLE_ACCOUNT_HOST to IdentifierForm(
        GOOGLE_ACCOUNT_ORIGIN,
        "",
        listOf(
            ChromeFormField("identifierId", "identifier", "text", listOf("username", "webauthn")) to Role.USERNAME,
            ChromeFormField(
                "", "hiddenPassword", "password", emptyList(), eligible = false, explicitlyHidden = true,
            ) to Role.UNKNOWN,
            ChromeFormField(
                "ca", "ca", "text", listOf("off"), eligible = false, explicitlyHidden = true,
            ) to Role.UNKNOWN,
        ),
    ),
    "accounts.spotify.com" to IdentifierForm(
        SPOTIFY_ORIGIN,
        "",
        listOf(ChromeFormField("username", "username", "text", listOf("username")) to Role.EMAIL),
    ),
    "zoom.us" to IdentifierForm(
        ZOOM_ORIGIN,
        "",
        listOf(
            ChromeFormField("email", "account", "text", listOf("off"), maxLength = 128) to Role.EMAIL,
            ChromeFormField(
                "", "password", "password", listOf("off"), eligible = false, explicitlyHidden = true,
            ) to Role.UNKNOWN,
        ),
    ),
    "signin.ebay.com" to IdentifierForm(
        EBAY_ORIGIN,
        "signin-form",
        listOf(
            ChromeFormField("userid", "userid", "text", listOf("username", "webauthn"), maxLength = 64) to Role.USERNAME,
            ChromeFormField(
                "pass", "pass", "password", listOf("current-password"),
                maxLength = 64, eligible = false, explicitlyHidden = true,
            ) to Role.UNKNOWN,
        ),
    ),
    EPIC_GAMES_HOST to IdentifierForm(
        EPIC_GAMES_ORIGIN,
        "",
        listOf(
            ChromeFormField("email", "email", "email", listOf("username"), maxLength = 1000) to Role.EMAIL,
            ChromeFormField(
                "password", "password", "password", listOf("current-password"), maxLength = 1000,
                eligible = false, revealedAfterSnapshot = true,
            ) to Role.UNKNOWN,
        ),
    ),
    "wordpress.com" to IdentifierForm(
        "https://wordpress.com",
        "",
        listOf(
            ChromeFormField("usernameOrEmail", "usernameOrEmail", "text", listOf("username")) to Role.USERNAME,
            ChromeFormField(
                "password", "password", "password", listOf("current-password"),
                eligible = false, revealedAfterSnapshot = true,
            ) to Role.UNKNOWN,
        ),
    ),
)

/** Independently verified first steps that deliver an identifier without authorizing a later password fill. */
internal fun matchChromeStudyIdentifier(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    val form = identifierForms[host] ?: return null
    if (formName != form.name || fields != form.fields.map { it.first }) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(form.origin, StudyFillPurpose.IDENTIFIER_ONLY),
        form.fields.map { it.second },
    )
}
