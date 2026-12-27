// Ol Onal Keyboard service v17fix: Nature leaf theme, nested class fix.
package com.example.ime

import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Intent
import android.media.AudioManager
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.R
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

class OlOnalInputMethodService : InputMethodService() {

    private enum class KeyboardPage { MAIN, SYMBOLS, EMOJI, TOOLS, THEMES, RESIZE }

    // One neat set of colours per theme. The settings screen shows the
    // same theme ids: dark, light, green, blue, purple, maroon,
    // nature, custom. Nature is the green leaf picture theme the
    // user showed: leaf bokeh background, dark green keys with a
    // neon green border, and a golden arrow from every tapped key.
    private data class KeyboardTheme(
        val background: Int,
        val divider: Int,
        val keyChar: Int,
        val keyAction: Int,
        val keyPressed: Int,
        val enter: Int,
        val text: Int,
        val subtleText: Int,
        val previewBackground: Int
    )

    private fun themeForId(
        themeId: String,
        keyVisibility: Int = 24
    ): KeyboardTheme {
        // Custom photo theme only: the user sets how clearly the key
        // boxes show over their photo, 0 to 100 percent.
        val safeKeyVisibility = keyVisibility.coerceIn(0, 100)
        val keyAlpha = safeKeyVisibility * 255 / 100
        val actionAlpha = (keyAlpha * 0.70f).toInt()
        val dividerAlpha = (keyAlpha * 0.87f).toInt()
        val pressedAlpha = minOf(217, (safeKeyVisibility + 23) * 255 / 100)
        return when (themeId) {
            "light" -> KeyboardTheme(
                background = Color.parseColor("#EEF1F6"),
                divider = Color.parseColor("#D5DBE6"),
                keyChar = Color.parseColor("#FFFFFF"),
                keyAction = Color.parseColor("#DDE3EC"),
                keyPressed = Color.parseColor("#C9D2E0"),
                enter = Color.parseColor("#D97757"),
                text = Color.parseColor("#1B2230"),
                subtleText = Color.parseColor("#5B6577"),
                previewBackground = Color.parseColor("#FFFFFF")
            )
            "green" -> KeyboardTheme(
                background = Color.parseColor("#0E241A"),
                divider = Color.parseColor("#1E4030"),
                keyChar = Color.parseColor("#1B3A2A"),
                keyAction = Color.parseColor("#163024"),
                keyPressed = Color.parseColor("#2A5540"),
                enter = Color.parseColor("#2E9E6B"),
                text = Color.WHITE,
                subtleText = Color.parseColor("#9FC5AE"),
                previewBackground = Color.parseColor("#163024")
            )
            "blue" -> KeyboardTheme(
                background = Color.parseColor("#0D1B2E"),
                divider = Color.parseColor("#1E3550"),
                keyChar = Color.parseColor("#1B3049"),
                keyAction = Color.parseColor("#16283E"),
                keyPressed = Color.parseColor("#2A4A6E"),
                enter = Color.parseColor("#3B82F6"),
                text = Color.WHITE,
                subtleText = Color.parseColor("#9DB8D6"),
                previewBackground = Color.parseColor("#16283E")
            )
            "purple" -> KeyboardTheme(
                background = Color.parseColor("#1D1430"),
                divider = Color.parseColor("#34265A"),
                keyChar = Color.parseColor("#2E2150"),
                keyAction = Color.parseColor("#261B42"),
                keyPressed = Color.parseColor("#453372"),
                enter = Color.parseColor("#8B5CF6"),
                text = Color.WHITE,
                subtleText = Color.parseColor("#BBA9E0"),
                previewBackground = Color.parseColor("#261B42")
            )
            "maroon" -> KeyboardTheme(
                background = Color.parseColor("#2A1215"),
                divider = Color.parseColor("#4A2229"),
                keyChar = Color.parseColor("#422027"),
                keyAction = Color.parseColor("#371A20"),
                keyPressed = Color.parseColor("#5E3038"),
                enter = Color.parseColor("#E05252"),
                text = Color.WHITE,
                subtleText = Color.parseColor("#D6A3A8"),
                previewBackground = Color.parseColor("#371A20")
            )
            "nature" -> KeyboardTheme(
                background = Color.parseColor("#062B12"),
                divider = Color.parseColor("#46FF23"),
                keyChar = Color.argb(218, 4, 42, 18),
                keyAction = Color.argb(228, 3, 36, 15),
                keyPressed = Color.parseColor("#1E7A2E"),
                enter = Color.parseColor("#16A34A"),
                text = Color.WHITE,
                subtleText = Color.parseColor("#CFFFD0"),
                previewBackground = Color.parseColor("#0A3D1A")
            )
            "custom" -> KeyboardTheme(
                // Photo theme: translucent keys over the picture.
                // Alpha comes from the user's Key visibility setting.
                background = Color.parseColor("#12151B"),
                divider = Color.argb(dividerAlpha, 255, 255, 255),
                keyChar = Color.argb(keyAlpha, 255, 255, 255),
                keyAction = Color.argb(actionAlpha, 255, 255, 255),
                keyPressed = Color.argb(pressedAlpha, 255, 255, 255),
                enter = Color.parseColor("#D97757"),
                text = Color.WHITE,
                subtleText = Color.argb(225, 255, 255, 255),
                previewBackground = Color.parseColor("#20242E")
            )
            else -> KeyboardTheme(
                background = Color.parseColor("#12151B"),
                divider = Color.parseColor("#252B36"),
                keyChar = Color.parseColor("#242B38"),
                keyAction = Color.parseColor("#1D232E"),
                keyPressed = Color.parseColor("#3A4356"),
                enter = Color.parseColor("#D97757"),
                text = Color.WHITE,
                subtleText = Color.parseColor("#9AA3B5"),
                previewBackground = Color.parseColor("#20242E")
            )
        }
    }

    private var currentTheme: KeyboardTheme = themeForId("dark")
    private var currentThemeId: String = "dark"
    private var currentEffectId: String = "none"

    // Special effects, as the user explained: water_ripple
    // spreads from the tapped key like a drop falling into
    // water, and the photo theme is removed while it is on.
    // neon_border changes colour on every tap and its wave
    // spreads out from wherever the tap happened, so the
    // direction follows the tap. dark_rgb_glow is the combined
    // special effect the user asked for: dark theme, RGB border,
    // glow on every key press, ripple touch, and light sweep,
    // all together. The colour does not keep turning on its
    // own: it changes only on touch. Switching to the effect
    // shows the light sweep once, like a bike meter needle
    // sweeping when the key is turned on, and every touch
    // shows the effect and animation again.
    // All keep black keys with white letters on any theme, and
    // show even when Show key borders is off.
    private val isClickEffect: Boolean
        get() = currentEffectId == "water_ripple" ||
            currentEffectId == "neon_border" ||
            currentEffectId == "dark_rgb_glow"

    private fun keyTextColor(): Int =
        if (isClickEffect) Color.WHITE else currentTheme.text

    private fun keySubtleTextColor(): Int =
        if (isClickEffect) {
            Color.parseColor("#B8BEC9")
        } else {
            currentTheme.subtleText
        }

    // Animated wave effect: every key background registers here with
    // its left-to-right position, and one timer moves a bright band
    // across them so the glow travels like a wave.
    private inner class EffectKeyDrawable(
        val normalDrawable: GradientDrawable
    ) : StateListDrawable() {
        var phase: Float = 0f
        var centreX: Float = 0f
        var centreY: Float = 0f
        var baseFillColor: Int = Color.TRANSPARENT
    }

    // Small holders for the Nature arrow and leaf background.
    // They sit at service level because Kotlin does not allow
    // a class inside an inner class.
    private data class ArrowShot(
        val x: Float,
        val startY: Float,
        val startedAtMs: Long
    )

    private data class BokehSpot(
        val x: Float,
        val y: Float,
        val radiusDp: Float,
        val alpha: Int,
        val colour: Int
    )

    private data class LeafSpot(
        val x: Float,
        val y: Float,
        val sizeDp: Float,
        val angle: Float,
        val alpha: Int,
        val colour: Int
    )

    // Water drop rings drawn over the whole keyboard from the
    // tapped key, three rings fading as they spread. The same
    // foreground also draws the Nature theme golden arrows, one
    // launched upward from every tapped key, like the picture
    // and the ArrowKeyboardView code the user showed.
    private inner class ClickRippleDrawable : Drawable() {
        var originX: Float = 0f
        var originY: Float = 0f
        var progress: Float = 1f
        var active: Boolean = false
        var strength: Float = 1f
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        private val arrows = mutableListOf<ArrowShot>()
        private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.YELLOW
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.YELLOW
            style = Paint.Style.FILL
        }

        fun launchArrow(x: Float, startY: Float) {
            if (arrows.size >= 12) arrows.removeAt(0)
            arrows.add(
                ArrowShot(x, startY, System.currentTimeMillis())
            )
            invalidateSelf()
        }

        fun hasLiveArrows(): Boolean {
            val now = System.currentTimeMillis()
            arrows.removeAll { now - it.startedAtMs >= 800L }
            return arrows.isNotEmpty()
        }

        private fun drawArrows(canvas: Canvas) {
            val now = System.currentTimeMillis()
            val iterator = arrows.iterator()
            while (iterator.hasNext()) {
                val arrow = iterator.next()
                val progress = (now - arrow.startedAtMs) / 800f
                if (progress >= 1f) {
                    iterator.remove()
                    continue
                }
                val y = arrow.startY -
                    progress * bounds.height() * 1.05f
                val fade = 1f - progress
                // Golden light trail with a soft glow.
                arrowPaint.color = Color.YELLOW
                arrowPaint.strokeWidth = dp(5).toFloat()
                arrowPaint.alpha = (fade * 255f).roundToInt()
                arrowPaint.setShadowLayer(
                    dp(12).toFloat(), 0f, 0f, Color.YELLOW
                )
                canvas.drawLine(
                    arrow.x, y + dp(55), arrow.x, y, arrowPaint
                )
                arrowPaint.clearShadowLayer()
                // Spiral ring swirling around the shaft, as in
                // the picture.
                arrowPaint.strokeWidth = dp(2).toFloat()
                arrowPaint.alpha = (fade * 190f).roundToInt()
                canvas.drawArc(
                    RectF(
                        arrow.x - dp(22),
                        y + dp(14),
                        arrow.x + dp(22),
                        y + dp(38)
                    ),
                    progress * 540f,
                    250f,
                    false,
                    arrowPaint
                )
                // Arrow head.
                headPaint.alpha = (fade * 255f).roundToInt()
                val head = Path().apply {
                    moveTo(arrow.x, y - dp(14))
                    lineTo(arrow.x - dp(11), y + dp(6))
                    lineTo(arrow.x + dp(11), y + dp(6))
                    close()
                }
                canvas.drawPath(head, headPaint)
                // Sparkle particles beside the trail.
                headPaint.alpha = (fade * 220f).roundToInt()
                for (i in 0..4) {
                    val px = arrow.x +
                        sin(now / 60f + i) * dp(9)
                    val py = y + i * dp(10)
                    canvas.drawCircle(
                        px, py, dp(3).toFloat() / 1.2f, headPaint
                    )
                }
            }
        }

        override fun draw(canvas: Canvas) {
            drawArrows(canvas)
            if (!active || progress >= 1f) return
            val maxRadius = hypot(
                bounds.width().toFloat(),
                bounds.height().toFloat()
            ) * 0.85f
            for (ring in 0..2) {
                val ringProgress = progress - ring * 0.09f
                if (ringProgress <= 0f) continue
                val fade = (1f - progress) * (1f - ring * 0.28f)
                ringPaint.color = Color.argb(
                    (fade * strength * 190f).roundToInt()
                        .coerceIn(0, 255),
                    125, 211, 252
                )
                ringPaint.strokeWidth = dp(2).toFloat()
                canvas.drawCircle(
                    originX,
                    originY,
                    ringProgress * maxRadius,
                    ringPaint
                )
            }
        }

