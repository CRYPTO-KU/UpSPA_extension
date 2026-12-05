package com.upspa.mobile.study

import java.net.URI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyAndroidAppsTest {
    @Test
    fun `all 25 services with official Android apps appear once`() {
        val expectedIds = setOf(
            "google", "facebook", "instagram", "linkedin", "github", "n11", "biletinial",
            "reddit", "discord", "zoom", "dropbox", "box", "adobe", "spotify", "netflix",
            "amazon", "ebay", "dr", "proton", "wordpress", "edevlet", "quora", "steam",
            "epicgames", "asana",
        )
        assertEquals(expectedIds, studyAndroidServices.map { it.id }.toSet())
        assertEquals(expectedIds.size, studyAndroidServices.size)
        assertEquals(
            setOf("apple", "overleaf", "stackoverflow"),
            studyWebsites.map { it.id }.toSet() - expectedIds,
        )
        assertEquals(
            setOf("proton", "reddit", "linkedin", "facebook"),
            studyAndroidServices.filter { it.status == StudyAndroidAppStatus.QUALIFIED_RELEASE }.map { it.id }.toSet(),
        )
        assertEquals(
            listOf("edevlet"),
            studyAndroidServices.filter { it.status == StudyAndroidAppStatus.DETECTION_ONLY }.map { it.id },
        )
        assertEquals(
            setOf("zoom", "steam", "epicgames", "spotify", "instagram", "dropbox", "quora", "n11", "dr", "biletinial", "wordpress"),
            studyAndroidServices.filter { it.status == StudyAndroidAppStatus.VERIFIED_LAUNCHER }.map { it.id }.toSet(),
        )
        assertEquals(
            listOf("github"),
            studyAndroidServices.filter { it.status == StudyAndroidAppStatus.CHROME_SIGN_IN }.map { it.id },
        )
    }

    @Test
    fun `installed app directory offers only the verified bridge from website signup to app sign-in`() {
        val offered = studyAndroidServices.filter { it.offerWebsiteSignup }
        assertEquals(
            mapOf(
                "com.facebook.katana" to "https://www.facebook.com/r.php",
                "com.linkedin.android" to "https://www.linkedin.com/signup",
                "com.github.android" to "https://github.com/login",
            ),
            offered.associate { it.releases.single().id to studyWebsiteUrl(it.id, StudyWebsiteAction.SIGN_UP) },
        )
        val websites = studyWebsites.filter { site -> offered.any { it.id == site.id } }
        assertEquals(setOf("facebook", "linkedin"), websites.filter { it.signupRequiresDesktop }.map { it.id }.toSet())
        assertTrue(websites.all { !it.signupInstructions.isNullOrBlank() })
    }

    @Test
    fun `services with multiple products or channels keep their separate publisher links`() {
        val multiReleaseServices = studyAndroidServices.filter { it.releases.size > 1 }
        val expectedReleases = mapOf(
            "adobe" to setOf("com.adobe.reader", "com.adobe.spark.post"),
            "wordpress" to setOf("com.jetpack.android", "org.wordpress.android"),
            "epicgames" to setOf("com.epicgames.ega", "epic-games-store"),
            "zoom" to setOf("us.zoom.videomeetings", "zoom-direct"),
            "steam" to setOf("com.valvesoftware.android.steam.community", "steam-direct"),
        )
        assertEquals(expectedReleases, multiReleaseServices.associate { entry ->
            entry.id to entry.releases.map { it.id }.toSet()
        })
        assertEquals(
            "https://store.epicgames.com/mobile/android",
            studyAndroidPublisherUrl("epicgames", "epic-games-store"),
        )
    }

    @Test
    fun `publisher links resolve only to catalogued HTTPS pages without extra parameters`() {
        val links = studyAndroidServices.flatMap { service ->
            service.releases.map { release -> service.id to release }
        }
        assertEquals(29, links.size)
        assertEquals(links.size, links.map { it.second.id }.toSet().size)
        for ((serviceId, release) in links) {
            assertEquals(release.publisherUrl, studyAndroidPublisherUrl(serviceId, release.id))
            val uri = URI(release.publisherUrl)
            assertEquals("https", uri.scheme)
            assertNull(uri.userInfo)
            assertNull(uri.fragment)
            assertEquals(-1, uri.port)
            val expectedLocation = when (release.id) {
                "epic-games-store" -> "https://store.epicgames.com/mobile/android"
                "zoom-direct" -> "https://support.zoom.com/hc/en/article?id=zm_kb&sysparm_article=KB0060407"
                "steam-direct" -> "https://store.steampowered.com/mobile/?show=steamapp"
                else -> "https://play.google.com/store/apps/details?id=${release.id}"
            }
            assertEquals(expectedLocation, release.publisherUrl)
        }
    }

    @Test
    fun `no publisher action for detection only unknown or mismatched selections`() {
        assertTrue(studyAndroidServices.single { it.id == "edevlet" }.releases.isEmpty())
        assertNull(studyAndroidPublisherUrl("edevlet", "tr.gov.turkiye.edevlet.kapisi"))
        assertNull(studyAndroidPublisherUrl("edevlet", "com.google.android.gm"))
        assertNull(studyAndroidPublisherUrl("n11", "com.google.android.gm"))
        assertNull(studyAndroidPublisherUrl("google", "com.google.android.gm&tracking=example"))
        assertNull(studyAndroidPublisherUrl("Overleaf", "com.google.android.gm"))
    }
}
