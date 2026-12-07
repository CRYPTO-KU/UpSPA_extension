package com.upspa.mobile.study

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.upspa.mobile.autofill.ADOBE_ORIGIN
import com.upspa.mobile.autofill.AMAZON_ORIGIN
import com.upspa.mobile.autofill.AMAZON_SIGNUP_EMAIL_MAX_LENGTH
import com.upspa.mobile.autofill.APPLE_ACCOUNT_ORIGIN
import com.upspa.mobile.autofill.ASANA_ORIGIN
import com.upspa.mobile.autofill.BILETINIAL_ORIGIN
import com.upspa.mobile.autofill.BOX_ORIGIN
import com.upspa.mobile.autofill.BOX_SIGNUP_MAX_PASSWORD_LENGTH
import com.upspa.mobile.autofill.DISCORD_MAX_PASSWORD_LENGTH
import com.upspa.mobile.autofill.DISCORD_ORIGIN
import com.upspa.mobile.autofill.DR_ORIGIN
import com.upspa.mobile.autofill.DROPBOX_ORIGIN
import com.upspa.mobile.autofill.EBAY_ORIGIN
import com.upspa.mobile.autofill.EBAY_SIGNUP_EMAIL_MAX_LENGTH
import com.upspa.mobile.autofill.EPIC_GAMES_ORIGIN
import com.upspa.mobile.autofill.FACEBOOK_ORIGIN
import com.upspa.mobile.autofill.FACEBOOK_SIGNUP_MAX_PASSWORD_LENGTH
import com.upspa.mobile.autofill.GITHUB_ORIGIN
import com.upspa.mobile.autofill.GOOGLE_ACCOUNT_ORIGIN
import com.upspa.mobile.autofill.INSTAGRAM_ORIGIN
import com.upspa.mobile.autofill.INSTAGRAM_SIGNUP_MAX_PASSWORD_LENGTH
import com.upspa.mobile.autofill.LINKEDIN_ORIGIN
import com.upspa.mobile.autofill.N11_ORIGIN
import com.upspa.mobile.autofill.NETFLIX_ORIGIN
import com.upspa.mobile.autofill.NETFLIX_SIGNUP_MAX_PASSWORD_LENGTH
import com.upspa.mobile.autofill.OVERLEAF_MAX_PASSWORD_LENGTH
import com.upspa.mobile.autofill.OVERLEAF_ORIGIN
import com.upspa.mobile.autofill.PROTON_ACCOUNT_ORIGIN
import com.upspa.mobile.autofill.QUORA_ORIGIN
import com.upspa.mobile.autofill.REDDIT_ORIGIN
import com.upspa.mobile.autofill.SPOTIFY_ORIGIN
import com.upspa.mobile.autofill.ZOOM_ORIGIN
import com.upspa.mobile.autofill.STACK_OVERFLOW_ORIGIN
import com.upspa.mobile.autofill.STACK_OVERFLOW_SIGNUP_EMAIL_MAX_LENGTH
import com.upspa.mobile.autofill.STEAM_ORIGIN
import com.upspa.mobile.autofill.STUDY_FIXTURE_LABEL
import com.upspa.mobile.autofill.STUDY_FIXTURE_ORIGIN
import com.upspa.mobile.autofill.WORDPRESS_ORIGIN
import com.upspa.mobile.autofill.StudyAutofillAccount
import com.upspa.mobile.autofill.StudyDestination
import com.upspa.mobile.autofill.StudyFillPurpose
import com.upspa.mobile.autofill.StudyNativeAssociation
import com.upspa.mobile.autofill.appleStudySignupPolicy
import com.upspa.mobile.autofill.biletinialStudySignupPolicy
import com.upspa.mobile.autofill.drStudySignupPolicy
import com.upspa.mobile.autofill.dropboxSignupPolicy
import com.upspa.mobile.autofill.githubStudySignupPolicy
import com.upspa.mobile.autofill.googleStudySignupPolicy
import com.upspa.mobile.autofill.isN11StudySignInEmail
import com.upspa.mobile.autofill.isSyntheticStagedAccount
import com.upspa.mobile.autofill.matchesDropboxPendingSignupPolicy
import com.upspa.mobile.autofill.n11StudySignupPolicy
import com.upspa.mobile.autofill.spotifyStudySignupPolicy
import com.upspa.mobile.autofill.stackOverflowStudySignupPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uniffi.upspa_mobile_ffi.NormalizedPasswordPolicy
import uniffi.upspa_mobile_ffi.SecretBytes
import uniffi.upspa_mobile_ffi.StudyAccountInputV1
import uniffi.upspa_mobile_ffi.StudyAccountV1
import uniffi.upspa_mobile_ffi.StudyCommandV1
import uniffi.upspa_mobile_ffi.StudyFailureV1
import uniffi.upspa_mobile_ffi.StudyOutcomeV1

