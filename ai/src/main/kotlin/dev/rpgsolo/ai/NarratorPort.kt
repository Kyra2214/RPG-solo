package dev.rpgsolo.ai

import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.CheckResult

/**
 * Roadmap do motor local, submódulo 2.1.1: contrato único de quem escreve a narração de uma jogada.
 * O motor decide e valida; o narrador só escreve (D4). Qualquer narrador devolve o mesmo [TurnOutcome]
 * que o [TurnRunner] já produz, então `GameLoop` e `PlayController` não precisam saber quem narrou.
 */
enum class NarratorKind {
    /** Provedor externo (OpenRouter, Groq, Anthropic...), opção premium desligada por padrão. */
    API,

    /** Mini LLM no aparelho (módulo `:llm-local`, Fase 5). */
    LOCAL,

    /** Frases-modelo determinísticas, sem LLM e sem rede. Rede de segurança final. */
    TEMPLATE,
}

/**
 * Tudo o que um narrador pode precisar para uma jogada. Os campos espelham os parâmetros de [TurnRunner.run]
 * (para o `ApiNarrator` e o `LocalNarrator`) e acrescentam [input] e [check] estruturados (para o `TemplateNarrator`,
 * que não lê o prompt montado).
 */
class NarratorTurn(
    val session: CampaignSession,
    /** Pedido já montado pelo `ContextAssembler`. Narradores sem LLM podem ignorá-lo. */
    val request: AiRequest,
    /** Entrada original da jogada; permite narrar por modelo sem interpretar o texto do prompt. */
    val input: PlayInput? = null,
    /** Resultado do teste do motor nesta jogada; null = ação sem teste. */
    val check: CheckResult? = null,
    val menu: CheckMenu? = null,
    val canRequest: Boolean = true,
    val playerEntityId: String? = null,
    val sceneNpcIds: Set<String> = emptySet(),
    val onNarrativeChunk: (String) -> Unit = {},
    val powers: PowerContext? = null,
    val attacks: AttackContext? = null,
    val quests: QuestContext? = null,
    /** true quando o motor marcou a jogada como importante (`NarrationTier.PREMIUM`). */
    val premium: Boolean = false,
)

/**
 * Quem narrou a última jogada, para o indicador da interface (submódulo 2.3.2).
 * [fallbackReason] só vem preenchido quando um narrador de prioridade maior foi tentado e caiu (ex.: "api: sem cota").
 */
data class NarratorInfo(
    val kind: NarratorKind,
    val name: String,
    val fallbackReason: String? = null,
)

interface NarratorPort {
    val kind: NarratorKind

    /** Nome curto para a interface e para o registro de qual narrador escreveu cada jogada. */
    val name: String

    /**
     * Resposta rápida e sem efeitos: o narrador tem condições de tentar agora? (ex.: API ligada pelo jogador,
     * modelo local instalado). Não faz rede nem carrega modelo.
     */
    fun isAvailable(): Boolean = true

    /**
     * Narra a jogada. Mesmo contrato do [TurnRunner.run]: nada fica gravado em caso de [TurnOutcome.Failed] ou
     * [TurnOutcome.Refused], e as propostas só chegam ao estado pelo lote atômico do motor.
     */
    fun narrate(turn: NarratorTurn): TurnOutcome
}
