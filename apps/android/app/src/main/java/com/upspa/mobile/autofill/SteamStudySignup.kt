package com.upspa.mobile.autofill

import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role

private const val STEAM_SIGNUP_ACCOUNT_NAME_MAX_LENGTH = 64
private val steamAccountName = Regex("[A-Za-z0-9_]{3,$STEAM_SIGNUP_ACCOUNT_NAME_MAX_LENGTH}")

internal fun isSteamStudySignupAccountName(accountName: String): Boolean = steamAccountName.matches(accountName)

private val steamSignupFields = listOf(
    ChromeFormField(
        "accountname", "accountname", "text", emptyList(), maxLength = STEAM_SIGNUP_ACCOUNT_NAME_MAX_LENGTH.toLong(),
    ),
    ChromeFormField(
        "choose_accountname", "choose_accountname", "select-one", emptyList(),
        platformType = View.AUTOFILL_TYPE_LIST, eligible = false, explicitlyHidden = true,
    ),
    ChromeFormField("password", "password", "password", listOf("off"), maxLength = 64),
    ChromeFormField("reenter_password", "reenter_password", "password", listOf("off"), maxLength = 64),
)

/** Matches the Steam Store's account-name and password form after Chrome and origin verification. */
internal fun matchSteamStudySignup(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != STEAM_HOST || formName != "create_account" || fields != steamSignupFields) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(STEAM_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW, Role.PASSWORD_NEW),
    )
}