private val fixturePolicy
    get() = NormalizedPasswordPolicy(20u, 32u, true, true, true, true, "!@#\$%^&*", true, emptyList())

internal enum class StudyImportDestination(val label: String, val origin: String) {
    FIXTURE(STUDY_FIXTURE_LABEL, STUDY_FIXTURE_ORIGIN),
    GOOGLE_ACCOUNT("Google / Gmail", GOOGLE_ACCOUNT_ORIGIN),
    ;

    fun account(accountId: String, important: Boolean): StudyAccountInputV1 =
        StudyAccountInputV1(origin, accountId, important, fixturePolicy)
}

private fun alphanumericStudyPolicy(maxLength: UInt) =
    NormalizedPasswordPolicy(16u, maxLength, true, true, true, false, "!@#\$%^&*", true, emptyList())

@Composable
internal fun StudyHome(
    autofillEnabled: Boolean,
    autofillSupported: Boolean,
    onEnableAutofill: () -> Unit,
) {
    val work = rememberStudyWork()
    val context = LocalContext.current
    var status by remember { mutableStateOf<StudyOutcomeV1.Status?>(null) }
    var accounts by remember { mutableStateOf<List<StudyAccountV1>?>(null) }
    var action by remember { mutableStateOf<VaultAction?>(null) }
    var selected by remember { mutableStateOf<StudyAccountV1?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    val savedOrigins = accounts?.filterNot { it.pending }?.map { it.reference.enrolledOrigin }?.toSet()
    var apps by remember(savedOrigins) { mutableStateOf(emptyList<StudyAppCandidate>()) }
    LaunchedEffect(savedOrigins) {
        if (savedOrigins != null) {
            apps = withContext(Dispatchers.IO) { discoverStudyApps(context.applicationContext, savedOrigins) }
        }
    }

    fun openAction(next: VaultAction, account: StudyAccountV1? = null) {
        if ((next == VaultAction.Import || next == VaultAction.Refresh) && status?.exactRecordsEnabled != true) {
            return
        }
        notice = null
        work.clearError()
        selected = account
        action = next
    }

    fun loadStatus() {
        work.run { context ->
            work.expectStatus(studyExecute(context, StudyCommandV1.Status)) { status = it }
        }
    }

    fun unlock(secret: SecretBytes) {
        notice = null
        work.run(secret) { context ->
            val result = studyExecute(context, StudyCommandV1.ListAccounts(secret))
            work.expectAccounts(result) { accounts = it }
        }
    }

    LaunchedEffect(Unit) { loadStatus() }

    val currentStatus = status
    if (currentStatus?.initialized == false) {
        StudySetupScreens(work.busy, work.error) { master, confirmation ->
            work.run(master, confirmation) { context ->
                val result = studyExecute(context, StudyCommandV1.Setup(master, confirmation))
                if (result is StudyOutcomeV1.Updated) {
                    work.expectStatus(studyExecute(context, StudyCommandV1.Status)) {
                        status = it
                        notice = "Your study profile is ready."
                    }
                } else work.report(result)
            }
        }
        return
    }

    StudyLayout("UpSPA Study") {
        if (currentStatus == null) {
            Text(if (work.busy) "Opening the study profile…" else "The study profile is unavailable.")
            if (!work.busy) Button(onClick = ::loadStatus) { Text("Try again") }
        } else {
            if (autofillEnabled) {
                Text("UpSPA Autofill is enabled.")
            } else if (autofillSupported) {
                Text("Enable UpSPA in Android Autofill settings to fill study forms.")
                Button(onClick = onEnableAutofill) { Text("Enable UpSPA Autofill") }
            } else {
                Text("Android Autofill is unavailable for this user.")
            }

            val currentAction = action
            val currentAccounts = accounts
            val currentSelection = selected
            if (currentAction != null) {
                VaultActionScreen(currentAction, currentSelection, work.busy, onBack = {
                    action = null
                    selected = null
                    work.clearError()
                }) {
                    master, extra, confirmation, newAccount ->
                    work.run(*listOfNotNull(master, extra, confirmation).toTypedArray()) { context ->
                        val command = when (currentAction) {
                            VaultAction.Confirm -> StudyCommandV1.ConfirmSignup(
                                master, checkNotNull(currentSelection).reference,
                            )
                            VaultAction.Discard -> StudyCommandV1.CancelSignup(
                                master, checkNotNull(currentSelection).reference,
                            )
                            VaultAction.Rotate -> StudyCommandV1.RotateMaster(
                                master, checkNotNull(extra), checkNotNull(confirmation),
                            )
                            VaultAction.Import -> StudyCommandV1.ImportExact(
                                master, checkNotNull(newAccount), checkNotNull(extra),
                            )
                            VaultAction.Refresh -> StudyCommandV1.RefreshExact(
                                master, checkNotNull(currentSelection).reference, checkNotNull(extra),
                            )
                        }
                        val result = studyExecute(context, command)
                        if (result !is StudyOutcomeV1.Updated) {
                            work.report(result)
                            return@run
                        }

                        val refreshed = if (currentAction == VaultAction.Rotate) null else {
                            studyExecute(context, StudyCommandV1.ListAccounts(master))
                        }
                        work.onScreen {
                            accounts = (refreshed as? StudyOutcomeV1.Accounts)?.accounts
                            action = null
                            selected = null
                            notice = currentAction.success
                        }
                    }
                }
            } else if (currentAccounts == null) {
                Subheading("Vault")
                MasterEntry(work.busy, "Unlock vault", ::unlock)
            } else {
                StudyVaultScreen(
                    accounts = currentAccounts,
                    exactRecordsEnabled = currentStatus.exactRecordsEnabled,
                    apps = apps,
                    onOpenApp = { app ->
                        if (!launchStudyApp(context, app)) notice = "The study app is unavailable."
                    },
                    onOpenFixture = {
                        val fixture = discoverStudyApps(context, emptyList())
                            .singleOrNull { it.origin == STUDY_FIXTURE_ORIGIN }
                        fixture != null && launchStudyApp(context, fixture)
                    },
                    onOpenWebsite = { websiteId, websiteAction ->
                        openStudyWebsite(context, websiteId, websiteAction)
                    },
                    onImport = { openAction(VaultAction.Import) },
                    onRefresh = { openAction(VaultAction.Refresh, it) },
                    onConfirm = { openAction(VaultAction.Confirm, it) },
                    onDiscard = { openAction(VaultAction.Discard, it) },
                    onRotate = { openAction(VaultAction.Rotate) },
                    onLock = {
                        accounts = null
                        notice = null
                        work.clearError()
                    },
                )
            }
        }

        notice?.let { Text(it) }
        WorkStatus(work)
    }
}

private enum class VaultAction(val title: String, val button: String, val success: String) {
    Confirm("Confirm account creation", "Save account", "Account saved."),
    Discard("Discard pending signup", "Discard signup", "Pending signup discarded."),
    Rotate(
        "Change master password",
        "Update master password",
        "Master password updated. Unlock the vault with the new password.",
    ),
    Import("Add an existing account", "Save account", "Account added."),
    Refresh("Refresh saved website record", "Update saved record", "Saved website record updated."),
}

@Composable
private fun VaultActionScreen(
    action: VaultAction,
    account: StudyAccountV1?,
    busy: Boolean,
    onBack: () -> Unit,
    onSubmit: (SecretBytes, SecretBytes?, SecretBytes?, StudyAccountInputV1?) -> Unit,
) {
    var master by remember(action) { mutableStateOf("") }
    var extra by remember(action) { mutableStateOf("") }
    var confirmation by remember(action) { mutableStateOf("") }
    var accountId by remember(action) { mutableStateOf("") }
    var important by remember(action) { mutableStateOf(true) }
    var submitted by remember(action) { mutableStateOf(false) }
    var exactInputError by remember(action) { mutableStateOf(false) }
    var importDestination by remember(action) { mutableStateOf(StudyImportDestination.FIXTURE) }
    val exactEdit = action == VaultAction.Import || action == VaultAction.Refresh
    Subheading(action.title)
    account?.let { Text(it.reference.accountId) }
    when (action) {
        VaultAction.Confirm -> ChecklistItem(
            "I submitted the signup form and saw that the account was created.", submitted, !busy,
        ) { submitted = it }
        VaultAction.Discard -> Text(
            "This removes the pending record from UpSPA. If you already submitted, the fixture account remains.",
        )
        VaultAction.Rotate -> Text("Your saved website accounts will stay usable with the new master password.")
        VaultAction.Import -> {
            ImportDestinationPicker(importDestination, !busy) { destination ->
                importDestination = destination
                accountId = ""
                extra = ""
                exactInputError = false
            }
            Text(importDestination.origin)
            AccountFields(accountId, important, !busy, { accountId = it }, { important = it })
            Text("Enter the disposable account’s current website password.")
        }
        VaultAction.Refresh -> Text(
            "Change the password on the website first. Enter the current password here to update your saved UpSPA record.",
        )
    }
    SecretEntry("Current master password", master, !busy) { master = it }
    when (action) {
        VaultAction.Rotate -> {
            SecretEntry("New master password", extra, !busy) { extra = it }
            SecretEntry("Confirm new master password", confirmation, !busy) { confirmation = it }
        }
        VaultAction.Import, VaultAction.Refresh ->
            SecretEntry("Current website password", extra, !busy) {
                extra = it
                exactInputError = false
            }
        else -> Unit
    }
    if (exactInputError) {
        Text("The entered password must be valid text of up to 1,024 UTF-8 bytes.", color = MaterialTheme.colorScheme.error)
    }
    val ready = when (action) {
        VaultAction.Confirm -> submitted
        VaultAction.Discard -> true
        VaultAction.Rotate -> extra.isNotEmpty() && confirmation.isNotEmpty()
        VaultAction.Import -> accountId.isNotBlank() && extra.isNotEmpty()
        VaultAction.Refresh -> extra.isNotEmpty()
    }
    Button(
        enabled = !busy && ready && master.isNotEmpty() && !exactInputError,
        onClick = {
            val second = if (exactEdit) {
                encodeExactStudyValue(extra) ?: run {
                    exactInputError = true
                    return@Button
                }
            } else {
                extra.takeIf(String::isNotEmpty)?.secretBytes()
            }
            val first = master.secretBytes()
            val third = confirmation.takeIf(String::isNotEmpty)?.secretBytes()
            val details = if (action == VaultAction.Import) {
                importDestination.account(accountId, important)
            } else null
            master = ""
            extra = ""
            confirmation = ""
            onSubmit(first, second, third, details)
        },
    ) { Text(action.button) }
    TextButton(enabled = !busy, onClick = onBack) { Text("Back to vault") }
}

@Composable
private fun ImportDestinationPicker(
    selected: StudyImportDestination,
    enabled: Boolean,
    onSelect: (StudyImportDestination) -> Unit,
) {
    Column(Modifier.selectableGroup()) {
        StudyImportDestination.entries.forEach { destination ->
            val isSelected = destination == selected
            Row(
                modifier = Modifier.fillMaxWidth()
                    .selectable(selected = isSelected, enabled = enabled, role = Role.RadioButton) {
                        if (!isSelected) onSelect(destination)
                    }
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(selected = isSelected, enabled = enabled, onClick = null)
                Text(destination.label)
            }
        }
    }
}

@Composable
internal fun StudyAutofillUnlock(
    destination: StudyDestination,
    nativeAssociation: StudyNativeAssociation?,
    stagedAccount: StudyAutofillAccount?,
    destinationLabel: String,
    matchesSignupAccount: (String) -> Boolean,
    fillsAccountIdentifier: Boolean,
    mayProceed: () -> Boolean,
    onFill: (account: StudyAutofillAccount, value: ByteArray?) -> Unit,
    onCancel: () -> Unit,
) {
    val work = rememberStudyWork()
    var unlockedMaster by remember { mutableStateOf<SecretBytes?>(null) }
    var candidates by remember { mutableStateOf<List<StudyAccountV1>?>(null) }
    var enteringNewAccount by remember { mutableStateOf(false) }
    var accountToConfirm by remember { mutableStateOf<StudyAccountV1?>(null) }

    DisposableEffect(Unit) {
        onDispose { unlockedMaster?.clear() }
    }

    val (origin, purpose) = destination
    val signup = purpose == StudyFillPurpose.SIGN_UP
    fun acceptsAccountIdentifier(accountId: String): Boolean =
        destination.acceptsAccountIdentifier(accountId) && (!signup || matchesSignupAccount(accountId))

    val discordAppSignup = signup && nativeAssociation == StudyNativeAssociation.DISCORD
    val confirmPassword = purpose == StudyFillPurpose.CONFIRM_PASSWORD
    val proton = origin == PROTON_ACCOUNT_ORIGIN
    val confirmationIdentifier = if (proton || origin == WORDPRESS_ORIGIN) "username or email" else "email"
    val confirmationService = when (origin) {
        ASANA_ORIGIN -> "Asana"
        BOX_ORIGIN -> "Box"
        DROPBOX_ORIGIN -> "Dropbox"
        EPIC_GAMES_ORIGIN -> "Epic Games"
        PROTON_ACCOUNT_ORIGIN -> "Proton Mail"
        SPOTIFY_ORIGIN -> "Spotify"
        WORDPRESS_ORIGIN -> "WordPress.com"
        ZOOM_ORIGIN -> "Zoom"
        else -> destinationLabel
    }
    val unlockTitle = when (purpose) {
        StudyFillPurpose.SIGN_UP -> "Unlock UpSPA"
        StudyFillPurpose.IDENTIFIER_ONLY -> when {
            origin == DROPBOX_ORIGIN -> "Fill saved email"
            destination.requiresEmailIdentifier -> "Fill email"
            origin == NETFLIX_ORIGIN -> "Fill email or phone number"
            else -> "Fill username or email"
        }
        StudyFillPurpose.USERNAME_STEP -> if (origin == N11_ORIGIN) "Fill email" else "Sign in"
        StudyFillPurpose.PASSWORD_STEP -> if (origin == N11_ORIGIN) "Fill password" else "Sign in"
        StudyFillPurpose.CONFIRM_PASSWORD -> if (proton) "Fill Proton password" else "Fill $confirmationService password"
        else -> "Sign in"
    }
    val emailOnly = destination.requiresEmailIdentifier || origin in setOf(
        OVERLEAF_ORIGIN, BILETINIAL_ORIGIN, DR_ORIGIN, N11_ORIGIN, STACK_OVERFLOW_ORIGIN, LINKEDIN_ORIGIN, EBAY_ORIGIN,
        INSTAGRAM_ORIGIN, FACEBOOK_ORIGIN, NETFLIX_ORIGIN, BOX_ORIGIN, GITHUB_ORIGIN,
        ADOBE_ORIGIN, AMAZON_ORIGIN, APPLE_ACCOUNT_ORIGIN, DROPBOX_ORIGIN, EPIC_GAMES_ORIGIN, GOOGLE_ACCOUNT_ORIGIN,
    )
    val signupPolicy = when (origin) {
        APPLE_ACCOUNT_ORIGIN -> appleStudySignupPolicy
        PROTON_ACCOUNT_ORIGIN -> alphanumericStudyPolicy(20u)
        OVERLEAF_ORIGIN -> alphanumericStudyPolicy(OVERLEAF_MAX_PASSWORD_LENGTH.toUInt())
        BILETINIAL_ORIGIN -> biletinialStudySignupPolicy
        BOX_ORIGIN -> alphanumericStudyPolicy(BOX_SIGNUP_MAX_PASSWORD_LENGTH)
        DISCORD_ORIGIN -> alphanumericStudyPolicy(DISCORD_MAX_PASSWORD_LENGTH.toUInt())
        DR_ORIGIN -> drStudySignupPolicy
        GITHUB_ORIGIN -> githubStudySignupPolicy
        GOOGLE_ACCOUNT_ORIGIN -> googleStudySignupPolicy
        SPOTIFY_ORIGIN -> spotifyStudySignupPolicy
        ASANA_ORIGIN, QUORA_ORIGIN, REDDIT_ORIGIN, STEAM_ORIGIN, ZOOM_ORIGIN -> alphanumericStudyPolicy(20u)
        DROPBOX_ORIGIN -> dropboxSignupPolicy(nativeAssociation)
        LINKEDIN_ORIGIN, EBAY_ORIGIN, ADOBE_ORIGIN, AMAZON_ORIGIN, EPIC_GAMES_ORIGIN ->
            alphanumericStudyPolicy(20u)
        FACEBOOK_ORIGIN -> alphanumericStudyPolicy(FACEBOOK_SIGNUP_MAX_PASSWORD_LENGTH.toUInt())
        INSTAGRAM_ORIGIN -> alphanumericStudyPolicy(INSTAGRAM_SIGNUP_MAX_PASSWORD_LENGTH.toUInt())
        N11_ORIGIN -> n11StudySignupPolicy
        NETFLIX_ORIGIN -> alphanumericStudyPolicy(NETFLIX_SIGNUP_MAX_PASSWORD_LENGTH.toUInt())
        STACK_OVERFLOW_ORIGIN -> stackOverflowStudySignupPolicy
        STUDY_FIXTURE_ORIGIN -> fixturePolicy
        else -> null
    }

    fun matchesSignupPolicy(record: StudyAccountV1): Boolean =
        !signup || when (origin) {
            APPLE_ACCOUNT_ORIGIN -> record.policy == appleStudySignupPolicy
            DROPBOX_ORIGIN -> matchesDropboxPendingSignupPolicy(nativeAssociation, record.policy)
            GOOGLE_ACCOUNT_ORIGIN -> record.policy == googleStudySignupPolicy
            ASANA_ORIGIN, DISCORD_ORIGIN, QUORA_ORIGIN, REDDIT_ORIGIN, STEAM_ORIGIN, ZOOM_ORIGIN ->
                record.policy == signupPolicy
            SPOTIFY_ORIGIN -> record.policy == spotifyStudySignupPolicy
            else -> true
        }

    fun fill(record: StudyAccountV1) {
        if (!mayProceed() || !matchesSignupPolicy(record) ||
            !acceptsAccountIdentifier(record.reference.accountId)
        ) {
            onCancel()
            return
        }
        val secret = unlockedMaster ?: return
        unlockedMaster = null
        val account = StudyAutofillAccount(record.reference)
        work.run(secret) { context ->
            val result = studyExecute(context, StudyCommandV1.Fill(secret, origin, account.reference(), purpose.engineForm))
            work.deliver(result, { accountId, value ->
                if (accountId == account.accountId) onFill(account, value) else onCancel()
            }) { candidates = null }
        }
    }

    val available = candidates
    if (available == null) {
        StudyUnlockSheet(destinationLabel, unlockTitle, work.busy, work.error, onCancel) { secret ->
            if (!mayProceed()) {
                secret.clear()
                onCancel()
            } else {
                work.run(secret) { context ->
                    val result = studyExecute(context, StudyCommandV1.ListAccounts(secret))
                    work.expectAccounts(result) { listed ->
                        val matching = listed.filter { record ->
                            record.reference.enrolledOrigin == origin && record.pending == signup &&
                                acceptsAccountIdentifier(record.reference.accountId) &&
                                matchesSignupPolicy(record) && when (purpose) {
                                StudyFillPurpose.USERNAME_STEP -> when (origin) {
                                    N11_ORIGIN -> isN11StudySignInEmail(record.reference.accountId)
                                    STUDY_FIXTURE_ORIGIN -> isSyntheticStagedAccount(record.reference.accountId)
                                    else -> false
                                }
                                StudyFillPurpose.PASSWORD_STEP -> StudyAutofillAccount(record.reference) == stagedAccount
                                else -> true
                            }
                        }
                        unlockedMaster?.clear()
                        unlockedMaster = if (signup || matching.isNotEmpty()) {
                            SecretBytes(secret.bytes.copyOf())
                        } else {
                            null
                        }
                        candidates = matching
                        if (signup && matching.isEmpty()) enteringNewAccount = true
                        if (!signup && !confirmPassword && matching.size == 1) fill(matching.single())
                    }
                }
            }
        }
        return
    }

    val accountContent: @Composable ColumnScope.() -> Unit = content@{
        Text(destinationLabel, style = StudyAccessTheme.labelStyle)
        if (signup && enteringNewAccount) {
            if (proton) Text("Enter the same username or email you chose in Proton Mail.")
            if (origin == APPLE_ACCOUNT_ORIGIN) Text("Enter the same email address you entered on the Apple signup form.")
            if (origin == N11_ORIGIN) Text("Enter the same email address you use on n11.")
            if (origin == INSTAGRAM_ORIGIN) Text("Choose your Instagram username on the website.")
            if (origin == GITHUB_ORIGIN) Text("Choose your GitHub username on the website.")
            if (origin == GOOGLE_ACCOUNT_ORIGIN) Text("Enter the same full email address you chose on Google.")
            if (origin == ASANA_ORIGIN) Text("Enter the same email address you verified on Asana.")
            if (origin == QUORA_ORIGIN) Text("Enter the same email address you verified on Quora.")
            if (origin == ZOOM_ORIGIN) Text("Enter the same email address you verified on Zoom.")
            if (discordAppSignup) Text("Enter the same email address you used in Discord.")
            if (origin == REDDIT_ORIGIN) Text("Choose a Reddit username with 3–20 letters, numbers, underscores, or hyphens.")
            if (origin == SPOTIFY_ORIGIN) Text("Enter the same email address you entered on Spotify.")
            if (origin == STEAM_ORIGIN) {
                Text("Enter the same Steam account name. Use 3–64 letters, numbers, or underscores.")
            }
            if (origin == AMAZON_ORIGIN && !fillsAccountIdentifier) {
                Text("Enter the email address shown on Amazon.")
            }
            if (signupPolicy == null) {
                Text("Signup is unavailable for this form.")
                StudySheetCancel(onCancel)
                return@content
            }
            SignupDetails(
                work.busy,
                signupPolicy,
                emailOnly = emailOnly,
                acceptsAccountIdentifier = ::acceptsAccountIdentifier,
                emailMaxLength = when (origin) {
                    AMAZON_ORIGIN -> AMAZON_SIGNUP_EMAIL_MAX_LENGTH
                    STACK_OVERFLOW_ORIGIN -> STACK_OVERFLOW_SIGNUP_EMAIL_MAX_LENGTH
                    EBAY_ORIGIN -> EBAY_SIGNUP_EMAIL_MAX_LENGTH
                    else -> null
                },
            ) { accountId, important ->
                if (!mayProceed() || !acceptsAccountIdentifier(accountId)) {
                    onCancel()
                } else {
                    val secret = unlockedMaster ?: return@SignupDetails
                    val attempt = SecretBytes(secret.bytes.copyOf())
                    work.run(attempt) { context ->
                        val account = StudyAccountInputV1(origin, accountId, important, signupPolicy)
                        val staged = studyExecute(context, StudyCommandV1.PrepareSignup(attempt, account))
                        if (staged !is StudyOutcomeV1.Updated) {
                            work.report(staged)
                            return@run
                        }
                        val listed = studyExecute(context, StudyCommandV1.ListAccounts(attempt))
                        work.expectAccounts(listed) { refreshed ->
                            val matching = refreshed.filter {
                                it.reference.enrolledOrigin == origin && it.pending && matchesSignupPolicy(it) &&
                                    acceptsAccountIdentifier(it.reference.accountId)
                            }
                            candidates = matching
                            enteringNewAccount = false
                            matching.singleOrNull { it.reference.accountId == accountId }?.let(::fill)
                        }
                    }
                }
            }
            if (available.isNotEmpty()) {
                TextButton(enabled = !work.busy, onClick = { enteringNewAccount = false }) {
                    Text("Back to pending signups")
                }
            }
        } else if (confirmPassword && accountToConfirm != null) {
            val selected = checkNotNull(accountToConfirm)
            Subheading("Confirm the $confirmationIdentifier you entered in $confirmationService")
            Text(selected.reference.accountId)
            Button(enabled = !work.busy, onClick = { fill(selected) }) { Text("Fill this password") }
            if (available.size > 1) {
                TextButton(enabled = !work.busy, onClick = { accountToConfirm = null }) { Text("Choose another $confirmationIdentifier") }
            }
        } else {
            if (!signup && available.isEmpty()) {
                Text(
                    when {
                        destination.requiresEmailIdentifier -> "No saved $confirmationService email address."
                        else -> "No saved accounts for this form."
                    },
                )
            }
            if (available.isNotEmpty()) {
                Subheading(
                    when {
                        signup -> "Resume a pending signup"
                        confirmPassword -> "Choose the $confirmationIdentifier you entered in $confirmationService"
                        else -> "Choose an account"
                    },
                )
                if (signup && origin == GOOGLE_ACCOUNT_ORIGIN) {
                    Text("Choose the same email address you selected on Google.")
                }
                if (signup && origin == SPOTIFY_ORIGIN) {
                    Text("Choose the same email address you entered on Spotify.")
                }
                if (signup && origin == QUORA_ORIGIN) {
                    Text("Choose the same email address you verified on Quora.")
                }
                if (signup && origin == ZOOM_ORIGIN) {
                    Text("Choose the same email address you verified on Zoom.")
                }
                if (signup && origin == ASANA_ORIGIN) {
                    Text("Choose the same email address you verified on Asana.")
                }
                if (discordAppSignup) {
                    Text("Choose the same email address you used in Discord.")
                }
                if (signup && origin == STEAM_ORIGIN) {
                    Text("Choose the same account name you entered on Steam.")
                }
                if (signup && origin == AMAZON_ORIGIN && !fillsAccountIdentifier) {
                    Text("Choose the email address shown on Amazon.")
                }
            }
            available.forEach { account ->
                Button(enabled = !work.busy, onClick = {
                    if (confirmPassword) accountToConfirm = account else fill(account)
                }) { Text(account.reference.accountId) }
            }
            if (signup) {
                TextButton(enabled = !work.busy, onClick = { enteringNewAccount = true }) {
                    Text("Create another account")
                }
            }
        }
        AccessStatus(work.busy, work.error)
        StudySheetCancel(onCancel)
    }
    if (signup) {
        StudyAccessSheet {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AccessHeading(
                    when (origin) {
                        STUDY_FIXTURE_ORIGIN -> "Create an account for $STUDY_FIXTURE_LABEL"
                        PROTON_ACCOUNT_ORIGIN -> "Create a Proton account"
                        else -> "Create an account"
                    },
                )
                accountContent()
            }
        }
    } else {
        Surface(Modifier.fillMaxSize()) {
            val title = if (purpose == StudyFillPurpose.IDENTIFIER_ONLY || confirmPassword) unlockTitle else "Sign in with UpSPA"
            StudyLayout(title, content = accountContent)
        }
    }
}

