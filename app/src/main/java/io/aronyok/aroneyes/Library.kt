package io.aronyok.aroneyes

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.text.Normalizer
import java.util.UUID

@Entity
data class Document(
    @PrimaryKey val id: String,
    val title: String,
    val count: Int,
    val modified: Long,
    val folder: String = "",
    val favourite: Boolean = false,
    val trashed: Boolean = false
)

@Entity
data class Folder(@PrimaryKey val id: String, val name: String,
    @ColumnInfo(index=true) val folded: String)

@Entity(primaryKeys=["document","page"])
data class IndexedPage(val document: String,val page: String,val content: String)

fun folded(text: String): String = Normalizer.normalize(text.trim(),Normalizer.Form.NFKC)
    .lowercase().replace(Regex("\\s+")," ")

fun Document.matches(query: String,folderName: String,ocrHits: Set<String>): Boolean {
    val term=folded(query)
    return term.isEmpty() || folded(title).contains(term) ||
        folded(folderName).contains(term) || id in ocrHits
}

fun validKey(key: String) = key=="scan" || (key.length==36 &&
    runCatching { UUID.fromString(key).toString()==key }.getOrDefault(false))

@Dao
interface LibraryDao {
    @Query("SELECT * FROM Document WHERE count>0 ORDER BY modified DESC")
    fun documents(): Flow<List<Document>>
    @Query("SELECT * FROM Folder ORDER BY folded")
    fun folders(): Flow<List<Folder>>
    @Query("SELECT DISTINCT document FROM IndexedPage WHERE instr(content,:term)>0")
    fun hits(term: String): Flow<List<String>>
    @Query("SELECT * FROM Document WHERE id=:id")
    suspend fun get(id: String): Document?
    @Insert(onConflict=OnConflictStrategy.IGNORE)
    suspend fun register(doc: Document)
    @Query("UPDATE Document SET count=:count, modified=:modified WHERE id=:id")
    suspend fun touch(id: String,count: Int,modified: Long)
    @Query("UPDATE Document SET title=:title WHERE id=:id")
    suspend fun rename(id: String,title: String)
    @Query("UPDATE Document SET favourite=NOT favourite WHERE id=:id")
    suspend fun star(id: String)
    @Query("UPDATE Document SET trashed=:value WHERE id=:id")
    suspend fun trash(id: String,value: Boolean)
    @Query("UPDATE Document SET folder=:folder WHERE id=:id")
    suspend fun move(id: String,folder: String)
    @Insert suspend fun insert(folder: Folder)
    @Update suspend fun update(folder: Folder)
    @Query("UPDATE Document SET folder='' WHERE folder=:id")
    suspend fun unfile(id: String)
    @Query("DELETE FROM Folder WHERE id=:id")
    suspend fun forgetFolder(id: String)
    @Transaction suspend fun removeFolder(id: String) {
        unfile(id)
        forgetFolder(id)
    }
    @Query("DELETE FROM IndexedPage WHERE document=:id AND page=:page")
    suspend fun invalidate(id: String,page: String)
    @Insert(onConflict=OnConflictStrategy.REPLACE)
    suspend fun index(rows: List<IndexedPage>)
    @Query("DELETE FROM IndexedPage WHERE document=:id")
    suspend fun clearIndex(id: String)
    @Query("DELETE FROM Document WHERE id=:id")
    suspend fun forget(id: String)
    @Transaction suspend fun purge(id: String) {
        clearIndex(id)
        forget(id)
    }
}

@Database(entities=[Document::class,Folder::class,IndexedPage::class],version=1)
abstract class Library: RoomDatabase() {
    abstract fun dao(): LibraryDao
    companion object {
        @Volatile private var instance: Library?=null
        fun open(context: Context): Library = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext,Library::class.java,"library.db")
                .build().also { instance=it }
        }
    }
}
