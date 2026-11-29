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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import com.upspa.mobile.R
import com.upspa.mobile.autofill.AuthRequestBinding
import com.upspa.mobile.autofill.FieldClassifier
import com.upspa.mobile.autofill.authFields
import com.upspa.mobile.autofill.autofillAuthRequests
import com.upspa.mobile.engine.TemplateCredentialEngine

class CredentialAuthActivity : ComponentActivity() {
    private var requestToken: String? = null
    private var wasFocused = false
    private val handler = Handler(Looper.getMainLooper())
    private val expire = Runnable { cancelAndFinish() }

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
        setContent {
            MaterialTheme {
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
                        Button(onClick = { deliverTemplateDataset(token, binding) }) {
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
            val fields = FieldClassifier.classify(structure).fillable.authFields()
            AuthRequestBinding(target, fields)
        } catch (_: RuntimeException) {
            null
        }
    }

    private fun deliverTemplateDataset(token: String, binding: AuthRequestBinding) {
        if (isFinishing) return
        if (!hasWindowFocus() || readFrameworkBinding() != binding || requestToken != token) {
            cancelAndFinish()
            return
        }
        val authorized = autofillAuthRequests.consume(token, binding)
        if (authorized == null) {
            cancelAndFinish()
            return
        }

        val presentation = RemoteViews(packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, getString(R.string.template_entry))
        }

        @Suppress("DEPRECATION")
        val dataset = Dataset.Builder()
        authorized.fields.forEach { field ->
            @Suppress("DEPRECATION")
            dataset.setValue(
                field.id,
                AutofillValue.forText(TemplateCredentialEngine.valueFor(field.role)),
                presentation,
            )
        }

        val response = FillResponse.Builder().addDataset(dataset.build()).build()
        setResult(RESULT_OK, Intent().putExtra(AutofillManager.EXTRA_AUTHENTICATION_RESULT, response))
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
