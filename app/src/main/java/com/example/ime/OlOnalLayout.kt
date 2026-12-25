package com.example.ime

import androidx.annotation.StringRes
import com.example.R

data class OlOnalKey(
    val label: String,
    val codePoint: Int,
    val output: String = String(Character.toChars(codePoint))
) {
    val hexCode: String
        get() = "U+%04X".format(codePoint)
}

data class OlOnalRow(
    @StringRes val titleRes: Int,
    val keys: List<OlOnalKey>
)

object OlOnalLayout {

    val digitsRow = OlOnalRow(
        titleRes = R.string.row_digits_title,
        keys = listOf(
            OlOnalKey("১", 0x1E5F2),
            OlOnalKey("২", 0x1E5F3),
            OlOnalKey("৩", 0x1E5F4),
            OlOnalKey("৪", 0x1E5F5),
            OlOnalKey("৫", 0x1E5F6),
            OlOnalKey("৬", 0x1E5F7),
            OlOnalKey("৭", 0x1E5F8),
            OlOnalKey("৮", 0x1E5F9),
            OlOnalKey("৯", 0x1E5FA),
            OlOnalKey("০", 0x1E5F1)
        )
    )

    val row1 = OlOnalRow(
        titleRes = R.string.row_1_title,
        keys = listOf(
            OlOnalKey("অ", 0x1E5D0),
            OlOnalKey("ম", 0x1E5D1),
            OlOnalKey("ঙ", 0x1E5D2),
            OlOnalKey("ড়", 0x1E5D3),
            OlOnalKey("ও", 0x1E5D4),
            OlOnalKey("য", 0x1E5D5)
        )
    )

    val row2 = OlOnalRow(
        titleRes = R.string.row_2_title,
        keys = listOf(
            OlOnalKey("আ", 0x1E5D6),
            OlOnalKey("দ'", 0x1E5D7),
            OlOnalKey("ব", 0x1E5D8),
            OlOnalKey("হ", 0x1E5D9),
            OlOnalKey("ল", 0x1E5DA),
            OlOnalKey("ওয়", 0x1E5DB)
        )
    )

    val row3 = OlOnalRow(
        titleRes = R.string.row_3_title,
        keys = listOf(
            OlOnalKey("ই", 0x1E5DC),
            OlOnalKey("ত", 0x1E5DD),
            OlOnalKey("প", 0x1E5DE),
            OlOnalKey("ট", 0x1E5DF),
            OlOnalKey("দ", 0x1E5E0),
            OlOnalKey("ন", 0x1E5E1)
        )
    )

    val row4 = OlOnalRow(
        titleRes = R.string.row_4_title,
        keys = listOf(
            OlOnalKey("উ", 0x1E5E2),
            OlOnalKey("ক", 0x1E5E3),
            OlOnalKey("ড", 0x1E5E4),
            OlOnalKey("জ", 0x1E5E5),
            OlOnalKey("ঞ", 0x1E5E6),
            OlOnalKey("র", 0x1E5E7)
        )
    )

    val row5 = OlOnalRow(
        titleRes = R.string.row_5_title,
        keys = listOf(
            OlOnalKey("এ", 0x1E5E8),
            OlOnalKey("স", 0x1E5E9),
            OlOnalKey("হ", 0x1E5EA),
            OlOnalKey("চ", 0x1E5EB),
            OlOnalKey("ণ", 0x1E5EC),
            OlOnalKey("গ", 0x1E5ED)
        )
    )

    val signsRow = OlOnalRow(
        titleRes = R.string.row_6_title,
        keys = listOf(
            OlOnalKey("ঁ", 0x1E5EE),
            OlOnalKey("়", 0x1E5EF),
            OlOnalKey("ঃ", 0x1E5F0),
            OlOnalKey("।", 0x0964),
            OlOnalKey(",", 0x002C),
            OlOnalKey(".", 0x002E)
        )
    )

    val allCharacterRows: List<OlOnalRow> = listOf(
        digitsRow,
        row1,
        row2,
        row3,
        row4,
        row5,
        signsRow
    )

    /**
     * Converts any string into a list of (displayChar, formatted U+XXXX code point) pairs,
     * properly decoding UTF-16 surrogate pairs for Ol Onal (U+1E5D0..U+1E5FF).
     */
    fun inspectCodePoints(text: String): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        var index = 0
        while (index < text.length) {
            val cp = text.codePointAt(index)
            val charStr = String(Character.toChars(cp))
            val hex = "U+%04X".format(cp)
            result.add(charStr to hex)
            index += Character.charCount(cp)
        }
        return result
    }
}
