#include <jni.h>
#include <stdlib.h>
#include "xqxcore.h"
// Kotlin: external fun encodeJob(pages: Array<ByteArray>, w: Int, h: Int, paper: Int, dpi: Int, econo: Boolean, density: Int, datetime: String): ByteArray?
JNIEXPORT jbyteArray JNICALL Java_com_printdeck_XqxNative_encodeJob(JNIEnv*env,jobject o,jobjectArray pages,jint w,jint h,jint paper,jint dpi,jboolean econo,jint density,jstring dt){
  const char*d=(*env)->GetStringUTFChars(env,dt,0); XqxBuf b={0};
  xqx_job_start(&b,d,density,econo); (*env)->ReleaseStringUTFChars(env,dt,d);
  jsize n=(*env)->GetArrayLength(env,pages);
  for(jsize i=0;i<n;i++){
    jbyteArray a=(*env)->GetObjectArrayElement(env,pages,i);
    jbyte*p=(*env)->GetByteArrayElements(env,a,0);
    int rc=xqx_page(&b,(uint8_t*)p,w,h,paper,dpi,dpi,econo);
    (*env)->ReleaseByteArrayElements(env,a,p,0);
    if(rc){ xqx_buf_free(&b); return NULL; }
  }
  xqx_job_end(&b);
  jbyteArray out=(*env)->NewByteArray(env,(jsize)b.len);
  (*env)->SetByteArrayRegion(env,out,0,(jsize)b.len,(jbyte*)b.p); xqx_buf_free(&b); return out; }
