package com.upspa.mobile.fixtures

import android.os.Bundle
import android.text.TextUtils
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.security.GeneralSecurityException
import java.util.concurrent.Executors

/** Receives disposable fixture inputs only when a participant taps the form's submit button. */
abstract class StudyFixtureActivity : AppCompatActivity() {
    protected abstract val registration: Boolean
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContentView(if (registration) R.layout.activity_registration else R.layout.activity_login)

        val account = findViewById<EditText>(if (registration) R.id.registration_email else R.id.login_username)
        val input = findViewById<EditText>(if (registration) R.id.registration_new_password else R.id.login_password)
        val confirmation = findViewById<EditText>(R.id.registration_confirm_password)
        account.isSaveEnabled = false
        input.isSaveEnabled = false
        confirmation?.isSaveEnabled = false
        val status = findViewById<TextView>(R.id.fixture_expectation)
        status.setText(if (registration) R.string.study_signup_instructions else R.string.study_signin_instructions)

        val submit = findViewById<Button>(R.id.fixture_submit)
        submit.setText(if (registration) R.string.study_submit_signup else R.string.study_submit_signin)
        submit.setOnClickListener {
            val identifier = account.text.toString()
            val entered = input.text
            if (identifier.isBlank() || identifier.length > 320 || entered.length !in 1..1024) {
                status.setText(R.string.study_fixture_invalid_input)
                return@setOnClickListener
            }
            if (registration && !TextUtils.equals(entered, confirmation?.text)) {
                status.setText(R.string.study_fixture_mismatch)
                return@setOnClickListener
            }

            val chars = CharArray(entered.length) { entered[it] }
            entered.clear()
            confirmation?.text?.clear()
            submit.isEnabled = false
            executor.execute {
                val outcome = try {
                    StudyFixtureAccounts(applicationContext).use { accounts ->
                        if (registration) {
                            if (accounts.create(identifier, chars)) R.string.study_fixture_sign_up_success
                            else R.string.study_fixture_sign_up_duplicate
                        } else {
                            if (accounts.verify(identifier, chars)) R.string.study_fixture_sign_in_success
                            else R.string.study_fixture_sign_in_failed
                        }
                    }
                } catch (_: GeneralSecurityException) {
                    R.string.study_fixture_unavailable
                } catch (_: android.database.SQLException) {
                    R.string.study_fixture_unavailable
                } finally {
                    chars.fill('\u0000')
                }
                runOnUiThread {
                    if (!isDestroyed) {
                        status.setText(outcome)
                        submit.isEnabled = true
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}

class StudySignUpActivity : StudyFixtureActivity() {
    override val registration = true
}

class StudySignInActivity : StudyFixtureActivity() {
    override val registration = false
}
