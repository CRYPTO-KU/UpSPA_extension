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
import com.upspa.mobile.autofill.FieldClassifier
import com.upspa.mobile.autofill.PROTON_ACCOUNT_ORIGIN
import com.upspa.mobile.autofill.PROTON_MAIL_PACKAGE
import com.upspa.mobile.autofill.PROTON_MAIL_SIGNER
import com.upspa.mobile.autofill.authFields
import com.upspa.mobile.autofill.autofillAuthRequests
import com.upspa.mobile.autofill.verifyProtonMailAssociation
import com.upspa.mobile.autofill.verifyStudyForm
import com.upspa.mobile.engine.TemplateCredentialEngine
import com.upspa.mobile.study.StudyAutofillUnlock
import java.nio.charset.CharacterCodingException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withTimeoutOrNull

class CredentialAuthActivity : ComponentActivity() {
    private var requestToken: String? = null
    private var wasFocused = false
    private val handler = Handler(Looper.getMainLooper())
    private val expire = Runnable { cancelAndFinish() }
    private val protonAssociation = mutableStateOf<Boolean?>(null)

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
        val verifyProton = binding.isProtonMailRequest()
        if (verifyProton) {
            lifecycleScope.launch {
                val verified = withTimeoutOrNull(6_000L) {
                    runInterruptible(Dispatchers.IO) { verifyProtonMailAssociation(PROTON_MAIL_SIGNER) }
                } == true
                if (isFinishing || readFrameworkBinding() != binding || !autofillAuthRequests.isPending(token, binding)) {
                    cancelAndFinish()
                } else {
                    protonAssociation.value = verified
                }
            }
        }
        setContent {
            MaterialTheme {
                val destination = binding.studyDestination
                if (verifyProton && protonAssociation.value != true) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Text(
                                if (protonAssociation.value == null) "Verifying Proton Mail…"
                                else "UpSPA could not verify Proton Mail for this request.",
                            )
                            Button(onClick = ::cancelAndFinish) { Text("Cancel") }
                        }
                    }
                } else if (destination != null) {
                    StudyAutofillUnlock(
                        origin = destination.origin,
                        purpose = destination.purpose,
                        destinationLabel = binding.chromeIdentity?.hostname ?: destination.origin,
                        mayProceed = { canDeliver(token, binding) },
                        onFill = { username, value -> deliverStudyDataset(token, binding, username, value) },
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
                                deliverDataset(token, binding, R.string.template_entry, TemplateCredentialEngine::valueFor)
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
            requestToken = intent.getStringExtra(EXTRA_REQUEST_TOKEN)
            if (requestToken == null) return null
            val target = callingActivity ?: return null
            val structure = IntentCompat.getParcelableExtra(
                intent,
                AutofillManager.EXTRA_ASSIST_STRUCTURE,
                AssistStructure::class.java,
            ) ?: return null
            if (structure.activityComponent != target) return null
            val verified = if (BuildConfig.STUDY_BUILD) {
                verifyStudyForm(this, structure) ?: return null
            } else {
                null
            }
            val result = verified?.classified ?: FieldClassifier.classify(structure)
            AuthRequestBinding(target, result.fillable.authFields(), verified?.destination, verified?.chromeIdentity)
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun canDeliver(token: String, binding: AuthRequestBinding): Boolean =
        !isFinishing && hasWindowFocus() && readFrameworkBinding() == binding &&
            (!binding.isProtonMailRequest() || protonAssociation.value == true) &&
            requestToken == token && autofillAuthRequests.isPending(token, binding)

    private fun AuthRequestBinding.isProtonMailRequest(): Boolean =
        target.packageName == PROTON_MAIL_PACKAGE && studyDestination?.origin == PROTON_ACCOUNT_ORIGIN

    private fun deliverStudyDataset(
        token: String,
        binding: AuthRequestBinding,
        username: String,
        value: ByteArray?,
    ) {
        try {
            if (username.isEmpty() || value == null || value.isEmpty()) {
                cancelAndFinish()
                return
            }
            // AutofillValue requires a CharSequence. Convert strictly and only at the OS boundary.
            val text = value.decodeToString(throwOnInvalidSequence = true)
            deliverDataset(token, binding, R.string.study_locked_entry) { role ->
                when (role) {
                    FieldClassifier.Role.USERNAME, FieldClassifier.Role.EMAIL -> username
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
        valueFor: (FieldClassifier.Role) -> String,
    ) {
        if (!canDeliver(token, binding)) {
            cancelAndFinish()
            return
        }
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
