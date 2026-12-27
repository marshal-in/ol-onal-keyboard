// Ol Onal Settings v13: Nature leaf theme with golden arrow.
package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaPlayer
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import kotlin.math.abs
import kotlin.math.roundToInt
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

                SoundVibrationCard()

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
    var showSuggestions by remember {
        mutableStateOf(prefs.getBoolean("show_suggestions", true))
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
                Text("Small", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                Text("Suitable 80%", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                Text("Large", style = MaterialTheme.typography.bodySmall, color = TextMuted)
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
            SettingSwitchRow(
                title = "Word suggestions",
                subtitle = "Your 20 Ol Onal words above the keys",
                checked = showSuggestions,
                onCheckedChange = { checked ->
                    showSuggestions = checked
                    prefs.edit().putBoolean("show_suggestions", checked).apply()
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
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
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
    var effectId by remember {
        val savedEffectId = prefs.getString("effect_id", "none") ?: "none"
        // v9 called the first effect black_keys. It is the water
        // ripple now, so an old selection carries over.
        mutableStateOf(
            if (savedEffectId == "black_keys") {
                "water_ripple"
            } else {
                savedEffectId
            }
        )
    }
    var pendingPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showPhotoEditor by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runCatching {
                // Keep the picked photo aside until the user confirms
                // the crop with Next in the editor.
                val pendingFile = File(context.filesDir, "theme_photo_pending.img")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    pendingFile.outputStream().use { output -> input.copyTo(output) }
                }
                val bitmap = decodeSampledBitmap(pendingFile.absolutePath)
                if (bitmap != null) {
                    pendingPhotoBitmap = bitmap
                    showPhotoEditor = true
                }
            }
        }
    }

    val colorThemes = listOf(
        Triple("dark", "Dark", Color(0xFF12151B)),
        Triple("light", "Light", Color(0xFFEEF1F6)),
        Triple("green", "Green", Color(0xFF0E241A)),
        Triple("blue", "Blue", Color(0xFF0D1B2E)),
        Triple("purple", "Purple", Color(0xFF1D1430)),
        Triple("maroon", "Maroon", Color(0xFF2A1215)),
        // Nature: green leaf background, neon green key
        // borders, golden arrow from every tapped key, like
        // the picture the user showed.
        Triple("nature", "Nature", Color(0xFF16A34A))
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
            colorThemes.chunked(4).forEach { themeRow ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                themeRow.forEach { theme ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                themeId = theme.first
                                val editor = prefs.edit()
                                    .putString("theme_id", theme.first)
                                if (theme.first == "nature") {
                                    // Nature is a full look with
                                    // its arrow, so a dark
                                    // special effect is turned
                                    // off or it would hide it.
                                    effectId = "none"
                                    editor.putString(
                                        "effect_id", "none"
                                    )
                                }
                                editor.apply()
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    brush = if (theme.first == "nature") {
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0xFF0E5A24),
                                                Color(0xFF16A34A),
                                                Color(0xFF021F0B)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(
                                                theme.third,
                                                theme.third
                                            )
                                        )
                                    }
                                )
                                .border(
                                    width = if (
                                        themeId == theme.first ||
                                        theme.first == "nature"
                                    ) {
                                        2.dp
                                    } else {
                                        1.dp
                                    },
                                    color = when {
                                        themeId == theme.first ->
                                            TerracottaPrimary
                                        theme.first == "nature" ->
                                            Color(0xFF46FF23)
                                        else -> KeycapBorder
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
                repeat(4 - themeRow.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
              }
            }

            Text(
                text = "Effects",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            // Normal and the colour waves stay under Effects. The
            // dark special effects sit in their own Special
            // Effect group below, as the user asked. Dark RGB
            // Glow combines dark theme, RGB border, press glow,
            // ripple touch and light sweep in one effect.
            val effects = listOf(
                Triple("none", "Normal", Color(0xFF9AA3B5)),
                Triple("gold_wave", "Gold wave", Color(0xFFFFC84D)),
                Triple("colour_wave", "Colour wave", Color(0xFFFF5FA2)),
                Triple("pink_wave", "Pink wave", Color(0xFFFF5FA2)),
                Triple("blue_wave", "Blue wave", Color(0xFF38BDF8)),
                Triple(
                    "white_yellow_wave",
                    "White-Yellow",
                    Color(0xFFFFD54F)
                )
            )
            val specialEffects = listOf(
                Triple(
                    "water_ripple",
                    "Dark Water ripple",
                    Color(0xFF38BDF8)
                ),
                Triple(
                    "neon_border",
                    "Dark Neon border",
                    Color(0xFF22C55E)
                ),
                Triple(
                    "dark_rgb_glow",
                    "Dark RGB Glow",
                    Color(0xFFFF5FA2)
                )
            )
            effects.chunked(3).forEach { effectRow ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    effectRow.forEach { effect ->
                        EffectPreviewTile(
                            effectId = effect.first,
                            label = effect.second,
                            glowColor = effect.third,
                            selected = effectId == effect.first,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                effectId = effect.first
                                prefs.edit()
                                    .putString("effect_id", effect.first)
                                    .apply()
                            }
                        )
                    }
                    repeat(3 - effectRow.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            Text(
                text = "Special Effect",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                specialEffects.forEach { effect ->
                    EffectPreviewTile(
                        effectId = effect.first,
                        label = effect.second,
                        glowColor = effect.third,
                        selected = effectId == effect.first,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            effectId = effect.first
                            prefs.edit()
                                .putString("effect_id", effect.first)
                                .apply()
                        }
                    )
                }
            }
            OutlinedButton(
                onClick = { photoPicker.launch("image/*") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (photoPath == null) "＋ My photo" else "Change photo"
                )
            }
            if (photoPath != null) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            File(context.filesDir, "theme_photo_pending.img").delete()
                            val original = File(
                                context.filesDir,
                                "theme_photo_original.img"
                            )
                            val source = if (original.exists()) {
                                original
                            } else {
                                File(photoPath!!)
                            }
                            val bitmap = decodeSampledBitmap(source.absolutePath)
                            if (bitmap != null) {
                                pendingPhotoBitmap = bitmap
                                showPhotoEditor = true
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Adjust photo")
                }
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
                            File(
                                context.filesDir,
                                "theme_photo_original.img"
                            ).delete()
                            File(
                                context.filesDir,
                                "theme_photo_pending.img"
                            ).delete()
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

    val editorBitmap = pendingPhotoBitmap
    if (showPhotoEditor && editorBitmap != null) {
        PhotoCropDialog(
            bitmap = editorBitmap,
            onCancel = {
                File(context.filesDir, "theme_photo_pending.img").delete()
                showPhotoEditor = false
                pendingPhotoBitmap = null
            },
            onDone = { cropped ->
                runCatching {
                    val file = File(context.filesDir, "theme_photo.img")
                    file.outputStream().use { output ->
                        cropped.compress(Bitmap.CompressFormat.JPEG, 90, output)
                    }
                    val pendingFile = File(
                        context.filesDir,
                        "theme_photo_pending.img"
                    )
                    if (pendingFile.exists()) {
                        pendingFile.copyTo(
                            File(context.filesDir, "theme_photo_original.img"),
                            overwrite = true
                        )
                        pendingFile.delete()
                    }
                    photoPath = file.absolutePath
                    themeId = "custom"
                    prefs.edit()
                        .putString("theme_image_path", file.absolutePath)
                        .putString("theme_id", "custom")
                        .apply()
                }
                showPhotoEditor = false
                pendingPhotoBitmap = null
            }
        )
    }
}


@Composable
private fun EffectPreviewTile(
    effectId: String,
    label: String,
    glowColor: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    // Same left-to-right wave as the keyboard itself, so the preview
    // shows the moving colour before the user picks it.
    val transition = rememberInfiniteTransition(label = "effectWave")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "effectWaveProgress"
    )
    val waveX = -0.25f + progress * 1.5f
    val lightTile = effectId == "pink_wave" || effectId == "colour_wave"
    val darkKeyTile = effectId == "water_ripple" ||
        effectId == "neon_border" ||
        effectId == "dark_rgb_glow"
    val tileBackground = when {
        // Water ripple preview sits on deep water blue-black.
        effectId == "water_ripple" -> Color(0xFF082F3F)
        effectId == "neon_border" -> Color.Black
        effectId == "dark_rgb_glow" -> Color.Black
        lightTile -> Color(0xFFEEF1F6)
        else -> Color(0xFF12151B)
    }
    val keyBackground = when {
        darkKeyTile -> Color.Black
        lightTile -> Color.White
        else -> Color(0xFF242B38)
    }
    val keyText = if (lightTile && !darkKeyTile) {
        Color(0xFF1B2230)
    } else {
        Color.White
    }
    val baseBorder = when {
        effectId == "water_ripple" -> Color.Black
        lightTile -> Color(0xFFD5DBE6)
        else -> Color(0xFF252B36)
    }

    Column(
        modifier = modifier.clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tileBackground)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) TerracottaPrimary else KeycapBorder,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(7.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf("q", "w", "e").forEachIndexed { index, letter ->
                    val keyPhase = (index + 0.5f) / 3f
                    val raw = (1f - abs(keyPhase - waveX) / 0.28f)
                        .coerceIn(0f, 1f)
                    val intensity = if (effectId == "none") {
                        0f
                    } else {
                        raw * raw * (3f - 2f * raw)
                    }
                    val borderColor = when (effectId) {
                        "water_ripple" -> lerp(
                            Color.Black,
                            Color(0xFF7DD3FC),
                            intensity
                        )
                        "neon_border" -> Color.hsv(
                            hue = (progress * 360f +
                                keyPhase * 220f) % 360f,
                            saturation = 0.85f,
                            value = 1f
                        )
                        "dark_rgb_glow" -> Color.hsv(
                            hue = (progress * 360f +
                                keyPhase * 220f) % 360f,
                            saturation = 0.85f,
                            value = 0.70f + 0.30f * intensity
                        )
                        "colour_wave" -> lerp(
                            baseBorder,
                            Color.hsv(
                                hue = (progress * 360f + keyPhase * 140f) % 360f,
                                saturation = 0.75f,
                                value = 1f
                            ),
                            intensity
                        )
                        "white_yellow_wave" -> if (intensity < 0.55f) {
                            // White first as the wave reaches the key.
                            lerp(
                                baseBorder,
                                Color.White,
                                intensity / 0.55f
                            )
                        } else {
                            // Then yellow at the crest of the wave.
                            lerp(
                                Color.White,
                                Color(0xFFFFD54F),
                                (intensity - 0.55f) / 0.45f
                            )
                        }
                        else -> lerp(baseBorder, glowColor, intensity)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                if (effectId == "dark_rgb_glow") {
                                    lerp(
                                        Color.Black,
                                        borderColor,
                                        intensity * 0.30f
                                    )
                                } else {
                                    keyBackground
                                }
                            )
                            .border(
                                width = if (effectId == "neon_border" ||
                                    effectId == "dark_rgb_glow"
                                ) {
                                    2.dp
                                } else {
                                    (1f + intensity).dp
                                },
                                color = borderColor,
                                shape = RoundedCornerShape(7.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.bodyMedium,
                            color = keyText
                        )
                    }
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) TerracottaPrimary else TextMuted
        )
    }
}

