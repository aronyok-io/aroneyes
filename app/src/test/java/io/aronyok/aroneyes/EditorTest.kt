package io.aronyok.aroneyes

import org.junit.Assert.*
import org.junit.Test

class EditorTest {
    private val sheet = full.map { Corner(.1f+it.x*.8f,.1f+it.y*.8f) }
    private val page = Page("a",full,Look.Original)
    @Test fun rotateFourTimes() {
        assertEquals(300 to 500,page.rotated().target(500,300))
        assertEquals(full[1],page.rotated().destination()[0])
        assertEquals(page,page.rotated().rotated().rotated().rotated())
    }
    @Test fun movePreservesEdits() {
        val pages = listOf(page,page.copy(id="b",look=Look.Board),page.copy(id="c"))
        assertEquals(listOf("b","c","a"),pages.moved(0,2).map { it.id })
        assertEquals(pages,pages.moved(0,2).moved(2,0))
    }
    @Test fun requiresSustainedSharpEdges() {
        val gate=SteadyPage()
        for (i in 0..5) assertFalse(gate.accept(sheet,true,i*200L))
        assertTrue(gate.accept(sheet,true,1200))
        assertFalse(gate.accept(sheet,false,1400))
        assertFalse(gate.accept(sheet,true,1600))
        assertFalse(gate.accept(full,true,1800))
    }
    @Test fun movementAndMissingFramesResetTimer() {
        val gate=SteadyPage()
        repeat(6) { gate.accept(sheet,true,it*200L) }
        assertFalse(gate.accept(sheet.map { it.copy(x=it.x+.04f) },true,1200))
        assertFalse(gate.accept(sheet,true,2500))
    }
    @Test fun pdfTextIsHexEscapedAndInvisible() {
        val layer=searchLayer(listOf(Word("A) ET বাংলা",.1f,.1f,.5f,.2f)),600,800)
        assertTrue(layer.contains("FEFF00410029"))
        assertTrue(layer.contains("3 Tr"))
        assertFalse(layer.contains("A) ET"))
    }
    @Test fun a4LayoutCentersWithoutCropping() {
        val fit=PdfOptions(Paper.A4,true,18,true).layout(4000,3000)
        assertEquals(842,fit.w)
        assertEquals(595,fit.h)
        assertTrue(fit.x>=18 && fit.y>=42)
        assertTrue(fit.imageH+fit.y<=fit.h-18)
        assertEquals(4f/3,fit.imageW.toFloat()/fit.imageH,.002f)
    }
    @Test fun originalLayoutPreservesEveryPixel() {
        assertEquals(Placement(4032,3024,0,0,4032,3024),PdfOptions().layout(4032,3024))
    }
}
