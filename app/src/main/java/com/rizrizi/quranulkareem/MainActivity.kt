package com.rizrizi.quranulkareem

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.snapshotFlow
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import java.util.Locale

private val Ink = Color(0xFF071516)
private val Teal = Color(0xFF102A2D)
private val Panel = Color(0x553B696B)
private val Gold = Color(0xFFE7C77A)
private val Cream = Color(0xFFF7F5EE)
private val Muted = Color(0xFFB8C8C8)
private val Glass = Color(0x20E8FFFF)
private val GlassStroke = Color(0x55E8FFFF)
private fun Modifier.glassPanel(radius: androidx.compose.ui.unit.Dp = 18.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    val frost = Brush.linearGradient(listOf(Color(0x42DDFBFA),Color(0x20B7D7D5),Color(0x16FFFFFF)))
    val sheen = Brush.linearGradient(listOf(Color(0x48FFFFFF),Color(0x08FFFFFF),Color(0x20A9D9D1),Color(0x12FFFFFF)))
    val rim = Brush.linearGradient(listOf(Color(0xA6FFFFFF),Color(0x22FFFFFF),Color(0x68E7C77A),Color(0x38FFFFFF)))
    return this.background(frost,shape).background(sheen,shape).border(1.dp,rim,shape)
}
private const val API = "https://api.quran.com/api/v4/"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { QuranApp(this) }
    }
}
private data class Surah(val id:Int,val arabic:String,val name:String,val meaning:String,val count:Int,val place:String)
private data class Ayah(val key:String,val number:Int,val arabic:String,val juz:Int=0,val page:Int=0,val translation:String="",val tafsir:String="")
private data class Source(val id:Int,val name:String,val author:String)
private enum class Tab(val label:String) { Quran("Quran"), Tafseer("Tafseer"), Saved("Saved"), Rewards("Reward Count"), More("More") }

