package io.aronyok.aroneyes

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.util.UUID
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class ScanModel(app: Application, private val state: androidx.lifecycle.SavedStateHandle): AndroidViewModel(app) {
    private val dao = Library.open(app).dao()
    val documents=dao.documents()
    val folders=dao.folders()
    fun search(term: String) = dao.hits(folded(term))
    private var draft = Draft(app,state.get<String>("active") ?: "scan")
    var currentId by mutableStateOf(draft.key)
        private set
    var browsing by mutableStateOf(state.get<Boolean>("browsing") ?: true)
        private set
    private var pendingFolder=""
    private fun browse(value: Boolean) {
        browsing=value
        state["browsing"]=value
    }
    fun library() {
        if (busy) return
        preview=null
        clearText()
        browse(true)
    }
    private fun title()="Scan "+LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm:ss"))
    private fun activate(next: Draft,content: List<Page>,bitmap: Bitmap?) {
        draft=next
        currentId=next.key
        state["active"]=currentId
        pages=content
        preview=bitmap
        selected=0
        clearText()
        browse(false)
    }
    fun start(folder: String="") {
        if (busy) return
        pendingFolder=folder
        activate(Draft(getApplication(),UUID.randomUUID().toString()),emptyList(),null)
        state["folder"]=folder
    }
    fun open(doc: Document) = runTask("Cannot open this scan. The saved files were left in place.") {
        val next=Draft(getApplication(),doc.id)
        val (content,image)=withContext(Dispatchers.IO) {
            check(dao.get(doc.id)?.trashed==false)
            val content=next.load()
            content to Imaging.decode(next.source(content.first().id),true)
        }
        activate(next,content,image)
    }
    private suspend fun persist(content: List<Page>) {
        val id=draft.key
        val now=System.currentTimeMillis()
        if (pages.isEmpty()) dao.register(Document(id,title(),0,now,folder=pendingFolder))
        val previous=pages.associateBy { it.id }
        val replacement=content.associateBy { it.id }
        for ((key,page) in previous) if (replacement[key]!=page) dao.invalidate(id,key)
        draft.save(content)
        // The atomic page file is authoritative. Once committed, never remove its
        // source images because a metadata refresh was interrupted.
        withContext(NonCancellable) {
            try { dao.touch(id,content.size,System.currentTimeMillis()) }
            catch (_: Exception) { message="Saved locally. Restart to refresh the library." }
        }
    }
    private fun change(action: suspend ()->Unit) {
        viewModelScope.launch {
            try { action() }
            catch (_: Exception) { message="Library change failed. Check available storage." }
        }
    }
    fun rename(doc: Document,name: String) = change { dao.rename(doc.id,name.trim().take(100)) }
    fun toggle(doc: Document) = change { dao.star(doc.id) }
    fun fileIn(doc: Document,folder: String) = change { dao.move(doc.id,folder) }
    fun setTrash(doc: Document,value: Boolean) = change {
        dao.trash(doc.id,value)
        if (value && doc.id==currentId) library()
    }
    fun permanent(doc: Document) = runTask("Could not permanently delete this scan.") {
        check(dao.get(doc.id)?.trashed==true)
        withContext(Dispatchers.IO) { Draft(getApplication(),doc.id).erase() }
        dao.purge(doc.id)
        if (doc.id==currentId) {
            startEmpty()
            browse(true)
        }
    }
    private fun startEmpty() {
        activate(Draft(getApplication(),UUID.randomUUID().toString()),emptyList(),null)
        pendingFolder=""
    }
    fun folder(existing: Folder?,name: String)=change {
        val label=name.trim().take(60)
        val key=folded(label)
        if (dao.folders().first().any { it.folded==key && it.id!=existing?.id }) {
            message="A folder with that name already exists."
        } else if (existing==null) dao.insert(Folder(UUID.randomUUID().toString(),label,key))
        else dao.update(existing.copy(name=label,folded=key))
    }
    fun removeFolder(folder: Folder)=change { dao.removeFolder(folder.id) }
    var pages by mutableStateOf(emptyList<Page>())
        private set
    var selected by mutableIntStateOf(0)
        private set
    var preview by mutableStateOf<Bitmap?>(null)
        private set
    var message by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set
    var ready by mutableStateOf(false)
        private set
    var editing by mutableStateOf(false)
        private set
    private var active: Job? = null
    var cancellable by mutableStateOf(false)
        private set

    private fun runTask(error: String, cancel: Boolean=false, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        cancellable = cancel
        active = viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { message = "Operation cancelled. Your draft is unchanged."; throw e }
            catch (e: UnreadablePage) { message = "Page could not be processed. Try scanning it again." }
            catch (_: PageTooLarge) { message = "Photo exceeds the memory limit. Try Compact PDF." }
            catch (_: OutOfMemoryError) { message = "Insufficient memory. Try Compact PDF or a smaller photo." }
            catch (_: Exception) { message = error }
            finally { editing = false; busy = false; cancellable = false }
        }
    }
    fun cancel() { if (cancellable) active?.cancel() }

    init {
        runTask("Could not recover the scan. Local files were left untouched.") {
            if (state.get<Boolean>("picker") != true) withContext(Dispatchers.IO) { draft.discardPdf() }
            pendingFolder=state.get<String>("folder") ?: ""
            withContext(Dispatchers.IO) {
                val base=getApplication<Application>().noBackupFilesDir
                for (dir in base.listFiles().orEmpty()) {
                    if (!dir.isDirectory || !validKey(dir.name)) continue
                    if (dir.name!=draft.key) Draft(getApplication(),dir.name).discardPdf()
                    val index=File(dir,"pages.json")
                    val old=dao.get(dir.name)
                    if (old!=null && old.modified>=index.lastModified() && old.count>0 && index.exists()) continue
                    val saved=try { Draft(getApplication(),dir.name).load(false) } catch (_: Exception) { continue }
                    if (saved.isNotEmpty()) {
                        val date=index.lastModified()
                        dao.register(Document(dir.name,if (dir.name=="scan") "Previous scan" else "Recovered scan",saved.size,date))
                        if (old!=null) dao.touch(dir.name,saved.size,date)
                    } else if (old!=null) dao.purge(dir.name)
                }
            }
            ready = true
            if (!browsing) {
                pages = withContext(Dispatchers.IO) { draft.load() }
                if (pages.isNotEmpty()) show(pages.lastIndex)
            }
        }
    }

    private suspend fun show(index: Int) {
        val page = pages[index]
        val image = withContext(Dispatchers.IO) { Imaging.decode(draft.source(page.id),true) }
        selected = index
        preview = image
    }
    fun select(index: Int) = runTask("Cannot open this page.") { show(index) }
    fun captureFile() = draft.next()
    fun add(file: File, uri: Uri? = null) =
        runTask("Cannot read image. Use a still JPEG, PNG or WebP up to 64 MiB and 64 MP.") {
            val (image,page) = withContext(Dispatchers.IO) {
                try {
                    if (uri!=null) draft.import(uri,file)
                    val image = Imaging.decode(file,true)
                    val corners = try { Imaging.detect(image) } catch (_: Exception) { full }
                    val page = Page(file.name,corners,Look.Original)
                    persist(pages+page)
                    image to page
                } catch (e: Throwable) { file.delete(); throw e }
            }
            pages = pages+page
            selected = pages.lastIndex
            preview = image
            if (page.corners==full) message = "Full image selected. Drag corners to crop."
        }

    fun update(page: Page) = runTask("Could not save changes.") {
        editing = true
        require(page.corners.valid() && pages[selected].id==page.id)
        val updated = pages.toMutableList().apply { set(selected,page) }
        withContext(Dispatchers.IO) { persist(updated) }
        pages = updated
    }

    fun remove(all: Boolean) = runTask("Could not update draft.") {
        if (all || pages.size==1) {
            dao.trash(currentId,true)
            browse(true)
            return@runTask
        }
        val old = pages
        val kept = pages.filterIndexed { i,_ -> i!=selected }
        withContext(Dispatchers.IO) {
            persist(kept)
            (old-kept.toSet()).forEach { draft.source(it.id).delete() }
        }
        pages = kept
        preview = null
        selected = 0
        if (kept.isNotEmpty()) show(kept.lastIndex)
    }

    var requestDestination by mutableStateOf(false)
        private set

    fun prepare(compact: Boolean,searchable: Boolean=false,options: PdfOptions=PdfOptions(),single: Boolean=false) =
        runTask("Could not prepare PDF. Check free space on your phone and try Compact PDF.",true) {
            operation = "Preparing PDF…"
            val batch = if (searchable) readPages else if (single) listOf(pages[selected]) else pages
            val layer = if (searchable) readings else emptyList()
            clearText()
            withContext(Dispatchers.IO) { draft.preparePdf(batch,compact,layer,options) }
            state["picker"] = true
            requestDestination = true
        }

    fun pickerOpened() { requestDestination = false }

    fun destination(uri: Uri?) {
        viewModelScope.launch {
            // The activity may be recreated while the system picker is open.
            snapshotFlow { busy }.first { !it }
            if (state.get<Boolean>("picker")!=true) {
                message = "Please export again. Your draft is unchanged."
                return@launch
            }
            state["picker"] = false
            runTask("Could not write the PDF. Try Downloads and check free space. Delete any empty file.") {
                withContext(Dispatchers.IO) {
                    try { if (uri!=null) draft.copyPdf(uri) }
                    finally { draft.discardPdf() }
                }
                if (uri!=null) message = "PDF saved"
            }
        }
    }

    fun exportJpeg(uri: Uri) =
        runTask("Unable to save JPEG. Check storage and try Downloads.") {
            val page = pages[selected]
            withContext(Dispatchers.IO) { draft.exportJpeg(uri,page) }
            message = "JPEG saved"
        }

    fun move(delta: Int) = runTask("Could not reorder pages.") {
        val target = selected+delta
        val updated = pages.moved(selected,target)
        withContext(Dispatchers.IO) { persist(updated) }
        pages = updated
        selected = target
    }

    fun duplicate() = runTask("Could not duplicate this page. Check free space.") {
        val current = pages[selected]
        val file = draft.next()
        val copy = current.copy(id=file.name)
        val updated = pages.toMutableList().apply { add(selected+1,copy) }
        withContext(Dispatchers.IO) {
            try {
                draft.source(current.id).copyTo(file)
                persist(updated)
            } catch (e: Exception) { file.delete(); throw e }
        }
        pages = updated
        selected++
    }

    fun importImages(uris: List<Uri>) = runTask("Import stopped. Previously added pages were kept.") {
        for (uri in uris) {
            val file = draft.next()
            val (page,image) = withContext(Dispatchers.IO) {
                try {
                    draft.import(uri,file)
                    val image = Imaging.decode(file,true)
                    val page = Page(file.name,runCatching { Imaging.detect(image) }.getOrDefault(full),Look.Original)
                    persist(pages+page)
                    page to image
                } catch (e: Throwable) { file.delete(); throw e }
            }
            pages = pages+page
            selected = pages.lastIndex
            preview = image
        }
    }

    var recognized by mutableStateOf<String?>(null)
    private var readings = emptyList<Reading>()
    private var readPages = emptyList<Page>()
    val searchable get() = readings.any { it.words.isNotEmpty() }
    fun clearText() {
        recognized=null
        readings=emptyList()
        readPages=emptyList()
    }
    var operation by mutableStateOf("")
    fun read(language: String,all: Boolean) {
        operation = "Reading text offline…"
        runTask("Could not read text. Try a clearer crop or another language.",true) {
            val batch = if (all) pages else listOf(pages[selected])
            val result = withContext(Dispatchers.IO) {
                try { recognize(getApplication(),draft,batch,language) }
                catch (e: LinkageError) { throw IllegalStateException(e) }
            }
            val text=result.joinToString("\n\n") { it.text }.trim()
            withContext(Dispatchers.IO) {
                dao.index(batch.zip(result) { p,r -> IndexedPage(draft.key,p.id,folded(r.text)) })
            }
            if (text.isBlank()) message = "No text found. Check the language and rotation."
            else {
                readPages=batch
                readings=result
                recognized=text
            }
        }
    }
    fun saveText(uri: Uri) = runTask("Could not save text.") {
        val content = requireNotNull(recognized)
        withContext(Dispatchers.IO) {
            require(uri.scheme=="content")
            requireNotNull(getApplication<Application>().contentResolver.openOutputStream(uri,"w"))
                .bufferedWriter().use { it.write(content) }
        }
        message = "Text saved"
    }

    fun saveImage(uri: Uri,png: Boolean) = runTask("Could not save image. Check available space.") {
        val page = pages[selected]
        withContext(Dispatchers.IO) { draft.saveImage(uri,page,png) }
        message = "Image saved"
    }
}
