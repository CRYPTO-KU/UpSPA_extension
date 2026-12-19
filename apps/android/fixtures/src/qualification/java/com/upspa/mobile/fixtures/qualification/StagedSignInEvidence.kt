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

    fun isPassword(attribute: AttributeLookup): Boolean =
        attribute.matches("type", "password") && when (this) {
            PROTON -> attribute.matches("id", "password")
            GOOGLE -> attribute.matches("name", "Passwd")
        }

    fun isPasswordConfirmation(attribute: AttributeLookup): Boolean = this == GOOGLE &&
        attribute.matches("type", "password") && attribute.matches("name", "PasswdAgain")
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
        val candidates = if (site == StagedSignInSite.GOOGLE) forms.filter { it.hasCandidateFields() } else forms
        val form = candidates.singleOrNull()
        val signup = form?.googleSignupReport()
        val label = if (signup != null) "google-signup" else site.label
        val observedOrigins = origins.sortedBy { it.ordinal }.joinToString(",")
        val outcome = when {
            signup != null -> signup
            form != null -> form.report()
            candidates.isEmpty() -> "result=NO_LOGIN_FORM"
            else -> "result=MULTIPLE_LOGIN_FORMS"
        }
        return "browser candidate=$label origin=$observedOrigins $outcome"
    }
}

internal class StagedSignInForm(private val site: StagedSignInSite) {
    private val identifiers = mutableListOf<Identifier>()
    private val passwords = mutableListOf<Password>()
    private val confirmations = mutableListOf<Password>()

    fun hasCandidateFields(): Boolean = identifiers.isNotEmpty() || confirmations.isNotEmpty() ||
        passwords.any { !it.newPasswordHint || it.autocompleteOff || it.currentPasswordHint }

    fun include(
        attribute: AttributeLookup,
        visible: Boolean,
        focused: Boolean,
        hints: List<PlatformHint>,
        eligible: Boolean = false,
        identifierHasTextValue: () -> Boolean,
    ) {
        if (site.isIdentifier(attribute)) {
            identifiers += Identifier(visible, focused, PlatformHint.USERNAME in hints, identifierHasTextValue())
            return
        }
        val fields = when {
            site.isPassword(attribute) -> passwords
            site.isPasswordConfirmation(attribute) -> confirmations
            else -> return
        }
        fields += Password(
            visible,
            focused,
            eligible,
            currentPasswordHint = PlatformHint.CURRENT_PASSWORD in hints,
            newPasswordHint = PlatformHint.NEW_PASSWORD in hints,
            autocompleteOff = PlatformHint.AUTOCOMPLETE_OFF in hints ||
                (site == StagedSignInSite.GOOGLE && attribute.matches("autocomplete", "off")),
        )
    }

    fun googleSignupReport(): String? {
        if (site != StagedSignInSite.GOOGLE) return null
        val password = passwords.singleOrNull() ?: return null
        val confirmation = confirmations.singleOrNull() ?: return null
        if (!password.visible || !confirmation.visible || password.currentPasswordHint ||
            confirmation.currentPasswordHint || identifiers.size > 1 || (password.focused && confirmation.focused)
        ) return null

        return "stage=PASSWORD_PAIR identifierPresent=${identifiers.isNotEmpty()}" +
            " passwordFocused=${password.focused} confirmationFocused=${confirmation.focused}" +
            " passwordEligible=${password.eligible} confirmationEligible=${confirmation.eligible}" +
            " passwordNewPasswordHint=${password.newPasswordHint} confirmationNewPasswordHint=${confirmation.newPasswordHint}" +
            " passwordAutocompleteOff=${password.autocompleteOff} confirmationAutocompleteOff=${confirmation.autocompleteOff}"
    }

    fun report(): String {
        val identifier = identifiers.singleOrNull()
        val password = passwords.singleOrNull()
        val stage = when {
            identifiers.size > 1 || passwords.size > 1 || confirmations.size > 1 -> return "result=AMBIGUOUS_FIELDS"
            site == StagedSignInSite.GOOGLE && (confirmations.isNotEmpty() || password?.autocompleteOff == true ||
                password?.newPasswordHint == true) -> return "result=PASSWORD_PURPOSE_UNCONFIRMED"
            password?.visible == true && identifier != null -> "PASSWORD_WITH_IDENTIFIER"
            password?.visible == true -> "PASSWORD_ONLY"
            identifier?.visible == true -> "IDENTIFIER_ONLY"
            else -> return "result=NO_VISIBLE_STAGE"
        }
        return "stage=$stage identifierPresent=${identifier != null} identifierVisible=${identifier?.visible == true}" +
            " identifierFocused=${identifier?.focused == true} usernameHint=${identifier?.hasUsernameHint == true}" +
            " identifierTextValueReported=${identifier?.hasTextValue == true} passwordVisible=${password?.visible == true}" +
            " passwordFocused=${password?.focused == true} currentPasswordHint=${password?.currentPasswordHint == true}"
    }

    private data class Identifier(
        val visible: Boolean,
        val focused: Boolean,
        val hasUsernameHint: Boolean,
        val hasTextValue: Boolean,
    )

    private data class Password(
        val visible: Boolean,
        val focused: Boolean,
        val eligible: Boolean,
        val currentPasswordHint: Boolean,
        val newPasswordHint: Boolean,
        val autocompleteOff: Boolean,
    )
}