private suspend fun api(path:String):JSONObject = withContext(Dispatchers.IO) {
    val c=URL(API+path).openConnection() as HttpURLConnection
    try {
        c.connectTimeout=12000; c.readTimeout=20000
        c.setRequestProperty("Accept","application/json")
        c.setRequestProperty("User-Agent","Quran-ul-Kareem-Android")
        val stream=if(c.responseCode in 200..299)c.inputStream else c.errorStream
        val body=stream.bufferedReader().use{it.readText()}
        if(c.responseCode !in 200..299) throw IllegalStateException("HTTP "+c.responseCode)
        JSONObject(body)
    } finally { c.disconnect() }
}
private fun JSONObject.arr(vararg names:String):JSONArray {
    names.forEach { optJSONArray(it)?.let { a -> return a } }
    return JSONArray()
}
private fun JSONArray.objs(): List<JSONObject> =(0 until length()).map{getJSONObject(it)}
private fun JSONObject.text(vararg names:String):String {
    names.forEach { n ->
        val v=opt(n)
        if(v is String && v.isNotBlank()) return v
        if(v is JSONObject) {
            val s=v.optString("text").ifBlank{v.optString("name")}
            if(s.isNotBlank()) return s
        }
    }
    return ""
}
private fun day()=SimpleDateFormat("yyyyMMdd",Locale.US).format(Date())
private fun weeklyTotal(prefs:android.content.SharedPreferences,prefix:String):Int {
    val cal=Calendar.getInstance()
    return (0..6).sumOf { offset ->
        cal.time=Date()
        cal.add(Calendar.DAY_OF_YEAR,-offset)
        prefs.getInt(prefix+SimpleDateFormat("yyyyMMdd",Locale.US).format(cal.time),0)
    }
}
private fun currentStreak(prefs:android.content.SharedPreferences):Int {
    val days=prefs.getStringSet("active_days",HashSet<String>())?.toSet()?:emptySet()
    val cal=Calendar.getInstance()
    var count=0
    while(days.contains(SimpleDateFormat("yyyyMMdd",Locale.US).format(cal.time)) && count<366) {
        count++
        cal.add(Calendar.DAY_OF_YEAR,-1)
    }
    return count
}
private fun arabicLetters(s:String)=s.count {
    Character.UnicodeScript.of(it.code)==Character.UnicodeScript.ARABIC &&
        Character.getType(it)!=Character.NON_SPACING_MARK.toInt() &&
        Character.getType(it)!=Character.COMBINING_SPACING_MARK.toInt() &&
        Character.getType(it)!=Character.ENCLOSING_MARK.toInt()
}
private fun arabicWords(s:String)=s.trim().split(Regex("\\s+")).count { w -> w.any { Character.UnicodeScript.of(it.code)==Character.UnicodeScript.ARABIC && Character.isLetter(it) } }
private fun plainText(s:String)=android.text.Html.fromHtml(s,android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()

@Composable
private fun QuranApp(context:Context) {
    val prefs=remember{context.getSharedPreferences("quran_kareem",Context.MODE_PRIVATE)}
    val scope= rememberCoroutineScope()
    var tab by remember{mutableStateOf(Tab.Quran)}
    var surahs by remember{mutableStateOf(emptyList<Surah>())}
    var selected by remember{mutableStateOf<Surah?>(null)}
    var juz by remember{mutableIntStateOf(0)}
    var ayahs by remember{mutableStateOf(emptyList<Ayah>())}
    var loading by remember{mutableStateOf(false)}
    var error by remember{mutableStateOf("")}
    var query by remember{mutableStateOf("")}
    var results by remember{mutableStateOf(emptyList<Ayah>())}
    var bookmarks by remember{mutableStateOf(prefs.getStringSet("bookmarks",HashSet<String>())!!.toSet())}
    var readKeys by remember{mutableStateOf(prefs.getStringSet("read",HashSet<String>())!!.toSet())}
    var todayKeys by remember{mutableStateOf(prefs.getStringSet("today_"+day(),HashSet<String>())!!.toSet())}
    var notes by remember{mutableStateOf(prefs.getString("notes","{}")!!)}
    var noteKey by remember{mutableStateOf<String?>(null)}
    var translationSources by remember{mutableStateOf(emptyList<Source>())}
    var tafsirSources by remember{mutableStateOf(emptyList<Source>())}
    var translation by remember{mutableStateOf<Source?>(null)}
    var tafsir by remember{mutableStateOf<Source?>(null)}
    var todayWords by remember{mutableIntStateOf(prefs.getInt("tw_"+day(),0))}
    var todayLetters by remember{mutableIntStateOf(prefs.getInt("tl_"+day(),0))}
    var totalWords by remember{mutableIntStateOf(prefs.getInt("words",0))}
    var totalLetters by remember{mutableIntStateOf(prefs.getInt("letters",0))}
    var totalAyahs by remember{mutableIntStateOf(prefs.getInt("ayahs",0))}
    var goal by remember{mutableIntStateOf(prefs.getInt("goal",20))}
    var lastRead by remember{mutableStateOf(prefs.getString("last","1:1")!!)}
    var player by remember{mutableStateOf<MediaPlayer?>(null)}
    var audioMessage by remember{mutableStateOf("")}
    var isPlaying by remember{mutableStateOf(false)}

    fun markRead(a:Ayah) {
        if(!todayKeys.contains(a.key)) {
            val w=arabicWords(a.arabic); val l=arabicLetters(a.arabic)
            todayWords+=w; todayLetters+=l; todayKeys=todayKeys+a.key
            val active=prefs.getStringSet("active_days",HashSet<String>())?.toMutableSet()?:mutableSetOf()
            active.add(day())
            prefs.edit().putStringSet("active_days",active).putStringSet("today_"+day(),todayKeys).putInt("tw_"+day(),todayWords).putInt("tl_"+day(),todayLetters).apply()
        }
        if(!readKeys.contains(a.key)) {
            totalWords+=arabicWords(a.arabic); totalLetters+=arabicLetters(a.arabic); totalAyahs++
            readKeys=readKeys+a.key
            prefs.edit().putStringSet("read",readKeys).putInt("words",totalWords).putInt("letters",totalLetters).putInt("ayahs",totalAyahs).apply()
        }
        lastRead=a.key; prefs.edit().putString("last",lastRead).apply()
    }
    suspend fun loadSurahs() {
        loading=true; error=""
        try {
            val arr=api("chapters?language=en").getJSONArray("chapters")
            surahs=arr.objs().map { s ->
                Surah(s.optInt("id"),s.optString("name_arabic"),s.optString("name_simple"),
                    s.optJSONObject("translated_name")?.optString("name").orEmpty(),s.optInt("verses_count"),s.optString("revelation_place"))
            }
        } catch(_:Exception) { error="Surah list unavailable. Check your internet connection." }
        loading=false
    }
    suspend fun loadSources() {
        try {
            translationSources=api("resources/translations?language=ur").arr("translations").objs().mapNotNull {
                Source(it.optInt("id"),it.text("name"),it.optString("author_name"))
            }.filter{it.id>0 && (it.name+" "+it.author).contains(Regex("Mahmood|Mahmud|Mehmood",RegexOption.IGNORE_CASE))}
        } catch(_:Exception) { }
        val tafsirCatalogue=mutableListOf<Source>()
        try {
            tafsirCatalogue+=api("resources/tafsirs?language=ur").arr("tafsirs").objs().mapNotNull {
                Source(it.optInt("id"),it.text("name"),it.optString("author_name"))
            }.filter{it.id>0 && (it.name+" "+it.author).contains(Regex("Usmani|Usman|Thanwi|Thanvi|Ashraf Ali",RegexOption.IGNORE_CASE))}
        } catch(_:Exception) { }
        tafsirSources=tafsirCatalogue.distinctBy{it.id}
    }
    suspend fun loadChapter(s:Surah) {
        selected=s; juz=0; tab=Tab.Quran; ayahs=emptyList(); loading=true; error=""
        val cache="offline_"+s.id
        try {
            val all=mutableListOf<Ayah>(); var page=1; var pages=1
            do {
                val extras=buildString {
                    translation?.let{append("&translations="+it.id)}
                    tafsir?.let{append("&tafsirs="+it.id)}
                }
                val data=api("verses/by_chapter/"+s.id+"?language=ur&fields=text_uthmani&per_page=50&page="+page+extras)
                data.arr("verses").objs().forEach { v ->
                    all+=Ayah(v.optString("verse_key"),v.optInt("verse_number"),v.text("text_uthmani","text"),
                        v.optInt("juz_number"),v.optInt("page_number"),
                        v.optJSONArray("translations")?.optJSONObject(0)?.text("text")?.let(::plainText).orEmpty(),
                        v.optJSONArray("tafsirs")?.optJSONObject(0)?.text("text")?.let(::plainText).orEmpty())
                }
                pages=data.optJSONObject("pagination")?.optInt("total_pages",1)?:1
                page++
            } while(page<=pages)
            if(all.isEmpty()) throw IllegalStateException("Empty chapter")
            ayahs=all
            prefs.edit().putString(cache,JSONArray().apply{all.forEach{a->put(JSONObject().apply{
                put("k",a.key);put("n",a.number);put("a",a.arabic);put("j",a.juz);put("p",a.page);put("t",a.translation);put("f",a.tafsir)
            })}}.toString()).apply()
        } catch(_:Exception) {
            val saved=prefs.getString(cache,null)
            if(saved!=null) ayahs=runCatching{JSONArray(saved).objs().map{Ayah(it.optString("k"),it.optInt("n"),it.optString("a"),it.optInt("j"),it.optInt("p"),it.optString("t"),it.optString("f"))}}.getOrDefault(emptyList())
            error=if(ayahs.isEmpty())"Could not load chapter. Please retry." else "Offline cached chapter shown."
        }
        loading=false
    }
    suspend fun loadJuz(n:Int) {
        selected=null;juz=n;tab=Tab.Quran;loading=true;error="";ayahs=emptyList()
        try {
            val all=mutableListOf<Ayah>();var page=1;var pages=1
            do {
                val extras=buildString {
                    translation?.let{append("&translations="+it.id)}
                    tafsir?.let{append("&tafsirs="+it.id)}
                }
                val d=api("verses/by_juz/"+n+"?language=ur&fields=text_uthmani&per_page=50&page="+page+extras)
                d.arr("verses").objs().forEach{v->all+=Ayah(v.optString("verse_key"),v.optInt("verse_number"),v.text("text_uthmani","text"),v.optInt("juz_number",n),v.optInt("page_number"),
                    v.optJSONArray("translations")?.optJSONObject(0)?.text("text")?.let(::plainText).orEmpty(),
                    v.optJSONArray("tafsirs")?.optJSONObject(0)?.text("text")?.let(::plainText).orEmpty())}
                pages=d.optJSONObject("pagination")?.optInt("total_pages",1)?:1;page++
            }while(page<=pages)
            ayahs=all;if(all.isEmpty())throw IllegalStateException("No verses returned for this Juz.")
        }catch(_:Exception){error="Juz is temporarily unavailable. Try a Surah reader."}
        loading=false
    }
    suspend fun search(term:String) {
        if(term.isBlank()){results=emptyList();return}
        loading=true
        try {
            val d=api("search?q="+URLEncoder.encode(term,"UTF-8")+"&size=25&page=1&language=en")
            val hits=d.optJSONArray("search") ?: d.optJSONObject("search")?.optJSONArray("results") ?: d.optJSONArray("results") ?: JSONArray()
            results=hits.objs().map{v->Ayah(v.optString("verse_key"),v.optInt("verse_number"),v.text("text","text_uthmani"),v.optInt("juz_number"),v.optInt("page_number"),v.text("translation"))}
            error=if(results.isEmpty())"No results found." else ""
        }catch(_:Exception){error="Search is unavailable right now."}
        loading=false
    }
    LaunchedEffect(Unit){loadSurahs();loadSources()}
    LaunchedEffect(tab, translation, tafsir) {
        if(tab==Tab.Quran && ayahs.isNotEmpty()) {
            selected?.let { loadChapter(it) } ?: if(juz>0) loadJuz(juz) else Unit
        }
    }
    DisposableEffect(Unit){onDispose{runCatching{player?.release()}}}

    MaterialTheme(colorScheme=darkColorScheme(primary=Gold,onPrimary=Ink,background=Ink,surface=Teal,onSurface=Cream,secondary=Muted)) {
        Scaffold(containerColor=Ink,bottomBar={
            NavigationBar(modifier=Modifier.fillMaxWidth().glassPanel(24.dp),containerColor=Color(0xB80B1D21),tonalElevation=0.dp){
                Tab.entries.filter{it!=Tab.Saved}.forEach{t->
                    val icon=when(t){Tab.Quran->Icons.Rounded.MenuBook;Tab.Tafseer->Icons.Rounded.AutoStories;Tab.Saved->Icons.Rounded.Bookmarks;Tab.Rewards->Icons.Rounded.Stars;Tab.More->Icons.Rounded.GridView}
                    NavigationBarItem(selected=tab==t,onClick={tab=t},icon={Icon(icon,t.label)},label={Text(t.label,fontSize=9.sp)},
                        colors=NavigationBarItemDefaults.colors(selectedIconColor=Gold,selectedTextColor=Gold,unselectedIconColor=Muted,unselectedTextColor=Muted,indicatorColor=Panel))
                }
            }
        }){pad->
            when(tab){
                Tab.Quran->if(selected!=null||juz>0){
                    Reader(Modifier.padding(pad),selected?.name?:("Juz "+juz),ayahs,loading,error,readKeys,bookmarks,translation!=null,tafsir!=null,
                        onBack={selected=null;juz=0;ayahs=emptyList()},
                        onRead={markRead(it)},
                        onBookmark={a->bookmarks=if(bookmarks.contains(a.key))bookmarks-a.key else bookmarks+a.key;prefs.edit().putStringSet("bookmarks",bookmarks).apply()},
                        onPlay={a->scope.launch{
                            audioMessage="Loading recitation…"
                            try {
                                val chapter=a.key.substringBefore(":")
                                val data=api("chapter_recitations/7/"+chapter)
                                val u=data.optJSONObject("audio_file")?.optString("audio_url").orEmpty()
                                if(u.isBlank())throw IllegalStateException("Missing audio")
                                player?.release()
                                player=withContext(Dispatchers.IO){MediaPlayer().apply{setDataSource(if(u.startsWith("http"))u else "https://audio.qurancdn.com/"+u);prepare()}}
                                player?.start();isPlaying=true;audioMessage="Playing Mishary Alafasy"
                            }catch(_:Exception){audioMessage="Audio source unavailable. Try again later."}
                        }},
                        onNote={noteKey=it})
                }else Home(Modifier.padding(pad),surahs,loading,error,query,{query=it},
                    onSurah={scope.launch{loadChapter(it)}},onJuz={scope.launch{loadJuz(it)}},
                    onResume={val id=lastRead.substringBefore(":").toIntOrNull()?:1;surahs.firstOrNull{it.id==id}?.let{s->scope.launch{loadChapter(s)}}},
                    onSearch={scope.launch{search(query)}},results=results,todayWords=todayWords,todayLetters=todayLetters,todayAyahs=todayKeys.size,goal=goal,onResult={a->
                        val id=a.key.substringBefore(":").toIntOrNull()?:1
                        surahs.firstOrNull{it.id==id}?.let{s->scope.launch{loadChapter(s)}}
                    })
                Tab.Tafseer->SourcesScreen(Modifier.padding(pad),translationSources,tafsirSources,translation,tafsir,
                    onTranslation={translation=it},onTafsir={tafsir=it},onOpenSource={url->
                        runCatching{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}
                    })
                Tab.Saved->SavedScreen(Modifier.padding(pad),bookmarks,notes,onBack={tab=Tab.More},
                    onOpen={key->val id=key.substringBefore(":").toIntOrNull()?:1;surahs.firstOrNull{it.id==id}?.let{s->scope.launch{loadChapter(s)}}},
                    onRemove={key->bookmarks=bookmarks-key;prefs.edit().putStringSet("bookmarks",bookmarks).apply()})
                Tab.Rewards->Rewards(Modifier.padding(pad),todayWords,todayLetters,totalWords,totalLetters,totalAyahs,todayKeys.size,goal,
                    weeklyTotal(prefs,"tw_"),weeklyTotal(prefs,"tl_"),currentStreak(prefs),
                    onGoal={goal=it;prefs.edit().putInt("goal",it).apply()})
                Tab.More->More(Modifier.padding(pad),audioMessage,isPlaying,onSaved={tab=Tab.Saved},
                    onPause={player?.pause();isPlaying=false;audioMessage="Playback paused."},
                    onClear={prefs.edit().clear().apply();bookmarks=emptySet();readKeys=emptySet();todayKeys=emptySet();notes="{}";totalWords=0;totalLetters=0;totalAyahs=0;todayWords=0;todayLetters=0})
            }
        }
        noteKey?.let{key->
            var value by remember(key){mutableStateOf(runCatching{JSONObject(notes).optString(key)}.getOrDefault(""))}
            AlertDialog(onDismissRequest={noteKey=null},title={Text("Note for "+key)},
                text={OutlinedTextField(value=value,onValueChange={value=it},label={Text("Reflection or note")},minLines=3)},
                confirmButton={TextButton(onClick={val o=runCatching{JSONObject(notes)}.getOrDefault(JSONObject()).put(key,value);notes=o.toString();prefs.edit().putString("notes",notes).apply();noteKey=null}){Text("Save")}},
                dismissButton={TextButton(onClick={noteKey=null}){Text("Cancel")}})
        }
    }
}

@Composable
private fun Home(modifier:Modifier,surahs:List<Surah>,loading:Boolean,error:String,query:String,onQuery:(String)->Unit,
    onSurah:(Surah)->Unit,onJuz:(Int)->Unit,onResume:()->Unit,onSearch:()->Unit,results:List<Ayah>,todayWords:Int,todayLetters:Int,todayAyahs:Int,goal:Int,onResult:(Ayah)->Unit){
    val filtered=surahs.filter{it.name.contains(query,true)||it.arabic.contains(query)||it.id.toString()==query}
    Box(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF183B3D),Color(0xFF0D2529),Ink)))) {
        Box(Modifier.align(Alignment.TopEnd).offset(x=58.dp,y=30.dp).size(190.dp).blur(64.dp).background(Color(0x5574BFB5),CircleShape))
        Box(Modifier.align(Alignment.CenterStart).offset(x=(-85).dp,y=210.dp).size(170.dp).blur(58.dp).background(Color(0x334D8790),CircleShape))
        val filtered=surahs.filter{it.name.contains(query,true)||it.arabic.contains(query)||it.id.toString()==query}
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(start=18.dp,end=18.dp,top=20.dp,bottom=20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
            item{Row(verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                    Text("السلام عليكم",color=Gold,fontSize=16.sp,fontWeight=FontWeight.Medium)
                    Text("Quran ul Kareem",color=Cream,fontSize=29.sp,fontWeight=FontWeight.SemiBold)
                    Text("A peaceful place to read and reflect",color=Muted,fontSize=12.sp)
                }
                Box(Modifier.size(48.dp).glassPanel(17.dp),contentAlignment=Alignment.Center){Icon(Icons.Rounded.MenuBook,null,tint=Gold,modifier=Modifier.size(27.dp))}
            }}
            item{Card(colors=CardDefaults.cardColors(containerColor=Color.Transparent),shape=RoundedCornerShape(26.dp),modifier=Modifier.fillMaxWidth().glassPanel(26.dp).clickable{onResume()}){
                Column(Modifier.padding(19.dp),verticalArrangement=Arrangement.spacedBy(11.dp)){
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Text("TODAY'S READING",color=Gold,fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.6.sp)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Rounded.AutoAwesome,null,tint=Gold.copy(alpha=0.9f),modifier=Modifier.size(17.dp))
                    }
                    Text("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",color=Cream,fontSize=27.sp,lineHeight=48.sp,textAlign=TextAlign.Center,modifier=Modifier.fillMaxWidth())
                    Text("Begin with the remembrance of Allah",color=Muted,fontSize=11.sp,textAlign=TextAlign.Center,modifier=Modifier.fillMaxWidth())
                    HorizontalDivider(color=Color(0x38FFFFFF))
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){
                            Text("Your daily journey",color=Cream,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                            Text("$todayAyahs of $goal Ayahs read",color=Muted,fontSize=11.sp)
                        }
                        Text("${(todayAyahs.toFloat()/goal.coerceAtLeast(1)*100).toInt().coerceIn(0,100)}%",color=Gold,fontSize=23.sp,fontWeight=FontWeight.Bold)
                    }
                    LinearProgressIndicator(progress={(todayAyahs.toFloat()/goal.coerceAtLeast(1)).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(6.dp),color=Gold,trackColor=Color(0x33FFFFFF))
                    Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){
                        Column(Modifier.weight(1f).glassPanel(14.dp).padding(11.dp)){
                            Text(todayWords.toString(),color=Cream,fontSize=20.sp,fontWeight=FontWeight.SemiBold)
                            Text("Words read today",color=Muted,fontSize=10.sp)
                        }
                        Column(Modifier.weight(1f).glassPanel(14.dp).padding(11.dp)){
                            Text(todayLetters.toString(),color=Cream,fontSize=20.sp,fontWeight=FontWeight.SemiBold)
                            Text("Letters read today",color=Muted,fontSize=10.sp)
                        }
                    }
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Text("Continue reading",color=Gold,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Rounded.ArrowForward,null,tint=Gold)
                    }
                }
            }}
            item{Text("Find your next Ayah",color=Cream,fontSize=18.sp,fontWeight=FontWeight.SemiBold)}
            item{OutlinedTextField(value=query,onValueChange=onQuery,modifier=Modifier.fillMaxWidth().glassPanel(17.dp),placeholder={Text("Search Surah or Quran text",color=Muted)},leadingIcon={Icon(Icons.Rounded.Search,null,tint=Gold)},singleLine=true,colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Gold,unfocusedBorderColor=GlassStroke,focusedTextColor=Cream,unfocusedTextColor=Cream,cursorColor=Gold,focusedContainerColor=Color(0x24182D31),unfocusedContainerColor=Color(0x24182D31)))}
            item{Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){
                Button(onClick=onSearch,modifier=Modifier.weight(1f).height(48.dp),shape=RoundedCornerShape(15.dp),colors=ButtonDefaults.buttonColors(containerColor=Gold,contentColor=Ink)){Icon(Icons.Rounded.Search,null);Spacer(Modifier.width(5.dp));Text("Search Quran")}
                OutlinedButton(onClick=onResume,modifier=Modifier.weight(1f).height(48.dp),shape=RoundedCornerShape(15.dp),colors=ButtonDefaults.outlinedButtonColors(contentColor=Cream)){Icon(Icons.Rounded.PlayArrow,null);Text("Continue")}
            }}
            if(loading)item{LinearProgressIndicator(Modifier.fillMaxWidth(),color=Gold,trackColor=Color(0x33FFFFFF))}
            if(error.isNotBlank())item{Text(error,color=Gold,fontSize=12.sp)}
            if(results.isNotEmpty()){
                item{Text("Search results",color=Cream,fontSize=18.sp,fontWeight=FontWeight.SemiBold)}
                items(results,key={"r_"+it.key}){a->Column(Modifier.fillMaxWidth().glassPanel(16.dp).clickable{onResult(a)}.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Text(a.key,color=Gold,fontWeight=FontWeight.Bold);Text(a.arabic,color=Cream,fontSize=23.sp,textAlign=TextAlign.End,modifier=Modifier.fillMaxWidth())
                    if(a.translation.isNotBlank())Text(a.translation,color=Muted,fontSize=12.sp)
                }}
            }
            item{Row(verticalAlignment=Alignment.CenterVertically){Text("Browse by Juz",color=Cream,fontSize=19.sp,fontWeight=FontWeight.SemiBold);Spacer(Modifier.weight(1f));Text("30 parts",color=Muted,fontSize=11.sp)}}
            item{Column(verticalArrangement=Arrangement.spacedBy(8.dp)){(1..30 step 2).forEach{n->Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                listOf(n,n+1).forEach{j->if(j<=30)Row(Modifier.weight(1f).glassPanel(14.dp).clickable{onJuz(j)}.padding(horizontal=13.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
                    Text(j.toString().padStart(2,'0'),color=Gold,fontSize=13.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.width(9.dp));Text("Juz $j",color=Cream,fontSize=12.sp,fontWeight=FontWeight.Medium)
                }}
            }}}}
            item{Row(verticalAlignment=Alignment.CenterVertically){Text("All 114 Surahs",color=Cream,fontSize=19.sp,fontWeight=FontWeight.SemiBold);Spacer(Modifier.weight(1f));Text("${filtered.size} shown",color=Muted,fontSize=11.sp)}}
            items(filtered,key={it.id}){s->Row(Modifier.fillMaxWidth().glassPanel(18.dp).clickable{onSurah(s)}.padding(15.dp),verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.size(42.dp).glassPanel(14.dp),contentAlignment=Alignment.Center){Text(s.id.toString().padStart(2,'0'),color=Gold,fontSize=12.sp,fontWeight=FontWeight.Bold)}
                Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                    Text(s.name,color=Cream,fontWeight=FontWeight.SemiBold,fontSize=14.sp);Text(s.count.toString()+" Ayahs • "+s.place,color=Muted,fontSize=10.sp)
                    if(s.meaning.isNotBlank())Text(s.meaning,color=Muted,fontSize=11.sp)
                };Text(s.arabic,color=Gold,fontSize=21.sp)
            }}
        }
    }
}

