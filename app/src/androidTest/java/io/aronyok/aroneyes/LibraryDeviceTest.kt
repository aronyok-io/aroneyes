package io.aronyok.aroneyes

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*

class LibraryDeviceTest {
    @Test fun organizeSearchAndRestore() = runBlocking {
        val app=InstrumentationRegistry.getInstrumentation().targetContext
        val db=Room.inMemoryDatabaseBuilder(app,Library::class.java).build()
        try {
            val dao=db.dao()
            dao.register(Document("scan","First",2,1))
            dao.register(Document("second","Other",1,2))
            dao.insert(Folder("folder","Receipts","receipts"))
            dao.move("scan","folder")
            dao.rename("scan","Taxi")
            dao.star("scan")
            dao.index(listOf(IndexedPage("scan","p1",folded("Fare 100%"))))
            assertEquals(listOf("scan"),dao.hits("100%").first())
            dao.removeFolder("folder")
            val scan=dao.get("scan")!!
            assertEquals("",scan.folder)
            assertTrue(scan.favourite)
            assertEquals("Taxi",scan.title)
            dao.trash("scan",true)
            assertTrue(dao.get("scan")!!.trashed)
            dao.trash("scan",false)
            assertFalse(dao.get("scan")!!.trashed)
            dao.invalidate("scan","p1")
            assertTrue(dao.hits("fare").first().isEmpty())
            dao.purge("scan")
            assertEquals("second",dao.documents().first().single().id)
        } finally { db.close() }
    }
}
