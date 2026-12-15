package dev.rpgsolo.engine

import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * Executor do banco de histórias + quadro de secundárias do mundo.
 *
 * Contrato: `docs/FORMATO_BANCO_HISTORIAS.md` (incl. a correção de 2026-12-15: secundária é do
 * mundo, a campanha só autora a principal e referencia o banco por gatilhos).
 *
 * Zero API por construção: nenhuma função aqui chama provedor/rede; tudo é determinístico a
 * partir de (história, estado, personagem, semente). É o "turno comum = Porta 1" do banco.
 *
 * Ligação com o resto do motor (fiação futura, fora desta frente): [StoryState] é o estado da
 * história sorteada, distinto do [GameState] canônico — não duplica campanha/capítulo do motor
 * narrado, guarda só o fluxo do banco. Na fiação, [StoryState.flags]/[StoryState.knowledge]
 * espelham em `GameState.facts`/`knowledge`, [StoryState.knownMaps] em `GameState.knownPlaces`
 * (área deixa de estar escura), [StoryState.xp] soma no XP da entidade jogador (nível pela mesma
 * curva, ver [StoryEngine.level]) e [StoryState.liveEvents] é alimentado pelos relógios/dinâmica
 * do mundo vivo já existentes. Nada disso é forçado aqui: sem UI, sem provedor.
 */

/** Gatilhos de identidade do personagem, nos ids do catálogo/pacote (ex.: `anao`, `elfo`). */
data class StoryCharacter(
    val name: String,
    val race: String,
    val clazz: String,
    val profession: String,
    val homeKingdom: String,
    val alignment: String,
)

/**
 * Estado persistível da história sorteada + progresso nas secundárias do mundo.
 * Nível NÃO é campo: deriva do XP pela curva real ([StoryEngine.level]).
 * [liveEvents] = eventos vivos do mundo ativos agora (alimentado pela dinâmica do mundo);
 * [sideQuestCompletions] = id da secundária do mundo → vezes concluída (o dia da última
 * conclusão entra na fiação futura; sem ele, `cooldown:<dias>` é tratado de forma conservadora,
 * ver [StoryEngine.triggerScene]). Cena-gatilho: [activeSideQuests] aceitas em andamento,
 * [refusedSideQuests] recusadas (não redisparam), [postponedSideQuests] adiadas (voltam depois),
 * [lastTriggerPlaceId]/[lastTriggerChapterId] última cena-gatilho respondida (cooldown anti-spam)
 * e [triggerCountByChapter] contagem por capítulo para o teto por capítulo.
 */
@Serializable
data class StoryState(
    val storyId: String,
    val seed: Long,
    val sceneId: String,
    val flags: Set<String> = emptySet(),
    val choicesMade: List<String> = emptyList(),
    val sideQuestsDone: Set<String> = emptySet(),
    val knownMaps: Set<String> = emptySet(),
    val items: Set<String> = emptySet(),
    val reputation: Map<String, Int> = emptyMap(),
    val knowledge: Set<String> = emptySet(),
    val xp: Int = 0,
    val gold: Int = 0,
    val endingId: String? = null,
    val slots: Map<String, String> = emptyMap(),
    val liveEvents: Set<String> = emptySet(),
    val sideQuestCompletions: Map<String, Int> = emptyMap(),
    val activeSideQuests: Set<String> = emptySet(),
    val refusedSideQuests: Set<String> = emptySet(),
    val postponedSideQuests: Set<String> = emptySet(),
    val lastTriggerPlaceId: String? = null,
    val lastTriggerChapterId: String? = null,
    val triggerCountByChapter: Map<String, Int> = emptyMap(),
)

/**
 * Pacote fechado da cena-gatilho (motor → improvisador): o mini-LLM local improvisa narração,
 * fala e clima DENTRO disto; fato, objetivo, recompensa e estado são do motor. [openingLine]/
 * [offerStory] são o texto-base autorado (fallback); [knownPlaceIds] é tudo que pode ser
 * nomeado (área escura continua escura); [forbidden] são as travas montadas pelo motor.
 */
data class ScenePacket(
    val questId: String,
    val archetype: String,
    val npcName: String,
    val npcAppearance: String,
    val placeId: String,
    val triggerPlace: String,
    val openingLine: String,
    val offerStory: String,
    val objective: String,
    val rewardSummary: String,
    val characterName: String,
    val race: String,
    val clazz: String,
    val profession: String,
    val level: Int,
    val homeKingdom: String,
    val knownPlaceIds: Set<String>,
    val forbidden: List<String>,
)

/**
 * Improvisador de cena: devolve só texto de cena (narração + fala), ou null para usar o
 * texto-base. A implementação real é o mini-LLM local (módulo llm-local, `LlamaEngine.generate`
 * com prompt Lite montado do pacote) — fiação fora desta frente, porque engine não depende de
 * llm-local (dependência invertida quebraria o módulo); quem liga é a camada que conhece os
 * dois (app/ai), implementando esta interface. Nunca API: improvisador é local ou não existe.
 */
interface SceneImproviser {
    fun improvise(packet: ScenePacket): String?
}

object StoryEngine {

