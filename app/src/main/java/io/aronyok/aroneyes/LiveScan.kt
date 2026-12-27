package io.aronyok.aroneyes

import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import kotlin.math.*

data class Outline(val points: List<Corner>,val aspect: Float,val sharp: Boolean,val time: Long)

class LiveScan(private val result: (Outline)->Unit): ImageAnalysis.Analyzer {
    private var last = 0L
    override fun analyze(frame: ImageProxy) {
        try {
            val now = SystemClock.elapsedRealtime()
            if (now-last<180) return
            last=now
            val raw=frame.toBitmap()
            val rotation=frame.imageInfo.rotationDegrees
            val image=if (rotation==0) raw else Bitmap.createBitmap(raw,0,0,raw.width,raw.height,
                Matrix().apply { postRotate(rotation.toFloat()) },false)
            try {
                val points=Imaging.detect(image)
                result(Outline(points,image.width.toFloat()/image.height,points!=full && sharp(image),now))
            } finally {
                if (raw!==image) raw.recycle()
                image.recycle()
            }
        } catch (_: Exception) {
            result(Outline(full,1f,false,SystemClock.elapsedRealtime()))
        } finally { frame.close() }
    }

    // Sample local green-channel second differences away from the frame boundary.
    private fun sharp(image: Bitmap): Boolean {
        var total=0L
        var count=0
        val row=IntArray(image.width)
        for (y in image.height/5 until image.height*4/5 step 5) {
            image.getPixels(row,0,row.size,0,y,row.size,1)
            for (x in max(1,row.size/5) until min(row.size-1,row.size*4/5) step 3) {
                val diff=((row[x-1] shr 8) and 255)+((row[x+1] shr 8) and 255)-2*((row[x] shr 8) and 255)
                total+=diff*diff
                count++
            }
        }
        return count>0 && total/count>45
    }
}
