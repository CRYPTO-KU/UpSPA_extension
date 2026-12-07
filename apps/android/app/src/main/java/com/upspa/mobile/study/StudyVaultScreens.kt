package com.upspa.mobile.study

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upspa.mobile.autofill.AMAZON_SHOPPING_PACKAGE
import com.upspa.mobile.autofill.DISCORD_PACKAGE
import com.upspa.mobile.autofill.QUORA_PACKAGE
import com.upspa.mobile.autofill.STUDY_FIXTURE_ORIGIN
import uniffi.upspa_mobile_ffi.StudyAccountV1

private enum class VaultPage { Vault, Add, Apps, Websites }

private sealed interface AndroidAppSelection {
    data class Installed(val app: StudyAppCandidate) : AndroidAppSelection
    data class Publisher(val service: StudyAndroidService) : AndroidAppSelection
}

@Composable
internal fun StudyVaultScreen(
    accounts: List<StudyAccountV1>,
    exactRecordsEnabled: Boolean,
    apps: List<StudyAppCandidate>,
    onOpenApp: (StudyAppCandidate) -> Unit,
    onOpenFixture: () -> Boolean,
    onOpenWebsite: (String, StudyWebsiteAction) -> Boolean,
    onImport: () -> Unit,
    onRefresh: (StudyAccountV1) -> Unit,
    onConfirm: (StudyAccountV1) -> Unit,
    onDiscard: (StudyAccountV1) -> Unit,
    onRotate: () -> Unit,
    onLock: () -> Unit,
) {
    var page by remember { mutableStateOf(VaultPage.Vault) }
    var search by remember { mutableStateOf("") }
    val dismissPage = {
        page = when (page) {
            VaultPage.Apps, VaultPage.Websites -> VaultPage.Add
            VaultPage.Add, VaultPage.Vault -> VaultPage.Vault
        }
    }

    BackHandler(enabled = page != VaultPage.Vault, onBack = dismissPage)

    when (page) {
        VaultPage.Add -> AddAccountMenu(
            exactRecordsEnabled = exactRecordsEnabled,
            onCreateAccount = { page = VaultPage.Websites },
            onImport = onImport,
            onFindApps = { page = VaultPage.Apps },
            onBack = dismissPage,
        )
        VaultPage.Apps -> InstalledApps(apps, exactRecordsEnabled, onOpenApp, onOpenWebsite, onImport, dismissPage)
        VaultPage.Websites -> WebsiteDirectory(onOpenWebsite, onOpenFixture, dismissPage)
        VaultPage.Vault -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                VaultHeading("Vault")
                VaultTextButton("Lock vault", onLock)
            }

            VaultSearch("Find an account", search) { search = it }
            VaultButton("Add account", { page = VaultPage.Add })

            val query = search.trim()
            val visible = if (query.isEmpty()) accounts else accounts.filter { account ->
                account.reference.accountId.contains(query, ignoreCase = true) ||
                    account.reference.enrolledOrigin.contains(query, ignoreCase = true)
            }
            val saved = visible.filterNot { it.pending }

            SavedAccounts(
                title = "Important",
                accounts = saved.filter { it.important },
                searching = query.isNotEmpty(),
                exactRecordsEnabled = exactRecordsEnabled,
                onRefresh = onRefresh,
            )
            SavedAccounts(
                title = "Low Priority",
                accounts = saved.filterNot { it.important },
                searching = query.isNotEmpty(),
                exactRecordsEnabled = exactRecordsEnabled,
                onRefresh = onRefresh,
            )
            if (saved.isNotEmpty() && !exactRecordsEnabled) {
                VaultDescription("Refreshing saved records is disabled in this study build.")
            }

            val pending = visible.filter { it.pending }
            if (pending.isNotEmpty()) {
                VaultHeading("Pending signups", section = true)
                pending.forEach { account ->
                    VaultCard {
                        AccountDetails(account)
                        VaultDescription(if (account.important) "Important" else "Low Priority")
                        VaultDescription("To resume, open the signup form and choose UpSPA again.")
                        if (account.confirmable) {
                            VaultTextButton("Confirm account creation", { onConfirm(account) })
                        }
                        VaultTextButton("Discard signup", { onDiscard(account) })
                    }
                }
            }
            VaultTextButton("Change master password", onRotate)
        }
    }
}