    /**
     * Curva de nível REAPROVEITADA, não inventada: é a do pacote próprio, via [EngineConfig.levelFor]
     * (Commands.kt) — limiares de `rules/.../packages/sistema-proprio/progressao.txt`
     * (nível 2..6 = 10/25/45/70/100 XP totais) + `custo_nivel_fator|5` de `criacao.txt`
     * (subir para o nível N custa 5×N além da tabela). Confere com `ProgressaoSemTetoTest`:
     * nível 10 = 270, 20 = 1.045, **30 = 2.320 XP totais**. O contrato `level(state)` não recebe
     * config, então os valores do pacote próprio ficam espelhados aqui; se o pacote mudar,
     * mudar aqui também (ou usar a sobrecarga com [EngineConfig] na fiação).
     */
    private val ownPackageConfig = EngineConfig(
        levelThresholds = listOf(10, 25, 45, 70, 100),
        levelCostFactor = 5,
    )

    /** Nível derivado do XP pela curva real do pacote próprio (ver [ownPackageConfig]). */
    fun level(state: StoryState): Int = level(state, ownPackageConfig)

    /** Idem, com a config do pacote carregado (fiação futura). */
    fun level(state: StoryState, config: EngineConfig): Int = config.levelFor(state.xp.coerceAtLeast(0))

    /**
     * Sorteio secreto e determinístico: entre as histórias do [filter] compatíveis com o nível do
     * personagem, escolhe uma pela [seed]. O personagem do contrato nasce agora (sem XP), ou seja
     * nível 1 — compatível = `levelMin <= 1 <= levelMax`. A lista é ordenada por id antes do
     * sorteio, então a mesma semente sorteia a mesma história independente da ordem de entrada.
     * Os slots da história sorteada também são sorteados pela semente (estáveis por história+semente).
     * A cena inicial é a de menor ordem do capítulo de menor número.
     */
    fun draw(
        stories: List<Story>,
        filter: String,
        character: StoryCharacter,
        seed: Long,
    ): StoryState {
        val startLevel = 1 // personagem novo, xp = 0
        val compatible = stories
            .filter { it.filter == filter && startLevel in it.levelMin..it.levelMax }
            .sortedBy { it.id }
        require(compatible.isNotEmpty()) {
            "nenhuma história do filtro '$filter' compatível com personagem de nível $startLevel"
        }
        val story = compatible[Random(seed).nextInt(compatible.size)]
        val slotRandom = Random(seed * 31 + story.id.hashCode())
        val slots = story.slots.keys.sorted().associateWith { key ->
            val values = story.slots.getValue(key)
            values[slotRandom.nextInt(values.size)]
        }
        val firstScene = firstScene(story)
        val state = StoryState(storyId = story.id, seed = seed, sceneId = firstScene.id, slots = slots)
        return applyEndingIfAny(story, state, character)
    }

    fun currentScene(
        story: Story,
        state: StoryState,
    ): StoryScene {
        requireStory(story, state)
        return story.scenes.firstOrNull { it.id == state.sceneId }
            ?: throw IllegalStateException("cena '${state.sceneId}' não existe na história '${story.id}'")
    }

    /**
     * Texto da cena atual: narração-base + variantes cujas condições valem, na ordem do arquivo,
     * como parágrafos complementares (decisão desta frente: variante COMPLEMENTA, não substitui —
     * várias podem valer ao mesmo tempo, ex. raça e classe; a autoria escreve o complemento).
     * Depois substitui os slots: `{nome}`, `{raca}`, `{classe}`, `{profissao}`, `{reino_origem}`,
     * `{cidade_atual}` (id do lugar da cena — o motor não tem nomes de lugares reais; a UI mapeia)
     * e `{slot:<chave>}` (valor sorteado na criação). Slot desconhecido fica como está no texto,
     * para o erro de autoria aparecer em vez de sumir em silêncio.
     */
    fun sceneText(
        story: Story,
        state: StoryState,
        character: StoryCharacter,
    ): String {
        val scene = currentScene(story, state)
        val parts = mutableListOf(scene.text)
        for (variant in story.variants) {
            if (variant.sceneId == scene.id && conditionHolds(variant.condition, state, character)) {
                parts += variant.text
            }
        }
        return renderText(parts.joinToString("\n\n"), story, state, character)
    }

    /** Substituição de slots em qualquer texto da história (escolhas, secundárias, finais). */
    fun renderText(
        text: String,
        story: Story,
        state: StoryState,
        character: StoryCharacter,
    ): String {
        var out = text
            .replace("{nome}", character.name)
            .replace("{raca}", character.race)
            .replace("{classe}", character.clazz)
            .replace("{profissao}", character.profession)
            .replace("{reino_origem}", character.homeKingdom)
        val scene = story.scenes.firstOrNull { it.id == state.sceneId }
        if (scene != null) out = out.replace("{cidade_atual}", scene.placeId)
        for ((key, value) in state.slots) out = out.replace("{slot:$key}", value)
        state.slots["npc_nome"]?.let { out = out.replace("{npc_nome}", it) }
        state.slots["npc_aparencia"]?.let { out = out.replace("{npc_aparencia}", it) }
        return out
    }

