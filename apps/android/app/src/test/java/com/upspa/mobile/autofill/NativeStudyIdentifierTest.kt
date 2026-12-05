package com.upspa.mobile.autofill

import android.text.InputType
import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role
import com.upspa.mobile.autofill.FieldClassifier.ScreenIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeStudyIdentifierTest {
    private val spotifyEmail = FieldClassifier.Field(
        null, "android.widget.EditText", listOf("emailAddress"), null, false, "", Role.EMAIL, 1,
    )
    private val zoomEmail = FieldClassifier.Field(null, "inputView", emptyList(), null, false, "", Role.EMAIL, 2)

    @Test
    fun `the two measured native layouts authorize only their enrolled identifiers`() {
        val spotify = checkNotNull(spotify(spotifyEmail))
        val zoom = checkNotNull(zoom(zoomEmail))

        assertEquals(StudyDestination("https://accounts.spotify.com", StudyFillPurpose.IDENTIFIER_ONLY), spotify.destination)
        assertEquals(StudyDestination("https://zoom.us", StudyFillPurpose.IDENTIFIER_ONLY), zoom.destination)
        assertEquals(listOf(spotifyEmail), spotify.classified.fillable)
        assertEquals(listOf(zoomEmail), zoom.classified.fillable)
    }

    @Test
    fun `a different view focus layout or role is refused`() {
        val wrongSpotifyFields = listOf(
            spotifyEmail.copy(debugKey = "username_text"), spotifyEmail.copy(hints = listOf("emailAddress", "password")),
            spotifyEmail.copy(passwordInput = true), spotifyEmail.copy(htmlAutocomplete = "email"),
        )
        for (field in wrongSpotifyFields) assertNull(spotify(field))

        val recipe = NativeStudyIdentifier.ZOOM
        val correct = FieldClassifier.Result(listOf(zoomEmail), ScreenIntent.LOGIN)
        assertNull(recipe.matchIdentifier(correct, "android.widget.EditText", InputType.TYPE_CLASS_TEXT,
            View.IMPORTANT_FOR_AUTOFILL_YES, focused = false, exactCompiledLayout = true))
        assertNull(recipe.matchIdentifier(correct, "android.widget.EditText", InputType.TYPE_CLASS_TEXT,
            View.IMPORTANT_FOR_AUTOFILL_YES, focused = true, exactCompiledLayout = false))
        assertNull(recipe.matchIdentifier(correct, "android.widget.EditText", InputType.TYPE_CLASS_PHONE,
            View.IMPORTANT_FOR_AUTOFILL_YES, focused = true, exactCompiledLayout = true))
        assertNull(zoom(zoomEmail.copy(role = Role.USERNAME)))
        assertNull(zoom(zoomEmail.copy(tier = 1)))
        assertNull(zoom(zoomEmail.copy(debugKey = "txtPassword")))
        assertNull(recipe.matchIdentifier(correct.copy(fields = listOf(zoomEmail, spotifyEmail)),
            "android.widget.EditText", InputType.TYPE_CLASS_TEXT, View.IMPORTANT_FOR_AUTOFILL_YES,
            focused = true, exactCompiledLayout = true))
    }

    @Test
    fun `only the exact installed packages versions and current signers qualify`() {
        val releases = listOf(
            NativeStudyIdentifier.SPOTIFY to Triple(SPOTIFY_PACKAGE, SPOTIFY_VERSION, SPOTIFY_SIGNER),
            NativeStudyIdentifier.ZOOM to Triple(ZOOM_PACKAGE, ZOOM_VERSION, ZOOM_SIGNER),
        )
        for ((recipe, release) in releases) {
            val (packageName, version, signer) = release
            assertTrue(recipe.matchesInstallation(packageName, version, signer))
            assertFalse(recipe.matchesInstallation("$packageName.beta", version, signer))
            assertFalse(recipe.matchesInstallation(packageName, version + 1, signer))
            assertFalse(recipe.matchesInstallation(packageName, version, null))
            assertFalse(recipe.matchesInstallation(packageName, version, "ab".repeat(32)))
        }
    }

    private fun spotify(field: FieldClassifier.Field) = NativeStudyIdentifier.SPOTIFY.matchIdentifier(
        FieldClassifier.Result(listOf(field), ScreenIntent.LOGIN), "android.widget.EditText",
        InputType.TYPE_NULL, View.IMPORTANT_FOR_AUTOFILL_AUTO, focused = true, exactCompiledLayout = true,
    )

    private fun zoom(field: FieldClassifier.Field) = NativeStudyIdentifier.ZOOM.matchIdentifier(
        FieldClassifier.Result(listOf(field), ScreenIntent.LOGIN), "android.widget.EditText",
        InputType.TYPE_CLASS_TEXT, View.IMPORTANT_FOR_AUTOFILL_YES, focused = true, exactCompiledLayout = true,
    )
}
