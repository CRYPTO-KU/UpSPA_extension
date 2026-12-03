package com.upspa.mobile.fixtures.qualification

import android.text.InputType
import org.junit.Assert.assertEquals
import org.junit.Test

class NativeQualificationProbeTest {
    @Test
    fun recordsNativeTextTypesWithoutPromotingAnUnknownInput() {
        val text = InputType.TYPE_CLASS_TEXT
        assertEquals("text", nativeInputType(text))
        assertEquals("email", nativeInputType(text or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS))
        assertEquals(
            "password",
            nativeInputType(text or InputType.TYPE_TEXT_VARIATION_PASSWORD or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS),
        )
        assertEquals("visible-password", nativeInputType(text or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD))
        assertEquals("other", nativeInputType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD))
    }
}