@Composable
private fun WebsiteDirectory(
    onOpenWebsite: (String, StudyWebsiteAction) -> Boolean,
    onOpenFixture: () -> Boolean,
    onBack: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val websites = remember { studyWebsites.sortedBy { it.label.lowercase() } }
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<StudyWebsite?>(null) }
    val website = selected
    var launchError by remember(website) { mutableStateOf<String?>(null) }
    val backToWebsites = { selected = null }
    BackHandler(enabled = website != null, onBack = backToWebsites)

    if (website == null) {
        VaultHeading("Choose a website")
        VaultDescription("Website links open in Chrome. UpSPA offers Autofill on verified forms.")
        VaultSearch("Find a website", search) { search = it }
        VaultTextButton("Open study fixture", {
            launchError = if (onOpenFixture()) null else "The study fixture is unavailable."
        })
        VaultTextButton("Back to add account", onBack)
        launchError?.let { VaultLaunchError(it) }

        val query = search.trim()
        val visible = websites.filter { site ->
            site.label.contains(query, ignoreCase = true) ||
                site.id.contains(query, ignoreCase = true) ||
                site.urlFor(StudyWebsiteAction.SIGN_IN)?.let { Uri.parse(it).host }
                    ?.contains(query, ignoreCase = true) == true
        }
        if (visible.isEmpty()) VaultDescription("No matching websites.")
        visible.forEach { site ->
            VaultOptionCard(onClick = {
                focusManager.clearFocus()
                selected = site
            }) {
                VaultCardTitle(site.label)
                if (site.detectionOnly) VaultDescription("Detection only")
            }
        }
    } else {
        VaultHeading(website.label)
        if (website.detectionOnly) {
            VaultDescription("This website is detection-only in the study.")
        } else {
            VaultDescription("Website Autofill requires Chrome 135 or later with UpSPA selected as the provider.")
            val actions = listOf(
                StudyWebsiteAction.SIGN_UP,
                StudyWebsiteAction.SIGN_IN,
                StudyWebsiteAction.PASSWORD_SETTINGS,
            )
            actions.forEach { action ->
                website.urlFor(action)?.let { url ->
                    VaultButton(action.label, {
                        launchError = if (onOpenWebsite(website.id, action)) {
                            null
                        } else {
                            "Chrome could not open this page."
                        }
                    })
                    Uri.parse(url).host?.let { VaultDescription(it) }
                    when (action) {
                        StudyWebsiteAction.SIGN_UP -> website.signupInstructions?.let { VaultDescription(it) }
                        StudyWebsiteAction.SIGN_IN -> website.signInInstructions?.let { VaultDescription(it) }
                        StudyWebsiteAction.PASSWORD_SETTINGS -> Unit
                    }
                }
            }
        }
        launchError?.let { VaultLaunchError(it) }
        VaultTextButton("Back to websites", backToWebsites)
    }
}

