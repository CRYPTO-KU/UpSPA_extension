package com.upspa.mobile.fixtures.qualification

private const val GITHUB_HOST = "github.com"
private val requiredHiddenName = Regex("required_field_[0-9a-f]{4}")

internal fun githubOriginEvidence(scheme: String?, domain: String?): OriginEvidence =
    qualificationOriginEvidence(scheme, domain, GITHUB_HOST)

internal val OriginEvidence.isGitHubHttps: Boolean
    get() = this == OriginEvidence.HTTPS_HOST_ONLY || this == OriginEvidence.HTTPS_EXPLICIT_DEFAULT_PORT

private enum class GitHubInputRole {
    EMAIL, PASSWORD, LOGIN, CAPTCHA_TOKEN, REQUIRED_HIDDEN, OTHER,
}

internal class GitHubSignupForm(val unnamed: Boolean) {
    private val inputs = mutableListOf<Input>()

    internal fun include(attribute: AttributeLookup, focused: Boolean, eligible: Boolean, hasHints: Boolean) {
        fun matches(name: String, expected: String) = attribute(name) { it == expected } == AttributeEvidence.MATCH
        fun selector(id: String, name: String, type: String) =
            matches("id", id) && matches("name", name) && matches("type", type)

        val role = when {
            selector("email", "user[email]", "email") -> GitHubInputRole.EMAIL
            selector("password", "user[password]", "password") -> GitHubInputRole.PASSWORD
            selector("login", "user[login]", "text") -> GitHubInputRole.LOGIN
            matches("name", "octocaptcha-token") -> GitHubInputRole.CAPTCHA_TOKEN
            attribute("name", requiredHiddenName::matches) == AttributeEvidence.MATCH -> GitHubInputRole.REQUIRED_HIDDEN
            else -> GitHubInputRole.OTHER
        }
        inputs += Input(role, focused, eligible, matches("autocomplete", "off"), hasHints)
    }

    internal fun containsExpectedField(): Boolean = inputs.any { it.role in expectedRoles }

    internal fun report(): String {
        val credentials = inputs.filter { it.role in expectedRoles }
        val complete = expectedRoles.all { role -> credentials.count { it.role == role } == 1 }
        val order = inputs.take(12).joinToString(",") { it.role.name }.ifEmpty { "NONE" }
        return "complete=$complete unnamed=$unnamed order=$order moreInputs=${inputs.size > 12}" +
            " eligible=${roleSet(inputs.filter(Input::eligible))} focused=${roleSet(inputs.filter(Input::focused))}" +
            " autocompleteOff=${roleSet(inputs.filter(Input::autocompleteOff))} hints=${roleSet(inputs.filter(Input::hasHints))}"
    }

    private fun roleSet(observed: List<Input>): String =
        GitHubInputRole.entries.filter { role -> observed.any { it.role == role } }.joinToString(",").ifEmpty { "NONE" }

    private data class Input(
        val role: GitHubInputRole,
        val focused: Boolean,
        val eligible: Boolean,
        val autocompleteOff: Boolean,
        val hasHints: Boolean,
    )

    private companion object {
        val expectedRoles = setOf(GitHubInputRole.EMAIL, GitHubInputRole.PASSWORD, GitHubInputRole.LOGIN)
    }
}

internal data class GitHubDocumentScope(
    val origin: OriginEvidence? = null,
    val form: GitHubSignupForm? = null,
    val blocked: Boolean = false,
    val usable: Boolean = true,
) {
    fun inspectTag(observed: OriginEvidence): Boolean = !blocked && (observed.isGitHubHttps || observed == OriginEvidence.ABSENT)
}

internal class GitHubSignupEvidence {
    private val origins = mutableSetOf<OriginEvidence>()
    private val forms = mutableListOf<GitHubSignupForm>()

    fun scope(
        inherited: GitHubDocumentScope,
        observed: OriginEvidence,
        tag: String?,
        unnamed: () -> Boolean,
    ): GitHubDocumentScope {
        if (!inherited.inspectTag(observed) || tag == "iframe" || tag == "frame") {
            return GitHubDocumentScope(blocked = true)
        }
        val scope = if (observed == OriginEvidence.ABSENT || observed == inherited.origin) inherited else {
            origins += observed
            inherited.copy(origin = observed, form = null)
        }
        if (scope.origin == null) return scope
        return when (tag) {
            "html" -> scope.copy(form = null)
            "form" -> scope.copy(form = GitHubSignupForm(unnamed()).also(forms::add))
            else -> scope
        }
    }

    fun report(): String? {
        if (origins.isEmpty()) return null
        val origin = origins.sortedBy { it.ordinal }.joinToString(",")
        val candidates = forms.filter(GitHubSignupForm::containsExpectedField)
        val prefix = "browser candidate=github-signup origin=$origin"
        return when (candidates.size) {
            0 -> "$prefix result=NO_CANDIDATE_FORM"
            1 -> "$prefix ${candidates.single().report()}"
            else -> "$prefix result=MULTIPLE_CANDIDATE_FORMS"
        }
    }
}
