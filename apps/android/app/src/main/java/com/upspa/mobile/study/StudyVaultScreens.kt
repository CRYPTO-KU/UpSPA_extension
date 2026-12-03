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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upspa.mobile.autofill.STUDY_FIXTURE_ORIGIN
import uniffi.upspa_mobile_ffi.StudyAccountV1

private enum class VaultPage { Vault, Add, Apps, Websites }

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
        VaultPage.Apps -> InstalledApps(apps, exactRecordsEnabled, onOpenApp, onImport, dismissPage)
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
        VaultDescription("Website links open in Chrome. Overleaf sign-in and signup have UpSPA Autofill integration.")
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
            if (website.id == "overleaf") {
                VaultDescription("Sign-in and signup require Chrome 135 or later with UpSPA selected for Autofill.")
            } else {
                VaultDescription("Chrome links are available for this website. Autofill has yet to be qualified.")
            }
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
    onImport: () -> Unit,
    onBack: () -> Unit,
) {
    var selected by remember { mutableStateOf<StudyAppCandidate?>(null) }
    val current = selected?.takeIf { it in apps }
    VaultHeading("Find installed apps")
    if (current != null) {
        VaultCard {
            VaultCardTitle(current.label)
            VaultDescription(current.origin)
        }
        if (current.origin == STUDY_FIXTURE_ORIGIN) {
            VaultButton("Create a website account", { onOpenApp(current) })
            VaultButton("Add an existing account", onImport, enabled = exactRecordsEnabled)
            if (!exactRecordsEnabled) {
                VaultDescription("Saving an existing password is disabled in this study build.")
            }
        } else {
            VaultButton("Open ${current.label}", { onOpenApp(current) })
        }
        VaultTextButton("Back to installed apps", { selected = null })
    } else if (apps.isEmpty()) {
        VaultDescription("No supported installed apps are available.")
    } else {
        VaultDescription("Choose an app to see available account actions.")
        apps.forEach { app ->
            VaultOptionCard(onClick = { selected = app }) {
                VaultCardTitle(app.label)
                VaultDescription(app.origin)
            }
        }
    }
    VaultTextButton("Back to add account", onBack)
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
