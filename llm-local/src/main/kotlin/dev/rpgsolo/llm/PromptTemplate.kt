package dev.rpgsolo.llm

import dev.rpgsolo.ai.AiMessage
import dev.rpgsolo.ai.Role

/** Converte as mensagens do [dev.rpgsolo.ai.AiRequest] no texto que o modelo local espera (5.2). */
interface PromptTemplate {
    val stop: List<String>

    /** Uma mensagem renderizada, completa. */
    fun renderMessage(message: AiMessage): String

    /** Texto final que abre a vez do assistente. */
    val generationPrompt: String

    fun render(messages: List<AiMessage>): String = messages.joinToString("") { renderMessage(it) } + generationPrompt

    /** Início fixo do prompt (5.2.2): as mensagens de sistema que abrem a conversa, renderizadas igual a [render]. */
    fun renderPrefix(messages: List<AiMessage>): String =
        messages.takeWhile { it.role == Role.SYSTEM }.joinToString("") { renderMessage(it) }
}

/** ChatML, o formato do Qwen2.5-Instruct (decisão D2). */
object ChatMlTemplate : PromptTemplate {
    override val stop: List<String> = listOf("<|im_end|>", "<|im_start|>")

    override val generationPrompt: String = "<|im_start|>assistant\n"

    override fun renderMessage(message: AiMessage): String {
        val role =
            when (message.role) {
                Role.SYSTEM -> "system"
                Role.USER -> "user"
                Role.ASSISTANT -> "assistant"
            }
        return "<|im_start|>$role\n${message.content.trim()}<|im_end|>\n"
    }
}

/**
 * 5.4.2: formato do Llama 3.2 Instruct (candidato da bateria). Suposição registrada: o texto NÃO inclui
 * `<|begin_of_text|>`; o motor JNI (5.1.2) deve adicionar o BOS ao tokenizar (`add_special = true`) e interpretar os
 * tokens especiais do texto (`parse_special = true`). O cabeçalho opcional "Cutting Knowledge Date" do modelo oficial
 * não é usado: o prompt Lite já é o menor possível.
 */
object Llama32Template : PromptTemplate {
    override val stop: List<String> = listOf("<|eot_id|>", "<|start_header_id|>")

    override val generationPrompt: String = "<|start_header_id|>assistant<|end_header_id|>\n\n"

    override fun renderMessage(message: AiMessage): String {
        val role =
            when (message.role) {
                Role.SYSTEM -> "system"
                Role.USER -> "user"
                Role.ASSISTANT -> "assistant"
            }
        return "<|start_header_id|>$role<|end_header_id|>\n\n${message.content.trim()}<|eot_id|>"
    }
}