    /** Escolhas da cena atual cujas condições valem. Campanha encerrada não oferece escolha. */
    fun availableChoices(
        story: Story,
        state: StoryState,
        character: StoryCharacter,
    ): List<StoryChoice> {
        val scene = currentScene(story, state)
        if (state.endingId != null) return emptyList()
        return story.choices.filter { it.sceneId == scene.id && conditionHolds(it.condition, state, character) }
    }

    /**
     * Faz a escolha: valida cena atual + condição, aplica os efeitos UMA vez por escolha
     * (repetir a mesma escolha ao revisitar a cena move o personagem, mas não reaplica efeito —
     * idempotente por id), avança para a próxima cena e, se ela tiver um `final` cuja condição
     * vale (avaliada depois dos efeitos), encerra a campanha com esse final (primeiro que valer,
     * na ordem do arquivo).
     */
    fun choose(
        story: Story,
        state: StoryState,
        character: StoryCharacter,
        choiceId: String,
    ): StoryState {
        val scene = currentScene(story, state)
        check(state.endingId == null) { "campanha já encerrada no final '${state.endingId}'" }
        val choice = story.choices.firstOrNull { it.id == choiceId }
            ?: throw IllegalArgumentException("escolha '$choiceId' não existe na história '${story.id}'")
        require(choice.sceneId == scene.id) {
            "escolha '$choiceId' é da cena '${choice.sceneId}', não da cena atual '${scene.id}'"
        }
        require(conditionHolds(choice.condition, state, character)) {
            "condição da escolha '$choiceId' não vale: '${choice.condition}'"
        }
        var next = state.copy(sceneId = choice.nextSceneId)
        if (choiceId !in state.choicesMade) {
            next = applyEffects(choice.effects, next)
            next = next.copy(choicesMade = next.choicesMade + choiceId)
        }
        return applyEndingIfAny(story, next, character)
    }

    /**
     * COMPATIBILIDADE (deprecado): secundárias embutidas na história, pool do capítulo da cena
     * atual. O caminho principal é o banco do mundo ([sideQuestBoard]) — secundária nova não
     * entra em arquivo de história. Mantido para fixtures/histórias legadas e para o simulador.
     */
    fun availableSideQuests(
        story: Story,
        state: StoryState,
        character: StoryCharacter,
    ): List<StorySideQuest> {
        val scene = currentScene(story, state)
        if (state.endingId != null) return emptyList()
        return story.sideQuests.filter {
            it.chapterId == scene.chapterId &&
                it.id !in state.sideQuestsDone &&
                conditionHolds(it.condition, state, character)
        }
    }

    /** COMPATIBILIDADE (deprecado): conclui secundária embutida; efeitos uma única vez por id. */
    fun completeSideQuest(
        story: Story,
        state: StoryState,
        character: StoryCharacter,
        sideQuestId: String,
    ): StoryState {
        currentScene(story, state)
        val quest = story.sideQuests.firstOrNull { it.id == sideQuestId }
            ?: throw IllegalArgumentException("secundária '$sideQuestId' não existe na história '${story.id}'")
        if (sideQuestId in state.sideQuestsDone) return state // idempotente: não reaplica
        require(conditionHolds(quest.condition, state, character)) {
            "condição da secundária '$sideQuestId' não vale: '${quest.condition}'"
        }
        val next = applyEffects(quest.effects, state)
        return next.copy(
            sideQuestsDone = next.sideQuestsDone + sideQuestId,
            sideQuestCompletions = next.sideQuestCompletions + (sideQuestId to (next.sideQuestCompletions[sideQuestId] ?: 0) + 1),
        )
    }

    /** Teto de cenas-gatilho de secundária por capítulo da principal (calibrar na simulação). */
    const val MAX_TRIGGERS_PER_CHAPTER = 2

