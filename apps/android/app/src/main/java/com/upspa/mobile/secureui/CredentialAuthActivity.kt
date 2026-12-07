package com.upspa.mobile.secureui

import android.app.assist.AssistStructure
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.autofill.Dataset
import android.service.autofill.FillResponse
import android.view.View
import android.view.WindowManager
import android.view.autofill.AutofillManager
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.upspa.mobile.BuildConfig
import com.upspa.mobile.R
import com.upspa.mobile.autofill.AuthRequestBinding
import com.upspa.mobile.autofill.EXTRA_STUDY_CONTINUATION
import com.upspa.mobile.autofill.FieldClassifier
import com.upspa.mobile.autofill.StudyAutofillAccount
import com.upspa.mobile.autofill.StudyContinuationTarget
import com.upspa.mobile.autofill.StudyFillPurpose
import com.upspa.mobile.autofill.StudySignInRequest
import com.upspa.mobile.autofill.authFields
import com.upspa.mobile.autofill.autofillAuthRequests
import com.upspa.mobile.autofill.isVerifiedChromeStudyCallerAlias
import com.upspa.mobile.autofill.isVerifiedDiscordStudyCallerAlias
import com.upspa.mobile.autofill.studyAutofillContinuations
import com.upspa.mobile.autofill.verifyStudyForm
import com.upspa.mobile.autofill.verifyStudyNativeAssociation
import com.upspa.mobile.engine.TemplateCredentialEngine
import com.upspa.mobile.study.StudyAutofillUnlock
import java.nio.charset.CharacterCodingException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withTimeoutOrNull

