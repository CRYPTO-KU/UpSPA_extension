package com.upspa.mobile.fixtures.qualification

private const val OVERLEAF_HOST = "www.overleaf.com"

internal enum class OriginEvidence(val inspectFields: Boolean = false) {
    ABSENT,
    OUTSIDE_SCOPE,
    SCHEME_UNAVAILABLE(true),
    NON_HTTPS,
    HTTPS_HOST_ONLY(true),
    HTTPS_EXPLICIT_DEFAULT_PORT(true),
    HTTPS_OTHER_PORT,
    MALFORMED_PORT,
}

internal fun originEvidence(scheme: String?, domain: String?, expectedHost: String = OVERLEAF_HOST): OriginEvidence {
    if (scheme == null && domain == null) return OriginEvidence.ABSENT
    if (domain == null || domain.length > expectedHost.length + 6) return OriginEvidence.OUTSIDE_SCOPE

    val host = domain.substringBefore(':')
    if (!host.equals(expectedHost, ignoreCase = true)) return OriginEvidence.OUTSIDE_SCOPE

    val portPart = domain.substringAfter(':', missingDelimiterValue = "")
    val hasPort = domain.length != host.length
    val port = if (hasPort) {
        portPart.toIntOrNull()?.takeIf { it in 1..65535 && it.toString() == portPart }
            ?: return OriginEvidence.MALFORMED_PORT
    } else {
        null
    }

    return when {
        scheme == null && port == null -> OriginEvidence.SCHEME_UNAVAILABLE
        scheme == null -> OriginEvidence.OUTSIDE_SCOPE
        !scheme.equals("https", ignoreCase = true) -> OriginEvidence.NON_HTTPS
        port == null -> OriginEvidence.HTTPS_HOST_ONLY
        port == 443 -> OriginEvidence.HTTPS_EXPLICIT_DEFAULT_PORT
        else -> OriginEvidence.HTTPS_OTHER_PORT
    }
}

internal enum class HtmlField {
    EMAIL,
    CURRENT_PASSWORD,
    NEW_PASSWORD,
    EMAIL_SELECTOR_WITHOUT_ROLE,
    PASSWORD_SELECTOR_WITHOUT_ROLE,
}

internal enum class PlatformHint(val autocomplete: String? = null) {
    USERNAME("username"),
    EMAIL_ADDRESS,
    PASSWORD,
    CURRENT_PASSWORD("current-password"),
    NEW_PASSWORD("new-password"),
    AUTOCOMPLETE_OFF,
}

internal enum class AttributeEvidence { ABSENT, MATCH, OTHER, DUPLICATE }
internal typealias AttributeLookup = (name: String, matches: (String) -> Boolean) -> AttributeEvidence

internal fun htmlField(
    attributes: (key: String, expected: String) -> AttributeEvidence,
    hints: List<PlatformHint>,
): HtmlField? {
    fun selector(name: String): Boolean =
        attributes("id", name) == AttributeEvidence.MATCH &&
            attributes("name", name) == AttributeEvidence.MATCH &&
            attributes("type", name) == AttributeEvidence.MATCH

    if (selector("email")) {
        return if (role(attributes, hints) == PlatformHint.USERNAME && PlatformHint.PASSWORD !in hints) {
            HtmlField.EMAIL
        } else HtmlField.EMAIL_SELECTOR_WITHOUT_ROLE
    }
    if (!selector("password")) return null
    if (PlatformHint.EMAIL_ADDRESS in hints) return HtmlField.PASSWORD_SELECTOR_WITHOUT_ROLE
    return when (role(attributes, hints)) {
        PlatformHint.CURRENT_PASSWORD -> HtmlField.CURRENT_PASSWORD
        PlatformHint.NEW_PASSWORD -> HtmlField.NEW_PASSWORD
        else -> HtmlField.PASSWORD_SELECTOR_WITHOUT_ROLE
    }
}

private fun role(
    attributes: (key: String, expected: String) -> AttributeEvidence,
    hints: List<PlatformHint>,
): PlatformHint? {
    val hintRoles = hints.filter { it.autocomplete != null }
    if (hintRoles.size > 1) return null
    val hinted = hintRoles.singleOrNull()
    val html = PlatformHint.entries.firstOrNull {
        it.autocomplete != null && attributes("autocomplete", it.autocomplete) == AttributeEvidence.MATCH
    }
    return when {
        html != null && (hinted == null || html == hinted) -> html
        attributes("autocomplete", "") == AttributeEvidence.ABSENT -> hinted
        else -> null
    }
}

internal fun platformHint(value: String): PlatformHint? = when (value) {
    "username" -> PlatformHint.USERNAME
    "emailAddress" -> PlatformHint.EMAIL_ADDRESS
    "password" -> PlatformHint.PASSWORD
    "current-password" -> PlatformHint.CURRENT_PASSWORD
    "new-password", "newPassword" -> PlatformHint.NEW_PASSWORD
    "off" -> PlatformHint.AUTOCOMPLETE_OFF
    else -> null
}

internal enum class FormObservation { LOGIN_SAME_FORM, SIGNUP_SAME_FORM }

internal class FieldGroup {
    private var email = 0
    private var current = 0
    private var new = 0
    private var unresolved = 0

    fun include(field: HtmlField) {
        when (field) {
            HtmlField.EMAIL -> email += 1
            HtmlField.CURRENT_PASSWORD -> current += 1
            HtmlField.NEW_PASSWORD -> new += 1
            HtmlField.EMAIL_SELECTOR_WITHOUT_ROLE, HtmlField.PASSWORD_SELECTOR_WITHOUT_ROLE -> unresolved += 1
        }
    }

    fun observation(): FormObservation? = when {
        email != 1 || unresolved != 0 -> null
        current == 1 && new == 0 -> FormObservation.LOGIN_SAME_FORM
        current == 0 && new == 1 -> FormObservation.SIGNUP_SAME_FORM
        else -> null
    }
}

internal data class DocumentScope(val origin: OriginEvidence, val form: FieldGroup? = null)

internal class ProbeEvidence {
    val origins = mutableSetOf<OriginEvidence>()
    val fields = mutableSetOf<HtmlField>()
    val hints = mutableSetOf<PlatformHint>()
    private val groups = mutableListOf<FieldGroup>()

    fun scope(inherited: DocumentScope?, observed: OriginEvidence, tag: String?): DocumentScope? {
        val frameBoundary = tag == "iframe" || tag == "frame"
        val document = when {
            observed == OriginEvidence.ABSENT -> if (frameBoundary) null else inherited
            !observed.inspectFields -> null
            inherited?.origin == observed && !frameBoundary -> inherited
            else -> DocumentScope(observed)
        } ?: return null
        return when (tag) {
            "form" -> document.copy(form = FieldGroup().also(groups::add))
            "html" -> document.copy(form = null)
            else -> document
        }
    }

    fun report(): String = "origin=${origins.report()} fields=${fields.report()} hints=${hints.report()}" +
        " shape=${groups.mapNotNull(FieldGroup::observation).toSet().report()}"

    private fun Set<Enum<*>>.report(): String =
        sortedBy { it.ordinal }.joinToString(",") { it.name }.ifEmpty { "NONE" }
}
