package com.upspa.mobile.study

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.system.Os
import android.system.OsConstants
import com.upspa.mobile.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import uniffi.upspa_mobile_ffi.SecretBytes
import uniffi.upspa_mobile_ffi.StudyCommandV1
import uniffi.upspa_mobile_ffi.StudyFailureV1
import uniffi.upspa_mobile_ffi.StudyOutcomeV1
import uniffi.upspa_mobile_ffi.StudySnapshotV1
import uniffi.upspa_mobile_ffi.StudyStorageEffectV1
import uniffi.upspa_mobile_ffi.StudyStorageReplyV1
import uniffi.upspa_mobile_ffi.StudyStorageV1
import uniffi.upspa_mobile_ffi.studyExecuteV1

private val studyExecutionLock = Any()

internal fun studyExecute(context: Context, command: StudyCommandV1): StudyOutcomeV1 =
    synchronized(studyExecutionLock) {
        if (!BuildConfig.STUDY_BUILD) return@synchronized unavailable()
        try {
            StudySnapshotFile(context.noBackupFilesDir, ::studyKey, ::syncDirectory).use { storage ->
                studyExecuteV1(storage, command)
            }
        } catch (_: LinkageError) {
            unavailable()
        } catch (_: Exception) {
            unavailable()
        }
    }

private fun unavailable(): StudyOutcomeV1 =
    StudyOutcomeV1.Rejected(StudyFailureV1.STORAGE_UNAVAILABLE)

private const val KEY_ALIAS = "com.upspa.mobile.study.snapshot.v1"

private fun studyKey(create: Boolean): SecretKey {
    val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    val existing = store.getKey(KEY_ALIAS, null)
    if (existing != null) return existing as SecretKey
    check(create)
    val spec = KeyGenParameterSpec.Builder(
        KEY_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
    ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .setRandomizedEncryptionRequired(true)
        .build()
    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        .apply { init(spec) }
        .generateKey()
}

private fun syncDirectory(directory: File) {
    val descriptor = Os.open(directory.absolutePath, OsConstants.O_RDONLY, 0)
    try {
        Os.fsync(descriptor)
    } finally {
        Os.close(descriptor)
    }
}

// All calls from the app run under studyExecutionLock. The callback is scoped to one Rust command.
internal class StudySnapshotFile(
    private val directory: File,
    private val key: (create: Boolean) -> SecretKey,
    private val syncDirectory: (File) -> Unit,
) : StudyStorageV1, AutoCloseable {
    private val snapshot = directory.resolve("study-profile.v1")
    private val temporary = directory.resolve("study-profile.v1.new")
    private var loaded: StudySnapshotV1? = null

    override fun apply(effect: StudyStorageEffectV1): StudyStorageReplyV1 = try {
        when (effect) {
            StudyStorageEffectV1.Read -> {
                close()
                loaded = read()
                StudyStorageReplyV1.Loaded(loaded)
            }
            is StudyStorageEffectV1.Commit -> commit(effect.expectedRevision, effect.next)
        }
    } catch (_: Exception) {
        StudyStorageReplyV1.Unavailable
    }

    override fun close() {
        loaded?.payload?.bytes?.fill(0)
        loaded = null
    }

    private fun read(): StudySnapshotV1? {
        if (Files.notExists(snapshot.toPath())) return null
        val size = Files.size(snapshot.toPath())
        require(size in (HEADER_BYTES + TAG_BYTES + 1L)..(HEADER_BYTES + TAG_BYTES + MAX_PAYLOAD.toLong()))
        val data = snapshot.readBytes()
        require(data.size.toLong() == size)
        val parsed = ByteBuffer.wrap(data)
        require(parsed.int == FORMAT)
        val revision = parsed.long.toULong()
        require(revision > 0uL)
        val iv = ByteArray(IV_BYTES).also { parsed.get(it) }
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.DECRYPT_MODE, key(false), GCMParameterSpec(TAG_BYTES * 8, iv))
        cipher.updateAAD(data, 0, HEADER_BYTES)
        return StudySnapshotV1(
            revision,
            SecretBytes(cipher.doFinal(data, HEADER_BYTES, data.size - HEADER_BYTES)),
        )
    }

    private fun commit(expected: ULong?, next: StudySnapshotV1): StudyStorageReplyV1 {
        try {
            val current = read()
            val actual = current?.revision
            current?.payload?.bytes?.fill(0)
            if (actual != expected) return StudyStorageReplyV1.Conflict
            require(actual != ULong.MAX_VALUE && next.revision == (actual ?: 0uL) + 1uL)
            require(next.payload.bytes.size in 1..MAX_PAYLOAD)
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.ENCRYPT_MODE, key(actual == null))
            require(cipher.iv.size == IV_BYTES)
            val header = ByteBuffer.allocate(HEADER_BYTES)
                .putInt(FORMAT)
                .putLong(next.revision.toLong())
                .put(cipher.iv)
                .array()
            cipher.updateAAD(header)
            val sealed = cipher.doFinal(next.payload.bytes)
            FileOutputStream(temporary).use {
                it.write(header)
                it.write(sealed)
                it.fd.sync()
            }
            Files.move(temporary.toPath(), snapshot.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
            syncDirectory(directory)
            return StudyStorageReplyV1.Committed
        } finally {
            next.payload.bytes.fill(0)
            Files.deleteIfExists(temporary.toPath())
        }
    }

    private companion object {
        const val FORMAT = 0x55505331
        const val IV_BYTES = 12
        const val TAG_BYTES = 16
        const val HEADER_BYTES = 4 + 8 + IV_BYTES
        const val MAX_PAYLOAD = 2 * 1024 * 1024
        const val TRANSFORM = "AES/GCM/NoPadding"
    }
}
