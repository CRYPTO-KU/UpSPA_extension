package com.upspa.mobile.study

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.upspa.mobile.R
import uniffi.upspa_mobile_ffi.SecretBytes

private val controlShape = RoundedCornerShape(8.dp)
private val activeButton = Color(0xff6f96d1)
private val errorColor = Color(0xffa3232a)
private val checklist = listOf(
    "It doesn’t include my name or email.",
    "Not the same as any website password.",
    "No one else knows my password.",
    "It doesn’t include anything that people could easily guess about me.",
)

private enum class SetupStep { Password, Checklist, Review }

@Composable
internal fun StudySetupScreens(
    busy: Boolean,
    error: String?,
    onSetup: (SecretBytes, SecretBytes) -> Unit,
) {
    var step by remember { mutableStateOf(SetupStep.Password) }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf(List(checklist.size) { false }) }
    val focus = LocalFocusManager.current
    val confirmationFocus = remember { FocusRequester() }
    val longEnough = Character.codePointCount(password, 0, password.length) >= 8
    val matches = password == confirmation

    fun revise() {
        checked = List(checklist.size) { false }
        step = SetupStep.Password
    }

    fun checkPassword() {
        if (!longEnough || !matches) return
        focus.clearFocus()
        step = SetupStep.Checklist
    }

    BackHandler(enabled = step != SetupStep.Password) {
        if (!busy) {
            if (step == SetupStep.Review) step = SetupStep.Checklist else revise()
        }
    }

    when (step) {
        SetupStep.Password -> SetupPage(
            title = "Set up UpSPA",
            description = "This is the only password you must remember.",
            actions = {
                AccessButton("Check your password", longEnough && matches, onClick = ::checkPassword)
            },
        ) {
            AccessPasswordField(
                label = "Master Password",
                value = password,
                enabled = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(onNext = { confirmationFocus.requestFocus() }),
            ) { password = it }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AccessPasswordField(
                    label = "Confirm Master Password",
                    value = confirmation,
                    enabled = true,
                    modifier = Modifier.focusRequester(confirmationFocus),
                    keyboardActions = KeyboardActions(onDone = { checkPassword() }),
                ) { confirmation = it }
                val validation = when {
                    password.isNotEmpty() && !longEnough -> "Use at least 8 characters."
                    confirmation.isNotEmpty() && !matches -> "Master passwords do not match."
                    else -> null
                }
                AccessStatus(busy = false, error = validation ?: error)
            }
        }
        SetupStep.Checklist -> SetupPage(
            title = "Set up UpSPA",
            description = "Make sure your password does not include personal information.",
            actions = {
                AccessButton("Confirm", checked.all { it }) { step = SetupStep.Review }
                AccessButton("Revise Password", enabled = true, outlined = true, onClick = ::revise)
            },
        ) {
            Column {
                checklist.forEachIndexed { index, label ->
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .toggleable(checked[index], role = Role.Checkbox) { value ->
                                checked = checked.toMutableList().also { it[index] = value }
                            }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Checkbox(
                            checked = checked[index],
                            onCheckedChange = null,
                            modifier = Modifier.size(28.dp),
                            colors = CheckboxDefaults.colors(
                                checkedColor = StudyAccessTheme.primary,
                                uncheckedColor = StudyAccessTheme.text,
                            ),
                        )
                        Text(label, style = StudyAccessTheme.bodyStyle, color = StudyAccessTheme.text)
                    }
                }
            }
        }
        SetupStep.Review -> SetupPage(
            title = "You're ready to start",
            description = "Your UpSPA account will be saved on this device.",
            actions = {
                AccessButton("Create UpSPA profile", !busy && password.isNotEmpty()) {
                    val master = SecretBytes(password.encodeToByteArray())
                    val repeated = SecretBytes(confirmation.encodeToByteArray())
                    password = ""
                    confirmation = ""
                    onSetup(master, repeated)
                }
                AccessButton("Edit Account Credentials", !busy, outlined = true, onClick = ::revise)
            },
        ) {
            var visible by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth()
                    .border(1.dp, Color(0xffa1b9c2), RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Image(painterResource(R.drawable.study_review_password), null, Modifier.size(40.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Master Password", color = StudyAccessTheme.text, style = StudyAccessTheme.labelStyle)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (visible && !busy) password else "••••••••••••",
                            modifier = Modifier.weight(1f, fill = false),
                            color = StudyAccessTheme.primary,
                            style = StudyAccessTheme.inputStyle,
                            maxLines = 1,
                        )
                        IconButton(enabled = !busy && password.isNotEmpty(), onClick = { visible = !visible }) {
                            Image(
                                painterResource(R.drawable.study_review_eye),
                                if (visible) "Hide password" else "Show password",
                                Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xffd9e6f5), shadowElevation = 2.dp) {
                Text(
                    "Your master password is never shared with websites.",
                    style = StudyAccessTheme.warningStyle,
                    color = StudyAccessTheme.primary,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp),
                )
            }
            AccessStatus(busy, error)
        }
    }
}

