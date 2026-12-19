package com.upspa.mobile.study

import java.io.IOException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import uniffi.upspa_mobile_ffi.SecretBytes
import uniffi.upspa_mobile_ffi.StudySnapshotV1
import uniffi.upspa_mobile_ffi.StudyStorageEffectV1 as Effect
import uniffi.upspa_mobile_ffi.StudyStorageReplyV1 as Reply

class StudySnapshotFileTest {
    @get:Rule val folder = TemporaryFolder()
    private val fixtureKey = createKey()

    private fun createKey(): SecretKey = KeyGenerator.getInstance("AES")
        .apply { init(256) }
        .generateKey()

    private fun open(key: SecretKey = fixtureKey) = StudySnapshotFile(folder.root, { key }, {})

    private fun commit(expected: ULong?, next: ULong, payload: ByteArray): Reply =
        open().use { it.apply(Effect.Commit(expected, StudySnapshotV1(next, SecretBytes(payload)))) }

    @Test fun compareAndSwapSurvivesReopen() {
        val initial = "synthetic profile fixture".encodeToByteArray()
        val latest = "synthetic replacement state".encodeToByteArray()
        open().use { assertNull((it.apply(Effect.Read) as Reply.Loaded).snapshot) }
        val initialOwned = initial.copyOf()
        assertEquals(Reply.Committed, commit(null, 1uL, initialOwned))
        assertArrayEquals(ByteArray(initial.size), initialOwned)
        assertEquals(Reply.Conflict, commit(null, 1uL, latest.copyOf()))
        assertEquals(Reply.Unavailable, commit(1uL, 9uL, latest.copyOf()))
        assertEquals(Reply.Committed, commit(1uL, 2uL, latest.copyOf()))
        open().use {
            val loaded = (it.apply(Effect.Read) as Reply.Loaded).snapshot!!
            assertEquals(2uL, loaded.revision)
            assertArrayEquals(latest, loaded.payload.bytes)
            it.close()
            assertArrayEquals(ByteArray(latest.size), loaded.payload.bytes)
        }
        val sealed = folder.root.resolve("study-profile.v1").readBytes()
        assertFalse(sealed.decodeToString().contains(latest.decodeToString()))
    }

    @Test fun orphanedStagingFileDoesNotReplaceCommittedState() {
        val value = byteArrayOf(3, 1, 4)
        assertEquals(Reply.Committed, commit(null, 1uL, value.copyOf()))
        folder.root.resolve("study-profile.v1.new").writeBytes(byteArrayOf(5, 9))
        open().use {
            val loaded = (it.apply(Effect.Read) as Reply.Loaded).snapshot!!
            assertEquals(1uL, loaded.revision)
            assertArrayEquals(value, loaded.payload.bytes)
        }
    }

    @Test fun readFailsOnKeyLossOrModifiedRevision() {
        assertEquals(Reply.Committed, commit(null, 1uL, byteArrayOf(1)))
        open(createKey()).use { assertEquals(Reply.Unavailable, it.apply(Effect.Read)) }
        val snapshot = folder.root.resolve("study-profile.v1")
        val bytes = snapshot.readBytes()
        bytes[11] = 2
        snapshot.writeBytes(bytes)
        open().use { assertEquals(Reply.Unavailable, it.apply(Effect.Read)) }
    }

    @Test fun failureAfterRenameDoesNotAcknowledgeTheCommit() {
        StudySnapshotFile(folder.root, { fixtureKey }, { throw IOException() }).use {
            assertEquals(
                Reply.Unavailable,
                it.apply(Effect.Commit(null, StudySnapshotV1(1uL, SecretBytes(byteArrayOf(1))))),
            )
        }
        open().use { assertEquals(1uL, (it.apply(Effect.Read) as Reply.Loaded).snapshot?.revision) }
        assertEquals(Reply.Conflict, commit(null, 1uL, byteArrayOf(2)))
    }
}
