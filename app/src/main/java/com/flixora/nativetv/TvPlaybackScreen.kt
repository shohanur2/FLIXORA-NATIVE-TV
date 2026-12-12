package com.flixora.nativetv

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Rational
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.flixora.nativetv.data.SparkBoxCoreRepository
import com.flixora.nativetv.data.TvMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Locale

private val TvPlayerRoboto = FontFamily(Font(R.font.roboto_variable, FontWeight.Normal))
private val TvPlayerGold = Color(0xFFD6AD55)
private val TvPlayerGoldShine = Brush.linearGradient(listOf(Color(0xFF8A5A12), Color(0xFFFFE9A3), Color(0xFFD6AD55), Color(0xFFFFF4C8), Color(0xFF9B6B18)))
private val TvPlayerMuted = Color(0xFF9A9A9A)
private const val TV_PLAYER_ERROR = "FLIXORA\nWe couldn't load this video right now.\nPlease try again in a moment."

internal data class TvPlayerStream(val label:String,val url:String,val kind:String,val headers:Map<String,String>,val language:String="",val quality:String="")
internal data class TvPlayerSubtitle(val label:String,val url:String,val language:String="")

private fun tvLanguage(raw:String,fallback:String=""):String {
    val names=mapOf(
        "hi" to "Hindi","hin" to "Hindi","hindi" to "Hindi",
        "bn" to "Bangla","ben" to "Bangla","bangla" to "Bangla","bengali" to "Bangla","বাংলা" to "Bangla",
        "en" to "English","eng" to "English","english" to "English",
        "ur" to "Urdu","urd" to "Urdu","urdu" to "Urdu",
        "ko" to "Korean","kor" to "Korean","korean" to "Korean",
        "ja" to "Japanese","jpn" to "Japanese","japanese" to "Japanese",
        "zh" to "Chinese","zho" to "Chinese","chi" to "Chinese","chinese" to "Chinese",
        "ta" to "Tamil","tam" to "Tamil","tamil" to "Tamil",
        "te" to "Telugu","tel" to "Telugu","telugu" to "Telugu",
        "ar" to "Arabic","ara" to "Arabic","arabic" to "Arabic",
        "es" to "Spanish","spa" to "Spanish","spanish" to "Spanish",
        "fr" to "French","fra" to "French","french" to "French",
        "de" to "German","deu" to "German","ger" to "German","german" to "German",
        "pt" to "Portuguese","por" to "Portuguese","portuguese" to "Portuguese",
        "ru" to "Russian","rus" to "Russian","russian" to "Russian",
        "tr" to "Turkish","tur" to "Turkish","turkish" to "Turkish",
        "it" to "Italian","ita" to "Italian","italian" to "Italian",
        "nl" to "Dutch","nld" to "Dutch","dutch" to "Dutch",
        "pl" to "Polish","pol" to "Polish","polish" to "Polish",
        "th" to "Thai","tha" to "Thai","thai" to "Thai",
        "id" to "Indonesian","ind" to "Indonesian","indonesian" to "Indonesian",
        "ms" to "Malay","msa" to "Malay","malay" to "Malay",
        "fa" to "Persian","fas" to "Persian","persian" to "Persian",
        "kn" to "Kannada","kan" to "Kannada","kannada" to "Kannada",
        "ml" to "Malayalam","mal" to "Malayalam","malayalam" to "Malayalam",
        "vi" to "Vietnamese","vie" to "Vietnamese","vietnamese" to "Vietnamese",
        "tl" to "Filipino","fil" to "Filipino","filipino" to "Filipino",
        "uk" to "Ukrainian","ukr" to "Ukrainian","el" to "Greek","ell" to "Greek",
        "he" to "Hebrew","heb" to "Hebrew","sv" to "Swedish","swe" to "Swedish",
        "no" to "Norwegian","nor" to "Norwegian","da" to "Danish","dan" to "Danish",
        "fi" to "Finnish","fin" to "Finnish","cs" to "Czech","ces" to "Czech",
        "hu" to "Hungarian","hun" to "Hungarian","ro" to "Romanian","ron" to "Romanian",
        "bg" to "Bulgarian","bul" to "Bulgarian","hr" to "Croatian","hrv" to "Croatian",
        "sr" to "Serbian","srp" to "Serbian","sk" to "Slovak","slk" to "Slovak",
        "sl" to "Slovenian","slv" to "Slovenian","et" to "Estonian","est" to "Estonian",
        "lv" to "Latvian","lav" to "Latvian","lt" to "Lithuanian","lit" to "Lithuanian"
    )
    fun resolve(source:String):String? {
        val ignored=setOf("und","unknown","null","n/a","audio","aduio","subtitle","subtitles","track")
        val tokens=source.trim().lowercase(Locale.ROOT).split(Regex("[·•|,/()\\[\\]{}:_\\s-]+"))
        for(rawToken in tokens){
            val token=rawToken.trim('.',':',';','_')
            if(token.isBlank()||token in ignored)continue
            names[token]?.let{return it}
        }
        return null
    }
    return resolve(raw)?:resolve(fallback)?:"Unknown language"
}
private fun tvParseStreams(data:JSONObject):List<TvPlayerStream>{
    val links=data.optJSONArray("links")?:return emptyList()
    return buildList{
        for(i in 0 until links.length()){
            val row=links.optJSONObject(i)?:continue
            val url=row.optString("url");if(!url.startsWith("http"))continue
            val rawHeaders=row.optJSONObject("headers")
            val headers=buildMap{if(rawHeaders!=null){val keys=rawHeaders.keys();while(keys.hasNext()){val k=keys.next();put(k,rawHeaders.optString(k))}}}
            val label=row.optString("label").takeUnless{it=="null"}.orEmpty()
            val rawLang=listOf("language","audioLanguage","audio_language","lang","languageName","language_code").firstNotNullOfOrNull{k->
                when(val v=row.opt(k)){is JSONObject->listOf("name","label","code").firstNotNullOfOrNull{v.optString(it).takeIf{x->x.isNotBlank()&&x!="null"}};null->null;else->v.toString().takeIf{it.isNotBlank()&&it!="null"}}
            }.orEmpty().ifBlank{label.substringBefore(" · ")}
            val quality=listOf("quality","resolution","definition","videoQuality").firstNotNullOfOrNull{row.optString(it).takeIf{x->x.isNotBlank()&&x!="null"}}.orEmpty()
            val normalizedLanguage=if(rawLang.contains("original",true))"Original" else tvLanguage(rawLang).takeUnless{it=="Unknown language"}.orEmpty()
            add(TvPlayerStream(label.ifBlank{url},url,row.optString("kind"),headers,normalizedLanguage,quality.ifBlank{label.substringAfter(" · ","")}))
        }
    }.distinctBy{it.url}
}
private fun tvParseSubtitles(data:JSONObject):List<TvPlayerSubtitle>{
    val rows=data.optJSONArray("subtitles")?:return emptyList()
    return buildList{
        for(i in 0 until rows.length()){
            val row=rows.optJSONObject(i)?:continue
            val url=row.optString("url");if(!url.startsWith("http"))continue
            val raw=listOf("language","lang","languageName","language_name","languageCode","language_code","langCode","lang_code","srclang","iso639","iso639_1").firstNotNullOfOrNull{k->
                when(val v=row.opt(k)){is JSONObject->listOf("name","label","code","iso639").firstNotNullOfOrNull{v.optString(it).takeIf{x->x.isNotBlank()&&x!="null"}};null->null;else->v.toString().takeIf{it.isNotBlank()&&it!="null"}}
            }.orEmpty()
            val label=row.optString("label").takeUnless{it=="null"}.orEmpty()
            val language=listOf(raw,label).firstNotNullOfOrNull{tvLanguage(it).takeIf{x->x!="Unknown language"}}.orEmpty()
            add(TvPlayerSubtitle(label.ifBlank{language.ifBlank{url}},url,language))
        }
    }.distinctBy{it.url}
}
private fun tvAudio(s:TvPlayerStream,fallback:String=""):String {
    val candidates=listOf(s.language,s.label).filter{it.isNotBlank()}
    if(candidates.any{it.contains("original",ignoreCase=true)})return "Original Audio"
    candidates.forEach{candidate->val resolved=tvLanguage(candidate);if(resolved!="Unknown language")return resolved}
    val fallbackName=tvLanguage(fallback)
    return if(fallbackName!="Unknown language")fallbackName else "Audio Track"
}
private fun tvDownloadQualityMatches(stream:TvPlayerStream,quality:String):Boolean{
    val target=Regex("(480|720|1080)",RegexOption.IGNORE_CASE).find(quality)?.groupValues?.get(1)?.toIntOrNull()?:return false
    val source=stream.quality+" "+stream.label+" "+stream.url
    val height=Regex("(?i)(?:^|[^0-9])(480|720|1080)\\s*p?(?:[^0-9]|$)").find(source)?.groupValues?.get(1)?.toIntOrNull()
    return if(stream.url.substringBefore("?").endsWith(".m3u8",true))true else height==target
}
private fun tvQuality(s:TvPlayerStream):String{
    val source=s.quality+" "+s.label+" "+Uri.parse(s.url).lastPathSegment.orEmpty()
    val resolution=Regex("(?i)\\b(2160|1440|1080|720|576|480|360)\\s*p?\\b").find(source)?.groupValues?.getOrNull(1)
    if(resolution!=null)return resolution+"p"
    if(Regex("(?i)\\b4k\\b").containsMatchIn(source))return "2160p"
    return "Auto"
}
private fun tvFormatDownloadBytes(bytes:Long):String=when{bytes>=1024L*1024L->String.format(Locale.US,"%.1f MB",bytes/1024.0/1024.0);bytes>=1024L->String.format(Locale.US,"%.1f KB",bytes/1024.0);else->"$bytes B"}
private fun tvTime(ms:Long):String{val s=ms.coerceAtLeast(0L)/1000L;return String.format(Locale.US,"%02d:%02d:%02d",s/3600L,(s%3600L)/60L,s%60L)}
private fun tvProgressKey(id:String,isSeries:Boolean,season:Int,episode:Int)=id+"_"+(if(isSeries)season else 0)+"_"+(if(isSeries)episode else 0)
private fun tvSubtitleFile(c:Context,id:String,s:Int,e:Int)=File(File(c.filesDir,"flixora_subtitle_cache").apply{mkdirs()},id.hashCode().toString()+"_"+s+"_"+e+".srt")
private fun tvStoreSubtitle(c:Context,id:String,s:Int,e:Int,d:FlixoraSubtitleDocument){val f=tvSubtitleFile(c,id,s,e);f.writeText(d.toSrtText(),Charsets.UTF_8);File(f.parentFile,f.nameWithoutExtension+".lang").writeText(d.language.ifBlank{"und"})}

