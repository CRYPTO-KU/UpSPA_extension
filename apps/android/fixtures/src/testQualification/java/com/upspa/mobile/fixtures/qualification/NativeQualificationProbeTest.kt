package com.upspa.mobile.fixtures.qualification

import android.text.InputType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
        assertEquals("phone", nativeInputType(InputType.TYPE_CLASS_PHONE))
        assertEquals("other", nativeInputType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD))
    }

    @Test
    fun probesOnlyTheNamedPublisherPackages() {
        assertEquals(NativeQualificationCandidate.ZOOM, nativeQualificationCandidate("us.zoom.videomeetings"))
        assertEquals(NativeQualificationCandidate.DROPBOX, nativeQualificationCandidate("com.dropbox.android"))
        assertEquals(NativeQualificationCandidate.SPOTIFY, nativeQualificationCandidate("com.spotify.music"))
        assertEquals(NativeQualificationCandidate.INSTAGRAM, nativeQualificationCandidate("com.instagram.android"))
        assertNull(nativeQualificationCandidate(null))
        assertNull(nativeQualificationCandidate("com.spotify.music.debug"))
        assertNull(nativeQualificationCandidate("com.instagram.lite"))
    }

    @Test
    fun requiresOnePublishedCurrentSignerForTheCandidate() {
        val spotify = "6505b181933344f93893d586e399b94616183f04349cb572a9e81a3335e28ffd"
        val instagram = "5f3e50f435583c9ae626302a71f7340044087a7e2c60adacfc254205a993e305"
        val otherInstagram = "3a10c50c18ba937506c2875e9047be74f8fd8b86fae2ff9feaa50a81fcb4c014"
        assertTrue(NativeQualificationCandidate.SPOTIFY.acceptsSigners(listOf(spotify)))
        assertTrue(NativeQualificationCandidate.INSTAGRAM.acceptsSigners(listOf(instagram)))
        assertTrue(NativeQualificationCandidate.INSTAGRAM.acceptsSigners(listOf(otherInstagram)))
        assertFalse(NativeQualificationCandidate.SPOTIFY.acceptsSigners(listOf(instagram)))
        assertFalse(NativeQualificationCandidate.INSTAGRAM.acceptsSigners(listOf(instagram, otherInstagram)))
        assertFalse(NativeQualificationCandidate.INSTAGRAM.acceptsSigners(emptyList()))
    }

    @Test
    fun checksTheDropboxSignerAndNamedLoginActivitiesBeforeInspectingTheForm() {
        val candidate = NativeQualificationCandidate.DROPBOX
        val signer = "3467b909be2a577043bb77406388320df882276c937d09689c4d894193984c01"
        val otherSigner = "6505b181933344f93893d586e399b94616183f04349cb572a9e81a3335e28ffd"

        assertTrue(candidate.acceptsActivity("com.dropbox.dbapp.auth.login.DbappLoginActivity"))
        assertTrue(candidate.acceptsActivity("com.dropbox.dbapp.auth.login.DbappLoginModalActivity"))
        assertFalse(candidate.acceptsActivity("com.dropbox.dbapp.auth.login.email.LoginViaEmailActivity"))
        assertTrue(candidate.acceptsSigners(listOf(signer)))
        assertFalse(candidate.acceptsSigners(listOf(otherSigner)))
        assertFalse(candidate.acceptsSigners(listOf(signer, otherSigner)))
    }

    @Test
    fun checksTheZoomPublisherSignerAndNamedActivitiesBeforeInspectingTheForm() {
        val candidate = NativeQualificationCandidate.ZOOM
        val signer = "60b75724b34686e52bde944969de120f16bd6d959788d54384494caedd4e445d"
        val otherSigner = "6505b181933344f93893d586e399b94616183f04349cb572a9e81a3335e28ffd"

        assertTrue(candidate.acceptsActivity("com.zipow.videobox.LoginActivity"))
        assertTrue(candidate.acceptsActivity("com.zipow.videobox.SignupActivity"))
        assertFalse(candidate.acceptsActivity("com.zipow.videobox.LauncherActivity"))
        assertTrue(candidate.acceptsSigners(listOf(signer)))
        assertFalse(candidate.acceptsSigners(listOf(otherSigner)))
        assertFalse(candidate.acceptsSigners(listOf(signer, otherSigner)))
        assertFalse(candidate.acceptsSigners(emptyList()))
    }

    @Test
    fun reportsOnlyShortIdentifiersMatchingTheInstalledResource() {
        assertEquals("password_input", safeCompiledNativeId("password_input", "password_input"))
        assertEquals("other", safeCompiledNativeId("runtime_id", "password_input"))
        assertEquals("other", safeCompiledNativeId(null, "password_input"))
        assertEquals("other", safeCompiledNativeId("bad\nname", "bad\nname"))
        val overlong = "x".repeat(65)
        assertEquals("other", safeCompiledNativeId(overlong, overlong))
    }
}
