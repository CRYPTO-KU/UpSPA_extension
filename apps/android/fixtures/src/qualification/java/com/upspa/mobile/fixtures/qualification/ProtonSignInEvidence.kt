package com.upspa.mobile.fixtures.qualification

private const val PROTON_ACCOUNT_HOST = "account.proton.me"

internal fun protonOriginEvidence(scheme: String?, domain: String?): OriginEvidence =
    qualificationOriginEvidence(scheme, domain, PROTON_ACCOUNT_HOST)

internal data class ProtonDocumentScope(
    val origin: OriginEvidence? = null,
    val form: ProtonSignInForm? = null,
    val blocked: Boolean = false,
) {
    fun inspectTag(observed: OriginEvidence): Boolean = !blocked && when (observed) {
        OriginEvidence.ABSENT, OriginEvidence.HTTPS_HOST_ONLY, OriginEvidence.HTTPS_EXPLICIT_DEFAULT_PORT -> true
        else -> false
    }
}

internal class ProtonSignInEvidence {
    private val origins = mutableSetOf<OriginEvidence>()
    private val forms = mutableListOf<ProtonSignInForm>()

    fun scope(
        inherited: ProtonDocumentScope,
        observed: OriginEvidence,
        tag: String?,
        isLoginForm: () -> Boolean,
    ): ProtonDocumentScope {
        if (!inherited.inspectTag(observed) || tag == "iframe" || tag == "frame") {
            return ProtonDocumentScope(blocked = true)
        }
        if (observed != OriginEvidence.ABSENT) origins += observed
        val origin = observed.takeUnless { it == OriginEvidence.ABSENT } ?: inherited.origin
        if (origin == null) return inherited
        val form = when (tag) {
            "html" -> null
            "form" -> {
                if (inherited.form != null) return ProtonDocumentScope(blocked = true)
                if (isLoginForm()) ProtonSignInForm().also(forms::add) else null
            }
            else -> inherited.form
        }
        return ProtonDocumentScope(origin, form)
    }

    fun report(): String? {
        if (origins.isEmpty()) return null
        val prefix = "browser candidate=proton-sign-in origin=${origins.sortedBy { it.ordinal }.joinToString(",")}"
        return when (forms.size) {
            0 -> "$prefix result=NO_LOGIN_FORM"
            1 -> "$prefix ${forms.single().report()}"
            else -> "$prefix result=MULTIPLE_LOGIN_FORMS"
        }
    }
}

internal class ProtonSignInForm {
    private val identifiers = mutableListOf<Identifier>()
    private val passwords = mutableListOf<Password>()

    fun include(
        attribute: AttributeLookup,
        visible: Boolean,
        focused: Boolean,
        hints: List<PlatformHint>,
        identifierHasTextValue: () -> Boolean,
    ) {
        fun matches(name: String, expected: String) = attribute(name) { it == expected } == AttributeEvidence.MATCH

        when {
            matches("id", "username") && (matches("type", "text") || matches("type", "email")) -> {
                identifiers += Identifier(visible, focused, PlatformHint.USERNAME in hints, identifierHasTextValue())
            }
            matches("id", "password") && matches("type", "password") -> {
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
