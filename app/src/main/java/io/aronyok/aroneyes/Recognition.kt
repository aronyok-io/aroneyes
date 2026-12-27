package io.aronyok.aroneyes

import android.content.Context
import com.googlecode.tesseract.android.TessBaseAPI
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File

suspend fun recognize(context: Context,draft: Draft,pages: List<Page>,language: String): List<Reading> {
    require(supported.any { it.ocr==language })
    val root = File(context.noBackupFilesDir,"ocr-4.1")
    val path = "tessdata/$language.traineddata"
    val data = File(root,path)
    if (!data.exists()) {
        data.parentFile!!.mkdirs()
        val temp = File(root,"model.tmp")
        context.assets.open(path).use { input -> temp.outputStream().use { input.copyTo(it) } }
        check(temp.renameTo(data))
    }
    val engine = TessBaseAPI()
    try {
        check(engine.init(root.absolutePath+"/",language))
        val results = ArrayList<Reading>()
        for (page in pages) {
            currentCoroutineContext().ensureActive()
            val original = Imaging.decode(draft.source(page.id),false,true)
            val corrected = try { Imaging.render(original,page) } finally { original.recycle() }
            try {
                engine.setImage(corrected)
                val text=engine.getUTF8Text().orEmpty().trim()
                val words=mutableListOf<Word>()
                val level=TessBaseAPI.PageIteratorLevel.RIL_WORD
                if (text.isNotEmpty()) engine.resultIterator?.let { cursor ->
                    try {
                        cursor.begin()
                        do {
                            val value=cursor.getUTF8Text(level).orEmpty()
                            if (value.isNotBlank()) {
                                val box=cursor.getBoundingRect(level)
                                words.add(Word(value,box.left.toFloat()/corrected.width,
                                    box.top.toFloat()/corrected.height,box.width().toFloat()/corrected.width,
                                    box.height().toFloat()/corrected.height))
                            }
                        } while (cursor.next(level))
                    } finally { cursor.delete() }
                }
                results.add(Reading(text,words))
                engine.clear()
            } finally { corrected.recycle() }
        }
        return results
    } finally { engine.recycle() }
}
