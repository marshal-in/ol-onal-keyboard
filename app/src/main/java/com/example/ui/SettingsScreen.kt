// Ol Onal Settings v3: Theme card shown, old reference card removed.
package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ime.OlOnalLayout
import com.example.ime.OlOnalRow
import com.example.ui.theme.KeycapBorder
import com.example.ui.theme.KeycapFill
import com.example.ui.theme.NotoSansBengaliFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OlOnalFontFamily
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainer
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldContainer
import com.example.ui.theme.TerracottaPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import kotlinx.coroutines.launch

data class ImeStatus(
    val isEnabled: Boolean,
    val isSelected: Boolean
)

private fun queryImeStatus(context: Context): ImeStatus {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    val packageName = context.packageName
    val isEnabled = imm?.enabledInputMethodList?.any { it.packageName == packageName } == true
    val defaultIme = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD
    )
    val isSelected = defaultIme?.startsWith("$packageName/") == true
    return ImeStatus(isEnabled = isEnabled, isSelected = isSelected)
}

private fun playVoice(context: Context, resId: Int): MediaPlayer? {
    return MediaPlayer.create(context, resId)?.apply {
        setOnCompletionListener { it.release() }
        start()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var imeStatus by remember { mutableStateOf(queryImeStatus(context)) }
    var testText by rememberSaveable { mutableStateOf("") }

    val codePoints by remember(testText) {
        derivedStateOf { emptyList<Pair<String, String>>() }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                imeStatus = queryImeStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(imeStatus) {
        val prefs = context.getSharedPreferences("ol_onal_voice", Context.MODE_PRIVATE)
        val player = when {
            !imeStatus.isEnabled -> {
                prefs.edit().putBoolean("setup_pending", true).apply()
                playVoice(context, R.raw.voice_x5f_welcome)
            }
            !imeStatus.isSelected -> {
                prefs.edit().putBoolean("setup_pending", true).apply()
                playVoice(context, R.raw.voice_x5f_select)
            }
            prefs.getBoolean("setup_pending", false) -> {
                prefs.edit().putBoolean("setup_pending", false).apply()
                playVoice(context, R.raw.voice_x5f_done)
            }
            else -> null
        }
        onDispose {
            player?.let {
                runCatching {
                    if (it.isPlaying) it.stop()
                    it.release()
                }
            }
        }
    }

    val copiedMessage = stringResource(R.string.copied_feedback)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = ObsidianBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF191E28),
                            ObsidianBackground,
                            ObsidianBackground
                        )
                    )
                )
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header with app emblem & privacy pill
                HeaderSection()

                // Setup & Status Card
                StatusAndActionsCard(
                    status = imeStatus,
                    onOpenSettings = {
                        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    },
                    onSwitchKeyboard = {
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE)
                            as? InputMethodManager
                        imm?.showInputMethodPicker()
                    }
                )

                // Theme Card: kept above Test Typing so the keyboard
                // Theme button lands where themes are visible.
                ThemeCard()

                // Test Typing Card
                TestTypingCard(
                    text = testText,
                    codePoints = codePoints,
                    onTextChange = { testText = it },
                    onClear = { testText = "" },
                    onCopy = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE)
                            as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Ol Onal", testText))
                        scope.launch {
                            snackbarHostState.showSnackbar(copiedMessage)
                        }
                    }
                )

                // Keyboard Height Card
                KeyboardHeightCard()

                // Privacy Assurance Footer Card
                PrivacyFooterCard()

                // Credit
                Text(
                    text = stringResource(R.string.credit_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun HeaderSection() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ol_onal_logo_marshal_horo),
                contentDescription = stringResource(R.string.app_icon_desc),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        Surface(
            color = StatusEmeraldContainer,
            shape = CircleShape,
            border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = StatusEmerald,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.privacy_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusEmerald
                )
            }
        }
    }
}

