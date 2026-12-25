package com.example

import com.example.ime.OlOnalLayout
import org.junit.Assert.assertEquals
import org.junit.Test

class OlOnalLayoutTest {

    @Test
    fun `digits row maps Bengali numerals to exact Ol Onal Unicode characters`() {
        val expected = listOf(
            "১" to "𞗲", "২" to "𞗳", "৩" to "𞗴", "৪" to "𞗵", "৫" to "𞗶",
            "৬" to "𞗷", "৭" to "𞗸", "৮" to "𞗹", "৯" to "𞗺", "০" to "𞗱"
        )
        val actual = OlOnalLayout.digitsRow.keys.map { it.label to it.output }
        assertEquals(expected, actual)
    }

    @Test
    fun `letter rows map Bengali labels to exact Ol Onal Unicode characters`() {
        assertEquals(
            listOf("অ" to "𞗐", "ম" to "𞗑", "ঙ" to "𞗒", "ড়" to "𞗓", "ও" to "𞗔", "য" to "𞗕"),
            OlOnalLayout.row1.keys.map { it.label to it.output }
        )
        assertEquals(
            listOf("আ" to "𞗖", "দ'" to "𞗗", "ব" to "𞗘", "হ" to "𞗙", "ল" to "𞗚", "ওয়" to "𞗛"),
            OlOnalLayout.row2.keys.map { it.label to it.output }
        )
        assertEquals(
            listOf("ই" to "𞗜", "ত" to "𞗝", "প" to "𞗞", "ট" to "𞗟", "দ" to "𞗠", "ন" to "𞗡"),
            OlOnalLayout.row3.keys.map { it.label to it.output }
        )
        assertEquals(
            listOf("উ" to "𞗢", "ক" to "𞗣", "ড" to "𞗤", "জ" to "𞗥", "ঞ" to "𞗦", "র" to "𞗧"),
            OlOnalLayout.row4.keys.map { it.label to it.output }
        )
        assertEquals(
            listOf("এ" to "𞗨", "স" to "𞗩", "হ" to "𞗪", "চ" to "𞗫", "ণ" to "𞗬", "গ" to "𞗭"),
            OlOnalLayout.row5.keys.map { it.label to it.output }
        )
    }

    @Test
    fun `signs row maps diacritics and punctuation correctly`() {
        val expected = listOf(
            "ঁ" to "𞗮", "়" to "𞗯", "ঃ" to "𞗰",
            "।" to "।", "," to ",", "." to "."
        )
        val actual = OlOnalLayout.signsRow.keys.map { it.label to it.output }
        assertEquals(expected, actual)
    }

    @Test
    fun `inspectCodePoints decodes Ol Onal surrogate pairs cleanly`() {
        val inspected = OlOnalLayout.inspectCodePoints("𞗐𞗲।")
        assertEquals(
            listOf(
                "𞗐" to "U+1E5D0",
                "𞗲" to "U+1E5F2",
                "।" to "U+0964"
            ),
            inspected
        )
    }
}
