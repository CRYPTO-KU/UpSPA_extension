package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val WORDPRESS_HOST = "wordpress.com"
internal const val WORDPRESS_ORIGIN = "https://$WORDPRESS_HOST"

internal val wordPressIdentifier =
    ChromeFormField("usernameOrEmail", "usernameOrEmail", "text", listOf("username"))
internal val wordPressCurrentPassword =
    ChromeFormField("password", "password", "password", listOf("current-password"))

private val confirmationFields = mapOf(
    ASANA_HOST to listOf(
        ChromeFormField(
            "", "e", "text", listOf("username"),
            eligible = false, explicitlyHidden = true,
        ),
        ChromeFormField("lui_4", "p", "password", listOf("current-password")),
    ),
    EPIC_GAMES_HOST to listOf(
        // Chrome keeps reporting the email node after Epic switches to its password screen.
        ChromeFormField("email", "email", "email", listOf("username"), maxLength = 1000),
        ChromeFormField("password", "password", "password", listOf("current-password"), maxLength = 1000),
    ),
    WORDPRESS_HOST to listOf(
        wordPressIdentifier.copy(eligible = false, explicitlyHidden = true),
        wordPressCurrentPassword,
    ),
    "zoom.us" to listOf(
        ChromeFormField("", "account", "text", listOf("off"), eligible = false, explicitlyHidden = true),
        ChromeFormField("password", "password", "password", listOf("off"), maxLength = 99),
    ),
)

/** Only the password is fillable. The caller checks that Android withheld the account value. */
internal fun matchChromeStudyConfirmedPassword(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (formName != "" || fields != confirmationFields[host]) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination("https://$host", StudyFillPurpose.CONFIRM_PASSWORD),
        listOf(Role.UNKNOWN, Role.PASSWORD_CURRENT),
        stagedIdentifierIndex = 0,
    )
}
