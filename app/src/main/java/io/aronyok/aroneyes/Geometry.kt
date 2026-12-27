package io.aronyok.aroneyes

import kotlin.math.*

data class Corner(val x: Float, val y: Float) {
    fun distance(b: Corner) = hypot(x - b.x, y - b.y)
}
val full = listOf(Corner(0f,0f), Corner(1f,0f), Corner(1f,1f), Corner(0f,1f))

fun List<Corner>.valid(): Boolean = size == 4 && indices.all { i ->
    val a = this[i]
    val b = this[(i+1)%4]
    val c = this[(i+2)%4]
    a.x in 0f..1f && a.y in 0f..1f &&
        (b.x-a.x)*(c.y-b.y)-(b.y-a.y)*(c.x-b.x) > .002f
}

fun List<Corner>.dimensions(w: Int, h: Int): Pair<Int,Int> {
    require(valid())
    val p = map { Corner(it.x*w, it.y*h) }
    fun side(i: Int) = p[i].distance(p[(i+1)%4])
    return max(side(0),side(2)).roundToInt().coerceAtLeast(1) to
        max(side(1),side(3)).roundToInt().coerceAtLeast(1)
}

fun allowed(w: Int,h: Int) = w in 1..16000 && h in 1..16000 && w.toLong()*h <= 64000000L

enum class Look(val label: String, val saturation: Float, val gain: Float, val lift: Float) {
    Original("Original",1f,1f,0f),
    Natural("Natural",.94f,1.08f,-4f),
    Vivid("Enhanced colour",1.35f,1.12f,-10f),
    Mono("Grayscale",0f,1f,0f),
    Ink("Black & white",0f,255f,-255f*155),
    Board("Whiteboard",1.35f,1.6f,-65f),
    Notes("Handwriting",1.14f,1.16f,-16f),
    Print("Printed text",0f,1.75f,-96f),
    Receipt("Receipt",0f,2.1f,-110f),
    LowLight("Low light",1.06f,1.18f,32f),
    Contrast("Contrast",1f,1.32f,-40f)
}

data class Page(val id: String, val corners: List<Corner>, val look: Look,
                val turns: Int=0, val brightness: Int=0, val contrast: Int=0, val saturation: Int=0,
                val ink: List<List<Corner>> = emptyList()) {
    fun target(w: Int,h: Int): Pair<Int,Int> {
        val (a,b) = corners.dimensions(w,h)
        return if (turns%2==0) a to b else b to a
    }
    fun destination() = List(4) { full[(it+turns)%4] }
    fun rotated() = copy(turns=(turns+1)%4)
}
fun List<Page>.moved(from: Int,to: Int) = toMutableList().apply { add(to,removeAt(from)) }

class SteadyPage {
    private var anchor = emptyList<Corner>()
    private var since = 0L
    private var last = 0L
    private var frames = 0

    fun accept(points: List<Corner>,sharp: Boolean,now: Long): Boolean {
        if (!sharp || points==full || !points.valid()) {
            anchor=emptyList()
            return false
        }
        if (anchor.isEmpty() || now-last>600 || points.indices.any { points[it].distance(anchor[it])>.018f }) {
            anchor=points
            since=now
            frames=0
        }
        last=now
        frames++
        return frames>=5 && now-since>=1100
    }
}