@Composable
private fun StatusAndActionsCard(
    status: ImeStatus,
    onOpenSettings: () -> Unit,
    onSwitchKeyboard: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, KeycapBorder.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Keyboard,
                    contentDescription = null,
                    tint = TerracottaPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.status_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusRow(
                    active = status.isEnabled,
                    label = if (status.isEnabled) {
                        stringResource(R.string.status_enabled)
                    } else {
                        stringResource(R.string.status_disabled)
                    }
                )
                StatusRow(
                    active = status.isSelected,
                    label = if (status.isSelected) {
                        stringResource(R.string.status_selected)
                    } else {
                        stringResource(R.string.status_not_selected)
                    }
                )
            }

            HorizontalDivider(color = KeycapBorder.copy(alpha = 0.5f))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.setup_step_1),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = stringResource(R.string.setup_step_2),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Button(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("open_keyboard_settings_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TerracottaPrimary,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_open_settings),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = onSwitchKeyboard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("switch_keyboard_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, KeycapBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Language,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_switch_keyboard),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun StatusRow(
    active: Boolean,
    label: String
) {
    val bgColor = if (active) StatusEmeraldContainer else StatusAmberContainer
    val fgColor = if (active) StatusEmerald else StatusAmber
    val icon = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = fgColor
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TestTypingCard(
    text: String,
    codePoints: List<Pair<String, String>>,
    onTextChange: (String) -> Unit,
    onClear: () -> Unit,
    onCopy: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, KeycapBorder.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.test_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (text.isNotEmpty()) {
                        TextButton(
                            onClick = onCopy,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("copy_test_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                tint = TerracottaPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_copy),
                                color = TerracottaPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        TextButton(
                            onClick = onClear,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("clear_test_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_clear),
                                color = TextSecondary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("test_text_field"),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = OlOnalFontFamily,
                    fontSize = 20.sp,
                    lineHeight = 28.sp
                ),
                label = {
                    Text(
                        text = stringResource(R.string.test_field_label),
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                placeholder = {
                    Text(
                        text = stringResource(R.string.test_field_placeholder),
                        color = TextMuted
                    )
                },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianBackground,
                    unfocusedContainerColor = ObsidianBackground,
                    focusedBorderColor = TerracottaPrimary,
                    unfocusedBorderColor = KeycapBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedLabelColor = TerracottaPrimary,
                    unfocusedLabelColor = TextSecondary,
                    cursorColor = TerracottaPrimary
                )
            )

            // Unicode Code Point Inspector
            if (false) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.codepoints_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary
                )
                if (codePoints.isEmpty()) {
                    Text(
                        text = stringResource(R.string.codepoints_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        codePoints.takeLast(32).forEach { (glyph, hex) ->
                            Surface(
                                color = KeycapFill,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.5.dp, KeycapBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = if (glyph == "\n") "↵" else if (glyph == " ") "␣" else glyph,
                                        color = TextPrimary,
                                        fontFamily = OlOnalFontFamily,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = hex,
                                        color = TerracottaPrimary,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardHeightCard() {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("ol_onal_keyboard", Context.MODE_PRIVATE)
    }
    var heightPercent by remember {
        mutableStateOf(
            prefs.getInt("height_percent", 80).coerceIn(70, 120).toFloat()
        )
    }
    var keyTextPercent by remember {
        mutableStateOf(prefs.getInt("key_text_percent", 100).toFloat())
    }
    var bottomSpace by remember {
        mutableStateOf(prefs.getBoolean("bottom_space", false))
    }
    var showKeyBorders by remember {
        mutableStateOf(prefs.getBoolean("show_key_borders", true))
    }
    var showToolbar by remember {
        mutableStateOf(prefs.getBoolean("show_toolbar", true))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, KeycapBorder.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Keyboard height",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "${heightPercent.toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = TerracottaPrimary
                )
            }

            Slider(
                value = heightPercent,
                onValueChange = { value ->
                    heightPercent = value
                    prefs.edit().putInt("height_percent", value.toInt()).apply()
                },
                valueRange = 70f..120f,
                colors = SliderDefaults.colors(
                    thumbColor = TerracottaPrimary,
                    activeTrackColor = TerracottaPrimary,
                    inactiveTrackColor = KeycapBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("keyboard_height_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Small",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Text(
                    text = "Suitable 80%",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Text(
                    text = "Large",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = KeycapBorder.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Key text size",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "${keyTextPercent.toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = TerracottaPrimary
                )
            }
            Slider(
                value = keyTextPercent,
                onValueChange = { value ->
                    keyTextPercent = value
                    prefs.edit().putInt("key_text_percent", value.toInt()).apply()
                },
                valueRange = 80f..120f,
                steps = 7,
                colors = SliderDefaults.colors(
                    thumbColor = TerracottaPrimary,
                    activeTrackColor = TerracottaPrimary,
                    inactiveTrackColor = KeycapBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("key_text_size_slider")
            )

            SettingSwitchRow(
                title = "Bottom space",
                subtitle = "Extra space below the keys",
                checked = bottomSpace,
                onCheckedChange = { checked ->
                    bottomSpace = checked
                    prefs.edit().putBoolean("bottom_space", checked).apply()
                }
            )
            SettingSwitchRow(
                title = "Show key borders",
                subtitle = "Show borders for keys",
                checked = showKeyBorders,
                onCheckedChange = { checked ->
                    showKeyBorders = checked
                    prefs.edit().putBoolean("show_key_borders", checked).apply()
                }
            )
            SettingSwitchRow(
                title = "Show toolbar",
                subtitle = "Paste, copy, cursor and more above the keys",
                checked = showToolbar,
                onCheckedChange = { checked ->
                    showToolbar = checked
                    prefs.edit().putBoolean("show_toolbar", checked).apply()
                }
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = TerracottaPrimary,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = KeycapFill,
                uncheckedBorderColor = KeycapBorder
            )
        )
    }
}


@Composable
private fun ThemeCard() {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("ol_onal_keyboard", Context.MODE_PRIVATE)
    }
    var themeId by remember {
        mutableStateOf(prefs.getString("theme_id", "dark") ?: "dark")
    }
    var photoPath by remember {
        mutableStateOf(prefs.getString("theme_image_path", null))
    }
    var photoVisibility by remember {
        mutableStateOf(prefs.getInt("theme_brightness", 46).toFloat())
    }
    var keyVisibility by remember {
        mutableStateOf(prefs.getInt("theme_key_visibility", 24).toFloat())
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val file = File(context.filesDir, "theme_photo.img")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                }
                photoPath = file.absolutePath
                themeId = "custom"
                prefs.edit()
                    .putString("theme_image_path", file.absolutePath)
                    .putString("theme_id", "custom")
                    .apply()
            }
        }
    }

    val colorThemes = listOf(
        Triple("dark", "Dark", Color(0xFF12151B)),
        Triple("light", "Light", Color(0xFFEEF1F6)),
        Triple("green", "Green", Color(0xFF0E241A)),
        Triple("blue", "Blue", Color(0xFF0D1B2E)),
        Triple("purple", "Purple", Color(0xFF1D1430)),
        Triple("maroon", "Maroon", Color(0xFF2A1215))
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, KeycapBorder.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Theme",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            ThemePreview(
                themeId = themeId,
                photoPath = photoPath,
                photoVisibility = photoVisibility,
                keyVisibility = keyVisibility
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                colorThemes.forEach { theme ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                themeId = theme.first
                                prefs.edit().putString("theme_id", theme.first).apply()
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.third)
                                .border(
                                    width = if (themeId == theme.first) 2.dp else 1.dp,
                                    color = if (themeId == theme.first) {
                                        TerracottaPrimary
                                    } else {
                                        KeycapBorder
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )
                        )
                        Text(
                            text = theme.second,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (themeId == theme.first) {
                                TerracottaPrimary
                            } else {
                                TextMuted
                            }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { photoPicker.launch("image/*") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (photoPath == null) {
                        "＋ My photo"
                    } else {
                        "Change photo"
                    }
                )
            }

            if (themeId == "custom") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Photo visibility",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "${photoVisibility.toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = TerracottaPrimary
                    )
                }
                Slider(
                    value = photoVisibility,
                    onValueChange = { value ->
                        photoVisibility = value
                        prefs.edit()
                            .putInt("theme_brightness", value.toInt())
                            .apply()
                    },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = TerracottaPrimary,
                        activeTrackColor = TerracottaPrimary,
                        inactiveTrackColor = KeycapBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Key visibility",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "${keyVisibility.toInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = TerracottaPrimary
                    )
                }
                Slider(
                    value = keyVisibility,
                    onValueChange = { value ->
                        keyVisibility = value
                        prefs.edit()
                            .putInt("theme_key_visibility", value.toInt())
                            .apply()
                    },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = TerracottaPrimary,
                        activeTrackColor = TerracottaPrimary,
                        inactiveTrackColor = KeycapBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (photoPath != null) {
                    TextButton(
                        onClick = {
                            photoPath = null
                            themeId = "dark"
                            prefs.edit()
                                .remove("theme_image_path")
                                .putString("theme_id", "dark")
                                .apply()
                        }
                    ) {
                        Text(text = "Remove photo")
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreview(
    themeId: String,
    photoPath: String?,
    photoVisibility: Float,
    keyVisibility: Float
) {
    val backgroundColor = when (themeId) {
        "light" -> Color(0xFFEEF1F6)
        "green" -> Color(0xFF0E241A)
        "blue" -> Color(0xFF0D1B2E)
        "purple" -> Color(0xFF1D1430)
        "maroon" -> Color(0xFF2A1215)
        else -> Color(0xFF12151B)
    }
    val keyColor = when (themeId) {
        "light" -> Color.White
        "custom" -> Color.White.copy(alpha = keyVisibility / 100f)
        else -> Color.White.copy(alpha = 0.10f)
    }
    val previewTextColor = if (themeId == "light") {
        Color(0xFF1B2230)
    } else {
        Color.White
    }
    val photoBitmap = remember(photoPath) {
        photoPath?.let { path ->
            runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
    ) {
        if (themeId == "custom" && photoBitmap != null) {
            Image(
                bitmap = photoBitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = photoVisibility / 100f
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(previewTextColor)
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(previewTextColor)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(previewTextColor)
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(previewTextColor)
                        )
                    }
                }
                Text(text = "📋", fontSize = 14.sp)
                Text(text = "⧉", fontSize = 14.sp, color = previewTextColor)
                Text(text = "✂", fontSize = 14.sp, color = previewTextColor)
                Spacer(modifier = Modifier.weight(1f))
                Text(text = "⌄", fontSize = 16.sp, color = previewTextColor)
            }

            listOf(OlOnalLayout.row1, OlOnalLayout.row2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    row.keys.forEach { key ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(keyColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = key.output,
                                fontFamily = OlOnalFontFamily,
                                fontSize = 16.sp,
                                color = previewTextColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyFooterCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SlateSurface.copy(alpha = 0.7f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, KeycapBorder.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = StatusEmerald,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(R.string.privacy_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.privacy_section_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}
