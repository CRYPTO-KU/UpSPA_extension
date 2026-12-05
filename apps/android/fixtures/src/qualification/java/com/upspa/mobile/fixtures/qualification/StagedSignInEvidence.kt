package com.upspa.mobile.fixtures.qualification

internal enum class StagedSignInSite(val host: String, val label: String) {
    PROTON("account.proton.me", "proton-sign-in"),
    GOOGLE("accounts.google.com", "google-sign-in"),
    ;

    fun observeOrigin(scheme: String?, domain: String?): OriginEvidence =
        qualificationOriginEvidence(scheme, domain, host)

    fun acceptsForm(attribute: AttributeLookup): Boolean = when (this) {
        PROTON -> attribute.matches("name", "loginForm")
        GOOGLE -> attribute.matches("name", "") || attribute("name") { true } == AttributeEvidence.ABSENT
    }

    fun isIdentifier(attribute: AttributeLookup): Boolean = when (this) {
        PROTON -> attribute.matches("id", "username") &&
            (attribute.matches("type", "text") || attribute.matches("type", "email"))
        GOOGLE -> attribute.matches("id", "identifierId") && attribute.matches("name", "identifier") &&
            (attribute.matches("type", "text") || attribute.matches("type", "email"))
    }

    fun isPassword(attribute: AttributeLookup, hints: List<PlatformHint>): Boolean =
        attribute.matches("type", "password") && when (this) {
            PROTON -> attribute.matches("id", "password")
            GOOGLE -> attribute.matches("name", "Passwd") && PlatformHint.NEW_PASSWORD !in hints
        }
}

private fun AttributeLookup.matches(name: String, expected: String): Boolean =
    this(name) { it == expected } == AttributeEvidence.MATCH

internal data class StagedSignInScope(
    val origin: OriginEvidence? = null,
    val form: StagedSignInForm? = null,
    val blocked: Boolean = false,
) {
    fun inspectTag(observed: OriginEvidence): Boolean = !blocked && when (observed) {
        OriginEvidence.ABSENT, OriginEvidence.HTTPS_HOST_ONLY, OriginEvidence.HTTPS_EXPLICIT_DEFAULT_PORT -> true
        else -> false
    }
}

internal class StagedSignInEvidence(private val site: StagedSignInSite) {
    private val origins = mutableSetOf<OriginEvidence>()
    private val forms = mutableListOf<StagedSignInForm>()

    fun scope(
        inherited: StagedSignInScope,
        observed: OriginEvidence,
        tag: String?,
        isLoginForm: () -> Boolean,
    ): StagedSignInScope {
        if (!inherited.inspectTag(observed) || tag == "iframe" || tag == "frame") {
            return StagedSignInScope(blocked = true)
        }
        if (observed != OriginEvidence.ABSENT) origins += observed
        val origin = observed.takeUnless { it == OriginEvidence.ABSENT } ?: inherited.origin
        if (origin == null) return inherited
        val form = when (tag) {
            "html" -> null
            "form" -> {
                if (inherited.form != null) return StagedSignInScope(blocked = true)
                if (isLoginForm()) StagedSignInForm(site).also(forms::add) else null
            }
            else -> inherited.form
        }
        return StagedSignInScope(origin, form)
    }

    fun report(): String? {
        if (origins.isEmpty()) return null
        val prefix = "browser candidate=${site.label} origin=${origins.sortedBy { it.ordinal }.joinToString(",")}"
        val signInForms = if (site == StagedSignInSite.GOOGLE) forms.filter { it.hasSignInFields() } else forms
        return when (signInForms.size) {
            0 -> "$prefix result=NO_LOGIN_FORM"
            1 -> "$prefix ${signInForms.single().report()}"
            else -> "$prefix result=MULTIPLE_LOGIN_FORMS"
        }
    }
}

internal class StagedSignInForm(private val site: StagedSignInSite) {
    private val identifiers = mutableListOf<Identifier>()
    private val passwords = mutableListOf<Password>()

    fun hasSignInFields(): Boolean = identifiers.isNotEmpty() || passwords.isNotEmpty()

    fun include(
        attribute: AttributeLookup,
        visible: Boolean,
        focused: Boolean,
        hints: List<PlatformHint>,
        identifierHasTextValue: () -> Boolean,
    ) {
        when {
            site.isIdentifier(attribute) -> {
                identifiers += Identifier(visible, focused, PlatformHint.USERNAME in hints, identifierHasTextValue())
            }
            site.isPassword(attribute, hints) -> {
                passwords += Password(visible, focused, PlatformHint.CURRENT_PASSWORD in hints)
            }
        }
    }

    fun report(): String {
        val identifier = identifiers.singleOrNull()
        val password = passwords.singleOrNull()
        val stage = when {
            identifiers.size > 1 || passwords.size > 1 -> return "result=AMBIGUOUS_FIELDS"
            password?.visible == true && identifier != null -> "PASSWORD_WITH_IDENTIFIER"
            password?.visible == true -> "PASSWORD_ONLY"
            identifier?.visible == true -> "IDENTIFIER_ONLY"
            else -> return "result=NO_VISIBLE_STAGE"
        }
        return "stage=$stage identifierPresent=${identifier != null} identifierVisible=${identifier?.visible == true}" +
            " identifierFocused=${identifier?.focused == true} usernameHint=${identifier?.hasUsernameHint == true}" +
            " identifierTextValueReported=${identifier?.hasTextValue == true} passwordVisible=${password?.visible == true}" +
            " passwordFocused=${password?.focused == true} currentPasswordHint=${password?.hasCurrentPasswordHint == true}"
    }

    private data class Identifier(
        val visible: Boolean,
        val focused: Boolean,
        val hasUsernameHint: Boolean,
        val hasTextValue: Boolean,
    )

    private data class Password(val visible: Boolean, val focused: Boolean, val hasCurrentPasswordHint: Boolean)
}
