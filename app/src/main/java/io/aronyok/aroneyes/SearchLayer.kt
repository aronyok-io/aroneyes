package io.aronyok.aroneyes

import kotlin.math.roundToInt

data class Word(val text: String,val x: Float,val y: Float,val width: Float,val height: Float)
data class Reading(val text: String,val words: List<Word>)

// Encode all OCR input as UTF-16BE hex. No user text is interpreted as PDF syntax.
internal fun searchLayer(words: List<Word>,width: Int,height: Int) = buildString {
    val digits = "0123456789ABCDEF"
    for (word in words) {
        if (word.text.isBlank()) continue
        val left=(width*word.x).roundToInt()
        val baseline=(height*(1f-word.y-word.height*.84f)).roundToInt()
        val w=(width*word.width*2).roundToInt().coerceAtLeast(1)
        val h=(height*word.height).roundToInt().coerceAtLeast(1)
        append("/Span << /ActualText <FEFF")
        word.text.forEach { c ->
            for (shift in 12 downTo 0 step 4) append(digits[(c.code shr shift) and 15])
        }
        append("> >> BDC\nBT /F 1 Tf 3 Tr $w 0 0 $h $left $baseline Tm (x) Tj ET\nEMC\n")
    }
}
