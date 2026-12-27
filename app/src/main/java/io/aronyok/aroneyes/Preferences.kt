package io.aronyok.aroneyes

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.json.JSONObject
import java.util.Locale

class Words(val language: AppLanguage,private val labels: JSONObject) {
    operator fun invoke(key: String): String = labels.optString(key,key)
}

val LocalWords=staticCompositionLocalOf<Words> { error("Missing language") }
private val LocalPreferences=staticCompositionLocalOf<Preferences> { error("Missing preferences") }

class Preferences(private val prefs: android.content.SharedPreferences) {
    var tag by mutableStateOf(prefs.getString("language","").orEmpty())
        private set
    var mode by mutableStateOf(prefs.getString("theme","system").orEmpty())
        private set
    fun language(value:String) { tag=value; prefs.edit().putString("language",value).apply() }
    fun theme(value:String) { mode=value; prefs.edit().putString("theme",value).apply() }
}

@Composable
fun AronTheme(content:@Composable ()->Unit) {
    val context=LocalContext.current
    val prefs=remember { Preferences(context.getSharedPreferences("display",0)) }
    val device=LocalConfiguration.current.locales[0]
    val lang=supported.firstOrNull { it.tag==prefs.tag } ?: resolveLanguage(device)
    val words=remember(lang) {
        val data=if (lang.tag=="en") JSONObject() else context.assets.open("labels/"+lang.tag+".json")
            .bufferedReader().use { JSONObject(it.readText()) }
        Words(lang,data)
    }
    val rtl=android.text.TextUtils.getLayoutDirectionFromLocale(lang.locale)==1
    val dark=when(prefs.mode) { "system" -> isSystemInDarkTheme(); "light" -> false; else -> true }
    val base=if (prefs.mode=="black") Color.Black else Color(0xFF071320)
    val colors=if (dark) darkColorScheme(primary=cyan,onPrimary=navy,
        primaryContainer=Color(0xFF124461),onPrimaryContainer=Color(0xFFBEF5FF),
        surface=base,background=base,surfaceContainer=Color(0xFF11263B),surfaceContainerHigh=Color(0xFF19334B),
        surfaceContainerHighest=Color(0xFF203D56),secondaryContainer=Color(0xFF174B67),
        onSecondaryContainer=Color(0xFFD1F7FF),onSurface=Color(0xFFF2F8FF),onSurfaceVariant=Color(0xFFAEC5D9))
    else lightColorScheme(primary=Color(0xFF064BC4),onPrimary=Color.White,background=Color(0xFFF2F6FC),
        surface=Color(0xFFF2F6FC),surfaceContainer=Color.White,surfaceContainerHigh=Color(0xFFE3EDFA),
        surfaceContainerHighest=Color(0xFFDAE8F8),secondaryContainer=Color(0xFFDAEAFF),
        onSecondaryContainer=Color(0xFF043A8D),onSurface=Color(0xFF102640),onSurfaceVariant=Color(0xFF405871))
    CompositionLocalProvider(LocalWords provides words,LocalPreferences provides prefs,
        LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        MaterialTheme(colorScheme=colors,content=content)
    }
}

@Composable
fun PreferencesDialog(close:()->Unit) {
    val prefs=LocalPreferences.current
    var picking by remember { mutableStateOf(false) }
    val t=LocalWords.current
    if (picking) {
        PickLanguage(supported,prefs.tag,true,{ picking=false }) { prefs.language(it); picking=false }
        return
    }
    AlertDialog(onDismissRequest=close,title={ Text(t("Settings")) },text={
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Surface(onClick={ picking=true },shape=RoundedCornerShape(16.dp),
                color=MaterialTheme.colorScheme.secondaryContainer) {
                Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t("Interface language"),style=MaterialTheme.typography.titleMedium)
                        Text(if (prefs.tag=="") t("Device language") else t.language.name)
                    }
                    Icon(Icons.Default.ArrowDropDown,null)
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(t("Appearance"),style=MaterialTheme.typography.titleMedium)
            listOf("system" to "System default","light" to "Light mode","dark" to "Dark mode","black" to "Black").forEach { (k,label) ->
                Row(Modifier.fillMaxWidth().clickable { prefs.theme(k) }.heightIn(min=48.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    RadioButton(prefs.mode==k,{ prefs.theme(k) })
                    Text(t(label))
                }
            }
        }
    },confirmButton={ TextButton(close) { Text(t("Done")) } })
}

@Composable
fun PickLanguage(choices:List<AppLanguage>,selected:String,device:Boolean,close:()->Unit,choose:(String)->Unit) {
    var query by remember { mutableStateOf("") }
    val t=LocalWords.current
    val results=remember(query,choices,selected) {
        choices.filter { it.matches(query) }.sortedBy { if (it.tag==selected) "" else it.locale.getDisplayName(Locale.ENGLISH) }
    }
    Dialog(close,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.padding(16.dp).widthIn(max=510.dp).fillMaxWidth().fillMaxHeight(.9f),
            shape=RoundedCornerShape(26.dp)) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(t(if (device) "Interface language" else "Document language"),Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
                    IconButton(close) { Icon(Icons.Default.Close,t("Close")) }
                }
                OutlinedTextField(query,{ query=it.take(60) },Modifier.fillMaxWidth(),singleLine=true,
                    leadingIcon={ Icon(Icons.Default.Search,null) },placeholder={ Text(t("Search languages")) })
                LazyColumn(Modifier.weight(1f)) {
                    if (device && query.isBlank()) item {
                        TextButton({ choose("") },Modifier.fillMaxWidth()) {
                            Text(t("Device language"))
                            if (selected=="") Icon(Icons.Default.Check,null)
                        }
                    }
                    if (results.isEmpty()) item { Text(t("No languages found"),Modifier.padding(16.dp)) }
                    items(results,key={ it.tag }) { lang ->
                        Row(Modifier.fillMaxWidth().clickable { choose(lang.tag) }.padding(vertical=12.dp,horizontal=6.dp),
                            verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(lang.name,style=MaterialTheme.typography.titleMedium)
                                val english=lang.locale.getDisplayName(Locale.ENGLISH)
                                if (lang.name!=english) Text(english,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (lang.tag==selected) Icon(Icons.Default.Check,t("Selected"),tint=MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
