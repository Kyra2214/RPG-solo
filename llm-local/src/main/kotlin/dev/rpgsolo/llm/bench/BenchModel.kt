package dev.rpgsolo.llm.bench

import dev.rpgsolo.llm.ChatMlTemplate
import dev.rpgsolo.llm.Llama32Template
import dev.rpgsolo.llm.PromptTemplate

/** 5.4.2: modelo candidato da bateria: identificação, rótulo do relatório e o formato de prompt dele. */
data class BenchModel(
    val id: String,
    val displayName: String,
    val template: PromptTemplate,
)

object BenchModels {
    /** Padrão da decisão D2. O id bate com o `ModelCatalog.QWEN25_1_5B_Q4KM`. */
    val QWEN25_1_5B =
        BenchModel("qwen2.5-1.5b-instruct-q4_k_m", "Qwen2.5-1.5B-Instruct (Q4_K_M)", ChatMlTemplate)

    /** Alternativa da D2, comparada na bateria. */
    val LLAMA32_1B =
        BenchModel("llama-3.2-1b-instruct-q4_k_m", "Llama 3.2 1B Instruct (Q4_K_M)", Llama32Template)

    val ALL: List<BenchModel> = listOf(QWEN25_1_5B, LLAMA32_1B)

    fun byId(id: String): BenchModel? = ALL.firstOrNull { it.id == id }
}
