#include <jni.h>

JNIEXPORT jstring JNICALL
Java_com_novara_launcher_NativeLib_halo(JNIEnv *env, jobject thiz) {
    return (*env)->NewStringUTF(env, "Halo dari C");
}
