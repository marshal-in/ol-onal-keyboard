package com.example.ime

import android.annotation.SuppressLint
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.R

class OlOnalInputMethodService : InputMethodService() {

    private enum class KeyboardPage { MAIN, SYMBOLS, EMOJI }

    private var currentPage: KeyboardPage = KeyboardPage.MAIN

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
    private var showKeyBorders: Boolean = true

    private val heightPrefsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (
                (key == "height_percent" || key == "key_text_percent" ||
                    key == "bottom_space" || key == "show_key_borders") &&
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

    override fun onCreateInputView(): View {
        enterKeyView = null
        val sizePrefs = getSharedPreferences("ol_onal_keyboard", MODE_PRIVATE)
        val heightPercent = sizePrefs
            .getInt("height_percent", 92)
            .coerceIn(82, 112)
        keyTextScale = sizePrefs
            .getInt("key_text_percent", 100)
            .coerceIn(80, 120) / 100f
        val bottomSpace = sizePrefs.getBoolean("bottom_space", false)
        showKeyBorders = sizePrefs.getBoolean("show_key_borders", true)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(COLOR_KEYBOARD_BG))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            val topPad = dp(6)
            val sidePad = dp(4)
            val bottomPad = dp(if (bottomSpace) 36 else 8)
            setPadding(sidePad, topPad, sidePad, bottomPad)
        }

        val topBorder = View(this).apply {
            setBackgroundColor(Color.parseColor(COLOR_DIVIDER))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {
                bottomMargin = dp(4)
            }
        }
        root.addView(topBorder)

        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        var letterRowHeight = dp((if (isLandscape) 32 else 38) * heightPercent / 100)
        var bottomRowHeight = dp((if (isLandscape) 34 else 40) * heightPercent / 100)
        val rowGap = dp(if (isLandscape) 3 else 4)
        val keyGap = dp(3)

        // Keep the whole keyboard, including the bottom navigation row,
        // inside the input window. Without this cap the bottom row can be
        // pushed below the screen on the symbol and emoji pages.
        val maxKeyboardHeightPx =
            (resources.displayMetrics.heightPixels * 0.405f).toInt()
        val fixedHeightPx = rowGap * 6 + dp(if (bottomSpace) 47 else 19)
        val availableRowsPx = maxKeyboardHeightPx - fixedHeightPx
        val desiredRowsPx = letterRowHeight * 6 + bottomRowHeight
        if (desiredRowsPx > availableRowsPx && availableRowsPx > 0) {
            val scale = availableRowsPx.toFloat() / desiredRowsPx.toFloat()
            letterRowHeight = (letterRowHeight * scale).toInt()
            bottomRowHeight = (bottomRowHeight * scale).toInt()
        }

        when (currentPage) {
            KeyboardPage.MAIN -> addMainRows(root, isLandscape, letterRowHeight, rowGap, keyGap)
            KeyboardPage.SYMBOLS -> addSymbolRows(root, isLandscape, letterRowHeight, rowGap, keyGap)
            KeyboardPage.EMOJI -> addEmojiRows(root, letterRowHeight, rowGap, keyGap)
        }

        root.addView(
            buildBottomRow(
                rowHeightPx = bottomRowHeight,
                keyGapPx = keyGap
            )
        )

