package io.aronyok.aroneyes

import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlin.math.*

@Composable
fun Editor(bitmap: Bitmap,page: Page,modifier: Modifier,save: (Page)->Unit) {
    val t=LocalWords.current
    var crop by rememberSaveable(page.id) { mutableStateOf(true) }
    var drawing by remember(page.id) { mutableStateOf(false) }
    var magnify by rememberSaveable { mutableStateOf(true) }
    var tool by rememberSaveable { mutableIntStateOf(0) }
    var comparing by remember(page) { mutableStateOf(false) }
    var settings by remember(page) { mutableStateOf(page) }
    val scope = rememberCoroutineScope()
    val view = if (comparing) Page(page.id,page.corners,Look.Original,page.turns) else settings
    val result by produceState<Bitmap?>(null,view,crop,bitmap) {
        if (crop) value=null else {
            if (view!=page) delay(60)
            value = withContext(Dispatchers.Default) { Imaging.render(bitmap,view) }
        }
    }
    Box(modifier.fillMaxWidth().padding(12.dp),contentAlignment=Alignment.Center) {
        if (crop) CropImage(bitmap,page,magnify,save)
        else result?.let {
            if (drawing) PenImage(it,page,save) else ZoomImage(it,page.id)
        }
    }
    if (!crop && !drawing && tool==1) {
        var field by remember { mutableIntStateOf(0) }
        var chooseField by remember { mutableStateOf(false) }
        val values = listOf(settings.brightness,settings.contrast,settings.saturation)
        Row(verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
            TextButton({ chooseField=true }) {
                Text(listOf(t("Brightness"),t("Contrast"),t("Saturation"))[field]+" "+values[field]+" ▾")
            }
            DropdownMenu(chooseField,{ chooseField=false }) {
                listOf(t("Brightness"),t("Contrast"),t("Saturation")).forEachIndexed { i,label ->
                    DropdownMenuItem({ Text(label) },{ field=i; chooseField=false })
                }
            }
            }
            Slider(values[field].toFloat(),{ value ->
                comparing=false
                val n=value.roundToInt()
                settings=when(field) {
                    0 -> settings.copy(brightness=n)
                    1 -> settings.copy(contrast=n)
                    else -> settings.copy(saturation=n)
                }
            },Modifier.weight(1f),valueRange=-100f..100f,onValueChangeFinished={ save(settings) })
        }
    }
    if (!crop && !drawing && tool==0) {
        Row(Modifier.horizontalScroll(rememberScrollState()),Arrangement.spacedBy(8.dp)) {
            Look.entries.forEach { look ->
                FilterChip(!comparing && page.look==look,{ comparing=false; save(page.copy(look=look)) },
                    { Text(t(look.label)) })
            }
        }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()),Arrangement.spacedBy(4.dp),
        verticalAlignment=Alignment.CenterVertically) {
        if (crop) {
            Button({ crop=false }) { Text(t("Preview")) }
            FilterChip(magnify,{ magnify=!magnify },{ Text(t("Magnifier")) })
            TextButton({ save(page.copy(corners=full)) }) { Text(t("Full image")) }
            TextButton({
                scope.launch {
                    val edges=withContext(Dispatchers.Default) { runCatching { Imaging.detect(bitmap) }.getOrDefault(full) }
                    save(page.copy(corners=edges))
                }
            }) { Text(t("Auto crop")) }
        } else if (drawing) {
            Button({ drawing=false }) { Text(t("Done")) }
            TextButton({ save(page.copy(ink=page.ink.dropLast(1))) },enabled=page.ink.isNotEmpty()) { Text(t("Undo stroke")) }
            Text(t("Draw on the page"))
        } else {
            TextButton({ crop=true }) { Text(t("Crop")) }
            TextButton({ save(page.rotated()) }) { Text(t("Rotate")) }
            TextButton({ tool=1-tool }) { Text(if (tool==0) t("Adjust") else t("Filters")) }
            TextButton({ comparing=false; drawing=true }) { Text(t("Pen")) }
            FilterChip(comparing,{ comparing=!comparing },{ Text(t("Compare")) })
            TextButton({ save(Page(page.id,page.corners,Look.Original,page.turns,ink=page.ink)) }) { Text(t("Reset edits")) }
        }
    }
}

@Composable
private fun ZoomImage(bitmap: Bitmap,id: String) {
    val t=LocalWords.current
    var scale by remember(id) { mutableFloatStateOf(1f) }
    var pan by remember(id) { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxSize().clipToBounds().pointerInput(id) {
        detectTransformGestures { center,drag,zoom,_ ->
            val previous = scale
            scale=(scale*zoom).coerceIn(1f,8f)
            val focus=center-Offset(size.width/2f,size.height/2f)
            val next=pan*(scale/previous)+drag+focus*(1f-scale/previous)
            val x=size.width*(scale-1)/2
            val y=size.height*(scale-1)/2
            pan=Offset(next.x.coerceIn(-x,x),next.y.coerceIn(-y,y))
        }
    }.pointerInput(id) {
        detectTapGestures(onDoubleTap={ scale=if (scale>1f) 1f else 2.5f; pan=Offset.Zero })
    }) {
        Image(bitmap.asImageBitmap(),t("Corrected page. Pinch or double tap to zoom."),
            Modifier.fillMaxSize().graphicsLayer {
                scaleX=scale; scaleY=scale; translationX=pan.x; translationY=pan.y
            })
        if (scale>1f) TextButton({ scale=1f; pan=Offset.Zero },
            Modifier.align(Alignment.TopEnd).background(MaterialTheme.colorScheme.surface)) { Text(t("Fit")) }
    }
}

