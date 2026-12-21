package com.upspa.mobile.study

import com.upspa.mobile.study.StudyWebsiteAction.PASSWORD_SETTINGS
import com.upspa.mobile.study.StudyWebsiteAction.SIGN_IN
import com.upspa.mobile.study.StudyWebsiteAction.SIGN_UP
import java.net.URI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StudyWebsitesTest {
    @Test
    fun `directory covers the 31 website IDs exactly once`() {
        val expected = setOf(
            "google", "apple", "facebook", "instagram", "overleaf", "linkedin", "github",
            "n11", "biletinial", "stackoverflow", "reddit", "discord", "zoom", "dropbox",
            "box", "adobe", "spotify", "netflix", "amazon", "ebay", "dr", "proton",
            "wordpress", "edevlet", "quora", "steam", "epicgames", "asana",
            "figma", "pinterest", "uber",
        )
        assertEquals(expected, studyWebsites.map { it.id }.toSet())
        assertEquals(expected.size, studyWebsites.size)
        assertEquals(30, studyWebsites.count { it.urlFor(SIGN_IN) != null })
        assertEquals(27, studyWebsites.count { it.urlFor(SIGN_UP) != null })
        assertEquals(26, studyWebsites.count { it.urlFor(PASSWORD_SETTINGS) != null })
    }

    @Test
    fun `new Chrome sign-in routes do not offer unverified signup or settings`() {
        val routes = mapOf(
            "figma" to "https://www.figma.com/login",
            "pinterest" to "https://www.pinterest.com/login/",
            "uber" to "https://account.uber.com/",
        )
        for ((id, route) in routes) {
            assertEquals(route, studyWebsiteUrl(id, SIGN_IN))
            assertNull(studyWebsiteUrl(id, SIGN_UP))
            assertNull(studyWebsiteUrl(id, PASSWORD_SETTINGS))
        }
    }

    @Test
    fun `every available action opens a fixed HTTPS destination`() {
        studyWebsites.forEach { website ->
            StudyWebsiteAction.entries.forEach { action ->
                website.urlFor(action)?.let { destination ->
                    val url = URI(destination)
                    assertEquals("https", url.scheme)
                    assertNotNull(url.host)
                    assertNull(url.userInfo)
                    assertFalse(destination.contains('*'))
                    assertEquals(destination, studyWebsiteUrl(website.id, action))
                }
            }
        }
    }

    @Test
    fun `detection only and unknown IDs cannot launch`() {
        val detectionOnly = studyWebsites.filter { it.detectionOnly }
        assertEquals(listOf("edevlet"), detectionOnly.map { it.id })
        StudyWebsiteAction.entries.forEach { action ->
            assertNull(studyWebsiteUrl("edevlet", action))
            assertNull(studyWebsiteUrl("https://www.overleaf.com/login", action))
            assertNull(studyWebsiteUrl("OVERLEAF", action))
        }
        assertNull(studyWebsiteUrl("n11", PASSWORD_SETTINGS))
    }

    @Test
    fun `service steps preserve the registry's distinct destinations`() {
        assertEquals("https://www.dr.com.tr/uyeol", studyWebsiteUrl("dr", SIGN_UP))
        assertEquals("https://www.overleaf.com/login", studyWebsiteUrl("overleaf", SIGN_IN))
        assertEquals("https://accounts.google.com/signin", studyWebsiteUrl("google", SIGN_IN))
        assertEquals("https://myaccount.google.com/signinoptions/password", studyWebsiteUrl("google", PASSWORD_SETTINGS))
        assertEquals("https://accounts.spotify.com/login", studyWebsiteUrl("spotify", SIGN_IN))
        assertEquals("https://www.spotify.com/signup", studyWebsiteUrl("spotify", SIGN_UP))
        assertEquals("https://signup.ebay.com/pa/crte", studyWebsiteUrl("ebay", SIGN_UP))
        assertEquals("https://www.quora.com/login", studyWebsiteUrl("quora", SIGN_IN))
        assertEquals("https://asana.com/create-account", studyWebsiteUrl("asana", SIGN_UP))
    }

    @Test
    fun `Gmail exact import keeps the Google sign-in origin and entered account identity`() {
        val entered = "Study.Participant@example.invalid"
        val imported = StudyImportDestination.GOOGLE_ACCOUNT.account(entered, important = false)
        assertEquals("https://accounts.google.com", imported.enrolledOrigin)
        assertEquals(entered, imported.accountId)
        assertFalse(imported.important)
        assertEquals(
            URI(checkNotNull(studyWebsiteUrl("google", SIGN_IN))).host,
            URI(imported.enrolledOrigin).host,
        )
        assertEquals(
            "https://study-fixture.upspa.invalid",
            StudyImportDestination.FIXTURE.account(entered, important = true).enrolledOrigin,
        )
    }

    @Test
    fun `launch keeps route fragments and registration query parameters`() {
        assertEquals("https://auth.services.adobe.com/en_US/deeplink.html#/signin", studyWebsiteUrl("adobe", SIGN_IN))
        assertEquals("https://biletinial.com/tr-tr/WebLogin/Register?lang=tr", studyWebsiteUrl("biletinial", SIGN_UP))
        assertEquals("https://account.box.com/signup/n/personal?tc=annual", studyWebsiteUrl("box", SIGN_UP))
    }

    @Test
    fun `Adobe signup opens the publisher entry with the verified account creation action`() {
        assertEquals("https://acrobat.adobe.com/", studyWebsiteUrl("adobe", SIGN_UP))
    }

    @Test
    fun `Amazon sign-in and signup use the publisher page with both account form choices`() {
        assertEquals("https://kdp.amazon.com/signup", studyWebsiteUrl("amazon", SIGN_UP))
        assertEquals("https://kdp.amazon.com/signup", studyWebsiteUrl("amazon", SIGN_IN))
        assertEquals(
            "Choose Sign in with your Amazon login on the KDP page, then tap the password field to use UpSPA.",
            studyWebsites.single { it.id == "amazon" }.signInInstructions,
        )
    }

    @Test
    fun `LinkedIn sign in opens its qualified password form`() {
        assertEquals("https://www.linkedin.com/uas/connect/user-signin", studyWebsiteUrl("linkedin", SIGN_IN))
        assertEquals("https://www.linkedin.com/signup", studyWebsiteUrl("linkedin", SIGN_UP))
    }

    @Test
    fun `Apple sign in opens the Apple Developer entry without changing signup or settings`() {
        val apple = studyWebsites.single { it.id == "apple" }
        assertEquals("https://developer.apple.com/account", apple.urlFor(SIGN_IN))
        assertEquals("https://account.apple.com/account", apple.urlFor(SIGN_UP))
        assertEquals("https://account.apple.com/account/manage", apple.urlFor(PASSWORD_SETTINGS))
        assertEquals("Sign in with your Apple Account on Apple Developer.", apple.signInInstructions)
    }

    @Test
    fun `Box sign in opens its qualified paired form`() {
        assertEquals("https://account.box.com/login/popup", studyWebsiteUrl("box", SIGN_IN))
        assertEquals("https://account.box.com/signup/n/personal?tc=annual", studyWebsiteUrl("box", SIGN_UP))
    }

    @Test
    fun `Netflix signup opens the qualified public registration sequence`() {
        assertEquals("https://www.netflix.com/signup/regform", studyWebsiteUrl("netflix", SIGN_UP))
        assertEquals("https://www.netflix.com/login", studyWebsiteUrl("netflix", SIGN_IN))
    }

    @Test
    fun `GitHub signup starts where GitHub publishes its create an account link`() {
        assertEquals("https://github.com/login", studyWebsiteUrl("github", SIGN_UP))
    }

    @Test
    fun `Epic Games signup starts from the guided registration entry`() {
        val epicGames = studyWebsites.single { it.id == "epicgames" }
        assertEquals("https://www.epicgames.com/id/login", studyWebsiteUrl(epicGames.id, SIGN_UP))
        assertEquals(
            "Choose Sign Up, complete the age check, then choose Continue with email.",
            epicGames.signupInstructions,
        )
    }

    @Test
    fun `WordPress signup guides email verification and keeps password routes separate`() {
        val wordPress = studyWebsites.single { it.id == "wordpress" }
        assertEquals("https://wordpress.com/start/account/user/", studyWebsiteUrl(wordPress.id, SIGN_UP))
        assertEquals(
            "Confirm your email on WordPress.com. Then open account settings in Chrome and set your WordPress password there.",
            wordPress.signupInstructions,
        )
        assertEquals("https://wordpress.com/log-in", studyWebsiteUrl(wordPress.id, SIGN_IN))
        assertEquals(
            "Continue with your username or email. Confirm the same saved account in UpSPA on the password screen.",
            wordPress.signInInstructions,
        )
        assertEquals("https://my.wordpress.com/me/security/password", studyWebsiteUrl(wordPress.id, PASSWORD_SETTINGS))
    }

    @Test
    fun `Zoom guides Basic signup separately from returning account confirmation`() {
        val zoom = studyWebsites.single { it.id == "zoom" }
        assertEquals("https://zoom.us/signup", zoom.urlFor(SIGN_UP))
        assertEquals(
            "Turn on Desktop site in Chrome and reopen Zoom Basic signup. " +
                "After verifying your email, tap the new password field to use UpSPA.",
            zoom.signupInstructions,
        )
        assertEquals("https://zoom.us/signin", zoom.urlFor(SIGN_IN))
        assertEquals(
            "Continue with your email. In UpSPA, confirm the same saved email on the password screen.",
            zoom.signInInstructions,
        )
    }

    @Test
    fun `desktop site guidance is limited to qualified desktop routes`() {
        val google = studyWebsites.single { it.id == "google" }
        assertEquals(
            "Turn on Desktop site in Chrome, reopen signup, then tap the Confirm password field to show UpSPA.",
            google.signupInstructions,
        )
        assertEquals(
            setOf("facebook", "google", "instagram", "linkedin", "zoom"),
            studyWebsites.filter { it.signupRequiresDesktop }.map { it.id }.toSet(),
        )
        assertEquals(
            setOf("facebook"),
            studyWebsites.filter { it.signInRequiresDesktop }.map { it.id }.toSet(),
        )
    }
}