        val baseBottomPad = dp(if (bottomSpace) 36 else 8)
        val sidePad = dp(4)
        val topPad = dp(6)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val navInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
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
        stopBackspaceRepeat()
        currentPage = page
        setInputView(onCreateInputView())
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        stopBackspaceRepeat()
        currentImeOptions = info?.imeOptions ?: EditorInfo.IME_NULL
        currentInputType = info?.inputType ?: 0
        updateEnterKeyDescription()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        stopBackspaceRepeat()
        currentPage = KeyboardPage.MAIN
        super.onFinishInputView(finishingInput)
    }

    override fun onWindowHidden() {
        stopBackspaceRepeat()
        currentPage = KeyboardPage.MAIN
        super.onWindowHidden()
    }

    override fun onDestroy() {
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
                    1.6f, keyGapPx, hasLeftMargin = false, hasRightMargin = true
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
                    1.6f, keyGapPx, hasLeftMargin = false, hasRightMargin = true
                )
                addWeightedKey(
                    row,
                    createActionTextKey("?123", "সিম্বল পেজ", 15f, uiTypeface) {
                        showPage(KeyboardPage.SYMBOLS)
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
            background = keyBackground(R.drawable.bg_key_action, COLOR_KEY_ACTION)
            contentDescription = getString(R.string.key_globe_desc)
            setOnClickListener { view ->
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                switchKeyboard()
            }
        }
        val globeIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_globe)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        globeKey.addView(globeIcon, LinearLayout.LayoutParams(dp(22), dp(22)))
        addWeightedKey(row, globeKey, 1f, keyGapPx, hasLeftMargin = true, hasRightMargin = true)

        // Wide spacebar
        val spaceKey = TextView(this).apply {
            text = "OL-ONAL"
            setTextColor(Color.parseColor(COLOR_SUBTLE_LABEL))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f * keyTextScale)
            typeface = bengaliTypeface ?: Typeface.DEFAULT
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = keyBackground(R.drawable.bg_key_action, COLOR_KEY_ACTION)
            contentDescription = getString(R.string.key_space_desc)
            setOnClickListener { view ->
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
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
            background = keyBackground(R.drawable.bg_key_enter, COLOR_KEY_ENTER)
            contentDescription = getString(R.string.key_enter_desc)
            setOnClickListener { view ->
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                handleEnterKey()
            }
        }
        val enterIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_enter)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        enterKeyView = enterIcon
        enterContainer.addView(enterIcon, LinearLayout.LayoutParams(dp(22), dp(22)))
        addWeightedKey(row, enterContainer, 1.5f, keyGapPx, hasLeftMargin = true, hasRightMargin = false)

        return row
    }

    private fun keyBackground(drawableRes: Int, fillColor: String): Drawable? {
        if (showKeyBorders) {
            return ContextCompat.getDrawable(this, drawableRes)
        }
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(10).toFloat()
            setColor(Color.parseColor(fillColor))
        }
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

    private fun createActionTextKey(
        label: String,
        description: String,
        textSizeSp: Float,
        keyTypeface: Typeface?,
        onClick: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp * keyTextScale)
            typeface = keyTypeface ?: Typeface.DEFAULT
            includeFontPadding = false
            gravity = Gravity.CENTER
            maxLines = 1
            isClickable = true
            isFocusable = true
            background = keyBackground(R.drawable.bg_key_action, COLOR_KEY_ACTION)
            contentDescription = description
            setOnClickListener { view ->
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
        }
    }

    private fun createEmojiKey(emoji: String): TextView {
        return TextView(this).apply {
            text = emoji
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f * keyTextScale)
            includeFontPadding = false
            gravity = Gravity.CENTER
            maxLines = 1
            isClickable = true
            isFocusable = true
            background = keyBackground(R.drawable.bg_key_char, COLOR_KEY_CHAR)
            contentDescription = emoji
            setOnClickListener { view ->
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                commitOutput(emoji)
            }
        }
    }

    private fun createCharacterKey(key: OlOnalKey, textSizeSp: Float): TextView {
        return TextView(this).apply {
            val isOlOnal = key.codePoint in 0x1E5D0..0x1E5FF
            text = if (isOlOnal) key.output else key.label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp * keyTextScale)
            typeface = if (isOlOnal) olOnalTypeface ?: Typeface.DEFAULT else bengaliTypeface ?: Typeface.DEFAULT
            includeFontPadding = false
            gravity = Gravity.CENTER
            maxLines = 1
            isClickable = true
            isFocusable = true
            background = keyBackground(R.drawable.bg_key_char, COLOR_KEY_CHAR)
            contentDescription = getString(R.string.key_output_desc, key.label)
            setOnClickListener { view ->
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                commitOutput(key.output)
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createBackspaceKey(): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = keyBackground(R.drawable.bg_key_action, COLOR_KEY_ACTION)
            contentDescription = getString(R.string.key_backspace_desc)
        }

        val icon = ImageView(this).apply {
            setImageResource(R.drawable.ic_backspace)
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
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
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

    private fun commitOutput(text: String) {
        val ic: InputConnection = currentInputConnection ?: return
        ic.commitText(text, 1)
    }

    private fun deleteOneCodePoint() {
        val ic: InputConnection = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            return
        }
        val deleted = ic.deleteSurroundingTextInCodePoints(1, 0)
        if (!deleted) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
        }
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
        private const val COLOR_KEYBOARD_BG = "#12151B"
        private const val COLOR_DIVIDER = "#252B36"
        private const val COLOR_SUBTLE_LABEL = "#9AA3B5"
        private const val COLOR_KEY_CHAR = "#242B38"
        private const val COLOR_KEY_ACTION = "#1D232E"
        private const val COLOR_KEY_ENTER = "#D97757"
        private const val BACKSPACE_INITIAL_DELAY_MS = 400L
        private const val BACKSPACE_REPEAT_INTERVAL_MS = 55L
    }
}
