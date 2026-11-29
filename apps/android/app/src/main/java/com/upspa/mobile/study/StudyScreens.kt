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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.upspa.mobile.autofill.STUDY_FIXTURE_ORIGIN
import com.upspa.mobile.autofill.StudyFillPurpose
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
import uniffi.upspa_mobile_ffi.StudyFormV1
import uniffi.upspa_mobile_ffi.StudyOutcomeV1

private val fixturePolicy
    get() = NormalizedPasswordPolicy(20u, 32u, true, true, true, true, "!@#\$%^&*", true, emptyList())

@Composable
internal fun StudyHome(
    autofillEnabled: Boolean,
    autofillSupported: Boolean,
    onEnableAutofill: () -> Unit,
) {
    val work = rememberStudyWork()
    var status by remember { mutableStateOf<StudyOutcomeV1.Status?>(null) }
    var accounts by remember { mutableStateOf<List<StudyAccountV1>?>(null) }
    var action by remember { mutableStateOf<VaultAction?>(null) }
    var selected by remember { mutableStateOf<StudyAccountV1?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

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

    StudyLayout("UpSPA Study") {
        val currentStatus = status
        if (currentStatus == null) {
            Text(if (work.busy) "Opening the study profile…" else "The study profile is unavailable.")
            if (!work.busy) Button(onClick = ::loadStatus) { Text("Try again") }
        } else if (!currentStatus.initialized) {
            StudySetup(work.busy) { master, confirmation ->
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
                Vault(
                    accounts = currentAccounts,
                    exactRecordsEnabled = currentStatus.exactRecordsEnabled,
                    onLock = {
                        accounts = null
                        notice = null
                        work.clearError()
                    },
                    onAction = { next, account ->
                        notice = null
                        work.clearError()
                        selected = account
                        action = next
                    },
                )
            }
        }

        notice?.let { Text(it) }
        WorkStatus(work)
    }
}

@Composable
private fun StudySetup(
    busy: Boolean,
    onSetup: (SecretBytes, SecretBytes) -> Unit,
) {
    var master by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var disposable by remember { mutableStateOf(false) }
    var remembered by remember { mutableStateOf(false) }
    var local by remember { mutableStateOf(false) }
    Subheading("Set up your study profile")
    Text("Choose a master password of at least 8 characters. Use a different password for your study accounts.")
    SecretEntry("Master password", master, !busy) { master = it }
    SecretEntry("Confirm master password", confirmation, !busy) { confirmation = it }
    ChecklistItem("I’m using disposable study accounts.", disposable, !busy) { disposable = it }
    ChecklistItem("I can remember my study master password.", remembered, !busy) { remembered = it }
    ChecklistItem("I’ll use this phone for my study profile.", local, !busy) { local = it }
    Button(
        enabled = !busy && master.isNotEmpty() && confirmation.isNotEmpty() &&
            disposable && remembered && local,
        onClick = {
            val first = master.secretBytes()
            val second = confirmation.secretBytes()
            master = ""
            confirmation = ""
            onSetup(first, second)
        },
    ) { Text("Create study profile") }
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
private fun Vault(
    accounts: List<StudyAccountV1>,
    exactRecordsEnabled: Boolean,
    onLock: () -> Unit,
    onAction: (VaultAction, StudyAccountV1?) -> Unit,
) {
    Subheading("Vault")
    TextButton(onClick = onLock) { Text("Lock vault") }
    val saved = accounts.filterNot { it.pending }
    for ((important, title) in listOf(true to "Important", false to "Low Priority")) {
        Subheading(title)
        val group = saved.filter { it.important == important }
        if (group.isEmpty()) Text("No saved accounts.")
        group.forEach { account ->
            Text(account.reference.accountId)
            Text(account.reference.enrolledOrigin, style = MaterialTheme.typography.bodySmall)
            if (exactRecordsEnabled) {
                TextButton(onClick = { onAction(VaultAction.Refresh, account) }) {
                    Text("Refresh saved record")
                }
            }
        }
    }

    val pending = accounts.filter { it.pending }
    if (pending.isNotEmpty()) {
        Subheading("Pending signups")
        pending.forEach { account ->
            Text(account.reference.accountId)
            Text(account.reference.enrolledOrigin, style = MaterialTheme.typography.bodySmall)
            Text(if (account.important) "Important" else "Low Priority")
            Text("To resume, open the signup form and select UpSPA again.")
            if (account.confirmable) {
                TextButton(onClick = { onAction(VaultAction.Confirm, account) }) {
                    Text("Confirm account creation")
                }
            }
            TextButton(onClick = { onAction(VaultAction.Discard, account) }) { Text("Discard signup") }
        }
    }

    Subheading("Add another account")
    Text("To create a new account, open the fixture signup form and select UpSPA.")
    if (exactRecordsEnabled) {
        Button(onClick = { onAction(VaultAction.Import, null) }) { Text("Add an existing account") }
    } else {
        Text("Adding existing accounts and refreshing saved records are disabled in this build.")
    }
    TextButton(onClick = { onAction(VaultAction.Rotate, null) }) { Text("Change master password") }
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
            Text(STUDY_FIXTURE_ORIGIN)
            AccountFields(accountId, important, !busy, { accountId = it }, { important = it })
            Text("Enter the disposable account’s current website password.")
        }
        VaultAction.Refresh -> Text("This changes the saved UpSPA record only. Use the website to change its password.")
    }
    SecretEntry("Current master password", master, !busy) { master = it }
    when (action) {
        VaultAction.Rotate -> {
            SecretEntry("New master password", extra, !busy) { extra = it }
            SecretEntry("Confirm new master password", confirmation, !busy) { confirmation = it }
        }
        VaultAction.Import, VaultAction.Refresh ->
            SecretEntry("Current website password", extra, !busy) { extra = it }
        else -> Unit
    }
    val ready = when (action) {
        VaultAction.Confirm -> submitted
        VaultAction.Discard -> true
        VaultAction.Rotate -> extra.isNotEmpty() && confirmation.isNotEmpty()
        VaultAction.Import -> accountId.isNotBlank() && extra.isNotEmpty()
        VaultAction.Refresh -> extra.isNotEmpty()
    }
    Button(
        enabled = !busy && ready && master.isNotEmpty(),
        onClick = {
            val first = master.secretBytes()
            val second = extra.takeIf(String::isNotEmpty)?.secretBytes()
            val third = confirmation.takeIf(String::isNotEmpty)?.secretBytes()
            val details = if (action == VaultAction.Import) {
                StudyAccountInputV1(STUDY_FIXTURE_ORIGIN, accountId, important, fixturePolicy)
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
internal fun StudyAutofillUnlock(
    origin: String,
    purpose: StudyFillPurpose,
    mayProceed: () -> Boolean,
    onFill: (username: String, value: ByteArray?) -> Unit,
    onCancel: () -> Unit,
) {
    val work = rememberStudyWork()
    var unlockedMaster by remember { mutableStateOf<SecretBytes?>(null) }
    var candidates by remember { mutableStateOf<List<StudyAccountV1>?>(null) }
    var enteringNewAccount by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { unlockedMaster?.clear() }
    }

    val signup = purpose == StudyFillPurpose.SIGN_UP
    val form = if (signup) StudyFormV1.SIGN_UP else StudyFormV1.SIGN_IN

    fun fill(record: StudyAccountV1) {
        if (!mayProceed()) {
            onCancel()
            return
        }
        val secret = unlockedMaster ?: return
        unlockedMaster = null
        work.run(secret) { context ->
            val result = studyExecute(context, StudyCommandV1.Fill(secret, origin, record.reference, form))
            work.deliver(result, onFill) { candidates = null }
        }
    }

    StudyLayout(if (signup) "Create a study account" else "Sign in with UpSPA") {
        Text(origin)
        val available = candidates
        if (available == null) {
            MasterEntry(work.busy, "Unlock UpSPA") { secret ->
                if (!mayProceed()) {
                    secret.clear()
                    onCancel()
                } else {
                    work.run(secret) { context ->
                        val result = studyExecute(context, StudyCommandV1.ListAccounts(secret))
                        work.expectAccounts(result) { listed ->
                            val matching = listed.filter { it.reference.enrolledOrigin == origin && it.pending == signup }
                            unlockedMaster?.clear()
                            unlockedMaster = if (signup || matching.isNotEmpty()) {
                                SecretBytes(secret.bytes.copyOf())
                            } else {
                                null
                            }
                            when {
                                signup && matching.isEmpty() -> enteringNewAccount = true
                                !signup && matching.size == 1 -> {
                                    candidates = matching
                                    fill(matching.single())
                                }
                            }
                            candidates = matching
                        }
                    }
                }
            }
        } else if (signup && enteringNewAccount) {
            SignupDetails(work.busy) { accountId, important ->
                if (!mayProceed()) {
                    onCancel()
                } else {
                    val secret = unlockedMaster
                    if (secret != null) {
                        val attempt = SecretBytes(secret.bytes.copyOf())
                        work.run(attempt) { context ->
                            val account = StudyAccountInputV1(origin, accountId, important, fixturePolicy)
                            val staged = studyExecute(context, StudyCommandV1.PrepareSignup(attempt, account))
                            if (staged !is StudyOutcomeV1.Updated) {
                                work.report(staged)
                                return@run
                            }
                            val listed = studyExecute(context, StudyCommandV1.ListAccounts(attempt))
                            work.expectAccounts(listed) { refreshed ->
                                val matching = refreshed.filter { it.reference.enrolledOrigin == origin && it.pending }
                                candidates = matching
                                enteringNewAccount = false
                                matching.singleOrNull { it.reference.accountId == accountId }?.let(::fill)
                            }
                        }
                    }
                }
            }
            if (available.isNotEmpty()) {
                TextButton(enabled = !work.busy, onClick = { enteringNewAccount = false }) {
                    Text("Back to pending signups")
                }
            }
        } else {
            if (!signup && available.isEmpty()) Text("No saved accounts for this form.")
            if (available.isNotEmpty()) Subheading(if (signup) "Resume a pending signup" else "Choose an account")
            available.forEach { account ->
                Button(enabled = !work.busy, onClick = { fill(account) }) { Text(account.reference.accountId) }
            }
            if (signup) {
                TextButton(enabled = !work.busy, onClick = { enteringNewAccount = true }) {
                    Text("Create another account")
                }
            }
        }
        WorkStatus(work)
        TextButton(onClick = onCancel) { Text("Cancel") }
    }
}

@Composable
private fun SignupDetails(busy: Boolean, onSubmit: (String, Boolean) -> Unit) {
    var accountId by remember { mutableStateOf("") }
    var important by remember { mutableStateOf(true) }
    var review by remember { mutableStateOf(false) }
    if (!review) {
        AccountFields(accountId, important, !busy, { accountId = it }, { important = it })
        Button(enabled = !busy && accountId.isNotBlank(), onClick = { review = true }) {
            Text("Review password settings")
        }
    } else {
        Subheading("Password settings")
        Text(accountId)
        Text(if (important) "Important" else "Low Priority")
        val policy = fixturePolicy
        Text("${policy.minLen}–${policy.maxLen} characters using uppercase and lowercase letters, numbers, and symbols.")
        Text("Allowed symbols are ${policy.allowedSymbols}. Spaces are excluded.")
        Text("After UpSPA fills the form, submit it yourself. Confirm success in the UpSPA vault to save the account.")
        Button(enabled = !busy, onClick = { onSubmit(accountId, important) }) { Text("Fill signup form") }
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
) {
    OutlinedTextField(
        value = accountId,
        onValueChange = onAccount,
        label = { Text("Website username or email") },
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
