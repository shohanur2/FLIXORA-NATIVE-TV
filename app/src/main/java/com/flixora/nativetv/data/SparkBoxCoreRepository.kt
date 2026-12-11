package com.flixora.nativetv.data
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.CompletableDeferred
import android.os.SystemClock
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONArray
import org.json.JSONObject
data class TvMediaItem(val id:String,val title:String,val isSeries:Boolean,val detailPath:String,val cover:String,val backdrop:String,val rating:String,val year:String,val genre:String,val country:String,val description:String,val durationMin:Int,val subjectType:Int,val sourceSection:String="",val language:String=""){
 fun toJson()=JSONObject().apply{put("id",id);put("title",title);put("isSeries",isSeries);put("detailPath",detailPath);put("cover",cover);put("backdrop",backdrop);put("rating",rating);put("year",year);put("genre",genre);put("country",country);put("description",description);put("durationMin",durationMin);put("subjectType",subjectType);put("language",language)}
}
data class TvHomeSection(val title:String,val items:List<TvMediaItem>,val ranked:Boolean,val isBanner:Boolean)
object SparkBoxCoreRepository{
 private val prewarmScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
 private data class CacheEntry<T>(val value:T,val expiresAt:Long)
 private val playbackDetailCache=ConcurrentHashMap<String,CacheEntry<JSONObject>>()
 private val playbackDetailInFlight=ConcurrentHashMap<String,CompletableDeferred<JSONObject>>()
 private val seasonsCache=ConcurrentHashMap<String,CacheEntry<JSONArray>>()
 private val seasonsInFlight=ConcurrentHashMap<String,CompletableDeferred<JSONArray>>()
 private val streamsCache=ConcurrentHashMap<String,CacheEntry<JSONObject>>()
 private val streamsInFlight=ConcurrentHashMap<String,CompletableDeferred<JSONObject>>()
 private val fastStreamsCache=ConcurrentHashMap<String,CacheEntry<JSONObject>>()
 private val fastStreamsInFlight=ConcurrentHashMap<String,CompletableDeferred<JSONObject>>()
 private suspend fun <T> cached(
  cache:ConcurrentHashMap<String,CacheEntry<T>>,
  inFlight:ConcurrentHashMap<String,CompletableDeferred<T>>,
  key:String,
  ttl:Long,
  copy:(T)->T,
  loader:suspend ()->T
 ):T {
  val now=SystemClock.elapsedRealtime()
  cache[key]?.let { entry ->
   if(entry.expiresAt>now) return copy(entry.value)
   cache.remove(key,entry)
  }
  val pending=inFlight[key]
  if(pending!=null) return copy(pending.await())
  val deferred=CompletableDeferred<T>()
  val winner=inFlight.putIfAbsent(key,deferred)
  if(winner!=null) return copy(winner.await())
  try {
   val value=loader()
   cache[key]=CacheEntry(value,SystemClock.elapsedRealtime()+ttl)
   deferred.complete(value)
   return copy(value)
  } catch(t:Throwable) {
   deferred.completeExceptionally(t)
   throw t
  } finally {
   inFlight.remove(key,deferred)
  }
 }
 private fun streamCacheKey(d:JSONObject,s:Int,e:Int,series:Boolean):String {
  val subject=d.optString("subjectId").ifBlank { d.optString("id").ifBlank { d.optString("detailPath", d.toString()) } }
  return "$subject:$s:$e:$series"
 }
 private suspend fun <T> retryRequest(maxRetries:Int=1,block:suspend()->T):T{
  var last:Exception?=null
  for(attempt in 0..maxRetries){
   try{return block()}catch(cancel:kotlinx.coroutines.CancellationException){throw cancel}
   catch(failure:Exception){last=failure;if(attempt<maxRetries)kotlinx.coroutines.delay(350L*(attempt+1))}
  }
  throw last?:IllegalStateException("Playback request failed")
 }
 private fun root(raw:String):JSONObject{val value=JSONObject(raw);check(value.optBoolean("ok")){value.optString("error").ifBlank{"Content service unavailable"}};return value}
 private fun data(raw:String):JSONObject=root(raw).optJSONObject("data")?:throw IllegalStateException("MovieBox returned invalid data")
 private fun item(o:JSONObject,section:String=""):TvMediaItem?{val id=o.optString("id");val title=o.optString("title");if(id.isBlank()||title.isBlank())return null;return TvMediaItem(id,title,o.optBoolean("isSeries"),o.optString("detailPath"),o.optString("cover"),o.optString("backdrop"),o.optString("rating"),o.optString("year"),o.optString("genre"),o.optString("country"),o.optString("description"),o.optInt("durationMin"),o.optInt("subjectType"),section,o.optString("language"))}
 private fun items(a:JSONArray?,section:String=""):List<TvMediaItem> = buildList{if(a!=null)for(i in 0 until a.length())item(a.optJSONObject(i)?:continue,section)?.let(::add)}
 suspend fun setSafeContentFilter()=withContext(Dispatchers.IO){data(SparkBoxNative.setBlockAdult(true))}
 suspend fun loadHome():List<TvHomeSection> = withContext(Dispatchers.IO){val response=root(SparkBoxNative.home());val array=response.optJSONArray("data");if(array!=null){buildList{for(i in 0 until array.length()){val s=array.optJSONObject(i)?:continue;val t=s.optString("title");add(TvHomeSection(t,items(s.optJSONArray("items"),t),s.optBoolean("ranked"),s.optBoolean("isBanner")))}}.filter{it.items.isNotEmpty()}}else{val d=response.optJSONObject("data")?:error("Invalid home feed");val a=d.optJSONArray("sections")?:d.optJSONArray("items")?:error("Invalid home feed");buildList{for(i in 0 until a.length()){val s=a.optJSONObject(i)?:continue;val t=s.optString("title");add(TvHomeSection(t,items(s.optJSONArray("items"),t),s.optBoolean("ranked"),s.optBoolean("isBanner")))}}.filter{it.items.isNotEmpty()}}}
 suspend fun suggest(q:String):List<String> = withContext(Dispatchers.IO){
  val response=root(SparkBoxNative.suggest(q.trim()))
  val words=response.optJSONArray("data")?:JSONArray()
  buildList{for(i in 0 until words.length()){val value=words.optString(i).trim();if(value.isNotBlank())add(value)}}
 }
 suspend fun search(q:String,page:Int=1,perPage:Int=30):List<TvMediaItem> = withContext(Dispatchers.IO){items(data(SparkBoxNative.search(q.trim(),page,perPage)).optJSONArray("items"))}
 suspend fun detail(i:TvMediaItem)=withContext(Dispatchers.IO){data(SparkBoxNative.detailRich(i.toJson().toString()))}
 suspend fun playbackDetail(i:TvMediaItem)=withContext(Dispatchers.IO){
  cached(playbackDetailCache,playbackDetailInFlight,i.id,120_000L,{JSONObject(it.toString())}) {
   retryRequest(1){data(SparkBoxNative.playDetail(i.toJson().toString()))}
  }
 }
 suspend fun streams(d:JSONObject,season:Int=0,episode:Int=0,isSeries:Boolean,forceRefresh:Boolean=false)=withContext(Dispatchers.IO){
  val key=streamCacheKey(d,season,episode,isSeries)
  if(forceRefresh) streamsCache.remove(key)
  cached(streamsCache,streamsInFlight,key,30_000L,{JSONObject(it.toString())}) {
   retryRequest(1){data(SparkBoxNative.streams(d.toString(),season,episode,isSeries))}
  }
 }
 suspend fun streamsFast(d:JSONObject,season:Int=0,episode:Int=0,isSeries:Boolean,forceRefresh:Boolean=false)=withContext(Dispatchers.IO){
  val key=streamCacheKey(d,season,episode,isSeries)
  if(forceRefresh) fastStreamsCache.remove(key)
  cached(fastStreamsCache,fastStreamsInFlight,key,30_000L,{JSONObject(it.toString())}) {
   val result=retryRequest(1){data(SparkBoxNative.streamsFast(d.toString(),season,episode,isSeries))}
   val links=result.optJSONArray("links")?:JSONArray()
   val hasPlayable=(0 until links.length()).any{index->
    val url=links.optJSONObject(index)?.optString("url").orEmpty()
    val uri=runCatching{java.net.URI(url)}.getOrNull()
    uri!=null&&(uri.scheme=="http"||uri.scheme=="https")&&!uri.host.isNullOrBlank()
   }
   if(!hasPlayable) throw IllegalStateException("MovieBox returned no Original-first playback link")
   result
  }
 }
 suspend fun seasons(subjectId:String)=withContext(Dispatchers.IO){
  cached(seasonsCache,seasonsInFlight,subjectId,300_000L,{JSONArray(it.toString())}) {
   retryRequest(1){root(SparkBoxNative.seasons(subjectId)).optJSONArray("data")?:JSONArray()}
  }
 }
 fun prewarmPlayback(item:TvMediaItem) {
  // Match Android FLIXORA Build 600: prepare the exact first stream before Watch Now.
  // Keep this scope alive after leaving the details screen so playback can reuse its cache.
  prewarmScope.launch {
   runCatching {
    val detailRequest=async{playbackDetail(item)}
    val seasonsRequest=if(item.isSeries)async{seasons(item.id)}else null
    val d=detailRequest.await()
    if(seasonsRequest==null){
     streamsFast(d,0,0,false)
    }else{
     runCatching{streamsFast(d,1,1,true)}
     val available=seasonsRequest.await()
     val first=available.optJSONObject(0)?:return@runCatching
     val season=first.optInt("se")
     val episodes=first.optJSONArray("episodes")?:return@runCatching
     val episode=episodes.optInt(0)
     if(season<=0||episode<=0)return@runCatching
     if(season!=1||episode!=1)streamsFast(d,season,episode,true)
    }
   }
  }
 }
}