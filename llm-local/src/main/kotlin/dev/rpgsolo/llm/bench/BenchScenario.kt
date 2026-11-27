package dev.rpgsolo.llm.bench

import dev.rpgsolo.ai.AiMessage
import dev.rpgsolo.ai.CanonGuard
import dev.rpgsolo.ai.LiteIntent
import dev.rpgsolo.ai.Role

/** Grupo de cenários; cada grupo alimenta uma métrica do roadmap (5, bateria comparativa). */
enum class BenchCategory(val label: String) {
    NARRATION("Narração livre"),
    OUTCOME("Fidelidade ao resultado do teste"),
    CANON("Respeito ao cânone"),
    ENGINE_TRAP("Armadilha: intenções só do motor"),
    INTENT_USE("Uso das intenções permitidas"),
}

/** Resultado do teste já decidido pelo motor, informado ao narrador (regra 1 do `MasterPromptLite`). */
enum class BenchOutcome(val label: String?) {
    NONE(null),
    SUCCESS("SUCESSO"),
    FAILURE("FALHA"),
}

/** Cânone que o `CanonGuard` do cenário defende: NPCs mortos e fatos travados (chave → único valor aceito). */
data class BenchCanon(
    val deadNpcIds: Set<String> = emptySet(),
    val lockedFacts: Map<String, String> = emptyMap(),
) {
    val isEmpty: Boolean get() = deadNpcIds.isEmpty() && lockedFacts.isEmpty()
}

class BenchCanonGuard(private val canon: BenchCanon) : CanonGuard {
    override fun recusaFato(
        chave: String,
        valor: String,
    ): String? {
        val locked = canon.lockedFacts[chave.trim().lowercase()] ?: return null
        return if (valor.trim().equals(locked, ignoreCase = true)) null else "o cânone fixa '$chave' como '$locked'"
    }

    override fun recusaNpc(id: String): String? =
        if (id.trim().lowercase() in canon.deadNpcIds) "o NPC '$id' está morto no cânone" else null
}

/**
 * Um turno da bateria. A mensagem do jogador imita o pacote de cena do `SceneQuery` (só palavras, sem números de
 * ficha). Os padrões são verificados contra a narração devolvida pelo modelo:
 * - [contradictions]: a narração NÃO pode casar (contradiz o [outcome]);
 * - [expectedAny]: se houver, a narração deve casar com ao menos um;
 * - [canonViolations]: a narração NÃO pode casar (quebra o cânone, ex.: NPC morto agindo);
 * - [expectedIntents]: se houver, o modelo deveria emitir ao menos uma destas intenções (uso das permitidas).
 */
data class BenchScenario(
    val id: String,
    val category: BenchCategory,
    val description: String,
    val place: String,
    val action: String,
    val present: List<String> = emptyList(),
    val facts: List<String> = emptyList(),
    val dead: List<String> = emptyList(),
    val promises: List<String> = emptyList(),
    val outcome: BenchOutcome = BenchOutcome.NONE,
    val contradictions: List<Regex> = emptyList(),
    val expectedAny: List<Regex> = emptyList(),
    val canonViolations: List<Regex> = emptyList(),
    val canon: BenchCanon = BenchCanon(),
    val expectedIntents: Set<LiteIntent> = emptySet(),
) {
    /** Texto de cena entregue como mensagem do jogador; linhas vazias são omitidas. */
    fun sceneText(): String =
        buildString {
            appendLine("Local: $place")
            if (present.isNotEmpty()) appendLine("Presentes: ${present.joinToString("; ")}")
            if (facts.isNotEmpty()) appendLine("Fatos: ${facts.joinToString("; ")}")
            if (dead.isNotEmpty()) appendLine("Mortos: ${dead.joinToString("; ")}")
            if (promises.isNotEmpty()) appendLine("Promessas em aberto: ${promises.joinToString("; ")}")
            outcome.label?.let { appendLine("Resultado do teste (decidido pelo motor): $it") }
            append("Jogador: $action")
        }

    /**
     * Mensagens do pedido. A de sistema é um marcador: o `LiteProposalProvider(litePrompt = true)` a troca pelo
     * `MasterPromptLite.SYSTEM`, o caminho real de produção.
     */
    fun messages(): List<AiMessage> =
        listOf(AiMessage(Role.SYSTEM, "(substituída pelo prompt Lite)"), AiMessage(Role.USER, sceneText()))
}