@Composable
private fun Reader(modifier:Modifier,title:String,ayahs:List<Ayah>,loading:Boolean,error:String,read:Set<String>,saved:Set<String>,
    showTranslation:Boolean,showTafsir:Boolean,onBack:()->Unit,onRead:(Ayah)->Unit,onBookmark:(Ayah)->Unit,onPlay:(Ayah)->Unit,onNote:(String)->Unit){
    val listState = rememberLazyListState()
    val currentOnRead by rememberUpdatedState(onRead)
    LaunchedEffect(ayahs, listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            info.visibleItemsInfo.mapNotNull { item ->
                val visible = (minOf(item.offset + item.size, info.viewportEndOffset) - maxOf(item.offset, info.viewportStartOffset)).coerceAtLeast(0)
                val threshold = (item.size * 0.45f).toInt().coerceAtLeast(1)
                if (visible >= threshold) ayahs.getOrNull(item.index)?.key else null
            }.distinct()
        }.distinctUntilChanged().collect { visibleKeys ->
            visibleKeys.forEach { key -> ayahs.firstOrNull { it.key == key }?.let(currentOnRead) }
        }
    }
    Box(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF24484A),Color(0xFF13272C),Ink)))){
        Box(Modifier.align(Alignment.TopEnd).offset(x=48.dp,y=34.dp).size(180.dp).blur(58.dp).background(Color(0x5576C9C0),CircleShape))
        Box(Modifier.align(Alignment.CenterStart).offset(x=(-70).dp,y=90.dp).size(150.dp).blur(54.dp).background(Color(0x334C8A99),CircleShape))
        Column(Modifier.fillMaxSize()){
        Row(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton(onClick=onBack){Icon(Icons.Rounded.ArrowBack,"Back",tint=Gold)}
            Text(title,color=Cream,fontSize=19.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
            Text(ayahs.size.toString()+" ayahs",color=Muted,fontSize=11.sp)
        }
        if(showTranslation) Text("Arabic text with selected Urdu translation beneath each Ayah",color=Muted,fontSize=10.sp,modifier=Modifier.padding(start=18.dp,bottom=5.dp))
        if(loading)LinearProgressIndicator(Modifier.fillMaxWidth(),color=Gold)
        if(error.isNotBlank())Text(error,color=Gold,fontSize=12.sp,modifier=Modifier.padding(horizontal=15.dp))
        LazyColumn(state=listState,contentPadding=PaddingValues(15.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            items(ayahs, key = { it.key }){a->Card(modifier=Modifier.fillMaxWidth().glassPanel(18.dp),colors=CardDefaults.cardColors(containerColor=Color.Transparent),shape=RoundedCornerShape(17.dp)){
                Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Text(a.key,color=Gold,fontWeight=FontWeight.SemiBold);if(a.juz>0)Text(" • Juz "+a.juz,color=Muted,fontSize=10.sp)
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick={onBookmark(a)}){Icon(if(saved.contains(a.key))Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,"Bookmark",tint=Gold)}
                        IconButton(onClick={onRead(a)}){Icon(if(read.contains(a.key))Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,"Mark read",tint=Gold)}
                        IconButton(onClick={onPlay(a)}){Icon(Icons.Rounded.PlayArrow,"Play Surah recitation",tint=Gold)}
                        IconButton(onClick={onNote(a.key)}){Icon(Icons.Rounded.EditNote,"Note",tint=Gold)}
                    }
                    Text(a.arabic,color=Cream,fontSize=27.sp,lineHeight=49.sp,textAlign=TextAlign.End,modifier=Modifier.fillMaxWidth())
                    if(showTranslation)Text(a.translation.ifBlank{"The selected source has no verse-level text available for this Ayah."},color=Cream.copy(alpha=0.88f),fontSize=15.sp,lineHeight=26.sp)
                    if(showTafsir)Text(a.tafsir.ifBlank{"The selected Tafseer has no verse-level text available for this Ayah."},color=Gold.copy(alpha=0.92f),fontSize=13.sp,lineHeight=22.sp)
                    Text(if(read.contains(a.key))"Counted as read" else "Scroll this Ayah into view to count it as read",color=Muted,fontSize=10.sp)
                }
            }}
        }
        }
    }
}

