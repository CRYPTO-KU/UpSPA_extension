package com.upspa.mobile.study

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StudyExactInputTest {
    @Test
    fun preservesWhitespaceAndUnicodeWithoutNormalization() {
        val value = "  e\u0301🧪 !  "
        val encoded = checkNotNull(encodeExactStudyValue(value))
        try {
            assertArrayEquals(value.encodeToByteArray(), encoded.bytes)
        } finally {
            encoded.bytes.fill(0)
        }
    }

    @Test
    fun rejectsMalformedOrOutOfBoundsInput() {
        assertNull(encodeExactStudyValue("bad\uD800"))
        assertNull(encodeExactStudyValue(""))
        assertNull(encodeExactStudyValue("é".repeat(513)))
        val atLimit = encodeExactStudyValue("é".repeat(512))
        assertNotNull(atLimit)
        atLimit?.bytes?.fill(0)
    }
}
