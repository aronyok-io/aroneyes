package io.aronyok.aroneyes

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flowOf
import java.text.DateFormat
import java.util.Date

private val muted:Color @Composable get()=MaterialTheme.colorScheme.onSurfaceVariant

@Composable
fun LibraryScreen(m: ScanModel, scan: ()->Unit, launchImport: ()->Unit) {
    val t=LocalWords.current
    val docs by m.documents.collectAsState(emptyList())
    val folders by m.folders.collectAsState(emptyList())
    var settings by remember { mutableStateOf(false) }
    if (settings) PreferencesDialog { settings=false }
    var sorting by remember { mutableStateOf(false) }
    var chooseFolder by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var folderId by rememberSaveable { mutableStateOf("*") }
    var stars by rememberSaveable { mutableStateOf(false) }
    var trash by rememberSaveable { mutableStateOf(false) }
    var sort by rememberSaveable { mutableIntStateOf(0) }
    var dialog by remember { mutableStateOf("") }
    var target by remember { mutableStateOf<Document?>(null) }
    val folder=folders.find { it.id==folderId }
    val names=folders.associate { it.id to it.name }
    val searchFlow=remember(query) { if (query.isBlank()) flowOf(emptyList()) else m.search(query) }
    val matches by key(query) { searchFlow.collectAsState(emptyList()) }
    val visible=remember(docs,folderId,stars,trash,query,matches,sort,folders) {
        val hits=matches.toSet()
        val filtered=docs.filter { it.trashed==trash && (!stars || it.favourite) &&
            (folderId=="*" || it.folder==folderId) && it.matches(query,names[it.folder].orEmpty(),hits) }
        when(sort) {
            1 -> filtered.sortedBy { folded(it.title) }
            2 -> filtered.sortedByDescending { it.count }
            else -> filtered
        }
    }
    fun reset() { query=""; folderId="*"; stars=false; trash=false }
    BackHandler(query.isNotEmpty() || folderId!="*" || stars || trash) { reset() }
    if (chooseFolder) AlertDialog(onDismissRequest={ chooseFolder=false },title={ Text(t("Folders")) },text={
        Column(Modifier.verticalScroll(rememberScrollState())) {
            val choices=listOf("*" to t("All folders"),"" to t("Unfiled"))+folders.map { it.id to it.name }
            choices.forEach { (id,label) ->
                Row(Modifier.fillMaxWidth().clickable { folderId=id; trash=false; chooseFolder=false }
                    .heightIn(min=52.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text(label,Modifier.weight(1f))
                    if (id==folderId) Icon(Icons.Default.Check,null)
                }
            }
        }
    },confirmButton={ Button({ chooseFolder=false; dialog="new" }) { Text(t("New folder")) } },
        dismissButton={ TextButton({ chooseFolder=false }) { Text(t("Close")) } })
    Column(Modifier.fillMaxSize().padding(horizontal=16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
            Image(painterResource(R.drawable.aroneyes_mono),null,Modifier.size(40.dp).background(navy,RoundedCornerShape(13.dp)))
            Text("AronEyes",fontWeight=FontWeight.Bold,fontSize=22.sp,modifier=Modifier.padding(start=10.dp).weight(1f))
            IconButton({ settings=true }) { Icon(Icons.Default.Settings,t("Settings")) }
        }
        OutlinedTextField(query,{ query=it.take(160) },singleLine=true,
            leadingIcon={ Icon(Icons.Default.Search,null) },
            placeholder={ Text(t("Search documents"),maxLines=1,overflow=TextOverflow.Ellipsis) },
            modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),
            colors=OutlinedTextFieldDefaults.colors(unfocusedContainerColor=MaterialTheme.colorScheme.surfaceContainer,
                unfocusedBorderColor=Color.Transparent),
            trailingIcon={ if (query.isNotEmpty()) IconButton({ query="" }) { Icon(Icons.Default.Close,t("Clear search")) } })
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(top=6.dp),Arrangement.spacedBy(8.dp)) {
            FilterChip(!stars && !trash && folderId=="*",{ stars=false; trash=false; folderId="*" },{ Text(t("All scans")) })
            FilterChip(stars,{ stars=!stars; trash=false },{ Text(t("Favourites")) },
                leadingIcon={ Icon(Icons.Default.Star,null,Modifier.size(17.dp)) })
            FilterChip(folderId!="*",{ chooseFolder=true },{ Text(t("Folders")) },
                trailingIcon={ Icon(Icons.Default.ArrowDropDown,null) })
            FilterChip(trash,{ trash=!trash; stars=false; folderId="*" },{ Text(t("Trash")) },
                leadingIcon={ Icon(Icons.Default.Delete,null,Modifier.size(17.dp)) })
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            val heading=when { trash -> t("Trash"); folder!=null -> folder.name; folderId=="" -> t("Unfiled"); stars -> t("Favourites"); else -> t("Documents") }
            Text("$heading  ·  ${visible.size}",Modifier.weight(1f),style=MaterialTheme.typography.titleLarge,
                fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
            if (folder!=null) IconButton({ dialog="editFolder" }) { Icon(Icons.Default.Edit,t("Edit folder")) }
            Box {
                val sorts=listOf(t("Last edited"),t("Document name"),t("Page count"))
                TextButton({ sorting=true }) {
                    Text(sorts[sort],Modifier.widthIn(max=110.dp),maxLines=1,overflow=TextOverflow.Ellipsis)
                    Icon(Icons.Default.ArrowDropDown,null)
                }
                DropdownMenu(sorting,{ sorting=false }) {
                    sorts.forEachIndexed { i,name ->
                        DropdownMenuItem({ Text(name) },{ sort=i; sorting=false },
                            trailingIcon={ if (i==sort) Icon(Icons.Default.Check,null) })
                    }
                }
            }
        }
        if (visible.isEmpty()) {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),Arrangement.Center,Alignment.CenterHorizontally) {
                EmptyLibraryArt()
                Text(when { trash -> t("Trash is empty"); docs.isEmpty() -> t("No scans yet"); else -> t("No matching scans") },
                    style=MaterialTheme.typography.titleMedium,modifier=Modifier.padding(top=14.dp))
                Text(if (docs.isEmpty()) t("Scan a page or import photos to get started.") else t("Saved on this device"),color=muted,
                    textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.padding(8.dp))
                if (query.isNotBlank()) Text(t("To search inside scans, open a scan and use Text → All pages."),color=muted,modifier=Modifier.padding(top=8.dp))
                if (docs.isNotEmpty()) TextButton({ reset() }) { Text(t("Show all scans")) }
            }
        } else androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns=androidx.compose.foundation.lazy.grid.GridCells.Adaptive(320.dp),modifier=Modifier.weight(1f),
            verticalArrangement=Arrangement.spacedBy(10.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            items(visible,key={ it.id }) { doc ->
                ScanCard(doc,names[doc.folder],{ m.open(doc) },{ m.toggle(doc) }) { action ->
                    target=doc
                    when(action) {
                        "restore" -> m.setTrash(doc,false)
                        "trash" -> m.setTrash(doc,true)
                        else -> dialog=action
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp),Arrangement.spacedBy(12.dp)) {
            OutlinedButton({ m.start(folder?.id.orEmpty()); launchImport() },Modifier.weight(1f).heightIn(min=54.dp),
                shape=RoundedCornerShape(18.dp),contentPadding=PaddingValues(10.dp)) {
                Icon(Icons.Default.Add,null,Modifier.size(20.dp)); Spacer(Modifier.width(5.dp)); Text(t("Import"))
            }
            Button({ m.start(folder?.id.orEmpty()); scan() },Modifier.weight(1.35f).heightIn(min=54.dp),
                shape=RoundedCornerShape(18.dp),contentPadding=PaddingValues(10.dp)) {
                ScanGlyph(); Spacer(Modifier.width(10.dp)); Text(t("New scan"),fontWeight=FontWeight.Bold)
            }
        }
    }
    val doc=target
    val close={ dialog="" }
    when(dialog) {
        "new" -> NameDialog(t("New folder"),"",60,close) { m.folder(null,it) }
        "editFolder" -> if (folder!=null) NameDialog(t("Edit folder"),folder.name,60,close,
            remove={ dialog="removeFolder" }) { m.folder(folder,it) }
        "rename" -> if (doc!=null) NameDialog(t("Rename scan"),doc.title,100,close) { m.rename(doc,it) }
        "move" -> if (doc!=null) AlertDialog(onDismissRequest=close,title={ Text(t("Move to folder")) },
            text={ Column(Modifier.verticalScroll(rememberScrollState())) {
                TextButton({ m.fileIn(doc,""); close() }) { Text(t("Unfiled")) }
                folders.forEach { f -> TextButton({ m.fileIn(doc,f.id); close() }) { Text(f.name) } }
            } },confirmButton={ TextButton(close) { Text(t("Close")) } })
        "removeFolder","delete" -> {
            val removing=dialog=="removeFolder"
            AlertDialog(onDismissRequest=close,title={ Text(if (removing) t("Remove folder?") else t("Delete permanently?")) },
                text={ Text(if (removing) t("Scans in this folder will move to Unfiled.") else t("This removes the local pages and search text. You cannot undo this.")) },
                confirmButton={ TextButton({
                    if (removing && folder!=null) { m.removeFolder(folder); folderId="*" }
                    else if (!removing && doc!=null) m.permanent(doc)
                    close()
                }) { Text(if (removing) t("Remove folder") else t("Delete permanently")) } },
                dismissButton={ TextButton(close) { Text(t("Cancel")) } })
        }
    }
}