@Composable
private fun SetupPage(
    title: String,
    description: String,
    actions: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(StudyAccessTheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .imePadding(),
    ) {
        val bottom = if (maxHeight >= 850.dp) 72.dp else 24.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StudyBrandHeader()
            Column(
                modifier = Modifier.weight(1f).widthIn(max = 480.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
                    .padding(top = 40.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccessHeading(title)
                    Text(description, color = StudyAccessTheme.text, style = StudyAccessTheme.descriptionStyle)
                }
                content()
            }
            Column(
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 24.dp)
                    .padding(bottom = bottom),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                content = actions,
            )
        }
    }
}

@Composable
internal fun StudyUnlockSheet(
    origin: String,
    signup: Boolean,
    busy: Boolean,
    error: String?,
    onCancel: () -> Unit,
    onSubmit: (SecretBytes) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val title = if (signup) "Unlock UpSPA" else "Sign in"
    val ready = password.isNotEmpty() && !busy

    fun submit() {
        if (!ready) return
        focus.clearFocus()
        val value = SecretBytes(password.encodeToByteArray())
        password = ""
        onSubmit(value)
    }

    StudyAccessSheet {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudyUnlockMark()
            AccessHeading(title)
        }
        Spacer(Modifier.height(12.dp))
        Text(origin, Modifier.fillMaxWidth(), StudyAccessTheme.primary, style = StudyAccessTheme.labelStyle)
        Spacer(Modifier.height(12.dp))
        AccessPasswordField(
            label = "Master Password",
            value = password,
            enabled = !busy,
            keyboardActions = KeyboardActions(onDone = { submit() }),
        ) { password = it }
        AccessStatus(busy, error)
        Spacer(Modifier.height(20.dp))
        AccessButton(title, ready, onClick = ::submit)
        Spacer(Modifier.height(10.dp))
        StudySheetCancel(onCancel)
    }
}

@Composable
internal fun StudyAccessSheet(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            color = StudyAccessTheme.background,
            contentColor = StudyAccessTheme.text,
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        ) {
            Column(
                modifier = Modifier.navigationBarsPadding().imePadding()
                    .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
                    .padding(top = 24.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
    }
}

@Composable
internal fun StudySheetCancel(onCancel: () -> Unit) {
    TextButton(onClick = onCancel) {
        Text(
            "Cancel",
            color = StudyAccessTheme.primary,
            style = StudyAccessTheme.buttonStyle,
            textDecoration = TextDecoration.Underline,
        )
    }
}

@Composable
internal fun AccessHeading(title: String) {
    Text(title, Modifier.semantics { heading() }, StudyAccessTheme.text, style = StudyAccessTheme.titleStyle)
}

@Composable
private fun AccessPasswordField(
    label: String,
    value: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions(
        keyboardType = KeyboardType.Password,
        autoCorrectEnabled = false,
        imeAction = ImeAction.Done,
    ),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    onChange: (String) -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = StudyAccessTheme.primary, style = StudyAccessTheme.labelStyle)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            modifier = modifier.fillMaxWidth().semantics { contentDescription = label },
            enabled = enabled,
            singleLine = true,
            textStyle = StudyAccessTheme.inputStyle.copy(color = StudyAccessTheme.text),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            cursorBrush = SolidColor(StudyAccessTheme.primary),
            decorationBox = { input ->
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)
                        .border(1.dp, StudyAccessTheme.primary, controlShape)
                        .padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f).padding(vertical = 8.dp)) { input() }
                    IconButton(enabled = enabled, onClick = { visible = !visible }) {
                        Image(
                            painterResource(R.drawable.study_password_eye),
                            contentDescription = if (visible) "Hide password" else "Show password",
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
        )
    }
}

@Composable
internal fun AccessButton(label: String, enabled: Boolean, outlined: Boolean = false, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = controlShape,
        border = BorderStroke(1.dp, if (enabled) StudyAccessTheme.primary else StudyAccessTheme.inactiveStroke),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (outlined) Color.Transparent else activeButton,
            contentColor = StudyAccessTheme.primary,
            disabledContainerColor = StudyAccessTheme.inactive,
            disabledContentColor = StudyAccessTheme.inactiveStroke,
        ),
    ) { Text(label, style = StudyAccessTheme.buttonStyle) }
}

@Composable
internal fun AccessStatus(busy: Boolean, error: String?) {
    val status = if (busy) "Working…" else error ?: return
    Text(
        status,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        color = if (busy) StudyAccessTheme.primary else errorColor,
        style = StudyAccessTheme.labelStyle,
    )
}
