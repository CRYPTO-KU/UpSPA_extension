package com.upspa.mobile.fixtures

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Test-site simulation. The private fixture database stores per-account salts and verifiers. */
internal class StudyFixtureAccounts(context: Context) : SQLiteOpenHelper(context, "study-fixture.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE accounts (id TEXT PRIMARY KEY NOT NULL, salt BLOB NOT NULL, verifier BLOB NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        throw SQLiteException("Unsupported fixture schema")
    }

    fun create(identifier: String, input: CharArray): Boolean {
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val verifier = deriveVerifier(input, salt)
        try {
            val row = ContentValues().apply {
                put("id", identifier)
                put("salt", salt)
                put("verifier", verifier)
            }
            return writableDatabase.insertWithOnConflict("accounts", null, row, SQLiteDatabase.CONFLICT_IGNORE) != -1L
        } finally {
            verifier.fill(0)
        }
    }

    fun verify(identifier: String, input: CharArray): Boolean {
        return readableDatabase.query(
            "accounts", arrayOf("salt", "verifier"), "id = ?", arrayOf(identifier), null, null, null,
        ).use { row ->
            if (!row.moveToFirst()) return false
            val salt = row.getBlob(0)
            val expected = row.getBlob(1)
            try {
                if (salt.size != 16 || expected.size != 32) return false
                val actual = deriveVerifier(input, salt)
                try {
                    MessageDigest.isEqual(actual, expected)
                } finally {
                    actual.fill(0)
                }
            } finally {
                expected.fill(0)
            }
        }
    }

    private fun deriveVerifier(input: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(input, salt, 600_000, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