@OptIn(UnstableApi::class)
@Composable
internal fun TvPlaybackScreen(
    item:TvMediaItem,
    isOnline:Boolean,
    onBack:()->Unit,
    isSaved:Boolean=false,
    onToggleSaved:()->Unit={},
    onOpenDownloads:()->Unit={},
    offlineFilePath:String?=null,
    recommendedItems:List<TvMediaItem> = emptyList(),
    onOpenRecommended:(TvMediaItem)->Unit={}
){
    val context=LocalContext.current;val activity=context as? Activity;val scope=rememberCoroutineScope()
    val playbackScrollState=rememberScrollState()
    var immersiveMode by remember(item.id){mutableStateOf(true)}
    var playerExpanded by remember(item.id){mutableStateOf(false)}
    DisposableEffect(activity,immersiveMode){
        val decor=activity?.window?.decorView
        val previous=decor?.systemUiVisibility?:0
        if(decor!=null)decor.systemUiVisibility=if(immersiveMode)View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY else 0
        onDispose{if(decor!=null)decor.systemUiVisibility=previous}
    }
    val prefs=remember(context){context.getSharedPreferences("flixora_tv_player",Context.MODE_PRIVATE)}
    val subtitlePrefs=remember(context){context.getSharedPreferences("flixora_subtitle_style",Context.MODE_PRIVATE)}
    var detail by remember(item.id){mutableStateOf<JSONObject?>(null)}
    var streams by remember(item.id){mutableStateOf<List<TvPlayerStream>>(emptyList())}
    var subtitles by remember(item.id){mutableStateOf<List<TvPlayerSubtitle>>(emptyList())}
    var seasons by remember(item.id){mutableStateOf<List<Pair<Int,List<Int>>>>(emptyList())}
    var season by remember(item.id){mutableIntStateOf(prefs.getInt(item.id+"_last_season",1).takeIf{it>0}?:1)};var episode by remember(item.id){mutableIntStateOf(prefs.getInt(item.id+"_last_episode",1).takeIf{it>0}?:1)}
    var selectedStream by remember(item.id){mutableStateOf<TvPlayerStream?>(null)}
    var player by remember(item.id){mutableStateOf<ExoPlayer?>(null)};var revision by remember(item.id){mutableIntStateOf(0)}
    var position by remember(item.id){mutableLongStateOf(prefs.getLong(tvProgressKey(item.id,item.isSeries,season,episode),0L))}
    var duration by remember(item.id){mutableLongStateOf(0L)};var playing by remember(item.id){mutableStateOf(true)}
    var seekPreviewPosition by remember(item.id){mutableStateOf<Long?>(null)}
    var seekBarFocused by remember(item.id){mutableStateOf(false)}
    var loading by remember(item.id){mutableStateOf(true)}
    var error by remember(item.id){mutableStateOf<String?>(null)};var networkMessage by remember(item.id){mutableStateOf<String?>(null)}
    var failedUrls by remember(item.id){mutableStateOf<Set<String>>(emptySet())};var retries by remember(item.id){mutableIntStateOf(0)}
    var resolveRequestToken by remember(item.id){mutableIntStateOf(0)}
    var controls by remember(item.id){mutableStateOf(true)};var controlsFocused by remember(item.id){mutableStateOf(false)};var nonce by remember(item.id){mutableIntStateOf(0)};var locked by remember(item.id){mutableStateOf(false)}
    var audioPanel by remember(item.id){mutableStateOf(false)};var qualityPanel by remember(item.id){mutableStateOf(false)}
    var subtitlePanel by remember(item.id){mutableStateOf(false)};var settingsPanel by remember(item.id){mutableStateOf(false)}
    var resourcePanel by remember(item.id){mutableStateOf(false)};var allEpisodesPanel by remember(item.id){mutableStateOf(false)}
    var skipPanel by remember(item.id){mutableStateOf(false)};var styleDialog by remember(item.id){mutableStateOf(false)}
    var speed by remember(item.id){mutableFloatStateOf(1f)};var fit by remember(item.id){mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT)}
    var skipSeconds by remember(item.id){mutableIntStateOf(prefs.getInt("skip_duration_seconds",90).takeIf{it in listOf(30,60,90)}?:90)}
    var selectedSubtitle by remember(item.id){mutableStateOf<String?>(null)}
    var imported by remember(item.id){mutableStateOf<FlixoraSubtitleDocument?>(null)};var importedEnabled by remember(item.id){mutableStateOf(false)}
    var delayMs by remember(item.id){mutableLongStateOf(subtitlePrefs.getLong("delay_ms",0L))}
    var style by remember(item.id){mutableStateOf(FlixoraSubtitleStyle(
        fontSize=subtitlePrefs.getFloat("font_size",20f),textColor=subtitlePrefs.getLong("text_color",0xFFFFFFFF),
        backgroundColor=subtitlePrefs.getLong("background_color",0xFF000000),backgroundOpacity=subtitlePrefs.getFloat("background_opacity",0.24f),
        verticalPosition=subtitlePrefs.getFloat("vertical_position",92f),outline=subtitlePrefs.getFloat("outline",1.5f),shadow=subtitlePrefs.getFloat("shadow",1f)
    ))}
    var providerOptions by remember(item.id){mutableStateOf<List<TvSubtitleOption>>(emptyList())}
    var providerLoading by remember(item.id){mutableStateOf(false)};var providerMessage by remember(item.id){mutableStateOf<String?>(null)};var bilingualEnabled by remember(item.id){mutableStateOf(false)}
    var showDownloadDialog by remember(item.id){mutableStateOf(false)}
    var downloadQuality by remember(item.id){mutableStateOf("720P")}
    var downloadStreamUrl by remember(item.id){mutableStateOf("")}
    var downloadSeason by remember(item.id){mutableIntStateOf(season)}
    var downloadEpisode by remember(item.id){mutableIntStateOf(episode)}
    var downloadEpisodes by remember(item.id){mutableStateOf(setOf(episode))}
    var downloadStreams by remember(item.id){mutableStateOf<List<TvPlayerStream>>(emptyList())}
    var downloadStarting by remember(item.id){mutableStateOf(false)}
    var downloadMetadata by remember(item.id){mutableStateOf<Map<Int,Pair<Long,Long>>>(emptyMap())}
    var downloadMetadataLoading by remember(item.id){mutableStateOf(false)}
    var showInfo by remember(item.id){mutableStateOf(false)}
    val panelOpen=audioPanel||qualityPanel||subtitlePanel||settingsPanel||resourcePanel||allEpisodesPanel||skipPanel||showDownloadDialog
    val latestIsOnline=rememberUpdatedState(isOnline)
    val latestStreams=rememberUpdatedState(streams)
    val latestSelectedStream=rememberUpdatedState(selectedStream)
    val latestDetail=rememberUpdatedState(detail)
    val latestSeason=rememberUpdatedState(season)
    val latestEpisode=rememberUpdatedState(episode)
    val latestPosition=rememberUpdatedState(position)
    val playFocus=remember{FocusRequester()}
    val centerRewindFocus=remember{FocusRequester()}
    val centerForwardFocus=remember{FocusRequester()}
    val seekBarFocus=remember{FocusRequester()}
    val miniPlayFocus=remember{FocusRequester()}
    val previousEpisodeFocus=remember{FocusRequester()}
    val nextEpisodeFocus=remember{FocusRequester()}
    val fitFocus=remember{FocusRequester()}
    val subtitleFocus=remember{FocusRequester()}
    val pipFocus=remember{FocusRequester()}
    val fullscreenFocus=remember{FocusRequester()}
    val topBackFocus=remember{FocusRequester()}
    val topSpeedFocus=remember{FocusRequester()}
    val topAudioFocus=remember{FocusRequester()}
    val topSettingsFocus=remember{FocusRequester()}
    val topQualityFocus=remember{FocusRequester()}
    val addToListFocus=remember{FocusRequester()}
    val shareFocus=remember{FocusRequester()}
    val downloadActionFocus=remember{FocusRequester()}
    val downloadsActionFocus=remember{FocusRequester()}
    val playerSurfaceFocus=remember{FocusRequester()}
    val panelEntryFocus=remember{FocusRequester()}
    val subtitleEntryFocus=remember{FocusRequester()}
    val resourceEntryFocus=remember{FocusRequester()}
    val episodesEntryFocus=remember{FocusRequester()}
    val downloadEntryFocus=remember{FocusRequester()}
    var panelBackFocused by remember{mutableStateOf(false)}
    LaunchedEffect(item.id){delay(300L);runCatching{playFocus.requestFocus()}}
    LaunchedEffect(playerExpanded, controls) {
        if (controls) {
            delay(140L)
            runCatching { playFocus.requestFocus() }
        }
    }
    LaunchedEffect(panelOpen,subtitlePanel){
        if(panelOpen){
            delay(120L)
            runCatching{
                when{
                    subtitlePanel->subtitleEntryFocus.requestFocus()
                    resourcePanel->resourceEntryFocus.requestFocus()
                    allEpisodesPanel->episodesEntryFocus.requestFocus()
                    showDownloadDialog->downloadEntryFocus.requestFocus()
                    else->panelEntryFocus.requestFocus()
                }
            }
        }
    }
    val importer=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{runCatching{
            val bytes=withContext(Dispatchers.IO){context.contentResolver.openInputStream(uri)?.use{it.readBytes()}?:throw IllegalStateException("Could not read subtitle file.")}
            require(bytes.size in 8..(10*1024*1024)){"Subtitle file must be between 8 bytes and 10 MB."}
            val name=uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')?:"Imported subtitle"
            val ext=name.substringAfterLast('.', "").lowercase().ifBlank{"srt"}
            val lang=Regex("(?i)(?:^|[._ -])(en|bn|hi|ur|ar|es|fr|de|pt|ru|ja|ko|zh|tr|it|nl|pl|th|id|ms|fa)(?:[._ -]|$)").find(name)?.groupValues?.getOrNull(1)?.lowercase()?:"und"
            val doc=withContext(Dispatchers.Default){FlixoraSubtitleParser.parse(name,lang,bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF"),ext)}
            imported=doc;importedEnabled=true;selectedSubtitle=null
            withContext(Dispatchers.IO){tvStoreSubtitle(context,item.id,season,episode,doc)}
            Toast.makeText(context,"Subtitle imported: "+doc.name,Toast.LENGTH_SHORT).show()
        }.onFailure{Toast.makeText(context,it.message?:"Could not import subtitle.",Toast.LENGTH_LONG).show()}}
    }
    fun closePanels(){audioPanel=false;qualityPanel=false;subtitlePanel=false;settingsPanel=false;resourcePanel=false;allEpisodesPanel=false;skipPanel=false}
    fun seek(target:Long){val d=player?.duration?.takeIf{it>0L}?:duration;position=if(d>0L)target.coerceIn(0L,d)else target.coerceAtLeast(0L);player?.seekTo(position);controls=true;nonce++}
    fun togglePlay(){player?.let{if(it.isPlaying)it.pause()else it.play()};controls=true;nonce++}
    fun chooseStream(s:TvPlayerStream,resetFailures:Boolean=true){if(resetFailures){failedUrls=emptySet();retries=0};selectedStream=s;revision++;closePanels()}
    suspend fun resolve(s:Int,e:Int,preserve:Boolean=false){
        val requestToken=resolveRequestToken+1
        resolveRequestToken=requestToken
        loading=true;error=null;networkMessage=null
        failedUrls=emptySet();retries=0
        player?.let{old->
            val oldPosition=old.currentPosition.coerceAtLeast(0L)
            val oldDuration=old.duration.coerceAtLeast(0L)
            if(oldDuration>0L)prefs.edit().putLong(tvProgressKey(item.id,item.isSeries,season,episode),oldPosition).apply()
            old.pause()
            old.release()
            player=null
        }
        if(!preserve)position=prefs.getLong(tvProgressKey(item.id,item.isSeries,s,e),0L)
        season=s;episode=e
        try{
            val d=detail?:SparkBoxCoreRepository.playbackDetail(item).also{detail=it}
            val fast=try{
                SparkBoxCoreRepository.streamsFast(d,s,e,item.isSeries)
            }catch(firstFailure:Exception){
                SparkBoxCoreRepository.streamsFast(d,s,e,item.isSeries,forceRefresh=true)
            }
            if(requestToken!=resolveRequestToken)return
            val parsed=tvParseStreams(fast)
            if(parsed.isEmpty())throw IllegalStateException(TV_PLAYER_ERROR)
            val fastSubtitles=tvParseSubtitles(fast)
            streams=parsed
            subtitles=fastSubtitles
            selectedStream=parsed.firstOrNull{it.language.equals("Original",true)}?:parsed.first()
            prefs.edit().putInt(item.id+"_last_season",s).putInt(item.id+"_last_episode",e).apply()
            revision++;loading=true
            scope.launch{
                val full=runCatching{SparkBoxCoreRepository.streams(d,s,e,item.isSeries)}.getOrNull()?:return@launch
                if(requestToken!=resolveRequestToken)return@launch
                val all=tvParseStreams(full)
                val activeUrl=selectedStream?.url
                if(all.isNotEmpty()){
                    streams=if(activeUrl!=null&&all.none{it.url==activeUrl})listOfNotNull(selectedStream)+all else all
                }
                val enrichedSubtitles=tvParseSubtitles(full)
                subtitles=enrichedSubtitles.ifEmpty{fastSubtitles}
                if(subtitles.none{tvLanguage(it.language.ifBlank{it.label})=="Bangla"}){
                    val bn=TvBanglaSubtitleRepository.findForPlayback(context,item.title,item.year,item.isSeries,s,e)
                        .map{TvPlayerSubtitle(it.label,it.url,"bn")}
                    if(bn.isNotEmpty()&&requestToken==resolveRequestToken&&season==s&&episode==e)
                        subtitles=(subtitles+bn).distinctBy{it.url}
                }
            }
        }catch(t:Throwable){
            android.util.Log.e("FLIXORA_TV_PLAYER","Stream resolution failed",t)
            if(requestToken==resolveRequestToken){error=TV_PLAYER_ERROR;loading=false}
        }
    }
    LaunchedEffect(item.id,offlineFilePath){
        if(offlineFilePath!=null){
            val local=File(offlineFilePath)
            if(local.isFile&&local.length()>0L){
                val ext=local.extension.lowercase()
                val stream=TvPlayerStream("Downloaded",Uri.fromFile(local).toString(),if(ext=="m3u8")"hls" else "mp4",emptyMap(),"Original","Offline")
                streams=listOf(stream);selectedStream=stream;loading=true;error=null;networkMessage=null;revision++
                val folder=local.parentFile
                folder?.listFiles()?.firstOrNull{it.name.startsWith("subtitle_")&&it.extension.equals("srt",true)}?.let{subFile->
                    runCatching{FlixoraSubtitleParser.parse("Offline subtitle",subFile.nameWithoutExtension.substringAfter("subtitle_"),subFile.readText(Charsets.UTF_8),"srt")}
                        .onSuccess{imported=it;importedEnabled=true}
                }
            }else{error="This downloaded video is not available.";loading=false}
            return@LaunchedEffect
        }
        // Match Android Build #600: attempt the playback request even when the
        // TV network monitor has not yet reported VALIDATED connectivity.
        val hadPlaybackDetail=detail!=null
        val activePlayer=player
        if(hadPlaybackDetail&&activePlayer!=null&&activePlayer.playerError==null&&
            activePlayer.playbackState!=Player.STATE_IDLE&&error==null&&streams.isNotEmpty()){
            networkMessage=if(isOnline)null else "Connection status is limited; playback is continuing."
            return@LaunchedEffect
        }
        if(!isOnline)networkMessage="Checking connection…";
        try{
            val detailRequest=async{detail?:SparkBoxCoreRepository.playbackDetail(item)}
            val seasonsRequest=if(item.isSeries)async{SparkBoxCoreRepository.seasons(item.id)}else null
            val d=detailRequest.await()
            detail=d
            resolve(if(item.isSeries)season else 1,if(item.isSeries)episode else 1,hadPlaybackDetail)
            if(seasonsRequest!=null){
                val raw=runCatching{seasonsRequest.await()}.getOrNull()
                if(raw!=null){
                    val parsed=buildList{
                        for(i in 0 until raw.length()){
                            val row=raw.optJSONObject(i)?:continue
                            val sn=row.optInt("se")
                            val arr=row.optJSONArray("episodes")?:continue
                            val eps=buildList{for(j in 0 until arr.length()){val n=arr.optInt(j);if(n>0)add(n)}}
                            if(sn>0&&eps.isNotEmpty())add(sn to eps)
                        }
                    }
                    if(parsed.isNotEmpty()){
                        seasons=parsed
                        val targetSeason=parsed.firstOrNull{it.first==season}?:parsed.first()
                        val targetEpisode=if(episode in targetSeason.second)episode else targetSeason.second.first()
                        if(targetSeason.first!=season||targetEpisode!=episode){
                            season=targetSeason.first;episode=targetEpisode
                            resolve(targetSeason.first,targetEpisode)
                        }
                    }
                }
            }
        }catch(t:Throwable){
            if(streams.isEmpty()){error=TV_PLAYER_ERROR;loading=false}
        }
    }
    LaunchedEffect(isOnline,item.id,offlineFilePath){
        if(offlineFilePath!=null||!isOnline)return@LaunchedEffect
        val active=player
        if(active?.playerError!=null){
            position=active.currentPosition.coerceAtLeast(position)
            resolve(if(item.isSeries)season else 1,if(item.isSeries)episode else 1,preserve=true)
        }else if(!loading&&(error!=null||streams.isEmpty())){
            resolve(if(item.isSeries)season else 1,if(item.isSeries)episode else 1,preserve=true)
        }
    }
    LaunchedEffect(selectedStream,revision){
        val stream=selectedStream?:return@LaunchedEffect
        val old=player
        if(old!=null){
            position=old.currentPosition.coerceAtLeast(0L)
            if(old.duration>0L)prefs.edit().putLong(tvProgressKey(item.id,item.isSeries,season,episode),position).apply()
            player=null
            old.release()
        }
        runCatching{
            val http=DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true).setDefaultRequestProperties(stream.headers)
            val source=DefaultDataSource.Factory(context,http)
            val renderers=DefaultRenderersFactory(context).setEnableDecoderFallback(true)
            val next=ExoPlayer.Builder(context,renderers).setMediaSourceFactory(DefaultMediaSourceFactory(source)).build()
            val media=MediaItem.Builder().setUri(Uri.parse(stream.url))
            when{
                stream.kind.equals("hls",true)||stream.url.substringBefore("?").endsWith(".m3u8",true)->media.setMimeType(MimeTypes.APPLICATION_M3U8)
                stream.kind.equals("dash",true)||stream.url.substringBefore("?").endsWith(".mpd",true)->media.setMimeType(MimeTypes.APPLICATION_MPD)
                stream.kind.equals("mp4",true)||stream.url.substringBefore("?").endsWith(".mp4",true)->media.setMimeType(MimeTypes.VIDEO_MP4)
            }
            next.setMediaItem(media.build());if(position>0L)next.seekTo(position)
            next.trackSelectionParameters=next.trackSelectionParameters.buildUpon().setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT,false).build()
            next.addListener(object:Player.Listener{
                override fun onPlaybackStateChanged(state:Int){
                    if(state==Player.STATE_READY){loading=false;error=null;networkMessage=null}
                }
                override fun onPlayerError(failure:PlaybackException){
                    android.util.Log.e("FLIXORA_TV_PLAYER","Media3 playback failed",failure)
                }
            })
            player=next
            next.prepare()
            next.playWhenReady=true
        }.onFailure{error=TV_PLAYER_ERROR;loading=false}
    }
    val latestPlayer by rememberUpdatedState(player)
    DisposableEffect(Unit){onDispose{
        latestPlayer?.let{active->
            val pos=active.currentPosition.coerceAtLeast(0L)
            if(active.duration>0L){
                prefs.edit().putLong(tvProgressKey(item.id,item.isSeries,season,episode),pos).apply()
                TvWatchHistory.update(context,item,pos,active.duration,season,episode)
            }
            active.release()
        }
    }}
    DisposableEffect(player){
        (activity as? MainActivity)?.setActivePlayer(player)
        val active=player
        val listener=object:Player.Listener{
            override fun onPlaybackStateChanged(state:Int){if(state==Player.STATE_READY){loading=false;networkMessage=null}}
            override fun onPlayerError(e:PlaybackException){
                val failed=latestSelectedStream.value?.url.orEmpty()
                scope.launch{delay(1800L);if(player!==active||active==null)return@launch
                    if(active.isPlaying||active.currentPosition>latestPosition.value+500L)return@launch
                    if(!latestIsOnline.value)networkMessage="Connection status is limited; trying playback recovery…"
                    failedUrls=failedUrls+failed
                    var fallback=latestStreams.value.firstOrNull{it.url.isNotBlank()&&it.url!=failed&&it.url !in failedUrls}
                    if(fallback==null&&retries==0){
                        val refreshed=runCatching{
                            val d=latestDetail.value?:SparkBoxCoreRepository.playbackDetail(item)
                            tvParseStreams(SparkBoxCoreRepository.streams(d,latestSeason.value,latestEpisode.value,item.isSeries))
                        }.getOrDefault(emptyList())
                        if(refreshed.isNotEmpty()){
                            streams=(latestStreams.value+refreshed).distinctBy{it.url}
                            fallback=refreshed.firstOrNull{it.url.isNotBlank()&&it.url!=failed&&it.url !in failedUrls}
                        }
                    }
                    if(fallback!=null){
                        retries++
                        position=active.currentPosition.coerceAtLeast(latestPosition.value)
                        networkMessage="Trying another available stream…"
                        chooseStream(fallback,resetFailures=false)
                    }else if(retries==0){
                        retries++
                        position=active.currentPosition.coerceAtLeast(latestPosition.value)
                        networkMessage="Retrying video…"
                        revision++
                    }else{
                        error=TV_PLAYER_ERROR
                        networkMessage=null
                        loading=false
                    }
                }
            }
        }
        active?.addListener(listener)
        onDispose {
            active?.removeListener(listener)
            (activity as? MainActivity)?.setActivePlayer(null)
        }
    }
    LaunchedEffect(player,season,episode){
        var last=0L
        var wasPlaying=player?.isPlaying==true
        while(true){player?.let{
            position=it.currentPosition.coerceAtLeast(0L);duration=it.duration.takeIf{v->v>0L}?:0L
            playing=it.isPlaying
            val now=SystemClock.elapsedRealtime()
            if(duration>0L&&((it.isPlaying&&now-last>=5000L)||(wasPlaying&&!it.isPlaying))){
                prefs.edit().putLong(tvProgressKey(item.id,item.isSeries,season,episode),position).apply()
                TvWatchHistory.update(context,item,position,duration,season,episode)
                last=now
            }
            wasPlaying=it.isPlaying
        };delay(350L)}
    }
    LaunchedEffect(selectedSubtitle,subtitles){
        val selected=subtitles.firstOrNull{it.label==selectedSubtitle}?:return@LaunchedEffect
        runCatching{loadTvPlayerSubtitleDocument(context,selected)}.onSuccess{
            if(selectedSubtitle==selected.label){imported=it;importedEnabled=true;withContext(Dispatchers.IO){tvStoreSubtitle(context,item.id,season,episode,it)}}
        }.onFailure{selectedSubtitle=null;importedEnabled=false;Toast.makeText(context,"Could not load this subtitle.",Toast.LENGTH_SHORT).show()}
    }
    LaunchedEffect(showDownloadDialog,downloadSeason,downloadEpisode,streams){
        if(showDownloadDialog){
            if(!item.isSeries||(downloadSeason==season&&downloadEpisode==episode)){
                downloadStreams=streams
            }else{
                runCatching{
                    val d=detail?:SparkBoxCoreRepository.playbackDetail(item).also{detail=it}
                    tvParseStreams(SparkBoxCoreRepository.streamsFast(d,downloadSeason,downloadEpisode,item.isSeries))
                }.onSuccess{downloadStreams=it}
            }
        }
    }
    LaunchedEffect(showDownloadDialog,downloadSeason,downloadQuality,downloadStreamUrl,streams,selectedStream){
        if(showDownloadDialog){
            downloadMetadataLoading=true
            downloadMetadata=emptyMap()
            val found=mutableMapOf<Int,Pair<Long,Long>>()
            try{
                val d=detail?:SparkBoxCoreRepository.playbackDetail(item)
                val targets=if(item.isSeries)seasons.firstOrNull{it.first==downloadSeason}?.second.orEmpty() else listOf(0)
                for(ep in targets){
                    val options=if(item.isSeries){
                        tvParseStreams(SparkBoxCoreRepository.streamsFast(d,downloadSeason,ep,true))
                    }else{
                        val fresh=runCatching{SparkBoxCoreRepository.streamsFast(d,0,0,false)}.getOrNull()
                        (fresh?.let{tvParseStreams(it)}.orEmpty()+downloadStreams+streams+listOfNotNull(selectedStream)).distinctBy{it.url}
                    }
                    if(!item.isSeries||ep==downloadEpisode)downloadStreams=options
                    val candidates=options.filter{stream->
                        val path=stream.url.substringBefore("?").lowercase()
                        (path.endsWith(".mp4")||path.endsWith(".m3u8")||stream.kind.lowercase() in listOf("mp4","file","direct","hls","m3u8"))&&tvDownloadQualityMatches(stream,downloadQuality)
                    }
                    val candidate=candidates.firstOrNull{it.url==downloadStreamUrl}?:candidates.firstOrNull()
                    if(candidate!=null){
                        runCatching{inspectFlixoraDownloadSource(candidate.url,candidate.headers,downloadQuality,candidate.quality.ifBlank{candidate.label})}
                            .onSuccess{found[ep]=it}
                    }
                }
            }catch(failure:Exception){
                android.util.Log.w("FLIXORA_DOWNLOAD","Could not inspect download metadata",failure)
            }
            downloadMetadata=found
            downloadMetadataLoading=false
        }
    }
    LaunchedEffect(item.id,season,episode){
        val f=tvSubtitleFile(context,item.id,season,episode)
        if(f.isFile&&f.length()>8L)runCatching{
            val lang=File(f.parentFile,f.nameWithoutExtension+".lang").takeIf{it.isFile}?.readText()?.trim().orEmpty().ifBlank{"und"}
            FlixoraSubtitleParser.parse(if(tvLanguage(lang)=="Bangla")"Bangla" else "Saved subtitle",lang,f.readText(Charsets.UTF_8),"srt")
        }.onSuccess{imported=it;importedEnabled=true;selectedSubtitle=null}
    }
    var restorePlayerControlFocus by remember { mutableStateOf(false) }
    LaunchedEffect(controls, restorePlayerControlFocus, panelOpen, styleDialog) {
        if (controls && restorePlayerControlFocus && !panelOpen && !styleDialog) {
            delay(80L)
            runCatching { playFocus.requestFocus() }
            restorePlayerControlFocus = false
        }
    }
    LaunchedEffect(controls,nonce,panelOpen,styleDialog){
        if(controls&&!panelOpen&&!styleDialog){
            delay(4000L)
            if(!panelOpen&&!styleDialog){ controls=false; runCatching { playerSurfaceFocus.requestFocus() } }
        }
    }
    LaunchedEffect(controls){ if(!controls) runCatching { playerSurfaceFocus.requestFocus() } }
    BackHandler(enabled=true){
        when{
            styleDialog->styleDialog=false
            panelOpen->closePanels()
            playerExpanded->{playerExpanded=false;controls=true;nonce++;restorePlayerControlFocus=true}
            else->onBack()
        }
    }
    if(styleDialog)FlixoraSubtitleStyleDialog(initial=style,onDismiss={styleDialog=false},onSave={v->
        style=v;subtitlePrefs.edit().putFloat("font_size",v.fontSize).putLong("text_color",v.textColor)
            .putLong("background_color",v.backgroundColor).putFloat("background_opacity",v.backgroundOpacity)
            .putFloat("vertical_position",v.verticalPosition).putFloat("outline",v.outline).putFloat("shadow",v.shadow).apply();styleDialog=false
    })
    Column(Modifier.fillMaxSize().background(Color.Black).then(if(playerExpanded)Modifier else Modifier.verticalScroll(playbackScrollState))){
    Box(Modifier.then(if(playerExpanded)Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(16f/9f))
        .pointerInput(locked,panelOpen){
            awaitPointerEventScope {
                while(true){
                    val event=awaitPointerEvent()
                    when(event.type){
                        PointerEventType.Move,PointerEventType.Enter->{if(!locked&&!panelOpen){controls=true;nonce++}}
                        PointerEventType.Press->{if(locked){locked=false;controls=true;nonce++}else if(!panelOpen){controls=true;nonce++}}
                    }
                }
            }
        }
        .then(if (!controls) Modifier.focusRequester(playerSurfaceFocus).focusable() else Modifier)
        .onPreviewKeyEvent{ev->
            if(ev.type!=KeyEventType.KeyDown)return@onPreviewKeyEvent false
            if(locked){locked=false;controls=true;nonce++;return@onPreviewKeyEvent true}
            if(panelOpen)return@onPreviewKeyEvent false
            if(!controls){restorePlayerControlFocus=true;controls=true;nonce++;return@onPreviewKeyEvent true}
            controls=true
            nonce++
            false
        }){
        AndroidView(factory={ctx->PlayerView(ctx).apply{useController=false;isFocusable=false;isFocusableInTouchMode=false;descendantFocusability=ViewGroup.FOCUS_BLOCK_DESCENDANTS;resizeMode=fit;keepScreenOn=true;setKeepContentOnPlayerReset(true);setShutterBackgroundColor(android.graphics.Color.BLACK)}},
            update={it.player=player;it.resizeMode=fit},modifier=Modifier.fillMaxSize())
        FlixoraSubtitleOverlay(player,imported,importedEnabled,delayMs,style,Modifier.align(Alignment.BottomCenter))
        if(locked)Row(Modifier.align(Alignment.BottomStart).padding(start=22.dp,bottom=100.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){TvPlayerGlyph("unlock",Color.White,18.dp);Text("Tap to unlock",color=Color.White,fontSize=12.sp)}
        if(loading)Text("Loading",color=Color.White.copy(alpha=.82f),fontSize=10.sp,modifier=Modifier.align(Alignment.Center))
        error?.let{
            Column(Modifier.align(Alignment.Center).clip(RoundedCornerShape(10.dp))
                .background(Color(0xCC080808)).padding(20.dp),
                horizontalAlignment=Alignment.CenterHorizontally){
                Text(it,color=Color(0xFFFFC857),fontSize=12.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                TvPlayerAction("↻","Retry",{
                    error=null;loading=true
                    scope.launch{
                        runCatching{
                            val fresh=SparkBoxCoreRepository.playbackDetail(item)
                            detail=fresh
                            resolve(if(item.isSeries)season else 0,if(item.isSeries)episode else 0)
                        }.onFailure{android.util.Log.e("FLIXORA_TV_PLAYER","Manual playback retry failed",it);error=TV_PLAYER_ERROR;loading=false}
                    }
                },primary=true)
            }
        }
        networkMessage?.let{Text(it,color=Color(0xFFFFC857),fontSize=12.sp,modifier=Modifier.align(Alignment.Center).background(Color(0xAA080808)).padding(12.dp))}
        if(controls){
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.62f),.28f to Color.Transparent,.64f to Color.Transparent,1f to Color.Black.copy(alpha=.58f))))
            Column(Modifier.fillMaxSize().padding(start=18.dp,end=18.dp,top=8.dp,bottom=10.dp)
                .focusGroup().onFocusChanged{controlsFocused=it.hasFocus},verticalArrangement=Arrangement.SpaceBetween){
                Row(verticalAlignment=Alignment.CenterVertically){
                    TvPlayerIconButton(
                        "back",Color.White,Color(0x99090909),
                        { if(playerExpanded){playerExpanded=false;controls=true;nonce++;restorePlayerControlFocus=true}else onBack() },
                        focusRequester=topBackFocus,rightFocus=topSpeedFocus,downFocus=playFocus
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)){Text(item.title,color=Color.White,fontSize=14.sp,fontWeight=FontWeight.ExtraBold,fontFamily=TvPlayerRoboto,maxLines=1,overflow=TextOverflow.Ellipsis);Text("FLIXORA CINEMA",color=TvPlayerGold,fontSize=8.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.7.sp)}
                    TvPlayerSpeedButton(speed,{speed=when(speed){1f->1.25f;1.25f->1.5f;1.5f->2f;else->1f};player?.setPlaybackSpeed(speed)},
                        focusRequester=topSpeedFocus,leftFocus=topBackFocus,rightFocus=topAudioFocus,downFocus=playFocus)
                    TvPlayerIconButton("audio",TvPlayerGold,Color(0x99090909),{closePanels();audioPanel=true},
                        focusRequester=topAudioFocus,leftFocus=topSpeedFocus,rightFocus=topSettingsFocus,downFocus=playFocus)
                    TvPlayerIconButton("settings",Color.White,Color(0x99090909),{closePanels();settingsPanel=true},
                        focusRequester=topSettingsFocus,leftFocus=topAudioFocus,rightFocus=topQualityFocus,downFocus=playFocus)
                    TvPlayerControlPill("fit",selectedStream?.let{tvQuality(it)}?:"HD",
                        onClick={closePanels();qualityPanel=true},focusRequester=topQualityFocus,leftFocus=topSettingsFocus,downFocus=playFocus)
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
                    TvPlayerIconButton("rewind",Color.White,Color(0x99090909),{seek(position-10000L)},
                        focusRequester=centerRewindFocus,rightFocus=playFocus,upFocus=topSpeedFocus,downFocus=seekBarFocus)
                    Spacer(Modifier.width(22.dp))
                    TvPlayerIconButton(if(playing)"pause"else"play",TvPlayerGold,Color(0x99090909),{togglePlay()},large=true,
                        focusRequester=playFocus,leftFocus=centerRewindFocus,rightFocus=centerForwardFocus,upFocus=topAudioFocus,downFocus=seekBarFocus)
                    Spacer(Modifier.width(22.dp))
                    TvPlayerIconButton("forward",Color.White,Color(0x99090909),{seek(position+10000L)},
                        focusRequester=centerForwardFocus,leftFocus=playFocus,upFocus=topSettingsFocus,downFocus=seekBarFocus)
                }
                Column{
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                        Text(tvTime(position),color=Color.White,fontSize=10.sp,fontWeight=FontWeight.Bold)
                        Box(Modifier.weight(1f).padding(horizontal=9.dp),contentAlignment=Alignment.Center){
                            Canvas(Modifier.fillMaxWidth().height(30.dp).focusRequester(seekBarFocus)
                                .onFocusChanged{seekBarFocused=it.isFocused;if(!it.isFocused)seekPreviewPosition=null}
                                .focusable().tvPlayerFocusRoute(up=playFocus,down=miniPlayFocus).onPreviewKeyEvent{e->
                                    if(e.type!=KeyEventType.KeyDown)false else when(e.key){
                                        Key.DirectionLeft->{seekPreviewPosition=((seekPreviewPosition?:position)-10000L).coerceIn(0L,duration.coerceAtLeast(0L));true}
                                        Key.DirectionRight->{seekPreviewPosition=((seekPreviewPosition?:position)+10000L).coerceIn(0L,duration.coerceAtLeast(0L));true}
                                        Key.DirectionCenter,Key.Enter,Key.NumPadEnter->{seekPreviewPosition?.let{seek(it)};seekPreviewPosition=null;true}
                                        Key.DirectionUp,Key.DirectionDown->{seekPreviewPosition=null;false}
                                        else->false
                                    }
                                }){
                                val y=size.height/2f;val shown=seekPreviewPosition?:position
                                val progress=if(duration>0L)(shown.toFloat()/duration).coerceIn(0f,1f)else 0f
                                drawLine(if(seekBarFocused)Color.White else Color.White.copy(alpha=.3f),Offset(0f,y),Offset(size.width,y),if(seekBarFocused)3.dp.toPx()else 2.dp.toPx(),cap=StrokeCap.Round)
                                drawLine(TvPlayerGold,Offset(0f,y),Offset(size.width*progress,y),2.5.dp.toPx(),cap=StrokeCap.Round)
                                drawCircle(Color.White,if(seekBarFocused)5.dp.toPx()else 4.dp.toPx(),Offset(size.width*progress,y))
                            }
                        }
                        Text(tvTime(duration),color=Color.White,fontSize=10.sp,fontWeight=FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment=Alignment.CenterVertically){
                        TvPlayerIconButton(if(playing)"pause"else"play",Color.White,Color(0x99090909),{togglePlay()},
                            focusRequester=miniPlayFocus,rightFocus=if(item.isSeries&&seasons.isNotEmpty())previousEpisodeFocus else fitFocus,
                            upFocus=seekBarFocus,downFocus=if(playerExpanded)null else addToListFocus)
                        if(item.isSeries&&seasons.isNotEmpty()){
                            TvPlayerIconButton("previous",Color.White,Color(0x99090909),{val eps=seasons.firstOrNull{it.first==season}?.second.orEmpty();val i=eps.indexOf(episode);if(i>0)scope.launch{resolve(season,eps[i-1])}},
                                focusRequester=previousEpisodeFocus,leftFocus=miniPlayFocus,rightFocus=nextEpisodeFocus,upFocus=seekBarFocus,downFocus=if(playerExpanded)null else addToListFocus)
                            TvPlayerIconButton("next",Color.White,Color(0x99090909),{val eps=seasons.firstOrNull{it.first==season}?.second.orEmpty();val i=eps.indexOf(episode);if(i>=0&&i<eps.lastIndex)scope.launch{resolve(season,eps[i+1])}},
                                focusRequester=nextEpisodeFocus,leftFocus=previousEpisodeFocus,rightFocus=fitFocus,upFocus=seekBarFocus,downFocus=if(playerExpanded)null else addToListFocus)
                        }
                        Spacer(Modifier.weight(1f))
                        TvPlayerControlPill("fit","Fit",onClick={fit=when(fit){AspectRatioFrameLayout.RESIZE_MODE_FIT->AspectRatioFrameLayout.RESIZE_MODE_ZOOM;AspectRatioFrameLayout.RESIZE_MODE_ZOOM->AspectRatioFrameLayout.RESIZE_MODE_FILL;else->AspectRatioFrameLayout.RESIZE_MODE_FIT}},
                            focusRequester=fitFocus,leftFocus=if(item.isSeries&&seasons.isNotEmpty())nextEpisodeFocus else miniPlayFocus,rightFocus=subtitleFocus,upFocus=seekBarFocus,downFocus=if(playerExpanded)null else addToListFocus)
                        TvPlayerControlPill("subtitle","Subtitles",onClick={closePanels();subtitlePanel=true},
                            focusRequester=subtitleFocus,leftFocus=fitFocus,rightFocus=pipFocus,upFocus=seekBarFocus,downFocus=if(playerExpanded)null else addToListFocus)
                        TvPlayerIconButton("pip",TvPlayerGold,Color(0x99090909),{
                            if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.O&&activity!=null){
                                val entered=runCatching{val p=PictureInPictureParams.Builder().setAspectRatio(Rational(16,9)).build();activity.setPictureInPictureParams(p);activity.enterPictureInPictureMode(p)}.getOrDefault(false)
                                if(entered)controls=false else {controls=true;nonce++}
                            }
                        },focusRequester=pipFocus,leftFocus=subtitleFocus,rightFocus=fullscreenFocus,upFocus=seekBarFocus,downFocus=if(playerExpanded)null else addToListFocus)
                        TvPlayerIconButton("fullscreen",Color.White,Color(0x99090909),{
                            playerExpanded=!playerExpanded;immersiveMode=true;controls=true;nonce++;restorePlayerControlFocus=true
                        },focusRequester=fullscreenFocus,leftFocus=pipFocus,upFocus=seekBarFocus,downFocus=if(playerExpanded)null else addToListFocus)
                    }
                }
            }
        }
        if(controls&&!locked){
            TvPlayerAction("lock","Tap to lock",{locked=true;controls=false;closePanels()},modifier=Modifier.align(Alignment.BottomStart).padding(start=22.dp,bottom=100.dp))
            Row(Modifier.align(Alignment.BottomEnd).padding(end=60.dp,bottom=96.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                TvPlayerAction("forward","+${skipSeconds}s",{seek(position+skipSeconds*1000L)})
                TvPlayerTextAction("⌄",{closePanels();skipPanel=true},textSize=14.sp)
            }
        }
        if(subtitlePanel){
            Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(.40f).fillMaxHeight().padding(vertical=7.dp,horizontal=7.dp)){
                TvSubtitleSplitPopup(
                    modifier=Modifier.fillMaxSize(),
                    entryFocusRequester=subtitleEntryFocus,
                    streams=streams,subtitles=subtitles,imported=imported,importedEnabled=importedEnabled,
                    selectedSubtitle=selectedSubtitle,selectedStream=selectedStream,
                    providerOptions=providerOptions,providerLoading=providerLoading,providerMessage=providerMessage,
                    bilingualEnabled=bilingualEnabled,delayMs=delayMs,
                    onClose={closePanels()},
                    onSelectStream={chooseStream(it)},
                    onSelectSubtitle={selectedSubtitle=it;importedEnabled=false;closePanels()},
                    onSelectImported={importedEnabled=true;selectedSubtitle=null;closePanels()},
                    onToggleSubtitle={enabled->
                        if(!enabled){
                            selectedSubtitle=null;importedEnabled=false
                            val cached=tvSubtitleFile(context,item.id,season,episode)
                            cached.delete();File(cached.parentFile,cached.nameWithoutExtension+".lang").delete()
                        }
                        else if(imported!=null){importedEnabled=true;selectedSubtitle=null}
                        else if(subtitles.isNotEmpty())selectedSubtitle=subtitles.first().label
                    },
                    onBilingualChange={bilingualEnabled=it},
                    onSearch={
                        if(!providerLoading){providerLoading=true;providerMessage=null;scope.launch{
                            runCatching{TvSubtitleProviderRepository.search(item.title,item.year,item.isSeries,season,episode)}
                                .onSuccess{providerOptions=it;providerMessage=if(it.isEmpty())"No provider subtitles found."else it.size.toString()+" subtitle options found."}
                                .onFailure{providerMessage=it.message?:"Subtitle search failed."}
                            providerLoading=false
                        }}
                    },
                    onDownload={option->
                        if(!providerLoading){providerLoading=true;providerMessage="Downloading "+option.provider+"…";scope.launch{
                            runCatching{TvSubtitleProviderRepository.download(context,option,item.isSeries,season,episode)}
                                .onSuccess{doc->imported=doc;importedEnabled=true;selectedSubtitle=null;withContext(Dispatchers.IO){tvStoreSubtitle(context,item.id,season,episode,doc)};providerMessage=tvLanguage(option.language)+" subtitle loaded.";closePanels()}
                                .onFailure{providerMessage=it.message?:"Could not download this subtitle."}
                            providerLoading=false
                        }}
                    },
                    onImport={importer.launch(arrayOf("text/*","application/octet-stream","application/x-subrip"))},
                    onStyle={styleDialog=true},
                    onDelayChange={delayMs=it;subtitlePrefs.edit().putLong("delay_ms",it).apply()}
                )
            }
        }
        else if(panelOpen){
            Column(
                Modifier.align(Alignment.BottomEnd).padding(end=14.dp,bottom=86.dp).width(250.dp)
                    .clip(RoundedCornerShape(12.dp)).background(Color(0xF0141414))
                    .border(1.dp,TvPlayerGold.copy(alpha=.72f),RoundedCornerShape(12.dp))
                    .padding(14.dp).verticalScroll(rememberScrollState())
            ){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Text("‹ Back",color=if(panelBackFocused)TvPlayerGold else TvPlayerMuted,fontSize=11.sp,
                    modifier=Modifier.focusRequester(panelEntryFocus).onFocusChanged{panelBackFocused=it.isFocused}
                        .clip(RoundedCornerShape(5.dp))
                        .background(if(panelBackFocused)Color.White.copy(alpha=.10f)else Color.Transparent)
                        .clickable{closePanels()}.padding(horizontal=7.dp,vertical=5.dp))
                    Spacer(Modifier.weight(1f))
                    TvPlayerTextAction("×",{closePanels()},textSize=18.sp,accent=TvPlayerGold)
                }
                when{
                    settingsPanel->{
                        Text("PLAYER SETTINGS",color=TvPlayerGold,fontSize=10.sp,fontWeight=FontWeight.ExtraBold)
                        Text("PLAYBACK SPEED",color=TvPlayerMuted,fontSize=9.sp,modifier=Modifier.padding(top=12.dp))
                        Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.padding(top=7.dp)){
                            listOf(1f,1.25f,1.5f,2f).forEach{v->TvPlayerSelectorChip(v.toString()+"x",speed==v){speed=v;player?.setPlaybackSpeed(v)}}
                        }
                        Text("VIDEO FIT",color=TvPlayerMuted,fontSize=9.sp,modifier=Modifier.padding(top=12.dp))
                        Row(horizontalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.padding(top=7.dp)){
                            listOf("Fit" to AspectRatioFrameLayout.RESIZE_MODE_FIT,"Zoom" to AspectRatioFrameLayout.RESIZE_MODE_ZOOM,"Fill" to AspectRatioFrameLayout.RESIZE_MODE_FILL).forEach{(label,mode)->TvPlayerSelectorChip(label,fit==mode){fit=mode}}
                        }
                        Text("VIDEO QUALITY",color=TvPlayerMuted,fontSize=9.sp,modifier=Modifier.padding(top=12.dp))
                        streams.forEach{stream->TvPlayerChoice(tvQuality(stream),selectedStream?.url==stream.url){chooseStream(stream)}}
                    }
                    audioPanel->{
                        Text("AUDIO LANGUAGE",color=TvPlayerGold,fontSize=10.sp,fontWeight=FontWeight.ExtraBold)
                        if(streams.isEmpty())Text("Original Audio",color=Color.White,fontSize=12.sp,modifier=Modifier.padding(top=8.dp))
                        else streams.forEach{stream->
                            TvPlayerChoice(tvAudio(stream,item.language),selectedStream?.url==stream.url){chooseStream(stream)}
                        }
                    }
                    qualityPanel->{
                        Text("VIDEO QUALITY",color=TvPlayerGold,fontSize=10.sp,fontWeight=FontWeight.ExtraBold)
                        streams.forEach{stream->TvPlayerChoice(tvQuality(stream),selectedStream?.url==stream.url){chooseStream(stream)}}
                    }
                    skipPanel->{
                        Text("SKIP DURATION",color=TvPlayerGold,fontSize=10.sp,fontWeight=FontWeight.ExtraBold)
                        listOf(30,60,90).forEach{v->TvPlayerChoice(v.toString()+" seconds",skipSeconds==v){skipSeconds=v;prefs.edit().putInt("skip_duration_seconds",v).apply();closePanels()}}
                    }
                }
            }
        }
    }
    if(!playerExpanded)Column(Modifier.fillMaxWidth().background(Color(0xFF080808)).padding(horizontal=16.dp,vertical=13.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            Text(item.title,color=Color.White,fontSize=21.sp,fontWeight=FontWeight.ExtraBold,fontFamily=TvPlayerRoboto,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
            TvPlayerTextAction("Info  ›",{showInfo=!showInfo},textSize=13.sp,accent=Color(0xFFBDBDBD))
        }
        Row(Modifier.padding(top=3.dp,bottom=10.dp),verticalAlignment=Alignment.CenterVertically){
            if(item.rating.isNotBlank()){
                Text("★ "+item.rating,style=androidx.compose.ui.text.TextStyle(
                    brush=Brush.linearGradient(listOf(Color(0xFFFFF3C4),Color(0xFFFFD76A),TvPlayerGold,Color(0xFFFFE9A3),Color(0xFFB8860B))),
                    fontSize=12.sp,fontWeight=FontWeight.Bold
                ),fontFamily=TvPlayerRoboto)
                Spacer(Modifier.width(8.dp))
            }
            Text(listOf(item.year,if(item.isSeries)"Series" else "Movie").filter{it.isNotBlank()}.joinToString("  •  "),color=TvPlayerMuted,fontSize=12.sp,fontFamily=TvPlayerRoboto,maxLines=1)
        }
        if(showInfo)Text(item.description.ifBlank{detail?.optString("description").orEmpty().ifBlank{"No description available."}},color=TvPlayerMuted,fontSize=12.sp,lineHeight=18.sp,modifier=Modifier.padding(bottom=8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically){
            TvPlayerAction(if(isSaved)"saved" else "add",if(isSaved)"Remove from list" else "Add to list",onToggleSaved,primary=true,
                focusRequester=addToListFocus,rightFocus=shareFocus,upFocus=fullscreenFocus)
            TvPlayerAction("share","Share",{
                val share=Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_SUBJECT,item.title);putExtra(Intent.EXTRA_TEXT,item.title)}
                context.startActivity(Intent.createChooser(share,"Share "+item.title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            },focusRequester=shareFocus,leftFocus=addToListFocus,rightFocus=downloadActionFocus,upFocus=fullscreenFocus)
            TvPlayerAction("download","Download",{downloadSeason=season;downloadEpisode=episode;downloadEpisodes=setOf(episode);downloadStreams=streams;downloadStreamUrl=selectedStream?.url?:streams.firstOrNull()?.url.orEmpty();showDownloadDialog=true},
                focusRequester=downloadActionFocus,leftFocus=shareFocus,rightFocus=downloadsActionFocus,upFocus=fullscreenFocus)
            TvPlayerAction("downloads","View downloads",onOpenDownloads,focusRequester=downloadsActionFocus,leftFocus=downloadActionFocus,upFocus=fullscreenFocus)
        }
        Spacer(Modifier.height(18.dp))
        Text("Resources",color=Color.White,fontSize=19.sp,fontWeight=FontWeight.ExtraBold,fontFamily=TvPlayerRoboto)
        val namedResources=streams.mapNotNull{stream->
            val language=tvAudio(stream,item.language).takeUnless{it=="Audio Track"}
            language?.let{stream to it}
        }.distinctBy{it.second}
        if(namedResources.isNotEmpty()){
            var resourceFocused by remember { mutableStateOf(false) }
            Row(Modifier.fillMaxWidth().padding(top=9.dp).clip(RoundedCornerShape(10.dp))
                .background(if(resourceFocused)Color(0xFF292929) else Color(0xFF191919))
                .onFocusChanged{resourceFocused=it.isFocused}.clickable{resourcePanel=true}.padding(horizontal=14.dp,vertical=13.dp),
                verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text(namedResources.firstOrNull{it.first.url==selectedStream?.url}?.second?:"Choose audio language",color=Color.White,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
                    Text("Current audio resource",color=TvPlayerMuted,fontSize=10.sp)
                }
                Text("Change  ⌄",color=TvPlayerGold,fontSize=12.sp,fontWeight=FontWeight.Bold)
            }
        }else Text("No named audio resources available.",color=TvPlayerMuted,fontSize=11.sp,modifier=Modifier.padding(top=8.dp))
        if(item.isSeries&&seasons.isNotEmpty()){
            Spacer(Modifier.height(22.dp))
            Text("Episodes ("+seasons.sumOf{it.second.size}+")",color=Color.White,fontSize=18.sp,fontWeight=FontWeight.ExtraBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                TvPlayerSelectorChip("All",false){allEpisodesPanel=true}
                seasons.forEach{(seasonNumber,_)->
                    TvPlayerSelectorChip("Season "+seasonNumber.toString().padStart(2,'0'),season==seasonNumber){
                        season=seasonNumber
                        val first=seasons.firstOrNull{it.first==seasonNumber}?.second?.firstOrNull()?:1
                        episode=first
                        scope.launch{resolve(seasonNumber,first)}
                    }
                }
            }
            val selectedEpisodes=seasons.firstOrNull{it.first==season}?.second.orEmpty()
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                selectedEpisodes.forEach{ep->
                    TvPlayerSelectorChip(ep.toString().padStart(2,'0'),episode==ep){scope.launch{resolve(season,ep)}}
                }
            }
        }
        if(recommendedItems.isNotEmpty()){
            Spacer(Modifier.height(22.dp))
            Text("Recommended for You",color=Color.White,fontSize=19.sp,fontWeight=FontWeight.ExtraBold,fontFamily=TvPlayerRoboto)
            Row(
                Modifier.fillMaxWidth().focusGroup().horizontalScroll(rememberScrollState()).padding(top=12.dp,bottom=8.dp),
                horizontalArrangement=Arrangement.spacedBy(11.dp)
            ){
                recommendedItems.filter{it.id!=item.id}.take(12).forEach{related->
                    var focused by remember(related.id){mutableStateOf(false)}
                    Column(
                        Modifier.width(112.dp).clip(RoundedCornerShape(10.dp))
                            .border(if(focused)BorderStroke(2.5.dp,TvPlayerGold)else BorderStroke(1.dp,Color(0x66D6AD55)),RoundedCornerShape(10.dp))
                            .graphicsLayer {
                                val scale = if (focused) 1.035f else 1f
                                scaleX = scale
                                scaleY = scale
                            }
                            .onFocusChanged{focused=it.isFocused}
                            .clickable{onOpenRecommended(related)}
                    ){
                        coil.compose.AsyncImage(
                            model=related.cover.ifBlank{related.backdrop},
                            contentDescription=related.title,
                            modifier=Modifier.fillMaxWidth().height(158.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale=androidx.compose.ui.layout.ContentScale.Crop
                        )
                        Text(related.title,color=Color.White,fontSize=11.sp,fontWeight=FontWeight.SemiBold,
                            fontFamily=TvPlayerRoboto,maxLines=2,modifier=Modifier.padding(top=6.dp))
                        Text(related.year,color=TvPlayerMuted,fontSize=10.sp,fontFamily=TvPlayerRoboto)
                    }
                }
            }
        }
    }
    if(resourcePanel){
        Dialog(onDismissRequest={resourcePanel=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
            Column(Modifier.fillMaxWidth(.86f).clip(RoundedCornerShape(8.dp)).background(Color(0xF0121212))
                .border(1.2.dp,TvPlayerGold.copy(alpha=.82f),RoundedCornerShape(8.dp)).padding(16.dp)){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Text("AUDIO RESOURCES",color=TvPlayerGold,fontSize=13.sp,fontWeight=FontWeight.ExtraBold,modifier=Modifier.weight(1f))
                    TvPlayerTextAction("‹ Back",{resourcePanel=false},focusRequester=resourceEntryFocus,textSize=12.sp,accent=TvPlayerMuted)
                }
                Spacer(Modifier.height(8.dp))
                streams.mapNotNull{stream->
                    val language=tvAudio(stream,item.language).takeUnless{it=="Audio Track"}
                    language?.let{stream to it}
                }.distinctBy{it.second}.forEach{(stream,language)->
                    TvPlayerChoice(language,selectedStream?.url==stream.url){chooseStream(stream);resourcePanel=false}
                }
            }
        }
    }
    if(allEpisodesPanel){
        Dialog(onDismissRequest={allEpisodesPanel=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
            Column(Modifier.fillMaxWidth(.88f).clip(RoundedCornerShape(8.dp)).background(Color(0xF0121212))
                .border(1.2.dp,TvPlayerGold.copy(alpha=.84f),RoundedCornerShape(8.dp)).padding(16.dp)){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Text("ALL EPISODES",color=TvPlayerGold,fontSize=13.sp,fontWeight=FontWeight.ExtraBold,modifier=Modifier.weight(1f))
                    TvPlayerTextAction("‹ Back",{allEpisodesPanel=false},focusRequester=episodesEntryFocus,textSize=12.sp,accent=TvPlayerMuted)
                }
                Spacer(Modifier.height(8.dp))
                Column(Modifier.fillMaxWidth().heightIn(max=420.dp).verticalScroll(rememberScrollState())){
                    seasons.forEach{(sn,eps)->
                        Text("SEASON "+sn.toString().padStart(2,'0'),color=TvPlayerGold,fontSize=10.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=10.dp,bottom=4.dp))
                        eps.forEach{ep->
                            TvPlayerChoice("Episode "+ep.toString().padStart(2,'0'),season==sn&&episode==ep){
                                season=sn;episode=ep;allEpisodesPanel=false;scope.launch{resolve(sn,ep)}
                            }
                        }
                    }
                }
            }
        }
    }
    if(showDownloadDialog){
        Dialog(onDismissRequest={if(!downloadStarting)showDownloadDialog=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
            Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom=56.dp),contentAlignment=Alignment.BottomCenter){
                val availableEpisodes=seasons.firstOrNull{it.first==downloadSeason}?.second.orEmpty()
                val allStreams=(downloadStreams+streams+listOfNotNull(selectedStream)).distinctBy{it.url}
                val directStreams=allStreams.filter{stream->
                    val path=stream.url.substringBefore("?").lowercase()
                    (path.endsWith(".mp4")||path.endsWith(".m3u8")||stream.kind.lowercase() in listOf("mp4","file","direct","hls","m3u8"))&&tvDownloadQualityMatches(stream,downloadQuality)
                }
                Column(Modifier.fillMaxWidth(.96f).fillMaxHeight(.78f).clip(RoundedCornerShape(topStart=18.dp,topEnd=18.dp)).background(Color(0xFF101010))){
                    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
                        Text("Download",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        TvPlayerTextAction("×",{if(!downloadStarting)showDownloadDialog=false},focusRequester=downloadEntryFocus,textSize=24.sp,accent=TvPlayerMuted)
                    }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=14.dp)){
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF1C1D20)).padding(13.dp)){
                            Row(verticalAlignment=Alignment.CenterVertically){
                                Text("Resources",color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold)
                                Text("  Uploaded by FLIXORA",color=TvPlayerMuted,fontSize=12.sp)
                            }
                            Text("SOURCE / LANGUAGE",color=TvPlayerMuted,fontSize=10.sp,modifier=Modifier.padding(top=10.dp))
                            if(directStreams.isEmpty()){
                                Text(if(downloadMetadataLoading)"Checking available sources…" else "Source will be selected automatically when you download.",color=TvPlayerMuted,fontSize=11.sp,modifier=Modifier.padding(top=8.dp))
                            }else{
                                Column(Modifier.fillMaxWidth().heightIn(max=132.dp).verticalScroll(rememberScrollState())){
                                    directStreams.forEach{stream->
                                        TvPlayerChoice(tvAudio(stream,item.language)+" · "+tvQuality(stream),downloadStreamUrl==stream.url){
                                            downloadStreamUrl=stream.url
                                        }
                                    }
                                }
                            }
                            if(item.isSeries&&seasons.isNotEmpty()){
                                Text("SEASON",color=TvPlayerMuted,fontSize=10.sp,modifier=Modifier.padding(top=10.dp))
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top=6.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                                    seasons.forEach{(sn,_)->TvPlayerSelectorChip("Season "+sn.toString().padStart(2,'0'),downloadSeason==sn){downloadSeason=sn;downloadEpisodes=emptySet();downloadStreamUrl=""}}
                                }
                            }
                            Text("QUALITY",color=TvPlayerMuted,fontSize=10.sp,modifier=Modifier.padding(top=12.dp))
                            Row(Modifier.fillMaxWidth().padding(top=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                listOf("480P","720P","1080P").forEach{q->TvPlayerSelectorChip(q,downloadQuality.equals(q,true)){downloadQuality=q;downloadStreamUrl=""}}
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if(item.isSeries){
                            availableEpisodes.forEach{ep->
                                Row(Modifier.fillMaxWidth().clickable(enabled=!downloadStarting){
                                    downloadEpisodes=if(ep in downloadEpisodes)downloadEpisodes-ep else downloadEpisodes+ep
                                }.padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
                                    val checked=ep in downloadEpisodes
                                    Box(Modifier.size(22.dp).clip(CircleShape).background(if(checked)TvPlayerGold else Color.Transparent)
                                        .border(1.5.dp,if(checked)TvPlayerGold else TvPlayerMuted,CircleShape),contentAlignment=Alignment.Center){
                                        if(checked)Text("✓",color=Color.Black,fontSize=14.sp,fontWeight=FontWeight.Bold)
                                    }
                                    Column(Modifier.padding(start=12.dp)){
                                        Text("S"+downloadSeason.toString().padStart(2,'0')+" E"+ep.toString().padStart(2,'0'),color=Color.White,fontSize=16.sp)
                                        Text(listOfNotNull(
                                            downloadMetadata[ep]?.first?.takeIf{it>0L}?.let(::tvFormatDownloadBytes)?:if(downloadMetadataLoading)null else "Size on download",
                                            downloadMetadata[ep]?.second?.takeIf{it>0L}?.let{tvTime(it*1000L)},
                                            downloadQuality
                                        ).joinToString(" • "),color=TvPlayerMuted,fontSize=11.sp)
                                    }
                                }
                            }
                        }else{
                            Text(item.title,color=Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(vertical=18.dp))
                            Text(listOfNotNull(
                                downloadMetadata[0]?.first?.takeIf{it>0L}?.let(::tvFormatDownloadBytes)?:if(downloadMetadataLoading)null else "Size on download",
                                downloadMetadata[0]?.second?.takeIf{it>0L}?.let{tvTime(it*1000L)},
                                downloadQuality
                            ).joinToString(" • "),color=TvPlayerMuted,fontSize=11.sp)
                        }
                    }
                    Row(Modifier.fillMaxWidth().background(Color(0xFF111111)).padding(start=14.dp,end=14.dp,top=10.dp,bottom=10.dp),
                        horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                        if(item.isSeries){
                            val allSelected=availableEpisodes.isNotEmpty()&&downloadEpisodes.size==availableEpisodes.size
                            TvPlayerAction(if(allSelected)"saved" else "add",if(allSelected)"Deselect All" else "Select All",{
                                if(!downloadStarting)downloadEpisodes=if(allSelected)emptySet()else availableEpisodes.toSet()
                            },modifier=Modifier.weight(1f))
                        }else{
                            Text(item.title.take(18),color=Color.White,fontSize=13.sp,modifier=Modifier.weight(1f),maxLines=1)
                        }
                        var downloadButtonFocused by remember{mutableStateOf(false)}
                        Box(Modifier.weight(1.7f).clip(RoundedCornerShape(9.dp))
                            .background(TvPlayerGoldShine)
                            .onFocusChanged{downloadButtonFocused=it.isFocused}
                            .background(if(downloadButtonFocused)Color.White.copy(alpha=.10f)else Color.Transparent,RoundedCornerShape(9.dp))
                            .clickable(enabled=!downloadStarting&&(!item.isSeries||downloadEpisodes.isNotEmpty())){
                                downloadStarting=true
                                scope.launch{
                                    try{
                                        val d=detail?:SparkBoxCoreRepository.playbackDetail(item).also{detail=it}
                                        val targets=if(item.isSeries)downloadEpisodes.sorted() else listOf(0)
                                        var started=0
                                        val preferredSubtitleLanguage=if(importedEnabled)imported?.language.orEmpty()
                                            else subtitles.firstOrNull{it.label==selectedSubtitle}?.language?:subtitles.firstOrNull()?.language.orEmpty()
                                        for(ep in targets){
                                            val payload=runCatching{SparkBoxCoreRepository.streamsFast(d,if(item.isSeries)downloadSeason else 0,if(item.isSeries)ep else 0,item.isSeries)}.getOrNull()
                                            val options=(payload?.let{tvParseStreams(it)}.orEmpty()+if(item.isSeries)emptyList() else allStreams).distinctBy{it.url}
                                            val candidates=options.filter{stream->
                                                val path=stream.url.substringBefore("?").lowercase()
                                                (path.endsWith(".mp4")||path.endsWith(".m3u8")||stream.kind.lowercase() in listOf("mp4","file","direct","hls","m3u8"))&&tvDownloadQualityMatches(stream,downloadQuality)
                                            }
                                            val chosen=candidates.firstOrNull{it.url==downloadStreamUrl}?:candidates.firstOrNull{it.label==selectedStream?.label}?:candidates.firstOrNull()
                                            if(chosen!=null){
                                                var episodeTracks=payload?.let{tvParseSubtitles(it)}.orEmpty()
                                                if(tvLanguage(preferredSubtitleLanguage)=="Bangla"&&episodeTracks.none{tvLanguage(it.language.ifBlank{it.label})=="Bangla"}){
                                                    val bangla=TvBanglaSubtitleRepository.findForPlayback(context,item.title,item.year,item.isSeries,downloadSeason,ep)
                                                        .map{TvPlayerSubtitle(it.label,it.url,"bn")}
                                                    episodeTracks=(episodeTracks+bangla).distinctBy{it.url}
                                                }
                                                var subtitleDocument=if(ep==episode&&importedEnabled)imported else null
                                                if(subtitleDocument==null){
                                                    val preferred=episodeTracks.firstOrNull{
                                                        preferredSubtitleLanguage.isNotBlank()&&tvLanguage(it.language.ifBlank{it.label})==tvLanguage(preferredSubtitleLanguage)
                                                    }?:if(preferredSubtitleLanguage.isBlank())episodeTracks.firstOrNull() else null
                                                    if(preferred!=null){
                                                        subtitleDocument=runCatching{loadTvPlayerSubtitleDocument(context,preferred)}
                                                            .onFailure{android.util.Log.w("FLIXORA_DOWNLOAD","Subtitle sidecar could not be fetched",it)}.getOrNull()
                                                    }
                                                }
                                                if(subtitleDocument==null){
                                                    runCatching{
                                                        val providerOptions=TvSubtitleProviderRepository.search(item.title,item.year,item.isSeries,downloadSeason,ep)
                                                        val preferred=providerOptions.firstOrNull{tvLanguage(it.language)==tvLanguage(preferredSubtitleLanguage)}
                                                            ?:providerOptions.firstOrNull{it.language.equals("en",true)}
                                                            ?:providerOptions.firstOrNull()
                                                        preferred?.let{TvSubtitleProviderRepository.download(context,it,item.isSeries,downloadSeason,ep)}
                                                    }.onSuccess{if(it!=null)subtitleDocument=it}
                                                        .onFailure{android.util.Log.w("FLIXORA_DOWNLOAD","Provider subtitle could not be saved for offline playback",it)}
                                                }
                                                val label=if(item.isSeries)"S"+downloadSeason.toString().padStart(2,'0')+" E"+ep.toString().padStart(2,'0') else item.title
                                                val metadata=downloadMetadata[ep]
                                                FlixoraDownloadStore.enqueue(context,item.title,label,item.cover,chosen.url,chosen.headers,downloadQuality,
                                                    metadata?.second?:0L,item.rating,if(item.isSeries)"Series" else "Movie",
                                                    subtitleDocument?.toSrtText(),subtitleDocument?.language?:preferredSubtitleLanguage,
                                                    chosen.quality.ifBlank{chosen.label})
                                                started++
                                            }
                                        }
                                        if(started==0)throw IllegalStateException("This download is not available right now. Please try again.")
                                        Toast.makeText(context,started.toString()+" download(s) added to FLIXORA Downloads.",Toast.LENGTH_SHORT).show()
                                        showDownloadDialog=false
                                    }catch(failure:Exception){
                                        Toast.makeText(context,"Download could not start. Please try again.",Toast.LENGTH_LONG).show()
                                    }finally{downloadStarting=false}
                                }
                            }.padding(vertical=14.dp),contentAlignment=Alignment.Center){
                            Text(if(downloadStarting)"Preparing…" else "↓  Download",color=Color(0xFF080808),fontSize=16.sp,fontWeight=FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun TvSubtitleSplitPopup(
    modifier:Modifier,
    entryFocusRequester:FocusRequester,
    streams:List<TvPlayerStream>,
    subtitles:List<TvPlayerSubtitle>,
    imported:FlixoraSubtitleDocument?,
    importedEnabled:Boolean,
    selectedSubtitle:String?,
    selectedStream:TvPlayerStream?,
    providerOptions:List<TvSubtitleOption>,
    providerLoading:Boolean,
    providerMessage:String?,
    bilingualEnabled:Boolean,
    delayMs:Long,
    onClose:()->Unit,
    onSelectStream:(TvPlayerStream)->Unit,
    onSelectSubtitle:(String)->Unit,
    onSelectImported:()->Unit,
    onToggleSubtitle:(Boolean)->Unit,
    onBilingualChange:(Boolean)->Unit,
    onSearch:()->Unit,
    onDownload:(TvSubtitleOption)->Unit,
    onImport:()->Unit,
    onStyle:()->Unit,
    onDelayChange:(Long)->Unit
){
    val line=Color.White.copy(alpha=.13f)
    Row(modifier.clip(RoundedCornerShape(13.dp)).background(Color(0xB8090909))
        .border(1.dp,Color.White.copy(alpha=.16f),RoundedCornerShape(13.dp))){
        Column(Modifier.weight(.92f).fillMaxHeight()){
            Text("Audio",color=Color.White,fontSize=22.sp,modifier=Modifier.fillMaxWidth().padding(horizontal=17.dp,vertical=17.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=17.dp)){
                streams.distinctBy{it.language.ifBlank{it.label}}.forEach{stream->
                    val language=tvLanguage(stream.language.ifBlank{stream.label})
                    if(language!="Unknown language")TvPlayerChoice(language,selectedStream?.url==stream.url){onSelectStream(stream)}
                }
            }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(line))
        Column(Modifier.weight(1.38f).fillMaxHeight()){
            Row(Modifier.fillMaxWidth().padding(start=17.dp,end=13.dp,top=15.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically){
                Text("Subtitle",color=Color.White,fontSize=22.sp,modifier=Modifier.weight(1f))
                TvPlayerTextAction("‹ Back",onClose,focusRequester=entryFocusRequester,textSize=12.sp,accent=TvPlayerGold)
                TvGlassToggle(selectedSubtitle!=null||importedEnabled,onToggleSubtitle)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal=17.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically){
                Text("Bilingual",color=Color.White,fontSize=16.sp,modifier=Modifier.weight(1f))
                TvGlassToggle(bilingualEnabled,onBilingualChange)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=17.dp)){
                if(subtitles.isEmpty()&&imported==null)Text("No subtitle tracks found. Use Download to search Bangla and other languages.",color=Color.White.copy(alpha=.65f),fontSize=11.sp,modifier=Modifier.padding(vertical=8.dp))
                subtitles.forEach{track->
                    val language=tvLanguage(track.language.ifBlank{track.label})
                    if(language!="Unknown language")TvPlayerChoice(language,selectedSubtitle==track.label&&!importedEnabled){onSelectSubtitle(track.label)}
                }
                if(imported!=null&&selectedSubtitle==null)TvPlayerChoice(if(imported.language=="und")"Imported subtitle" else tvLanguage(imported.language),importedEnabled,onClick=onSelectImported)
                providerOptions.forEach{option->
                    TvPlayerProviderChoice(option,onDownload)
                }
                Row(Modifier.fillMaxWidth().padding(vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    TvPlayerButton(if(providerLoading)"Searching…" else "Download","",onSearch,true)
                    TvPlayerButton("Import","",onImport,true)
                }
                providerMessage?.let{Text(it,color=Color.White.copy(alpha=.65f),fontSize=10.sp,modifier=Modifier.padding(vertical=5.dp))}
            }
            var styleFocused by remember { mutableStateOf(false) }
            Row(Modifier.fillMaxWidth().height(72.dp),verticalAlignment=Alignment.CenterVertically){
                Row(Modifier.weight(.85f).fillMaxHeight()
                    .background(if(styleFocused)Color.White.copy(alpha=.08f)else Color.Transparent)
                    .onFocusChanged{styleFocused=it.isFocused}.clickable(onClick=onStyle).padding(horizontal=10.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
                    Text("▧ Style",color=Color.White,fontSize=16.sp)
                }
                Box(Modifier.width(1.dp).height(42.dp).background(line))
                Column(Modifier.weight(1.4f).fillMaxHeight(),verticalArrangement=Arrangement.Center){
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceEvenly){
                        TvPlayerTextAction("−",{onDelayChange((delayMs-500L).coerceAtLeast(-10000L))},textSize=22.sp,accent=TvPlayerGold)
                        Text(String.format(Locale.US,"%+.1fs",delayMs/1000.0),color=Color.White,fontSize=11.sp)
                        TvPlayerTextAction("+",{onDelayChange((delayMs+500L).coerceAtMost(10000L))},textSize=22.sp,accent=TvPlayerGold)
                    }
                    TvPlayerTextAction("Reset",{onDelayChange(0L)},modifier=Modifier.align(Alignment.CenterHorizontally),textSize=9.sp,accent=TvPlayerMuted)
                }
            }
        }
    }
}

@Composable
private fun TvGlassToggle(enabled:Boolean,onChange:(Boolean)->Unit){
    var focused by remember{mutableStateOf(false)}
    Box(
        Modifier.width(46.dp).height(25.dp).clip(RoundedCornerShape(20.dp))
            .background(if(enabled)TvPlayerGold else Color(0xFF555555))
            .onFocusChanged{focused=it.isFocused}.clickable{onChange(!enabled)}
            .padding(3.dp),
        contentAlignment=if(enabled)Alignment.CenterEnd else Alignment.CenterStart
    ){
        Box(Modifier.size(19.dp).clip(CircleShape).background(Color.White))
    }
}

@Composable
private fun Modifier.tvPlayerFocusRoute(
    left:FocusRequester?=null,
    right:FocusRequester?=null,
    up:FocusRequester?=null,
    down:FocusRequester?=null
):Modifier = focusProperties {
    if(left!=null)this.left=left
    if(right!=null)this.right=right
    if(up!=null)this.up=up
    if(down!=null)this.down=down
}

@Composable
private fun TvPlayerTextAction(
    label:String,
    onClick:()->Unit,
    modifier:Modifier=Modifier,
    focusRequester:FocusRequester?=null,
    textSize:androidx.compose.ui.unit.TextUnit=12.sp,
    accent:Color=Color.White,
    leftFocus:FocusRequester?=null,
    rightFocus:FocusRequester?=null,
    upFocus:FocusRequester?=null,
    downFocus:FocusRequester?=null
){
    var focused by remember{mutableStateOf(false)}
    Text(label,color=if(focused)TvPlayerGold else accent,fontSize=textSize,
        modifier=modifier.then(if(focusRequester!=null)Modifier.focusRequester(focusRequester)else Modifier)
            .tvPlayerFocusRoute(leftFocus,rightFocus,upFocus,downFocus)
            .clip(RoundedCornerShape(6.dp))
            .background(if(focused)TvPlayerGold.copy(alpha=.24f)else Color.Transparent)
            .border(if(focused)BorderStroke(1.5.dp,TvPlayerGold)else BorderStroke(1.dp,Color.White.copy(alpha=.24f)),RoundedCornerShape(6.dp))
            .onFocusChanged{focused=it.isFocused}
            .clickable(onClick=onClick)
            .padding(horizontal=7.dp,vertical=5.dp))
}

@Composable
private fun TvPlayerProviderChoice(option:TvSubtitleOption,onClick:(TvSubtitleOption)->Unit){
    var focused by remember(option.downloadUrl,option.releaseName){mutableStateOf(false)}
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp))
            .background(if(focused)TvPlayerGold.copy(alpha=.20f)else Color.Transparent)
            .border(if(focused)BorderStroke(1.5.dp,TvPlayerGold)else BorderStroke(1.dp,Color.White.copy(alpha=.20f)),RoundedCornerShape(7.dp))
            .onFocusChanged{focused=it.isFocused}.clickable{onClick(option)}
            .padding(vertical=8.dp),
        verticalAlignment=Alignment.CenterVertically
    ){
        Column(Modifier.weight(1f)){
            Text(tvLanguage(option.language),color=Color.White,fontSize=13.sp)
            Text(option.provider+" · "+option.releaseName.take(26),color=TvPlayerMuted,fontSize=10.sp,maxLines=1)
        }
        Text("↓",color=TvPlayerGold,fontSize=18.sp)
    }
}

@Composable
private fun TvPlayerSelectorChip(label:String,selected:Boolean,onClick:()->Unit){
    var focused by remember{mutableStateOf(false)}
    val shape=RoundedCornerShape(18.dp)
    Text(label,color=if(selected)Color.Black else Color.White,fontSize=12.sp,fontWeight=FontWeight.Medium,
        modifier=Modifier.clip(shape).background(if(selected)Color.White else Color(0xFF191919))
            .background(if(focused && !selected)TvPlayerGold.copy(alpha=.24f)else Color.Transparent,shape)
            .border(if(focused)BorderStroke(1.5.dp,TvPlayerGold)else BorderStroke(1.dp,Color.White.copy(alpha=.24f)),shape)
            .onFocusChanged{focused=it.isFocused}.clickable(onClick=onClick)
            .padding(horizontal=13.dp,vertical=8.dp))
}

@Composable
private fun TvPlayerSpeedButton(
    speed:Float,onClick:()->Unit,focusRequester:FocusRequester?=null,
    leftFocus:FocusRequester?=null,rightFocus:FocusRequester?=null,
    upFocus:FocusRequester?=null,downFocus:FocusRequester?=null
){
    var focused by remember{mutableStateOf(false)}
    Text(speed.toString()+"x",color=TvPlayerGold,fontSize=11.sp,fontWeight=FontWeight.ExtraBold,
        modifier=Modifier.then(if(focusRequester!=null)Modifier.focusRequester(focusRequester)else Modifier)
            .tvPlayerFocusRoute(leftFocus,rightFocus,upFocus,downFocus)
            .clip(RoundedCornerShape(8.dp))
            .background(if(focused)TvPlayerGold.copy(alpha=.24f)else Color.Transparent)
            .border(if(focused)BorderStroke(1.5.dp,TvPlayerGold)else BorderStroke(1.dp,Color.White.copy(alpha=.24f)),RoundedCornerShape(8.dp))
            .onFocusChanged{focused=it.isFocused}.clickable(onClick=onClick)
            .padding(horizontal=8.dp,vertical=7.dp))
}

@Composable
private fun TvPlayerIconButton(
    glyph:String,
    accent:Color,
    surface:Color,
    onClick:()->Unit,
    large:Boolean=false,
    focusRequester:FocusRequester?=null,
    leftFocus:FocusRequester?=null,rightFocus:FocusRequester?=null,
    upFocus:FocusRequester?=null,downFocus:FocusRequester?=null
){
    var focused by remember{mutableStateOf(false)}
    Box(
        Modifier.then(if(focusRequester!=null)Modifier.focusRequester(focusRequester)else Modifier)
            .tvPlayerFocusRoute(leftFocus,rightFocus,upFocus,downFocus)
            .padding(horizontal=3.dp).size(if(large)58.dp else 42.dp)
            .clip(CircleShape).background(surface)
            .background(if(focused)TvPlayerGold.copy(alpha=.24f)else surface,CircleShape)
            .border(if(focused)BorderStroke(2.dp,TvPlayerGold)else BorderStroke(1.dp,Color.White.copy(alpha=.34f)),CircleShape)
            .onFocusChanged{focused=it.isFocused}.clickable(onClick=onClick)
            .graphicsLayer{val scale=if(focused)1.10f else 1f;scaleX=scale;scaleY=scale},
        contentAlignment=Alignment.Center
    ){
        TvPlayerGlyph(glyph,accent,if(large)29.dp else 21.dp)
    }
}

@Composable
private fun TvPlayerControlPill(
    glyph:String,label:String,onClick:()->Unit,focusRequester:FocusRequester?=null,
    leftFocus:FocusRequester?=null,rightFocus:FocusRequester?=null,
    upFocus:FocusRequester?=null,downFocus:FocusRequester?=null
){
    var focused by remember{mutableStateOf(false)}
    Row(
        Modifier.then(if(focusRequester!=null)Modifier.focusRequester(focusRequester)else Modifier)
            .tvPlayerFocusRoute(leftFocus,rightFocus,upFocus,downFocus)
            .padding(start=7.dp).clip(RoundedCornerShape(18.dp))
            .background(Color(0xAA111111))
            .background(if(focused)TvPlayerGold.copy(alpha=.22f)else Color.Transparent,RoundedCornerShape(18.dp))
            .border(if(focused)BorderStroke(2.dp,TvPlayerGold)else BorderStroke(1.dp,Color.White.copy(alpha=.28f)),RoundedCornerShape(18.dp))
            .onFocusChanged{focused=it.isFocused}.clickable(onClick=onClick)
            .padding(horizontal=10.dp,vertical=7.dp),
        verticalAlignment=Alignment.CenterVertically
    ){
        TvPlayerGlyph(glyph,TvPlayerGold,18.dp)
        Spacer(Modifier.width(5.dp))
        Text(label,color=Color.White,fontSize=10.sp,fontFamily=TvPlayerRoboto)
    }
}

@Composable
private fun TvPlayerGlyph(name:String,color:Color,iconSize:androidx.compose.ui.unit.Dp){
    Box(Modifier.size(iconSize),contentAlignment=Alignment.Center){
        Canvas(Modifier.fillMaxSize()){
            val sx=size.width/24f
            val sy=size.height/24f
            fun p(x:Float,y:Float)=Offset(x*sx,y*sy)
            val sw=1.9.dp.toPx()
            when(name){
                "rewind","forward"->{
                    val rev=name=="rewind"
                    drawArc(color,if(rev)205f else -25f,250f,false,Offset(3f*sx,3f*sy),Size(18f*sx,18f*sy),style=Stroke(sw,cap=androidx.compose.ui.graphics.StrokeCap.Round))
                    val arrow=Path().apply{
                        if(rev){moveTo(3f*sx,8f*sy);lineTo(3f*sx,3f*sy);lineTo(8f*sx,4f*sy)}
                        else{moveTo(21f*sx,8f*sy);lineTo(21f*sx,3f*sy);lineTo(16f*sx,4f*sy)}
                    }
                    drawPath(arrow,color,style=Stroke(sw,cap=androidx.compose.ui.graphics.StrokeCap.Round))
                }
                "play"->drawPath(Path().apply{moveTo(7f*sx,4f*sy);lineTo(19f*sx,12f*sy);lineTo(7f*sx,20f*sy);close()},color)
                "pause"->{drawRoundRect(color,Offset(6f*sx,4f*sy),Size(4f*sx,16f*sy),androidx.compose.ui.geometry.CornerRadius(1f*sx));drawRoundRect(color,Offset(14f*sx,4f*sy),Size(4f*sx,16f*sy),androidx.compose.ui.geometry.CornerRadius(1f*sx))}
                "fullscreen"->{
                    listOf(Triple(4f to 9f,4f to 4f,9f to 4f),Triple(15f to 4f,20f to 4f,20f to 9f),Triple(4f to 15f,4f to 20f,9f to 20f),Triple(15f to 20f,20f to 20f,20f to 15f)).forEach{(a,b,c)->
                        drawLine(color,p(a.first,a.second),p(b.first,b.second),sw,cap=androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(color,p(b.first,b.second),p(c.first,c.second),sw,cap=androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
                "subtitle"->{drawRoundRect(color,Offset(2f*sx,4f*sy),Size(20f*sx,16f*sy),androidx.compose.ui.geometry.CornerRadius(3f*sx),style=Stroke(sw));drawLine(color,p(6f,10f),p(11f,10f),sw);drawLine(color,p(13f,10f),p(18f,10f),sw);drawLine(color,p(6f,14f),p(10f,14f),sw);drawLine(color,p(14f,14f),p(18f,14f),sw)}
                "lock","unlock"->{
                    drawRoundRect(color,Offset(4f*sx,10f*sy),Size(16f*sx,11f*sy),androidx.compose.ui.geometry.CornerRadius(2f*sx),style=Stroke(sw))
                    if(name=="lock")drawArc(color,180f,180f,false,Offset(7f*sx,4f*sy),Size(10f*sx,12f*sy),style=Stroke(sw,cap=androidx.compose.ui.graphics.StrokeCap.Round))
                    else drawArc(color,205f,130f,false,Offset(7f*sx,4f*sy),Size(10f*sx,12f*sy),style=Stroke(sw,cap=androidx.compose.ui.graphics.StrokeCap.Round))
                    drawCircle(color,1.2f*sx,p(12f,15f))
                }
                "audio"->{drawPath(Path().apply{moveTo(3f*sx,9f*sy);lineTo(7f*sx,9f*sy);lineTo(12f*sx,5f*sy);lineTo(12f*sx,19f*sy);lineTo(7f*sx,15f*sy);lineTo(3f*sx,15f*sy);close()},color);drawArc(color,-50f,100f,false,Offset(9f*sx,6f*sy),Size(12f*sx,12f*sy),style=Stroke(sw))}
                "settings"->{drawCircle(color,7f*sx,p(12f,12f),style=Stroke(sw));drawCircle(color,2f*sx,p(12f,12f));for(i in 0..7){val angle=i*Math.PI/4;drawLine(color,p((12+8*kotlin.math.cos(angle)).toFloat(),(12+8*kotlin.math.sin(angle)).toFloat()),p((12+10*kotlin.math.cos(angle)).toFloat(),(12+10*kotlin.math.sin(angle)).toFloat()),sw,cap=androidx.compose.ui.graphics.StrokeCap.Round)}}
                "pip"->{drawRoundRect(color,Offset(2f*sx,4f*sy),Size(20f*sx,16f*sy),androidx.compose.ui.geometry.CornerRadius(2f*sx),style=Stroke(sw));drawRoundRect(color,Offset(11f*sx,11f*sy),Size(8f*sx,6f*sy),androidx.compose.ui.geometry.CornerRadius(1f*sx))}
                "fit"->{drawRoundRect(color,Offset(2f*sx,5f*sy),Size(20f*sx,14f*sy),androidx.compose.ui.geometry.CornerRadius(2f*sx),style=Stroke(sw));drawLine(color,p(5f,12f),p(19f,12f),sw)}
                "back"->{drawLine(color,p(19f,12f),p(5f,12f),sw,cap=androidx.compose.ui.graphics.StrokeCap.Round);drawLine(color,p(5f,12f),p(12f,5f),sw,cap=androidx.compose.ui.graphics.StrokeCap.Round);drawLine(color,p(5f,12f),p(12f,19f),sw,cap=androidx.compose.ui.graphics.StrokeCap.Round)}
                "previous","next"->{val rev=name=="previous";drawLine(color,p(if(rev)18f else 6f,4f),p(if(rev)18f else 6f,20f),sw);val path=Path().apply{if(rev){moveTo(15f*sx,5f*sy);lineTo(6f*sx,12f*sy);lineTo(15f*sx,19f*sy)}else{moveTo(9f*sx,5f*sy);lineTo(18f*sx,12f*sy);lineTo(9f*sx,19f*sy)};close()};drawPath(path,color)}
                "add","saved"->{drawRoundRect(color,Offset(3f*sx,3f*sy),Size(18f*sx,18f*sy),androidx.compose.ui.geometry.CornerRadius(3f*sx),style=Stroke(sw));drawLine(color,p(12f,7f),p(12f,17f),sw);drawLine(color,p(7f,12f),p(17f,12f),sw)}
                "share"->{drawCircle(color,2.5f*sx,p(6f,12f));drawCircle(color,2.5f*sx,p(18f,5f));drawCircle(color,2.5f*sx,p(18f,19f));drawLine(color,p(8f,11f),p(16f,6f),sw);drawLine(color,p(8f,13f),p(16f,18f),sw)}
                "download","downloads"->{drawLine(color,p(12f,3f),p(12f,15f),sw,cap=androidx.compose.ui.graphics.StrokeCap.Round);drawLine(color,p(7f,10f),p(12f,15f),sw,cap=androidx.compose.ui.graphics.StrokeCap.Round);drawLine(color,p(17f,10f),p(12f,15f),sw,cap=androidx.compose.ui.graphics.StrokeCap.Round);drawLine(color,p(4f,20f),p(20f,20f),sw,cap=androidx.compose.ui.graphics.StrokeCap.Round)}
                else->drawCircle(color,7f*sx,p(12f,12f),style=Stroke(sw))
            }
        }
        if(name=="rewind"||name=="forward")Text("10",color=color,fontSize=7.sp,fontWeight=FontWeight.Bold)
    }
}

@Composable
private fun TvPlayerAction(
    glyph:String,label:String,onClick:()->Unit,primary:Boolean=false,modifier:Modifier=Modifier,
    focusRequester:FocusRequester?=null,leftFocus:FocusRequester?=null,rightFocus:FocusRequester?=null,
    upFocus:FocusRequester?=null,downFocus:FocusRequester?=null
){
    var focused by remember{mutableStateOf(false)}
    val shape=RoundedCornerShape(22.dp)
    Row(
        modifier.then(if(focusRequester!=null)Modifier.focusRequester(focusRequester)else Modifier)
            .tvPlayerFocusRoute(leftFocus,rightFocus,upFocus,downFocus)
            .clip(shape).background(Color(0xFF202020))
            .background(if(focused)TvPlayerGold.copy(alpha=.22f)else Color.Transparent,shape)
            .border(if(focused)BorderStroke(1.5.dp,TvPlayerGold)else BorderStroke(1.dp,Color.White.copy(alpha=.22f)),shape)
            .onFocusChanged{focused=it.isFocused}.clickable(onClick=onClick)
            .padding(horizontal=15.dp,vertical=11.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)
    ){
        TvPlayerGlyph(glyph,TvPlayerGold,18.dp)
        Text(label,color=Color.White,fontSize=12.sp,fontWeight=FontWeight.Medium,maxLines=1)
    }
}

@Composable
private fun TvPlayerButton(symbol:String,label:String,onClick:()->Unit,compact:Boolean,primary:Boolean=false,focusRequester:FocusRequester?=null){
    var focused by remember{mutableStateOf(false)}
    if(symbol=="ⓘ"){
        Box(
            Modifier.then(if(focusRequester!=null)Modifier.focusRequester(focusRequester)else Modifier)
                .size(40.dp).clip(CircleShape)
                .background(if(focused)TvPlayerGold.copy(alpha=.24f)else Color.Transparent)
                .border(if(focused)BorderStroke(2.dp,TvPlayerGold)else BorderStroke(1.2.dp,Color.White.copy(alpha=.82f)),CircleShape)
                .onFocusChanged{focused=it.isFocused}.clickable(onClick=onClick),
            contentAlignment=Alignment.Center
        ){
            Text(symbol,color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Bold,fontFamily=TvPlayerRoboto)
        }
    }else{
        Row(
            Modifier.then(if(focusRequester!=null)Modifier.focusRequester(focusRequester)else Modifier)
                .clip(RoundedCornerShape(18.dp))
                .background(if(primary)Color.White else Color(0xFF191919))
                .background(if(focused && !primary)TvPlayerGold.copy(alpha=.24f)else Color.Transparent)
                .border(if(focused)BorderStroke(1.5.dp,TvPlayerGold)else BorderStroke(1.dp,Color.White.copy(alpha=.22f)),RoundedCornerShape(18.dp))
                .onFocusChanged{focused=it.isFocused}.clickable(onClick=onClick)
                .padding(horizontal=13.dp,vertical=8.dp),
            verticalAlignment=Alignment.CenterVertically
        ){
            Text(symbol,color=if(primary)Color.Black else Color.White,fontSize=12.sp,fontWeight=FontWeight.Medium,fontFamily=TvPlayerRoboto)
        }
    }
}
@Composable
private fun TvPlayerChoice(label:String,selected:Boolean,onClick:()->Unit){
    var focused by remember{mutableStateOf(false)};val shape=RoundedCornerShape(7.dp)
    Row(Modifier.fillMaxWidth().clip(shape).background(if(focused)TvPlayerGold.copy(alpha=.22f)else Color.Transparent)
        .border(if(focused)BorderStroke(1.5.dp,TvPlayerGold)else BorderStroke(1.dp,Color.White.copy(alpha=.20f)),shape)
        .onFocusChanged{focused=it.isFocused}.clickable(onClick = onClick).padding(horizontal=12.dp,vertical=10.dp),
        verticalAlignment=Alignment.CenterVertically){
        Text(label,color=Color.White,fontSize=12.sp,fontFamily=TvPlayerRoboto,modifier=Modifier.weight(1f))
        if(selected)Text("✓",color=TvPlayerGold,fontWeight=FontWeight.Bold)
    }
}
