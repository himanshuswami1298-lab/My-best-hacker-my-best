#include <jni.h>
#include <string>
#include <vector>
#include <mutex>
#include "llama.h"

static llama_model *model = nullptr;
static llama_context *ctx = nullptr;
static const llama_vocab *vocab = nullptr;
static std::mutex engine_mutex;
static bool backend_ready = false;

extern "C" JNIEXPORT jboolean JNICALL
Java_com_hackerai_localbrain_MainActivity_nativeLoadModel(
    JNIEnv *env, jobject, jstring pathString) {
    std::lock_guard<std::mutex> lock(engine_mutex);

    const char *path = env->GetStringUTFChars(pathString, nullptr);
    if (!path) return JNI_FALSE;

    if (!backend_ready) {
        llama_backend_init();
        backend_ready = true;
    }

    if (ctx) {
        llama_free(ctx);
        ctx = nullptr;
    }
    if (model) {
        llama_model_free(model);
        model = nullptr;
    }

    llama_model_params mp = llama_model_default_params();
    mp.n_gpu_layers = 0;
    model = llama_model_load_from_file(path, mp);
    env->ReleaseStringUTFChars(pathString, path);

    if (!model) return JNI_FALSE;

    vocab = llama_model_get_vocab(model);

    llama_context_params cp = llama_context_default_params();
    cp.n_ctx = 2048;
    cp.n_batch = 512;
    cp.n_ubatch = 512;
    cp.n_threads = 4;
    cp.n_threads_batch = 4;

    ctx = llama_init_from_model(model, cp);
    if (!ctx) {
        llama_model_free(model);
        model = nullptr;
        vocab = nullptr;
        return JNI_FALSE;
    }
    return JNI_TRUE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_hackerai_localbrain_MainActivity_nativeIsModelLoaded(
    JNIEnv *, jobject) {
    std::lock_guard<std::mutex> lock(engine_mutex);
    return model && ctx && vocab ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_hackerai_localbrain_MainActivity_nativeGenerate(
    JNIEnv *env, jobject, jstring promptString) {
    std::lock_guard<std::mutex> lock(engine_mutex);

    if (!model || !ctx || !vocab)
        return env->NewStringUTF("पहले GGUF मॉडल लोड करो।");

    const char *input = env->GetStringUTFChars(promptString, nullptr);
    if (!input) return env->NewStringUTF("Prompt पढ़ा नहीं जा सका।");

    std::string prompt = "<|im_start|>user\n" + std::string(input) +
        "<|im_end|>\n<|im_start|>assistant\n";
    env->ReleaseStringUTFChars(promptString, input);

    std::vector<llama_token> tokens(512);
    int32_t count = llama_tokenize(
        vocab, prompt.c_str(), (int32_t)prompt.size(),
        tokens.data(), (int32_t)tokens.size(), true, false);

    if (count < 0) {
        tokens.resize(-count);
        count = llama_tokenize(
            vocab, prompt.c_str(), (int32_t)prompt.size(),
            tokens.data(), (int32_t)tokens.size(), true, false);
    }

    if (count <= 0 || count > 512)
        return env->NewStringUTF("Prompt बहुत बड़ा है।");

    tokens.resize(count);
    llama_batch_ext *batch = llama_batch_ext_init(ctx);
    if (!batch) return env->NewStringUTF("Batch error");

    for (int32_t i = 0; i < count; ++i) {
        int idx = llama_batch_ext_add_token(batch, 0, tokens[i]);
        llama_pos pos = i;
        if (idx < 0 ||
            !llama_batch_ext_set_pos(batch, idx, &pos) ||
            !llama_batch_ext_set_output_logits(batch, idx, i == count - 1)) {
            llama_batch_ext_free(batch);
            return env->NewStringUTF("Batch setup error");
        }
    }

    if (llama_process(ctx, LLAMA_PROCESS_TYPE_DECODE, batch) != 0) {
        llama_batch_ext_free(batch);
        return env->NewStringUTF("Prompt processing error");
    }

    llama_sampler_chain_params sp = llama_sampler_chain_default_params();
    llama_sampler *sampler = llama_sampler_chain_init(sp);
    if (!sampler) {
        llama_batch_ext_free(batch);
        return env->NewStringUTF("Sampler error");
    }
    llama_sampler_chain_add(sampler, llama_sampler_init_greedy());

    std::string answer;
    llama_pos position = count;

    for (int i = 0; i < 128; ++i) {
        llama_token token = llama_sampler_sample(sampler, ctx, -1);
        if (llama_vocab_is_eog(vocab, token)) break;

        char piece[512];
        int n = llama_token_to_piece(vocab, token, piece, sizeof(piece), 0, true);
        if (n > 0) answer.append(piece, n);

        if (i == 127) break;

        llama_batch_ext_clear(batch);
        int idx = llama_batch_ext_add_token(batch, 0, token);
        if (idx < 0 ||
            !llama_batch_ext_set_pos(batch, idx, &position) ||
            !llama_batch_ext_set_output_logits(batch, idx, true) ||
            llama_process(ctx, LLAMA_PROCESS_TYPE_DECODE, batch) != 0) {
            break;
        }
        ++position;
    }

    llama_sampler_free(sampler);
    llama_batch_ext_free(batch);
    return env->NewStringUTF(answer.c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_hackerai_localbrain_MainActivity_nativeEngineStatus(
    JNIEnv *env, jobject) {
    std::lock_guard<std::mutex> lock(engine_mutex);
    return env->NewStringUTF(
        model && ctx ? "LLAMA CPP ENGINE: MODEL LOADED"
                     : "LLAMA CPP ENGINE: WAITING FOR MODEL");
}
