package com.example.ime

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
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
    private var currentImeOptions: Int = EditorInfo.IME_NULL
    private var currentInputType: Int = 0

    override fun onCreate() {
        super.onCreate()
        bengaliTypeface = ResourcesCompat.getFont(this, R.font.noto_sans_bengali)
        olOnalTypeface = ResourcesCompat.getFont(this, R.font.ol_onal)
        uiTypeface = ResourcesCompat.getFont(this, R.font.plus_jakarta_sans)
    }

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(COLOR_KEYBOARD_BG))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            // Keep clean top hairline divider
            val topPad = dp(6)
            val sidePad = dp(4)
            val bottomPad = dp(8)
            setPadding(sidePad, topPad, sidePad, bottomPad)
        }

        // Subtle top divider strip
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
        val digitRowHeight = dp(if (isLandscape) 34 else 40)
        val letterRowHeight = dp(if (isLandscape) 38 else 46)
        val bottomRowHeight = dp(if (isLandscape) 40 else 48)
        val rowGap = dp(if (isLandscape) 3 else 5)
        val keyGap = dp(3)

        // Row: Digits (10 keys)
        root.addView(
            buildKeyRow(
                keys = OlOnalLayout.digitsRow.keys,
                rowHeightPx = digitRowHeight,
                textSizeSp = if (isLandscape) 14f else 16f,
                keyGapPx = keyGap,
                bottomMarginPx = rowGap
            )
        )

        // Letter rows 1..5 (6 keys each)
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
                    rowHeightPx = letterRowHeight,
                    textSizeSp = if (isLandscape) 17f else 20f,
                    keyGapPx = keyGap,
                    bottomMarginPx = rowGap
                )
            )
        }

        // Row 6: Signs & punctuation + wide মুছো backspace key
        root.addView(
            buildSignsAndBackspaceRow(
                rowHeightPx = letterRowHeight,
                textSizeSp = if (isLandscape) 16f else 19f,
                keyGapPx = keyGap,
                bottomMarginPx = rowGap
            )
        )

        // Bottom row: Globe (switch IME), wide Space, Enter
        root.addView(
            buildBottomRow(
                rowHeightPx = bottomRowHeight,
                keyGapPx = keyGap
            )
        )

        // Respect system gesture bar / 3-button navigation bar bottom inset inside IME window
        val baseBottomPad = dp(8)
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

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        stopBackspaceRepeat()
        currentImeOptions = info?.imeOptions ?: EditorInfo.IME_NULL
        currentInputType = info?.inputType ?: 0
        updateEnterKeyDescription()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        stopBackspaceRepeat()
        super.onFinishInputView(finishingInput)
    }

    override fun onWindowHidden() {
        stopBackspaceRepeat()
        super.onWindowHidden()
    }

    override fun onDestroy() {
        stopBackspaceRepeat()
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

    private fun buildSignsAndBackspaceRow(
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

        val keys = OlOnalLayout.signsRow.keys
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

        // Globe key (switch keyboard)
        val globeKey = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = ContextCompat.getDrawable(this@OlOnalInputMethodService, R.drawable.bg_key_action)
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

        row.addView(
            globeKey,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.3f).apply {
                rightMargin = keyGapPx / 2
            }
        )

        // Wide spacebar
        val spaceKey = TextView(this).apply {
            text = getString(R.string.key_space_label)
            setTextColor(Color.parseColor(COLOR_SUBTLE_LABEL))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = bengaliTypeface ?: Typeface.DEFAULT
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = ContextCompat.getDrawable(this@OlOnalInputMethodService, R.drawable.bg_key_action)
            contentDescription = getString(R.string.key_space_desc)
            setOnClickListener { view ->
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                commitOutput(" ")
            }
        }
        row.addView(
            spaceKey,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 4.7f).apply {
                leftMargin = keyGapPx / 2
                rightMargin = keyGapPx / 2
            }
        )

        // Enter key
        val enterContainer = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = ContextCompat.getDrawable(this@OlOnalInputMethodService, R.drawable.bg_key_enter)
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

        row.addView(
            enterContainer,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.8f).apply {
                leftMargin = keyGapPx / 2
            }
        )

        return row
    }

    private fun createCharacterKey(key: OlOnalKey, textSizeSp: Float): TextView {
        return TextView(this).apply {
            val isOlOnal = key.codePoint in 0x1E5D0..0x1E5FF
            text = if (isOlOnal) key.output else key.label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp)
            typeface = if (isOlOnal) olOnalTypeface ?: Typeface.DEFAULT else bengaliTypeface ?: Typeface.DEFAULT
            includeFontPadding = false
            gravity = Gravity.CENTER
            maxLines = 1
            isClickable = true
            isFocusable = true
            background = ContextCompat.getDrawable(this@OlOnalInputMethodService, R.drawable.bg_key_char)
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
            background = ContextCompat.getDrawable(this@OlOnalInputMethodService, R.drawable.bg_key_action)
            contentDescription = getString(R.string.key_backspace_desc)
        }

        val icon = ImageView(this).apply {
            setImageResource(R.drawable.ic_backspace)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val label = TextView(this).apply {
            text = getString(R.string.key_backspace_label)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = bengaliTypeface ?: Typeface.DEFAULT
            includeFontPadding = false
            maxLines = 1
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        container.addView(
            icon,
            LinearLayout.LayoutParams(dp(18), dp(18)).apply {
                rightMargin = dp(4)
            }
        )
        container.addView(
            label,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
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
        // Ol Onal characters are supplementary Unicode code points (U+1E5D0..U+1E5FF),
        // represented as UTF-16 surrogate pairs. deleteSurroundingTextInCodePoints(1, 0)
        // removes the entire Ol Onal character in a single tap on API 24+.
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
        private const val BACKSPACE_INITIAL_DELAY_MS = 400L
        private const val BACKSPACE_REPEAT_INTERVAL_MS = 55L
    }
}
