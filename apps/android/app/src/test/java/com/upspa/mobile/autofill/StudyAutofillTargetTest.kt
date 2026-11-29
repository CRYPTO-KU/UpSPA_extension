package com.upspa.mobile.autofill

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StudyAutofillTargetTest {
    private val fixture = "com.upspa.mobile.fixtures"
    private val signIn = "$fixture.StudySignInActivity"
    private val signUp = "$fixture.StudySignUpActivity"
    private val signer = "ab".repeat(32)
    private val classifier = FieldClassifier(FieldClassifier.Policy.DEFAULT)
    private val identifier = TestNodes.field("login_username", hints = listOf(View.AUTOFILL_HINT_USERNAME))
    private val input = TestNodes.password("login_password", hints = listOf(View.AUTOFILL_HINT_PASSWORD))

    @Test
    fun `signed study forms bind the exact HTTPS fixture origin`() {
        assertEquals(StudyDestination(STUDY_FIXTURE_ORIGIN, StudyFillPurpose.SIGN_IN), destination())

        val registration = classifier.classifyScreen(
            TestNodes.field("registration_email", hints = listOf(View.AUTOFILL_HINT_EMAIL_ADDRESS)),
            TestNodes.password("registration_new_password", hints = listOf("newPassword")),
            TestNodes.password("registration_confirm_password"),
        )
        assertEquals(
            StudyDestination(STUDY_FIXTURE_ORIGIN, StudyFillPurpose.SIGN_UP),
            destination(className = signUp, result = registration),
        )
    }

    @Test
    fun `origin and signer mismatches cannot qualify a fixture`() {
        assertNull(destination(origin = null))
        assertNull(destination(origin = STUDY_FIXTURE_ORIGIN.replace("https", "http")))
        assertNull(destination(origin = "$STUDY_FIXTURE_ORIGIN:8443"))
        assertNull(destination(origin = "$STUDY_FIXTURE_ORIGIN/login"))
        assertNull(destination(expected = ""))
        assertNull(destination(actual = null))
        assertNull(destination(actual = "cd".repeat(32)))
    }

    @Test
    fun `browser package or unknown native forms are refused`() {
        assertNull(destination(packageName = "com.android.chrome"))
        assertNull(destination(className = "$fixture.SplitPasswordActivity"))
        assertNull(destination(className = "$fixture.LoginActivity"))
        assertNull(destination(windows = 2))
        assertNull(destination(native = false))
    }

    @Test
    fun `swapped roles and additional or missing fields cannot qualify the form`() {
        val modifiedForms = listOf(
            classifier.classifyScreen(identifier, input.copy(enabled = false)),
            classifier.classifyScreen(input, identifier),
            classifier.classifyScreen(identifier, input, TestNodes.field("unexpected")),
            classifier.classifyScreen(identifier, input.copy(hints = listOf("newPassword"))),
        )
        modifiedForms.forEach { assertNull(destination(result = it)) }
    }

    private fun destination(
        packageName: String = fixture,
        className: String = signIn,
        origin: String? = STUDY_FIXTURE_ORIGIN,
        expected: String = signer,
        actual: String? = signer,
        windows: Int = 1,
        native: Boolean = true,
        result: FieldClassifier.Result = classifier.classifyScreen(identifier, input),
    ) = studyFormForIdentity(packageName, className, origin, expected, actual)
        ?.qualify(windows, { native }, { result })?.destination
}