    /**
     * Cena-gatilho de secundária do mundo: no máximo UMA por chegada a um lugar. Elegível =
     * [WorldSideQuest.placeId] é o lugar atual + pré-requisito valendo + evento vivo compatível
     * + gancho valendo (ver abaixo) + repetibilidade respeitada + não ativa + não recusada
     * (recusada não redispara; adiada pode voltar). Entre as elegíveis, sorteio determinístico
     * por semente do estado (mesma chegada, mesmo estado → mesma cena).
     *
     * Cooldown anti-spam: se a última cena-gatilho respondida foi neste mesmo lugar e capítulo,
     * devolve null; e no máximo [MAX_TRIGGERS_PER_CHAPTER] por capítulo. Como esta função é pura
     * (não grava estado), quem apresenta a cena TEM que registrar a resposta do jogador com
     * [acceptSideQuest]/[refuseSideQuest]/[postponeSideQuest] — é a resposta que grava o
     * cooldown. Sem resposta registrada, a cena pode reaparecer na próxima chegada (por desenho:
     * o personagem foi embora sem responder).
     *
     * Ganchos conferidos pelo MOTOR, não só pelo dado:
     * - `prova-pericia`: só nas faixas dos múltiplos de 5 (nível 4–5, 9–10, …, 29–30), porque é
     *   aí que a prova de perícia do pacote próprio acontece (`nivel_missao_pericia=5`);
     * - `ponto-habilidade`: qualquer nível (todo nível dá +1 ponto de habilidade; sem faixa);
     * - `evento-vivo`: exige evento vivo declarado e ativo;
     * - `principal`: nunca dispara sozinha aqui — é a campanha que a referencia na cena dela
     *   (aceitar/concluir continuam possíveis pelo fluxo da principal);
     * - `nenhum`/`encontro-aleatorio`: sem trava extra além de lugar/condição/evento.
     */
    fun triggerScene(
        quests: List<WorldSideQuest>,
        state: StoryState,
        character: StoryCharacter,
        placeId: String,
        chapterId: String?,
    ): WorldSideQuest? {
        if (state.lastTriggerPlaceId == placeId && state.lastTriggerChapterId == chapterId) return null
        if (chapterId != null && (state.triggerCountByChapter[chapterId] ?: 0) >= MAX_TRIGGERS_PER_CHAPTER) {
            return null
        }
        val eligible = quests.filter { quest ->
            quest.placeId == placeId &&
                quest.id !in state.activeSideQuests &&
                quest.id !in state.refusedSideQuests &&
                liveEventAllows(quest.liveEvent, state) &&
                repeatabilityAllows(quest, state) &&
                hookAllows(quest, state) &&
                conditionHolds(quest.condition, state, character)
        }.sortedBy { it.id }
        if (eligible.isEmpty()) return null
        val firedBefore = state.triggerCountByChapter.values.sum()
        val random = Random(
            state.seed * 31 + placeId.hashCode() * 7L + (chapterId?.hashCode() ?: 0) + firedBefore * 1_000_003L,
        )
        return eligible[random.nextInt(eligible.size)]
    }

    private fun hookAllows(
        quest: WorldSideQuest,
        state: StoryState,
    ): Boolean = when (quest.hook) {
        "prova-pericia" -> {
            val lvl = level(state)
            lvl % 5 == 4 || lvl % 5 == 0
        }
        "evento-vivo" -> quest.liveEvent.isNotBlank() && !quest.liveEvent.startsWith("!") &&
            quest.liveEvent in state.liveEvents
        "principal" -> false
        else -> true // nenhum, ponto-habilidade (qualquer nível), encontro-aleatorio
    }

    /**
     * Apresentação da cena-gatilho com nome/aparência do apresentador sorteados por semente
     * (estado + secundária + lugar): `{npc_nome}`/`{npc_aparencia}` em fala/história/texto são
     * substituídos, junto dos slots normais. Se o estado já traz `npc_nome`/`npc_aparencia` em
     * [StoryState.slots] (fiação futura com NPC real do mundo), esse valor vence o sorteio.
     * As listas abaixo são apresentação genérica do motor; identidade de verdade é do mundo.
     */
    fun presentSideQuest(
        quest: WorldSideQuest,
        state: StoryState,
        character: StoryCharacter,
    ): WorldSideQuest {
        val (name, look) = npcIdentity(quest, state)
        fun render(text: String): String = text
            .replace("{npc_nome}", name)
            .replace("{npc_aparencia}", look)
            .replace("{nome}", character.name)
            .replace("{raca}", character.race)
            .replace("{classe}", character.clazz)
            .replace("{profissao}", character.profession)
            .replace("{reino_origem}", character.homeKingdom)
            .replace("{cidade_atual}", quest.placeId)
        return quest.copy(
            openingLine = render(quest.openingLine),
            offerStory = render(quest.offerStory),
            text = render(quest.text),
        )
    }

    /** Nome/aparência determinísticos do apresentador (semente + secundária + lugar). */
    private fun npcIdentity(
        quest: WorldSideQuest,
        state: StoryState,
    ): Pair<String, String> {
        val random = Random(state.seed * 17 + quest.id.hashCode() * 13L + quest.placeId.hashCode())
        val name = state.slots["npc_nome"] ?: NPC_NAMES[random.nextInt(NPC_NAMES.size)]
        val look = state.slots["npc_aparencia"] ?: NPC_LOOKS[random.nextInt(NPC_LOOKS.size)]
        return name to look
    }

    private val NPC_NAMES = listOf(
        "Anselmo", "Berta", "Casimiro", "Doralice", "Elias", "Firmina",
        "Gaspar", "Hortência", "Inácio", "Josefa", "Leôncio", "Madalena",
    )
    private val NPC_LOOKS = listOf(
        "barba grisalha e chapéu gasto", "mãos calejadas e olhar cansado",
        "capa remendada e bengala de madeira", "cabelo preso e avental enfarinhado",
        "cicatriz na sobrancelha e sorriso torto", "óculos redondos e dedos manchados de tinta",
        "botas enlameadas e mochila de couro", "lenço colorido e voz rouca",
    )

    /** Aceita a oferta da cena-gatilho: entra ativa, sai de adiadas, grava o cooldown. */
    fun acceptSideQuest(
        quests: List<WorldSideQuest>,
        state: StoryState,
        character: StoryCharacter,
        questId: String,
        chapterId: String? = null,
    ): StoryState {
        val quest = findWorldQuest(quests, questId)
        check(questId !in state.refusedSideQuests) { "secundária '$questId' foi recusada; não aceita depois" }
        check(questId !in state.activeSideQuests) { "secundária '$questId' já está ativa" }
        check(repeatabilityAllows(quest, state)) {
            "secundária '$questId' já concluída e não repetível agora (${quest.repeatable})"
        }
        require(conditionHolds(quest.condition, state, character)) {
            "pré-requisito da secundária '$questId' não vale: '${quest.condition}'"
        }
        return recordTrigger(state, quest, chapterId).copy(
            activeSideQuests = state.activeSideQuests + questId,
            postponedSideQuests = state.postponedSideQuests - questId,
        )
    }

