#include <jni.h>
#include <dlfcn.h>
#include <stdio.h>

JNIEXPORT jstring JNICALL
Java_com_novara_launcher_NativeLib_halo(JNIEnv *env, jobject thiz) {
    return (*env)->NewStringUTF(env, "Halo dari C");
}

JNIEXPORT jstring JNICALL
Java_com_novara_launcher_NativeLib_cekJava(JNIEnv *env, jobject thiz, jstring lokasi) {
    const char *path = (*env)->GetStringUTFChars(env, lokasi, NULL);
    char pesan[1024];

    void *mesin = dlopen(path, RTLD_NOW | RTLD_GLOBAL);
    if (mesin == NULL) {
        snprintf(pesan, sizeof(pesan), "Gagal: %s", dlerror());
    } else if (dlsym(mesin, "JLI_Launch") == NULL) {
        snprintf(pesan, sizeof(pesan), "JLI_Launch tidak ditemukan");
    } else {
        snprintf(pesan, sizeof(pesan), "Mesin Java terbuka!");
    }

    (*env)->ReleaseStringUTFChars(env, lokasi, path);
    return (*env)->NewStringUTF(env, pesan);
}
