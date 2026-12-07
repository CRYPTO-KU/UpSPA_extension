package com.upspa.mobile.autofill

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StudyAutofillContinuationsTest {
    private val account = StudyAutofillAccount(STUDY_FIXTURE_ORIGIN, "participant@upspa.invalid", "record-1", 3u)
    private val target = "signed-fixture-activity"
    private var now = 1_000L
    private val store = StudyAutofillContinuations<String> { now }

    @Test
    fun `fresh request for the same account reserves the continuation once`() {
        val handle = checkNotNull(store.issue(target, 10, account, 1_200L))
        assertEquals(StudyPasswordContinuation(account, 1_200L), store.take(handle, target, 11, account.origin, account.accountId))
        assertNull(store.take(handle, target, 12, account.origin, account.accountId))
        assertNull(store.take("unknown", target, 12, account.origin, account.accountId))
    }

    @Test
    fun `wrong account or framework request invalidates the handle`() {
        val badRequests = listOf(
            { handle: String -> store.take(handle, target, 11, account.origin, "different@upspa.invalid") },
            { handle: String -> store.take(handle, target, 11, "https://other.invalid", account.accountId) },
            { handle: String -> store.take(handle, "other-activity", 11, account.origin, account.accountId) },
            { handle: String -> store.take(handle, target, 10, account.origin, account.accountId) },
        )
        for (incorrect in badRequests) {
            val handle = checkNotNull(store.issue(target, 10, account, 1_200L))
            assertNull(incorrect(handle))
            assertNull(store.take(handle, target, 11, account.origin, account.accountId))
        }
    }

    @Test
    fun `failure to revalidate the first target invalidates the handle`() {
        val handle = checkNotNull(store.issue(target, 10, account, 1_200L))
        assertNull(store.takeWithFirstRequest(handle, 11, account.origin, account.accountId) { firstRequestId ->
            assertEquals(10, firstRequestId)
            null
        })
        assertNull(store.take(handle, target, 12, account.origin, account.accountId))
    }

    @Test
    fun `earlier context revalidation uses only the issued request and claims the handle first`() {
        val handle = checkNotNull(store.issue(target, 10, account, 1_200L))
        val result = store.takeWithFirstRequest(handle, 11, account.origin, account.accountId) { firstRequestId ->
            assertEquals(10, firstRequestId)
            assertNull(store.take(handle, target, 12, account.origin, account.accountId))
            target
        }
        assertEquals(StudyPasswordContinuation(account, 1_200L), result)
    }

    @Test
    fun `earlier context revalidation cannot extend an expired continuation`() {
        val handle = checkNotNull(store.issue(target, 10, account, 1_200L))
        assertNull(store.takeWithFirstRequest(handle, 11, account.origin, account.accountId) {
            now = 1_200L
            target
        })
    }

    @Test
    fun `expiry and process recreation do not renew authorization`() {
        val handle = checkNotNull(store.issue(target, 10, account, 1_200L))
        val newProcess = StudyAutofillContinuations<String> { now }
        assertNull(newProcess.take(handle, target, 11, account.origin, account.accountId))
        now = 1_200L
        assertNull(store.take(handle, target, 11, account.origin, account.accountId))
        assertNull(store.issue(target, 10, account, 1_200L))
        assertNotNull(store.issue(target, 10, account, 1_201L))
    }

    @Test
    fun `account binding copies the exact record identity and version`() {
        val input = account.reference()
        val captured = StudyAutofillAccount(input)
        input.recordId = "other-record"
        input.version = 4u
        assertEquals(account, captured)
        assertEquals(account.reference(), captured.reference())
    }

    @Test
    fun `the second authentication has the first request deadline`() {
        val requests = AutofillAuthRequests<String> { now }
        val token = requests.issue("password-step", expiresAt = 1_200L)
        assertEquals("password-step", requests.bindingFor(token))
        assertEquals(200L, requests.remainingMillis(token, "password-step"))
        now = 1_200L
        assertNull(requests.bindingFor(token))
        assertNull(requests.consume(token, "password-step"))
    }
}