class CredentialAuthActivity : ComponentActivity() {
    private var requestToken: String? = null
    private var wasFocused = false
    private val handler = Handler(Looper.getMainLooper())
    private val expire = Runnable { cancelAndFinish() }
    private val nativeAssociationVerified = mutableStateOf<Boolean?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE,
        )
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS

        val binding = readFrameworkBinding()
        val token = requestToken
        val remaining = if (token == null || binding == null) null else {
            autofillAuthRequests.remainingMillis(token, binding)
        }
        if (savedInstanceState != null || binding == null || token == null || remaining == null) {
            cancelAndFinish()
            return
        }

        handler.postDelayed(expire, remaining)
        onBackPressedDispatcher.addCallback(this) { cancelAndFinish() }
        val nativeAssociation = binding.nativeAssociation
        if (nativeAssociation != null) {
            // A platform DNS call can outlive interruption. The protected request times out
            // independently, and an eventual network result cannot authorize it afterward.
            val lookup = lifecycleScope.async(Dispatchers.IO) {
                runInterruptible { verifyStudyNativeAssociation(applicationContext, nativeAssociation) }
            }
            lifecycleScope.launch {
                val verified = try {
                    withTimeoutOrNull(6_000L) { lookup.await() } == true
                } finally {
                    lookup.cancel()
                }
                if (isFinishing || readFrameworkBinding() != binding || !autofillAuthRequests.isPending(token, binding)) {
                    cancelAndFinish()
                } else {
                    nativeAssociationVerified.value = verified
                }
            }
        }
        setContent {
            MaterialTheme {
                val destination = binding.studyDestination
                if (nativeAssociation != null && nativeAssociationVerified.value != true) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Text(
                                if (nativeAssociationVerified.value == null) "Verifying ${nativeAssociation.label}…"
                                else "UpSPA could not verify ${nativeAssociation.label} for this request.",
                            )
                            Button(onClick = ::cancelAndFinish) { Text("Cancel") }
                        }
                    }
                } else if (destination != null) {
                    StudyAutofillUnlock(
                        destination = destination,
                        nativeAssociation = nativeAssociation,
                        stagedAccount = (binding.step as? StudySignInRequest.Password)?.account,
                        destinationLabel = binding.chromeIdentity?.displayHostname ?: destination.origin,
                        matchesSignupAccount = { accountId -> binding.chromeIdentity?.matchesSignupAccount(accountId) != false },
                        fillsAccountIdentifier = binding.fields.any {
                            it.role == FieldClassifier.Role.EMAIL || it.role == FieldClassifier.Role.USERNAME
                        },
                        mayProceed = { canDeliver(token, binding) },
                        onFill = { account, value -> deliverStudyDataset(token, binding, account, value) },
                        onCancel = ::cancelAndFinish,
                    )
                } else {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Text("UpSPA template unlock", style = MaterialTheme.typography.headlineMedium)
                            Text("Requesting package: ${binding.target.packageName}")
                            Text(
                                "No password is collected in this bootstrap. Continuing returns a " +
                                    "synthetic value only to prove the Autofill lifecycle.",
                            )
                            Button(onClick = {
                                deliverDataset(token, binding, R.string.template_entry, valueFor = TemplateCredentialEngine::valueFor)
                            }) {
                                Text("Continue with template credential")
                            }
                            Button(onClick = ::cancelAndFinish) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }
        }
    }

    private fun readFrameworkBinding(): AuthRequestBinding? {
        return try {
            val token = intent.getStringExtra(EXTRA_REQUEST_TOKEN) ?: return null
            requestToken = token
            val caller = callingActivity ?: return null
            val structure = IntentCompat.getParcelableExtra(
                intent,
                AutofillManager.EXTRA_ASSIST_STRUCTURE,
                AssistStructure::class.java,
            ) ?: return null
            val target = structure.activityComponent ?: return null
            val verified = if (BuildConfig.STUDY_BUILD) {
                verifyStudyForm(this, structure) ?: return null
            } else {
                null
            }
            if (caller != target &&
                !isVerifiedChromeStudyCallerAlias(packageManager, caller, target, verified?.chromeIdentity) &&
                !packageManager.isVerifiedDiscordStudyCallerAlias(caller, target, verified?.nativeAssociation)
            ) return null
            val result = verified?.classified ?: FieldClassifier.classify(structure)
            val step = when (verified?.destination?.purpose) {
                StudyFillPurpose.USERNAME_STEP ->
                    autofillAuthRequests.bindingFor(token)?.step as? StudySignInRequest.Identifier ?: return null
                StudyFillPurpose.PASSWORD_STEP -> {
                    val issued = autofillAuthRequests.bindingFor(token)?.step as? StudySignInRequest.Password ?: return null
                    val state = intent.getBundleExtra(AutofillManager.EXTRA_CLIENT_STATE)
                    val handle = state?.getString(EXTRA_STUDY_CONTINUATION) ?: return null
                    issued.takeIf {
                        it.handle == handle && it.account.accountId == verified.stagedAccountId &&
                            it.account.origin == verified.destination.origin
                    } ?: return null
                }
                else -> null
            }
            AuthRequestBinding(
                target = target,
                fields = result.fillable.authFields(),
                studyDestination = verified?.destination,
                chromeIdentity = verified?.chromeIdentity,
                step = step,
                nativeAssociation = verified?.nativeAssociation,
                matchedFormFieldIds = verified?.matchedFormFieldIds,
            )
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun canDeliver(token: String, binding: AuthRequestBinding): Boolean =
        !isFinishing && hasWindowFocus() && readFrameworkBinding() == binding &&
            (binding.nativeAssociation == null || nativeAssociationVerified.value == true) &&
            requestToken == token && autofillAuthRequests.isPending(token, binding)

    private fun deliverStudyDataset(
        token: String,
        binding: AuthRequestBinding,
        account: StudyAutofillAccount,
        value: ByteArray?,
    ) {
        try {
            val destination = binding.studyDestination ?: return cancelAndFinish()
            val purpose = destination.purpose
            if (account.accountId.isEmpty() || account.origin != destination.origin ||
                !destination.acceptsAccountIdentifier(account.accountId) ||
                binding.chromeIdentity?.matchesSignupAccount(account.accountId) == false
            ) {
                cancelAndFinish()
                return
            }
            if (purpose == StudyFillPurpose.IDENTIFIER_ONLY || purpose == StudyFillPurpose.USERNAME_STEP) {
                if (value != null) return cancelAndFinish()
                val continuationAccount = if (purpose == StudyFillPurpose.USERNAME_STEP) {
                    if (binding.step !is StudySignInRequest.Identifier) return cancelAndFinish()
                    account
                } else {
                    val verifiedTarget = (binding.chromeIdentity != null) xor (binding.nativeAssociation != null)
                    if (!verifiedTarget || binding.step != null) return cancelAndFinish()
                    null
                }
                deliverDataset(token, binding, R.string.study_locked_entry, accountToContinue = continuationAccount) { role ->
                    check(role == FieldClassifier.Role.USERNAME || role == FieldClassifier.Role.EMAIL)
                    account.accountId
                }
                return
            }
            if (purpose == StudyFillPurpose.PASSWORD_STEP &&
                (binding.step as? StudySignInRequest.Password)?.account != account
            ) return cancelAndFinish()
            if (value == null || value.isEmpty()) return cancelAndFinish()
            // AutofillValue requires a CharSequence. Convert strictly and only at the OS boundary.
            val text = value.decodeToString(throwOnInvalidSequence = true)
            deliverDataset(token, binding, R.string.study_locked_entry) { role ->
                when (role) {
                    FieldClassifier.Role.USERNAME, FieldClassifier.Role.EMAIL -> account.accountId
                    FieldClassifier.Role.PASSWORD_CURRENT, FieldClassifier.Role.PASSWORD_NEW -> text
                    else -> error("Unqualified study field")
                }
            }
        } catch (_: RuntimeException) {
            cancelAndFinish()
        } catch (_: CharacterCodingException) {
            cancelAndFinish()
        } finally {
            value?.fill(0)
        }
    }

    private fun deliverDataset(
        token: String,
        binding: AuthRequestBinding,
        title: Int,
        accountToContinue: StudyAutofillAccount? = null,
        valueFor: (FieldClassifier.Role) -> String,
    ) {
        if (!canDeliver(token, binding)) {
            cancelAndFinish()
            return
        }
        val deadline = autofillAuthRequests.deadlineMillis(token, binding) ?: return cancelAndFinish()
        val authorized = autofillAuthRequests.consume(token, binding)
        if (authorized == null) {
            cancelAndFinish()
            return
        }

        val presentation = RemoteViews(packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, getString(title))
        }

        @Suppress("DEPRECATION")
        val dataset = Dataset.Builder()
        authorized.fields.forEach { field ->
            @Suppress("DEPRECATION")
            dataset.setValue(
                field.id,
                AutofillValue.forText(valueFor(field.role)),
                presentation,
            )
        }

        val filled = dataset.build()
        val result = Intent()
        if (binding.studyDestination != null) {
            result.putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, filled)
            result.putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT_EPHEMERAL_DATASET, true)
            if (accountToContinue != null) {
                val first = binding.step as? StudySignInRequest.Identifier ?: return cancelAndFinish()
                val target = StudyContinuationTarget(binding.target, binding.chromeIdentity)
                val handle = studyAutofillContinuations.issue(target, first.requestId, accountToContinue, deadline)
                    ?: return cancelAndFinish()
                val clientState = Bundle().apply { putString(EXTRA_STUDY_CONTINUATION, handle) }
                result.putExtra(AutofillManager.EXTRA_CLIENT_STATE, clientState)
            }
        } else {
            val response = FillResponse.Builder().addDataset(filled).build()
            result.putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, response)
        }
        setResult(RESULT_OK, result)
        finish()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (wasFocused && !hasFocus && !isFinishing) cancelAndFinish()
        wasFocused = hasFocus
    }

    override fun onPause() {
        super.onPause()
        if (!isFinishing) cancelAndFinish()
    }

    override fun onDestroy() {
        handler.removeCallbacks(expire)
        super.onDestroy()
    }

    private fun cancelAndFinish() {
        if (isFinishing) return
        requestToken?.let(autofillAuthRequests::cancel)
        setResult(RESULT_CANCELED, Intent().putExtras(Bundle.EMPTY))
        finish()
    }

    companion object {
        private const val EXTRA_REQUEST_TOKEN = "com.upspa.mobile.extra.REQUEST_TOKEN"

        fun newIntent(context: Context, requestToken: String): Intent =
            Intent(context, CredentialAuthActivity::class.java)
                .putExtra(EXTRA_REQUEST_TOKEN, requestToken)
    }
}
