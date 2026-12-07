package com.upspa.mobile.autofill

import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val DISCORD_MAX_PASSWORD_LENGTH = 20

private val discordFieldId = Regex("uid_[0-9]{1,6}")
private val discordLoginFields = listOf(
    ChromeFormField(null, "email", "text", listOf("username", "webauthn")),
    ChromeFormField(null, "password", "password", listOf("current-password")),
)

// Chrome exposes the profile name and username in the same form as the credential inputs.
private val discordSignupFields = listOf(
    ChromeFormField(null, "email", "email", listOf("username")),
    ChromeFormField(null, "global_name", "text", listOf("off"), maxLength = 32),
    ChromeFormField(null, "username", "text", listOf("off")),
    ChromeFormField(null, "password", "password", listOf("new-password")),
)

internal fun matchDiscordStudyWebForm(
    host: String,
    formName: String?,
    fields: List<ChromeFormField>,
): VerifiedChromeStudyRecipe? {
    if (host != DISCORD_HOST || formName != "" ||
        (fields.size != discordLoginFields.size && fields.size != discordSignupFields.size)
    ) return null
    // Discord's generated numeric suffixes shift between page loads.
    val ids = fields.map { field -> field.id?.takeIf(discordFieldId::matches) ?: return null }
    if (ids.distinct().size != fields.size ||
        (fields.last().maxLength ?: Long.MAX_VALUE) < DISCORD_MAX_PASSWORD_LENGTH
    ) return null
    val shape = fields.map { field ->
        field.copy(id = null, maxLength = if (field.name == "global_name") field.maxLength else null)
    }
    return when (shape) {
        discordLoginFields -> VerifiedChromeStudyRecipe(
            StudyDestination(DISCORD_ORIGIN, StudyFillPurpose.SIGN_IN),
            listOf(Role.USERNAME, Role.PASSWORD_CURRENT),
        )
        discordSignupFields -> VerifiedChromeStudyRecipe(
            StudyDestination(DISCORD_ORIGIN, StudyFillPurpose.SIGN_UP),
            listOf(Role.EMAIL, Role.UNKNOWN, Role.UNKNOWN, Role.PASSWORD_NEW),
        )
        else -> null
    }
}
