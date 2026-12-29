#include <jni.h>

extern "C" JNIEXPORT jint JNICALL
nativeInject(JNIEnv*, jobject, jint, jstring);

static const JNINativeMethod METHODS[] = {
    { (char*)"nativeInject", (char*)"(ILjava/lang/String;)I", (void*)nativeInject }
};

JNIEXPORT jint JNI_OnLoad(JavaVM* vm, void*) {
    JNIEnv* env = nullptr;
    if (vm->GetEnv((void**)&env, JNI_VERSION_1_6) != JNI_OK) return -1;
    jclass c = env->FindClass("ai/venice/rbxexec/Injector");
    if (!c) return -1;
    if (env->RegisterNatives(c, METHODS, 1) != JNI_OK) return -1;
    return JNI_VERSION_1_6;
}
