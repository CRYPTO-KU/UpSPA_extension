package com.upspa.mobile.fixtures

import android.content.Context
import android.database.SQLException
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.ViewStructure
import android.view.WindowManager
import android.view.autofill.AutofillManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.security.GeneralSecurityException
import java.util.concurrent.Executors

/** An offline sign-in fixture with two screens in the same Android Autofill session. */
class StudyStagedSignInActivity : AppCompatActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var form: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val padding = (24 * resources.displayMetrics.density).toInt()
            setPadding(padding, padding, padding, padding)
        }
        setContentView(ScrollView(this).apply { addView(form) })
        showUsernameStep()
    }

    private fun showUsernameStep() {
        addHeading(R.string.split_username_title)
        val status = TextView(this).apply { setText(R.string.study_staged_signin_username) }
        form.addView(status)
        val username = EditText(this).apply {
            id = R.id.staged_login_username
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setHint(R.string.registration_email)
            setAutofillHints(View.AUTOFILL_HINT_USERNAME)
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_YES
            isSaveEnabled = false
        }
        form.addView(username)
        form.addView(Button(this).apply {
            setText(R.string.split_continue)
            setOnClickListener {
                val identifier = username.text.toString()
                if (!isSyntheticStagedAccount(identifier)) {
                    status.setText(R.string.study_staged_signin_invalid_account)
                    return@setOnClickListener
                }
                showPasswordStep(identifier)
                username.text.clear()
            }
        })
        username.requestFocus()
    }

    private fun showPasswordStep(identifier: String) {
        // Change the views while retaining the activity and framework Autofill session.
        form.removeAllViews()
        addHeading(R.string.split_password_title)
        form.addView(StagedAccountEvidence(this, identifier))
        val password = EditText(this).apply {
            id = R.id.staged_login_password
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setHint(R.string.login_password)
            setAutofillHints(View.AUTOFILL_HINT_PASSWORD)
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_YES
            isSaveEnabled = false
        }
        form.addView(password)
        val status = TextView(this)
        form.addView(status)
        val submit = Button(this).apply {
            setText(R.string.study_submit_signin)
            setOnClickListener { submitPassword(identifier, password, status, this) }
        }
        form.addView(submit)
        password.post { password.requestFocus() }
    }

    private fun addHeading(label: Int) {
        form.addView(TextView(this).apply {
            setText(label)
            textSize = 22f
        })
    }

    private fun submitPassword(identifier: String, password: EditText, status: TextView, submit: Button) {
        val entered = password.text
        if (entered.length !in 1..1024) {
            status.setText(R.string.study_staged_signin_invalid_password)
            return
        }
        val chars = CharArray(entered.length) { entered[it] }
        // The fixture verifies locally. End Autofill before clearing the submitted field.
        getSystemService(AutofillManager::class.java)?.cancel()
        entered.clear()
        submit.isEnabled = false
        executor.execute {
            val outcome = try {
                StudyFixtureAccounts(applicationContext).use { accounts ->
                    if (accounts.verify(identifier, chars)) R.string.study_fixture_sign_in_success
                    else R.string.study_fixture_sign_in_failed
                }
            } catch (_: GeneralSecurityException) {
                R.string.study_fixture_unavailable
            } catch (_: SQLException) {
                R.string.study_fixture_unavailable
            } finally {
                chars.fill('\u0000')
            }
            runOnUiThread {
                if (!isFinishing && !isDestroyed) {
                    status.setText(outcome)
                    submit.isEnabled = true
                }
            }
        }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}

private val syntheticStagedAccount = Regex(
    "[A-Za-z0-9._+\\-]{1,64}@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*\\.invalid",
)

internal fun isSyntheticStagedAccount(value: String): Boolean = value.length <= 320 && syntheticStagedAccount.matches(value)

/** The fixture's immutable selected account, separate from any editable Autofill field. */
private class StagedAccountEvidence(context: Context, private val identifier: String) : TextView(context) {
    init {
        require(isSyntheticStagedAccount(identifier))
        id = R.id.staged_login_account
        text = identifier
        importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_YES
        isFocusable = false
        isSaveEnabled = false
    }

    override fun getAutofillType(): Int = View.AUTOFILL_TYPE_NONE

    override fun onProvideAutofillStructure(structure: ViewStructure, flags: Int) {
        super.onProvideAutofillStructure(structure, flags)
        // Only this bounded synthetic identifier may be visible outside the fixture's process.
        structure.setText(identifier)
        structure.setDataIsSensitive(false)
    }
}