private fun decodeSampledBitmap(path: String): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sampleSize = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 1600) {
        sampleSize *= 2
    }
    val decoded = BitmapFactory.decodeFile(
        path,
        BitmapFactory.Options().apply { inSampleSize = sampleSize }
    ) ?: return null
    val orientation = runCatching {
        ExifInterface(path).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
    }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        else -> return decoded
    }
    return Bitmap.createBitmap(
        decoded, 0, 0, decoded.width, decoded.height, matrix, true
    )
}

// Full-screen photo editor: pinch to scale, drag to move, and the
// white box is the part of the photo that becomes the wallpaper.
@Composable
private fun PhotoCropDialog(
    bitmap: Bitmap,
    onCancel: () -> Unit,
    onDone: (Bitmap) -> Unit
) {
    var scale by remember(bitmap) { mutableStateOf(1f) }
    var offsetX by remember(bitmap) { mutableStateOf(0f) }
    var offsetY by remember(bitmap) { mutableStateOf(0f) }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(bitmap) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val cropW = size.width * 0.92f
                        val cropH = cropW / 1.2f
                        val baseScale = maxOf(
                            cropW / bitmap.width,
                            cropH / bitmap.height
                        )
                        scale = (scale * zoom).coerceIn(1f, 4f)
                        val displayW = bitmap.width * baseScale * scale
                        val displayH = bitmap.height * baseScale * scale
                        val maxOffsetX = maxOf(0f, (displayW - cropW) / 2f)
                        val maxOffsetY = maxOf(0f, (displayH - cropH) / 2f)
                        offsetX = (offsetX + pan.x)
                            .coerceIn(-maxOffsetX, maxOffsetX)
                        offsetY = (offsetY + pan.y)
                            .coerceIn(-maxOffsetY, maxOffsetY)
                    }
                }
        ) {
            val density = LocalDensity.current
            val containerW = with(density) { maxWidth.toPx() }
            val containerH = with(density) { maxHeight.toPx() }
            val cropW = containerW * 0.92f
            val cropH = cropW / 1.2f
            val cropLeft = (containerW - cropW) / 2f
            val cropTop = (containerH - cropH) * 0.42f
            val baseScale = maxOf(cropW / bitmap.width, cropH / bitmap.height)
            val displayW = bitmap.width * baseScale * scale
            val displayH = bitmap.height * baseScale * scale
            val imageLeft = cropLeft + (cropW - displayW) / 2f + offsetX
            val imageTop = cropTop + (cropH - displayH) / 2f + offsetY

            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .offset {
                        IntOffset(imageLeft.roundToInt(), imageTop.roundToInt())
                    }
                    .size(
                        width = with(density) { displayW.toDp() },
                        height = with(density) { displayH.toDp() }
                    ),
                contentScale = ContentScale.FillBounds
            )

            val dimColor = Color.Black.copy(alpha = 0.55f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(with(density) { cropTop.toDp() })
                    .background(dimColor)
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset(0, (cropTop + cropH).roundToInt()) }
                    .fillMaxWidth()
                    .height(
                        with(density) { (containerH - cropTop - cropH).toDp() }
                    )
                    .background(dimColor)
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset(0, cropTop.roundToInt()) }
                    .size(
                        width = with(density) { cropLeft.toDp() },
                        height = with(density) { cropH.toDp() }
                    )
                    .background(dimColor)
            )
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (cropLeft + cropW).roundToInt(),
                            cropTop.roundToInt()
                        )
                    }
                    .size(
                        width = with(density) { cropLeft.toDp() },
                        height = with(density) { cropH.toDp() }
                    )
                    .background(dimColor)
            )
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(cropLeft.roundToInt(), cropTop.roundToInt())
                    }
                    .size(
                        width = with(density) { cropW.toDp() },
                        height = with(density) { cropH.toDp() }
                    )
                    .border(1.dp, Color.White)
            )

            Text(
                text = "Pinch to Scale, Drag to Move",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 72.dp)
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = onCancel) {
                    Text(text = "Cancel", color = Color.White)
                }
                Button(
                    onClick = {
                        val totalScale = baseScale * scale
                        val srcW = (cropW / totalScale).roundToInt()
                            .coerceIn(1, bitmap.width)
                        val srcH = (cropH / totalScale).roundToInt()
                            .coerceIn(1, bitmap.height)
                        val srcX = (
                            ((displayW - cropW) / 2f - offsetX) / totalScale
                            ).roundToInt()
                            .coerceIn(0, bitmap.width - srcW)
                        val srcY = (
                            ((displayH - cropH) / 2f - offsetY) / totalScale
                            ).roundToInt()
                            .coerceIn(0, bitmap.height - srcH)
                        onDone(
                            Bitmap.createBitmap(bitmap, srcX, srcY, srcW, srcH)
                        )
                    },
                    modifier = Modifier
                        .width(180.dp)
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Text(text = "Next")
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
    val baseColor = when (themeId) {
        "light" -> Color(0xFFEEF1F6)
        "green" -> Color(0xFF0E241A)
        "blue" -> Color(0xFF0D1B2E)
        "purple" -> Color(0xFF1D1430)
        "maroon" -> Color(0xFF2A1215)
        "nature" -> Color(0xFF063015)
        else -> Color(0xFF12151B)
    }
    val keyColor = when (themeId) {
        "light" -> Color(0xFFFFFFFF)
        "green" -> Color(0xFF173325)
        "blue" -> Color(0xFF16293F)
        "purple" -> Color(0xFF2A1E45)
        "maroon" -> Color(0xFF3D1B20)
        "nature" -> Color(0xFF042A12)
        else -> Color(0xFF1E242E)
    }
    val textColor = if (themeId == "light") {
        Color(0xFF1A1D23)
    } else {
        Color(0xFFF2F4F8)
    }
    val photoBitmap = remember(photoPath) {
        photoPath?.let { BitmapFactory.decodeFile(it) }
    }
    val keyAlpha = if (themeId == "custom") keyVisibility / 100f else 1f
    val glyphAlpha = if (themeId == "custom") {
        0.45f + 0.55f * keyVisibility / 100f
    } else {
        1f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                brush = if (themeId == "nature") {
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0E5A24),
                            Color(0xFF063015),
                            Color(0xFF021F0B)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(baseColor, baseColor)
                    )
                }
            )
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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "▦   📋   ⧉   ✂",
                    color = textColor.copy(alpha = glyphAlpha),
                    fontSize = 15.sp
                )
                Text(
                    text = "⌄",
                    color = textColor.copy(alpha = glyphAlpha),
                    fontSize = 16.sp
                )
            }
            val previewRows = listOf(
                OlOnalLayout.row1.keys.take(6),
                OlOnalLayout.row2.keys.take(6)
            )
            previewRows.forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowKeys.forEach { key ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(keyColor.copy(alpha = keyAlpha))
                                .border(
                                    width = if (themeId == "nature") {
                                        1.5.dp
                                    } else {
                                        0.dp
                                    },
                                    color = if (themeId == "nature") {
                                        Color(0xFF46FF23)
                                    } else {
                                        Color.Transparent
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = key.output,
                                fontFamily = OlOnalFontFamily,
                                fontSize = 19.sp,
                                color = textColor.copy(alpha = glyphAlpha)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundVibrationCard() {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("ol_onal_keyboard", Context.MODE_PRIVATE)
    }
    var soundEnabled by remember {
        mutableStateOf(prefs.getBoolean("key_sound_enabled", true))
    }
    var soundVolume by remember {
        mutableStateOf(prefs.getInt("key_sound_volume", 40).toFloat())
    }
    var vibrationEnabled by remember {
        mutableStateOf(prefs.getBoolean("key_vibration_enabled", true))
    }
    var vibrationStrength by remember {
        mutableStateOf(prefs.getInt("key_vibration_strength", 50).toFloat())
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
            Text(
                text = "Sound & vibration",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            SettingSwitchRow(
                title = "Keypress sound",
                subtitle = "Play a sound when a key is pressed",
                checked = soundEnabled,
                onCheckedChange = { checked ->
                    soundEnabled = checked
                    prefs.edit().putBoolean("key_sound_enabled", checked).apply()
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Sound volume", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text("${soundVolume.toInt()}%", style = MaterialTheme.typography.labelLarge, color = TerracottaPrimary)
            }
            Slider(
                value = soundVolume,
                onValueChange = { value ->
                    soundVolume = value
                    prefs.edit().putInt("key_sound_volume", value.toInt()).apply()
                },
                valueRange = 0f..100f,
                enabled = soundEnabled,
                colors = SliderDefaults.colors(
                    thumbColor = TerracottaPrimary,
                    activeTrackColor = TerracottaPrimary,
                    inactiveTrackColor = KeycapBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )
            HorizontalDivider(color = KeycapBorder.copy(alpha = 0.6f))
            SettingSwitchRow(
                title = "Vibration",
                subtitle = "Vibrate when a key is pressed",
                checked = vibrationEnabled,
                onCheckedChange = { checked ->
                    vibrationEnabled = checked
                    prefs.edit().putBoolean("key_vibration_enabled", checked).apply()
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Vibration strength", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text("${vibrationStrength.toInt()}%", style = MaterialTheme.typography.labelLarge, color = TerracottaPrimary)
            }
            Slider(
                value = vibrationStrength,
                onValueChange = { value ->
                    vibrationStrength = value
                    prefs.edit().putInt("key_vibration_strength", value.toInt()).apply()
                },
                valueRange = 10f..100f,
                enabled = vibrationEnabled,
                colors = SliderDefaults.colors(
                    thumbColor = TerracottaPrimary,
                    activeTrackColor = TerracottaPrimary,
                    inactiveTrackColor = KeycapBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )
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
