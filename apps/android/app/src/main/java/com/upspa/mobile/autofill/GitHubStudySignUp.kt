package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role
import uniffi.upspa_mobile_ffi.NormalizedPasswordPolicy

internal val githubStudySignupPolicy: NormalizedPasswordPolicy
    get() = NormalizedPasswordPolicy(
        minLen = 15u,
        maxLen = 20u,
        // The maintained encoder uses enabled character classes as its generation alphabet.
        requireUpper = true,
        requireLower = true,
        requireDigit = true,
        requireSymbol = false,
        allowedSymbols = "!@#\$%^&*",
        forbidWhitespace = true,
        forbiddenSubstrings = emptyList(),
    )

private val githubSignupFields = listOf(
    ChromeFormField("email", "user[email]", "email", listOf("off")),
    ChromeFormField("password", "user[password]", "password", listOf("off")),
    ChromeFormField("login", "user[login]", "text", listOf("off")),
    ChromeFormField("country-dropdown-panel-filter", "filter", "search", listOf("off"),
        eligible = false, explicitlyHidden = true),
    ChromeFormField("", "octocaptcha-token", "text", emptyList(), eligible = false, explicitlyHidden = true),
    ChromeFormField("", null, "text", emptyList(), eligible = false, explicitlyHidden = true),
)

internal fun matchGitHubStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != GITHUB_HOST || formName != "" || fields.size != githubSignupFields.size) return null
    val last = fields.last()
    if (last.name?.matches(githubHiddenName) != true ||
        fields.dropLast(1) + last.copy(name = null) != githubSignupFields
    ) return null
    return VerifiedChromeStudyRecipe(
        StudyDestination(GITHUB_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.EMAIL, Role.PASSWORD_NEW, Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN, Role.UNKNOWN),
    )
}