    /** Recusa a oferta: registra e não redispara (fechada pra sempre neste estado). */
    fun refuseSideQuest(
        quests: List<WorldSideQuest>,
        state: StoryState,
        questId: String,
        chapterId: String? = null,
    ): StoryState {
        val quest = findWorldQuest(quests, questId)
        return recordTrigger(state, quest, chapterId).copy(
            refusedSideQuests = state.refusedSideQuests + questId,
            activeSideQuests = state.activeSideQuests - questId,
            postponedSideQuests = state.postponedSideQuests - questId,
        )
    }

    /** Adia a oferta: pode voltar numa próxima chegada (respeitando o cooldown). */
    fun postponeSideQuest(
        quests: List<WorldSideQuest>,
        state: StoryState,
        questId: String,
        chapterId: String? = null,
    ): StoryState {
        val quest = findWorldQuest(quests, questId)
        check(questId !in state.refusedSideQuests) { "secundária '$questId' foi recusada; não adia" }
        return recordTrigger(state, quest, chapterId).copy(
            postponedSideQuests = state.postponedSideQuests + questId,
            activeSideQuests = state.activeSideQuests - questId,
        )
    }

    private fun findWorldQuest(
        quests: List<WorldSideQuest>,
        questId: String,
    ): WorldSideQuest = quests.firstOrNull { it.id == questId }
        ?: throw IllegalArgumentException("secundária do mundo '$questId' não existe no catálogo")

    /** Grava a cena-gatilho respondida: último lugar/capítulo + contagem do capítulo. */
    private fun recordTrigger(
        state: StoryState,
        quest: WorldSideQuest,
        chapterId: String?,
    ): StoryState = state.copy(
        lastTriggerPlaceId = quest.placeId,
        lastTriggerChapterId = chapterId,
        triggerCountByChapter = if (chapterId == null) {
            state.triggerCountByChapter
        } else {
            state.triggerCountByChapter + (chapterId to (state.triggerCountByChapter[chapterId] ?: 0) + 1)
        },
    )

    /**
     * Conclui uma secundária do mundo ACEITA (fluxo cena-gatilho → aceitar → concluir; concluir
     * sem aceitar é erro). Aplica os efeitos uma vez por conclusão permitida, sai de ativas/
     * adiadas e persiste a contagem em [StoryState.sideQuestCompletions] (e o id em
     * [StoryState.sideQuestsDone], para o gatilho `secundaria:<id>` da principal). Repetível
     * `sim` tem retorno decrescente: recompensas numéricas (xp, ouro, reputação) dividem por
     * (vezes já concluídas + 1) — 2ª vez metade, 3ª um terço…; item/flag/mapa/conhecimento são
     * conjuntos, naturalmente idempotentes.
     */
    fun completeWorldSideQuest(
        quests: List<WorldSideQuest>,
        state: StoryState,
        character: StoryCharacter,
        questId: String,
    ): StoryState {
        val quest = findWorldQuest(quests, questId)
        check(questId in state.activeSideQuests) {
            "secundária '$questId' não está ativa; aceite a oferta da cena-gatilho antes de concluir"
        }
        check(repeatabilityAllows(quest, state)) {
            "secundária '$questId' já concluída e não repetível agora (${quest.repeatable})"
        }
        val doneBefore = state.sideQuestCompletions[questId] ?: 0
        val next = applyEffects(quest.effects, state, divisor = doneBefore + 1)
        return next.copy(
            activeSideQuests = next.activeSideQuests - questId,
            postponedSideQuests = next.postponedSideQuests - questId,
            sideQuestsDone = next.sideQuestsDone + questId,
            sideQuestCompletions = next.sideQuestCompletions + (questId to doneBefore + 1),
        )
    }

    /**
     * DEPRECADO: quadro/lista de secundárias não é caminho do jogador (decisão de Alexandre:
     * secundária nasce em cena-gatilho, ver [triggerScene]). Mantido só como diagnóstico para
     * simulador/auditoria enxergarem o pool elegível num lugar; a UI não deve exibir isto.
     */
    @Deprecated("Secundária nasce em cena-gatilho (triggerScene), não em quadro/lista")
    fun sideQuestBoard(
        quests: List<WorldSideQuest>,
        state: StoryState,
        character: StoryCharacter,
        placeId: String,
    ): List<WorldSideQuest> = quests.filter { quest ->
        quest.placeId == placeId &&
            quest.id !in state.activeSideQuests &&
            quest.id !in state.refusedSideQuests &&
            liveEventAllows(quest.liveEvent, state) &&
            repeatabilityAllows(quest, state) &&
            hookAllows(quest, state) &&
            conditionHolds(quest.condition, state, character)
    }

