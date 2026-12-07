package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import android.text.InputType
import android.view.View
import android.view.autofill.AutofillId
import androidx.annotation.RequiresApi

internal const val FACEBOOK_LITE_PACKAGE = "com.facebook.lite"
internal const val FACEBOOK_LITE_ACTIVITY = "$FACEBOOK_LITE_PACKAGE.MainActivity"
internal const val FACEBOOK_LITE_VERSION = 517602160L
internal const val FACEBOOK_LITE_SIGNER = "e3f9e1e0cf99d0e56a055ba65e241b3399f7cea524326b0cdd6ec1327ed0fdc1"

@RequiresApi(Build.VERSION_CODES.P)
@Suppress("DEPRECATION")
internal fun PackageManager.hasQualifiedFacebookLiteLogin(component: ComponentName): Boolean {
    if (component.packageName != FACEBOOK_LITE_PACKAGE || component.className != FACEBOOK_LITE_ACTIVITY) return false
    val activity = getActivityInfo(component, 0)
    if (!matchesFacebookLiteLoginActivity(
            activity.packageName, activity.name, activity.enabled, activity.applicationInfo.enabled,
            activity.exported, activity.targetActivity, activity.permission,
        )
    ) return false

    val app = getPackageInfo(FACEBOOK_LITE_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = app.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint()
    return matchesFacebookLiteInstallation(app.packageName, app.longVersionCode, signer)
}

internal fun matchesFacebookLiteLoginActivity(
    packageName: String,
    className: String,
    activityEnabled: Boolean,
    applicationEnabled: Boolean,
    exported: Boolean,
    targetActivity: String?,
    permission: String?,
): Boolean = packageName == FACEBOOK_LITE_PACKAGE && className == FACEBOOK_LITE_ACTIVITY &&
    activityEnabled && applicationEnabled && exported && targetActivity == null && permission == null

internal fun matchesFacebookLiteInstallation(packageName: String, version: Long, signer: String?): Boolean =
    packageName == FACEBOOK_LITE_PACKAGE && version == FACEBOOK_LITE_VERSION && signer == FACEBOOK_LITE_SIGNER

private val TEXT_INPUT = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
private val PASSWORD_INPUT = TEXT_INPUT or InputType.TYPE_TEXT_VARIATION_PASSWORD

internal fun isFacebookLiteLoginEditor(
    fieldIndex: Int,
    generatedId: Int,
    className: String?,
    inputType: Int,
    autofillType: Int,
    importance: Int,
    visible: Boolean,
    enabled: Boolean,
    childCount: Int,
): Boolean = className == "android.widget.EditText" &&
    autofillType == View.AUTOFILL_TYPE_TEXT && importance == View.IMPORTANT_FOR_AUTOFILL_YES &&
    visible && enabled && childCount == 0 && when (fieldIndex) {
        0 -> generatedId == 1 && inputType == TEXT_INPUT
        1 -> generatedId == 3 && inputType == PASSWORD_INPUT
        else -> false
    }

/** The caller verifies the publisher and bounds the native tree before checking the two signed layout slots. */
internal fun facebookLiteFocusedField(
    root: AssistStructure.ViewNode,
    resources: Resources,
    fields: List<FieldClassifier.Field>,
): AutofillId? {
    if (fields.size != 2 || root.childCount != 1 || !root.isVisibleEnabled()) return null
    val layout = root.getChildAt(0)
    if (layout.className != "android.widget.LinearLayout" || layout.childCount != 1 || !layout.isVisibleEnabled() ||
        !layout.hasCompiledStudyId(resources, FACEBOOK_LITE_PACKAGE, "root_layout")
    ) return null
    val form = layout.getChildAt(0)
    if (form.className != "android.widget.FrameLayout" || !form.isVisibleEnabled() ||
        !form.hasCompiledStudyId(resources, FACEBOOK_LITE_PACKAGE, "main_layout")
    ) return null

    val editors = facebookLiteLoginEditors(form.childCount, form::getChildAt) ?: return null
    editors.forEachIndexed { index, node ->
        if (node.autofillId == null || node.autofillId != fields[index].autofillId ||
            !isFacebookLiteLoginEditor(
                index, node.id, node.className, node.inputType, node.autofillType, node.importantForAutofill,
                node.visibility == View.VISIBLE, node.isEnabled, node.childCount,
            )
        ) return null
    }
    if (editors[0].autofillId == editors[1].autofillId) return null
    return editors.singleOrNull { it.isFocused }?.autofillId
}

internal fun <Node> facebookLiteLoginEditors(childCount: Int, childAt: (Int) -> Node): List<Node>? =
    if (childCount == 23) listOf(childAt(1), childAt(4)) else null

private fun AssistStructure.ViewNode.isVisibleEnabled(): Boolean = visibility == View.VISIBLE && isEnabled
