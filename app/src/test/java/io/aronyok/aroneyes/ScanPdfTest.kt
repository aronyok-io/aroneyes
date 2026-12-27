package io.aronyok.aroneyes

import java.io.ByteArrayOutputStream
import org.junit.Assert.*
import org.junit.Test

class ScanPdfTest {
    @Test fun cameraSizedPageAndSecondPageHaveCorrectOffsets() {
        val bytes = ByteArrayOutputStream()
        val pdf = ScanPdf(bytes,2)
        listOf(4032 to 3024,600 to 800).forEach { (w,h) ->
            val jpeg = requireNotNull(javaClass.getResourceAsStream("/$w.jpg")).use { it.readBytes() }
            pdf.page(w,h) { it.write(jpeg) }
        }
        pdf.finish()
        val text = bytes.toString("ISO-8859-1")
        assertTrue(text.startsWith("%PDF-1.4"))
        assertTrue(text.endsWith("%%EOF\n"))
        val offset = text.substringAfterLast("startxref\n").substringBefore('\n').toInt()
        val rows = text.substring(offset).lines()
        assertEquals("xref",rows[0])
        assertEquals("0 11",rows[1])
        for (id in 1..10) {
            val pos = rows[id+2].take(10).toInt()
            assertTrue(text.startsWith("$id 0 obj\n",pos))
        }
    }
    @Test fun rejectsMissingPage() {
        assertThrows(IllegalStateException::class.java) { ScanPdf(ByteArrayOutputStream(),1).finish() }
    }
    @Test fun rejectsEmptyEncoderOutput() {
        assertThrows(IllegalStateException::class.java) { ScanPdf(ByteArrayOutputStream(),1).page(10,10) {} }
    }
}
