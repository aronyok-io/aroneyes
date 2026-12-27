package io.aronyok.aroneyes

import java.util.Locale

data class AppLanguage(val tag:String,val ocr:String,val name:String) {
    val locale: Locale get()=Locale.forLanguageTag(tag)
    fun matches(query:String):Boolean {
        val term=folded(query)
        val aliases=when(tag) { "bn" -> "Bengali Bangla"; "fil" -> "Tagalog Filipino"; "or" -> "Oriya Odia"; "fa" -> "Farsi Persian"; "my" -> "Burmese Myanmar"; else -> "" }
        return listOf(name,tag,ocr,aliases,locale.getDisplayName(Locale.ENGLISH)).any { folded(it).contains(term) }
    }
}

val supported=listOf(
    AppLanguage("en","eng","English"),
    AppLanguage("bn","ben","বাংলা"),
    AppLanguage("hi","hin","हिन्दी"),
    AppLanguage("es","spa","Español"),
    AppLanguage("fr","fra","Français"),
    AppLanguage("ar","ara","العربية"),
    AppLanguage("pt","por","Português"),
    AppLanguage("de","deu","Deutsch"),
    AppLanguage("ru","rus","Русский"),
    AppLanguage("zh-Hans","chi_sim","简体中文"),
    AppLanguage("zh-Hant","chi_tra","繁體中文"),
    AppLanguage("ja","jpn","日本語"),
    AppLanguage("ko","kor","한국어"),
    AppLanguage("it","ita","Italiano"),
    AppLanguage("tr","tur","Türkçe"),
    AppLanguage("id","ind","Bahasa Indonesia"),
    AppLanguage("ur","urd","اردو"),
    AppLanguage("ta","tam","தமிழ்"),
    AppLanguage("te","tel","తెలుగు"),
    AppLanguage("mr","mar","मराठी"),
    AppLanguage("gu","guj","ગુજરાતી"),
    AppLanguage("kn","kan","ಕನ್ನಡ"),
    AppLanguage("ml","mal","മലയാളം"),
    AppLanguage("pa","pan","ਪੰਜਾਬੀ"),
    AppLanguage("or","ori","ଓଡ଼ିଆ"),
    AppLanguage("as","asm","অসমীয়া"),
    AppLanguage("ne","nep","नेपाली"),
    AppLanguage("si","sin","සිංහල"),
    AppLanguage("fil","fil","Filipino"),
    AppLanguage("vi","vie","Tiếng Việt"),
    AppLanguage("th","tha","ไทย"),
    AppLanguage("ms","msa","Bahasa Melayu"),
    AppLanguage("fa","fas","فارسی"),
    AppLanguage("he","heb","עברית"),
    AppLanguage("nl","nld","Nederlands"),
    AppLanguage("pl","pol","Polski"),
    AppLanguage("uk","ukr","Українська"),
    AppLanguage("ro","ron","Română"),
    AppLanguage("el","ell","Ελληνικά"),
    AppLanguage("cs","ces","Čeština"),
    AppLanguage("hu","hun","Magyar"),
    AppLanguage("sv","swe","Svenska"),
    AppLanguage("da","dan","Dansk"),
    AppLanguage("fi","fin","Suomi"),
    AppLanguage("nb","nor","Norsk bokmål"),
    AppLanguage("sk","slk","Slovenčina"),
    AppLanguage("bg","bul","Български"),
    AppLanguage("hr","hrv","Hrvatski"),
    AppLanguage("sr","srp","Српски"),
    AppLanguage("sl","slv","Slovenščina"),
    AppLanguage("lt","lit","Lietuvių"),
    AppLanguage("lv","lav","Latviešu"),
    AppLanguage("et","est","Eesti"),
    AppLanguage("ca","cat","Català"),
    AppLanguage("sw","swa","Kiswahili"),
    AppLanguage("af","afr","Afrikaans"),
    AppLanguage("am","amh","አማርኛ"),
    AppLanguage("my","mya","မြန်မာ"),
    AppLanguage("km","khm","ខ្មែរ"),
    AppLanguage("lo","lao","ລາວ"),
    AppLanguage("uz","uzb","Oʻzbekcha"),
    AppLanguage("kk","kaz","Қазақша"),
    AppLanguage("az","aze","Azərbaycanca"),
    AppLanguage("ka","kat","ქართული"),
    AppLanguage("hy","hye","Հայերեն")
)

fun resolveLanguage(device: Locale): AppLanguage {
    val code=when (device.language) {
        "zh" -> if (device.script=="Hant" || (device.script.isEmpty() && device.country in listOf("TW","HK","MO"))) "zh-Hant" else "zh-Hans"
        "iw" -> "he"
        "in" -> "id"
        "tl" -> "fil"
        "no" -> "nb"
        else -> device.language
    }
    return supported.firstOrNull { it.tag==code } ?: supported.first()
}
