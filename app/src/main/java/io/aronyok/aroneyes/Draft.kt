package io.aronyok.aroneyes

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlinx.coroutines.*

class Draft(context: Context,val key: String="scan") {
    init { require(validKey(key)) }
    private val resolver = context.contentResolver
    private val root = File(context.noBackupFilesDir,key)
    fun erase() { check(!root.exists() || root.deleteRecursively()) }
    private val index = AtomicFile(File(root,"pages.json"))
    fun source(id: String): File = File(root,UUID.fromString(id).toString())
    fun next() = source(UUID.randomUUID().toString()).also { root.mkdirs() }

    fun load(clean: Boolean=true): List<Page> {
        val data = try { JSONArray(String(index.readFully())) }
            catch (_: java.io.FileNotFoundException) { JSONArray() }
        val pages = List(data.length()) { i ->
            val obj = data.getJSONObject(i)
            val points = obj.getJSONArray("points")
            val paths=obj.optJSONArray("ink") ?: JSONArray()
            val ink=List(paths.length()) { iPath ->
                val path=paths.getJSONArray(iPath)
                List(path.length()/2) { j -> Corner(path.getDouble(j*2).toFloat(),path.getDouble(j*2+1).toFloat()) }
            }
            Page(obj.getString("id"),List(4) {
                Corner(points.getDouble(it*2).toFloat(),points.getDouble(it*2+1).toFloat())
            },Look.valueOf(obj.getString("look")),obj.optInt("turns").coerceIn(0,3),
                obj.optInt("brightness").coerceIn(-100,100),obj.optInt("contrast").coerceIn(-100,100),
                obj.optInt("saturation").coerceIn(-100,100),ink).also {
                require(it.corners.valid() && source(it.id).isFile)
            }
        }
        if (clean) root.listFiles()?.filter { file ->
            file.name.length == 36 && pages.none { it.id == file.name }
        }?.forEach { it.delete() }
        return pages
    }

    fun save(pages: List<Page>) {
        val data = JSONArray()
        pages.forEach { p ->
            val points = JSONArray()
            p.corners.forEach { points.put(it.x.toDouble()).put(it.y.toDouble()) }
            val paths=JSONArray()
            p.ink.forEach { stroke ->
                val path=JSONArray()
                stroke.forEach { path.put(it.x.toDouble()).put(it.y.toDouble()) }
                paths.put(path)
            }
            data.put(JSONObject().put("ink",paths).put("id",p.id).put("points",points).put("look",p.look.name)
                .put("turns",p.turns).put("brightness",p.brightness)
                .put("contrast",p.contrast).put("saturation",p.saturation))
        }
        val out = index.startWrite()
        try {
            out.write(data.toString().toByteArray())
            index.finishWrite(out)
        } catch (e: Exception) { index.failWrite(out); throw e }
    }

    suspend fun import(uri: Uri,file: File) {
        require(uri.scheme=="content")
        requireNotNull(resolver.openInputStream(uri)).use { input ->
            file.outputStream().use { output ->
                val buf = ByteArray(65536)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val n = input.read(buf)
                    if (n<0) break
                    require(output.channel.position()+n <= 64L*1024*1024)
                    output.write(buf,0,n)
                }
            }
        }
    }

    private fun corrected(page: Page, compact: Boolean): Bitmap {
        val input = Imaging.decode(source(page.id),false,compact)
        return try { Imaging.render(input,page) } finally { input.recycle() }
    }

    suspend fun exportJpeg(uri: Uri,page: Page) {
        require(uri.scheme=="content")
        requireNotNull(resolver.openOutputStream(uri,"w")).use { write(it,listOf(page),false) }
    }

    suspend fun saveImage(uri: Uri,page: Page,png: Boolean) {
        require(uri.scheme=="content")
        val bitmap = corrected(page,false)
        try {
            val format = when {
                png -> Bitmap.CompressFormat.PNG
                android.os.Build.VERSION.SDK_INT>=30 -> Bitmap.CompressFormat.WEBP_LOSSLESS
                else -> Bitmap.CompressFormat.WEBP
            }
            requireNotNull(resolver.openOutputStream(uri,"w")).use {
                check(bitmap.compress(format,100,it))
            }
        } finally { bitmap.recycle() }
    }

    private val staged = File(root,"prepared.pdf")

    fun discardPdf() { staged.delete() }

    suspend fun preparePdf(pages: List<Page>,compact: Boolean,readings: List<Reading> = emptyList(),options: PdfOptions=PdfOptions()) {
        discardPdf()
        try {
            staged.outputStream().buffered().use { write(it,pages,true,compact,readings,options) }
            check(staged.length()>0)
            val fd = android.os.ParcelFileDescriptor.open(staged,android.os.ParcelFileDescriptor.MODE_READ_ONLY)
            fd.use {
                android.graphics.pdf.PdfRenderer(it).use { pdf ->
                    check(pdf.pageCount==pages.size)
                    repeat(pdf.pageCount) { n ->
                        pdf.openPage(n).use { page -> check(page.width>0 && page.height>0) }
                    }
                }
            }
        } catch (failure: Throwable) {
            discardPdf()
            throw failure
        }
    }

    fun copyPdf(uri: Uri) {
        require(uri.scheme=="content")
        val expected = staged.length()
        check(expected>0)
        staged.inputStream().use { input ->
            requireNotNull(resolver.openOutputStream(uri,"w")).use { output ->
                check(input.copyTo(output,65536)==expected)
                output.flush()
            }
        }
        // Some providers expose only a pipe or delay reads until a sync completes.
        val size = runCatching {
            resolver.openFileDescriptor(uri,"r")?.use { it.statSize }
        }.getOrNull()
        if (size!=null && size>=0) check(size==expected)
    }

    internal suspend fun write(out: java.io.OutputStream,pages: List<Page>,pdf: Boolean,compact: Boolean=false,readings: List<Reading> = emptyList(),options: PdfOptions=PdfOptions()) {
        val writer = if (pdf) ScanPdf(out,pages.size,readings,options) else null
        pages.forEachIndexed { i,page ->
            currentCoroutineContext().ensureActive()
            val image = try { corrected(page,compact) }
                catch (e: PageTooLarge) { throw e }
                catch (e: Exception) { throw UnreadablePage(i+1,e) }
            try {
                if (writer==null) check(image.compress(Bitmap.CompressFormat.JPEG,96,out))
                else writer.page(image.width,image.height) { stream ->
                    check(image.compress(Bitmap.CompressFormat.JPEG,options.quality,stream))
                }
            } finally { image.recycle() }
        }
        currentCoroutineContext().ensureActive()
        writer?.finish()
    }
}

class PageTooLarge: Exception()
class UnreadablePage(val number: Int,cause: Throwable): Exception(cause)