@Composable
private fun SignupDetails(
    busy: Boolean,
    policy: NormalizedPasswordPolicy,
    emailOnly: Boolean,
    acceptsAccountIdentifier: (String) -> Boolean,
    emailMaxLength: Int?,
    onSubmit: (String, Boolean) -> Unit,
) {
    var accountId by remember { mutableStateOf("") }
    var important by remember { mutableStateOf(true) }
    var review by remember { mutableStateOf(false) }
    val exceededLimit = emailMaxLength?.takeIf { accountId.length > it }
    val valid = exceededLimit == null && acceptsAccountIdentifier(accountId) && if (emailOnly) {
        android.util.Patterns.EMAIL_ADDRESS.matcher(accountId).matches()
    } else {
        accountId.isNotBlank()
    }
    if (!review) {
        AccountFields(accountId, important, !busy, { accountId = it }, { important = it }, emailOnly)
        if (exceededLimit != null) {
            Text("Email address must be $exceededLimit characters or fewer.", style = StudyAccessTheme.warningStyle)
        }
        AccessButton("Review password settings", !busy && valid) { review = true }
    } else {
        Subheading("Password settings")
        Text(accountId)
        Text(if (important) "Important" else "Low Priority")
        val characterTypes = listOfNotNull(
            "uppercase letters".takeIf { policy.requireUpper },
            "lowercase letters".takeIf { policy.requireLower },
            "numbers".takeIf { policy.requireDigit },
            "symbols".takeIf { policy.requireSymbol },
        ).joinToString(", ")
        Text("${policy.minLen}–${policy.maxLen} characters using $characterTypes.")
        if (policy.requireSymbol) Text("Allowed symbols are ${policy.allowedSymbols}. Spaces are excluded.")
        Text("After UpSPA fills the form, submit it yourself. Confirm success in the UpSPA vault to save the account.")
        AccessButton("Fill out the form", !busy && valid) { onSubmit(accountId, important) }
        TextButton(enabled = !busy, onClick = { review = false }) { Text("Back to account details") }
    }
}

