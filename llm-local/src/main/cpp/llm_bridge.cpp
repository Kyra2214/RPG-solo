// 5.1.1/5.1.2: ponte JNI do módulo :llm-local. Contrato v2.
// Sem llama.cpp (RPGSOLO_HAS_LLAMA = 0) só informa o estado; nativeLoad lança IllegalStateException.
// Com llama.cpp: carrega o GGUF, tokeniza, gera com amostragem (temperatura/gulosa) e gramática GBNF opcional, e reaproveita
// o prefixo comum do KV cache entre gerações. Escrita contra o llama.h da tag fixada em third_party/LLAMA_CPP_PIN.txt.
// ASSUMINDO: nenhuma chamada é feita em paralelo no mesmo handle, exceto nativeCountTokens (só lê o vocabulário).
#include <jni.h>

#include <android/log.h>

#include <algorithm>
#include <cstdint>
#include <string>
#include <vector>

#ifndef RPGSOLO_HAS_LLAMA
#define RPGSOLO_HAS_LLAMA 0
#endif

#if RPGSOLO_HAS_LLAMA
#include "llama.h"
#endif

#define LOG_TAG "rpgsolo_llm"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)

namespace {

constexpr jint kBridgeVersion = 2;

void throwState(JNIEnv *env, const std::string &msg) {
    jclass cls = env->FindClass("java/lang/IllegalStateException");
    if (cls != nullptr) env->ThrowNew(cls, msg.c_str());
}

#if RPGSOLO_HAS_LLAMA

struct Handle {
    llama_model *model = nullptr;
    llama_context *ctx = nullptr;
    const llama_vocab *vocab = nullptr;
    uint32_t nCtx = 0;
    uint32_t nBatch = 0;
    std::vector<llama_token> cache;  // tokens hoje no KV cache, na ordem das posições (sequência 0)
};

bool gBackendReady = false;

void logCallback(enum ggml_log_level level, const char *text, void *) {
    if (level >= GGML_LOG_LEVEL_WARN) LOGW("%s", text);
}

// Tokeniza [text]; devolve false em falha. add_special: BOS/EOS conforme o modelo; parse_special: reconhece <|im_start|> etc.
bool tokenize(const llama_vocab *vocab, const std::string &text, std::vector<llama_token> &out) {
    int32_t cap = static_cast<int32_t>(text.size()) + 8;
    out.assign(static_cast<size_t>(cap), 0);
    int32_t n = llama_tokenize(vocab, text.c_str(), static_cast<int32_t>(text.size()), out.data(), cap, true, true);
    if (n < 0) {
        cap = -n;
        out.assign(static_cast<size_t>(cap), 0);
        n = llama_tokenize(vocab, text.c_str(), static_cast<int32_t>(text.size()), out.data(), cap, true, true);
        if (n < 0) return false;
    }
    out.resize(static_cast<size_t>(n));
    return true;
}

// Comprimento do maior prefixo de [b] que termina em fronteira de caractere UTF-8 (não corta uma sequência no meio).
size_t utf8CompleteLen(const std::string &b) {
    size_t n = b.size();
    if (n == 0) return 0;
    size_t i = n;
    int back = 0;
    while (i > 0 && back < 4 && (static_cast<unsigned char>(b[i - 1]) & 0xC0) == 0x80) {
        --i;
        ++back;
    }
    if (i == 0) return n;  // só continuações: não há como completar, entrega como está
    unsigned char lead = static_cast<unsigned char>(b[i - 1]);
    size_t need = lead >= 0xF0 ? 4 : lead >= 0xE0 ? 3 : lead >= 0xC0 ? 2 : 1;
    size_t have = n - (i - 1);
    return have >= need ? n : i - 1;
}

std::string pieceOf(const llama_vocab *vocab, llama_token tok) {
    char buf[256];
    int32_t n = llama_token_to_piece(vocab, tok, buf, sizeof(buf), 0, false);
    if (n < 0) {
        std::string big(static_cast<size_t>(-n), '\0');
        n = llama_token_to_piece(vocab, tok, big.data(), static_cast<int32_t>(big.size()), 0, false);
        if (n < 0) return std::string();
        big.resize(static_cast<size_t>(n));
        return big;
    }
    return std::string(buf, static_cast<size_t>(n));
}

// Decodifica [tokens] a partir da posição atual do cache, em fatias de nBatch. 0 = ok.
int decodeTokens(Handle *h, std::vector<llama_token> &tokens, size_t from) {
    size_t pos = from;
    while (pos < tokens.size()) {
        int32_t n = static_cast<int32_t>(std::min<size_t>(h->nBatch, tokens.size() - pos));
        llama_batch batch = llama_batch_get_one(tokens.data() + pos, n);
        int rc = llama_decode(h->ctx, batch);
        if (rc != 0) return rc;
        for (int32_t i = 0; i < n; ++i) h->cache.push_back(tokens[pos + static_cast<size_t>(i)]);
        pos += static_cast<size_t>(n);
    }
    return 0;
}

#endif  // RPGSOLO_HAS_LLAMA

}  // namespace

