package com.upspa.mobile.fixtures

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyStagedSignInTest {
    @Test
    fun `live evidence is restricted to bounded synthetic account addresses`() {
        assertTrue(isSyntheticStagedAccount("test+one@example.invalid"))
        assertTrue(isSyntheticStagedAccount("Test.Two@accounts.example.invalid"))
        for (identifier in listOf(
            "test@example.org",
            "test@example.invalid.example.org",
            " test@example.invalid",
            "test@example.invalid\n",
            "test\u202e@example.invalid",
            "test|other@example.invalid",
            "${"a".repeat(65)}@example.invalid",
            "test@${"a".repeat(310)}.invalid",
        )) {
            assertFalse(isSyntheticStagedAccount(identifier))
        }
    }
}