        override fun setAlpha(alpha: Int) {
            ringPaint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            ringPaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    // Nature theme background drawn in code, like the picture
    // the user showed: deep green gradient, soft light bokeh
    // circles, and leaves around the edges and floating over
    // the keys. No photo file is needed, so it works on every
    // install.
    private inner class NatureBackgroundDrawable : Drawable() {
        private var drawableAlpha: Int = 255
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val leafPath = Path()
        private val bokeh = listOf(
            BokehSpot(0.08f, 0.10f, 42f, 70, 0x8DFF6A),
            BokehSpot(0.24f, 0.04f, 26f, 90, 0xD8FF9A),
            BokehSpot(0.46f, 0.12f, 54f, 55, 0x6FE85A),
            BokehSpot(0.68f, 0.05f, 30f, 95, 0xE4FFB0),
            BokehSpot(0.88f, 0.14f, 48f, 65, 0x7DFF5E),
            BokehSpot(0.16f, 0.42f, 34f, 45, 0x5ED64A),
            BokehSpot(0.82f, 0.46f, 38f, 50, 0x9DFF70),
            BokehSpot(0.36f, 0.78f, 44f, 40, 0x4CC93E),
            BokehSpot(0.62f, 0.88f, 30f, 55, 0x86F25E),
            BokehSpot(0.94f, 0.80f, 40f, 45, 0x66DE4E),
            BokehSpot(0.05f, 0.86f, 28f, 60, 0xA8FF7A)
        )
        private val leaves = listOf(
            LeafSpot(0.04f, 0.08f, 54f, -35f, 210, 0x2FA84F),
            LeafSpot(0.13f, 0.20f, 38f, 25f, 180, 0x46C95E),
            LeafSpot(0.30f, 0.06f, 34f, -15f, 170, 0x57D96B),
            LeafSpot(0.55f, 0.10f, 28f, 40f, 150, 0x3DBB57),
            LeafSpot(0.74f, 0.06f, 42f, -30f, 190, 0x4CC963),
            LeafSpot(0.93f, 0.10f, 58f, 35f, 215, 0x2E9E4A),
            LeafSpot(0.97f, 0.34f, 40f, 65f, 175, 0x45C25C),
            LeafSpot(0.03f, 0.38f, 36f, -60f, 170, 0x3DB457),
            LeafSpot(0.20f, 0.58f, 26f, 50f, 130, 0x57D96B),
            LeafSpot(0.86f, 0.62f, 28f, -45f, 135, 0x4CC963),
            LeafSpot(0.08f, 0.78f, 44f, 30f, 190, 0x35A852),
            LeafSpot(0.42f, 0.94f, 32f, -20f, 150, 0x46C95E),
            LeafSpot(0.70f, 0.92f, 38f, 45f, 165, 0x3DBB57),
            LeafSpot(0.95f, 0.86f, 50f, -40f, 205, 0x2FA84F)
        )

        override fun draw(canvas: Canvas) {
            val width = bounds.width().toFloat()
            val height = bounds.height().toFloat()
            if (width <= 0f || height <= 0f) return
            paint.style = Paint.Style.FILL
            paint.shader = LinearGradient(
                0f, 0f, 0f, height,
                intArrayOf(
                    Color.parseColor("#0E5A24"),
                    Color.parseColor("#063015"),
                    Color.parseColor("#021F0B")
                ),
                null,
                Shader.TileMode.CLAMP
            )
            paint.alpha = drawableAlpha
            canvas.drawRect(bounds, paint)
            // Soft sunlight glow from the top.
            paint.shader = RadialGradient(
                width * 0.5f,
                height * 0.02f,
                width * 0.75f,
                Color.argb(115, 170, 255, 110),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(bounds, paint)
            paint.shader = null
            // Bokeh light circles.
            for (spot in bokeh) {
                paint.color = Color.argb(
                    spot.alpha * drawableAlpha / 255,
                    Color.red(spot.colour),
                    Color.green(spot.colour),
                    Color.blue(spot.colour)
                )
                canvas.drawCircle(
                    spot.x * width,
                    spot.y * height,
                    dp(spot.radiusDp.roundToInt()).toFloat(),
                    paint
                )
            }
            // Leaves with a centre vein.
            for (leaf in leaves) {
                val size = dp(leaf.sizeDp.roundToInt()).toFloat()
                canvas.save()
                canvas.translate(leaf.x * width, leaf.y * height)
                canvas.rotate(leaf.angle)
                leafPath.reset()
                leafPath.moveTo(0f, -size / 2f)
                leafPath.quadTo(
                    size * 0.55f, -size * 0.15f, 0f, size / 2f
                )
                leafPath.quadTo(
                    -size * 0.55f, -size * 0.15f, 0f, -size / 2f
                )
                leafPath.close()
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(
                    leaf.alpha * drawableAlpha / 255,
                    Color.red(leaf.colour),
                    Color.green(leaf.colour),
                    Color.blue(leaf.colour)
                )
                canvas.drawPath(leafPath, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = dp(1).toFloat()
                paint.color = Color.argb(
                    leaf.alpha / 2 * drawableAlpha / 255,
                    220, 255, 190
                )
                canvas.drawLine(
                    0f, -size / 2f, 0f, size / 2f, paint
                )
                canvas.restore()
            }
            paint.style = Paint.Style.FILL
        }

        override fun setAlpha(alpha: Int) {
            drawableAlpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.OPAQUE
    }

    private val effectKeys = mutableListOf<EffectKeyDrawable>()
    private var effectRoot: View? = null
    private var effectForeground: GradientDrawable? = null
    private var rippleForeground: ClickRippleDrawable? = null
    private var waveOriginX: Float = 0f
    private var waveOriginY: Float = 0f
    private var waveStartedAtMs: Long = 0L
    private var waveActive: Boolean = false
    private var touchRippleActive: Boolean = false
    private var touchRippleStartedAtMs: Long = 0L
    private var sweepActive: Boolean = false
    private var sweepStartedAtMs: Long = 0L
    private var arrowActive: Boolean = false
    private var neonBaseHue: Float = 140f
    private var effectStartedAtMs: Long = 0L
    private val effectHandler = Handler(Looper.getMainLooper())
    private val effectRunnable = object : Runnable {
        override fun run() {
            if (effectRoot == null) return
            if (currentEffectId == "none" && !touchRippleActive &&
                !arrowActive
            ) {
                return
            }
            updateEffectFrame()
            // Special effects run only while their wave or sweep
            // is showing, then stop and rest. The colour changes
            // on touch only, it does not keep turning. The older
            // light sweep waves run continuously. A plain touch
            // ripple runs briefly.
            if (isClickEffect && !waveActive && !sweepActive) {
                return
            }
            if (currentEffectId == "none" && !touchRippleActive &&
                !arrowActive
            ) {
                return
            }
            effectHandler.postDelayed(
                this,
                if (waveActive || touchRippleActive || sweepActive ||
                    arrowActive
                ) {
                    16L
                } else {
                    50L
                }
            )
        }
    }
    private var cachedThemeBitmap: Bitmap? = null
    private var cachedThemeBitmapPath: String? = null
    private var cachedThemeBitmapModified: Long = 0L

    private var currentPage: KeyboardPage = KeyboardPage.MAIN

    // Word suggestions: only the 20 words and phrases the user
    // gave, in the same order and the same spelling. No word is
    // invented or changed here.
    private val suggestionWords = listOf(
        "𞗥𞗔𞗪𞗖𞗧",
        "𞗩𞗮𞗒𞗭𞗜𞗘𞗔𞗒𞗖",
        "𞗑𞗖𞗧𞗖𞗒𞗘𞗢𞗧𞗢",
        "𞗘𞗪𞗢𞗑𞗜𞗥𞗰",
        "𞗘𞗜𞗗𞗠𞗜𞗧𞗜",
        "𞗡𞗢𞗑𞗢",
        "𞗖𞗞𞗔",
        "𞗑𞗖𞗦",
        "𞗨𞗮𞗭𞗖",
        "𞗪𞗖𞗭𞗖",
        "𞗑𞗜𞗩𞗜",
        "𞗩𞗢𞗭𞗢𞗑 𞗡𞗜𞗠𞗖",
        "𞗩𞗢𞗭𞗢𞗑 𞗩𞗨𞗝𞗖𞗙",
        "𞗩𞗢𞗭𞗢𞗑 𞗝𞗜𞗣𞗜𞗡",
        "𞗩𞗢𞗭𞗢𞗑 𞗩𞗜𞗮𞗭𞗖𞗓",
        "𞗩𞗖𞗪𞗧𞗖𞗔",
        "𞗩𞗢𞗭𞗢𞗑 𞗠𞗖𞗧𞗔𞗑",
        "𞗘𞗨𞗮𞗥𞗖𞗦 𞗘𞗨𞗮𞗥𞗖𞗦 𞗩𞗖𞗪𞗧𞗖𞗔",
        "𞗘𞗨𞗮𞗥𞗖𞗦 𞗫𞗨𞗪𞗧𞗖",
        "𞗩𞗢𞗩𞗢𞗡 𞗠𞗢𞗧𞗖𞗒"
    )
    private var currentTypedWord: String = ""
    private var suggestionContainer: LinearLayout? = null
    private var suggestionScrollView: HorizontalScrollView? = null

    private val repeatHandler = Handler(Looper.getMainLooper())
    private var isBackspaceRepeating = false

    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (!isBackspaceRepeating) return
            deleteOneCodePoint()
            repeatHandler.postDelayed(this, BACKSPACE_REPEAT_INTERVAL_MS)
        }
    }

    private var bengaliTypeface: Typeface? = null
    private var olOnalTypeface: Typeface? = null
    private var uiTypeface: Typeface? = null
    private var enterKeyView: ImageView? = null
    private var keyTextScale: Float = 1f
    private var keyRowHeightPx: Int = 0
    private var showKeyBorders: Boolean = true
    private var keyPreviewPopup: PopupWindow? = null
    private var keyPreviewText: TextView? = null
    private var keyPreviewAnchor: View? = null
    private var currentHeightPercent: Int = 80
    private var resizeStartRawY: Float = 0f
    private var resizeStartPercent: Int = 80
    private var resizeBaseRootHeight: Int = 0
    private var resizeRowViews: List<View> = emptyList()
    private var resizeBaseRowHeights: List<Int> = emptyList()

    private val heightPrefsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (
                (key == "height_percent" || key == "key_text_percent" ||
                    key == "bottom_space" || key == "show_key_borders" ||
                    key == "show_toolbar" || key == "show_suggestions" ||
                    key == "theme_id" ||
                    key == "theme_brightness" || key == "theme_image_path" ||
                    key == "theme_key_visibility" || key == "effect_id") &&
                isInputViewShown
            ) {
                setInputView(onCreateInputView())
            }
        }
    private var currentImeOptions: Int = EditorInfo.IME_NULL
    private var currentInputType: Int = 0

    override fun onCreate() {
        super.onCreate()
        bengaliTypeface = ResourcesCompat.getFont(this, R.font.noto_sans_bengali)
        olOnalTypeface = ResourcesCompat.getFont(this, R.font.ol_onal)
        uiTypeface = ResourcesCompat.getFont(this, R.font.plus_jakarta_sans)
        getSharedPreferences("ol_onal_keyboard", MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(heightPrefsListener)
    }

    private fun navigationBarHeightPx(): Int {
        val resourceId = resources.getIdentifier(
            "navigation_bar_height",
            "dimen",
            "android"
        )
        return if (resourceId > 0) {
            resources.getDimensionPixelSize(resourceId)
        } else {
            dp(48)
        }
    }

    override fun onCreateInputView(): View {
        stopEffectAnimation()
        effectKeys.clear()
        effectRoot = null
        effectForeground = null
        rippleForeground = null
        waveActive = false
        touchRippleActive = false
        sweepActive = false
        arrowActive = false
        enterKeyView = null
        suggestionContainer = null
        suggestionScrollView = null
        val sizePrefs = getSharedPreferences("ol_onal_keyboard", MODE_PRIVATE)
        // 80 percent is the size and position the user marked as
        // suitable, so it is the normal size and the Reset size.
        val heightPercent = sizePrefs
            .getInt("height_percent", 80)
            .coerceIn(70, 120)
        currentHeightPercent = heightPercent
        keyTextScale = sizePrefs
            .getInt("key_text_percent", 100)
            .coerceIn(80, 120) / 100f
        val bottomSpace = sizePrefs.getBoolean("bottom_space", false)
        showKeyBorders = sizePrefs.getBoolean("show_key_borders", true)
        val showToolbar = sizePrefs.getBoolean("show_toolbar", true)
        val showSuggestions = sizePrefs.getBoolean("show_suggestions", true)
        val themeId = sizePrefs.getString("theme_id", "dark") ?: "dark"
        val themeKeyVisibility = sizePrefs
            .getInt("theme_key_visibility", 24)
            .coerceIn(0, 100)
        val savedEffectId =
            sizePrefs.getString("effect_id", "none") ?: "none"
        // v9 called the first effect black_keys. It is the water
        // ripple now, so an old selection carries over.
        currentEffectId = if (savedEffectId == "black_keys") {
            "water_ripple"
        } else {
            savedEffectId
        }
        // Special effects are dark only, as the user said: only
        // dark stays, no box is seen at rest. The photo and any
        // other theme are removed while a special effect is on,
        // and return when another effect or Normal is chosen.
        val effectiveThemeId = if (isClickEffect) {
            "dark"
        } else {
            themeId
        }
        currentThemeId = effectiveThemeId
        currentTheme = themeForId(effectiveThemeId, themeKeyVisibility)
        // Photo visibility: 0 hides the photo, 100 shows it fully.
        val themeBrightness = sizePrefs.getInt("theme_brightness", 46)
            .coerceIn(0, 100)
        val themeImagePath = sizePrefs.getString("theme_image_path", null)

        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        var letterRowHeight = dp((if (isLandscape) 32 else 38) * heightPercent / 100)
        var bottomRowHeight = dp((if (isLandscape) 34 else 40) * heightPercent / 100)
        val rowGap = dp(if (isLandscape) 3 else 4)
        val keyGap = dp(3)

        // Safety cap only, well above the tallest height setting.
        // The old 38 percent cap sat below even the 80 percent
        // setting, so every height above it was squeezed back to
        // the same size and 80 and 120 looked identical.
        val maxKeyboardHeightPx = (
            resources.displayMetrics.heightPixels *
                if (isLandscape) 0.70f else 0.52f
            ).toInt()
        val isResizePage = currentPage == KeyboardPage.RESIZE
        val toolbarHeightPx = when {
            isResizePage -> dp(44)
            showToolbar -> dp(38)
            else -> 0
        }
        val suggestionHeightPx = if (showSuggestions) {
            dp(if (isLandscape) 34 else 38)
        } else {
            0
        }
        val fixedHeightPx = rowGap * 6 + dp(if (bottomSpace) 47 else 19) +
            toolbarHeightPx + suggestionHeightPx
        val availableRowsPx = maxKeyboardHeightPx - fixedHeightPx
        val desiredRowsPx = letterRowHeight * 6 + bottomRowHeight
        if (desiredRowsPx > availableRowsPx && availableRowsPx > 0) {
            val scale = availableRowsPx.toFloat() / desiredRowsPx.toFloat()
            letterRowHeight = (letterRowHeight * scale).toInt()
            bottomRowHeight = (bottomRowHeight * scale).toInt()
        }
        keyRowHeightPx = letterRowHeight
        val totalKeyboardHeightPx =
            letterRowHeight * 6 + bottomRowHeight + fixedHeightPx

        // The keyboard window runs behind the phone navigation bar on
        // this device, so reserve the bar height below the bottom row.
        // The insets listener below replaces this estimate with the
        // real overlapped height.
        val fallbackNavBarPx = navigationBarHeightPx()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = keyboardBackground(
                effectiveThemeId, themeImagePath, themeBrightness
            )
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                totalKeyboardHeightPx + fallbackNavBarPx
            )
            val topPad = dp(6)
            val sidePad = dp(4)
            val bottomPad = dp(if (bottomSpace) 36 else 8) + fallbackNavBarPx
            setPadding(sidePad, topPad, sidePad, bottomPad)
        }

        if (isResizePage) {
            root.addView(buildResizeBar(toolbarHeightPx))
        } else if (showToolbar) {
            root.addView(buildToolbar(toolbarHeightPx))
        }
        if (showSuggestions) {
            root.addView(buildSuggestionStrip(suggestionHeightPx))
        }

        val topBorder = View(this).apply {
            setBackgroundColor(currentTheme.divider)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {
                bottomMargin = dp(4)
            }
        }
        root.addView(topBorder)

        when (currentPage) {
            KeyboardPage.MAIN -> addMainRows(root, isLandscape, letterRowHeight, rowGap, keyGap)
            KeyboardPage.SYMBOLS -> addSymbolRows(root, isLandscape, letterRowHeight, rowGap, keyGap)
            KeyboardPage.EMOJI -> addEmojiRows(root, letterRowHeight, rowGap, keyGap)
            KeyboardPage.TOOLS -> addToolsRows(root, letterRowHeight, rowGap, keyGap)
            KeyboardPage.THEMES -> addThemeRows(root, letterRowHeight, rowGap, keyGap)
            KeyboardPage.RESIZE -> addMainRows(root, isLandscape, letterRowHeight, rowGap, keyGap)
        }

        root.addView(
            buildBottomRow(
                rowHeightPx = bottomRowHeight,
                keyGapPx = keyGap
            )
        )

        effectRoot = root
        // Ripple touch on every tap, and the Nature golden
        // arrows. Full strength in the water ripple effect,
        // softer in every other effect and in Normal.
        val ripple = ClickRippleDrawable()
        rippleForeground = ripple
        if (currentEffectId == "colour_wave") {
            // A soft colour wash over the whole keyboard, moving
            // left to right. Low alpha, so a photo theme still
            // shows. The ripple and arrows draw over the wash.
            val wash = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT)
            )
            effectForeground = wash
            root.foreground = LayerDrawable(arrayOf(wash, ripple))
        } else {
            root.foreground = ripple
        }
        if (currentEffectId != "none") {
            root.post {
                assignEffectPhases(root, root)
                when {
                    currentEffectId == "dark_rgb_glow" ||
                        currentEffectId == "neon_border" -> {
                        // Switching to this effect shows the light
                        // sweep once, like a bike meter needle
                        // sweeping from 0 to full and back when
                        // the key is turned on. Then it rests
                        // plain dark until a touch.
                        sweepActive = true
                        sweepStartedAtMs = System.currentTimeMillis()
                        effectHandler.removeCallbacks(effectRunnable)
                        effectHandler.post(effectRunnable)
                    }
                    isClickEffect -> {
                        // Paint the resting look once. After that
                        // the animation runs only when a key is
                        // tapped.
                        updateEffectFrame()
                    }
                    else -> {
                        // Light sweep waves animate continuously.
                        startEffectAnimation()
                    }
                }
            }
        }

        val baseBottomPad = dp(if (bottomSpace) 36 else 8)
        val sidePad = dp(4)
        val topPad = dp(6)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val navInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            // Grow the keyboard by exactly the part hidden behind the
            // navigation bar and put that space below the bottom row,
            // so the whole bottom row sits above the bar.
            // During drag resize the live percent differs from the
            // percent this view was built with, so scale the rows
            // part of the height instead of snapping back.
            val scaledTotalPx = fixedHeightPx +
                (totalKeyboardHeightPx - fixedHeightPx) *
                currentHeightPercent / heightPercent
            val wantedHeight = scaledTotalPx + navInsets.bottom
            val params = view.layoutParams
            if (params != null && params.height != wantedHeight) {
                params.height = wantedHeight
                view.layoutParams = params
            }
            view.setPadding(
                sidePad + navInsets.left,
                topPad,
                sidePad + navInsets.right,
                baseBottomPad + navInsets.bottom
            )
            insets
        }

        return root
    }

    private fun addMainRows(
        root: LinearLayout,
        isLandscape: Boolean,
        rowHeightPx: Int,
        rowGapPx: Int,
        keyGapPx: Int
    ) {
        val letterRows = listOf(
            OlOnalLayout.row1,
            OlOnalLayout.row2,
            OlOnalLayout.row3,
            OlOnalLayout.row4,
            OlOnalLayout.row5
        )
        for (row in letterRows) {
            root.addView(
                buildKeyRow(
                    keys = row.keys,
                    rowHeightPx = rowHeightPx,
                    textSizeSp = if (isLandscape) 17f else 20f,
                    keyGapPx = keyGapPx,
                    bottomMarginPx = rowGapPx
                )
            )
        }

        // Signs that are needed while writing stay on the main page:
        // candrabindu, nukta, visarga, danda and comma.
        root.addView(
            buildKeysAndBackspaceRow(
                keys = OlOnalLayout.signsRow.keys.take(5),
                rowHeightPx = rowHeightPx,
                textSizeSp = if (isLandscape) 16f else 19f,
                keyGapPx = keyGapPx,
                bottomMarginPx = rowGapPx
            )
        )
    }

    private fun addSymbolRows(
        root: LinearLayout,
        isLandscape: Boolean,
        rowHeightPx: Int,
        rowGapPx: Int,
        keyGapPx: Int
    ) {
        // Ol Onal digits
        root.addView(
            buildKeyRow(
                keys = OlOnalLayout.digitsRow.keys,
                rowHeightPx = rowHeightPx,
                textSizeSp = if (isLandscape) 14f else 16f,
                keyGapPx = keyGapPx,
                bottomMarginPx = rowGapPx
            )
        )

        // English digits, useful for phone numbers and codes
        val englishDigits = listOf(
            OlOnalKey("1", 0x0031),
            OlOnalKey("2", 0x0032),
            OlOnalKey("3", 0x0033),
            OlOnalKey("4", 0x0034),
            OlOnalKey("5", 0x0035),
            OlOnalKey("6", 0x0036),
            OlOnalKey("7", 0x0037),
            OlOnalKey("8", 0x0038),
            OlOnalKey("9", 0x0039),
            OlOnalKey("0", 0x0030)
        )
        root.addView(
            buildKeyRow(
                keys = englishDigits,
                rowHeightPx = rowHeightPx,
                textSizeSp = if (isLandscape) 14f else 16f,
                keyGapPx = keyGapPx,
                bottomMarginPx = rowGapPx
            )
        )

        val symbolRows = listOf(
            listOf(
                OlOnalKey("?", 0x003F),
                OlOnalKey("!", 0x0021),
                OlOnalKey("।", 0x0964),
                OlOnalKey(",", 0x002C),
                OlOnalKey(".", 0x002E),
                OlOnalKey(":", 0x003A)
            ),
            listOf(
                OlOnalKey(";", 0x003B),
                OlOnalKey("-", 0x002D),
                OlOnalKey("_", 0x005F),
                OlOnalKey("(", 0x0028),
                OlOnalKey(")", 0x0029),
                OlOnalKey("\"", 0x0022)
            ),
            listOf(
                OlOnalKey("'", 0x0027),
                OlOnalKey("/", 0x002F),
                OlOnalKey("@", 0x0040),
                OlOnalKey("#", 0x0023),
                OlOnalKey("%", 0x0025),
                OlOnalKey("&", 0x0026)
            )
        )
        for (keys in symbolRows) {
            root.addView(
                buildKeyRow(
                    keys = keys,
                    rowHeightPx = rowHeightPx,
                    textSizeSp = if (isLandscape) 16f else 18f,
                    keyGapPx = keyGapPx,
                    bottomMarginPx = rowGapPx
                )
            )
        }

        val lastSymbolRow = listOf(
            OlOnalKey("*", 0x002A),
            OlOnalKey("+", 0x002B),
            OlOnalKey("=", 0x003D),
            OlOnalKey("[", 0x005B),
            OlOnalKey("]", 0x005D),
            OlOnalKey("\\", 0x005C)
        )
        root.addView(
            buildKeysAndBackspaceRow(
                keys = lastSymbolRow,
                rowHeightPx = rowHeightPx,
                textSizeSp = if (isLandscape) 16f else 18f,
                keyGapPx = keyGapPx,
                bottomMarginPx = rowGapPx
            )
        )
    }

    private fun addEmojiRows(
        root: LinearLayout,
        rowHeightPx: Int,
        rowGapPx: Int,
        keyGapPx: Int
    ) {
        val emojis = listOf(
            "😀", "😂", "🤣", "😊", "😍", "😘", "😎", "🤔",
            "😴", "😢", "😭", "😡", "👍", "👎", "👏", "🙏",
            "💪", "🔥", "❤️", "💔", "🎉", "🌸", "🌿", "☀️",
            "🌙", "⭐", "⚡", "🍚", "🍵", "🏠", "🚶", "👨",
            "👩", "👧", "👦", "🐄", "🐐", "🐓", "🌳", "🏹",
            "🎶", "📱", "📚", "✍️", "✅", "❌", "❓", "❗"
        )
        for (emojiRow in emojis.chunked(8)) {
            root.addView(
                buildEmojiRow(
                    emojis = emojiRow,
                    rowHeightPx = rowHeightPx,
                    keyGapPx = keyGapPx,
                    bottomMarginPx = rowGapPx
                )
            )
        }
    }

    private fun showPage(page: KeyboardPage) {
        hideKeyPreview()
        stopBackspaceRepeat()
        currentPage = page
        setInputView(onCreateInputView())
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        stopBackspaceRepeat()
        currentImeOptions = info?.imeOptions ?: EditorInfo.IME_NULL
        currentInputType = info?.inputType ?: 0
        currentTypedWord = ""
        refreshSuggestions()
        updateEnterKeyDescription()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        stopEffectAnimation()
        hideKeyPreview()
        stopBackspaceRepeat()
        currentPage = KeyboardPage.MAIN
        super.onFinishInputView(finishingInput)
    }

    override fun onWindowHidden() {
        stopEffectAnimation()
        hideKeyPreview()
        stopBackspaceRepeat()
        currentPage = KeyboardPage.MAIN
        super.onWindowHidden()
    }

    override fun onDestroy() {
        stopEffectAnimation()
        hideKeyPreview()
        stopBackspaceRepeat()
        getSharedPreferences("ol_onal_keyboard", MODE_PRIVATE)
            .unregisterOnSharedPreferenceChangeListener(heightPrefsListener)
        super.onDestroy()
    }

    private fun buildKeyRow(
        keys: List<OlOnalKey>,
        rowHeightPx: Int,
        textSizeSp: Float,
        keyGapPx: Int,
        bottomMarginPx: Int
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                rowHeightPx
            ).apply {
                bottomMargin = bottomMarginPx
            }
        }

        keys.forEachIndexed { index, key ->
            val keyView = createCharacterKey(key, textSizeSp)
            val params = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.MATCH_PARENT,
                1f
            ).apply {
                if (index > 0) leftMargin = keyGapPx / 2
                if (index < keys.lastIndex) rightMargin = keyGapPx / 2
            }
            row.addView(keyView, params)
        }

        return row
    }

    private fun buildKeysAndBackspaceRow(
        keys: List<OlOnalKey>,
        rowHeightPx: Int,
        textSizeSp: Float,
        keyGapPx: Int,
        bottomMarginPx: Int
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                rowHeightPx
            ).apply {
                bottomMargin = bottomMarginPx
            }
        }

        keys.forEachIndexed { index, key ->
            val keyView = createCharacterKey(key, textSizeSp)
            val params = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.MATCH_PARENT,
                1f
            ).apply {
                if (index > 0) leftMargin = keyGapPx / 2
                rightMargin = keyGapPx / 2
            }
            row.addView(keyView, params)
        }

        val backspaceView = createBackspaceKey()
        val bsParams = LinearLayout.LayoutParams(
            0,
            ViewGroup.LayoutParams.MATCH_PARENT,
            2.1f
        ).apply {
            leftMargin = keyGapPx / 2
        }
        row.addView(backspaceView, bsParams)

        return row
    }

    private fun buildEmojiRow(
        emojis: List<String>,
        rowHeightPx: Int,
        keyGapPx: Int,
        bottomMarginPx: Int
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                rowHeightPx
            ).apply {
                bottomMargin = bottomMarginPx
            }
        }

        emojis.forEachIndexed { index, emoji ->
            val keyView = createEmojiKey(emoji)
            val params = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.MATCH_PARENT,
                1f
            ).apply {
                if (index > 0) leftMargin = keyGapPx / 2
                if (index < emojis.lastIndex) rightMargin = keyGapPx / 2
            }
            row.addView(keyView, params)
        }

        return row
    }

    private fun buildBottomRow(
        rowHeightPx: Int,
        keyGapPx: Int
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                rowHeightPx
            )
        }

        // Page buttons: ?123 for symbols, emoji face for emoji page,
        // and a clearly labelled Ol Onal button to come back.
        val mainPageLabel = "OL-ONAL"
        when (currentPage) {
            KeyboardPage.MAIN -> {
                addWeightedKey(
                    row,
                    createActionTextKey("?123", "সিম্বল পেজ", 15f, uiTypeface) {
                        showPage(KeyboardPage.SYMBOLS)
                    },
                    1.25f, keyGapPx, hasLeftMargin = false, hasRightMargin = true
                )
                addWeightedKey(
                    row,
                    createActionTextKey("😊", "ইমোজি পেজ", 20f, null) {
                        showPage(KeyboardPage.EMOJI)
                    },
                    1f, keyGapPx, hasLeftMargin = true, hasRightMargin = true
                )
            }
            KeyboardPage.SYMBOLS -> {
                addWeightedKey(
                    row,
                    createActionTextKey(mainPageLabel, "মূল পেজ", 13f, uiTypeface) {
                        showPage(KeyboardPage.MAIN)
                    },
                    1.85f, keyGapPx, hasLeftMargin = false, hasRightMargin = true
                )
                addWeightedKey(
                    row,
                    createActionTextKey("😊", "ইমোজি পেজ", 20f, null) {
                        showPage(KeyboardPage.EMOJI)
                    },
                    1f, keyGapPx, hasLeftMargin = true, hasRightMargin = true
                )
            }
            KeyboardPage.EMOJI -> {
                addWeightedKey(
                    row,
                    createActionTextKey(mainPageLabel, "মূল পেজ", 13f, uiTypeface) {
                        showPage(KeyboardPage.MAIN)
                    },
                    1.85f, keyGapPx, hasLeftMargin = false, hasRightMargin = true
                )
                addWeightedKey(
                    row,
                    createActionTextKey("?123", "সিম্বল পেজ", 15f, uiTypeface) {
                        showPage(KeyboardPage.SYMBOLS)
                    },
                    1f, keyGapPx, hasLeftMargin = true, hasRightMargin = true
                )
            }
            KeyboardPage.TOOLS, KeyboardPage.THEMES, KeyboardPage.RESIZE -> {
                addWeightedKey(
                    row,
                    createActionTextKey(mainPageLabel, "মূল পেজ", 11f, uiTypeface) {
                        showPage(KeyboardPage.MAIN)
                    },
                    1.85f, keyGapPx, hasLeftMargin = false, hasRightMargin = true
                )
                addWeightedKey(
                    row,
                    createActionTextKey("😊", "ইমোজি পেজ", 20f, null) {
                        showPage(KeyboardPage.EMOJI)
                    },
                    1f, keyGapPx, hasLeftMargin = true, hasRightMargin = true
                )
            }
        }

        // Globe key (switch keyboard)
        val globeKey = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = keyBackground(currentTheme.keyAction)
            contentDescription = getString(R.string.key_globe_desc)
            setOnClickListener { view ->
                keyFeedback(view)
                switchKeyboard()
            }
        }
        val globeIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_globe)
            imageTintList = ColorStateList.valueOf(keyTextColor())
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        globeKey.addView(globeIcon, LinearLayout.LayoutParams(dp(22), dp(22)))
        addWeightedKey(row, globeKey, 1f, keyGapPx, hasLeftMargin = true, hasRightMargin = true)

        // Wide spacebar
        val spaceKey = TextView(this).apply {
            text = "OL-ONAL"
            setTextColor(keySubtleTextColor())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f * keyTextScale)
            typeface = bengaliTypeface ?: Typeface.DEFAULT
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = keyBackground(
                currentTheme.keyAction,
                keepBoxWhenBordersOff = true
            )
            contentDescription = getString(R.string.key_space_desc)
            setOnClickListener { view ->
                keyFeedback(view, AudioManager.FX_KEYPRESS_SPACEBAR)
                commitOutput(" ")
            }
        }
        addWeightedKey(row, spaceKey, 3.4f, keyGapPx, hasLeftMargin = true, hasRightMargin = true)

        // Danda beside the spacebar on the main and symbol pages.
        // The emoji page has no other backspace, so it gets one here.
        if (currentPage == KeyboardPage.EMOJI) {
            addWeightedKey(
                row,
                createBackspaceKey(),
                0.95f, keyGapPx, hasLeftMargin = true, hasRightMargin = true
            )
        } else {
            addWeightedKey(
                row,
                createActionTextKey("।", "দাঁড়ি", 19f, bengaliTypeface) {
                    commitOutput("।")
                },
                0.85f, keyGapPx, hasLeftMargin = true, hasRightMargin = true
            )
        }

        // Enter key
        val enterContainer = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = keyBackground(currentTheme.enter, pressedColor = currentTheme.enter)
            contentDescription = getString(R.string.key_enter_desc)
            setOnClickListener { view ->
                keyFeedback(view, AudioManager.FX_KEYPRESS_RETURN)
                handleEnterKey()
            }
        }
        val enterIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_enter)
            imageTintList = ColorStateList.valueOf(Color.WHITE)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        enterKeyView = enterIcon
        enterContainer.addView(enterIcon, LinearLayout.LayoutParams(dp(22), dp(22)))
        addWeightedKey(row, enterContainer, 1.5f, keyGapPx, hasLeftMargin = true, hasRightMargin = false)

        return row
    }

    private fun keyBackground(
        fillColor: Int,
        keepBoxWhenBordersOff: Boolean = false,
        pressedColor: Int? = null
    ): Drawable {
        // Borders off means no key box at all, like Desh/ Gboard:
        // only the letter or icon shows on the keyboard background.
        // The spacebar keeps its box in both conditions, and the box
        // still flashes while any key is pressed. Special effects
        // rest plain dark with no box and no border at all, as the
        // user said: the border and box appear only while the
        // wave or sweep is passing after a touch or a switch.
        val normalFill = when {
            isClickEffect -> currentTheme.background
            currentThemeId == "nature" -> fillColor
            showKeyBorders || keepBoxWhenBordersOff -> fillColor
            else -> Color.TRANSPARENT
        }
        val normal = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10).toFloat()
            setColor(normalFill)
            when {
                currentEffectId == "neon_border" ||
                    currentEffectId == "dark_rgb_glow" ->
                    setStroke(dp(1), Color.TRANSPARENT)
                currentEffectId == "water_ripple" ->
                    setStroke(dp(1), Color.TRANSPARENT)
                currentThemeId == "nature" ->
                    setStroke(dp(2), currentTheme.divider)
                showKeyBorders || currentEffectId != "none" ->
                    setStroke(dp(1), currentTheme.divider)
            }
        }
        // Glow effect on every key press: the pressed key fills
        // brighter and gets a bright glowing border in the
        // effect colour, in every theme and every effect.
        val glowColour = when (currentEffectId) {
            "water_ripple", "blue_wave" ->
                Color.parseColor("#38BDF8")
            "neon_border", "dark_rgb_glow" -> Color.WHITE
            "gold_wave", "white_yellow_wave" ->
                Color.parseColor("#FFC84D")
            "pink_wave", "colour_wave" ->
                Color.parseColor("#FF5FA2")
            else -> if (currentThemeId == "nature") {
                Color.parseColor("#FFC84D")
            } else {
                Color.parseColor("#D97757")
            }
        }
        val pressedBase = when (currentEffectId) {
            "water_ripple" -> Color.parseColor("#164E63")
            "neon_border", "dark_rgb_glow" ->
                Color.parseColor("#2A2A2A")
            else -> pressedColor ?: currentTheme.keyPressed
        }
        val pressed = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10).toFloat()
            setColor(blendColours(pressedBase, glowColour, 0.30f))
            setStroke(dp(2), glowColour)
        }
        return EffectKeyDrawable(normal).apply {
            baseFillColor = normalFill
            addState(intArrayOf(android.R.attr.state_pressed), pressed)
            addState(intArrayOf(), normal)
            effectKeys.add(this)
        }
    }


    private fun startEffectAnimation() {
        effectHandler.removeCallbacks(effectRunnable)
        effectStartedAtMs = System.currentTimeMillis()
        effectHandler.post(effectRunnable)
    }

    private fun stopEffectAnimation() {
        effectHandler.removeCallbacks(effectRunnable)
    }

    private fun assignEffectPhases(view: View, root: View) {
        val background = view.background
        if (background is EffectKeyDrawable && root.width > 0) {
            val rootLocation = IntArray(2)
            val viewLocation = IntArray(2)
            root.getLocationOnScreen(rootLocation)
            view.getLocationOnScreen(viewLocation)
            val centreX = viewLocation[0] + view.width / 2f
            val centreY = viewLocation[1] + view.height / 2f
            background.phase =
                ((centreX - rootLocation[0]) / root.width).coerceIn(0f, 1f)
            background.centreX = centreX - rootLocation[0]
            background.centreY = centreY - rootLocation[1]
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                assignEffectPhases(view.getChildAt(index), root)
            }
        }
    }

    private fun blendColours(base: Int, glow: Int, amount: Float): Int {
        val safe = amount.coerceIn(0f, 1f)
        fun channel(baseChannel: Int, glowChannel: Int): Int =
            (baseChannel + (glowChannel - baseChannel) * safe).roundToInt()
        return Color.argb(
            channel(Color.alpha(base), Color.alpha(glow)),
            channel(Color.red(base), Color.red(glow)),
            channel(Color.green(base), Color.green(glow)),
            channel(Color.blue(base), Color.blue(glow))
        )
    }

    // A tap starts the wave at that key. The ring then spreads
    // outward from there, so tapping on the left sends the wave
    // to the right, tapping at the top sends it down, and so on.
    // Neon also steps its colour on every tap.
    private fun startClickWave(view: View) {
        val root = effectRoot ?: return
        val rootLocation = IntArray(2)
        val viewLocation = IntArray(2)
        root.getLocationOnScreen(rootLocation)
        view.getLocationOnScreen(viewLocation)
        waveOriginX = viewLocation[0] + view.width / 2f - rootLocation[0]
        waveOriginY = viewLocation[1] + view.height / 2f - rootLocation[1]
        waveStartedAtMs = System.currentTimeMillis()
        waveActive = isClickEffect
        touchRippleActive = rippleForeground != null &&
            currentEffectId != "water_ripple" &&
            currentEffectId != "dark_rgb_glow" &&
            currentEffectId != "colour_wave" &&
            currentThemeId != "nature"
        touchRippleStartedAtMs = waveStartedAtMs
        if (currentEffectId == "neon_border" ||
            currentEffectId == "dark_rgb_glow"
        ) {
            // Colour changes on touch only, one step per touch.
            neonBaseHue = (neonBaseHue + 45f) % 360f
        }
        if (currentEffectId == "dark_rgb_glow" ||
            currentEffectId == "neon_border"
        ) {
            // Every touch shows the light sweep again.
            sweepActive = true
            sweepStartedAtMs = waveStartedAtMs
        }
        if (currentThemeId == "nature") {
            // Golden arrow from the tapped key, as in the
            // picture. It rises through the keyboard and
            // fades, sparkles beside the trail.
            rippleForeground?.launchArrow(
                waveOriginX,
                waveOriginY - view.height / 2f
            )
            arrowActive = true
        }
        rippleForeground?.apply {
            originX = waveOriginX
            originY = waveOriginY
            progress = 0f
            active = currentThemeId != "nature" &&
                currentEffectId != "colour_wave"
            strength = if (currentEffectId == "water_ripple" ||
                currentEffectId == "dark_rgb_glow"
            ) {
                1f
            } else {
                0.45f
            }
            invalidateSelf()
        }
        effectHandler.removeCallbacks(effectRunnable)
        effectHandler.post(effectRunnable)
    }

    private fun ringIntensity(
        distance: Float,
        ringRadius: Float,
        ringWidthPx: Float
    ): Float {
        if (ringRadius < 0f) return 0f
        val raw = (1f - abs(distance - ringRadius) / ringWidthPx)
            .coerceIn(0f, 1f)
        return raw * raw * (3f - 2f * raw)
    }

    private fun updateClickWaveFrame() {
        val root = effectRoot ?: return
        val durationMs = if (currentEffectId == "water_ripple") {
            950L
        } else {
            1150L
        }
        val elapsedMs = System.currentTimeMillis() - waveStartedAtMs
        var progress = if (waveActive) {
            elapsedMs / durationMs.toFloat()
        } else {
            1f
        }
        if (progress >= 1f) {
            progress = 1f
            waveActive = false
        }
        val maxRadius = hypot(
            root.width.toFloat(),
            root.height.toFloat()
        ) * 0.85f
        val ringRadius = progress * maxRadius
        rippleForeground?.apply {
            this.progress = progress
            active = waveActive
            invalidateSelf()
        }
        // Light sweep position: the bright band
        // travels left to right, then back right to left, like a
        // bike meter needle sweeping up and returning. It runs
        // once on switch and once per touch, never continuously.
        var sweepX = -1f
        var sweepFade = 0f
        if ((currentEffectId == "dark_rgb_glow" ||
                currentEffectId == "neon_border") && sweepActive
        ) {
            val sweepDurationMs = 1500L
            val sweepElapsedMs =
                System.currentTimeMillis() - sweepStartedAtMs
            if (sweepElapsedMs >= sweepDurationMs) {
                sweepActive = false
            } else {
                val t = sweepElapsedMs / sweepDurationMs.toFloat()
                sweepX = if (t < 0.5f) {
                    -0.25f + t * 2f * 1.5f
                } else {
                    1.25f - (t - 0.5f) * 2f * 1.5f
                }
                sweepFade = 1f - t * 0.25f
            }
        }
        for (key in effectKeys) {
            val distance = hypot(
                key.centreX - waveOriginX,
                key.centreY - waveOriginY
            )
            if (currentEffectId == "water_ripple") {
                // Three rings, like a drop in water: a strong ring
                // and two weaker rings following behind it.
                var intensity = if (waveActive) {
                    maxOf(
                        ringIntensity(
                            distance, ringRadius, dp(90).toFloat()
                        ),
                        ringIntensity(
                            distance,
                            ringRadius - dp(48),
                            dp(70).toFloat()
                        ) * 0.55f,
                        ringIntensity(
                            distance,
                            ringRadius - dp(96),
                            dp(60).toFloat()
                        ) * 0.30f
                    ) * (1f - progress * 0.55f)
                } else {
                    0f
                }
                intensity = intensity.coerceIn(0f, 1f)
                key.normalDrawable.setColor(
                    blendColours(
                        currentTheme.background,
                        Color.parseColor("#164E63"),
                        intensity * 0.85f
                    )
                )
                key.normalDrawable.setStroke(
                    dp(1) + (dp(2) * intensity).roundToInt(),
                    blendColours(
                        Color.TRANSPARENT,
                        Color.parseColor("#7DD3FC"),
                        intensity
                    )
                )
            } else {
                val waveIntensity = if (waveActive) {
                    ringIntensity(
                        distance, ringRadius, dp(120).toFloat()
                    ) * (1f - progress * 0.45f)
                } else {
                    0f
                }
                val sweepIntensity = if (sweepFade > 0f) {
                    val sweepDistance = abs(key.phase - sweepX)
                    val raw = (1f - sweepDistance / 0.28f)
                        .coerceIn(0f, 1f)
                    raw * raw * (3f - 2f * raw) * sweepFade
                } else {
                    0f
                }
                val intensity = maxOf(waveIntensity, sweepIntensity)
                // RGB border colour rests between touches and
                // changes only when a touch steps it.
                val hue = (neonBaseHue + key.phase * 140f +
                    distance / maxOf(1, root.width) * 60f) % 360f
                val neon = Color.HSVToColor(
                    floatArrayOf(
                        hue,
                        0.85f,
                        0.85f + 0.15f * intensity
                    )
                )
                // Glow fill and border appear only while the
                // sweep or the tap wave passes over the key.
                // At rest there is no box and no border, only
                // dark and the letter.
                key.normalDrawable.setColor(
                    blendColours(
                        currentTheme.background,
                        neon,
                        intensity * 0.32f
                    )
                )
                key.normalDrawable.setStroke(
                    dp(1) + (dp(2) * intensity).roundToInt(),
                    blendColours(
                        Color.TRANSPARENT,
                        blendColours(
                            neon,
                            Color.WHITE,
                            intensity * 0.35f
                        ),
                        intensity
                    )
                )
            }
        }
    }

    private fun updateTouchRipple() {
        if (!touchRippleActive) return
        val progress = (System.currentTimeMillis() -
            touchRippleStartedAtMs) / 650f
        if (progress >= 1f) {
            touchRippleActive = false
            rippleForeground?.apply {
                this.progress = 1f
                active = false
                invalidateSelf()
            }
            return
        }
        rippleForeground?.apply {
            this.progress = progress
            active = true
            invalidateSelf()
        }
    }

    private fun updateEffectFrame() {
        updateTouchRipple()
        val arrowsLive = rippleForeground?.hasLiveArrows() == true
        if (arrowsLive || arrowActive) {
            rippleForeground?.invalidateSelf()
        }
        arrowActive = arrowsLive
        if (currentEffectId == "none") return
        if (isClickEffect) {
            updateClickWaveFrame()
            return
        }
        val cycleMs = 3600L
        val progress =
            ((System.currentTimeMillis() - effectStartedAtMs) % cycleMs) /
                cycleMs.toFloat()
        // The bright band starts off the left edge and leaves at the
        // right edge, so the wave always travels left to right.
        val waveX = -0.25f + progress * 1.5f
        for (key in effectKeys) {
            val distance = abs(key.phase - waveX)
            val raw = (1f - distance / 0.28f).coerceIn(0f, 1f)
            val intensity = raw * raw * (3f - 2f * raw)
            val glow = when (currentEffectId) {
                "gold_wave" -> Color.parseColor("#FFC84D")
                "pink_wave" -> Color.parseColor("#FF5FA2")
                "blue_wave" -> Color.parseColor("#38BDF8")
                "white_yellow_wave" -> Color.parseColor("#FFD54F")
                "colour_wave" -> Color.HSVToColor(
                    floatArrayOf(
                        (progress * 360f + key.phase * 140f) % 360f,
                        0.75f,
                        1f
                    )
                )
                else -> currentTheme.divider
            }
            val strokeColour = if (currentEffectId == "white_yellow_wave") {
                // White first as the wave reaches the key, then yellow
                // at the crest of the wave.
                if (intensity < 0.55f) {
                    blendColours(
                        currentTheme.divider,
                        Color.WHITE,
                        intensity / 0.55f
                    )
                } else {
                    blendColours(
                        Color.WHITE,
                        Color.parseColor("#FFD54F"),
                        (intensity - 0.55f) / 0.45f
                    )
                }
            } else {
                blendColours(currentTheme.divider, glow, intensity)
            }
            key.normalDrawable.setStroke(
                dp(1) + (dp(1) * intensity).roundToInt(),
                strokeColour
            )
            // Light sweep: the key fill itself lights up as the
            // bright band passes, not only the border.
            key.normalDrawable.setColor(
                blendColours(
                    key.baseFillColor,
                    glow,
                    intensity * 0.30f
                )
            )
        }
        if (currentEffectId == "colour_wave") {
            effectForeground?.colors = listOf(0f, 0.33f, 0.66f, 1f)
                .map { stop ->
                    val colour = Color.HSVToColor(
                        floatArrayOf(
                            (progress * 360f - stop * 140f + 360f) % 360f,
                            0.65f,
                            1f
                        )
                    )
                    Color.argb(
                        34,
                        Color.red(colour),
                        Color.green(colour),
                        Color.blue(colour)
                    )
                }
                .toIntArray()
        }
    }

    // --- Theme background: solid colour, or the custom photo dimmed
    // by the brightness setting so letters stay readable. ---
    private fun keyboardBackground(
        themeId: String,
        imagePath: String?,
        brightness: Int
    ): Drawable {
        if (themeId == "nature") {
            return NatureBackgroundDrawable()
        }
        if (themeId == "custom" && !imagePath.isNullOrEmpty()) {
            val bitmap = loadThemeBitmap(imagePath)
            if (bitmap != null) {
                val image = BitmapDrawable(resources, bitmap).apply {
                    gravity = Gravity.FILL
                }
                val overlayAlpha = ((100 - brightness) * 255 / 100)
                    .coerceIn(0, 255)
                val overlay = ColorDrawable(Color.argb(overlayAlpha, 0, 0, 0))
                return LayerDrawable(arrayOf(image, overlay))
            }
        }
        return ColorDrawable(currentTheme.background)
    }

    private fun loadThemeBitmap(path: String): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        if (cachedThemeBitmapPath == path &&
            cachedThemeBitmapModified == file.lastModified()
        ) {
            return cachedThemeBitmap
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 1080 ||
            bounds.outHeight / sampleSize > 1080
        ) {
            sampleSize *= 2
        }
        val decoded = BitmapFactory.decodeFile(
            path,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: return null
        // Centre-crop to roughly the keyboard shape so the photo is
        // not stretched.
        val targetAspect = 1.2f
        val aspect = decoded.width.toFloat() / decoded.height.toFloat()
        val cropped = when {
            aspect > targetAspect -> {
                val newWidth = (decoded.height * targetAspect).toInt()
                Bitmap.createBitmap(
                    decoded, (decoded.width - newWidth) / 2, 0,
                    newWidth, decoded.height
                )
            }
            aspect < targetAspect -> {
                val newHeight = (decoded.width / targetAspect).toInt()
                Bitmap.createBitmap(
                    decoded, 0, (decoded.height - newHeight) / 2,
                    decoded.width, newHeight
                )
            }
            else -> decoded
        }
        cachedThemeBitmap = cropped
        cachedThemeBitmapPath = path
        cachedThemeBitmapModified = file.lastModified()
        return cropped
    }

    // Tools panel opened by the four-square toolbar icon. It replaces
    // the letter rows inside the keyboard, like the Gboard menu, so
    // tapping the icon always shows something.
    private fun addToolsRows(
        root: LinearLayout,
        rowHeightPx: Int,
        rowGapPx: Int,
        keyGapPx: Int
    ) {
        val panelRowHeight = rowHeightPx * 2 + rowGapPx
        val tools: List<List<Triple<String, String, () -> Unit>>> = listOf(
            listOf(
                Triple("🎨", "Theme") {
                    showPage(KeyboardPage.THEMES)
                },
                Triple("📋", "Paste") {
                    pasteClipboard()
                    showPage(KeyboardPage.MAIN)
                },
                Triple("⧉", "Copy") {
                    currentInputConnection
                        ?.performContextMenuAction(android.R.id.copy)
                    showPage(KeyboardPage.MAIN)
                },
                Triple("✂", "Cut") {
                    currentInputConnection
                        ?.performContextMenuAction(android.R.id.cut)
                    showPage(KeyboardPage.MAIN)
                }
            ),
            listOf(
                Triple("☰", "Select all") {
                    currentInputConnection
                        ?.performContextMenuAction(android.R.id.selectAll)
                    showPage(KeyboardPage.MAIN)
                },
                Triple("◀", "Cursor") {
                    sendCursorKey(KeyEvent.KEYCODE_DPAD_LEFT)
                },
                Triple("▶", "Cursor") {
                    sendCursorKey(KeyEvent.KEYCODE_DPAD_RIGHT)
                },
                Triple("↕", "Resize") {
                    showPage(KeyboardPage.RESIZE)
                }
            ),
            listOf(
                Triple("😊", "Emoji") {
                    showPage(KeyboardPage.EMOJI)
                },
                Triple("?123", "Symbols") {
                    showPage(KeyboardPage.SYMBOLS)
                },
                // Settings also lives inside the four-icon tools
                // panel. Hide stays in the toolbar, so its panel
                // place goes to Settings.
                Triple("⚙", "Settings") {
                    openAppSettings()
                },
                Triple("←", "Back") {
                    showPage(KeyboardPage.MAIN)
                }
            )
        )
        for (toolRow in tools) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    panelRowHeight
                ).apply {
                    bottomMargin = rowGapPx
                }
            }
            toolRow.forEachIndexed { index, tool ->
                val button = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    isClickable = true
                    isFocusable = true
                    background = keyBackground(currentTheme.keyChar)
                    contentDescription = tool.second
                    setOnClickListener { view ->
                        keyFeedback(view)
                        tool.third()
                    }
                }
                button.addView(
                    TextView(this).apply {
                        text = tool.first
                        setTextColor(keyTextColor())
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
                        includeFontPadding = false
                        gravity = Gravity.CENTER
                    }
                )
                button.addView(
                    TextView(this).apply {
                        text = tool.second
                        setTextColor(keySubtleTextColor())
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                        includeFontPadding = false
                        gravity = Gravity.CENTER
                    }
                )
                addWeightedKey(
                    row,
                    button,
                    1f,
                    keyGapPx,
                    hasLeftMargin = index > 0,
                    hasRightMargin = index < toolRow.lastIndex
                )
            }
            root.addView(row)
        }
    }


    // Theme picker inside the keyboard itself, so tapping Theme in
    // the tools panel always shows the themes straight away. The
    // Photo choice uses the saved photo, or opens the app where the
    // photo and its visibility sliders live.
    private fun addThemeRows(
        root: LinearLayout,
        rowHeightPx: Int,
        rowGapPx: Int,
        keyGapPx: Int
    ) {
        val prefs = getSharedPreferences("ol_onal_keyboard", MODE_PRIVATE)
        val selectedId = prefs.getString("theme_id", "dark") ?: "dark"
        val hasPhoto = !prefs.getString("theme_image_path", null).isNullOrEmpty()
        val panelRowHeight = rowHeightPx * 2 + rowGapPx
        val themeRows: List<List<Triple<String, String, Int>>> = listOf(
            listOf(
                Triple("dark", "Dark", Color.parseColor("#12151B")),
                Triple("light", "Light", Color.parseColor("#EEF1F6")),
                Triple("green", "Green", Color.parseColor("#0E241A")),
                Triple("blue", "Blue", Color.parseColor("#0D1B2E")),
                Triple("purple", "Purple", Color.parseColor("#1D1430"))
            ),
            listOf(
                Triple("maroon", "Maroon", Color.parseColor("#2A1215")),
                Triple("nature", "Nature", Color.parseColor("#16A34A")),
                Triple("custom", "Photo", Color.parseColor("#D97757")),
                Triple("back", "Back", currentTheme.keyAction)
            )
        )
        for (themeRow in themeRows) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    panelRowHeight
                ).apply {
                    bottomMargin = rowGapPx
                }
            }
            themeRow.forEachIndexed { index, theme ->
                val isSelected = theme.first == selectedId
                val button = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    isClickable = true
                    isFocusable = true
                    background = keyBackground(currentTheme.keyChar)
                    contentDescription = theme.second
                    setOnClickListener { view ->
                        keyFeedback(view)
                        when {
                            theme.first == "back" ->
                                showPage(KeyboardPage.TOOLS)
                            theme.first == "custom" && !hasPhoto ->
                                openAppSettings()
                            else -> {
                                val editor = prefs.edit()
                                    .putString("theme_id", theme.first)
                                if (theme.first == "nature") {
                                    // Nature is a full look with
                                    // its arrow, so a dark
                                    // special effect is turned
                                    // off or it would hide it.
                                    editor.putString(
                                        "effect_id", "none"
                                    )
                                }
                                editor.apply()
                            }
                        }
                    }
                }
                button.addView(
                    View(this).apply {
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(theme.third)
                            setStroke(
                                dp(if (isSelected) 3 else 1),
                                if (isSelected) {
                                    Color.parseColor("#D97757")
                                } else {
                                    currentTheme.divider
                                }
                            )
                        }
                    },
                    LinearLayout.LayoutParams(dp(36), dp(36))
                )
                button.addView(
                    TextView(this).apply {
                        text = if (isSelected) {
                            "✓ " + theme.second
                        } else {
                            theme.second
                        }
                        setTextColor(
                            if (isSelected) {
                                Color.parseColor("#D97757")
                            } else {
                                keySubtleTextColor()
                            }
                        )
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        includeFontPadding = false
                        gravity = Gravity.CENTER
                        setPadding(0, dp(6), 0, 0)
                    }
                )
                addWeightedKey(
                    row,
                    button,
                    1f,
                    keyGapPx,
                    hasLeftMargin = index > 0,
                    hasRightMargin = index < themeRow.lastIndex
                )
            }
            root.addView(row)
        }

        // Effects row: Normal and the colour waves. Below it, the
        // Special Effect row holds the dark special effects, as
        // the user asked. Each row is one letter-row tall so the
        // Theme page keeps the same total height as before.
        val savedSelectedEffectId =
            prefs.getString("effect_id", "none") ?: "none"
        val selectedEffectId = if (savedSelectedEffectId == "black_keys") {
            "water_ripple"
        } else {
            savedSelectedEffectId
        }
        val effects = listOf(
            Triple("none", "Normal", currentTheme.divider),
            Triple("gold_wave", "Gold", Color.parseColor("#FFC84D")),
            Triple("colour_wave", "Colour", Color.parseColor("#FF5FA2")),
            Triple("pink_wave", "Pink", Color.parseColor("#FF5FA2")),
            Triple("blue_wave", "Blue", Color.parseColor("#38BDF8")),
            Triple(
                "white_yellow_wave",
                "White-Yellow",
                Color.parseColor("#FFD54F")
            )
        )
        val specialEffects = listOf(
            Triple(
                "water_ripple",
                "Dark Ripple",
                Color.parseColor("#38BDF8")
            ),
            Triple(
                "neon_border",
                "Dark Neon",
                Color.parseColor("#22C55E")
            ),
            Triple(
                "dark_rgb_glow",
                "Dark RGB",
                Color.parseColor("#FF5FA2")
            )
        )

        fun addEffectRow(
            rowEffects: List<Triple<String, String, Int>>,
            specialHeading: Boolean
        ) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    rowHeightPx
                ).apply {
                    bottomMargin = rowGapPx
                }
            }
            val cellCount = rowEffects.size +
                if (specialHeading) 1 else 0
            var cellIndex = 0
            if (specialHeading) {
                val heading = TextView(this).apply {
                    text = "Special Effect"
                    setTextColor(keyTextColor())
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    typeface = Typeface.DEFAULT_BOLD
                    includeFontPadding = false
                    gravity = Gravity.CENTER
                }
                addWeightedKey(
                    row,
                    heading,
                    1f,
                    keyGapPx,
                    hasLeftMargin = false,
                    hasRightMargin = true
                )
                cellIndex++
            }
            rowEffects.forEach { effect ->
                val isSelected = effect.first == selectedEffectId
                val button = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    isClickable = true
                    isFocusable = true
                    background = keyBackground(currentTheme.keyChar)
                    contentDescription =
                        effect.second + " effect"
                    setOnClickListener { view ->
                        keyFeedback(view)
                        prefs.edit()
                            .putString("effect_id", effect.first)
                            .apply()
                    }
                }
                button.addView(
                    View(this).apply {
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            if (effect.first == "white_yellow_wave") {
                                orientation =
                                    GradientDrawable.Orientation.LEFT_RIGHT
                                colors = intArrayOf(
                                    Color.WHITE,
                                    Color.parseColor("#FFD54F")
                                )
                            } else if (effect.first == "neon_border" ||
                                effect.first == "dark_rgb_glow"
                            ) {
                                orientation =
                                    GradientDrawable.Orientation.LEFT_RIGHT
                                colors = intArrayOf(
                                    Color.parseColor("#22C55E"),
                                    Color.parseColor("#38BDF8"),
                                    Color.parseColor("#A855F7"),
                                    Color.parseColor("#FF5FA2")
                                )
                            } else {
                                setColor(effect.third)
                            }
                            setStroke(
                                dp(if (isSelected) 3 else 1),
                                if (isSelected) {
                                    Color.parseColor("#D97757")
                                } else {
                                    currentTheme.divider
                                }
                            )
                        }
                    },
                    LinearLayout.LayoutParams(dp(16), dp(16))
                )
                button.addView(
                    TextView(this).apply {
                        text = if (isSelected) {
                            "✓ " + effect.second
                        } else {
                            effect.second
                        }
                        setTextColor(
                            if (isSelected) {
                                Color.parseColor("#D97757")
                            } else {
                                keySubtleTextColor()
                            }
                        )
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
                        includeFontPadding = false
                        gravity = Gravity.CENTER
                        maxLines = 1
                        setPadding(0, dp(2), 0, 0)
                    }
                )
                addWeightedKey(
                    row,
                    button,
                    1f,
                    keyGapPx,
                    hasLeftMargin = cellIndex > 0,
                    hasRightMargin = cellIndex < cellCount - 1
                )
                cellIndex++
            }
            root.addView(row)
        }

        addEffectRow(effects, specialHeading = false)
        addEffectRow(specialEffects, specialHeading = true)
    }

    // Gboard-style resize bar: drag the middle handle up to make the
    // keyboard taller and down to make it shorter. Done saves the
    // size, Reset returns to the marked suitable size of 80 percent.
    @SuppressLint("ClickableViewAccessibility")
    private fun buildResizeBar(heightPx: Int): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                heightPx
            )
        }
        val prefs = getSharedPreferences("ol_onal_keyboard", MODE_PRIVATE)

        fun resizeButton(label: String, weight: Float, action: () -> Unit) {
            val button = TextView(this).apply {
                text = label
                setTextColor(keyTextColor())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                includeFontPadding = false
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                background = keyBackground(currentTheme.keyAction)
                setOnClickListener { view ->
                    keyFeedback(view)
                    action()
                }
            }
            bar.addView(
                button,
                LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    weight
                ).apply {
                    leftMargin = dp(3)
                    rightMargin = dp(3)
                    topMargin = dp(3)
                    bottomMargin = dp(3)
                }
            )
        }

        resizeButton("↺ Reset", 1.2f) {
            currentHeightPercent = 80
            prefs.edit().putInt("height_percent", 80).apply()
            showPage(KeyboardPage.RESIZE)
        }

        val handle = TextView(this).apply {
            text = "↕ " + currentHeightPercent + "%"
            setTextColor(currentTheme.text)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            includeFontPadding = false
            gravity = Gravity.CENTER
            contentDescription = "Drag up or down to resize keyboard"
        }
        handle.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val rootView = (view.parent as? View)?.parent
                        as? LinearLayout
                    if (rootView != null && rootView.childCount > 2) {
                        val firstRowIndex = if (
                            prefs.getBoolean("show_suggestions", true)
                        ) 3 else 2
                        resizeRowViews = (firstRowIndex until rootView.childCount).map {
                            rootView.getChildAt(it)
                        }
                        resizeBaseRowHeights = resizeRowViews.map {
                            it.layoutParams.height
                        }
                        resizeBaseRootHeight = rootView.layoutParams.height
                    }
                    resizeStartRawY = event.rawY
                    resizeStartPercent = currentHeightPercent
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val density = resources.displayMetrics.density
                    val draggedDp = (resizeStartRawY - event.rawY) / density
                    val newPercent = (resizeStartPercent + draggedDp / 3f)
                        .roundToInt()
                        .coerceIn(70, 120)
                    if (newPercent != currentHeightPercent) {
                        currentHeightPercent = newPercent
                        handle.text = "↕ " + newPercent + "%"
                        val rootView = (view.parent as? View)?.parent
                            as? LinearLayout
                        if (rootView != null &&
                            resizeStartPercent > 0 &&
                            resizeRowViews.isNotEmpty()
                        ) {
                            val factor = newPercent.toFloat() /
                                resizeStartPercent.toFloat()
                            var totalDiff = 0
                            resizeRowViews.forEachIndexed { index, rowView ->
                                val base = resizeBaseRowHeights[index]
                                val newHeight = maxOf(
                                    dp(18),
                                    (base * factor).roundToInt()
                                )
                                totalDiff += newHeight - base
                                rowView.layoutParams.height = newHeight
                            }
                            rootView.layoutParams.height =
                                resizeBaseRootHeight + totalDiff
                            rootView.requestLayout()
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    prefs.edit()
                        .putInt("height_percent", currentHeightPercent)
                        .apply()
                    true
                }
                else -> false
            }
        }
        bar.addView(
            handle,
            LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.MATCH_PARENT,
                1.6f
            )
        )

        resizeButton("✓ Done", 1.2f) {
            prefs.edit()
                .putInt("height_percent", currentHeightPercent)
                .apply()
            showPage(KeyboardPage.MAIN)
        }
        return bar
    }

    // --- Toolbar above the keys: every button does real work. ---
    private fun buildToolbar(heightPx: Int): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                heightPx
            )
        }
        addAppsToolbarButton(row) {
            if (currentPage == KeyboardPage.TOOLS) {
                showPage(KeyboardPage.MAIN)
            } else {
                showPage(KeyboardPage.TOOLS)
            }
        }
        addToolbarButton(row, "📋", "Paste") { pasteClipboard() }
        addToolbarButton(row, "⧉", "Copy") {
            currentInputConnection?.performContextMenuAction(android.R.id.copy)
        }
        addToolbarButton(row, "✂", "Cut") {
            currentInputConnection?.performContextMenuAction(android.R.id.cut)
        }
        row.addView(
            View(this),
            LinearLayout.LayoutParams(0, 1, 1f)
        )
        addToolbarButton(row, "◀", "Move cursor left") {
            sendCursorKey(KeyEvent.KEYCODE_DPAD_LEFT)
        }
        addToolbarButton(row, "▶", "Move cursor right") {
            sendCursorKey(KeyEvent.KEYCODE_DPAD_RIGHT)
        }
        // Settings gear in the toolbar itself, so the app settings
        // open in one tap without going through the tools panel.
        addToolbarButton(row, "⚙", "Settings") {
            openAppSettings()
        }
        addToolbarButton(row, "⌄", "Hide keyboard") {
            requestHideSelf(0)
        }
        return row
    }

    // --- Word suggestion strip below the toolbar. It scrolls
    // sideways, so all 20 words are reachable, and while typing
    // the matching words come to the front. ---
    private fun buildSuggestionStrip(heightPx: Int): HorizontalScrollView {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        suggestionContainer = container
        val scrollView = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                heightPx
            )
            addView(container)
        }
        suggestionScrollView = scrollView
        refreshSuggestions()
        return scrollView
    }

    private fun refreshSuggestions() {
        val container = suggestionContainer ?: return
        val prefix = currentTypedWord
        val matches = if (prefix.isEmpty()) {
            suggestionWords
        } else {
            suggestionWords.filter { it.startsWith(prefix) }
        }
        // No match still shows every word, so the strip never
        // looks empty or broken while typing another word.
        val shown = if (matches.isEmpty()) suggestionWords else matches
        container.removeAllViews()
        shown.forEachIndexed { index, word ->
            if (index > 0) {
                container.addView(
                    View(this).apply {
                        setBackgroundColor(currentTheme.divider)
                    },
                    LinearLayout.LayoutParams(dp(1), dp(20)).apply {
                        gravity = Gravity.CENTER_VERTICAL
                    }
                )
            }
            val chip = TextView(this).apply {
                text = word
                setTextColor(currentTheme.text)
                setTextSize(
                    TypedValue.COMPLEX_UNIT_SP,
                    minOf(16f * keyTextScale, 19f)
                )
                typeface = olOnalTypeface ?: Typeface.DEFAULT
                includeFontPadding = false
                gravity = Gravity.CENTER
                // Same upward nudge as the letter keys, so the
                // Ol Onal glyphs sit in the middle of the strip.
                setPadding(dp(14), 0, dp(14), dp(4))
                maxLines = 1
                isClickable = true
                isFocusable = true
                background = toolbarButtonBackground()
                contentDescription = word
                setOnClickListener { view ->
                    keyFeedback(view)
                    commitSuggestion(word)
                }
            }
            container.addView(
                chip,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
        suggestionScrollView?.post {
            suggestionScrollView?.scrollTo(0, 0)
        }
    }

    private fun commitSuggestion(word: String) {
        val ic: InputConnection = currentInputConnection ?: return
        val typed = currentTypedWord
        if (typed.isNotEmpty()) {
            // Only remove the typed part when it is really the
            // text just before the cursor, so a moved cursor can
            // never make this delete the wrong letters.
            val beforeCursor = ic.getTextBeforeCursor(typed.length, 0)
                ?.toString()
            if (beforeCursor == typed) {
                val codePoints = typed.codePointCount(0, typed.length)
                if (!ic.deleteSurroundingTextInCodePoints(codePoints, 0)) {
                    ic.deleteSurroundingText(typed.length, 0)
                }
            }
        }
        ic.commitText(word + " ", 1)
        currentTypedWord = ""
        refreshSuggestions()
    }

    private fun isOlOnalText(text: String): Boolean {
        if (text.isEmpty()) return false
        var index = 0
        while (index < text.length) {
            val codePoint = Character.codePointAt(text, index)
            if (codePoint !in 0x1E5D0..0x1E5FF) return false
            index += Character.charCount(codePoint)
        }
        return true
    }

    private fun toolbarButtonBackground(): StateListDrawable {
        return StateListDrawable().apply {
            addState(
                intArrayOf(android.R.attr.state_pressed),
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(10).toFloat()
                    setColor(currentTheme.keyPressed)
                }
            )
            addState(
                intArrayOf(),
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(10).toFloat()
                    setColor(Color.TRANSPARENT)
                }
            )
        }
    }

    // The four small rounded squares at the left of the toolbar,
    // drawn in code so it looks the same on every phone and follows
    // the theme colour, dark on the light theme and white elsewhere.
    private inner class AppsGridDrawable(
        iconColor: Int
    ) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iconColor
            style = Paint.Style.FILL
        }

        override fun draw(canvas: Canvas) {
            val width = bounds.width().toFloat()
            val height = bounds.height().toFloat()
            if (width <= 0f || height <= 0f) return
            val gapX = width * 0.16f
            val gapY = height * 0.16f
            val cellWidth = (width - gapX) / 2f
            val cellHeight = (height - gapY) / 2f
            val radius = minOf(cellWidth, cellHeight) * 0.30f
            for (rowIndex in 0..1) {
                for (columnIndex in 0..1) {
                    val left = bounds.left + columnIndex * (cellWidth + gapX)
                    val top = bounds.top + rowIndex * (cellHeight + gapY)
                    canvas.drawRoundRect(
                        RectF(left, top, left + cellWidth, top + cellHeight),
                        radius,
                        radius,
                        paint
                    )
                }
            }
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
            invalidateSelf()
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
            invalidateSelf()
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

        override fun getIntrinsicWidth(): Int = dp(20)

        override fun getIntrinsicHeight(): Int = dp(20)
    }

    private fun addAppsToolbarButton(
        row: LinearLayout,
        action: () -> Unit
    ) {
        val button = ImageView(this).apply {
            setImageDrawable(AppsGridDrawable(currentTheme.text))
            scaleType = ImageView.ScaleType.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = "Ol Onal tools"
            background = toolbarButtonBackground()
            setOnClickListener { view ->
                keyFeedback(view)
                action()
            }
        }
        row.addView(
            button,
            LinearLayout.LayoutParams(dp(42), ViewGroup.LayoutParams.MATCH_PARENT)
        )
    }

    private fun addToolbarButton(
        row: LinearLayout,
        label: String,
        description: String,
        action: () -> Unit
    ) {
        val button = TextView(this).apply {
            text = label
            setTextColor(currentTheme.text)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            includeFontPadding = false
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = description
            background = toolbarButtonBackground()
            setOnClickListener { view ->
                keyFeedback(view)
                action()
            }
        }
        row.addView(button, LinearLayout.LayoutParams(dp(42), ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun openAppSettings() {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
            ?: return
        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        runCatching { startActivity(intent) }
    }

    private fun pasteClipboard() {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager
        val text = clipboard?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(this)
            ?.toString()
        if (!text.isNullOrEmpty()) {
            commitOutput(text)
        } else {
            currentInputConnection?.performContextMenuAction(android.R.id.paste)
            currentTypedWord = ""
            refreshSuggestions()
        }
    }

    private fun sendCursorKey(keyCode: Int) {
        val ic: InputConnection = currentInputConnection ?: return
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        currentTypedWord = ""
        refreshSuggestions()
    }

    private fun addWeightedKey(
        row: LinearLayout,
        keyView: View,
        weight: Float,
        keyGapPx: Int,
        hasLeftMargin: Boolean,
        hasRightMargin: Boolean
    ) {
        val params = LinearLayout.LayoutParams(
            0,
            ViewGroup.LayoutParams.MATCH_PARENT,
            weight
        ).apply {
            if (hasLeftMargin) leftMargin = keyGapPx / 2
            if (hasRightMargin) rightMargin = keyGapPx / 2
        }
        row.addView(keyView, params)
    }

    // Letter size follows the key height, like other keyboards: when
    // the keyboard is made shorter the letters shrink with the keys
    // instead of staying big and getting cut off inside the box.
    // The Key text size setting is applied after that fitting, so
    // 80 percent and 120 percent always look different. Before, the
    // fitting cap was applied last and both settings were squeezed
    // back to the same capped size on a short keyboard.
    private fun fittedKeyTextSize(
        requestedSp: Float,
        maxRowRatio: Float = 0.64f
    ): Float {
        if (keyRowHeightPx <= 0) return requestedSp * keyTextScale
        val rowHeightDp = keyRowHeightPx / resources.displayMetrics.density
        val fittedBase = minOf(requestedSp, rowHeightDp * maxRowRatio)
        return minOf(fittedBase * keyTextScale, rowHeightDp * 0.88f)
    }

    private fun createActionTextKey(
        label: String,
        description: String,
        textSizeSp: Float,
        keyTypeface: Typeface?,
        onClick: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(keyTextColor())
            setTextSize(
                TypedValue.COMPLEX_UNIT_SP,
                fittedKeyTextSize(textSizeSp)
            )
            typeface = keyTypeface ?: Typeface.DEFAULT
            includeFontPadding = false
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(3))
            maxLines = 1
            isClickable = true
            isFocusable = true
            background = keyBackground(currentTheme.keyAction)
            contentDescription = description
            setOnClickListener { view ->
                keyFeedback(view)
                onClick()
            }
        }
    }

    private fun createEmojiKey(emoji: String): TextView {
        return TextView(this).apply {
            text = emoji
            setTextSize(
                TypedValue.COMPLEX_UNIT_SP,
                fittedKeyTextSize(22f, maxRowRatio = 0.70f)
            )
            includeFontPadding = false
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(2))
            maxLines = 1
            isClickable = true
            isFocusable = true
            background = keyBackground(currentTheme.keyChar)
            contentDescription = emoji
            setOnClickListener { view ->
                keyFeedback(view)
                commitOutput(emoji)
            }
            attachKeyPreview(this, emoji, null)
        }
    }

    private fun createCharacterKey(key: OlOnalKey, textSizeSp: Float): TextView {
        return TextView(this).apply {
            val isOlOnal = key.codePoint in 0x1E5D0..0x1E5FF
            text = if (isOlOnal) key.output else key.label
            setTextColor(keyTextColor())
            setTextSize(
                TypedValue.COMPLEX_UNIT_SP,
                fittedKeyTextSize(textSizeSp)
            )
            typeface = if (isOlOnal) olOnalTypeface ?: Typeface.DEFAULT else bengaliTypeface ?: Typeface.DEFAULT
            includeFontPadding = false
            gravity = Gravity.CENTER
            // The Ol Onal font sits low in its line box, so nudge the
            // glyph up to the middle of the key.
            setPadding(0, 0, 0, if (isOlOnal) dp(6) else dp(3))
            maxLines = 1
            isClickable = true
            isFocusable = true
            background = keyBackground(currentTheme.keyChar)
            contentDescription = getString(R.string.key_output_desc, key.label)
            setOnClickListener { view ->
                keyFeedback(view)
                commitOutput(key.output)
            }
            attachKeyPreview(this, text.toString(), typeface)
        }
    }

    // Key preview: while a key is pressed, the character shows big in a
    // bubble above the key, like Desh Keyboard, so the finger does not
    // hide which key is being pressed. Returning false from the touch
    // listener keeps the normal click and pressed colour working.
    @SuppressLint("ClickableViewAccessibility")
    private fun attachKeyPreview(
        keyView: TextView,
        previewText: String,
        previewTypeface: Typeface?
    ) {
        keyView.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN ->
                    showKeyPreview(view, previewText, previewTypeface)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    hideKeyPreview(view)
            }
            false
        }
    }

    private fun showKeyPreview(
        anchor: View,
        previewText: String,
        previewTypeface: Typeface?
    ) {
        if (anchor.width == 0 || anchor.height == 0) return

        val previewTextView = keyPreviewText ?: TextView(this).apply {
            setTextColor(currentTheme.text)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
            includeFontPadding = false
            gravity = Gravity.CENTER
            maxLines = 1
        }.also { keyPreviewText = it }
        previewTextView.setTextColor(currentTheme.text)
        previewTextView.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(12).toFloat()
            setColor(currentTheme.previewBackground)
            setStroke(dp(1), currentTheme.divider)
        }
        previewTextView.text = previewText
        previewTextView.typeface = previewTypeface ?: Typeface.DEFAULT

        val popupWidth = maxOf(anchor.width, dp(56))
        val popupHeight = dp(64)
        val xOffset = (anchor.width - popupWidth) / 2
        val yOffset = -(anchor.height + popupHeight + dp(6))
        keyPreviewAnchor = anchor

        val popup = keyPreviewPopup
        if (popup == null) {
            keyPreviewPopup = PopupWindow(
                previewTextView, popupWidth, popupHeight, false
            ).apply {
                isTouchable = false
                isOutsideTouchable = false
                isClippingEnabled = false
                elevation = dp(8).toFloat()
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                showAsDropDown(anchor, xOffset, yOffset)
            }
        } else {
            if (popup.isShowing) popup.dismiss()
            popup.width = popupWidth
            popup.height = popupHeight
            popup.showAsDropDown(anchor, xOffset, yOffset)
        }
    }

    private fun hideKeyPreview(anchor: View? = null) {
        if (anchor != null && anchor !== keyPreviewAnchor) return
        keyPreviewAnchor = null
        keyPreviewPopup?.dismiss()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createBackspaceKey(): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = keyBackground(currentTheme.keyAction)
            contentDescription = getString(R.string.key_backspace_desc)
        }

        val icon = ImageView(this).apply {
            setImageResource(R.drawable.ic_backspace)
            imageTintList = ColorStateList.valueOf(keyTextColor())
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        container.addView(
            icon,
            LinearLayout.LayoutParams(dp(18), dp(18))
        )

        container.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    view.isPressed = true
                    keyFeedback(view, AudioManager.FX_KEYPRESS_DELETE)
                    deleteOneCodePoint()
                    startBackspaceRepeat()
                    true
                }
                MotionEvent.ACTION_UP -> {
                    view.isPressed = false
                    stopBackspaceRepeat()
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    view.isPressed = false
                    stopBackspaceRepeat()
                    true
                }
                else -> false
            }
        }

        container.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) {
                stopBackspaceRepeat()
            }
        })

        return container
    }

    private fun startBackspaceRepeat() {
        stopBackspaceRepeat()
        isBackspaceRepeating = true
        repeatHandler.postDelayed(backspaceRepeatRunnable, BACKSPACE_INITIAL_DELAY_MS)
    }

    private fun stopBackspaceRepeat() {
        isBackspaceRepeating = false
        repeatHandler.removeCallbacks(backspaceRepeatRunnable)
    }


    // One place for every key press: optional click sound and
    // vibration, both controlled from the Sound & vibration card.
    private fun keyFeedback(
        view: View,
        soundEffect: Int = AudioManager.FX_KEYPRESS_STANDARD
    ) {
        // Every tap feeds the click effects first, before sound
        // and vibration settings can return early.
        startClickWave(view)
        val prefs = getSharedPreferences("ol_onal_keyboard", MODE_PRIVATE)
        if (prefs.getBoolean("key_sound_enabled", true)) {
            val volume = prefs.getInt("key_sound_volume", 40)
                .coerceIn(0, 100) / 100f
            if (volume > 0f) {
                runCatching {
                    val audioManager =
                        getSystemService(AUDIO_SERVICE) as? AudioManager
                    audioManager?.playSoundEffect(soundEffect, volume)
                }
            }
        }
        if (!prefs.getBoolean("key_vibration_enabled", true)) return
        val strength = prefs.getInt("key_vibration_strength", 50)
            .coerceIn(10, 100)
        val vibrated = runCatching {
            @Suppress("DEPRECATION")
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                getSystemService(VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator == null || !vibrator.hasVibrator()) {
                false
            } else {
                val durationMs = 8L + strength * 27L / 100L
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val amplitude = (strength * 255 / 100).coerceIn(1, 255)
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(durationMs, amplitude)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
                true
            }
        }.getOrDefault(false)
        if (!vibrated) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    private fun commitOutput(text: String) {
        val ic: InputConnection = currentInputConnection ?: return
        ic.commitText(text, 1)
        // Remember the Ol Onal word being typed so the suggestion
        // strip can bring the matching words to the front. Space,
        // punctuation, digits and emoji end the word.
        currentTypedWord = if (isOlOnalText(text)) {
            currentTypedWord + text
        } else {
            ""
        }
        refreshSuggestions()
    }

    private fun deleteOneCodePoint() {
        val ic: InputConnection = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            currentTypedWord = ""
            refreshSuggestions()
            return
        }
        val deleted = ic.deleteSurroundingTextInCodePoints(1, 0)
        if (!deleted) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
        }
        if (currentTypedWord.isNotEmpty()) {
            val lastIndex = currentTypedWord.offsetByCodePoints(
                currentTypedWord.length, -1
            )
            currentTypedWord = currentTypedWord.substring(0, lastIndex)
        }
        refreshSuggestions()
    }

    private fun handleEnterKey() {
        val ic: InputConnection = currentInputConnection ?: return
        val action = currentImeOptions and EditorInfo.IME_MASK_ACTION
        val isNoEnterAction = (currentImeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        val isMultiLine = (currentInputType and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE) != 0

        val hasAction = !isNoEnterAction && action != EditorInfo.IME_ACTION_NONE &&
            action != EditorInfo.IME_ACTION_UNSPECIFIED

        if (hasAction && !isMultiLine) {
            if (!ic.performEditorAction(action)) {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        } else {
            ic.commitText("\n", 1)
        }
        currentTypedWord = ""
        refreshSuggestions()
    }

    private fun updateEnterKeyDescription() {
        val icon = enterKeyView ?: return
        val parent = icon.parent as? View ?: return
        parent.contentDescription = getString(R.string.key_enter_desc)
    }

    private fun switchKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        val switched = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            switchToNextInputMethod(false)
        } else {
            false
        }
        if (!switched) {
            imm.showInputMethodPicker()
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    companion object {
        private const val BACKSPACE_INITIAL_DELAY_MS = 400L
        private const val BACKSPACE_REPEAT_INTERVAL_MS = 55L
    }
}
