package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.res.Resources
import android.view.View
import com.upspa.mobile.autofill.FieldClassifier.Role

internal const val N11_PACKAGE = "com.dmall.mfandroid"
internal const val N11_VERSION = 363L
internal const val N11_SIGNER = "04c1e76b55c9e097d4a2a2163bda2fc49569a5211e2ab192a6bbaca9c0087ba5"
private const val ACCOUNT_ACTIVITY = "$N11_PACKAGE.ui.loginandregister.presentation.LoginAndRegisterActivity"
private const val EMAIL = "et_email"
private const val PASSWORD = "et_password"
private const val EDITOR = "text_input_edit_text"
private const val INPUT_LAYOUT = "text_input_layout"
private const val LOGIN_BUTTON = "btn_login"
private const val SIGNUP_BUTTON = "btn_verify_button"
private val accountPanel = listOf("cl_white_area", "frame_layout", "nested", "constraintLayout")

@Suppress("DEPRECATION")
internal fun PackageManager.hasPinnedN11AccountActivity(component: ComponentName): Boolean {
    if (component.packageName != N11_PACKAGE || component.className != ACCOUNT_ACTIVITY) return false
    val activity = getActivityInfo(component, 0)
    if (activity.packageName != N11_PACKAGE || activity.name != ACCOUNT_ACTIVITY || activity.targetActivity != null ||
        activity.exported || activity.permission != null || !activity.enabled || !activity.applicationInfo.enabled
    ) return false
    val app = getPackageInfo(N11_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
    return app.packageName == N11_PACKAGE && app.longVersionCode == N11_VERSION &&
        app.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint() == N11_SIGNER
}

private data class N11NativeEditor(val container: String, val inputType: Int, val hints: List<String> = emptyList())

private val emailEditor = N11NativeEditor(EMAIL, 0xb1)
private val passwordEditor = N11NativeEditor(PASSWORD, 0x81, listOf("passwordAuto"))
private val signupEditors = listOf(
    N11NativeEditor("et_name", 0x2091, listOf("passwordAuto")),
    N11NativeEditor("et_surname", 0x2091, listOf("passwordAuto")),
    emailEditor,
    N11NativeEditor("dd_country_code", 0x01),
    N11NativeEditor("et_phone_number", 0x03),
    passwordEditor,
)

/** Matches the bounded native tree after the installed app and activity checks. */
internal fun matchN11NativeAccountForm(
    root: AssistStructure.ViewNode,
    resources: Resources,
    result: FieldClassifier.Result,
): VerifiedStudyForm? {
    val fields = result.fields
    val fieldIds = fields.map { it.autofillId ?: return null }
    if (fieldIds.isEmpty() || fieldIds.distinct().size != fieldIds.size || root.className != "android.widget.FrameLayout") {
        return null
    }

    val fieldPaths = fieldIds.associateWith { mutableListOf<List<AssistStructure.ViewNode>>() }
    val buttonPaths = mutableListOf<List<AssistStructure.ViewNode>>()
    fun visit(node: AssistStructure.ViewNode, parents: List<AssistStructure.ViewNode>) {
        val path = parents + node
        fieldPaths[node.autofillId]?.add(path)
        if (node.idEntry == LOGIN_BUTTON || node.idEntry == SIGNUP_BUTTON) buttonPaths.add(path)
        repeat(node.childCount) { index -> visit(node.getChildAt(index), path) }
    }
    visit(root, emptyList())

    val button = buttonPaths.singleOrNull { path ->
        path.all { it.visibility == View.VISIBLE && !it.isAssistBlocked } &&
            path.last().className == "android.view.ViewGroup" &&
            path.matchesN11Tail(resources, accountPanel + checkNotNull(path.last().idEntry))
    } ?: return null
    val panel = button.dropLast(1)
    val editors = mutableListOf<Pair<N11NativeEditor, FieldClassifier.Field>>()
    val focused = mutableListOf<FieldClassifier.Field>()
    val accountNodes = mutableMapOf<String, AssistStructure.ViewNode>()
    var hasTutorialEditor = false

    for ((index, field) in fields.withIndex()) {
        val path = fieldPaths.getValue(fieldIds[index]).singleOrNull() ?: return null
        val node = path.last()
        if (path.any { !it.isEnabled || it.visibility != View.VISIBLE || it.isAssistBlocked } ||
            node.className != "android.widget.EditText" || node.childCount != 0 ||
            node.autofillType != View.AUTOFILL_TYPE_TEXT || node.importantForAutofill != View.IMPORTANT_FOR_AUTOFILL_YES ||
            field.htmlAutocomplete != null
        ) return null
        if (path.matchesN11Tail(resources, listOf("highlightView", EMAIL, INPUT_LAYOUT, EDITOR))) {
            if (hasTutorialEditor || node.isFocused || node.inputType != emailEditor.inputType || field.hints.isNotEmpty()) {
                return null
            }
            hasTutorialEditor = true
            continue
        }
        if (path.dropLast(3) != panel) return null
        val container = path[path.lastIndex - 2].idEntry ?: return null
        if (!path.matchesN11Tail(resources, listOf(container, INPUT_LAYOUT, EDITOR)) ||
            accountNodes.put(container, node) != null
        ) return null
        editors.add(N11NativeEditor(container, node.inputType, field.hints) to field)
        if (node.isFocused) focused.add(field)
    }

    val focus = focused.singleOrNull() ?: return null
    val form = matchN11NativeEditors(button.last().idEntry, editors, focus) ?: return null
    if (form.destination.purpose != StudyFillPurpose.IDENTIFIER_ONLY) {
        val value = accountNodes.getValue(PASSWORD).autofillValue
        if (value != null && (!value.isText || !value.textValue.isNullOrEmpty())) return null
    }
    // The confirmed account selector is used when Android omits the email shown by the app.
    // Account-bearing snapshots require exact matching before they can be supported.
    if (form.destination.purpose == StudyFillPurpose.CONFIRM_PASSWORD) {
        val email = accountNodes.getValue(EMAIL)
        val value = email.autofillValue
        if (!email.text.isNullOrEmpty() || !email.contentDescription.isNullOrEmpty() ||
            (value != null && (!value.isText || !value.textValue.isNullOrEmpty()))
        ) return null
    }
    return form.copy(requiredRequestFocus = focus.autofillId, matchedFormFieldIds = fieldIds)
}

private fun List<AssistStructure.ViewNode>.matchesN11Tail(resources: Resources, ids: List<String>): Boolean =
    size >= ids.size && takeLast(ids.size).zip(ids).all { (node, id) -> node.hasCompiledStudyId(resources, N11_PACKAGE, id) }

private fun matchN11NativeEditors(
    button: String?,
    editors: List<Pair<N11NativeEditor, FieldClassifier.Field>>,
    focused: FieldClassifier.Field,
): VerifiedStudyForm? {
    val layout = editors.map { it.first }
    if (button == LOGIN_BUTTON && layout == listOf(emailEditor) &&
        focused === editors.single().second && !focused.passwordInput &&
        !FieldClassifier.Policy.DEFAULT_POISON.containsMatchIn(focused.attributeCorpus)
    ) {
        val classified = FieldClassifier.Result(listOf(focused.copy(role = Role.EMAIL)), FieldClassifier.ScreenIntent.LOGIN)
        return VerifiedStudyForm(StudyDestination(N11_ORIGIN, StudyFillPurpose.IDENTIFIER_ONLY, emailOnly = true), classified)
    }
    val purpose = when {
        button == SIGNUP_BUTTON && layout == signupEditors -> StudyFillPurpose.SIGN_UP
        button == LOGIN_BUTTON && layout == listOf(emailEditor, passwordEditor) -> StudyFillPurpose.CONFIRM_PASSWORD
        else -> return null
    }
    if (focused !== editors.last().second || !focused.passwordInput ||
        (focused.role != Role.PASSWORD_CURRENT && focused.role != Role.PASSWORD_NEW)
    ) {
        return null
    }
    val role = if (purpose == StudyFillPurpose.SIGN_UP) Role.PASSWORD_NEW else Role.PASSWORD_CURRENT
    val classified = FieldClassifier.Result(listOf(focused.copy(role = role)), purpose.screenIntent)
    return VerifiedStudyForm(StudyDestination(N11_ORIGIN, purpose, emailOnly = true), classified)
}