    /**
     * Monta o pacote fechado da cena-gatilho de [quest]: texto-base já com slots, recompensa em
     * palavras do mundo derivada dos efeitos (sem flag interna), lugares nomeáveis = mapas
     * conhecidos + lugar atual, e as travas [ScenePacket.forbidden] sempre presentes.
     */
    fun scenePacket(
        quest: WorldSideQuest,
        state: StoryState,
        character: StoryCharacter,
    ): ScenePacket {
        val presented = presentSideQuest(quest, state, character)
        val (name, look) = npcIdentity(quest, state)
        return ScenePacket(
            questId = quest.id,
            archetype = quest.archetype,
            npcName = name,
            npcAppearance = look,
            placeId = quest.placeId,
            triggerPlace = quest.triggerPlace,
            openingLine = presented.openingLine,
            offerStory = presented.offerStory,
            objective = quest.objective,
            rewardSummary = rewardSummary(quest.effects),
            characterName = character.name,
            race = character.race,
            clazz = character.clazz,
            profession = character.profession,
            level = level(state),
            homeKingdom = character.homeKingdom,
            knownPlaceIds = state.knownMaps + quest.placeId,
            forbidden = listOf(
                "não alterar o objetivo nem a recompensa da oferta",
                "não prometer item, ouro ou XP fora do pacote",
                "não nomear lugar fora dos lugares conhecidos (área escura continua escura)",
                "não decidir aceite, recusa ou adiamento pelo jogador",
                "não inventar NPC com poder de mudar o estado do jogo",
                "não revelar números de bastidor além do que o personagem saberia",
            ),
        )
    }

    /** Recompensa dos efeitos em palavras do mundo; flag interna nunca é prometida em cena. */
    internal fun rewardSummary(effects: String): String {
        val parts = mutableListOf<String>()
        for (raw in effects.split(';')) {
            val effect = raw.trim()
            when {
                effect.startsWith("ouro=") -> parts += "${effect.removePrefix("ouro=")} moedas de ouro"
                effect.startsWith("xp=") -> parts += "${effect.removePrefix("xp=")} de experiência"
                effect.startsWith("item=") -> parts += "o item ${effect.removePrefix("item=")}"
                effect.startsWith("mapa=") -> parts += "o conhecimento do caminho para ${effect.removePrefix("mapa=")}"
                effect.startsWith("reputacao:") ->
                    parts += "reconhecimento de ${effect.removePrefix("reputacao:").substringBefore(':')}"
                effect.startsWith("conhecimento=") -> parts += "um conhecimento novo"
                // flag: é bastidor, não entra na promessa
            }
        }
        return if (parts.isEmpty()) "gratidão de quem pede" else parts.joinToString(" e ")
    }

    /**
     * Cartão de cena mínimo e SEM ESTADO para o mini-LLM: quem/onde/tom/objetivo em poucas
     * linhas, sem histórico da campanha — o motor lembra e decide, o modelo improvisa e
     * esquece. Alvo ≤ ~600 caracteres além do system Lite (medido em teste); textos autorados
     * longos são cortados no cartão (o texto-base completo continua sendo o fallback).
     */
    fun sceneCard(packet: ScenePacket): String {
        fun cut(text: String, max: Int): String =
            if (text.length <= max) text else text.take(max - 1).trimEnd() + "…"
        val known = packet.knownPlaceIds.sorted()
        val knownText = if (known.size <= 6) {
            known.joinToString(", ")
        } else {
            known.take(6).joinToString(", ") + " (+${known.size - 6})"
        }
        return listOf(
            "Cena: ${packet.npcName} (${packet.archetype}, ${cut(packet.npcAppearance, 48)}) chama " +
                "${packet.characterName} (${packet.race} ${packet.clazz}, nível ${packet.level}) " +
                "em ${packet.triggerPlace} de ${packet.placeId}.",
            "Tom: livro, narração breve e fala curta do NPC, reagindo a quem o personagem é.",
            "Abertura: \"${cut(packet.openingLine, 120)}\"",
            "Oferta: ${cut(packet.offerStory, 160)}",
            "Objetivo: ${cut(packet.objective, 90)} Recompensa: ${cut(packet.rewardSummary, 80)}.",
            "Só nomeie estes lugares: $knownText.",
            "Proibido: mudar objetivo/recompensa, prometer fora do pacote, nomear lugar " +
                "desconhecido, decidir pelo jogador. Responda só a cena, sem JSON.",
        ).joinToString("\n")
    }

    /**
     * Apresenta a cena-gatilho: tenta improvisar com o mini-LLM local ([improviser]) e valida a
     * saída contra o pacote; em QUALQUER falha — sem improvisador, null, exceção, timeout do
     * lado de lá, saída vazia/gigante, lugar desconhecido citado, recompensa divergente — cai
     * no texto-base autorado (fala de abertura + história da oferta, com slots). Nunca trava,
     * nunca chama API e nunca muda estado: estado só muda nas escolhas validadas
     * (aceitar/recusar/adiar/concluir), idêntico com ou sem improvisação.
     *
     * A validação aqui é a mínima local; quando `StoryMonitors` ganhar o validador de
     * improvisação do contrato, ele substitui [improvisationIsValid] sem mudar esta assinatura.
     */
    fun presentTriggerScene(
        quest: WorldSideQuest,
        state: StoryState,
        character: StoryCharacter,
        improviser: SceneImproviser? = null,
    ): String {
        val packet = scenePacket(quest, state, character)
        val baseText = listOf(packet.openingLine, packet.offerStory)
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
        if (improviser == null) return baseText
        val improvised = try {
            improviser.improvise(packet)
        } catch (e: Exception) {
            null // modelo ausente/timeout/erro nativo: texto-base, jogo não trava
        }
        return if (improvised != null && improvisationIsValid(packet, improvised)) {
            improvised.trim()
        } else {
            baseText
        }
    }

