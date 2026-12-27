package io.aronyok.aroneyes

import android.Manifest
import android.graphics.Bitmap
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

internal val cyan = Color(0xFF00F5FF)
internal val navy = Color(0xFF153152)

class MainActivity: ComponentActivity() {
    private val model by viewModels<ScanModel>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            AronTheme {
                Surface(Modifier.fillMaxSize()) { Scanner(model) }
            }
        }
    }

    @Composable private fun Scanner(m: ScanModel) {
    val t=LocalWords.current
        var export by remember { mutableStateOf(false) }
        var adding by remember { mutableStateOf(false) }
        var camera by remember { mutableStateOf(false) }
        var pdfSettings by remember { mutableStateOf(false) }
        if (pdfSettings) PdfSettings(m) { pdfSettings=false }
        var ocr by remember { mutableStateOf(false) }
        if (ocr) LanguageDialog(m) { ocr=false }
        ResultDialog(m)
        var delete by remember { mutableStateOf<Boolean?>(null) }
        val permission = rememberLauncherForActivityResult(RequestPermission()) {
            camera = it
            if (!it) m.message = t("Camera access denied. Import a photo or enable access in Settings.")
        }
        val picker = rememberLauncherForActivityResult(OpenMultipleDocuments()) {
            if (it.isNotEmpty()) m.importImages(it) else if (m.pages.isEmpty()) m.library()
        }
        val pdf = rememberLauncherForActivityResult(CreateDocument("application/pdf")) {
            m.destination(it)
        }
        val jpg = rememberLauncherForActivityResult(CreateDocument("image/jpeg")) {
            if (it!=null) m.exportJpeg(it)
        }
        LaunchedEffect(m.requestDestination) {
            if (m.requestDestination) {
                m.pickerOpened()
                try { pdf.launch("Scan.pdf") }
                catch (_: android.content.ActivityNotFoundException) {
                    m.destination(null)
                    m.message = t("No document picker available.")
                }
            }
        }
        val host = remember { SnackbarHostState() }
        LaunchedEffect(m.message) {
            m.message?.let { host.showSnackbar(t(it)); m.message=null }
        }
        BackHandler(!camera && !m.browsing && !m.busy) { m.library() }
        BackHandler(camera) { camera=false; if (m.pages.isEmpty()) m.library() }
        Box(Modifier.safeDrawingPadding().fillMaxSize()) {
            if (camera) CameraScreen(this@MainActivity,m) { camera=false; if (!m.busy && m.pages.isEmpty()) m.library() }
            else if ((m.busy && !m.editing) || !m.ready) Column(Modifier.align(Alignment.Center),
                horizontalAlignment=Alignment.CenterHorizontally) {
                if (m.busy) CircularProgressIndicator() else Text(t("Draft unavailable"))
                if (m.cancellable) Text(t(m.operation))
                if (m.cancellable) TextButton(m::cancel) { Text(t("Cancel")) }
            } else if (m.browsing) {
                LibraryScreen(m,{ permission.launch(Manifest.permission.CAMERA) },
                    { picker.launch(arrayOf("image/jpeg","image/png","image/webp")) })
            } else Column(Modifier.fillMaxSize().padding(horizontal=12.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().padding(vertical=8.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    IconButton(m::library) { Icon(Icons.AutoMirrored.Filled.ArrowBack,t("Library")) }
                    val documents by m.documents.collectAsState(emptyList())
                    val current=documents.find { it.id==m.currentId }
                    var naming by remember { mutableStateOf(false) }
                    if (current!=null) {
                        TextButton({ naming=true },Modifier.weight(1f)) {
                            Text(current.title,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                        if (naming) NameDialog(t("Rename scan"),current.title,100,{ naming=false }) { m.rename(current,it) }
                        IconButton({ m.toggle(current) }) {
                            Icon(Icons.Default.Star,if (current.favourite) t("Remove from favourites") else t("Add to favourites"),tint=if (current.favourite) Color(0xFFE89B00) else MaterialTheme.colorScheme.outline)
                        }
                    } else Spacer(Modifier.weight(1f))
                    if (m.pages.isNotEmpty()) IconButton({ delete=true }) { Icon(Icons.Default.Delete,t("Trash")) }
                }
                if (m.pages.isEmpty()) {
                    Spacer(Modifier.weight(1f))
                    Image(painterResource(R.drawable.aroneyes_mono),null,
                        Modifier.size(136.dp).background(navy,androidx.compose.foundation.shape.CircleShape))
                    Text(t("Scan a document"),style=MaterialTheme.typography.headlineSmall,
                        modifier=Modifier.padding(top=24.dp))
                    Text(t("Pages stay on this device until you export."),color=MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier=Modifier.padding(vertical=8.dp))
                    Spacer(Modifier.weight(1f))
                } else {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        IconButton({ m.select(m.selected-1) },enabled=m.selected>0) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft,t("Previous page")) }
                        Text("${m.selected+1} / ${m.pages.size}",style=MaterialTheme.typography.titleMedium)
                        IconButton({ m.select(m.selected+1) },enabled=m.selected<m.pages.lastIndex) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight,t("Next page")) }
                        Spacer(Modifier.weight(1f))
                        PageMenu(m) { delete=false }
                    }
                    val bitmap = m.preview
                    if (bitmap!=null) Editor(bitmap,m.pages[m.selected],Modifier.weight(1f),m::update)
                    else Spacer(Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth().padding(vertical=10.dp),Arrangement.spacedBy(8.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    if (m.pages.isEmpty()) {
                        OutlinedButton({ picker.launch(arrayOf("image/jpeg","image/png","image/webp")) },Modifier.weight(1f)) { Text(t("Import")) }
                        Button({ permission.launch(Manifest.permission.CAMERA) },Modifier.weight(1f)) { Text(t("Scan")) }
                    } else {
                        OutlinedButton({ adding=true },Modifier.weight(1f),contentPadding=PaddingValues(8.dp)) {
                            Icon(Icons.Default.Add,null,Modifier.size(18.dp)); Text(t("Add"))
                        }
                        OutlinedButton({ ocr=true },Modifier.weight(1f),contentPadding=PaddingValues(8.dp)) { Text(t("Text")) }
                        Button({ export=true },Modifier.weight(1.25f),contentPadding=PaddingValues(8.dp)) { Text(t("Export")) }
                    }
                }
            }
            if (adding) AlertDialog(onDismissRequest={ adding=false },title={ Text(t("Add page")) },text={
                Column {
                    TextButton({ adding=false; permission.launch(Manifest.permission.CAMERA) }) { Text(t("Take photo")) }
                    TextButton({ adding=false; picker.launch(arrayOf("image/jpeg","image/png","image/webp")) }) { Text(t("Import photos")) }
                }
            },confirmButton={ TextButton({ adding=false }) { Text(t("Cancel")) } })
            ExportOptions(m,export,{ export=false },{ pdfSettings=true },{ jpg.launch("Page-${m.selected+1}.jpg") })
            SnackbarHost(host,Modifier.align(Alignment.BottomCenter))
        }
        delete?.let { all ->
            AlertDialog(onDismissRequest={ delete=null },title={ Text(if (all || m.pages.size==1) t("Move scan to Trash?") else t("Delete this page?")) },
                text={ Text(if (all || m.pages.size==1) t("Restore this scan from Trash in the library.") else t("This page will be removed from the scan. Existing exports are unchanged.")) },
                confirmButton={ TextButton({ delete=null; m.remove(all) }) { Text(t("Remove")) } },
                dismissButton={ TextButton({ delete=null }) { Text(t("Keep")) } })
        }
    }
}
