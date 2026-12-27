package io.aronyok.aroneyes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp

@Composable
fun ScanGlyph() {
    val ink=LocalContentColor.current
    Canvas(Modifier.size(22.dp)) {
        val w=size.width
        repeat(4) { k -> rotate(k*90f) {
            drawLine(ink,Offset(2f,2f),Offset(w*.33f,2f),2.dp.toPx(),StrokeCap.Round)
            drawLine(ink,Offset(2f,2f),Offset(2f,w*.33f),2.dp.toPx(),StrokeCap.Round)
        } }
        drawLine(ink,Offset(.16f*w,w/2),Offset(.84f*w,w/2),2.dp.toPx(),StrokeCap.Round)
    }
}

@Composable
fun EmptyLibraryArt() {
    val tint=MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(152.dp,132.dp)) {
        val u=size.width/152
        drawCircle(tint.copy(alpha=.07f),62*u)
        rotate(-13f) {
            drawRoundRect(Color(0xFF2461C5),Offset(38*u,21*u),Size(73*u,93*u),CornerRadius(9*u))
        }
        rotate(7f) {
            drawRoundRect(Color(0xFFE8F4FF),Offset(45*u,18*u),Size(72*u,94*u),CornerRadius(9*u))
            for (j in 0..4) {
                val y=(37+13*j)*u
                drawLine(if (j==0) navy else Color(0xFF96B5D5),Offset(57*u,y),
                    Offset((if (j==0 || j==4) 85 else 104)*u,y),4*u,StrokeCap.Round)
            }
        }
        drawLine(Color(0xFF00CEF1),Offset(18*u,70*u),Offset(134*u,70*u),3*u,StrokeCap.Round)
    }
}
