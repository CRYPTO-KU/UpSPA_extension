package com.upspa.mobile.autofill

import android.app.assist.AssistStructure
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Build
import android.text.InputType
import android.view.View
import androidx.annotation.RequiresApi
import com.upspa.mobile.autofill.FieldClassifier.Role
import com.upspa.mobile.autofill.FieldClassifier.ScreenIntent

internal const val DISCORD_HOST = "discord.com"
internal const val DISCORD_ORIGIN = "https://$DISCORD_HOST"
internal const val DISCORD_PACKAGE = "com.discord"
internal const val DISCORD_VERSION = 356011L
internal const val DISCORD_SIGNER = "3c39d23cf9367849a5c699395647fe0e5bfea5a1f1f40d8c717ddc70f8bfa113"
internal const val DISCORD_ACTIVITY = "$DISCORD_PACKAGE.main.MainActivity"
internal const val DISCORD_LAUNCHER = "$DISCORD_PACKAGE.main.MainDefault"
private const val ROOT_LAYOUT = "action_bar_root"
private const val LOGIN_NODE_COUNT = 16
private const val EDITOR = "android.widget.EditText"
private val loginInputTypes = listOf(
    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
)

@RequiresApi(Build.VERSION_CODES.P)
internal fun PackageManager.hasQualifiedDiscordLogin(component: ComponentName): Boolean =
    component.packageName == DISCORD_PACKAGE && component.className == DISCORD_ACTIVITY &&
        hasQualifiedDiscordComponent(component, targetActivity = null)

/** Android names the launcher alias as the caller even when the form belongs to MainActivity. */
internal fun PackageManager.isVerifiedDiscordStudyCallerAlias(
    caller: ComponentName,
    target: ComponentName,
    association: StudyNativeAssociation?,
): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
    matchesDiscordCaller(caller.packageName, caller.className, target.packageName, target.className, association) &&
    hasQualifiedDiscordComponent(caller, targetActivity = DISCORD_ACTIVITY)

internal fun matchesDiscordCaller(
    callerPackage: String,
    callerClass: String,
    targetPackage: String,
    targetClass: String,
    association: StudyNativeAssociation?,
): Boolean = association == StudyNativeAssociation.DISCORD &&
    callerPackage == DISCORD_PACKAGE && callerClass == DISCORD_LAUNCHER &&
    targetPackage == DISCORD_PACKAGE && targetClass == DISCORD_ACTIVITY

@RequiresApi(Build.VERSION_CODES.P)
@Suppress("DEPRECATION")
private fun PackageManager.hasQualifiedDiscordComponent(component: ComponentName, targetActivity: String?): Boolean {
    val activity = getActivityInfo(component, 0)
    if (activity.packageName != DISCORD_PACKAGE || activity.name != component.className ||
        activity.targetActivity != targetActivity || !activity.enabled ||
        !activity.applicationInfo.enabled || !activity.exported || activity.permission != null
    ) return false
    val release = getPackageInfo(DISCORD_PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
    val signer = release.signingInfo?.apkContentsSigners?.singleOrNull()?.toByteArray()?.sha256Fingerprint()
    return matchesDiscordInstallation(release.packageName, release.longVersionCode, signer)
}

internal fun matchesDiscordInstallation(packageName: String, version: Long, signer: String?): Boolean =
    packageName == DISCORD_PACKAGE && version == DISCORD_VERSION && signer == DISCORD_SIGNER

/** The caller verifies the signed release and rejects additional windows and web contexts. */
internal fun matchDiscordNativeLogin(
    root: AssistStructure.ViewNode,
    resources: Resources,
    result: FieldClassifier.Result,
): VerifiedStudyForm? {
    val ids = result.fields.map { it.autofillId ?: return null }
    if (ids.size != 2 || ids[0] == ids[1] || root.className != "android.widget.FrameLayout") return null
    val paths = ids.associateWith { mutableListOf<List<AssistStructure.ViewNode>>() }
    var nodeCount = 0

    fun visit(node: AssistStructure.ViewNode, parents: List<AssistStructure.ViewNode>): Boolean {
        if (++nodeCount > LOGIN_NODE_COUNT) return false
        val path = parents + node
        paths[node.autofillId]?.add(path)
        return (0 until node.childCount).all { visit(node.getChildAt(it), path) }
    }

    if (!visit(root, emptyList()) || nodeCount != LOGIN_NODE_COUNT) return null
    val fieldPaths = ids.map { paths.getValue(it).singleOrNull() ?: return null }
    val parents = fieldPaths.first().dropLast(1)
    if (parents.size != 2 || parents != fieldPaths.last().dropLast(1) ||
        fieldPaths.flatten().any { !it.isEnabled || it.visibility != View.VISIBLE }
    ) return null
    val layout = parents.last()
    if (layout.className != "android.widget.LinearLayout" ||
        !layout.hasCompiledStudyId(resources, DISCORD_PACKAGE, ROOT_LAYOUT)
    ) return null

    val editors = fieldPaths.map { it.last() }
    if (editors.map { it.inputType } != loginInputTypes || editors.any {
            it.idEntry != null || it.className != EDITOR || it.childCount != 0 || !it.isFocusable ||
                it.autofillType != View.AUTOFILL_TYPE_TEXT || it.importantForAutofill != View.IMPORTANT_FOR_AUTOFILL_YES
        }
    ) return null
    val focused = editors.singleOrNull { it.isFocused }?.autofillId ?: return null
    return discordNativeSignInForm(result)?.copy(requiredRequestFocus = focused)
}

internal fun discordNativeSignInForm(result: FieldClassifier.Result): VerifiedStudyForm? {
    val fields = result.fields
    if (result.intent != ScreenIntent.LOGIN || fields.size != 2 ||
        fields.any { it.debugKey != EDITOR || it.tier != 1 || it.htmlAutocomplete != null }
    ) return null
    val (identifier, password) = fields
    if (identifier.role != Role.USERNAME || identifier.passwordInput || identifier.hints != listOf("username") ||
        password.role != Role.PASSWORD_CURRENT || !password.passwordInput ||
        password.hints != listOf("password", "passwordAuto")
    ) return null
    return VerifiedStudyForm(StudyDestination(DISCORD_ORIGIN, StudyFillPurpose.SIGN_IN), result)
}
