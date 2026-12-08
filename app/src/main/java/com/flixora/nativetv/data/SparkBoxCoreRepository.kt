package com.flixora.nativetv.data
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
data class TvMediaItem(val id:String,val title:String,val isSeries:Boolean,val detailPath:String,val cover:String,val backdrop:String,val rating:String,val year:String,val genre:String,val country:String,val description:String,val durationMin:Int,val subjectType:Int,val sourceSection:String=""){
 fun toJson()=JSONObject().apply{put("id",id);put("title",title);put("isSeries",isSeries);put("detailPath",detailPath);put("cover",cover);put("backdrop",backdrop);put("rating",rating);put("year",year);put("genre",genre);put("country",country);put("description",description);put("durationMin",durationMin);put("subjectType",subjectType)}
}
data class TvHomeSection(val title:String,val items:List<TvMediaItem>,val ranked:Boolean,val isBanner:Boolean)
object SparkBoxCoreRepository{
 private fun root(raw:String):JSONObject{val value=JSONObject(raw);check(value.optBoolean("ok")){value.optString("error").ifBlank{"Content service unavailable"}};return value}
 private fun data(raw:String):JSONObject=root(raw).optJSONObject("data")?:JSONObject()
 private fun item(o:JSONObject,section:String=""):TvMediaItem?{val id=o.optString("id");val title=o.optString("title");if(id.isBlank()||title.isBlank())return null;return TvMediaItem(id,title,o.optBoolean("isSeries"),o.optString("detailPath"),o.optString("cover"),o.optString("backdrop"),o.optString("rating"),o.optString("year"),o.optString("genre"),o.optString("country"),o.optString("description"),o.optInt("durationMin"),o.optInt("subjectType"),section)}
 private fun items(a:JSONArray?,section:String=""):List<TvMediaItem> = buildList{if(a!=null)for(i in 0 until a.length())item(a.optJSONObject(i)?:continue,section)?.let(::add)}
 suspend fun setSafeContentFilter()=withContext(Dispatchers.IO){data(SparkBoxNative.setBlockAdult(true))}
 suspend fun loadHome():List<TvHomeSection> = withContext(Dispatchers.IO){val response=root(SparkBoxNative.home());val array=response.optJSONArray("data");if(array!=null){buildList{for(i in 0 until array.length()){val s=array.optJSONObject(i)?:continue;val t=s.optString("title");add(TvHomeSection(t,items(s.optJSONArray("items"),t),s.optBoolean("ranked"),s.optBoolean("isBanner")))}}.filter{it.items.isNotEmpty()}}else{val d=response.optJSONObject("data")?:error("Invalid home feed");val a=d.optJSONArray("sections")?:d.optJSONArray("items")?:error("Invalid home feed");buildList{for(i in 0 until a.length()){val s=a.optJSONObject(i)?:continue;val t=s.optString("title");add(TvHomeSection(t,items(s.optJSONArray("items"),t),s.optBoolean("ranked"),s.optBoolean("isBanner")))}}.filter{it.items.isNotEmpty()}}}
 suspend fun search(q:String,page:Int=1,perPage:Int=30):List<TvMediaItem> = withContext(Dispatchers.IO){items(data(SparkBoxNative.search(q.trim(),page,perPage)).optJSONArray("items"))}
 suspend fun detail(i:TvMediaItem)=withContext(Dispatchers.IO){data(SparkBoxNative.detailRich(i.toJson().toString()))}
 suspend fun playbackDetail(i:TvMediaItem)=withContext(Dispatchers.IO){data(SparkBoxNative.playDetail(i.toJson().toString()))}
 suspend fun streams(d:JSONObject,season:Int=0,episode:Int=0,isSeries:Boolean)=withContext(Dispatchers.IO){data(SparkBoxNative.streams(d.toString(),season,episode,isSeries))}
 suspend fun streamsFast(d:JSONObject,season:Int=0,episode:Int=0,isSeries:Boolean)=withContext(Dispatchers.IO){data(SparkBoxNative.streamsFast(d.toString(),season,episode,isSeries))}
 suspend fun seasons(subjectId:String)=withContext(Dispatchers.IO){root(SparkBoxNative.seasons(subjectId)).optJSONArray("data")?:JSONArray()}
}