@Composable
private fun VaultLaunchError(message: String) {
    Text(
        text = message,
        style = StudyAccessTheme.warningStyle,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun VaultSearch(label: String, value: String, onValueChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        textStyle = StudyAccessTheme.bodyStyle,
        singleLine = true,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = StudyAccessTheme.primary,
            unfocusedBorderColor = StudyAccessTheme.inactiveStroke,
            focusedLabelColor = StudyAccessTheme.primary,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SavedAccounts(
    title: String,
    accounts: List<StudyAccountV1>,
    searching: Boolean,
    exactRecordsEnabled: Boolean,
    onRefresh: (StudyAccountV1) -> Unit,
) {
    VaultHeading(title, section = true)
    if (accounts.isEmpty()) {
        VaultDescription(if (searching) "No matching accounts." else "No saved accounts.")
    }
    accounts.forEach { account ->
        VaultCard {
            AccountDetails(account)
            VaultTextButton("Refresh saved record", { onRefresh(account) }, enabled = exactRecordsEnabled)
        }
    }
}

@Composable
private fun AddAccountMenu(
    exactRecordsEnabled: Boolean,
    onCreateAccount: () -> Unit,
    onImport: () -> Unit,
    onFindApps: () -> Unit,
    onBack: () -> Unit,
) {
    VaultHeading("Add an account")
    VaultButton("Create a website account", onCreateAccount)
    VaultButton("Find installed apps", onFindApps)
    VaultButton("Add an existing account", onImport, enabled = exactRecordsEnabled)
    if (!exactRecordsEnabled) {
        VaultDescription("Saving an existing password is disabled in this study build.")
    }
    VaultTextButton("Back to vault", onBack)
}

@Composable
private fun InstalledApps(
    apps: List<StudyAppCandidate>,
    exactRecordsEnabled: Boolean,
    onOpenApp: (StudyAppCandidate) -> Unit,
    onOpenWebsite: (String, StudyWebsiteAction) -> Boolean,
    onImport: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val directory = remember { studyAndroidServices.sortedBy { it.label.lowercase() } }
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<AndroidAppSelection?>(null) }
    val installed = (selected as? AndroidAppSelection.Installed)?.app?.takeIf { it in apps }
    val service = (selected as? AndroidAppSelection.Publisher)?.service
    val backToApps = { selected = null }
    BackHandler(enabled = installed != null || service != null, onBack = backToApps)

    if (installed != null) {
        VaultHeading(installed.label)
        VaultCard {
            VaultDescription(installed.origin)
        }
        if (installed.origin == STUDY_FIXTURE_ORIGIN) {
            VaultButton("Create a website account", { onOpenApp(installed) })
            VaultButton("Add an existing account", onImport, enabled = exactRecordsEnabled)
            if (!exactRecordsEnabled) {
                VaultDescription("Saving an existing password is disabled in this study build.")
            }
        } else {
            val installedService = studyAndroidServiceForInstalledPackage(installed.launcherPackage)
            when {
                installed.launcherPackage == DISCORD_PACKAGE -> VaultDescription(
                    "To sign up in Discord, tap Register and choose Email. On the new-password screen, " +
                        "tap UpSPA and enter or choose the same email address.",
                )
                installed.launcherPackage == QUORA_PACKAGE -> VaultDescription(
                    "In Quora, choose Sign up with email and verify your email. If UpSPA appears on the " +
                        "password screen, use the same verified email. You can also open signup in Chrome.",
                )
                installed.launcherPackage == AMAZON_SHOPPING_PACKAGE -> VaultDescription(
                    "To sign up in Amazon Shopping, choose Create an account and enter your email. " +
                        "Open UpSPA on the new-password field and enter or choose the email Amazon shows. " +
                        "For sign-in in the app, UpSPA fills your saved email. Enter your password in Amazon Shopping.",
                )
                installed.launcherPackage == ACROBAT_READER_PACKAGE -> VaultDescription(
                    "On a managed device, choose Sign in with Adobe, then Create an account in Acrobat Reader. " +
                        "Use UpSPA when the signup form opens in Chrome.",
                )
                installedService?.status == StudyAndroidAppStatus.NATIVE_SIGN_IN -> VaultDescription(
                    "In eBay, open Create account, then choose Already a member? Sign in and Use email or username. " +
                        "Tap the password field to use UpSPA.",
                )
                installedService?.status == StudyAndroidAppStatus.CHROME_SIGN_IN ->
                    VaultDescription("Use UpSPA when this app opens its sign-in page in Chrome.")
                installedService?.status == StudyAndroidAppStatus.CHROME_SIGN_UP_AND_SIGN_IN ->
                    VaultDescription("Use UpSPA when this app opens its signup or sign-in page in Chrome.")
                installedService?.status == StudyAndroidAppStatus.CHROME_SIGN_IN_VIA_STORE -> {
                    val accountLink = if (installed.launcherPackage == STEAM_CHAT_PACKAGE) {
                        "Create a new account"
                    } else {
                        "Don't have a Steam account?"
                    }
                    VaultDescription(
                        "From the app's signed-out screen, tap ‘$accountLink’. Use UpSPA when the Steam Store " +
                            "signup reaches the password screen in Chrome. For Store sign-in, choose Sign in.",
                    )
                }
                installed.launchOnly && installedService?.websiteActions?.isNotEmpty() == true ->
                    VaultDescription("Use UpSPA Autofill on the website in Chrome.")
                installed.launchOnly -> VaultDescription("This release can be opened. Autofill qualification is pending.")
            }
            VaultButton("Open ${installed.label}", { onOpenApp(installed) })
            if (installedService != null && installedService.websiteActions.isNotEmpty()) {
                AppWebsiteActions(installedService, onOpenWebsite)
            }
        }
        VaultTextButton("Back to Android apps", backToApps)
    } else if (service != null) {
        var launchError by remember(service.id) { mutableStateOf<String?>(null) }
        VaultHeading(service.label)
        when (service.status) {
            StudyAndroidAppStatus.DETECTION_ONLY -> VaultDescription("This service is detection-only in the study.")
            StudyAndroidAppStatus.PUBLISHER_LISTING -> VaultDescription("Android Autofill qualification is pending.")
            StudyAndroidAppStatus.QUALIFIED_RELEASE ->
                VaultDescription("Open an eligible release from Verified installed apps.")
            StudyAndroidAppStatus.CHROME_SIGN_IN ->
                VaultDescription("Open an eligible release from Verified installed apps and use UpSPA on its Chrome sign-in page.")
            StudyAndroidAppStatus.CHROME_SIGN_UP_AND_SIGN_IN ->
                VaultDescription("Open an eligible release from Verified installed apps and use UpSPA on its Chrome signup or sign-in page.")
            StudyAndroidAppStatus.CHROME_SIGN_IN_VIA_STORE ->
                VaultDescription(
                    "Use UpSPA on the Steam Store sign-in or signup password form in Chrome.",
                )
            StudyAndroidAppStatus.NATIVE_SIGN_IN ->
                VaultDescription("Open an eligible release from Verified installed apps for the native sign-in steps.")
            StudyAndroidAppStatus.VERIFIED_LAUNCHER ->
                VaultDescription("Approved builds can be opened from Verified installed apps. Autofill qualification is pending.")
        }
        service.releases.forEach { release ->
            if (studyAndroidPublisherUrl(service.id, release.id) != null) {
                VaultButton("${release.label} on ${release.publisherLabel}", {
                    launchError = if (openStudyAndroidPublisher(context, service.id, release.id)) {
                        null
                    } else {
                        "This publisher page could not be opened."
                    }
                })
            }
        }
        launchError?.let { VaultLaunchError(it) }
        if (service.websiteActions.isNotEmpty()) {
            AppWebsiteActions(service, onOpenWebsite)
        }
        VaultTextButton("Back to Android apps", backToApps)
    } else {
        VaultHeading("Android apps")
        VaultSearch("Find an app", search) { search = it }
        VaultTextButton("Back to add account", onBack)

        val query = search.trim()
        val visibleInstalled = apps.filter { app ->
            app.label.contains(query, ignoreCase = true) || app.launcherPackage.contains(query, ignoreCase = true)
        }
        VaultHeading("Verified installed apps", section = true)
        if (visibleInstalled.isEmpty()) {
            VaultDescription(if (query.isEmpty()) "No verified apps are installed." else "No matching verified installed apps.")
        }
        visibleInstalled.forEach { app ->
            VaultOptionCard(onClick = {
                focusManager.clearFocus()
                selected = AndroidAppSelection.Installed(app)
            }) {
                VaultCardTitle(app.label)
                val status = studyAndroidServiceForInstalledPackage(app.launcherPackage)?.status
                VaultDescription(when (status) {
                    StudyAndroidAppStatus.CHROME_SIGN_IN_VIA_STORE, StudyAndroidAppStatus.NATIVE_SIGN_IN -> status.label
                    else -> if (app.launchOnly) "Verified launcher" else app.origin
                })
            }
        }

        VaultHeading("Publisher directory", section = true)
        val visibleServices = directory.filter { entry ->
            entry.label.contains(query, ignoreCase = true) || entry.id.contains(query, ignoreCase = true) ||
                entry.releases.any { it.label.contains(query, ignoreCase = true) || it.id.contains(query, ignoreCase = true) }
        }
        if (visibleServices.isEmpty()) VaultDescription("No matching publisher listings.")
        visibleServices.forEach { entry ->
            VaultOptionCard(onClick = {
                focusManager.clearFocus()
                selected = AndroidAppSelection.Publisher(entry)
            }) {
                VaultCardTitle(entry.label)
                VaultDescription(entry.status.label)
            }
        }
    }
}

@Composable
private fun AppWebsiteActions(
    service: StudyAndroidService,
    onOpenWebsite: (String, StudyWebsiteAction) -> Boolean,
) {
    val website = studyWebsites.single { it.id == service.id }
    var launchFailed by remember(service.id) { mutableStateOf(false) }
    service.websiteActions.forEach { action ->
        VaultTextButton(action.label, { launchFailed = !onOpenWebsite(website.id, action) })
        when (action) {
            StudyWebsiteAction.SIGN_UP -> website.signupInstructions?.let { VaultDescription(it) }
            StudyWebsiteAction.SIGN_IN -> website.signInInstructions?.let { VaultDescription(it) }
            StudyWebsiteAction.PASSWORD_SETTINGS -> Unit
        }
    }
    if (launchFailed) VaultLaunchError("Chrome could not open the selected page.")
}

@Composable
private fun VaultOptionCard(onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, StudyAccessTheme.inactiveStroke),
        colors = CardDefaults.outlinedCardColors(containerColor = StudyAccessTheme.background),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
    }
}

