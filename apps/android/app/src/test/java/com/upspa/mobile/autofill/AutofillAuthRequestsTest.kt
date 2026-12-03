package com.upspa.mobile.autofill

import android.content.ComponentName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutofillAuthRequestsTest {
    private var now = 500L
    private val requests = AutofillAuthRequests<Binding> { now }
    private val binding = Binding("fixture.LoginActivity", listOf(7 to "password"))

    @Test
    fun `a live matching request authorizes one result`() {
        val token = requests.issue(binding)
        now += 119_999

        assertTrue(requests.isPending(token, binding))
        assertEquals(binding, requests.consume(token, binding))
        assertFalse(requests.isPending(token, binding))
        assertNull(requests.consume(token, binding))
    }

    @Test
    fun `a request expires exactly at its deadline`() {
        val token = requests.issue(binding)
        val otherToken = requests.issue(binding)
        now += 120_000

        assertFalse(requests.isPending(token, binding))
        assertNull(requests.consume(otherToken, binding))
    }

    @Test
    fun `a changed target, field, or role cannot authorize a request`() {
        val mismatches = listOf(
            binding.copy(target = "fixture.OtherActivity"),
            binding.copy(fields = listOf(8 to "password")),
            binding.copy(fields = listOf(7 to "username")),
            binding.copy(origin = "https://other-fixture.upspa.invalid"),
            binding.copy(purpose = StudyFillPurpose.SIGN_UP),
        )

        for (changed in mismatches) {
            val token = requests.issue(binding)
            assertFalse(requests.isPending(token, changed))
            assertNull(requests.consume(token, changed))
            assertNull(requests.consume(token, binding))
        }
    }

    @Test
    fun `Chrome hostname, form, and browser build are bound to the one-use request`() {
        val requests = AutofillAuthRequests<AuthRequestBinding> { now }
        val identity = ChromeStudyIdentity("www.overleaf.com", "loginForm", 1L)
        val binding = AuthRequestBinding(
            ComponentName(STUDY_CHROME_PACKAGE, "TabActivity"),
            emptyList(),
            StudyDestination("https://www.overleaf.com", StudyFillPurpose.SIGN_IN),
            identity,
        )
        val token = requests.issue(binding)
        assertFalse(requests.isPending(token, binding.copy(chromeIdentity = null)))
        for (changed in listOf(
            identity.copy(hostname = "other.invalid"),
            identity.copy(formName = "registerForm"),
            identity.copy(browserVersion = 2L),
        )) {
            assertFalse(requests.isPending(token, binding.copy(chromeIdentity = changed)))
        }
        assertEquals(binding, requests.consume(token, binding))
        assertNull(requests.consume(token, binding))
    }

    @Test
    fun `a request canceled after presentation cannot authorize a result`() {
        val token = requests.issue(binding)
        assertTrue(requests.isPending(token, binding))

        requests.cancel(token)

        assertNull(requests.consume(token, binding))
    }

    @Test
    fun `a fresh registry cannot authorize a request issued in another process`() {
        val token = requests.issue(binding)
        val restarted = AutofillAuthRequests<Binding> { now }

        assertFalse(restarted.isPending(token, binding))
        assertNull(restarted.consume(token, binding))
    }

    @Test
    fun `the pending request limit drops the oldest authorization`() {
        val oldest = requests.issue(binding)
        repeat(31) { requests.issue(binding) }
        val newest = requests.issue(binding)

        assertNull(requests.consume(oldest, binding))
        assertEquals(binding, requests.consume(newest, binding))
    }

    private data class Binding(
        val target: String,
        val fields: List<Pair<Int, String>>,
        val origin: String = STUDY_FIXTURE_ORIGIN,
        val purpose: StudyFillPurpose = StudyFillPurpose.SIGN_IN,
    )
}
