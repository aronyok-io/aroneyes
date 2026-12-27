package io.aronyok.aroneyes

import kotlin.math.roundToInt

enum class Paper(val width: Int,val height: Int) {
    Original(0,0), A4(595,842), A3(842,1191), A5(420,595), Letter(612,792), Legal(612,1008)
}
data class Placement(val w: Int,val h: Int,val x: Int,val y: Int,val imageW: Int,val imageH: Int)
data class PdfOptions(val paper: Paper=Paper.Original,val landscape: Boolean=false,
                      val margin: Int=0,val numbers: Boolean=false,val quality: Int=96) {
    fun layout(width: Int,height: Int): Placement {
        val gap=if (numbers) 24 else 0
        val w=if (paper==Paper.Original) width+2*margin else if (landscape) paper.height else paper.width
        val h=if (paper==Paper.Original) height+2*margin+gap else if (landscape) paper.width else paper.height
        val scale=minOf((w-2*margin).toDouble()/width,(h-2*margin-gap).toDouble()/height)
        val iw=(width*scale).roundToInt().coerceAtLeast(1)
        val ih=(height*scale).roundToInt().coerceAtLeast(1)
        return Placement(w,h,(w-iw)/2,(h-ih+gap)/2,iw,ih)
    }
}
