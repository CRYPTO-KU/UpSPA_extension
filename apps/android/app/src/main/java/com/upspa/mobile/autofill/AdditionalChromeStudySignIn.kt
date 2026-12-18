package com.upspa.mobile.autofill

internal const val APPLE_ACCOUNT_ORIGIN = "https://account.apple.com"

private data class SignInRecipe(
    val origin: String,
    val formName: String,
    val fields: List<ChromeFormField>,
    val minimumPasswordCapacity: Long,
    val identifierRole: FieldClassifier.Role = FieldClassifier.Role.EMAIL,
    /** Further exact layouts measured for the same form, such as after a site adds autocomplete hints. */
    val alternateFields: List<List<ChromeFormField>> = emptyList(),
)

private val signInRecipes = mapOf(
    // Apple's Developer Account entry opens this same-host Apple Account sign-in form.
    "idmsa.apple.com" to SignInRecipe(
        origin = APPLE_ACCOUNT_ORIGIN,
        formName = "",
        fields = listOf(
            ChromeFormField("account_name_text_field", "account_name_text_field", "text", listOf("username", "webauthn")),
            ChromeFormField("password_text_field", "password_text_field", "password", listOf("current-password")),
        ),
        minimumPasswordCapacity = 20,
        identifierRole = FieldClassifier.Role.USERNAME,
    ),
    // https://stackoverflow.com/users/login uses a form id and a current-password hint.
    "stackoverflow.com" to SignInRecipe(
        origin = "https://stackoverflow.com",
        formName = "login-form",
        fields = listOf(
            ChromeFormField("email", "email", "email", emptyList()),
            ChromeFormField("password", "password", "password", listOf("current-password")),
        ),
        minimumPasswordCapacity = 20,
    ),
    // https://biletinial.com/tr-tr/WebLogin identifies the fields by exact names and types.
    // Chrome emits an empty id attribute when this email input has no DOM id.
    "biletinial.com" to SignInRecipe(
        origin = "https://biletinial.com",
        formName = "frmLogin",
        fields = listOf(
            ChromeFormField("", "UserName", "email", emptyList()),
            ChromeFormField("inpPassword", "inpPassword", "password", emptyList()),
        ),
        minimumPasswordCapacity = 24,
    ),
    // Chrome exposes the Quora /login form with an explicitly empty name.
    "www.quora.com" to SignInRecipe(
        origin = "https://www.quora.com",
        formName = "",
        fields = listOf(
            ChromeFormField("email", "email", "email", listOf("username")),
            ChromeFormField("password", "password", "password", listOf("current-password")),
        ),
        minimumPasswordCapacity = 20,
    ),
    "accounts.spotify.com" to SignInRecipe(
        origin = SPOTIFY_ORIGIN,
        formName = "",
        fields = listOf(
            ChromeFormField("username", "username", "text", listOf("username")),
            ChromeFormField("password", "password", "password", listOf("current-password")),
        ),
        minimumPasswordCapacity = 20,
    ),
    // Chrome groups Instagram's two standalone login controls into one unnamed form.
    "www.instagram.com" to SignInRecipe(
        origin = INSTAGRAM_ORIGIN,
        formName = "",
        fields = listOf(
            ChromeFormField("", "username", "text", listOf("on")),
            ChromeFormField("", "password", "password", listOf("on")),
        ),
        minimumPasswordCapacity = 20,
        identifierRole = FieldClassifier.Role.USERNAME,
    ),
    FACEBOOK_WEB_HOST to SignInRecipe(
        origin = FACEBOOK_ORIGIN,
        formName = "login_form",
        fields = listOf(
            ChromeFormField("_R_1h6kqtmappb6amH1_", "email", "text", listOf("username", "webauthn")),
            ChromeFormField("_R_1hmkqtmappb6amH1_", "pass", "password", emptyList()),
        ),
        minimumPasswordCapacity = FACEBOOK_SIGNUP_MAX_PASSWORD_LENGTH.toLong(),
        identifierRole = FieldClassifier.Role.USERNAME,
        // Measured on Chrome 159 (Android 17) on 2026-12-18: the password now carries current-password.
        alternateFields = listOf(
            listOf(
                ChromeFormField("_R_1h6kqtmappb6amH1_", "email", "text", listOf("username", "webauthn")),
                ChromeFormField("_R_1hmkqtmappb6amH1_", "pass", "password", listOf("current-password")),
            ),
        ),
    ),
)

/** Matches only complete candidate sign-in forms. Browser and request checks remain in the caller. */
internal fun matchAdditionalChromeStudySignIn(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    val recipe = signInRecipes[host] ?: return null
    val measured = fields.map { it.copy(maxLength = null) }
    if (formName != recipe.formName || (measured != recipe.fields && measured !in recipe.alternateFields)) return null
    val password = fields[1]
    if ((password.maxLength ?: Long.MAX_VALUE) < recipe.minimumPasswordCapacity) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(recipe.origin, StudyFillPurpose.SIGN_IN),
        listOf(recipe.identifierRole, FieldClassifier.Role.PASSWORD_CURRENT),
    )
}