@Composable
private fun CropImage(bitmap: Bitmap,page: Page,loupe: Boolean,save: (Page)->Unit) {
    val t=LocalWords.current
    var corners by remember(page) { mutableStateOf(page.corners) }
    var active by remember(page) { mutableIntStateOf(-1) }
    val image=remember(bitmap) { bitmap.asImageBitmap() }
    Box(Modifier.aspectRatio(bitmap.width.toFloat()/bitmap.height)) {
        Image(image,t("Drag the four corner handles to crop"),Modifier.fillMaxSize())
        Canvas(Modifier.matchParentSize().pointerInput(page) {
            detectDragGestures(onDragStart={ at ->
                active=corners.indices.minBy {
                    (Offset(corners[it].x*size.width,corners[it].y*size.height)-at).getDistance()
                }
            },onDragEnd={ active=-1; save(page.copy(corners=corners)) },
                onDragCancel={ active=-1; corners=page.corners }) { change,_ ->
                if (active>=0) {
                    change.consume()
                    val next=corners.toMutableList()
                    next[active]=Corner((change.position.x/size.width).coerceIn(0f,1f),
                        (change.position.y/size.height).coerceIn(0f,1f))
                    if (next.valid()) corners=next
                }
            }
        }) {
            val points=corners.map { Offset(it.x*size.width,it.y*size.height) }
            val shape=Path().apply {
                moveTo(points[0].x,points[0].y)
                points.drop(1).forEach { lineTo(it.x,it.y) }
                close()
            }
            clipPath(shape,ClipOp.Difference) { drawRect(Color.Black.copy(alpha=.48f)) }
            drawPath(shape,cyan,style=Stroke(2.dp.toPx()))
            points.forEachIndexed { i,p ->
                drawCircle(if (active==i) Color.White else navy,10.dp.toPx(),p)
                drawCircle(cyan,10.dp.toPx(),p,style=Stroke(3.dp.toPx()))
            }
            if (loupe && active in points.indices) {
                val p=points[active]
                val r=min(58.dp.toPx(),size.minDimension*.23f)
                val c=Offset(if (p.x<size.width/2) size.width-r else r,
                    if (p.y<size.height/2) size.height-r else r)
                val lens=Path().apply { addOval(androidx.compose.ui.geometry.Rect(c,r)) }
                clipPath(lens) {
                    drawCircle(navy,r,c)
                    drawImage(image,dstOffset=IntOffset((c.x-p.x*3).roundToInt(),(c.y-p.y*3).roundToInt()),
                        dstSize=IntSize((size.width*3).roundToInt(),(size.height*3).roundToInt()))
                    drawLine(cyan,c-Offset(r,0f),c+Offset(r,0f),1.dp.toPx())
                    drawLine(cyan,c-Offset(0f,r),c+Offset(0f,r),1.dp.toPx())
                }
                drawCircle(cyan,r,c,style=Stroke(2.dp.toPx()))
            }
        }
    }
}

@Composable
private fun PenImage(bitmap: Bitmap,page: Page,save: (Page)->Unit) {
    val t=LocalWords.current
    val line=remember(page) { mutableStateListOf<Corner>() }
    Box(Modifier.aspectRatio(bitmap.width.toFloat()/bitmap.height)) {
        Image(bitmap.asImageBitmap(),t("Annotated scan"),Modifier.fillMaxSize())
        Canvas(Modifier.matchParentSize().pointerInput(page) {
            fun add(p: Offset) {
                val point=Corner((p.x/size.width).coerceIn(0f,1f),(p.y/size.height).coerceIn(0f,1f))
                if (line.isEmpty() || point.distance(line.last())>.001f) line.add(point)
            }
            detectDragGestures(onDragStart={ line.clear(); add(it) },
                onDragCancel={ line.clear() },onDragEnd={
                    if (line.size>=2) save(page.copy(ink=page.ink+listOf(Imaging.toSource(page,line))))
                    line.clear()
                }) { event,_ -> event.consume(); add(event.position) }
        }) {
            for (i in 1 until line.size) {
                val a=line[i-1]
                val b=line[i]
                drawLine(Color(0xFF064BC4),Offset(a.x*size.width,a.y*size.height),
                    Offset(b.x*size.width,b.y*size.height),size.minDimension*.005f,StrokeCap.Round)
            }
        }
    }
}