@Composable
fun NameDialog(title: String,initial: String,limit: Int,close: ()->Unit,
                       remove: (() -> Unit)?=null,save: (String)->Unit) {
    val t=LocalWords.current
    var value by remember { mutableStateOf(initial) }
    AlertDialog(onDismissRequest=close,title={ Text(title) },text={
        Column {
            OutlinedTextField(value,{ value=it.take(limit) },singleLine=true,label={ Text(t("Name")) })
            if (remove!=null) TextButton(remove) { Text(t("Remove folder")) }
        }
    },confirmButton={ Button({ save(value.trim()); close() },enabled=value.isNotBlank()) { Text(t("Save")) } },
        dismissButton={ TextButton(close) { Text(t("Cancel")) } })
}

@Composable
private fun ScanCard(doc: Document,folder: String?,open: ()->Unit,star: ()->Unit,action: (String)->Unit) {
    val t=LocalWords.current
    var menu by remember { mutableStateOf(false) }
    val context=LocalContext.current.applicationContext
    val cover by produceState<Bitmap?>(null,doc.id,doc.modified) {
        value=withContext(Dispatchers.IO) {
            try {
                val draft=Draft(context,doc.id)
                val p=draft.load(false).first()
                val raw=Imaging.decode(draft.source(p.id),true,thumbnail=true)
                try { Imaging.render(raw,p) } finally { raw.recycle() }
            } catch (_: Exception) { null }
        }
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
        .clickable { if (doc.trashed) menu=true else open() }.padding(start=12.dp,end=4.dp,top=12.dp,bottom=12.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(54.dp,70.dp).clip(RoundedCornerShape(6.dp)).background(navy),contentAlignment=Alignment.Center) {
            cover?.let { Image(it.asImageBitmap(),null,Modifier.fillMaxSize()) }
        }
        Column(Modifier.weight(1f).padding(start=12.dp)) {
            Text(doc.title,fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis)
            Text(t("Pages")+" · "+doc.count+"   /   "+DateFormat.getDateInstance(DateFormat.SHORT,t.language.locale).format(Date(doc.modified)),color=muted,fontSize=12.sp)
            if (folder!=null) Text(folder,color=MaterialTheme.colorScheme.primary,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        if (!doc.trashed) IconButton(star,Modifier.semantics {
            contentDescription=if (doc.favourite) t("Remove from favourites") else t("Add to favourites")
        }) { Text(if (doc.favourite) "★" else "☆",color=if (doc.favourite) MaterialTheme.colorScheme.primary else muted,fontSize=24.sp) }
        Box {
            IconButton({ menu=true },Modifier.semantics { contentDescription=t("Document menu") }) { Icon(Icons.Default.MoreVert,null) }
            DropdownMenu(menu,{ menu=false }) {
                val actions=if (doc.trashed) listOf("restore" to t("Restore"),"delete" to t("Delete permanently"))
                    else listOf("rename" to t("Rename"),"move" to t("Move to folder"),"trash" to t("Move to Trash"))
                actions.forEach { (key,label) -> DropdownMenuItem({ Text(label) },{ menu=false; action(key) }) }
            }
        }
    }
}
