package com.flixora.nativetv
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.flixora.nativetv.data.SparkBoxCoreRepository
import com.flixora.nativetv.data.TvHomeSection
import com.flixora.nativetv.data.TvMediaItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
private val Black=Color(0xFF080808);private val Panel=Color(0xFF171717);private val Gold=Color(0xFFD6AD45);private val Muted=Color(0xFFAAAAAA)
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);window.setBackgroundDrawableResource(android.R.color.black);setContent{MaterialTheme{Surface(Modifier.fillMaxSize(),color=Black){FlixoraTvApp()}}}}}
@Composable private fun FlixoraTvApp(){
 val context=androidx.compose.ui.platform.LocalContext.current;val scope=rememberCoroutineScope()
 val sections=remember{mutableStateListOf<TvHomeSection>()};val saved=remember{mutableStateListOf<TvMediaItem>()}
 var tab by remember{mutableStateOf("Home")};var selected by remember{mutableStateOf<TvMediaItem?>(null)};var detail by remember{mutableStateOf<JSONObject?>(null)}
 var player by remember{mutableStateOf<ExoPlayer?>(null)};var query by remember{mutableStateOf("")};var results by remember{mutableStateOf<List<TvMediaItem>>(emptyList())}
 var busy by remember{mutableStateOf(false)};var status by remember{mutableStateOf("Loading FLIXORA…")}
 fun stop(){player?.release();player=null}
 BackHandler(enabled=player!=null||selected!=null){if(player!=null)stop()else{selected=null;detail=null}}
 LaunchedEffect(Unit){busy=true;runCatching{SparkBoxCoreRepository.setSafeContentFilter();SparkBoxCoreRepository.loadHome()}.onSuccess{sections.addAll(it);status=if(it.isEmpty())"No content available." else ""}.onFailure{status=it.message?:"Unable to load content."};busy=false}
 LaunchedEffect(tab,query){if(tab=="Search"&&query.isNotBlank()){delay(400);results=runCatching{SparkBoxCoreRepository.search(query)}.getOrDefault(emptyList())}}
 fun open(m:TvMediaItem){selected=m;detail=null;scope.launch{detail=runCatching{SparkBoxCoreRepository.detail(m)}.getOrNull()}}
 fun watch(m:TvMediaItem){busy=true;status="Preparing playback…";scope.launch{val resolved=runCatching{val d=SparkBoxCoreRepository.playbackDetail(m);val s=SparkBoxCoreRepository.streams(d,isSeries=m.isSeries);val a=s.optJSONArray("links")?:error("No playable stream found");val link=(0 until a.length()).asSequence().mapNotNull{a.optJSONObject(it)}.firstOrNull{it.optString("url").startsWith("http")}?:error("No playable stream found");val raw=link.optJSONObject("headers");val headers=buildMap{if(raw!=null){val keys=raw.keys();while(keys.hasNext()){val key=keys.next();put(key,raw.optString(key))}}};link.optString("url") to headers};resolved.onSuccess{stream->stop();val http=DefaultHttpDataSource.Factory().setDefaultRequestProperties(stream.second);val data=DefaultDataSource.Factory(context,http);val media=DefaultMediaSourceFactory(data);player=ExoPlayer.Builder(context).setMediaSourceFactory(media).build().apply{setMediaItem(ExoMediaItem.fromUri(stream.first));prepare();playWhenReady=true};status=""}.onFailure{status=it.message?:"Playback could not start."};busy=false}}
 Box(Modifier.fillMaxSize().background(Black)){
  when{
   player!=null->Box(Modifier.fillMaxSize()){AndroidView(factory={PlayerView(it).apply{useController=true}},update={it.player=player},modifier=Modifier.fillMaxSize());ActionButton("Back to FLIXORA",Modifier.align(Alignment.TopStart).padding(24.dp)){stop()}}
   selected!=null->Details(selected!!,detail,{selected=null;detail=null},{watch(selected!!)},{if(saved.none{it.id==selected!!.id})saved.add(selected!!)})
   else->Column(Modifier.fillMaxSize().padding(horizontal=42.dp,vertical=22.dp)){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){Row(verticalAlignment=Alignment.Bottom){Text("FLIXORA",color=Color.White,fontSize=29.sp,fontWeight=FontWeight.Black,letterSpacing=2.sp);Spacer(Modifier.width(10.dp));Text("NATIVE TV",color=Gold,fontSize=11.sp,fontWeight=FontWeight.Bold)};Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("Home","Browse","Search","Saved","Me").forEach{Nav(it,tab==it){tab=it}}}}
    Spacer(Modifier.height(20.dp))
    when(tab){
     "Home"->if(sections.isEmpty())Center(if(busy)"Loading…" else status)else LazyColumn(verticalArrangement=Arrangement.spacedBy(17.dp)){val hero=sections.firstOrNull{it.isBanner}?.items?.firstOrNull();if(hero!=null)item{Hero(hero){open(hero)}};items(sections.filterNot{it.isBanner&&it.items.size==1}){s->MediaRow(s.title,s.items){open(it)}}}
     "Browse"->{val all=sections.flatMap{it.items}.distinctBy{it.id};LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp)){item{Text("Browse",color=Color.White,fontSize=26.sp,fontWeight=FontWeight.Bold)};items(all.chunked(6)){r->Row(horizontalArrangement=Arrangement.spacedBy(13.dp)){r.forEach{Poster(it){open(it)}}}}}}
     "Search"->Column(Modifier.fillMaxSize()){Text("Search",color=Color.White,fontSize=26.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(12.dp));BasicTextField(query,{query=it},singleLine=true,textStyle=TextStyle(color=Color.White,fontSize=18.sp),modifier=Modifier.fillMaxWidth(.55f).background(Panel,RoundedCornerShape(9.dp)).padding(14.dp),decorationBox={inner->Box{if(query.isEmpty())Text("Search movies and series",color=Muted);inner()}});Spacer(Modifier.height(16.dp));LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp)){items(results){Poster(it){open(it)}}}}
     "Saved"->if(saved.isEmpty())Center("Your saved titles will appear here.")else LazyColumn{items(saved){m->Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){Poster(m){open(m)};Column(Modifier.weight(1f)){Text(m.title,color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold);Text(m.year+" • "+m.rating,color=Gold)};ActionButton("Remove",Modifier){saved.removeAll{it.id==m.id}}}}}
     else->Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.Center){Text("FLIXORA",color=Color.White,fontSize=30.sp,fontWeight=FontWeight.Bold);Text("Native Android TV",color=Gold,fontSize=16.sp)}
    }
   }
  }
  if(busy&&selected!=null)Text(status,color=Gold,modifier=Modifier.align(Alignment.BottomCenter).padding(18.dp))
 }
}
@Composable private fun Nav(label:String,selected:Boolean,onClick:()->Unit){var focused by remember{mutableStateOf(false)};val active=selected||focused;Box(Modifier.width(94.dp).height(42.dp).onFocusChanged{focused=it.isFocused}.background(if(active)Color(0xFF28200D)else Panel,RoundedCornerShape(22.dp)).clickable(onClick=onClick).focusable(),contentAlignment=Alignment.Center){Text(label,color=if(active)Gold else Color.White,fontSize=13.sp,fontWeight=if(active)FontWeight.Bold else FontWeight.Medium)}}
@Composable private fun Hero(m:TvMediaItem,onClick:()->Unit){Box(Modifier.fillMaxWidth().height(230.dp).background(Panel,RoundedCornerShape(16.dp))){AsyncImage(m.backdrop.ifBlank{m.cover},null,Modifier.fillMaxSize());Column(Modifier.align(Alignment.BottomStart).padding(22.dp)){Text(m.title,color=Color.White,fontSize=26.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(m.year+" • "+m.rating,color=Gold);Spacer(Modifier.height(9.dp));ActionButton("View details",Modifier,onClick)}}}
@Composable private fun MediaRow(title:String,items:List<TvMediaItem>,onClick:(TvMediaItem)->Unit){Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text(title,color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold);Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(12.dp)){items.forEach{Poster(it){onClick(it)}}}}}
@Composable private fun Poster(m:TvMediaItem,onClick:()->Unit){var focused by remember{mutableStateOf(false)};Column(Modifier.width(126.dp).onFocusChanged{focused=it.isFocused}.background(if(focused)Color(0xFF28200D)else Panel,RoundedCornerShape(9.dp)).clickable(onClick=onClick).focusable().padding(6.dp)){AsyncImage(m.cover,m.title,Modifier.fillMaxWidth().aspectRatio(.68f).background(Color.DarkGray,RoundedCornerShape(6.dp)));Spacer(Modifier.height(5.dp));Text(m.title,color=Color.White,fontSize=12.sp,fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis);Text(m.year+" • "+m.rating,color=Gold,fontSize=10.sp,maxLines=1)}}
@Composable private fun Details(m:TvMediaItem,d:JSONObject?,back:()->Unit,watch:()->Unit,save:()->Unit){Box(Modifier.fillMaxSize().background(Black)){AsyncImage(m.backdrop.ifBlank{m.cover},null,Modifier.fillMaxWidth().fillMaxHeight(.58f));Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Black).padding(horizontal=42.dp,vertical=25.dp)){Text(m.title,color=Color.White,fontSize=29.sp,fontWeight=FontWeight.Bold);Text(m.year+" • "+m.rating+" • "+(if(m.isSeries)"Series" else "Movie"),color=Gold);Spacer(Modifier.height(8.dp));Text(m.description.ifBlank{d?.optString("description").orEmpty()},color=Muted,fontSize=14.sp,maxLines=3,overflow=TextOverflow.Ellipsis);Spacer(Modifier.height(14.dp));Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){ActionButton("Watch Now",Modifier,watch);ActionButton("Save",Modifier,save);ActionButton("Back",Modifier,back)}}}}
@Composable private fun ActionButton(label:String,modifier:Modifier,onClick:()->Unit){Button(onClick,modifier.height(42.dp),shape=RoundedCornerShape(9.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF28200D),contentColor=Gold)){Text(label,fontSize=13.sp,fontWeight=FontWeight.Bold)}}
@Composable private fun Center(t:String){Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text(t,color=Muted,fontSize=16.sp)}}
