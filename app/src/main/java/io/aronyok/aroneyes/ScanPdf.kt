package io.aronyok.aroneyes

import java.io.OutputStream

// One image per page. Indirect lengths let the encoder stream straight to disk.
internal class ScanPdf(private val out: OutputStream, private val count: Int, private val readings: List<Reading> = emptyList(), private val options: PdfOptions = PdfOptions()) {
    private val offsets = mutableListOf<Long>()
    private var position = 0L
    private var written = 0
    private val sink = object : OutputStream() {
        override fun write(b: Int) { out.write(b); position++ }
        override fun write(b: ByteArray, off: Int, len: Int) {
            out.write(b,off,len)
            position += len
        }
    }
    private fun text(value: String) = sink.write(value.toByteArray(Charsets.ISO_8859_1))
    private fun start() {
        offsets.add(position)
        text("${offsets.size} 0 obj\n")
    }
    init {
        require(count > 0 && (readings.isEmpty() || readings.size==count))
        text("%PDF-1.4\n%âãÏÓ\n")
        start()
        text("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        start()
        text("<< /Type /Pages /Count $count /Kids [")
        repeat(count) { text(" ${3+4*it} 0 R") }
        text(" ] >>\nendobj\n")
    }

    fun page(w: Int,h: Int, encode: (OutputStream)->Unit) {
        require(written < count && allowed(w,h))
        val id = 3+4*written
        val fit=options.layout(w,h)
        start()
        text("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${fit.w} ${fit.h}] " +
            "/Resources << /Font << /F << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> >> /XObject << /Photo ${id+2} 0 R >> >> /Contents ${id+1} 0 R >>\nendobj\n")
        val commands = with(fit) {
            val number=if (options.numbers) "BT /F 10 Tf ${fit.w/2} 9 Td (${written+1}) Tj ET\n" else ""
            "q\n1 0 0 1 $x $y cm\nq\n$imageW 0 0 $imageH 0 0 cm\n/Photo Do\nQ\n" +
                searchLayer(readings.getOrNull(written)?.words.orEmpty(),imageW,imageH)+"Q\n"+number
        }
        start()
        text("<< /Length ${commands.length} >>\nstream\n${commands}endstream\nendobj\n")
        start()
        text("<< /Type /XObject /Subtype /Image /Width $w /Height $h /ColorSpace /DeviceRGB " +
            "/BitsPerComponent 8 /Filter /DCTDecode /Length ${id+3} 0 R >>\nstream\n")
        val begin = position
        encode(sink)
        val length = position-begin
        check(length > 0)
        text("\nendstream\nendobj\n")
        start()
        text("$length\nendobj\n")
        written++
    }

    fun finish() {
        check(written == count && position < 10_000_000_000L)
        val xref = position
        val size = offsets.size+1
        text("xref\n0 $size\n0000000000 65535 f \n")
        offsets.forEach { text(it.toString().padStart(10,'0')+" 00000 n \n") }
        text("trailer\n<< /Size $size /Root 1 0 R >>\nstartxref\n$xref\n%%EOF\n")
        out.flush()
    }
}
