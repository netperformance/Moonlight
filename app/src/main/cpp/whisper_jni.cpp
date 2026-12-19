/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 *
 * JNI bridge between de.aaron.moonlight.analysis.WhisperLib and whisper.cpp.
 * All functions are defensive: invalid handles or arguments return 0 / empty results
 * instead of crashing the process. A context must only be used from one thread at a time
 * (WhisperEngine serialises access).
 */
#include <jni.h>
#include <android/log.h>
#include <android/asset_manager.h>
#include <android/asset_manager_jni.h>
#include <string>
#include <vector>
#include <cstdio>
#include "whisper.h"

#define TAG "WhisperJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)

static whisper_context_params ctx_params() {
    whisper_context_params cparams = whisper_context_default_params();
    cparams.use_gpu = false;
    cparams.flash_attn = true;
    return cparams;
}

// ---- Modell direkt aus den (unkomprimierten) APK-Assets laden, ohne Kopie ----
static size_t asset_read(void *ctx, void *out, size_t n) { return AAsset_read((AAsset *) ctx, out, n); }
static bool asset_eof(void *ctx) { return AAsset_getRemainingLength64((AAsset *) ctx) <= 0; }
static void asset_close(void *ctx) { AAsset_close((AAsset *) ctx); }

extern "C" {

JNIEXPORT jlong JNICALL
Java_de_aaron_moonlight_analysis_WhisperLib_initContext(JNIEnv *env, jobject, jstring jpath) {
    if (jpath == nullptr) return 0;
    const char *path = env->GetStringUTFChars(jpath, nullptr);
    if (path == nullptr) return 0; // OutOfMemoryError already pending
    whisper_context *ctx = whisper_init_from_file_with_params(path, ctx_params());
    LOGI("init file %s -> %p", path, ctx);
    env->ReleaseStringUTFChars(jpath, path);
    return reinterpret_cast<jlong>(ctx);
}

JNIEXPORT jlong JNICALL
Java_de_aaron_moonlight_analysis_WhisperLib_initContextFromAsset(JNIEnv *env, jobject, jobject jam, jstring jname) {
    if (jam == nullptr || jname == nullptr) return 0;
    AAssetManager *am = AAssetManager_fromJava(env, jam);
    if (am == nullptr) return 0;
    const char *name = env->GetStringUTFChars(jname, nullptr);
    if (name == nullptr) return 0;
    AAsset *asset = AAssetManager_open(am, name, AASSET_MODE_STREAMING);
    whisper_context *ctx = nullptr;
    if (asset) {
        whisper_model_loader loader = {asset, asset_read, asset_eof, asset_close};
        ctx = whisper_init_with_params(&loader, ctx_params());
    }
    LOGI("init asset %s -> %p", name, ctx);
    env->ReleaseStringUTFChars(jname, name);
    return reinterpret_cast<jlong>(ctx);
}

JNIEXPORT void JNICALL
Java_de_aaron_moonlight_analysis_WhisperLib_freeContext(JNIEnv *, jobject, jlong ptr) {
    auto *ctx = reinterpret_cast<whisper_context *>(ptr);
    if (ctx) whisper_free(ctx);
}

JNIEXPORT jstring JNICALL
Java_de_aaron_moonlight_analysis_WhisperLib_systemInfo(JNIEnv *env, jobject) {
    return env->NewStringUTF(whisper_print_system_info());
}

// Liefert UTF-8-Bytes, eine Zeile pro Segment:
//   "t0ms \t t1ms \t summe_tokenp \t n_tokens \t no_speech_prob \t text \n"
// (Bytes statt jstring, da NewStringUTF bei ungültigem/4-Byte-UTF-8 abstürzen kann)
JNIEXPORT jbyteArray JNICALL
Java_de_aaron_moonlight_analysis_WhisperLib_transcribe(JNIEnv *env, jobject, jlong ptr,
                                                       jfloatArray jaudio, jstring jlang, jint threads, jint audioCtx) {
    auto *ctx = reinterpret_cast<whisper_context *>(ptr);
    if (!ctx || jaudio == nullptr || jlang == nullptr) return env->NewByteArray(0);

    const char *lang = env->GetStringUTFChars(jlang, nullptr);
    if (lang == nullptr) return nullptr; // OutOfMemoryError pending
    std::string langStr(lang);
    env->ReleaseStringUTFChars(jlang, lang);

    jsize n = env->GetArrayLength(jaudio);
    if (n <= 0) return env->NewByteArray(0);
    std::vector<float> audio(n);
    env->GetFloatArrayRegion(jaudio, 0, n, audio.data());

    whisper_full_params p = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    p.language = langStr.c_str();
    p.translate = false;
    p.no_context = true;
    p.suppress_nst = true;
    p.n_threads = threads;
    p.print_realtime = false;
    p.print_progress = false;
    p.print_timestamps = false;
    p.print_special = false;
    p.single_segment = false;
    // Encoder context in 20-ms frames. 0 = full 30 s window. Short clips use a proportionally
    // smaller context, which makes the (dominant) encoder pass many times faster.
    p.audio_ctx = audioCtx > 0 ? audioCtx : 0;

    int rc = whisper_full(ctx, p, audio.data(), (int) audio.size());
    if (rc != 0) {
        LOGI("whisper_full failed: %d", rc);
        return env->NewByteArray(0);
    }
    const whisper_token eot = whisper_token_eot(ctx);
    std::string out;
    int ns = whisper_full_n_segments(ctx);
    for (int i = 0; i < ns; i++) {
        long long t0 = whisper_full_get_segment_t0(ctx, i) * 10LL; // 10-ms-Einheiten -> ms
        long long t1 = whisper_full_get_segment_t1(ctx, i) * 10LL;
        double psum = 0; int pn = 0;
        int nt = whisper_full_n_tokens(ctx, i);
        for (int k = 0; k < nt; k++) {
            whisper_token id = whisper_full_get_token_id(ctx, i, k);
            if (id >= eot) continue; // Sonder-/Zeitstempel-Tokens auslassen
            psum += whisper_full_get_token_p(ctx, i, k); pn++;
        }
        float nsp = whisper_full_get_segment_no_speech_prob(ctx, i);
        const char *txt = whisper_full_get_segment_text(ctx, i);
        std::string t = txt ? txt : "";
        for (auto &c : t) if (c == '\n' || c == '\t') c = ' ';
        char buf[96];
        snprintf(buf, sizeof(buf), "%lld\t%lld\t%.5f\t%d\t%.4f\t", t0, t1, psum, pn, nsp);
        out += buf; out += t; out += "\n";
    }
    jbyteArray arr = env->NewByteArray((jsize) out.size());
    if (arr == nullptr) return nullptr; // OutOfMemoryError pending
    env->SetByteArrayRegion(arr, 0, (jsize) out.size(), reinterpret_cast<const jbyte *>(out.data()));
    return arr;
}

// Token-level variant for batching several short events into one 30-s window.
// One line per text token: "t0ms \t t1ms \t p \t text \n" (timestamps relative to the input).
JNIEXPORT jbyteArray JNICALL
Java_de_aaron_moonlight_analysis_WhisperLib_transcribeTokens(JNIEnv *env, jobject, jlong ptr,
                                                             jfloatArray jaudio, jstring jlang, jint threads) {
    auto *ctx = reinterpret_cast<whisper_context *>(ptr);
    if (!ctx || jaudio == nullptr || jlang == nullptr) return env->NewByteArray(0);
    const char *lang = env->GetStringUTFChars(jlang, nullptr);
    if (lang == nullptr) return nullptr;
    std::string langStr(lang);
    env->ReleaseStringUTFChars(jlang, lang);
    jsize n = env->GetArrayLength(jaudio);
    if (n <= 0) return env->NewByteArray(0);
    std::vector<float> audio(n);
    env->GetFloatArrayRegion(jaudio, 0, n, audio.data());

    whisper_full_params p = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    p.language = langStr.c_str();
    p.translate = false;
    p.no_context = true;
    p.suppress_nst = true;
    p.n_threads = threads;
    p.print_realtime = false;
    p.print_progress = false;
    p.print_timestamps = false;
    p.print_special = false;
    p.token_timestamps = true;

    if (whisper_full(ctx, p, audio.data(), (int) audio.size()) != 0) return env->NewByteArray(0);
    const whisper_token eot = whisper_token_eot(ctx);
    std::string out;
    int ns = whisper_full_n_segments(ctx);
    for (int i = 0; i < ns; i++) {
        int nt = whisper_full_n_tokens(ctx, i);
        for (int k = 0; k < nt; k++) {
            whisper_token_data d = whisper_full_get_token_data(ctx, i, k);
            if (d.id >= eot) continue;
            std::string t = whisper_full_get_token_text(ctx, i, k);
            for (auto &c : t) if (c == '\n' || c == '\t') c = ' ';
            char buf[64];
            snprintf(buf, sizeof(buf), "%lld\t%lld\t%.5f\t", (long long) d.t0 * 10LL, (long long) d.t1 * 10LL, d.p);
            out += buf; out += t; out += "\n";
        }
    }
    jbyteArray arr = env->NewByteArray((jsize) out.size());
    if (arr == nullptr) return nullptr;
    env->SetByteArrayRegion(arr, 0, (jsize) out.size(), reinterpret_cast<const jbyte *>(out.data()));
    return arr;
}

} // extern "C"
