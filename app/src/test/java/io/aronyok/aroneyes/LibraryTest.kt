package io.aronyok.aroneyes

import org.junit.Test
import org.junit.Assert.*
import java.util.UUID

class LibraryTest {
    val doc=Document("scan","Quarterly Budget",3,100)
    @Test fun titleAndFolderSearch() {
        assertTrue(doc.matches("  QUARTERLY  bud ","",emptySet()))
        assertTrue(doc.matches("invoices","Family Invoices",emptySet()))
        assertFalse(doc.matches("missing","",emptySet()))
    }
    @Test fun unicodeAndLiteralSearch() {
        assertEquals("café",folded("CAFÉ"))
        assertEquals(folded("Cafe\u0301"),folded("CAFÉ"))
        assertTrue(doc.matches("বাংলা","বাংলা নোট",emptySet()))
        assertFalse(doc.matches("%","",emptySet()))
    }
    @Test fun ocrResultsAreScoped() {
        assertTrue(doc.matches("invoice","",setOf("scan")))
        assertFalse(doc.matches("invoice","",setOf("other")))
    }
    @Test fun restrictStorageKeys() {
        assertTrue(validKey("scan"))
        assertTrue(validKey(UUID.randomUUID().toString()))
        listOf("",".","..","../scan","ocr-4.1","/storage/emulated/0","scan/../../").forEach {
            assertFalse(validKey(it))
        }
    }
}
