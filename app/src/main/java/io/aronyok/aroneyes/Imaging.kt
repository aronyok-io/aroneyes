package io.aronyok.aroneyes

import android.graphics.*
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import java.io.File
import kotlin.math.*

object Imaging {
    private val ready by lazy { OpenCVLoader.initLocal() }

    fun detect(bitmap: Bitmap): List<Corner> {
        if (!ready) return full
        val mat = Mat()
        val hierarchy = Mat()
        val contours = ArrayList<MatOfPoint>()
        try {
            Utils.bitmapToMat(bitmap,mat)
            Imgproc.cvtColor(mat,mat,Imgproc.COLOR_RGBA2GRAY)
            Imgproc.GaussianBlur(mat,mat,Size(5.0,5.0),0.0)
            Imgproc.Canny(mat,mat,45.0,140.0)
            Imgproc.findContours(mat,contours,hierarchy,Imgproc.RETR_LIST,Imgproc.CHAIN_APPROX_SIMPLE)
            val area = bitmap.width.toDouble()*bitmap.height
            for (outline in contours.filter { Imgproc.contourArea(it) in area*.12..area*.98 }
                .sortedByDescending { Imgproc.contourArea(it) }.take(12)) {
                val points = MatOfPoint2f(*outline.toArray())
                val approx = MatOfPoint2f()
                try {
                    Imgproc.approxPolyDP(points,approx,.02*Imgproc.arcLength(points,true),true)
                    if (approx.total()!=4L) continue
                    val corners = approx.toArray().map {
                        Corner(it.x.toFloat()/bitmap.width,it.y.toFloat()/bitmap.height)
                    }
                    val first = corners.indices.minBy { corners[it].x+corners[it].y }
                    for (direction in listOf(1,-1)) {
                        val ordered = List(4) { corners[(first+direction*it+4)%4] }
                        if (ordered.valid()) return ordered
                    }
                } finally { points.release(); approx.release() }
            }
            return full
        } finally {
            contours.forEach { it.release() }
            mat.release()
            hierarchy.release()
        }
    }

    fun decode(file: File, preview: Boolean, compact: Boolean=false, thumbnail: Boolean=false): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            val w = info.size.width
            val h = info.size.height
            require(allowed(w,h) && !info.isAnimated &&
                info.mimeType in setOf("image/jpeg","image/png","image/webp"))
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            if (preview) decoder.setTargetSampleSize(ceil(max(w,h)/(if (thumbnail) 224.0 else 1400.0)).toInt())
            else if (compact) decoder.setTargetSampleSize(ceil(max(w,h)/2048.0).toInt())
            else if (w.toLong()*h*8 > Runtime.getRuntime().maxMemory()*3/4) throw PageTooLarge()
        }

    fun toSource(page: Page,stroke: List<Corner>): List<Corner> {
        val src=page.destination().flatMap { listOf(it.x,it.y) }.toFloatArray()
        val dest=page.corners.flatMap { listOf(it.x,it.y) }.toFloatArray()
        val transform=Matrix()
        require(transform.setPolyToPoly(src,0,dest,0,4))
        val xy=stroke.flatMap { listOf(it.x,it.y) }.toFloatArray()
        transform.mapPoints(xy)
        return List(stroke.size) { Corner(xy[it*2],xy[it*2+1]) }
    }

    fun render(input: Bitmap, page: Page): Bitmap {
        val w = input.width
        val h = input.height
        val (width,height) = page.target(w,h)
        require(allowed(width,height))
        val matrix = Matrix()
        val src = page.corners.flatMap { listOf(it.x*w,it.y*h) }.toFloatArray()
        val dst = page.destination().flatMap { listOf(it.x*width,it.y*height) }.toFloatArray()
        require(matrix.setPolyToPoly(src,0,dst,0,4))
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        val color = ColorMatrix()
        val preset = page.look
        color.setSaturation(preset.saturation * (1f+page.saturation/100f))
        val contrast = 1f+page.contrast/100f
        val gain = preset.gain*contrast
        val offset = (preset.lift-128f)*contrast+128f+page.brightness*1.2f
        val tone = ColorMatrix().apply {
            setScale(gain,gain,gain,1f)
            for (i in listOf(4,9,14)) array[i] = offset
        }
        color.postConcat(tone)
        paint.colorFilter = ColorMatrixColorFilter(color)
        return androidx.core.graphics.createBitmap(width,height).also {
            val canvas=Canvas(it)
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(input,matrix,paint)
            val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color=0xFF064BC4.toInt()
                style=Paint.Style.STROKE
                strokeWidth=max(1f,min(width,height)*.005f)
                strokeCap=Paint.Cap.ROUND
                strokeJoin=Paint.Join.ROUND
            }
            page.ink.forEach { line ->
                val xy=line.flatMap { point -> listOf(point.x*w,point.y*h) }.toFloatArray()
                matrix.mapPoints(xy)
                val path=Path()
                for (j in line.indices) {
                    if (j==0) path.moveTo(xy[0],xy[1]) else path.lineTo(xy[2*j],xy[2*j+1])
                }
                canvas.drawPath(path,pen)
            }
        }
    }
}
