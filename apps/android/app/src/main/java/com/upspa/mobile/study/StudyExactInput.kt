package com.upspa.mobile.study

import java.nio.charset.CharacterCodingException
import uniffi.upspa_mobile_ffi.SecretBytes

internal fun encodeExactStudyValue(value: String): SecretBytes? {
    if (value.length !in 1..1024) return null
    val bytes = try {
        value.encodeToByteArray(throwOnInvalidSequence = true)
    } catch (_: CharacterCodingException) {
        return null
    }
    if (bytes.size !in 1..1024) {
        bytes.fill(0)
        return null
    }
    return SecretBytes(bytes)
}
