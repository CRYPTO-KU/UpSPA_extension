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
    private val virtualEmailField = FieldClassifier.Field(
        null, "android.widget.EditText", listOf("emailAddress"), null, false, "", Role.EMAIL, 1,
    )
    private val zoomEmail = FieldClassifier.Field(null, "inputView", emptyList(), null, false, "", Role.EMAIL, 2)

    @Test
    fun `the measured native layouts authorize only their enrolled identifiers`() {
        val spotify = checkNotNull(spotify(virtualEmailField))
        val zoom = checkNotNull(zoom(zoomEmail))
        val dropbox = checkNotNull(dropbox(virtualEmailField))

        assertEquals(StudyDestination("https://accounts.spotify.com", StudyFillPurpose.IDENTIFIER_ONLY), spotify.destination)
        assertEquals(StudyDestination("https://zoom.us", StudyFillPurpose.IDENTIFIER_ONLY), zoom.destination)
        assertEquals(StudyDestination("https://www.dropbox.com", StudyFillPurpose.IDENTIFIER_ONLY), dropbox.destination)
        assertEquals(listOf(virtualEmailField), spotify.classified.fillable)
        assertEquals(listOf(zoomEmail), zoom.classified.fillable)
        assertEquals(listOf(virtualEmailField), dropbox.classified.fillable)
    }

    @Test
    fun `Dropbox only qualifies its observed native email tree`() {
        assertNull(dropbox(virtualEmailField, treeSize = null))
        assertNull(dropbox(virtualEmailField, treeSize = 8))
        assertNull(dropbox(virtualEmailField, exactLayout = false))
        assertNull(dropbox(virtualEmailField.copy(debugKey = "sso_email_text_view")))
        assertNull(dropbox(virtualEmailField.copy(hints = listOf("newUsername"))))
    }

    @Test
    fun `a different view focus layout or role is refused`() {
        val wrongSpotifyFields = listOf(
            virtualEmailField.copy(debugKey = "username_text"), virtualEmailField.copy(hints = listOf("emailAddress", "password")),
            virtualEmailField.copy(passwordInput = true), virtualEmailField.copy(htmlAutocomplete = "email"),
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
        assertNull(recipe.matchIdentifier(correct.copy(fields = listOf(zoomEmail, virtualEmailField)),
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

    private fun dropbox(field: FieldClassifier.Field, treeSize: Int? = 7, exactLayout: Boolean = true) =
        NativeStudyIdentifier.DROPBOX.matchIdentifier(
            FieldClassifier.Result(listOf(field), ScreenIntent.LOGIN), "android.widget.EditText",
            InputType.TYPE_NULL, View.IMPORTANT_FOR_AUTOFILL_AUTO, focused = true,
            exactCompiledLayout = exactLayout, actualTreeSize = treeSize,
        )
}
