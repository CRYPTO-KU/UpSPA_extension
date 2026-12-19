package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.text.InputType
import android.view.Display
import android.view.View
import android.view.autofill.AutofillId
import androidx.annotation.RequiresApi

internal const val EBAY_PACKAGE = "com.ebay.mobile"
internal const val EBAY_VERSION = 6284002L
internal const val EBAY_SIGNER = "85b4015497154dfa89de308771a9fc61a64b19af1a3fb03256e8cc3a795567e5"
internal const val EBAY_IDENTIFIER_ACTIVITY = "$EBAY_PACKAGE.identity.user.signin.easy.EasySignInActivity"
internal const val EBAY_PAIRED_SIGN_IN_ACTIVITY = "$EBAY_PACKAGE.identity.user.signin.SignInActivity"
private const val EBAY_WINDOW_TITLE = "$EBAY_PACKAGE/$EBAY_IDENTIFIER_ACTIVITY"
private const val MAX_WINDOW_EXTENT = 8192
private const val FRAME_LAYOUT = "android.widget.FrameLayout"
private const val LINEAR_LAYOUT = "android.widget.LinearLayout"
private const val VIEW_GROUP = "android.view.ViewGroup"
private const val EDIT_TEXT = "android.widget.EditText"
private const val TEXT_VIEW = "android.widget.TextView"
private val identifierHints = listOf(View.AUTOFILL_HINT_USERNAME, View.AUTOFILL_HINT_EMAIL_ADDRESS)