    /**
     * Validação mínima da improvisação contra o pacote: não vazia, não gigante (teto de
     * [MAX_IMPROVISED_CHARS]), sem slot não resolvido, sem citar id de lugar fora de
     * [ScenePacket.knownPlaceIds] e sem prometer número de ouro/experiência divergente do
     * pacote. Rejeição é silenciosa pro jogador (ele vê o texto-base).
     */
    internal fun improvisationIsValid(
        packet: ScenePacket,
        text: String,
    ): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_IMPROVISED_CHARS) return false
        if ('{' in trimmed || '}' in trimmed) return false
        val placeIdRegex = Regex("""\b[a-z]+\.[a-z0-9_-]+\b""")
        for (match in placeIdRegex.findAll(trimmed)) {
            if (match.value !in packet.knownPlaceIds) return false
        }
        val promisedGold = Regex("""(\d+)\s*(?:moedas?\s+de\s+)?ouro""").find(packet.rewardSummary)
            ?.groupValues?.get(1)?.toIntOrNull()
        for (match in Regex("""(\d+)\s*(?:moedas?\s+de\s+)?ouro""").findAll(trimmed)) {
            if (match.groupValues[1].toIntOrNull() != promisedGold) return false
        }
        val promisedXp = Regex("""(\d+)\s+de\s+experiência""").find(packet.rewardSummary)
            ?.groupValues?.get(1)?.toIntOrNull()
        for (match in Regex("""(\d+)\s*(?:de\s+)?(?:experiência|XP|xp)""").findAll(trimmed)) {
            if (match.groupValues[1].toIntOrNull() != promisedXp) return false
        }
        return true
    }

    const val MAX_IMPROVISED_CHARS = 2000

    // --- internos -----------------------------------------------------------

    private fun requireStory(
        story: Story,
        state: StoryState,
    ) {
        require(state.storyId == story.id) {
            "estado é da história '${state.storyId}', não de '${story.id}'"
        }
    }

    private fun firstScene(story: Story): StoryScene {
        val chapterNumber = story.chapters.associate { it.id to it.number }
        return story.scenes.minWithOrNull(
            compareBy<StoryScene>({ chapterNumber[it.chapterId] ?: Int.MAX_VALUE }, { it.order }, { it.id }),
        ) ?: throw IllegalStateException("história '${story.id}' sem cenas")
    }

    private fun applyEndingIfAny(
        story: Story,
        state: StoryState,
        character: StoryCharacter,
    ): StoryState {
        if (state.endingId != null) return state
        val ending = story.endings.firstOrNull {
            it.sceneId == state.sceneId && conditionHolds(it.condition, state, character)
        } ?: return state
        return state.copy(endingId = ending.id)
    }

    private fun liveEventAllows(
        liveEvent: String,
        state: StoryState,
    ): Boolean = when {
        liveEvent.isBlank() -> true
        liveEvent.startsWith("!") -> liveEvent.drop(1).trim() !in state.liveEvents
        else -> liveEvent in state.liveEvents
    }

    private fun repeatabilityAllows(
        quest: WorldSideQuest,
        state: StoryState,
    ): Boolean {
        val done = state.sideQuestCompletions[quest.id] ?: 0
        return when {
            done == 0 -> true
            quest.repeatable == "sim" -> true
            // "nao" nunca repete; "cooldown:<dias>" sem o dia no estado não repete (conservador).
            else -> false
        }
    }

    /**
     * DSL de condições: `;` = E, prefixo `!` = negação, vazia = sempre verdadeira.
     * Termos: `raca=`, `classe=`, `profissao=`, `reino=`, `alinhamento=`, `nivel>=`/`nivel<=`
     * (também `>`, `<`, `=`), `flag:`, `item:`, `mapa:`, `reputacao:<faccao>>=`/`<=`,
     * `escolha:`, `secundaria:` (embutida ou do mundo), `evento:` (evento vivo ativo).
     * Termo desconhecido/malformado explode — erro de autoria tem que aparecer, não virar `false`.
     */
    internal fun conditionHolds(
        condition: String,
        state: StoryState,
        character: StoryCharacter,
    ): Boolean {
        if (condition.isBlank()) return true
        return condition.split(';').all { rawTerm ->
            val term = rawTerm.trim()
            if (term.isEmpty()) return@all true
            if (term.startsWith("!")) !termHolds(term.drop(1).trim(), state, character)
            else termHolds(term, state, character)
        }
    }

    private fun termHolds(
        term: String,
        state: StoryState,
        character: StoryCharacter,
    ): Boolean {
        fun bad(): Nothing = throw IllegalArgumentException("condição desconhecida ou malformada: '$term'")
        return when {
            term.startsWith("raca=") -> character.race == term.removePrefix("raca=")
            term.startsWith("classe=") -> character.clazz == term.removePrefix("classe=")
            term.startsWith("profissao=") -> character.profession == term.removePrefix("profissao=")
            term.startsWith("reino=") -> character.homeKingdom == term.removePrefix("reino=")
            term.startsWith("alinhamento=") -> character.alignment == term.removePrefix("alinhamento=")
            term.startsWith("nivel") -> compare(level(state), term.removePrefix("nivel")) ?: bad()
            term.startsWith("flag:") -> term.removePrefix("flag:") in state.flags
            term.startsWith("item:") -> term.removePrefix("item:") in state.items
            term.startsWith("mapa:") -> term.removePrefix("mapa:") in state.knownMaps
            term.startsWith("reputacao:") -> {
                val rest = term.removePrefix("reputacao:")
                val faction = rest.takeWhile { it != '>' && it != '<' && it != '=' }
                if (faction.isEmpty()) bad()
                compare(state.reputation[faction] ?: 0, rest.removePrefix(faction)) ?: bad()
            }
            term.startsWith("escolha:") -> term.removePrefix("escolha:") in state.choicesMade
            term.startsWith("secundaria:") -> {
                val id = term.removePrefix("secundaria:")
                id in state.sideQuestsDone || (state.sideQuestCompletions[id] ?: 0) > 0
            }
            term.startsWith("evento:") -> term.removePrefix("evento:") in state.liveEvents
            else -> bad()
        }
    }

    /** Compara [value] com um sufixo `>=n`/`<=n`/`>n`/`<n`/`=n`; null se malformado. */
    private fun compare(
        value: Int,
        suffix: String,
    ): Boolean? {
        val ops = listOf(">=", "<=", ">", "<", "=")
        val op = ops.firstOrNull { suffix.startsWith(it) } ?: return null
        val n = suffix.removePrefix(op).trim().toIntOrNull() ?: return null
        return when (op) {
            ">=" -> value >= n
            "<=" -> value <= n
            ">" -> value > n
            "<" -> value < n
            else -> value == n
        }
    }

    /**
     * DSL de efeitos: `;` separa. `xp=<n>`, `ouro=<n>`, `item=<id>`, `flag:<nome>`,
     * `reputacao:<faccao>:<+n|-n>`, `mapa=<place_id>`, `conhecimento=<chave>`.
     * XP respeita o teto do motor ([EngineConfig.maxQuestXp]: no máximo um nível por missão,
     * calculado no nível anterior à aplicação; vários `xp=` na mesma lista somam antes do teto).
     * [divisor] é o retorno decrescente de secundária repetível (1 = recompensa cheia).
     * Ouro nunca fica negativo. Efeito desconhecido/malformado explode.
     */
    internal fun applyEffects(
        effects: String,
        state: StoryState,
        divisor: Int = 1,
    ): StoryState {
        if (effects.isBlank()) return state
        var xpGain = 0
        var gold = state.gold
        var flags = state.flags
        var items = state.items
        var knownMaps = state.knownMaps
        var knowledge = state.knowledge
        var reputation = state.reputation
        for (rawEffect in effects.split(';')) {
            val effect = rawEffect.trim()
            if (effect.isEmpty()) continue
            fun bad(): Nothing = throw IllegalArgumentException("efeito desconhecido ou malformado: '$effect'")
            when {
                effect.startsWith("xp=") -> {
                    val n = effect.removePrefix("xp=").toIntOrNull() ?: bad()
                    if (n < 0) bad()
                    xpGain += n / divisor
                }
                effect.startsWith("ouro=") -> {
                    val n = effect.removePrefix("ouro=").toIntOrNull() ?: bad()
                    gold += n / divisor
                }
                effect.startsWith("item=") -> items = items + effect.removePrefix("item=").ifBlank { bad() }
                effect.startsWith("flag:") -> flags = flags + effect.removePrefix("flag:").ifBlank { bad() }
                effect.startsWith("mapa=") -> knownMaps = knownMaps + effect.removePrefix("mapa=").ifBlank { bad() }
                effect.startsWith("conhecimento=") ->
                    knowledge = knowledge + effect.removePrefix("conhecimento=").ifBlank { bad() }
                effect.startsWith("reputacao:") -> {
                    val parts = effect.removePrefix("reputacao:").split(':')
                    if (parts.size != 2 || parts[0].isBlank()) bad()
                    val delta = parts[1].toIntOrNull() ?: bad()
                    reputation = reputation + (parts[0] to (reputation[parts[0]] ?: 0) + delta / divisor)
                }
                else -> bad()
            }
        }
        val cappedXp = minOf(xpGain, ownPackageConfig.maxQuestXp(level(state)))
        return state.copy(
            xp = state.xp + cappedXp,
            gold = gold.coerceAtLeast(0),
            flags = flags,
            items = items,
            knownMaps = knownMaps,
            knowledge = knowledge,
            reputation = reputation,
        )
    }
}
