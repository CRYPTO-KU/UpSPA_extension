package com.upspa.mobile.autofill

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun `Spotify and Dropbox email forms require an email-shaped account identifier`() {
        for (destination in listOf(
            StudyDestination(SPOTIFY_ORIGIN, StudyFillPurpose.IDENTIFIER_ONLY),
            StudyDestination(SPOTIFY_ORIGIN, StudyFillPurpose.SIGN_UP),
            StudyDestination(SPOTIFY_ORIGIN, StudyFillPurpose.SIGN_IN),
            StudyDestination(DROPBOX_ORIGIN, StudyFillPurpose.IDENTIFIER_ONLY),
            StudyDestination(DROPBOX_ORIGIN, StudyFillPurpose.SIGN_IN),
        )) {
            assertTrue(destination.requiresEmailIdentifier)
            assertTrue(destination.acceptsAccountIdentifier("Study+example@example.invalid"))
            assertTrue(destination.acceptsAccountIdentifier("étude@exemple.invalid"))
            for (accountId in listOf(
                "legacy-user", "@example.invalid", "study@", "study@@example.invalid",
                "study@example.invalid ", "study\n@example.invalid",
            )) {
                assertFalse(destination.acceptsAccountIdentifier(accountId))
            }
        }
        val wordPress = StudyDestination("https://wordpress.com", StudyFillPurpose.IDENTIFIER_ONLY)
        assertFalse(wordPress.requiresEmailIdentifier)
        assertTrue(wordPress.acceptsAccountIdentifier("legacy-user"))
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
    fun `qualified form carries its configured origin and operation`() {
        val form = checkNotNull(studyFormForIdentity(fixture, signIn, STUDY_FIXTURE_ORIGIN, signer, signer))
        val result = classifier.classifyScreen(identifier, input)
        val first = StudyDestination("https://accounts.example.invalid", StudyFillPurpose.SIGN_IN)
        val otherPort = first.copy(origin = "https://accounts.example.invalid:8443")
        for (target in listOf(first, otherPort)) {
            assertEquals(
                target,
                form.copy(destination = target).qualify(1, { true }, { result })?.destination,
            )
        }
        assertNull(
            form.copy(destination = first.copy(purpose = StudyFillPurpose.SIGN_UP))
                .qualify(1, { true }, { result }),
        )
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

    @Test
    fun `native tree rejects malformed and nonnative nodes`() {
        assertTrue(nativeTree(NativeNode(children = listOf(NativeNode()))))
        assertFalse(nativeTree(null))
        assertFalse(nativeTree(NativeNode(children = listOf(null))))
        assertFalse(nativeTree(NativeNode(childCount = -1)))
        assertFalse(nativeTree(NativeNode(children = listOf(NativeNode(native = false)))))
    }

    @Test
    fun `tree walk enforces depth and total node limits`() {
        val leaf = NativeNode()
        var deep = leaf
        repeat(32) { deep = NativeNode(children = listOf(deep)) }
        assertTrue(nativeTree(deep))
        assertFalse(nativeTree(NativeNode(children = listOf(deep))))

        assertTrue(nativeTree(NativeNode(children = List(511) { leaf })))
        assertFalse(nativeTree(NativeNode(children = List(2) { NativeNode(children = List(255) { leaf }) })))
        assertFalse(nativeTree(NativeNode(childCount = Int.MAX_VALUE)))
    }

    private data class NativeNode(
        val native: Boolean = true,
        val children: List<NativeNode?> = emptyList(),
        val childCount: Int = children.size,
    )

    private fun nativeTree(root: NativeNode?): Boolean =
        hasBoundedStudyTree(
            root,
            acceptsNode = { it.native },
            childCount = { it.childCount },
            childAt = { node, index -> node.children[index] },
        )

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
