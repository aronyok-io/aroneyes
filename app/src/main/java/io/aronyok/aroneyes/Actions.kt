package io.aronyok.aroneyes

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PageMenu(m: ScanModel,delete: ()->Unit) {
    val t=LocalWords.current
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton({ open=true }) { Text(t("Pages")); Icon(Icons.Default.ArrowDropDown,null) }
        DropdownMenu(open,{ open=false }) {
            DropdownMenuItem({ Text(t("Move earlier")) },{ open=false; m.move(-1) },enabled=m.selected>0)
            DropdownMenuItem({ Text(t("Move later")) },{ open=false; m.move(1) },enabled=m.selected<m.pages.lastIndex)
            DropdownMenuItem({ Text(t("Duplicate")) },{ open=false; m.duplicate() })
            DropdownMenuItem({ Text(t("Delete page")) },{ open=false; delete() })
        }
    }
}

@Composable
fun ExportOptions(m: ScanModel,visible:Boolean,close:()->Unit,pdf:()->Unit,jpeg:()->Unit) {
    val t=LocalWords.current
    val png = rememberLauncherForActivityResult(CreateDocument("image/png")) { it?.let { m.saveImage(it,true) } }
    val webp = rememberLauncherForActivityResult(CreateDocument("image/webp")) { it?.let { m.saveImage(it,false) } }
    if (!visible) return
    AlertDialog(onDismissRequest=close,title={ Text(t("Export document")) },text={
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Button({ close(); pdf() },Modifier.fillMaxWidth()) { Text(t("Save PDF")) }
            OutlinedButton({ close(); m.prepare(true) },Modifier.fillMaxWidth()) { Text(t("Compact PDF")) }
            Spacer(Modifier.height(16.dp))
            Text(t("This page"),style=MaterialTheme.typography.titleMedium)
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                TextButton({ close(); jpeg() }) { Text("JPEG") }
                TextButton({ close(); png.launch("Page-${m.selected+1}.png") }) { Text("PNG") }
                TextButton({ close(); webp.launch("Page-${m.selected+1}.webp") }) { Text("WebP") }
            }
        }
    },confirmButton={ TextButton(close) { Text(t("Close")) } })
}

@Composable
fun LanguageDialog(m: ScanModel,close: ()->Unit) {
    val t=LocalWords.current
    val context=LocalContext.current
    val prefs=remember { context.getSharedPreferences("display",0) }
    val choices=remember {
        val packs=context.assets.list("tessdata").orEmpty().toSet()
        supported.filter { it.ocr+".traineddata" in packs }
    }
    var lang by remember { mutableStateOf(choices.find { it.tag==prefs.getString("ocr",t.language.tag) } ?: choices.first()) }
    var picking by remember { mutableStateOf(false) }
    if (picking) {
        PickLanguage(choices,lang.tag,false,{ picking=false }) { tag ->
            lang=choices.first { it.tag==tag }
            prefs.edit().putString("ocr",tag).apply()
            picking=false
        }
        return
    }
    AlertDialog(onDismissRequest=close,title={ Text(t("Read printed text")) },text={
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(t("Choose the language on the page. Recognition runs on this device."))
            Spacer(Modifier.height(12.dp))
            OutlinedButton({ picking=true },Modifier.fillMaxWidth()) {
                Text(lang.name,Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown,t("Document language"))
            }
            Spacer(Modifier.height(12.dp))
            Button({ close(); m.read(lang.ocr,false) },Modifier.fillMaxWidth()) { Text(t("This page")) }
            if (m.pages.size>1) OutlinedButton({ close(); m.read(lang.ocr,true) },Modifier.fillMaxWidth()) { Text(t("All pages")) }
        }
    },confirmButton={ TextButton(close) { Text(t("Cancel")) } })
}

@Composable
fun ResultDialog(m: ScanModel) {
    val t=LocalWords.current
    val txt = rememberLauncherForActivityResult(CreateDocument("text/plain")) { it?.let(m::saveText) }
    val text = m.recognized ?: return
    AlertDialog(onDismissRequest={ m.clearText() },title={ Text(t("Recognized text")) },text={
        SelectionContainer { Text(text,Modifier.heightIn(max=380.dp).verticalScroll(rememberScrollState())) }
    },confirmButton={ Column {
            if (m.searchable) Button({ m.prepare(false,true) }) { Text(t("Searchable PDF")) }
            TextButton({ txt.launch("Scan.txt") }) { Text(t("Save TXT")) }
        } },
        dismissButton={ TextButton({ m.clearText() }) { Text(t("Close")) } })
}

@Composable
fun PdfSettings(m: ScanModel,close: ()->Unit) {
    val t=LocalWords.current
    var paper by remember { mutableStateOf(Paper.Original) }
    var landscape by remember { mutableStateOf(false) }
    var numbers by remember { mutableStateOf(false) }
    var margin by remember { mutableIntStateOf(0) }
    var quality by remember { mutableIntStateOf(96) }
    var single by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest=close,title={ Text(t("Save PDF")) },text={
        Column(Modifier.verticalScroll(rememberScrollState())) {
            if (m.pages.size>1) Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                FilterChip(!single,{ single=false },{ Text(t("All pages")) })
                FilterChip(single,{ single=true },{ Text(t("Page")+" "+(m.selected+1)) })
            }
            Text(t("Paper size"),style=MaterialTheme.typography.titleMedium)
            Paper.entries.chunked(3).forEach { group ->
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    group.forEach { p -> FilterChip(paper==p,{ paper=p },{ Text(t(p.name)) }) }
                }
            }
            if (paper!=Paper.Original) Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                FilterChip(!landscape,{ landscape=false },{ Text(t("Portrait")) })
                FilterChip(landscape,{ landscape=true },{ Text(t("Landscape")) })
            }
            Text(t("Margin")+" · $margin pt")
            Slider(margin.toFloat(),{ margin=it.toInt() },valueRange=0f..54f,steps=8)
            Text(t("Image quality")+" · $quality%")
            Slider(quality.toFloat(),{ quality=it.toInt() },valueRange=50f..100f)
            FilterChip(numbers,{ numbers=!numbers },{ Text(t("Page numbers")) })
        }
    },confirmButton={ Button({
        close()
        m.prepare(false,options=PdfOptions(paper,landscape,margin,numbers,quality),single=single)
    }) { Text(t("Choose location")) } },dismissButton={ TextButton(close) { Text(t("Cancel")) } })
}
