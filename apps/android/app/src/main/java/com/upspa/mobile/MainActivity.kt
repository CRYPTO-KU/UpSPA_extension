package com.upspa.mobile

import android.content.Intent
import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.view.autofill.AutofillManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.upspa.mobile.study.StudyHome

class MainActivity : ComponentActivity() {
    private var protectedUiGeneration by mutableIntStateOf(0)
    private var autofillEnabled by mutableStateOf(false)
    private var autofillSupported by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (BuildConfig.STUDY_BUILD) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    if (BuildConfig.STUDY_BUILD) {
                        key(protectedUiGeneration) {
                            StudyHome(autofillEnabled, autofillSupported, ::openAutofillSettings)
                        }
                    } else {
                        BootstrapScreen(onEnableAutofill = ::openAutofillSettings)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (BuildConfig.STUDY_BUILD) {
            val manager = getSystemService(AutofillManager::class.java)
            autofillSupported =
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && manager?.isAutofillSupported == true
            autofillEnabled = autofillSupported && manager?.hasEnabledAutofillServices() == true
        }
    }

    override fun onPause() {
        if (BuildConfig.STUDY_BUILD) protectedUiGeneration += 1
        super.onPause()
    }

    private fun openAutofillSettings() {
        try {
            startActivity(
                Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE).apply {
                    data = Uri.parse("package:$packageName")
                },
            )
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "Android Autofill settings are unavailable.", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun BootstrapScreen(onEnableAutofill: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("UpSPA Mobile", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Walking-skeleton build. It has no network permission, does not collect a master " +
                "password, and fills only clearly synthetic template values.",
        )
        Text(
            "Enable the Autofill service, then open the controlled fixture app and focus its " +
                "username or password field.",
        )
        Button(onClick = onEnableAutofill) {
            Text("Enable UpSPA Autofill")
        }
    }
}
