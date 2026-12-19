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

    if (!matchesBoxSignupIds(fields.map { it.id })) return null
    if (fields.take(3).map { it.copy(id = null) } != boxSignupFields) return null

    val google = fields[3]
    val hcaptcha = fields[4]
    if (google != hiddenChallenge("g-recaptcha-response", google.id) ||
        hcaptcha != hiddenChallenge("h-captcha-response", hcaptcha.id)) return null

    return VerifiedChromeStudyRecipe(
        StudyDestination(BOX_ORIGIN, StudyFillPurpose.SIGN_UP),
        listOf(Role.UNKNOWN, Role.EMAIL, Role.PASSWORD_NEW, Role.UNKNOWN, Role.UNKNOWN),
    )
}

internal fun matchesBoxSignupIds(htmlIds: List<String?>): Boolean {
    if (htmlIds.size != 5) return false
    val controls = htmlIds.take(3).map { it ?: return false }
    if (controls.distinct().size != controls.size || controls.any { !boxInputId.matches(it) }) return false
    val googleId = htmlIds[3] ?: return false
    val suffix = googleId.removePrefix("g-recaptcha-response-")
    return suffix != googleId && boxChallengeSuffix.matches(suffix) && htmlIds[4] == "h-captcha-response-$suffix"
}

private fun hiddenChallenge(name: String, id: String?) = ChromeFormField(
    id, name, "textarea", emptyList(), eligible = false, explicitlyHidden = true,
)
