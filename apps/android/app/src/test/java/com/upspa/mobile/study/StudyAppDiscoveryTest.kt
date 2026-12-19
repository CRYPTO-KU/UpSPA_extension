package com.upspa.mobile.study

import com.upspa.mobile.autofill.PROTON_ACCOUNT_ORIGIN
import com.upspa.mobile.autofill.PROTON_MAIL_PACKAGE
import com.upspa.mobile.autofill.PROTON_MAIL_SIGNER
import com.upspa.mobile.autofill.PROTON_MAIL_VERSION
import com.upspa.mobile.autofill.STUDY_FIXTURE_LABEL
import com.upspa.mobile.autofill.STUDY_FIXTURE_ORIGIN
import com.upspa.mobile.autofill.STUDY_FIXTURE_PACKAGE
import com.upspa.mobile.autofill.matchesProtonMailInstallation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyAppDiscoveryTest {
    private val signer = "ab".repeat(32)
    private val route = "$STUDY_FIXTURE_PACKAGE.FixtureMenuActivity"
    private val fixtureApp = StudyAppCandidate(STUDY_FIXTURE_LABEL, STUDY_FIXTURE_ORIGIN, STUDY_FIXTURE_PACKAGE, route)
    private val protonApp = StudyAppCandidate(
        "Proton Mail", PROTON_ACCOUNT_ORIGIN, PROTON_MAIL_PACKAGE, "$PROTON_MAIL_PACKAGE.RoutingActivity",
    )
    private val protonAliasTarget = "$PROTON_MAIL_PACKAGE.MainActivity"
    private val gmailApp = StudyAppCandidate(
        "Gmail", "https://accounts.google.com", "com.google.android.gm",
        "com.google.android.gm.ConversationListActivityGmail", launchOnly = true,
    )
    private val gmailSigner = "f0fd6c5b410f25cb25c3b53346c8972fae30f8ee7411df910480ad6b2d60db83"
    private val zoomApp = StudyAppCandidate(
        "Zoom Workplace", "https://zoom.us", "us.zoom.videomeetings", "com.zipow.videobox.LauncherActivity",
    )
    private val zoomSigner = "60b75724b34686e52bde944969de120f16bd6d959788d54384494caedd4e445d"
    private val steamApp = StudyAppCandidate(
        "Steam Mobile", "https://store.steampowered.com", "com.valvesoftware.android.steam.community",
        "com.valvesoftware.android.steam.community.MainActivity", launchOnly = true,
    )
    private val steamChatApp = StudyAppCandidate(
        "Steam Chat", "https://store.steampowered.com", "com.valvesoftware.android.steam.friendsui",
        "com.valvesoftware.android.steam.friendsui.MainActivity", launchOnly = true,
    )
    private val steamSigner = "5dff6b05761447a5bdf919ea88fc6fdf20d301e30b2315415c4d368ec0fbda45"
    private val epicStoreApp = StudyAppCandidate(
        "Epic Games Store", "https://www.epicgames.com", "com.epicgames.portal",
        "com.epicgames.portal.ui.MainActivity", launchOnly = true,
    )
    private val epicStoreSigner = "67699a6b3d315dee51536a67b4f1c6e7e2175f984b096bc2976e512d22940871"
    private val epicGamesApp = StudyAppCandidate(
        "Epic Games", "https://www.epicgames.com", "com.epicgames.ega",
        "com.epicgames.portal.ui.MainActivity", launchOnly = true,
    )
    private val epicGamesSigner = "0cca73428a178651a02ba8d27bdfdab212c3186f6ab7040945c9a103e28850fb"
    private val spotifyApp = StudyAppCandidate(
        "Spotify", "https://accounts.spotify.com", "com.spotify.music", "com.spotify.music.MainActivity",
        launchOnly = false,
    )
    private val spotifySigner = "6505b181933344f93893d586e399b94616183f04349cb572a9e81a3335e28ffd"
    private val instagramApp = StudyAppCandidate(
        "Instagram", "https://www.instagram.com", "com.instagram.android", "com.instagram.android.activity.MainTabActivity",
        launchOnly = true,
    )
    private val instagramSigner = "3a10c50c18ba937506c2875e9047be74f8fd8b86fae2ff9feaa50a81fcb4c014"
    private val instagramLiteApp = StudyAppCandidate(
        "Instagram Lite", "https://www.instagram.com", "com.instagram.lite", "com.facebook.lite.MainActivity",
        launchOnly = true,
    )
    private val instagramLiteSigner = "5f3e50f435583c9ae626302a71f7340044087a7e2c60adacfc254205a993e305"
    private val dropboxApp = StudyAppCandidate(
        "Dropbox", "https://www.dropbox.com", "com.dropbox.android", "com.dropbox.android.activity.DropboxBrowser",
    )
    private val dropboxSigner = "3467b909be2a577043bb77406388320df882276c937d09689c4d894193984c01"
    private val boxApp = StudyAppCandidate(
        "Box", "https://account.box.com", "com.box.android", "com.box.android.auth.AuthenticationActivity",
    )
    private val boxSigner = "5e6e4b828299ca01d7a492211fcc88fa68050baaa25a50ea69596fd2a3e6b366"
    private val amazonShoppingApp = StudyAppCandidate(
        "Amazon Shopping", "https://www.amazon.com", "com.amazon.mShop.android.shopping",
        "com.amazon.mShop.home.HomeActivity",
    )
    private val amazonShoppingSigner = "2f19adeb284eb36f7f07786152b9a1d14b21653203ad0b04ebbf9c73ab6d7625"
    private val ebayApp = StudyAppCandidate(
        "eBay", "https://signin.ebay.com", "com.ebay.mobile", "com.ebay.mobile.home.impl.main.MainActivity",
        launchOnly = true,
    )
    private val ebaySigner = "85b4015497154dfa89de308771a9fc61a64b19af1a3fb03256e8cc3a795567e5"
    private val acrobatApp = StudyAppCandidate(
        "Adobe Acrobat Reader", "https://auth.services.adobe.com", "com.adobe.reader", "com.adobe.reader.AdobeReader",
        launchOnly = true,
    )
    private val acrobatSigner = "b6dd0562256487fcd6c98cde137858ef50d9adb9f9cd2f1ca58c5357efdf0faf"
    private val adobeExpressApp = StudyAppCandidate(
        "Adobe Express", "https://auth.services.adobe.com", "com.adobe.spark.post",
        "com.adobe.express.app.view.RoutingActivity", launchOnly = true,
    )
    private val adobeExpressSigner = "e0831db4e1b3c30c5bee1594388b662d447fe7f967212ec8a92db5a038efcfaf"
    private val redditApp = StudyAppCandidate(
        "Reddit", "https://www.reddit.com", "com.reddit.frontpage", "launcher.default", launchOnly = false,
    )
    private val redditSigner = "970b91143813b4c9d5f3634f672c9fcaa5621b4efaaedafd6c235cbbb869736f"
    private val linkedInApp = StudyAppCandidate(
        "LinkedIn", "https://www.linkedin.com", "com.linkedin.android",
        "com.linkedin.android.authenticator.LaunchActivityDefault", launchOnly = false,
    )
    private val linkedInSigner = "3b6a403ca91d56ab854517720203176640816d3f923f92cca16138f5cc3d0727"
    private val facebookApp = StudyAppCandidate(
        "Facebook", "https://www.facebook.com", "com.facebook.katana",
        "com.facebook.katana.LoginActivity", launchOnly = false,
    )
    private val facebookSigner = "911d604446084ca7f4760b775bfc160fa8702441240a7258645d7a72c4312d27"
    private val facebookLiteApp = StudyAppCandidate(
        "Facebook Lite", "https://www.facebook.com", "com.facebook.lite", "com.facebook.lite.MainActivity",
    )
    private val facebookLiteSigner = "e3f9e1e0cf99d0e56a055ba65e241b3399f7cea524326b0cdd6ec1327ed0fdc1"
    private val quoraApp = StudyAppCandidate(
        "Quora", "https://www.quora.com", "com.quora.android",
        "com.quora.android.components.activities.LauncherActivity",
    )
    private val quoraSigner = "a0e40ba626dd2e403e2463cc82f3caaf02bb59943b3b1f06eafabaaa8d43984c"
    private val gitHubApp = StudyAppCandidate(
        "GitHub", "https://github.com", "com.github.android",
        "com.github.android.main.MainActivity", launchOnly = true,
    )
    private val gitHubSigner = "df08c9f2d809189d9d506497c15745a7395a41536efb433e3aee1aedbe11b261"
    private val n11App = StudyAppCandidate(
        "n11", "https://www.n11.com", "com.dmall.mfandroid",
        "com.dmall.mfandroid.activity.base.AppIconDefault", launchOnly = true,
    )
    private val n11Signer = "04c1e76b55c9e097d4a2a2163bda2fc49569a5211e2ab192a6bbaca9c0087ba5"
    private val drApp = StudyAppCandidate(
        "D&R", "https://www.dr.com.tr", "tr.com.dr.android", "tr.com.dr.android.MainActivity",
        launchOnly = true,
    )
    private val drSigner = "2f89d81ab5c44dd6fc2f018e7a9c83bb59d831ca821c59fc439153c4db19fca8"
    private val biletinialApp = StudyAppCandidate(
        "Biletinial", "https://biletinial.com", "com.DijitalSahne.Biletinial", "com.pickaseat.pickaseatapp.MainActivity",
        launchOnly = true,
    )
    private val biletinialSigner = "6e04cda86b12b01ba1d9455c7b44fbccf842a5e20564d8c48fc7f91885ca2b37"
    private val wordPressApp = StudyAppCandidate(
        "WordPress", "https://wordpress.com", "org.wordpress.android",
        "org.wordpress.android.ui.WPLaunchActivity", launchOnly = true,
    )
    private val wordPressSigner = "b026087f08da58ef18573241cc81107aa2aa9783a38051f6d6f0eb01544e146e"
    private val jetpackApp = StudyAppCandidate(
        "Jetpack", "https://wordpress.com", "com.jetpack.android",
        "org.wordpress.android.ui.WPLaunchActivity", launchOnly = true,
    )
    private val jetpackSigner = "f2d7acc12614750009514a0932bf0b0aa9c11829a66e862ce4572bced344e76e"
    private val asanaApp = StudyAppCandidate(
        "Asana", "https://app.asana.com", "com.asana.app",
        "com.asana.ui.activities.LaunchActivity", launchOnly = true,
    )
    private val asanaSigner = "86b99d70d3695c1708e53b10ee185b55a94e1ad0353f9e140192cb8f33bb9769"
    private val netflixApp = StudyAppCandidate(
        "Netflix", "https://www.netflix.com", "com.netflix.mediaclient",
        "com.netflix.mediaclient.ui.launch.UIWebViewActivity", launchOnly = true,
    )
    private val netflixSigner = "86e17577ebe94bd64ff61590651863fb5a2d125f405fcbbf76ba0fe483a31d91"
    private val discordApp = StudyAppCandidate(
        "Discord", "https://discord.com", "com.discord", "com.discord.main.MainDefault",
    )
    private val discordSigner = "3c39d23cf9367849a5c699395647fe0e5bfea5a1f1f40d8c717ddc70f8bfa113"

    @Test
    fun `the pinned fixture lists its verified origin and direct launcher`() {
        val result = fixture(savedOrigins = listOf("https://other-study-site.invalid"))

        assertEquals(fixtureApp, result)
    }

    @Test
    fun `the fixture is absent without a matching signer and required components`() {
        assertNull(fixture(expected = ""))
        assertNull(fixture(actual = null))
        assertNull(fixture(actual = "cd".repeat(32)))
        assertNull(fixture(launchable = false))
        assertNull(fixture(verifiedForms = false))
    }

    @Test
    fun `a saved fixture origin needs no package query`() {
        assertNull(
            installedStudyFixture(
                listOf(STUDY_FIXTURE_ORIGIN), signer,
                readSigner = { error("A saved fixture must skip discovery") },
                hasLaunchRoute = { error("A saved fixture must skip launch lookup") },
                hasVerifiedForms = { error("A saved fixture must skip form lookup") },
            ),
        )
    }

    @Test
    fun `only the direct enabled exported fixture menu qualifies`() {
        assertTrue(matchesStudyLauncher(fixtureApp, STUDY_FIXTURE_PACKAGE, route, null, enabled = true, exported = true))
        assertFalse(matchesStudyLauncher(fixtureApp, "com.android.chrome", route, null, enabled = true, exported = true))
        assertFalse(matchesStudyLauncher(fixtureApp, STUDY_FIXTURE_PACKAGE, "$route.Other", null, enabled = true, exported = true))
        assertFalse(matchesStudyLauncher(fixtureApp, STUDY_FIXTURE_PACKAGE, route, "$route.Alias", enabled = true, exported = true))
        assertFalse(matchesStudyLauncher(fixtureApp, STUDY_FIXTURE_PACKAGE, route, null, enabled = false, exported = true))
        assertFalse(matchesStudyLauncher(fixtureApp, STUDY_FIXTURE_PACKAGE, route, null, enabled = true, exported = false))
    }

    @Test
    fun `Proton discovery requires the current signer and exact qualified version`() {
        assertEquals(protonApp, proton())
        assertNull(proton(version = PROTON_MAIL_VERSION + 1))
        assertNull(proton(currentSigner = null))
        assertNull(proton(currentSigner = signer))
        assertNull(proton(launchable = false))
    }

    @Test
    fun `Proton discovery requires its exact exported launcher alias and target`() {
        fun matches(className: String, alias: String?, enabled: Boolean = true, exported: Boolean = true) =
            matchesStudyLauncher(protonApp, PROTON_MAIL_PACKAGE, className, alias, enabled, exported)

        assertTrue(matches(protonApp.launcherClass, protonAliasTarget))
        assertFalse(matches(protonApp.launcherClass, null))
        assertFalse(matches(protonApp.launcherClass, "$PROTON_MAIL_PACKAGE.OtherActivity"))
        assertFalse(matches("$PROTON_MAIL_PACKAGE.OtherLauncher", protonAliasTarget))
        assertFalse(matches(protonApp.launcherClass, protonAliasTarget, enabled = false))
        assertFalse(matches(protonApp.launcherClass, protonAliasTarget, exported = false))
    }

    @Test
    fun `official launchers require the current signer and examined version`() {
        val releases = listOf(
            Triple(gmailApp, 65012164L, gmailSigner),
            Triple(zoomApp, 6702050L, zoomSigner),
            Triple(steamApp, 10928360L, steamSigner),
            Triple(steamApp, 11248354L, steamSigner),
            Triple(steamChatApp, 10167321L, steamSigner),
            Triple(epicStoreApp, 50115L, epicStoreSigner),
            Triple(epicGamesApp, 3113L, epicGamesSigner),
            Triple(spotifyApp, 148916405L, spotifySigner),
            Triple(instagramApp, 386314341L, instagramSigner),
            Triple(instagramLiteApp, 1123078070L, instagramLiteSigner),
            Triple(dropboxApp, 50120200L, dropboxSigner),
            Triple(boxApp, 7070687L, boxSigner),
            Triple(amazonShoppingApp, 1243262206L, amazonShoppingSigner),
            Triple(ebayApp, 6284002L, ebaySigner),
            Triple(acrobatApp, 1931242780L, acrobatSigner),
            Triple(adobeExpressApp, 967L, adobeExpressSigner),
            Triple(redditApp, 2648030L, redditSigner),
            Triple(redditApp, 2648040L, redditSigner),
            Triple(linkedInApp, 218800L, linkedInSigner),
            Triple(facebookApp, 707827228L, facebookSigner),
            Triple(facebookLiteApp, 517602160L, facebookLiteSigner),
            Triple(facebookLiteApp.copy(launchOnly = true), 517701969L, facebookLiteSigner),
            Triple(quoraApp, 30295L, quoraSigner),
            Triple(gitHubApp, 958L, gitHubSigner),
            Triple(n11App, 363L, n11Signer),
            Triple(drApp, 4420L, drSigner),
            Triple(biletinialApp, 534L, biletinialSigner),
            Triple(wordPressApp, 280030284L, wordPressSigner),
            Triple(jetpackApp, 281030402L, jetpackSigner),
            Triple(asanaApp, 26270201L, asanaSigner),
            Triple(netflixApp, 74836L, netflixSigner),
            Triple(discordApp, 356011L, discordSigner),
        )
        for ((app, version, pinnedSigner) in releases) {
            val packageName = app.launcherPackage
            assertEquals(app, installedPinnedStudyLauncher(packageName, version, pinnedSigner) { it == app })
            assertNull(installedPinnedStudyLauncher(packageName, version + 1, pinnedSigner) { true })
            assertNull(installedPinnedStudyLauncher(packageName, version, null) { true })
            assertNull(installedPinnedStudyLauncher(packageName, version, signer) { true })
            assertNull(installedPinnedStudyLauncher(packageName, version, pinnedSigner) { false })
        }
    }

    @Test
    fun `publisher launcher aliases must match the examined name and target exactly`() {
        val targets = mapOf(
            gmailApp to "com.google.android.gm.ui.MailActivityGmail",
            spotifyApp to "com.spotify.music.SpotifyMainActivity",
            instagramApp to "com.instagram.mainactivity.InstagramMainActivity",
            redditApp to "com.reddit.launch.main.MainActivity",
            linkedInApp to "com.linkedin.android.infra.navigation.MainActivity",
            facebookApp to "com.facebook.katana.activity.FbMainTabActivity",
            n11App to "com.dmall.mfandroid.activity.base.SplashActivity",
            amazonShoppingApp to "com.amazon.mShop.splashscreen.StartupActivity",
            discordApp to "com.discord.main.MainActivity",
        )
        for ((app, expectedTarget) in targets) {
            fun matches(
                className: String = app.launcherClass,
                alias: String? = expectedTarget,
                enabled: Boolean = true,
                exported: Boolean = true,
            ) = matchesStudyLauncher(app, app.launcherPackage, className, alias, enabled, exported)

            assertTrue(matches())
            assertFalse(matches(className = expectedTarget))
            assertFalse(matches(className = "${app.launcherPackage}.${app.launcherClass}"))
            assertFalse(matches(alias = null))
            assertFalse(matches(alias = "${app.launcherPackage}.OtherActivity"))
            assertFalse(matches(enabled = false))
            assertFalse(matches(exported = false))
        }
    }

    @Test
    fun `Instagram and Instagram Lite require their own pinned package signer`() {
        assertNull(installedPinnedStudyLauncher(instagramApp.launcherPackage, 386314341L, instagramLiteSigner) {
            error("The legacy Instagram signer must skip launch lookup")
        })
        assertNull(installedPinnedStudyLauncher(instagramLiteApp.launcherPackage, 1123078070L, instagramSigner) {
            error("The other Instagram product's signer must skip Lite launch lookup")
        })
        assertNull(installedPinnedStudyLauncher("com.facebook.lite", 1123078070L, instagramLiteSigner) {
            error("Facebook Lite must skip Instagram Lite launch lookup")
        })
    }

    @Test
    fun `Dropbox requires the signer observed on the approved Play release`() {
        val otherPublishedSigner = "66687ef69a75a274626399fdf5ff0ab28c40bd110a8b00472a8440c1052e982a"
        assertNull(installedPinnedStudyLauncher(dropboxApp.launcherPackage, 50120200L, otherPublishedSigner) {
            error("A different published signer must skip launch lookup")
        })
    }

    @Test
    fun `Facebook launcher discovery rejects the legacy API 32 signer`() {
        val legacy = "e3f9e1e0cf99d0e56a055ba65e241b3399f7cea524326b0cdd6ec1327ed0fdc1"
        assertNull(installedPinnedStudyLauncher(facebookApp.launcherPackage, 707827228L, legacy) {
            error("The legacy signing identity must skip launch lookup")
        })
    }

    @Test
    fun `Asana launcher discovery requires the current signer after rotation`() {
        val legacy = "ed4354b8965ea5c2b84a17e826c7cae97f99916a3df26252c421ce77eb738987"
        assertNull(installedPinnedStudyLauncher(asanaApp.launcherPackage, 26270201L, legacy) {
            error("The legacy Asana signer must skip launch lookup")
        })
    }

    @Test
    fun `Netflix launcher discovery rejects both prior signing keys`() {
        val priorSigners = listOf(
            "363863596ea99241eb71b1a985553aa604de3ea3c5f0c546742390e682164e6b",
            "280bf00d987a64f235ea34f9f4d3bb2f95d48fb304e5ee8a2b1d1e5f3d19cfd0",
        )
        for (priorSigner in priorSigners) {
            assertNull(installedPinnedStudyLauncher(netflixApp.launcherPackage, 74836L, priorSigner) {
                error("A prior Netflix signer must skip launch lookup")
            })
        }
    }

    @Test
    fun `Discord discovery admits only the measured signer and default launcher alias`() {
        val otherPublishedSigner = "9903caadd39cb40b6a3ecb33c42cb885651dc4a8eaae27cc66569de86bddfc62"
        assertNull(installedPinnedStudyLauncher(discordApp.launcherPackage, 356011L, otherPublishedSigner) {
            error("The other Discord signer must skip launch lookup")
        })
        assertFalse(matchesStudyLauncher(
            discordApp, discordApp.launcherPackage, "com.discord.main.MainBrandDark",
            aliasTarget = "com.discord.main.MainActivity", enabled = true, exported = true,
        ))
    }

    @Test
    fun `only each direct enabled exported publisher launcher qualifies`() {
        val apps = listOf(
            zoomApp, steamApp, steamChatApp, epicStoreApp, instagramLiteApp, dropboxApp, boxApp, ebayApp, acrobatApp,
            adobeExpressApp, facebookLiteApp, quoraApp, gitHubApp, drApp, biletinialApp, wordPressApp, jetpackApp, asanaApp,
            netflixApp,
        )
        for (app in apps) {
            fun matches(
                packageName: String = app.launcherPackage,
                className: String = app.launcherClass,
                alias: String? = null,
                enabled: Boolean = true,
                exported: Boolean = true,
            ) = matchesStudyLauncher(app, packageName, className, alias, enabled, exported)

            assertTrue(matches())
            assertFalse(matches(packageName = "${app.launcherPackage}.other"))
            assertFalse(matches(className = "${app.launcherPackage}.OtherActivity"))
            assertFalse(matches(alias = "${app.launcherPackage}.OtherActivity"))
            assertFalse(matches(enabled = false))
            assertFalse(matches(exported = false))
        }
    }

    @Test
    fun `internal sign-in activities do not qualify as publisher launchers`() {
        assertFalse(matchesStudyLauncher(
            gitHubApp, gitHubApp.launcherPackage, "com.github.android.auth.SimplifiedLoginActivity",
            aliasTarget = null, enabled = true, exported = true,
        ))
        assertFalse(matchesStudyLauncher(
            ebayApp, ebayApp.launcherPackage, "com.ebay.mobile.identity.user.signin.easy.EasySignInActivity",
            aliasTarget = null, enabled = true, exported = true,
        ))
        assertFalse(matchesStudyLauncher(
            adobeExpressApp, adobeExpressApp.launcherPackage,
            "com.adobe.creativesdk.foundation.internal.auth.AdobeAuthSignInActivity",
            aliasTarget = null, enabled = true, exported = true,
        ))
        assertFalse(matchesStudyLauncher(
            netflixApp, netflixApp.launcherPackage,
            "com.netflix.mediaclient.acquisition.screens.signupContainer.SignupNativeActivity",
            aliasTarget = null, enabled = true, exported = true,
        ))
    }

    @Test
    fun `a different product never inherits the examined publisher launcher`() {
        for (packageName in listOf("com.netflix.kids", "com.netflix.mediaclient.example")) {
            assertNull(installedPinnedStudyLauncher(packageName, 74836L, netflixSigner) {
                error("A different package must skip Netflix launch lookup")
            })
        }
        assertNull(installedPinnedStudyLauncher(epicGamesApp.launcherPackage, 3113L, epicStoreSigner) {
            error("The Store signer must not qualify the Epic Games Play release")
        })
        assertNull(installedPinnedStudyLauncher(epicStoreApp.launcherPackage, 50115L, epicGamesSigner) {
            error("The Epic Games Play signer must not qualify the Store release")
        })
        assertFalse(matchesStudyLauncher(
            epicGamesApp, epicStoreApp.launcherPackage, epicGamesApp.launcherClass,
            aliasTarget = null, enabled = true, exported = true,
        ))
        assertNull(installedPinnedStudyLauncher(epicGamesApp.launcherPackage, 50115L, epicGamesSigner) {
            error("The Store version must not qualify the Epic Games Play release")
        })
        assertNull(installedPinnedStudyLauncher("com.valvesoftware.steamlink", 10928360L, steamSigner) {
            error("Steam Link has no pinned route")
        })
        assertNull(installedPinnedStudyLauncher(steamChatApp.launcherPackage, 10928360L, steamSigner) {
            error("The Steam Mobile version cannot qualify Steam Chat")
        })
        assertNull(installedPinnedStudyLauncher(steamApp.launcherPackage, 10167321L, steamSigner) {
            error("The Steam Chat version cannot qualify Steam Mobile")
        })
        assertFalse(matchesStudyLauncher(
            steamChatApp, steamChatApp.launcherPackage, steamApp.launcherClass,
            aliasTarget = null, enabled = true, exported = true,
        ))
        assertNull(installedPinnedStudyLauncher("com.linkedin.android.learning", 218800L, linkedInSigner) {
            error("LinkedIn Learning has no pinned route")
        })
        assertNull(installedPinnedStudyLauncher(adobeExpressApp.launcherPackage, 967L, acrobatSigner) {
            error("The Acrobat Reader signer cannot qualify Adobe Express's launcher")
        })
        assertNull(installedPinnedStudyLauncher(jetpackApp.launcherPackage, 281030402L, wordPressSigner) {
            error("The WordPress signer cannot qualify Jetpack's launcher")
        })
        assertNull(installedPinnedStudyLauncher(wordPressApp.launcherPackage, 280030284L, jetpackSigner) {
            error("The Jetpack signer cannot qualify WordPress's launcher")
        })
    }

    @Test
    fun `Biletinial requires the exact installed package case`() {
        assertNull(installedPinnedStudyLauncher("com.dijitalsahne.biletinial", 534L, biletinialSigner) {
            error("The differently cased package has no pinned route")
        })
    }

    private fun proton(
        version: Long = PROTON_MAIL_VERSION,
        currentSigner: String? = PROTON_MAIL_SIGNER,
        launchable: Boolean = true,
    ) = installedStudyProtonMail({ matchesProtonMailInstallation(version, currentSigner) }, { launchable })

    private fun fixture(
        savedOrigins: Collection<String> = emptyList(),
        expected: String = signer,
        actual: String? = signer,
        launchable: Boolean = true,
        verifiedForms: Boolean = true,
    ) = installedStudyFixture(savedOrigins, expected, { actual }, { launchable }, { verifiedForms })
}
