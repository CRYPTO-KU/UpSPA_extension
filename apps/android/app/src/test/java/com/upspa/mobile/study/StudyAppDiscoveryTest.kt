package com.upspa.mobile.study

import com.upspa.mobile.autofill.PROTON_ACCOUNT_ORIGIN
import com.upspa.mobile.autofill.PROTON_MAIL_PACKAGE
import com.upspa.mobile.autofill.PROTON_MAIL_SIGNER
import com.upspa.mobile.autofill.PROTON_MAIL_VERSION
import com.upspa.mobile.autofill.STUDY_FIXTURE_LABEL
import com.upspa.mobile.autofill.STUDY_FIXTURE_ORIGIN
import com.upspa.mobile.autofill.STUDY_FIXTURE_PACKAGE
import com.upspa.mobile.autofill.matchesProtonMailInstallation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyAppDiscoveryTest {
    private val signer = "ab".repeat(32)
    private val route = "$STUDY_FIXTURE_PACKAGE.FixtureMenuActivity"
    private val fixtureApp = StudyAppCandidate(STUDY_FIXTURE_LABEL, STUDY_FIXTURE_ORIGIN, STUDY_FIXTURE_PACKAGE, route)
    private val protonApp = StudyAppCandidate(
        "Proton Mail", PROTON_ACCOUNT_ORIGIN, PROTON_MAIL_PACKAGE, "$PROTON_MAIL_PACKAGE.RoutingActivity",
    )
    private val protonAliasTarget = "$PROTON_MAIL_PACKAGE.MainActivity"

    @Test
    fun `the pinned fixture lists its verified origin and direct launcher`() {
        val result = fixture(savedOrigins = listOf("https://other-study-site.invalid"))

        assertEquals(fixtureApp, result)
    }

    @Test
    fun `the fixture is absent without a matching signer and required components`() {
        assertNull(fixture(expected = ""))
        assertNull(fixture(actual = null))
        assertNull(fixture(actual = "cd".repeat(32)))
        assertNull(fixture(launchable = false))
        assertNull(fixture(verifiedForms = false))
    }

    @Test
    fun `a saved fixture origin needs no package query`() {
        assertNull(
            installedStudyFixture(
                listOf(STUDY_FIXTURE_ORIGIN), signer,
                readSigner = { error("A saved fixture must skip discovery") },
                hasLaunchRoute = { error("A saved fixture must skip launch lookup") },
                hasVerifiedForms = { error("A saved fixture must skip form lookup") },
            ),
        )
    }

    @Test
    fun `only the direct enabled exported fixture menu qualifies`() {
        assertTrue(matchesStudyLauncher(fixtureApp, STUDY_FIXTURE_PACKAGE, route, null, enabled = true, exported = true))
        assertFalse(matchesStudyLauncher(fixtureApp, "com.android.chrome", route, null, enabled = true, exported = true))
        assertFalse(matchesStudyLauncher(fixtureApp, STUDY_FIXTURE_PACKAGE, "$route.Other", null, enabled = true, exported = true))
        assertFalse(matchesStudyLauncher(fixtureApp, STUDY_FIXTURE_PACKAGE, route, "$route.Alias", enabled = true, exported = true))
        assertFalse(matchesStudyLauncher(fixtureApp, STUDY_FIXTURE_PACKAGE, route, null, enabled = false, exported = true))
        assertFalse(matchesStudyLauncher(fixtureApp, STUDY_FIXTURE_PACKAGE, route, null, enabled = true, exported = false))
    }

    @Test
    fun `Proton discovery requires the current signer and exact qualified version`() {
        assertEquals(protonApp, proton())
        assertNull(proton(version = PROTON_MAIL_VERSION + 1))
        assertNull(proton(currentSigner = null))
        assertNull(proton(currentSigner = signer))
        assertNull(proton(launchable = false))
    }

    @Test
    fun `Proton discovery requires its exact exported launcher alias and target`() {
        fun matches(className: String, alias: String?, enabled: Boolean = true, exported: Boolean = true) =
            matchesStudyLauncher(protonApp, PROTON_MAIL_PACKAGE, className, alias, enabled, exported)

        assertTrue(matches(protonApp.launcherClass, protonAliasTarget))
        assertFalse(matches(protonApp.launcherClass, null))
        assertFalse(matches(protonApp.launcherClass, "$PROTON_MAIL_PACKAGE.OtherActivity"))
        assertFalse(matches("$PROTON_MAIL_PACKAGE.OtherLauncher", protonAliasTarget))
        assertFalse(matches(protonApp.launcherClass, protonAliasTarget, enabled = false))
        assertFalse(matches(protonApp.launcherClass, protonAliasTarget, exported = false))
    }

    private fun proton(
        version: Long = PROTON_MAIL_VERSION,
        currentSigner: String? = PROTON_MAIL_SIGNER,
        launchable: Boolean = true,
    ) = installedStudyProtonMail({ matchesProtonMailInstallation(version, currentSigner) }, { launchable })

    private fun fixture(
        savedOrigins: Collection<String> = emptyList(),
        expected: String = signer,
        actual: String? = signer,
        launchable: Boolean = true,
        verifiedForms: Boolean = true,
    ) = installedStudyFixture(savedOrigins, expected, { actual }, { launchable }, { verifiedForms })
}
