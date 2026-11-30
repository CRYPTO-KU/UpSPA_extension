package com.upspa.mobile.study

import com.upspa.mobile.autofill.STUDY_FIXTURE_LABEL
import com.upspa.mobile.autofill.STUDY_FIXTURE_ORIGIN
import com.upspa.mobile.autofill.STUDY_FIXTURE_PACKAGE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyAppDiscoveryTest {
    private val signer = "ab".repeat(32)
    private val route = "$STUDY_FIXTURE_PACKAGE.FixtureMenuActivity"

    @Test
    fun `the pinned fixture lists its verified origin and direct launcher`() {
        val result = fixture(savedOrigins = listOf("https://other-study-site.invalid"))

        assertEquals(StudyAppCandidate(STUDY_FIXTURE_LABEL, STUDY_FIXTURE_ORIGIN, STUDY_FIXTURE_PACKAGE, route), result)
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
        assertTrue(matchesStudyFixtureLauncher(STUDY_FIXTURE_PACKAGE, route, null, enabled = true, exported = true))
        assertFalse(matchesStudyFixtureLauncher("com.android.chrome", route, null, enabled = true, exported = true))
        assertFalse(matchesStudyFixtureLauncher(STUDY_FIXTURE_PACKAGE, "$route.Other", null, enabled = true, exported = true))
        assertFalse(matchesStudyFixtureLauncher(STUDY_FIXTURE_PACKAGE, route, "$route.Alias", enabled = true, exported = true))
        assertFalse(matchesStudyFixtureLauncher(STUDY_FIXTURE_PACKAGE, route, null, enabled = false, exported = true))
        assertFalse(matchesStudyFixtureLauncher(STUDY_FIXTURE_PACKAGE, route, null, enabled = true, exported = false))
    }

    private fun fixture(
        savedOrigins: Collection<String> = emptyList(),
        expected: String = signer,
        actual: String? = signer,
        launchable: Boolean = true,
        verifiedForms: Boolean = true,
    ) = installedStudyFixture(savedOrigins, expected, { actual }, { launchable }, { verifiedForms })
}
