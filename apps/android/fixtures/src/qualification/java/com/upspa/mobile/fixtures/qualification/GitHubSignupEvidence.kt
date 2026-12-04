package com.upspa.mobile.fixtures.qualification

import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

internal const val CHROME_PACKAGE = "com.android.chrome"
private const val CHROME_SIGNER = "f0fd6c5b410f25cb25c3b53346c8972fae30f8ee7411df910480ad6b2d60db83"
private const val MIN_CHROME_VERSION = 135
private const val GITHUB_HOST = "github.com"
private val requiredHiddenName = Regex("required_field_[0-9a-f]{4}")

internal fun isGitHubQualificationBrowser(packageName: String, signer: String?, majorVersion: Int?): Boolean =
    packageName == CHROME_PACKAGE && signer == CHROME_SIGNER && majorVersion != null && majorVersion >= MIN_CHROME_VERSION

@Suppress("DEPRECATION")
internal fun hasGitHubQualificationBrowser(packages: PackageManager, component: ComponentName): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || component.packageName != CHROME_PACKAGE) return false
    return try {
        val installed = packages.getPackageInfo(CHROME_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
        val signer = installed.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.let {
            MessageDigest.getInstance("SHA-256").digest(it).joinToString("") { byte -> "%02x".format(byte) }
        }
        val version = installed.versionName?.substringBefore('.')?.toIntOrNull()
        if (!isGitHubQualificationBrowser(installed.packageName, signer, version)) return false
        val activity = packages.getActivityInfo(component, 0)
        activity.packageName == CHROME_PACKAGE && activity.name == component.className &&
            activity.enabled && activity.applicationInfo.enabled
    } catch (_: PackageManager.NameNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

internal fun githubOriginEvidence(scheme: String?, domain: String?): OriginEvidence {
    // DNS and scheme case folding use ASCII. Do not treat Unicode look-alikes as the pinned host.
    if (scheme != null && (scheme.length > 5 || scheme.any { it.code > 127 })) return OriginEvidence.OUTSIDE_SCOPE
    if (domain != null && (domain.length > GITHUB_HOST.length + 6 || domain.any { it.code > 127 })) {
        return OriginEvidence.OUTSIDE_SCOPE
    }
    return originEvidence(scheme, domain, expectedHost = GITHUB_HOST)
}

internal val OriginEvidence.isGitHubHttps: Boolean
    get() = this == OriginEvidence.HTTPS_HOST_ONLY || this == OriginEvidence.HTTPS_EXPLICIT_DEFAULT_PORT

private enum class GitHubInputRole {
    EMAIL, PASSWORD, LOGIN, CAPTCHA_TOKEN, REQUIRED_HIDDEN, OTHER,
}

internal typealias AttributeLookup = (name: String, matches: (String) -> Boolean) -> AttributeEvidence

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