@Composable
private fun SourcesScreen(modifier:Modifier,translations:List<Source>,tafsirs:List<Source>,translation:Source?,tafsir:Source?,
    onTranslation:(Source?)->Unit,onTafsir:(Source?)->Unit,onOpenSource:(String)->Unit){
    LazyColumn(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF24484A),Color(0xFF13272C),Ink))),contentPadding=PaddingValues(19.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        item{Text("مطالعہ قرآن",color=Cream,fontSize=27.sp,fontWeight=FontWeight.SemiBold)
            Text("Arabic Quran • Urdu Deobandi translation & tafseer only",color=Muted,fontSize=12.sp)}
        item{Text("Urdu Deobandi translation",color=Gold,fontSize=17.sp,fontWeight=FontWeight.SemiBold)}
        if(translations.isEmpty()) item{Text("Sheikh-ul-Hind — Maulana Mahmood Hasan: exact digital edition not yet available from the connected catalogue. No other translator is substituted.",color=Muted,fontSize=12.sp)}
        items(translations){source->SourceItem(source.name+" — "+source.author,translation?.id==source.id){onTranslation(source)}}
        item{Text("Urdu Deobandi Tafseer",color=Gold,fontSize=17.sp,fontWeight=FontWeight.SemiBold)}
        if(tafsirs.isEmpty()) item{Text("Tafsir Usmani — Maulana Shabbir Ahmad Usmani and Bayan-ul-Quran — Maulana Ashraf Ali Thanwi are the only requested works. Their searchable verse-by-verse editions are not yet confirmed in the connected catalogue.",color=Muted,fontSize=12.sp)}
        items(tafsirs){source->SourceItem(source.name+" — "+source.author,tafsir?.id==source.id){onTafsir(source)}}
        item{Text("Verified online editions",color=Gold,fontSize=18.sp,fontWeight=FontWeight.SemiBold)}
        item{SourceLink("Sheikh-ul-Hind — Urdu translation","Noor-e-Hidayat PDF • Maulana Mahmood-ul-Hassan","https://www.noorehidayat.org/index.php?c=quran_mehmoodulhassan_nh.pdf&p=cnt",onOpenSource)}
        item{SourceLink("Tafsir-e-Usmani — Urdu","Noor-e-Hidayat PDF • Translation: Maulana Mahmood-ul-Hassan; Tafseer: Allama Shabbir Ahmad Usmani","https://www.noorehidayat.org/index.php?c=tafseereusmani_nh.pdf&p=cnt",onOpenSource)}
        item{SourceLink("Noor-e-Hidayat source library","Official page listing the Urdu translation and Tafsir-e-Usmani downloads","https://www.noorehidayat.org/index.php?p=PDFQuran",onOpenSource)}
        item{SourceLink("Bayan-ul-Quran — complete book","Maulana Ashraf Ali Thanvi • complete Urdu edition","https://archive.org/download/BayanUlQuranurdu-MoulanaAshrafAliThanviRh.a/Bayan-ul-Quran.pdf",onOpenSource)}
        item{SourceLink("Bayan-ul-Quran — volume downloads","Online Mufti library • separate volumes and online reading","https://onlinemufti.org/tafseer-books/",onOpenSource)}
        item{Text("These are external source editions, not yet imported into the app's verse database. Scanned book pages are not presented as verified ayah-aligned text. Only Arabic Quran and the named Urdu Deobandi works are supported; no substitute translation or tafseer is used.",color=Muted,fontSize=12.sp,lineHeight=18.sp)}
    }
}
@Composable
private fun SourceLink(title:String,subtitle:String,url:String,onOpen:(String)->Unit){
    Card(colors=CardDefaults.cardColors(containerColor=Color.Transparent),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth().glassPanel(16.dp).clickable{onOpen(url)}){
        Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text(title,color=Cream,fontWeight=FontWeight.SemiBold,fontSize=14.sp)
                Text(subtitle,color=Muted,fontSize=11.sp,lineHeight=16.sp)
            }
            Icon(Icons.Rounded.OpenInNew,"Open source",tint=Gold)
        }
    }
}
@Composable
private fun SourceItem(name:String,selected:Boolean,onClick:()->Unit){
    Row(Modifier.fillMaxWidth().glassPanel(14.dp).clickable{onClick()}.padding(13.dp),verticalAlignment=Alignment.CenterVertically){
        Icon(if(selected)Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,null,tint=Gold)
        Spacer(Modifier.width(10.dp));Text(name,color=Cream,fontSize=13.sp,modifier=Modifier.weight(1f))
    }
}