@Composable
private fun AccountFields(
    accountId: String,
    important: Boolean,
    enabled: Boolean,
    onAccount: (String) -> Unit,
    onPriority: (Boolean) -> Unit,
    emailOnly: Boolean = false,
) {
    OutlinedTextField(
        value = accountId,
        onValueChange = onAccount,
        label = { Text(if (emailOnly) "Email address" else "Website username or email") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false),
        singleLine = true,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
    ChecklistItem("This account is important.", important, enabled, onPriority)
}

@Composable
private fun StudyLayout(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        content()
    }
}

@Composable
private fun Subheading(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun ChecklistItem(label: String, checked: Boolean, enabled: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChecked),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Checkbox(checked, onCheckedChange = null, enabled = enabled)
        Text(label)
    }
}

@Composable
private fun MasterEntry(busy: Boolean, label: String, onSubmit: (SecretBytes) -> Unit) {
    var master by remember { mutableStateOf("") }
    SecretEntry("Master password", master, !busy) { master = it }
    Button(
        enabled = !busy && master.isNotEmpty(),
        onClick = {
            val secret = master.secretBytes()
            master = ""
            onSubmit(secret)
        },
    ) { Text(label) }
}

@Composable
private fun SecretEntry(label: String, value: String, enabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun WorkStatus(work: StudyWork) {
    if (work.busy) Text("Working…")
    work.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}

private fun String.secretBytes() = SecretBytes(encodeToByteArray())
private fun SecretBytes.clear() = bytes.fill(0)

@Composable
private fun rememberStudyWork(): StudyWork {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    return remember(context, scope) { StudyWork(context, scope) }
}

private class StudyWork(private val context: Context, private val scope: CoroutineScope) {
    private var operations by mutableStateOf(0)
    val busy: Boolean get() = operations > 0
    var error by mutableStateOf<String?>(null)
        private set

    fun clearError() {
        error = null
    }

    fun run(vararg secrets: SecretBytes, operation: suspend (Context) -> Unit) {
        operations += 1
        error = null
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                withContext(Dispatchers.IO) { operation(context) }
            } finally {
                secrets.forEach { it.clear() }
                operations -= 1
            }
        }
    }

    suspend fun onScreen(action: () -> Unit) = withContext(Dispatchers.Main) { action() }

    suspend fun expectStatus(result: StudyOutcomeV1, onStatus: (StudyOutcomeV1.Status) -> Unit) {
        if (result is StudyOutcomeV1.Status) onScreen { onStatus(result) } else report(result)
    }

    suspend fun expectAccounts(result: StudyOutcomeV1, onAccounts: (List<StudyAccountV1>) -> Unit) {
        if (result is StudyOutcomeV1.Accounts) onScreen { onAccounts(result.accounts) } else report(result)
    }

    suspend fun deliver(
        result: StudyOutcomeV1,
        onFill: (String, ByteArray?) -> Unit,
        onRejected: () -> Unit,
    ) {
        if (result is StudyOutcomeV1.Filled) {
            try {
                onScreen { onFill(result.accountId, result.value?.bytes) }
            } finally {
                result.value?.clear()
            }
        } else {
            report(result)
            onScreen(onRejected)
        }
    }

    suspend fun report(result: StudyOutcomeV1) {
        onScreen {
            error = when ((result as? StudyOutcomeV1.Rejected)?.reason) {
                StudyFailureV1.WRONG_MASTER -> "That master password didn’t unlock UpSPA."
                StudyFailureV1.INVALID_INPUT -> "Check the account details and password confirmation."
                StudyFailureV1.ACCOUNT_EXISTS -> "This username already has a saved account or pending signup."
                StudyFailureV1.STALE_RECORD, StudyFailureV1.STORAGE_CONFLICT ->
                    "The account record changed. Lock and reopen the vault or start a fresh Autofill request."
                StudyFailureV1.NOT_INITIALIZED -> "Set up your study profile in UpSPA first."
                StudyFailureV1.EXACT_RECORDS_DISABLED -> "This action is disabled in this study build."
                else -> "UpSPA couldn’t complete this action."
            }
        }
    }
}
