package com.upspa.mobile.study

import java.net.URI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyAndroidAppsTest {
    @Test
    fun `Play listing opens in Play Store before falling back to Chrome`() {
        val url = "https://play.google.com/store/apps/details?id=com.ebay.mobile"
        val attempts = mutableListOf<Pair<String, String>>()
        assertTrue(openStudyAndroidPublisher("ebay", "com.ebay.mobile") { target, app ->
            attempts.add(target to app)
            true
        })
        assertEquals(listOf(url to "com.android.vending"), attempts)

        attempts.clear()
        assertTrue(openStudyAndroidPublisher("ebay", "com.ebay.mobile") { target, app ->
            attempts.add(target to app)
            app == "com.android.chrome"
        })
        assertEquals(listOf(url to "com.android.vending", url to "com.android.chrome"), attempts)
    }

    @Test
    fun `direct publisher links use Chrome and unknown listings launch nothing`() {
        val attempts = mutableListOf<Pair<String, String>>()
        val launch: (String, String) -> Boolean = { url, app ->
            attempts.add(url to app)
            false
        }
        assertFalse(openStudyAndroidPublisher("epicgames", "epic-games-store", launch))
        assertEquals(listOf("https://store.epicgames.com/mobile/android" to "com.android.chrome"), attempts)

        attempts.clear()
        assertFalse(openStudyAndroidPublisher("epicgames", "com.ebay.mobile", launch))
        assertFalse(openStudyAndroidPublisher("edevlet", "tr.gov.turkiye.edevlet.kapisi", launch))
        assertTrue(attempts.isEmpty())
    }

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
            setOf("apple", "overleaf", "stackoverflow", "microsoft", "canva", "booking"),
            studyWebsites.map { it.id }.toSet() - expectedIds,
        )
        assertEquals(
            setOf("proton", "reddit", "linkedin", "facebook", "dropbox", "spotify", "box", "quora", "zoom", "discord", "amazon"),
            studyAndroidServices.filter { it.status == StudyAndroidAppStatus.QUALIFIED_RELEASE }.map { it.id }.toSet(),
        )
        assertEquals(
            listOf("edevlet"),
            studyAndroidServices.filter { it.status == StudyAndroidAppStatus.DETECTION_ONLY }.map { it.id },
        )
        assertEquals(
            setOf(
                "google", "instagram",
                "n11", "dr", "biletinial", "adobe", "netflix",
            ),
            studyAndroidServices.filter { it.status == StudyAndroidAppStatus.VERIFIED_LAUNCHER }.map { it.id }.toSet(),
        )
        assertEquals(
            listOf("ebay"),
            studyAndroidServices.filter { it.status == StudyAndroidAppStatus.NATIVE_SIGN_IN }.map { it.id },
        )
        assertEquals(
            listOf("github", "wordpress"),
            studyAndroidServices.filter { it.status == StudyAndroidAppStatus.CHROME_SIGN_IN }.map { it.id },
        )
        assertEquals(
            listOf("epicgames", "asana"),
            studyAndroidServices.filter { it.status == StudyAndroidAppStatus.CHROME_SIGN_UP_AND_SIGN_IN }.map { it.id },
        )
        assertEquals(
            listOf("steam"),
            studyAndroidServices.filter { it.status == StudyAndroidAppStatus.CHROME_SIGN_IN_VIA_STORE }.map { it.id },
        )
    }

    @Test
    fun `Android app directory opens the catalogued Chrome signup routes`() {
        val offered = studyAndroidServices.filter { StudyWebsiteAction.SIGN_UP in it.websiteActions }
        assertEquals(
            mapOf(
                "google" to "https://accounts.google.com/signup",
                "facebook" to "https://www.facebook.com/r.php",
                "linkedin" to "https://www.linkedin.com/signup",
                "github" to "https://github.com/login",
                "instagram" to "https://www.instagram.com/accounts/emailsignup/",
                "n11" to "https://www.n11.com/uye-ol",
                "biletinial" to "https://biletinial.com/tr-tr/WebLogin/Register?lang=tr",
                "reddit" to "https://www.reddit.com/register/",
                "discord" to "https://discord.com/register",
                "dr" to "https://www.dr.com.tr/uyeol",
                "epicgames" to "https://www.epicgames.com/id/login",
                "dropbox" to "https://www.dropbox.com/register",
                "box" to "https://account.box.com/signup/n/personal?tc=annual",
                "amazon" to "https://kdp.amazon.com/signup",
                "ebay" to "https://signup.ebay.com/pa/crte",
                "adobe" to "https://acrobat.adobe.com/",
                "spotify" to "https://www.spotify.com/signup",
                "netflix" to "https://www.netflix.com/signup/regform",
                "wordpress" to "https://wordpress.com/start/account/user/",
                "quora" to "https://www.quora.com/",
                "steam" to "https://store.steampowered.com/join/",
                "asana" to "https://asana.com/create-account",
            ),
            offered.associate { it.id to studyWebsiteUrl(it.id, StudyWebsiteAction.SIGN_UP) },
        )
        val websites = studyWebsites.filter { site -> offered.any { it.id == site.id } }
        assertEquals(
            setOf("google", "facebook", "instagram", "linkedin"),
            websites.filter { it.signupRequiresDesktop }.map { it.id }.toSet(),
        )
        assertEquals(
            setOf(
                "google", "epicgames", "facebook", "github", "instagram", "linkedin", "adobe", "spotify", "netflix",
                "reddit", "quora", "steam", "asana", "wordpress", "n11",
            ),
            websites.filter { !it.signupInstructions.isNullOrBlank() }.map { it.id }.toSet(),
        )
    }

    @Test
    fun `Gmail offers the qualified Google Account signup from its verified app card`() {
        val gmail = checkNotNull(studyAndroidServiceForInstalledPackage("com.google.android.gm"))
        assertEquals("google", gmail.id)
        assertEquals(StudyAndroidAppStatus.VERIFIED_LAUNCHER, gmail.status)
        assertEquals(listOf(StudyWebsiteAction.SIGN_UP), gmail.websiteActions)
        assertNull(studyAndroidServiceForInstalledPackage("com.google.android.gms"))
        assertNull(studyAndroidServiceForInstalledPackage("com.google.android.gm.example"))
    }

    @Test
    fun `both Epic Games packages lead to qualified signup and sign-in in Chrome`() {
        val epicGames = checkNotNull(studyAndroidServiceForInstalledPackage("com.epicgames.portal"))
        assertEquals("epicgames", epicGames.id)
        assertEquals(StudyAndroidAppStatus.CHROME_SIGN_UP_AND_SIGN_IN, epicGames.status)
        assertEquals(listOf(StudyWebsiteAction.SIGN_UP, StudyWebsiteAction.SIGN_IN), epicGames.websiteActions)
        assertEquals("https://www.epicgames.com/id/login", studyWebsiteUrl(epicGames.id, StudyWebsiteAction.SIGN_UP))
        assertEquals("https://www.epicgames.com/id/login", studyWebsiteUrl(epicGames.id, StudyWebsiteAction.SIGN_IN))
        assertEquals(
            "Continue with your email. In UpSPA, confirm the same saved email on the password screen.",
            studyWebsites.single { it.id == epicGames.id }.signInInstructions,
        )
        assertEquals(epicGames, studyAndroidServiceForInstalledPackage("com.epicgames.ega"))
        assertNull(studyAndroidServiceForInstalledPackage("epic-games-store"))
        assertNull(studyAndroidServiceForInstalledPackage("com.epicgames.portal.example"))
    }

    @Test
    fun `Adobe Acrobat Reader and Express share qualified Chrome signup and email-only sign-in`() {
        val adobe = checkNotNull(studyAndroidServiceForInstalledPackage("com.adobe.spark.post"))
        assertEquals("adobe", adobe.id)
        assertEquals(StudyAndroidAppStatus.VERIFIED_LAUNCHER, adobe.status)
        assertEquals(listOf(StudyWebsiteAction.SIGN_UP, StudyWebsiteAction.SIGN_IN), adobe.websiteActions)
        assertEquals("https://acrobat.adobe.com/", studyWebsiteUrl(adobe.id, StudyWebsiteAction.SIGN_UP))
        assertEquals(
            "Use UpSPA to fill your saved email. Complete the remaining sign-in steps on Adobe.",
            studyWebsites.single { it.id == adobe.id }.signInInstructions,
        )
        assertEquals(adobe, studyAndroidServiceForInstalledPackage("com.adobe.reader"))
        assertNull(studyAndroidServiceForInstalledPackage("com.adobe.spark.post.example"))
    }

    @Test
    fun `Asana offers Chrome signup and explicit sign-in confirmation from its verified app card`() {
        val asana = checkNotNull(studyAndroidServiceForInstalledPackage("com.asana.app"))
        assertEquals("asana", asana.id)
        assertEquals(StudyAndroidAppStatus.CHROME_SIGN_UP_AND_SIGN_IN, asana.status)
        assertEquals(listOf(StudyWebsiteAction.SIGN_UP, StudyWebsiteAction.SIGN_IN), asana.websiteActions)
        assertEquals(
            "Continue with your email. In UpSPA, confirm the same saved email on the password screen.",
            studyWebsites.single { it.id == asana.id }.signInInstructions,
        )
        assertNull(studyAndroidServiceForInstalledPackage("com.asana.app.example"))
    }

    @Test
    fun `WordPress and Jetpack offer account setup and Chrome sign-in from their app cards`() {
        val wordpress = checkNotNull(studyAndroidServiceForInstalledPackage("org.wordpress.android"))
        assertEquals("wordpress", wordpress.id)
        assertEquals(wordpress, studyAndroidServiceForInstalledPackage("com.jetpack.android"))
        assertEquals(StudyAndroidAppStatus.CHROME_SIGN_IN, wordpress.status)
        assertEquals(
            listOf(StudyWebsiteAction.SIGN_UP, StudyWebsiteAction.PASSWORD_SETTINGS, StudyWebsiteAction.SIGN_IN),
            wordpress.websiteActions,
        )
        assertEquals(
            "https://my.wordpress.com/me/security/password",
            studyWebsiteUrl(wordpress.id, StudyWebsiteAction.PASSWORD_SETTINGS),
        )
        assertEquals("https://wordpress.com/log-in", studyWebsiteUrl(wordpress.id, StudyWebsiteAction.SIGN_IN))
        assertNull(studyAndroidServiceForInstalledPackage("org.wordpress.android.example"))
    }

    @Test
    fun `Discord offers native sign-in and both qualified Chrome actions`() {
        val discord = checkNotNull(studyAndroidServiceForInstalledPackage("com.discord"))
        assertEquals("discord", discord.id)
        assertEquals(StudyAndroidAppStatus.QUALIFIED_RELEASE, discord.status)
        assertEquals(listOf(StudyWebsiteAction.SIGN_UP, StudyWebsiteAction.SIGN_IN), discord.websiteActions)
        assertEquals("https://discord.com/register", studyWebsiteUrl(discord.id, StudyWebsiteAction.SIGN_UP))
        assertEquals("https://discord.com/login", studyWebsiteUrl(discord.id, StudyWebsiteAction.SIGN_IN))
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.discord",
            studyAndroidPublisherUrl(discord.id, "com.discord"),
        )
        assertNull(studyAndroidServiceForInstalledPackage("com.discord.example"))
    }

    @Test
    fun `Netflix app card offers Chrome signup and first-step email Autofill`() {
        val netflix = checkNotNull(studyAndroidServiceForInstalledPackage("com.netflix.mediaclient"))
        assertEquals("netflix", netflix.id)
        assertEquals(StudyAndroidAppStatus.VERIFIED_LAUNCHER, netflix.status)
        assertEquals(listOf(StudyWebsiteAction.SIGN_UP, StudyWebsiteAction.SIGN_IN), netflix.websiteActions)
        assertEquals("https://www.netflix.com/login", studyWebsiteUrl(netflix.id, StudyWebsiteAction.SIGN_IN))
        assertEquals(
            "Use UpSPA to fill your saved email. Complete the remaining sign-in steps on Netflix.",
            studyWebsites.single { it.id == netflix.id }.signInInstructions,
        )
        assertNull(studyAndroidServiceForInstalledPackage("com.netflix.kids"))
        assertNull(studyAndroidServiceForInstalledPackage("com.netflix.mediaclient.example"))
    }

    @Test
    fun `n11 app card explains the two protected Chrome sign-in steps`() {
        val n11 = checkNotNull(studyAndroidServiceForInstalledPackage("com.dmall.mfandroid"))
        assertEquals(listOf(StudyWebsiteAction.SIGN_UP, StudyWebsiteAction.SIGN_IN), n11.websiteActions)
        assertEquals(
            "Use UpSPA to fill your saved email, then tap Giriş Yap. Use UpSPA again when the password field appears.",
            studyWebsites.single { it.id == n11.id }.signInInstructions,
        )
    }

    @Test
    fun `installed app directory opens only qualified Chrome sign-in alternatives`() {
        val offered = studyAndroidServices.filter { StudyWebsiteAction.SIGN_IN in it.websiteActions }
        assertEquals(
            mapOf(
                "facebook" to "https://www.facebook.com/login/",
                "instagram" to "https://www.instagram.com/accounts/login/",
                "reddit" to "https://www.reddit.com/login/",
                "discord" to "https://discord.com/login",
                "n11" to "https://www.n11.com/giris-yap",
                "biletinial" to "https://biletinial.com/tr-tr/WebLogin",
                "dr" to "https://www.dr.com.tr/login",
                "box" to "https://account.box.com/login/popup",
                "adobe" to "https://auth.services.adobe.com/en_US/deeplink.html#/signin",
                "spotify" to "https://accounts.spotify.com/login",
                "netflix" to "https://www.netflix.com/login",
                "amazon" to "https://kdp.amazon.com/signup",
                "ebay" to "https://signin.ebay.com/",
                "wordpress" to "https://wordpress.com/log-in",
                "quora" to "https://www.quora.com/login",
                "steam" to "https://store.steampowered.com/login/",
                "epicgames" to "https://www.epicgames.com/id/login",
                "asana" to "https://app.asana.com/-/login",
            ),
            offered.associate { it.id to studyWebsiteUrl(it.id, StudyWebsiteAction.SIGN_IN) },
        )
        assertEquals(
            listOf("facebook", "reddit", "discord", "box", "spotify", "amazon", "quora"),
            offered.filter { it.status == StudyAndroidAppStatus.QUALIFIED_RELEASE }.map { it.id },
        )
        val eligibleStatuses = setOf(
            StudyAndroidAppStatus.VERIFIED_LAUNCHER,
            StudyAndroidAppStatus.QUALIFIED_RELEASE,
            StudyAndroidAppStatus.CHROME_SIGN_IN,
            StudyAndroidAppStatus.CHROME_SIGN_UP_AND_SIGN_IN,
            StudyAndroidAppStatus.CHROME_SIGN_IN_VIA_STORE,
            StudyAndroidAppStatus.NATIVE_SIGN_IN,
        )
        assertTrue(offered.all { it.status in eligibleStatuses })
    }

    @Test
    fun `Amazon Shopping offers the paired Chrome sign-in route from its verified app card`() {
        val amazon = checkNotNull(studyAndroidServiceForInstalledPackage("com.amazon.mShop.android.shopping"))
        assertEquals("amazon", amazon.id)
        assertEquals(StudyAndroidAppStatus.QUALIFIED_RELEASE, amazon.status)
        assertEquals(listOf(StudyWebsiteAction.SIGN_UP, StudyWebsiteAction.SIGN_IN), amazon.websiteActions)
        assertEquals("https://kdp.amazon.com/signup", studyWebsiteUrl(amazon.id, StudyWebsiteAction.SIGN_IN))
        assertNull(studyAndroidServiceForInstalledPackage("com.amazon.mShop.android.shopping.example"))
    }

    @Test
    fun `eBay app card reports native sign-in and offers Chrome routes`() {
        val ebay = checkNotNull(studyAndroidServiceForInstalledPackage("com.ebay.mobile"))
        assertEquals("ebay", ebay.id)
        assertEquals(StudyAndroidAppStatus.NATIVE_SIGN_IN, ebay.status)
        assertEquals(listOf(StudyWebsiteAction.SIGN_UP, StudyWebsiteAction.SIGN_IN), ebay.websiteActions)
        assertEquals("https://signin.ebay.com/", studyWebsiteUrl(ebay.id, StudyWebsiteAction.SIGN_IN))
        assertEquals(
            "Use UpSPA to fill your saved email or username. Enter your password yourself on eBay.",
            studyWebsites.single { it.id == ebay.id }.signInInstructions,
        )
        assertNull(studyAndroidServiceForInstalledPackage("com.ebay.mobile.example"))
    }

    @Test
    fun `Reddit offers both qualified website routes from the installed app card`() {
        val reddit = checkNotNull(studyAndroidServiceForInstalledPackage("com.reddit.frontpage"))
        assertEquals("reddit", reddit.id)
        assertEquals(StudyAndroidAppStatus.QUALIFIED_RELEASE, reddit.status)
        assertEquals(listOf(StudyWebsiteAction.SIGN_UP, StudyWebsiteAction.SIGN_IN), reddit.websiteActions)
        assertNull(studyAndroidServiceForInstalledPackage("com.reddit.frontpage.example"))
    }

    @Test
    fun `Instagram Lite shares Instagram's two Chrome routes and has its own Play listing`() {
        val instagram = checkNotNull(studyAndroidServiceForInstalledPackage("com.instagram.lite"))
        assertEquals("instagram", instagram.id)
        assertEquals(StudyAndroidAppStatus.VERIFIED_LAUNCHER, instagram.status)
        assertEquals(studyAndroidServiceForInstalledPackage("com.instagram.android"), instagram)
        assertEquals(listOf(StudyWebsiteAction.SIGN_UP, StudyWebsiteAction.SIGN_IN), instagram.websiteActions)
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.instagram.lite",
            studyAndroidPublisherUrl(instagram.id, "com.instagram.lite"),
        )
        assertNull(studyAndroidPublisherUrl("facebook", "com.instagram.lite"))
    }

    @Test
    fun `Steam Mobile and Steam Chat offer the Steam Store signup and sign-in routes`() {
        val steam = checkNotNull(studyAndroidServiceForInstalledPackage("com.valvesoftware.android.steam.community"))
        assertEquals("steam", steam.id)
        assertEquals(steam, studyAndroidServiceForInstalledPackage(STEAM_CHAT_PACKAGE))
        assertEquals(StudyAndroidAppStatus.CHROME_SIGN_IN_VIA_STORE, steam.status)
        assertEquals(listOf(StudyWebsiteAction.SIGN_UP, StudyWebsiteAction.SIGN_IN), steam.websiteActions)
        assertEquals("https://store.steampowered.com/join/", studyWebsiteUrl(steam.id, StudyWebsiteAction.SIGN_UP))
        assertEquals("https://store.steampowered.com/login/", studyWebsiteUrl(steam.id, StudyWebsiteAction.SIGN_IN))
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.valvesoftware.android.steam.friendsui",
            studyAndroidPublisherUrl(steam.id, "com.valvesoftware.android.steam.friendsui"),
        )
        assertEquals("https://store.steampowered.com/mobile/", studyAndroidPublisherUrl(steam.id, "steam-chat-direct"))
        assertNull(studyAndroidPublisherUrl("discord", "steam-chat-direct"))
        assertNull(studyAndroidServiceForInstalledPackage("com.valvesoftware.steamlink"))
    }

    @Test
    fun `Facebook Lite belongs to Facebook with its own official Play listing`() {
        val facebook = checkNotNull(studyAndroidServiceForInstalledPackage("com.facebook.lite"))
        assertEquals("facebook", facebook.id)
        assertEquals(StudyAndroidAppStatus.QUALIFIED_RELEASE, facebook.status)
        assertEquals(listOf(StudyWebsiteAction.SIGN_UP, StudyWebsiteAction.SIGN_IN), facebook.websiteActions)
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.facebook.lite",
            studyAndroidPublisherUrl(facebook.id, "com.facebook.lite"),
        )
        assertNull(studyAndroidPublisherUrl("instagram", "com.facebook.lite"))
    }

    @Test
    fun `services with multiple products or channels keep their separate publisher links`() {
        val multiReleaseServices = studyAndroidServices.filter { it.releases.size > 1 }
        val expectedReleases = mapOf(
            "adobe" to setOf("com.adobe.reader", "com.adobe.spark.post", "acrobat-reader-direct"),
            "facebook" to setOf("com.facebook.katana", "com.facebook.lite"),
            "instagram" to setOf("com.instagram.android", "com.instagram.lite"),
            "wordpress" to setOf("com.jetpack.android", "org.wordpress.android", "jetpack-direct"),
            "epicgames" to setOf("com.epicgames.ega", "epic-games-store"),
            "zoom" to setOf("us.zoom.videomeetings", "zoom-direct"),
            "steam" to setOf(
                "com.valvesoftware.android.steam.community", "steam-direct",
                "com.valvesoftware.android.steam.friendsui", "steam-chat-direct",
            ),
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
        assertEquals(35, links.size)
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
                "steam-chat-direct" -> "https://store.steampowered.com/mobile/"
                "acrobat-reader-direct" -> "https://get.adobe.com/jp/reader/otherversions/"
                "jetpack-direct" -> "https://github.com/wordpress-mobile/WordPress-Android/releases/tag/28.1"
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
