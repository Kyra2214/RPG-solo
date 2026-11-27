package dev.rpgsolo.ui

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Configuração persistida; a chave fica cifrada pelo Android Keystore e nunca em texto puro. */
data class StoredProviderSettings(
    val kind: String,
    val endpoint: String,
    val model: String,
    val cheapModel: String,
    val premiumModel: String,
    val apiKey: String,
    val cacheSystemPrompt: Boolean = false,
    val inputPricePerMillion: Double = 0.0,
    val outputPricePerMillion: Double = 0.0,
    val cacheReadPricePerMillion: Double = 0.0,
    val cacheCreationPricePerMillion: Double = 0.0,
    /** Nome de [dev.rpgsolo.ai.ProviderPreset] no modo gratuito pré-configurado; vazio = personalizado. */
    val preset: String = "",
    /** Modelos reservas, na ordem, usados quando o principal esgota ou sai do ar. */
    val fallbackModels: List<String> = emptyList(),
    /** Instante (ms) da última montagem automática da cadeia gratuita; 0 = nunca. */
    val modelsRefreshedAt: Long = 0L,
    /**
     * false = o jogador escolheu o narrador local; a configuração externa (e a chave) fica guardada,
     * mas não é usada até ele voltar a salvar um provedor externo.
     */
    val useExternal: Boolean = true,
    /**
     * 6.1.1: instante (ms) em que o jogador confirmou o aviso de rede e cota do narrador externo; 0 = sem consentimento
     * (externo desligado). Zerado ao voltar para o narrador local, para o aviso aparecer de novo na próxima ativação.
     */
    val externalConsentAt: Long = 0L,
)

class SecureSettings(context: Context) {
    private val preferences = context.getSharedPreferences("rpgsolo_provider", Context.MODE_PRIVATE)

    fun load(): StoredProviderSettings? {
        val kind = preferences.getString("kind", null) ?: return null
        val endpoint = preferences.getString("endpoint", null) ?: return null
        val model = preferences.getString("model", null) ?: return null
        val encrypted = preferences.getString("api_key", null) ?: return null
        val apiKey = decrypt(encrypted) ?: return null
        return StoredProviderSettings(
            kind = kind,
            endpoint = endpoint,
            model = model,
            cheapModel = preferences.getString("cheap_model", "").orEmpty(),
            premiumModel = preferences.getString("premium_model", "").orEmpty(),
            apiKey = apiKey,
            cacheSystemPrompt =
                preferences.getBoolean(
                    "cache_system_prompt",
                    endpoint.startsWith("https://api.anthropic.com/"),
                ),
            inputPricePerMillion = preferences.getString("price_input_per_million", "0")?.toDoubleOrNull() ?: 0.0,
            outputPricePerMillion = preferences.getString("price_output_per_million", "0")?.toDoubleOrNull() ?: 0.0,
            cacheReadPricePerMillion = preferences.getString("price_cache_read_per_million", "0")?.toDoubleOrNull() ?: 0.0,
            cacheCreationPricePerMillion = preferences.getString("price_cache_creation_per_million", "0")?.toDoubleOrNull() ?: 0.0,
            preset = preferences.getString("preset", "").orEmpty(),
            fallbackModels = preferences.getString("fallback_models", "").orEmpty().lines().filter { it.isNotBlank() },
            modelsRefreshedAt = preferences.getLong("models_refreshed_at", 0L),
            useExternal = preferences.getBoolean("use_external", true),
            // ASSUMINDO: quem já usava o externo antes do 6.1.1 o ativou de propósito; vale como consentimento (1 = legado).
            externalConsentAt =
                if (preferences.contains("external_consent_at")) {
                    preferences.getLong("external_consent_at", 0L)
                } else if (preferences.getBoolean("use_external", true)) {
                    1L
                } else {
                    0L
                },
        )
    }

    fun save(settings: StoredProviderSettings) {
        preferences.edit()
            .putString("kind", settings.kind)
            .putString("endpoint", settings.endpoint)
            .putString("model", settings.model)
            .putString("cheap_model", settings.cheapModel)
            .putString("premium_model", settings.premiumModel)
            .putBoolean("cache_system_prompt", settings.cacheSystemPrompt)
            .putString("price_input_per_million", settings.inputPricePerMillion.toString())
            .putString("price_output_per_million", settings.outputPricePerMillion.toString())
            .putString("price_cache_read_per_million", settings.cacheReadPricePerMillion.toString())
            .putString("price_cache_creation_per_million", settings.cacheCreationPricePerMillion.toString())
            .putString("preset", settings.preset)
            .putString("fallback_models", settings.fallbackModels.joinToString("\n"))
            .putLong("models_refreshed_at", settings.modelsRefreshedAt)
            .putBoolean("use_external", settings.useExternal)
            .putLong("external_consent_at", settings.externalConsentAt)
            .putString("api_key", encrypt(settings.apiKey))
            .apply()
    }

    /** 6.1.2: teto diário de requisições externas e a contagem do dia (sem segredo; fora da chave cifrada). */
    data class BudgetState(val limit: Int, val day: Long, val used: Int)

    fun loadBudget(): BudgetState =
        BudgetState(
            limit = preferences.getInt("budget_limit", dev.rpgsolo.ai.ExternalRequestBudget.DEFAULT_DAILY_LIMIT),
            day = preferences.getLong("budget_day", -1L),
            used = preferences.getInt("budget_used", 0),
        )

    fun saveBudget(state: BudgetState) {
        preferences.edit()
            .putInt("budget_limit", state.limit)
            .putLong("budget_day", state.day)
            .putInt("budget_used", state.used)
            .apply()
    }

    /** Apaga só a chave e a configuração do provedor; o teto e a contagem do dia ficam (não são segredo). */
    fun clear() {
        val budget = loadBudget()
        preferences.edit().clear().apply()
        saveBudget(budget)
    }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (!store.containsAlias(KEY_ALIAS)) {
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            generator.init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build(),
            )
            generator.generateKey()
        }
        return store.getKey(KEY_ALIAS, null) as SecretKey
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val body = Base64.encodeToString(cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8)), Base64.NO_WRAP)
        return "$iv:$body"
    }

    private fun decrypt(value: String): String? =
        try {
            val parts = value.split(':', limit = 2)
            require(parts.size == 2)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                secretKey(),
                GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)),
            )
            String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }

    private companion object {
        const val KEY_ALIAS = "rpgsolo_provider_key_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