@Suppress("DEPRECATION")
internal fun PackageManager.hasQualifiedEbayAuthActivity(component: ComponentName): Boolean {
    if (component.packageName != EBAY_PACKAGE ||
        (component.className != EBAY_IDENTIFIER_ACTIVITY && component.className != EBAY_PAIRED_SIGN_IN_ACTIVITY)
    ) return false
    val activity = getActivityInfo(component, 0)
    if (activity.packageName != EBAY_PACKAGE || activity.name != component.className ||
        !activity.enabled || !activity.applicationInfo.enabled || activity.exported || activity.targetActivity != null ||
        (component.className == EBAY_PAIRED_SIGN_IN_ACTIVITY && activity.permission != null)
    ) return false
    val app = getPackageInfo(EBAY_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = app.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint()
    return matchesEbayIdentifierInstallation(Build.VERSION.SDK_INT, app.packageName, app.longVersionCode, signer)
}

internal fun matchesEbayIdentifierInstallation(sdk: Int, packageName: String, version: Long, signer: String?): Boolean =
    sdk in 36..37 && packageName == EBAY_PACKAGE && version == EBAY_VERSION && signer == EBAY_SIGNER

/** After the installed identity check, qualify only the measured consumer sign-in entry. */
@RequiresApi(Build.VERSION_CODES.S)
internal fun verifyEbayNativeIdentifier(structure: AssistStructure): VerifiedStudyForm? {
    if (structure.windowNodeCount != 2) return null
    val windows = List(2) { structure.getWindowNodeAt(it) }
    val roots = windows.map { it.rootViewNode ?: return null }
    val evidence = windows.zip(roots).map { (window, root) ->
        EbayIdentifierWindow(
            window.title?.toString(),
            window.displayId,
            EbayIdentifierBounds(window.left, window.top, window.width, window.height),
            root.ebayIdentifierNode(depth = 0) ?: return null,
        )
    }
    val targetId = ebayIdentifierField(evidence) ?: return null
    val classified = FieldClassifier.classify(roots[1])
    if (classified.fields.singleOrNull()?.autofillId != targetId) return null
    return ebayIdentifierForm(classified)?.copy(requiredRequestFocus = targetId)
}

/** Mirrors only metadata from the two short native trees. */
@RequiresApi(Build.VERSION_CODES.P)
private fun AssistStructure.ViewNode.ebayIdentifierNode(depth: Int): EbayIdentifierNode<AutofillId>? {
    val maxChildren = if (depth < 2) 3 else 0
    val rawHints = autofillHints.orEmpty()
    if (childCount !in 0..maxChildren || rawHints.size > identifierHints.size) return null
    val hints = rawHints.map { it ?: return null }
    return EbayIdentifierNode(
        className = className,
        bounds = EbayIdentifierBounds(left, top, width, height),
        visibility = visibility,
        enabled = isEnabled,
        focused = isFocused,
        focusable = isFocusable,
        clickable = isClickable,
        inputType = inputType,
        autofillType = autofillType,
        importance = importantForAutofill,
        hints = hints,
        hasResourceEntry = idEntry != null,
        hasWebContextOrBlock = webDomain != null || webScheme != null || htmlInfo != null || isAssistBlocked,
        autofillId = autofillId,
        children = (0 until childCount).map {
            getChildAt(it)?.ebayIdentifierNode(depth + 1) ?: return null
        },
    )
}

internal data class EbayIdentifierBounds(val left: Int, val top: Int, val width: Int, val height: Int) {
    fun isFullFrame(): Boolean =
        left == 0 && top == 0 && width in 1..MAX_WINDOW_EXTENT && height in 1..MAX_WINDOW_EXTENT

    fun containsSizedChild(child: EbayIdentifierBounds): Boolean =
        child.width in 1..width && child.height in 1..height &&
            child.left in 0..(width - child.width) && child.top in 0..(height - child.height)
}

internal data class EbayIdentifierWindow<Id : Any>(
    val title: String?,
    val display: Int,
    val bounds: EbayIdentifierBounds,
    val root: EbayIdentifierNode<Id>,
)

internal data class EbayIdentifierNode<Id : Any>(
    val className: String?,
    val bounds: EbayIdentifierBounds,
    val visibility: Int = View.VISIBLE,
    val enabled: Boolean = true,
    val focused: Boolean = false,
    val focusable: Boolean = false,
    val clickable: Boolean = false,
    val inputType: Int = InputType.TYPE_NULL,
    val autofillType: Int = View.AUTOFILL_TYPE_NONE,
    val importance: Int = View.IMPORTANT_FOR_AUTOFILL_AUTO,
    val hints: List<String> = emptyList(),
    val hasResourceEntry: Boolean = false,
    val hasWebContextOrBlock: Boolean = false,
    val autofillId: Id? = null,
    val children: List<EbayIdentifierNode<Id>> = emptyList(),
) {
    fun matchesFullFrame(expectedClass: String, frame: EbayIdentifierBounds): Boolean =
        className == expectedClass && bounds == frame && visibility == View.VISIBLE

    fun hasNoInput(): Boolean =
        inputType == InputType.TYPE_NULL && autofillType == View.AUTOFILL_TYPE_NONE && hints.isEmpty()
}

internal fun <Id : Any> ebayIdentifierField(windows: List<EbayIdentifierWindow<Id>>): Id? {
    if (windows.size != 2 || windows.any {
            it.title != EBAY_WINDOW_TITLE || it.display != Display.DEFAULT_DISPLAY || !it.bounds.isFullFrame() ||
                !it.root.matchesFullFrame(FRAME_LAYOUT, it.bounds)
        }
    ) return null
    val (inert, active) = windows
    val frame = active.bounds
    if (inert.bounds != frame) return null

    val inertLayout = inert.root.children.singleOrNull() ?: return null
    if (!inertLayout.matchesFullFrame(LINEAR_LAYOUT, frame) || inertLayout.children.size != 3) return null
    val (gone, auxiliary, full) = inertLayout.children
    val zero = EbayIdentifierBounds(0, 0, 0, 0)
    if (gone.className != "android.view.View" || gone.visibility != View.GONE || gone.bounds != zero ||
        auxiliary.className != VIEW_GROUP || auxiliary.visibility != View.VISIBLE || auxiliary.bounds != zero ||
        !full.matchesFullFrame(LINEAR_LAYOUT, frame) || inertLayout.children.any { it.children.isNotEmpty() }
    ) return null
    val inertNodes = listOf(inert.root, inertLayout) + inertLayout.children
    if (inertNodes.any { it.focused || !it.hasNoInput() }) return null

    val group = active.root.children.singleOrNull() ?: return null
    if (!group.matchesFullFrame(VIEW_GROUP, frame) || group.children.size != 2 ||
        !active.root.enabled || active.root.focused || !active.root.hasNoInput() ||
        !group.enabled || !group.focused || !group.hasNoInput()
    ) return null
    val (editor, label) = group.children
    if (group.children.any {
            !it.enabled || it.visibility != View.VISIBLE || it.children.isNotEmpty() ||
                it.hints != identifierHints || it.inputType != InputType.TYPE_NULL ||
                !frame.containsSizedChild(it.bounds)
        }
    ) return null
    if (editor.className != EDIT_TEXT || !editor.focused || !editor.focusable || !editor.clickable ||
        editor.hasResourceEntry || editor.autofillType != View.AUTOFILL_TYPE_TEXT ||
        editor.importance != View.IMPORTANT_FOR_AUTOFILL_AUTO ||
        label.className != TEXT_VIEW || label.focused || label.autofillType != View.AUTOFILL_TYPE_NONE
    ) return null

    val id = editor.autofillId ?: return null
    val allNodes = inertNodes + listOf(active.root, group, editor, label)
    return id.takeIf { allNodes.none { it.hasWebContextOrBlock } && allNodes.count { it.autofillId == id } == 1 }
}

internal fun ebayIdentifierForm(result: FieldClassifier.Result): VerifiedStudyForm? {
    val field = result.fields.singleOrNull() ?: return null
    if (result.intent != FieldClassifier.ScreenIntent.LOGIN || field.debugKey != EDIT_TEXT ||
        field.role != FieldClassifier.Role.USERNAME || field.tier != 1 || field.hints != identifierHints ||
        field.passwordInput || field.htmlAutocomplete != null
    ) return null
    return VerifiedStudyForm(
        StudyDestination(EBAY_ORIGIN, StudyFillPurpose.IDENTIFIER_ONLY),
        result,
        nativeAssociation = StudyNativeAssociation.EBAY,
    )
}