@Composable
private fun SavedScreen(modifier:Modifier,bookmarks:Set<String>,notes:String,onBack:()->Unit,onOpen:(String)->Unit,onRemove:(String)->Unit){
    val data=remember(notes){runCatching{JSONObject(notes)}.getOrDefault(JSONObject())}
    val keys=remember(bookmarks,notes){(bookmarks+(0 until data.length()).mapNotNull{data.names()?.optString(it)}).distinct().sorted()}
    LazyColumn(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF24484A),Color(0xFF13272C),Ink))),contentPadding=PaddingValues(19.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        item{Row(verticalAlignment=Alignment.CenterVertically){IconButton(onClick=onBack){Icon(Icons.Rounded.ArrowBack,"Back",tint=Gold)};Column{Text("Saved Ayahs",color=Cream,fontSize=26.sp,fontWeight=FontWeight.SemiBold);Text("Bookmarks and personal notes",color=Muted,fontSize=13.sp)}}}
        if(keys.isEmpty())item{Text("No saved Ayahs yet. Use the bookmark or note controls in the reader.",color=Muted)}
        items(keys){key->Row(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(13.dp)).padding(12.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f).clickable{onOpen(key)}){Text(key,color=Gold,fontWeight=FontWeight.Bold);Text(data.optString(key),color=Muted,fontSize=12.sp,maxLines=2)}
            IconButton(onClick={onOpen(key)}){Icon(Icons.Rounded.OpenInNew,"Open",tint=Gold)}
            IconButton(onClick={onRemove(key)}){Icon(Icons.Rounded.BookmarkRemove,"Remove bookmark",tint=Muted)}
        }}
    }
}