extern "C" {

JNIEXPORT jint JNICALL Java_dev_rpgsolo_llm_NativeBridge_nativeBridgeVersion(JNIEnv *, jobject) { return kBridgeVersion; }

JNIEXPORT jint JNICALL Java_dev_rpgsolo_llm_NativeBridge_nativeHasLlama(JNIEnv *, jobject) { return RPGSOLO_HAS_LLAMA; }

// Carrega o modelo e cria o contexto. Devolve o handle (nunca 0); falha lança IllegalStateException.
JNIEXPORT jlong JNICALL Java_dev_rpgsolo_llm_NativeBridge_nativeLoad(JNIEnv *env, jobject, jstring jpath, jint nCtx, jint nThreads) {
#if RPGSOLO_HAS_LLAMA
    if (!gBackendReady) {
        llama_log_set(logCallback, nullptr);
        llama_backend_init();
        gBackendReady = true;
    }
    const char *path = env->GetStringUTFChars(jpath, nullptr);
    if (path == nullptr) return 0;
    llama_model_params mp = llama_model_default_params();
    mp.n_gpu_layers = 0;  // CPU: sem backend de GPU no APK
    llama_model *model = llama_model_load_from_file(path, mp);
    env->ReleaseStringUTFChars(jpath, path);
    if (model == nullptr) {
        throwState(env, "llama.cpp não conseguiu carregar o modelo (arquivo inválido ou memória insuficiente)");
        return 0;
    }
    llama_context_params cp = llama_context_default_params();
    cp.n_ctx = static_cast<uint32_t>(std::max(512, static_cast<int>(nCtx)));
    cp.n_batch = 512;
    cp.n_ubatch = 512;
    cp.n_threads = std::max(1, static_cast<int>(nThreads));
    cp.n_threads_batch = cp.n_threads;
    llama_context *ctx = llama_init_from_model(model, cp);
    if (ctx == nullptr) {
        llama_model_free(model);
        throwState(env, "llama.cpp não conseguiu criar o contexto (memória insuficiente para n_ctx pedido)");
        return 0;
    }
    auto *h = new Handle();
    h->model = model;
    h->ctx = ctx;
    h->vocab = llama_model_get_vocab(model);
    h->nCtx = llama_n_ctx(ctx);
    h->nBatch = std::min<uint32_t>(llama_n_batch(ctx), 512);
    LOGI("modelo carregado: n_ctx=%u n_batch=%u threads=%d", h->nCtx, h->nBatch, cp.n_threads);
    return reinterpret_cast<jlong>(h);
#else
    (void)jpath;
    (void)nCtx;
    (void)nThreads;
    throwState(env, "llama.cpp não foi compilado nesta build");
    return 0;
#endif
}

JNIEXPORT void JNICALL Java_dev_rpgsolo_llm_NativeBridge_nativeFree(JNIEnv *, jobject, jlong handle) {
#if RPGSOLO_HAS_LLAMA
    auto *h = reinterpret_cast<Handle *>(handle);
    if (h == nullptr) return;
    if (h->ctx != nullptr) llama_free(h->ctx);
    if (h->model != nullptr) llama_model_free(h->model);
    delete h;
#else
    (void)handle;
#endif
}

// Tokens de [text] pelo vocabulário (add_special = true, como na geração). Só lê o vocabulário.
JNIEXPORT jint JNICALL Java_dev_rpgsolo_llm_NativeBridge_nativeCountTokens(JNIEnv *env, jobject, jlong handle, jstring jtext) {
#if RPGSOLO_HAS_LLAMA
    auto *h = reinterpret_cast<Handle *>(handle);
    if (h == nullptr) return -1;
    const char *t = env->GetStringUTFChars(jtext, nullptr);
    if (t == nullptr) return -1;
    std::string text(t);
    env->ReleaseStringUTFChars(jtext, t);
    std::vector<llama_token> toks;
    if (!tokenize(h->vocab, text, toks)) return -1;
    return static_cast<jint>(toks.size());
#else
    (void)env;
    (void)handle;
    (void)jtext;
    return -1;
#endif
}

// Gera. [sink] é um dev.rpgsolo.llm.PieceSink (boolean onPiece(byte[])): recebe pedaços UTF-8 completos; false para.
// [grammar] (GBNF, raiz "root") pode ser nulo; [temperature] <= 0 usa amostragem gulosa. Devolve {promptTokens, generated}.
JNIEXPORT jintArray JNICALL Java_dev_rpgsolo_llm_NativeBridge_nativeGenerate(JNIEnv *env, jobject, jlong handle, jstring jprompt,
                                                                           jint maxTokens, jfloat temperature, jstring jgrammar,
                                                                           jint seed, jobject sink) {
#if RPGSOLO_HAS_LLAMA
    auto *h = reinterpret_cast<Handle *>(handle);
    if (h == nullptr) {
        throwState(env, "motor nativo já liberado");
        return nullptr;
    }
    const char *p = env->GetStringUTFChars(jprompt, nullptr);
    if (p == nullptr) return nullptr;
    std::string prompt(p);
    env->ReleaseStringUTFChars(jprompt, p);

    std::string grammar;
    bool hasGrammar = false;
    if (jgrammar != nullptr) {
        const char *g = env->GetStringUTFChars(jgrammar, nullptr);
        if (g != nullptr) {
            grammar.assign(g);
            env->ReleaseStringUTFChars(jgrammar, g);
            hasGrammar = !grammar.empty();
        }
    }

    jclass sinkCls = env->GetObjectClass(sink);
    jmethodID onPiece = env->GetMethodID(sinkCls, "onPiece", "([B)Z");
    if (onPiece == nullptr) return nullptr;  // exceção NoSuchMethodError já pendente

    std::vector<llama_token> tokens;
    if (!tokenize(h->vocab, prompt, tokens) || tokens.empty()) {
        throwState(env, "falha ao tokenizar o prompt");
        return nullptr;
    }
    const size_t nPrompt = tokens.size();
    if (nPrompt + 1 >= h->nCtx) {
        throwState(env, "prompt maior que o contexto do modelo (" + std::to_string(nPrompt) + " tokens de " + std::to_string(h->nCtx) + ")");
        return nullptr;
    }
    const int budget = std::min<int>(std::max(1, static_cast<int>(maxTokens)), static_cast<int>(h->nCtx - nPrompt));

    // Reaproveita o prefixo comum com o que já está no KV cache; sempre re-decodifica ao menos o último token do prompt.
    size_t common = 0;
    while (common < h->cache.size() && common < nPrompt && h->cache[common] == tokens[common]) ++common;
    if (common >= nPrompt) common = nPrompt - 1;
    llama_memory_t mem = llama_get_memory(h->ctx);
    if (common < h->cache.size()) {
        if (!llama_memory_seq_rm(mem, 0, static_cast<llama_pos>(common), -1)) {
            llama_memory_clear(mem, true);
            common = 0;
            h->cache.clear();
        } else {
            h->cache.resize(common);
        }
    }

    llama_sampler *chain = llama_sampler_chain_init(llama_sampler_chain_default_params());
    if (hasGrammar) {
        llama_sampler *gs = llama_sampler_init_grammar(h->vocab, grammar.c_str(), "root");
        if (gs == nullptr) {
            llama_sampler_free(chain);
            throwState(env, "gramática GBNF inválida");
            return nullptr;
        }
        llama_sampler_chain_add(chain, gs);
    }
    if (temperature > 0.0f) {
        llama_sampler_chain_add(chain, llama_sampler_init_temp(temperature));
        llama_sampler_chain_add(chain, llama_sampler_init_dist(static_cast<uint32_t>(seed)));
    } else {
        llama_sampler_chain_add(chain, llama_sampler_init_greedy());
    }

    int rc = decodeTokens(h, tokens, common);
    if (rc != 0) {
        llama_sampler_free(chain);
        llama_memory_clear(mem, true);
        h->cache.clear();
        throwState(env, "llama_decode falhou no prompt (código " + std::to_string(rc) + ")");
        return nullptr;
    }

    int generated = 0;
    std::string pending;  // bytes ainda sem fronteira UTF-8 completa
    std::string failure;
    bool stop = false;
    while (generated < budget && !stop) {
        llama_token tok = llama_sampler_sample(chain, h->ctx, -1);
        if (llama_vocab_is_eog(h->vocab, tok)) break;
        ++generated;
        pending += pieceOf(h->vocab, tok);
        size_t ready = utf8CompleteLen(pending);
        if (ready > 0) {
            jbyteArray arr = env->NewByteArray(static_cast<jsize>(ready));
            if (arr == nullptr) {
                failure = "memória insuficiente para entregar texto";
                break;
            }
            env->SetByteArrayRegion(arr, 0, static_cast<jsize>(ready), reinterpret_cast<const jbyte *>(pending.data()));
            jboolean keep = env->CallBooleanMethod(sink, onPiece, arr);
            env->DeleteLocalRef(arr);
            if (env->ExceptionCheck()) {
                failure = "exceção no retorno de chamada";
                break;
            }
            pending.erase(0, ready);
            if (!keep) stop = true;
        }
        if (stop || generated >= budget) break;
        std::vector<llama_token> one{tok};
        rc = decodeTokens(h, one, 0);
        if (rc != 0) {
            failure = "llama_decode falhou na geração (código " + std::to_string(rc) + ")";
            break;
        }
    }
    llama_sampler_free(chain);

    if (!failure.empty()) {
        if (!env->ExceptionCheck()) throwState(env, failure);
        return nullptr;
    }
    jint out[2] = {static_cast<jint>(nPrompt), static_cast<jint>(generated)};
    jintArray result = env->NewIntArray(2);
    if (result != nullptr) env->SetIntArrayRegion(result, 0, 2, out);
    return result;
#else
    (void)handle;
    (void)jprompt;
    (void)maxTokens;
    (void)temperature;
    (void)jgrammar;
    (void)seed;
    (void)sink;
    throwState(env, "llama.cpp não foi compilado nesta build");
    return nullptr;
#endif
}

}  // extern "C"
