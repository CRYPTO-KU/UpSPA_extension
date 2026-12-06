package com.upspa.mobile.autofill

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FacebookLiteAutofillTest {
    @Test
    fun `only the exact Facebook Lite release signer and package qualify`() {
        assertTrue(matchesFacebookLiteInstallation("com.facebook.lite", 517602160L, signer))
        assertFalse(matchesFacebookLiteInstallation("com.instagram.lite", 517602160L, signer))
        assertFalse(matchesFacebookLiteInstallation("com.facebook.katana", 517602160L, signer))
        assertFalse(matchesFacebookLiteInstallation("com.facebook.lite", 517602161L, signer))
        assertFalse(matchesFacebookLiteInstallation("com.facebook.lite", 517602160L, FACEBOOK_SIGNER))
        assertFalse(matchesFacebookLiteInstallation("com.facebook.lite", 517602160L, null))
    }

    @Test
    fun `requires the enabled direct public activity observed on the Lite release`() {
        assertTrue(activity())
        assertFalse(activity(packageName = "com.instagram.lite"))
        assertFalse(activity(className = "com.facebook.katana.LoginActivity"))
        assertFalse(activity(activityEnabled = false))
        assertFalse(activity(applicationEnabled = false))
        assertFalse(activity(exported = false))
        assertFalse(activity(target = "com.facebook.lite.OtherActivity"))
        assertFalse(activity(permission = "com.facebook.permission.prod.FB_APP_COMMUNICATION"))
    }

    @Test
    fun `requires the exact eligible identifier and current password editor metadata`() {
        assertTrue(editor())
        assertTrue(editor(index = 1, id = 3, inputType = 0x80081))
        assertFalse(editor(index = 1))
        assertFalse(editor(index = 0, id = 3, inputType = 0x80081))
        assertFalse(editor(id = 2))
        assertFalse(editor(inputType = 0x80081))
        assertFalse(editor(className = "android.widget.TextView"))
        assertFalse(editor(autofillType = View.AUTOFILL_TYPE_NONE))
        assertFalse(editor(importance = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS))
        assertFalse(editor(visible = false))
        assertFalse(editor(enabled = false))
        assertFalse(editor(childCount = 1))
    }

    @Test
    fun `only the two measured slots in the complete form layout are selected`() {
        val children = (0 until 23).map { "child-$it" }
        assertEquals(listOf("child-1", "child-4"), facebookLiteLoginEditors(children.size, children::get))
        assertNull(facebookLiteLoginEditors(22) { error("An incomplete login layout has no fill targets") })
        assertNull(facebookLiteLoginEditors(24) { error("An extended login layout has no fill targets") })
    }

    private fun activity(
        packageName: String = "com.facebook.lite",
        className: String = "com.facebook.lite.MainActivity",
        activityEnabled: Boolean = true,
        applicationEnabled: Boolean = true,
        exported: Boolean = true,
        target: String? = null,
        permission: String? = null,
    ) = matchesFacebookLiteLoginActivity(
        packageName, className, activityEnabled, applicationEnabled, exported, target, permission,
    )

    private fun editor(
        index: Int = 0,
        id: Int = 1,
        className: String? = "android.widget.EditText",
        inputType: Int = 0x80001,
        autofillType: Int = View.AUTOFILL_TYPE_TEXT,
        importance: Int = View.IMPORTANT_FOR_AUTOFILL_YES,
        visible: Boolean = true,
        enabled: Boolean = true,
        childCount: Int = 0,
    ) = isFacebookLiteLoginEditor(index, id, className, inputType, autofillType, importance, visible, enabled, childCount)

    private val signer = "e3f9e1e0cf99d0e56a055ba65e241b3399f7cea524326b0cdd6ec1327ed0fdc1"
}
