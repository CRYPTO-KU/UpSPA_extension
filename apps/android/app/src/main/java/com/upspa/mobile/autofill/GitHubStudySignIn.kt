package com.upspa.mobile.autofill

internal const val GITHUB_ORIGIN = "https://github.com"
internal const val GITHUB_HOST = "github.com"

// https://github.com/login posts an unnamed form with these two visible credentials.
private val githubCredentials = listOf(
    ChromeFormField("login_field", "login", "text", listOf("username")),
    ChromeFormField("password", "password", "password", listOf("current-password")),
)

internal val githubHiddenName = Regex("required_field_[0-9a-f]{4}")
private val githubHiddenInput = ChromeFormField(
    id = "",
    name = null,
    type = "text",
    hints = emptyList(),
    eligible = false,
    explicitlyHidden = true,
)

/** Recognizes the exact GitHub sign-in form after Chrome and focus checks in the caller. */
internal fun matchGitHubStudySignIn(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != GITHUB_HOST || formName != "" || fields.size !in 2..3) return null
    if (fields.take(2) != githubCredentials) return null

    val destination = StudyDestination(GITHUB_ORIGIN, StudyFillPurpose.SIGN_IN)
    val roles = listOf(FieldClassifier.Role.USERNAME, FieldClassifier.Role.PASSWORD_CURRENT)
    if (fields.size == 2) return VerifiedChromeStudyRecipe(destination, roles)

    // If Chrome reports an ancillary field, it must match the observed hidden text input.
    val hidden = fields.last()
    if (hidden.name?.matches(githubHiddenName) != true || hidden.copy(name = null) != githubHiddenInput) return null
    return VerifiedChromeStudyRecipe(destination, roles + FieldClassifier.Role.UNKNOWN)
}