@Composable
private fun AccountDetails(account: StudyAccountV1) {
    VaultCardTitle(account.reference.accountId)
    VaultDescription(account.reference.enrolledOrigin)
}

@Composable
private fun VaultCard(content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, StudyAccessTheme.inactiveStroke),
        colors = CardDefaults.outlinedCardColors(containerColor = StudyAccessTheme.background),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
    }
}

@Composable
private fun VaultHeading(text: String, section: Boolean = false) {
    Text(
        text,
        style = if (section) StudyAccessTheme.descriptionStyle else StudyAccessTheme.titleStyle,
        color = StudyAccessTheme.primary,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun VaultCardTitle(text: String) {
    Text(
        text,
        color = StudyAccessTheme.primary,
        style = StudyAccessTheme.bodyStyle.copy(fontWeight = FontWeight.SemiBold),
    )
}

@Composable
private fun VaultDescription(text: String) {
    Text(
        text,
        color = StudyAccessTheme.text,
        style = StudyAccessTheme.bodyStyle.copy(fontSize = 16.sp, lineHeight = 22.sp),
    )
}

@Composable
private fun VaultButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = StudyAccessTheme.primary,
            disabledContainerColor = StudyAccessTheme.inactive,
            disabledContentColor = StudyAccessTheme.primary.copy(alpha = 0.60f),
        ),
    ) { Text(text, style = StudyAccessTheme.inputStyle) }
}

@Composable
private fun VaultTextButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = StudyAccessTheme.primary),
    ) { Text(text, style = StudyAccessTheme.labelStyle) }
}
