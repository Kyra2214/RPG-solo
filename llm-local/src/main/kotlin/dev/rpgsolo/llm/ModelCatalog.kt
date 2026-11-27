package dev.rpgsolo.llm

/**
 * 5.3.1: modelos conhecidos. O SHA-256 e o tamanho oficiais ainda NÃO foram registrados (sem rede na sessão que criou
 * este arquivo; nada foi inventado): até preencher, o download é recusado e só a importação de arquivo funciona, gravando
 * o modelo como "não verificado". O endereço abaixo precisa ser conferido antes de ser usado.
 */
object ModelCatalog {
    val QWEN25_1_5B_Q4KM =
        ModelSpec(
            id = "qwen2.5-1.5b-instruct-q4_k_m",
            displayName = "Qwen2.5-1.5B-Instruct (Q4_K_M)",
            fileName = "qwen2.5-1.5b-instruct-q4_k_m.gguf",
            sha256 = null,
            sizeBytes = null,
            url = null,
        )

    val ALL: List<ModelSpec> = listOf(QWEN25_1_5B_Q4KM)

    fun byId(id: String): ModelSpec? = ALL.firstOrNull { it.id == id }
}
