package io.aronyok.aroneyes

import android.graphics.*
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ScanningTest {
    @Test fun detectsAndRectifiesPaper() {
        val source = Bitmap.createBitmap(800,600,Bitmap.Config.ARGB_8888)
        Canvas(source).apply {
            drawColor(Color.BLACK)
            drawRect(100f,100f,700f,500f,Paint().apply { color=Color.WHITE })
        }
        val corners = Imaging.detect(source)
        assertTrue(corners.valid())
        assertTrue(corners.first().distance(Corner(.125f,1f/6)) < .02f)
        val output = Imaging.render(source,Page("sample",corners,Look.Mono))
        assertTrue(output.width in 590..610 && output.height in 390..410)
        assertEquals(Color.WHITE,output.getPixel(300,200))
    }
    @Test fun malformedImageFailsClosed() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bad = File.createTempFile("invalid",".jpg",context.cacheDir)
        try {
            bad.writeText("invalid")
            assertTrue(runCatching { Imaging.decode(bad,true) }.isFailure)
        } finally { bad.delete() }
    }

    @Test fun exportsReadablePdfAndJpeg() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val draft = Draft(context)
        val file = draft.next()
        val pdf = File.createTempFile("pages",".pdf",context.cacheDir)
        try {
            val image = Bitmap.createBitmap(300,200,Bitmap.Config.ARGB_8888)
            image.eraseColor(Color.BLUE)
            file.outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG,100,it)) }
            val page = Page(file.name,full,Look.Original)
            val jpeg = java.io.ByteArrayOutputStream()
            kotlinx.coroutines.runBlocking {
                pdf.outputStream().use { draft.write(it,listOf(page,page.copy(look=Look.Mono)),true) }
                draft.write(jpeg,listOf(page),false)
            }
            val bytes = jpeg.toByteArray()
            assertEquals(300,BitmapFactory.decodeByteArray(bytes,0,bytes.size).width)
            val descriptor = android.os.ParcelFileDescriptor.open(pdf,android.os.ParcelFileDescriptor.MODE_READ_ONLY)
            android.graphics.pdf.PdfRenderer(descriptor).use { renderer ->
                assertEquals(2,renderer.pageCount)
                renderer.openPage(1).use { assertEquals(200,it.height) }
            }
        } finally { file.delete(); pdf.delete() }
    }
    @Test fun inkFollowsRotatedCrop() {
        val image=Bitmap.createBitmap(1000,800,Bitmap.Config.ARGB_8888)
        image.eraseColor(Color.WHITE)
        val crop=full.map { Corner(.1f+.8f*it.x,.1f+.8f*it.y) }
        val p=Page("sample",crop,Look.Original,1)
        val stroke=Imaging.toSource(p,listOf(Corner(.25f,.25f),Corner(.75f,.25f)))
        val result=Imaging.render(image,p.copy(ink=listOf(stroke)))
        assertEquals(0xFF064BC4.toInt(),result.getPixel(result.width/2,result.height/4))
    }

    @Test fun offlineEnglishRecognition() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val draft=Draft(context)
        val file=draft.next()
        try {
            val image=Bitmap.createBitmap(1200,600,Bitmap.Config.ARGB_8888)
            Canvas(image).apply {
                drawColor(Color.WHITE)
                drawText("DOCUMENT SCANNER",50f,300f,Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize=85f })
            }
            file.outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG,100,it)) }
            val result=kotlinx.coroutines.runBlocking {
                recognize(context,draft,listOf(Page(file.name,full,Look.Original)),"eng").single()
            }
            assertTrue(result.text.contains("DOCUMENT",ignoreCase=true))
            assertTrue(result.words.isNotEmpty())
        } finally { file.delete() }
    }
}
