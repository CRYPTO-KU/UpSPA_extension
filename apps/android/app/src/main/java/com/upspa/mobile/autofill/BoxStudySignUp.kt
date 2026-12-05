package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val BOX_ORIGIN = "https://account.box.com"
internal const val BOX_HOST = "account.box.com"
internal const val BOX_SIGNUP_MAX_PASSWORD_LENGTH = 20u

private val boxInputId = Regex("input-[0-9a-f]{4}")
private val boxChallengeSuffix = Regex("[a-z0-9]{11,12}")
private val boxSignupFields = listOf(
    ChromeFormField(null, "fullName", "text", emptyList()),
    ChromeFormField(null, "email", "text", emptyList()),
    ChromeFormField(null, "password", "password", listOf("new-password")),
)

internal fun matchBoxStudySignUp(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != BOX_HOST || formName != "" || fields.size != 5) return null

    val controls = fields.take(3)
    val ids = controls.map { it.id ?: return null }
    if (ids.distinct().size != ids.size || ids.any { !boxInputId.matches(it) }) return null
    if (controls.map { it.copy(id = null) } != boxSignupFields) return null

    val google = fields[3]
    val hcaptcha = fields[4]
    val suffix = google.id?.removePrefix("g-recaptcha-response-") ?: return null
    if (!boxChallengeSuffix.matches(suffix) || google != hiddenChallenge("g-recaptcha-response", suffix) ||
        hcaptcha != hiddenChallenge("h-captcha-response", suffix)
    ) return null

    return VerifiedChromeStudyRecipe(
        StudyDestination(BOX_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.UNKNOWN, Role.EMAIL, Role.PASSWORD_NEW, Role.UNKNOWN, Role.UNKNOWN),
    )
}

private fun hiddenChallenge(name: String, suffix: String) = ChromeFormField(
    "$name-$suffix", name, "textarea", emptyList(), eligible = false, explicitlyHidden = true,
)
