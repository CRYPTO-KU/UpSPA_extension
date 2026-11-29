package com.upspa.mobile.ffi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import uniffi.upspa_mobile_ffi.NormalizedPasswordPolicy
import uniffi.upspa_mobile_ffi.SecretBytes
import uniffi.upspa_mobile_ffi.StudyAccountInputV1
import uniffi.upspa_mobile_ffi.StudyAccountV1
import uniffi.upspa_mobile_ffi.StudyCommandV1
import uniffi.upspa_mobile_ffi.StudyFailureV1
import uniffi.upspa_mobile_ffi.StudyFormV1
import uniffi.upspa_mobile_ffi.StudyOutcomeV1
import uniffi.upspa_mobile_ffi.StudySnapshotV1
import uniffi.upspa_mobile_ffi.StudyStorageEffectV1
import uniffi.upspa_mobile_ffi.StudyStorageReplyV1
import uniffi.upspa_mobile_ffi.StudyStorageV1
import uniffi.upspa_mobile_ffi.studyExecuteV1

/** Exercises the generated JNA callback with the real Rust workflow and synthetic inputs. */
class StudyContractTest {
    @Test
    fun signupAndRotationGoThroughTheStorageCallback() {
        val origin = "https://study-fixture.upspa.invalid"
        val master = SecretBytes("fixture master old".encodeToByteArray())
        val newMaster = SecretBytes("fixture master new".encodeToByteArray())
        try {
            CallbackStorage().use { storage ->
                assertEquals(
                    StudyOutcomeV1.Status(initialized = false, exactRecordsEnabled = false),
                    storage.run(StudyCommandV1.Status),
                )
                assertEquals(StudyOutcomeV1.Updated, storage.run(StudyCommandV1.Setup(master, master)))
                val input = StudyAccountInputV1(
                    enrolledOrigin = origin,
                    accountId = "participant@example.invalid",
                    important = true,
                    policy = NormalizedPasswordPolicy(
                        minLen = 20u,
                        maxLen = 32u,
                        requireUpper = true,
                        requireLower = true,
                        requireDigit = true,
                        requireSymbol = true,
                        allowedSymbols = "!@#$%^&*",
                        forbidWhitespace = true,
                        forbiddenSubstrings = emptyList(),
                    ),
                )
                assertEquals(StudyOutcomeV1.Updated, storage.run(StudyCommandV1.PrepareSignup(master, input)))
                val pending = storage.account(master)
                assertTrue(pending.pending)
                assertFalse(pending.confirmable)
                val signup = StudyCommandV1.Fill(master, origin, pending.reference, StudyFormV1.SIGN_UP)

                storage.rejectCommit = true
                val rejected = storage.run(signup)
                try {
                    assertEquals(
                        StudyFailureV1.STORAGE_CONFLICT,
                        (rejected as? StudyOutcomeV1.Rejected)?.reason,
                    )
                } finally {
                    // Keep any unexpected value out of the assertion and clear its buffer.
                    (rejected as? StudyOutcomeV1.Filled)?.value?.bytes?.fill(0)
                }
                storage.rejectCommit = false
                val offered = storage.fill(signup)
                try {
                    val confirmable = storage.account(master)
                    assertTrue(confirmable.confirmable)
                    assertEquals(
                        StudyOutcomeV1.Updated,
                        storage.run(StudyCommandV1.ConfirmSignup(master, confirmable.reference)),
                    )
                    val saved = storage.account(master)
                    assertFalse(saved.pending)
                    assertEquals(
                        StudyOutcomeV1.Updated,
                        storage.run(StudyCommandV1.RotateMaster(master, newMaster, newMaster)),
                    )
                    assertEquals(
                        StudyOutcomeV1.Rejected(StudyFailureV1.WRONG_MASTER),
                        storage.run(StudyCommandV1.ListAccounts(master)),
                    )
                    assertEquals(saved.reference, storage.account(newMaster).reference)
                    val fill = storage.fill(
                        StudyCommandV1.Fill(newMaster, origin, saved.reference, StudyFormV1.SIGN_IN),
                    )
                    try {
                        assertTrue("site value must survive master rotation", fill.contentEquals(offered))
                    } finally {
                        fill.fill(0)
                    }
                } finally {
                    offered.fill(0)
                }
            }
        } finally {
            master.bytes.fill(0)
            newMaster.bytes.fill(0)
        }
    }

    private class CallbackStorage : StudyStorageV1, AutoCloseable {
        private var snapshot: StudySnapshotV1? = null
        private val borrowed = mutableListOf<ByteArray>()
        var rejectCommit = false

        override fun apply(effect: StudyStorageEffectV1): StudyStorageReplyV1 = when (effect) {
            StudyStorageEffectV1.Read -> StudyStorageReplyV1.Loaded(
                snapshot?.let { stored ->
                    val payload = stored.payload.bytes.copyOf().also { borrowed.add(it) }
                    StudySnapshotV1(stored.revision, SecretBytes(payload))
                },
            )
            is StudyStorageEffectV1.Commit -> try {
                val current = snapshot?.revision
                if (rejectCommit || effect.expectedRevision != current ||
                    effect.next.revision != (current ?: 0uL) + 1uL
                ) {
                    StudyStorageReplyV1.Conflict
                } else {
                    val payload = effect.next.payload.bytes.copyOf()
                    snapshot?.payload?.bytes?.fill(0)
                    snapshot = StudySnapshotV1(effect.next.revision, SecretBytes(payload))
                    StudyStorageReplyV1.Committed
                }
            } finally {
                effect.next.payload.bytes.fill(0)
            }
        }

        fun run(command: StudyCommandV1): StudyOutcomeV1 = try {
            studyExecuteV1(this, command)
        } finally {
            // UniFFI lowers callback replies after apply() returns.
            borrowed.forEach { it.fill(0) }
            borrowed.clear()
        }

        fun account(master: SecretBytes): StudyAccountV1 {
            val result = run(StudyCommandV1.ListAccounts(master))
            check(result is StudyOutcomeV1.Accounts) { "could not unlock study account" }
            return result.accounts.single()
        }

        fun fill(command: StudyCommandV1.Fill): ByteArray {
            val result = run(command)
            check(result is StudyOutcomeV1.Filled) { "expected a study fill" }
            return checkNotNull(result.value?.bytes)
        }

        override fun close() {
            snapshot?.payload?.bytes?.fill(0)
            snapshot = null
        }
    }
}