@Composable
private fun Rewards(modifier:Modifier,todayWords:Int,todayLetters:Int,words:Int,letters:Int,ayahs:Int,todayCount:Int,goal:Int,weekWords:Int,weekLetters:Int,streak:Int,onGoal:(Int)->Unit){
    LazyColumn(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF24484A),Color(0xFF13272C),Ink))),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(13.dp)){
        item{Text("Reward Count",color=Cream,fontSize=27.sp,fontWeight=FontWeight.SemiBold);Text("Your Quran reading record",color=Muted)}
        item{Card(colors=CardDefaults.cardColors(containerColor=Color.Transparent),shape=RoundedCornerShape(21.dp),modifier=Modifier.fillMaxWidth().glassPanel(21.dp)){Column(Modifier.fillMaxWidth().padding(19.dp)){
            Text("ESTIMATED LETTER COUNT",color=Gold,fontSize=11.sp,letterSpacing=1.sp);Text(letters.toString(),color=Cream,fontSize=42.sp,fontWeight=FontWeight.Bold)
            Text("Lifetime Arabic letters in Ayahs marked read",color=Muted,fontSize=12.sp)
        }}}
        item{Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){Metric(todayWords.toString(),"Today's words",Modifier.weight(1f));Metric(todayLetters.toString(),"Today's letters",Modifier.weight(1f))}}
        item{Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){Metric(words.toString(),"Lifetime words",Modifier.weight(1f));Metric(ayahs.toString(),"Lifetime Ayahs",Modifier.weight(1f))}}
        item{Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){Metric(weekWords.toString(),"7-day words",Modifier.weight(1f));Metric(weekLetters.toString(),"7-day letters",Modifier.weight(1f))}}
        item{Metric(streak.toString()+" days","Current reading streak",Modifier.fillMaxWidth())}
        item{Text("Daily goal: "+todayCount+" / "+goal+" Ayahs",color=Cream,fontWeight=FontWeight.SemiBold)}
        item{LinearProgressIndicator(progress={(todayCount.toFloat()/goal.coerceAtLeast(1)).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=Gold)}
        item{Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){listOf(10,20,40,60).forEach{g->FilterChip(selected=goal==g,onClick={onGoal(g)},label={Text(g.toString()+"/day")})}}}
        item{Text("Counts are based on Arabic script letters after excluding combining marks. Today counts each Ayah once; lifetime counts unique Ayahs. Weekly totals are calculated from the last seven local calendar days. Streaks count consecutive calendar days with at least one Ayah marked read.",color=Muted,fontSize=12.sp,lineHeight=19.sp)}
        item{Text("This is an informational estimate, not a guaranteed tally of divine reward. Actual reward is with Allah.",color=Gold,fontSize=12.sp,lineHeight=19.sp)}
    }
}
@Composable
private fun Metric(value:String,label:String,modifier:Modifier){
    Card(modifier.then(Modifier.glassPanel(16.dp)),colors=CardDefaults.cardColors(containerColor=Color.Transparent),shape=RoundedCornerShape(16.dp)){
        Column(Modifier.padding(14.dp)){Text(value,color=Gold,fontSize=24.sp,fontWeight=FontWeight.SemiBold);Text(label,color=Muted,fontSize=11.sp)}
    }
}
@Composable
private fun More(modifier:Modifier,audio:String,playing:Boolean,onSaved:()->Unit,onPause:()->Unit,onClear:()->Unit){
    Column(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF24484A),Color(0xFF13272C),Ink))).padding(21.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        Text("More",color=Cream,fontSize=27.sp,fontWeight=FontWeight.SemiBold)
        Card(colors=CardDefaults.cardColors(containerColor=Color.Transparent),modifier=Modifier.fillMaxWidth().glassPanel(17.dp).clickable{onSaved()},shape=RoundedCornerShape(17.dp)){Row(Modifier.padding(15.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Rounded.Bookmarks,null,tint=Gold);Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text("Bookmarks & notes",color=Cream,fontWeight=FontWeight.SemiBold);Text("Return to your saved Ayahs",color=Muted,fontSize=11.sp)};Icon(Icons.Rounded.ChevronRight,null,tint=Gold)}}
        Card(colors=CardDefaults.cardColors(containerColor=Color(0xB51D3B40)),shape=RoundedCornerShape(18.dp)){
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text("Recitation player",color=Cream,fontWeight=FontWeight.SemiBold)
                Text(audio.ifBlank{"Default reciter: Mishary Rashid Alafasy"},color=Muted,fontSize=12.sp)
                OutlinedButton(onClick=onPause,enabled=playing){Icon(Icons.Rounded.Pause,null);Text("Pause")}
            }
        }
        Text("Arabic chapters are cached on this device after successful loading. Bookmarks, notes and reading totals are stored locally.",color=Muted,fontSize=12.sp,lineHeight=19.sp)
        Text("Cloud backup, audio downloads and notification controls are planned for a later release. Release signing is configured through private GitHub Actions secrets.",color=Muted,fontSize=12.sp,lineHeight=19.sp)
        OutlinedButton(onClick=onClear,colors=ButtonDefaults.outlinedButtonColors(contentColor=Gold)){Icon(Icons.Rounded.DeleteOutline,null);Text("Clear local reading data")}
    }
}
