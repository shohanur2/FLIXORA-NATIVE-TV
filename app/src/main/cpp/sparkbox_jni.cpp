#include <jni.h>
#include <dlfcn.h>
#include <string>
namespace {
void* handle(){static void* h=dlopen("libsparkbox_ffi.so",RTLD_NOW|RTLD_LOCAL);return h;}
template<class F>F sym(const char*n){return reinterpret_cast<F>(dlsym(handle(),n));}
jstring error(JNIEnv*e,const char*m){std::string s="{\"ok\":false,\"error\":\"";s+=m;s+="\"}";return e->NewStringUTF(s.c_str());}
std::string str(JNIEnv*e,jstring v){if(!v)return {};const char*p=e->GetStringUTFChars(v,nullptr);if(!p)return {};std::string s(p);e->ReleaseStringUTFChars(v,p);return s;}
jstring done(JNIEnv*e,char*p){if(!p)return error(e,"SparkBoxCore returned an empty response");std::string s(p);using Free=void(*)(char*);if(auto f=sym<Free>("sparkbox_free_string"))f(p);return e->NewStringUTF(s.c_str());}
jstring call0(JNIEnv*e,const char*n){using F=char*(*)();auto f=sym<F>(n);return f?done(e,f()):error(e,"SparkBoxCore function unavailable");}
jstring call1(JNIEnv*e,const char*n,jstring v){using F=char*(*)(const char*);auto f=sym<F>(n);if(!f)return error(e,"SparkBoxCore function unavailable");auto s=str(e,v);return done(e,f(s.c_str()));}
jstring callBool(JNIEnv*e,const char*n,jint v){using F=char*(*)(int);auto f=sym<F>(n);return f?done(e,f(v)):error(e,"SparkBoxCore function unavailable");}
jstring callSearch(JNIEnv*e,jstring q,jint p,jint n){using F=char*(*)(const char*,int,int);auto f=sym<F>("sparkbox_search");if(!f)return error(e,"SparkBoxCore function unavailable");auto s=str(e,q);return done(e,f(s.c_str(),p,n));}
jstring callStreams(JNIEnv*e,const char*name,jstring d,jint s,jint p,jboolean b){using F=char*(*)(const char*,int,int,int);auto f=sym<F>(name);if(!f)return error(e,"SparkBoxCore function unavailable");auto v=str(e,d);return done(e,f(v.c_str(),s,p,b?1:0));}
}
#define JNI_FN(n) Java_com_flixora_nativetv_data_SparkBoxNative_##n
extern "C" JNIEXPORT jstring JNICALL JNI_FN(version)(JNIEnv*e,jobject){return call0(e,"sparkbox_core_version");}
extern "C" JNIEXPORT jstring JNICALL JNI_FN(setBlockAdult)(JNIEnv*e,jobject,jboolean b){return callBool(e,"sparkbox_set_block_adult",b?1:0);}
extern "C" JNIEXPORT jstring JNICALL JNI_FN(home)(JNIEnv*e,jobject){return call0(e,"sparkbox_home");}
extern "C" JNIEXPORT jstring JNICALL JNI_FN(suggest)(JNIEnv*e,jobject,jstring q){return call1(e,"sparkbox_suggest",q);}
extern "C" JNIEXPORT jstring JNICALL JNI_FN(search)(JNIEnv*e,jobject,jstring q,jint p,jint n){return callSearch(e,q,p,n);}
extern "C" JNIEXPORT jstring JNICALL JNI_FN(detailRich)(JNIEnv*e,jobject,jstring v){return call1(e,"sparkbox_detail_rich",v);}
extern "C" JNIEXPORT jstring JNICALL JNI_FN(playDetail)(JNIEnv*e,jobject,jstring v){return call1(e,"sparkbox_play_detail",v);}
extern "C" JNIEXPORT jstring JNICALL JNI_FN(seasons)(JNIEnv*e,jobject,jstring v){return call1(e,"sparkbox_seasons",v);}
extern "C" JNIEXPORT jstring JNICALL JNI_FN(streams)(JNIEnv*e,jobject,jstring v,jint s,jint p,jboolean b){return callStreams(e,"sparkbox_streams",v,s,p,b);}
extern "C" JNIEXPORT jstring JNICALL JNI_FN(streamsFast)(JNIEnv*e,jobject,jstring v,jint s,jint p,jboolean b){return callStreams(e,"sparkbox_streams_fast",v,s,p,b);}
extern "C" JNIEXPORT jstring JNICALL JNI_FN(typeLabel)(JNIEnv*e,jobject,jint v){using F=char*(*)(int);auto f=sym<F>("sparkbox_type_label");return f?done(e,f(v)):error(e,"SparkBoxCore function unavailable");}
extern "C" JNIEXPORT jstring JNICALL JNI_FN(streamKinds)(JNIEnv*e,jobject){return call0(e,"sparkbox_stream_kinds");}