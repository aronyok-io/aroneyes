package io.aronyok.aroneyes

import android.view.MotionEvent
import androidx.compose.ui.semantics.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import java.util.concurrent.Executors
import kotlin.math.max
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.LifecycleOwner

@Composable
fun CameraScreen(owner: LifecycleOwner, model: ScanModel, close: () -> Unit) {
    val t=LocalWords.current
    val context = LocalContext.current
    val view = remember { PreviewView(context) }
    var capture by remember { mutableStateOf<ImageCapture?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var torch by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var outline by remember { mutableStateOf<Outline?>(null) }
    var auto by remember { mutableStateOf(false) }
    var live by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(0f) }
    var exposure by remember { mutableFloatStateOf(0f) }
    var adjusting by remember { mutableStateOf(false) }
    val steady=remember(auto) { SteadyPage() }
    fun shoot() {
        if (saving || !view.isAttachedToWindow) return
        val photo = capture ?: return
        saving = true
        photo.targetRotation = view.display.rotation
        val file = model.captureFile()
        photo.takePicture(ImageCapture.OutputFileOptions.Builder(file).build(),context.mainExecutor,
            object: ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                    saving = false
                    model.add(file)
                    close()
                }
                override fun onError(exception: ImageCaptureException) {
                    file.delete()
                    saving = false
                    model.message = t("Capture failed. Try again.")
                }
            })
    }
    LaunchedEffect(outline,auto) {
        val frame=outline ?: return@LaunchedEffect
        if (auto && steady.accept(frame.points,frame.sharp,frame.time)) {
            auto=false
            shoot()
        }
    }
    DisposableEffect(owner) {
        val worker=Executors.newSingleThreadExecutor()
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var disposed = false
        future.addListener({
            if (!disposed) try {
                val service = future.get()
                provider = service
                val preview = Preview.Builder().build()
                preview.setSurfaceProvider(view.surfaceProvider)
                val photo = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build()
                val lens = if (service.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA))
                    CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                val analysis=ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                analysis.setAnalyzer(worker,LiveScan { found ->
                    context.mainExecutor.execute {
                        if (!disposed) outline=found
                    }
                })
                val bound = try {
                    if (lens==CameraSelector.DEFAULT_FRONT_CAMERA) throw IllegalArgumentException()
                    service.bindToLifecycle(owner,lens,preview,photo,analysis).also { live=true }
                } catch (_: IllegalArgumentException) {
                    analysis.clearAnalyzer()
                    service.unbindAll()
                    service.bindToLifecycle(owner,lens,preview,photo)
                }
                camera = bound
                capture = photo
                view.setOnTouchListener { _, event ->
                    if (event.action==MotionEvent.ACTION_UP) {
                        val point = view.meteringPointFactory.createPoint(event.x,event.y)
                        bound.cameraControl.startFocusAndMetering(FocusMeteringAction.Builder(point).build())
                        view.performClick()
                    }
                    true
                }
            } catch (_: Exception) {
                model.message = t("Camera unavailable. Import an image instead.")
                close()
            }
        },context.mainExecutor)
        onDispose { disposed=true; provider?.unbindAll(); worker.shutdown() }
    }
    Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            AndroidView({ view },Modifier.fillMaxSize())
            val frame=outline
            if (frame!=null && frame.points!=full) Canvas(Modifier.fillMaxSize()) {
                val w=max(size.width,size.height*frame.aspect)
                val h=w/frame.aspect
                val pts=frame.points.map { Offset((size.width-w)/2+it.x*w,(size.height-h)/2+it.y*h) }
                pts.forEachIndexed { i,p -> drawLine(cyan,p,pts[(i+1)%4],2.dp.toPx()) }
            }
            if (auto) Text(when {
                frame==null || frame.points==full -> t("Fit the page in view")
                !frame.sharp -> t("Tap to focus")
                else -> t("Hold still…")
            },Modifier.align(Alignment.TopCenter).padding(12.dp).background(navy,androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).padding(10.dp),color=cyan)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically) {
            val state=camera?.cameraInfo?.exposureState
            if (state?.isExposureCompensationSupported==true)
                TextButton({ adjusting=!adjusting }) { Text(if (adjusting) t("Exposure") else t("Zoom")) }
            else Text(t("Zoom"))
            if (adjusting && state!=null) {
                val range=state.exposureCompensationRange
                Slider(exposure,{ exposure=it; camera?.cameraControl?.setExposureCompensationIndex(it.toInt()) },
                    Modifier.weight(1f),valueRange=range.lower.toFloat()..range.upper.toFloat())
            } else Slider(zoom,{ zoom=it; camera?.cameraControl?.setLinearZoom(it) },Modifier.weight(1f))
            if (live) FilterChip(auto,{ auto=!auto },{ Text(t("Auto")) })
        }
        Row(Modifier.fillMaxWidth().padding(12.dp),Arrangement.SpaceEvenly,Alignment.CenterVertically) {
            IconButton(close,enabled=!saving) { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,t("Back")) }
            FilledIconButton(modifier=Modifier.size(72.dp).semantics { contentDescription=t("Capture") },enabled=capture!=null && !saving,onClick={
                shoot()
            }) { if (saving) CircularProgressIndicator(Modifier.size(32.dp),color=navy) else ScanGlyph() }
            TextButton(modifier=Modifier.widthIn(max=106.dp),enabled=camera?.cameraInfo?.hasFlashUnit()==true,onClick={
                torch = !torch
                camera?.cameraControl?.enableTorch(torch)
            }) { Text(if (torch) t("Light off") else t("Light on")) }
        }
    }
}
