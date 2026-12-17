package dev.rpgsolo.engine

import kotlinx.serialization.Serializable

/** Pedidos de mudança (do app ou propostos pela IA). Nada vira estado sem passar por [decide]. */
sealed interface Command

data class CreateEntity(val entity: Entity) : Command

/** MI-22: dá um NPC como morto sem passar por dano (a morte aconteceu fora de cena, na simulação do mundo). */

/** MP-01: registra um marco; os participantes passam a saber (CONFIRMED). */
data class RecordMilestone(
    val id: String,
    val type: MilestoneType,
    val participantIds: List<String>,
    val what: String,
    val placeId: String? = null,
    val consequence: String = "",
    val certainty: Certainty = Certainty.CONFIRMED,
    val scope: MilestoneScope = MilestoneScope.PERSON,
) : Command

/** MP-01: [personId] ouve falar do marco ou o descobre; [certainty] é o que ele passa a acreditar. */
data class LearnMilestone(val milestoneId: String, val personId: String, val certainty: Certainty = Certainty.RUMOR) : Command

/** MP-01: corrige a certeza do fato em si (ex.: um rumor virou fato confirmado). */
data class ReviseMilestone(val milestoneId: String, val certainty: Certainty) : Command

/**
 * RV-01: o NPC elegível termina o combate vivo ([DefeatOutcome]). [DefeatOutcome.SPARED] só vale para NPC relevante
 * ([spareAllowed]). Sem rolagem de fuga: é escolha do jogador.
 */
data class EndNpcAlive(
    val entityId: String,
    val outcome: DefeatOutcome,
    val byId: String? = null,
    val attitude: DefeatAttitude = DefeatAttitude.RESPECT,
) : Command

data class MarkNpcDead(val entityId: String, val cause: String? = null) : Command

/** MI-27: dá o herói (PLAYER) como morto de causa natural (velhice na simulação do mundo), sem dano nem autor; o legado nasce no `apply` de [EntityDied]. */
data class MarkHeroDead(val entityId: String, val cause: String? = null) : Command

/** Dano: reduz o recurso (nunca abaixo de 0) e pode matar. */
data class Damage(
    val entityId: String,
    val resource: String,
    val amount: Int,
    /** MU-02.6: true = ignora o escudo (ataque que ignora defesa). */
    val bypassShield: Boolean = false,
    /** LG-01: quem causou o dano (null = ambiente ou origem desconhecida); vai para [EntityDied.killerId] se o dano matar. */
    val sourceId: String? = null,
) : Command

/** MU-02.6: soma [amount] (> 0) ao escudo de uma entidade viva. */
data class GrantShield(val entityId: String, val amount: Int) : Command

/** Cura: aumenta o recurso (nunca acima do máximo). Não ressuscita. */
data class Heal(val entityId: String, val resource: String, val amount: Int) : Command

/** Gasto de recurso (mana, munição...). Falha se não houver o suficiente. */
data class SpendResource(val entityId: String, val resource: String, val cost: Int) : Command

/** Gasta um uso de um traço com usos limitados; [limit] é o máximo declarado por quem chama (pacote, em etapa futura). */
data class SpendTraitUse(val entityId: String, val traitId: String, val limit: Int) : Command

/** Devolve os usos de [traitIds] (vazio = todos os traços da entidade). */

/** N-18: avança [days] dias da campanha (descanso completo = 1; o mestre pode avançar mais, ex.: viagem longa). */
data class AdvanceDays(val days: Int = 1) : Command

/** N-18: pergaminho de elemento na peça equipada de [slot] (só `mao` ou `peito`), por [days] dias; um por peça. */
data class ApplyScrollEnchant(
    val ownerId: String,
    val slot: String,
    val itemId: String,
    val element: ElementPath,
    val days: Int = 1,
) : Command

/**
 * N-36: marca de Tatuador em [ownerId] no status [scope], com o [grade] de quem tatua. Sem [coverIndex] ocupa uma vaga livre
 * (limite = 1 por grau do Tatuador do herói); com [coverIndex] cobre aquela marca, que precisa ser de grau menor.
 * O pagamento (100 prata × grau) é feito por quem chama.
 */
data class SocketGem(val ownerId: String, val slot: String, val gem: Gem, val maxSockets: Int) : Command

data class RemoveGem(val ownerId: String, val slot: String, val index: Int) : Command

data class ApplyTattoo(val ownerId: String, val scope: String, val grade: Int, val coverIndex: Int? = null) : Command

data class ResetTraitUses(val entityId: String, val traitIds: List<String> = emptyList()) : Command

data class AddItem(val ownerId: String, val itemId: String, val qty: Int = 1) : Command

data class ConsumeItem(val ownerId: String, val itemId: String, val qty: Int = 1) : Command

data class EquipItem(
    val ownerId: String,
    val itemId: String,
    val slot: String,
    /** N-11: variação do máximo de recursos (ex.: peito com `max_pv`); aplicada junto da troca. */
    val maxDelta: Map<String, Int> = emptyMap(),
    /** N-12: nível mínimo do portador para equipar. */
    val minLevel: Int = 1,
) : Command

data class UnequipItem(
    val ownerId: String,
    val slot: String,
    val maxDelta: Map<String, Int> = emptyMap(),
) : Command

data class GainXp(val entityId: String, val amount: Int) : Command

/** Gasta pontos de evolução em aumentos de atributo/perícia autorizados pelo pacote. */
data class AllocateAdvancement(
    val entityId: String,
    val statIncreases: Map<String, Int> = emptyMap(),
    val skillIncreases: Map<String, Int> = emptyMap(),
) : Command

/** MU-05.2: gasta pontos de status (1 ponto = +1), sem teto, em atributos que a entidade já tem. */
data class AllocateStatPoints(val entityId: String, val increases: Map<String, Int>) : Command

/** MU-06.2: libera o nível 2 de uma perícia que a entidade já tem; limitado pelos níveis-chave alcançados. */
data class MasterSkill(val entityId: String, val skillId: String) : Command

/** MU-07.3: aprende uma magia, ocupando um slot livre (quem chama garante a origem: missão ou compra). */
data class LearnSpell(val entityId: String, val spellId: String) : Command

/** MU-06.3: aprende uma habilidade gastando [cost] pontos de habilidade. */
data class LearnAbility(val entityId: String, val abilityId: String, val cost: Int) : Command

/** Distribui uma única vez 12 pontos iniciais entre aumentos de atributo e pontos de habilidade. */
data class AllocateInitialBuild(
    val entityId: String,
    val statIncreases: Map<String, Int>,
    val skillPoints: Int,
) : Command

/**
 * Prova de perícia: única forma de a perícia ganhar ponto. Vale só nos níveis múltiplos de [EngineConfig.skillTrialEvery];
 * mobs e quests comuns não dão ponto de perícia.
 */
data class AdvanceSkillByTrial(val entityId: String, val skillId: String, val trialLevel: Int) : Command

/** Árvore de status: distribui uma única vez os pontos iniciais de status entre os atributos. Independente das habilidades. */
data class AllocateInitialStats(
    val entityId: String,
    val statIncreases: Map<String, Int>,
) : Command

/** Árvore de habilidades: concede uma única vez os pontos iniciais de habilidade. Independente do status. */
data class GrantInitialAbilityPoints(val entityId: String) : Command

/** Evolui uma habilidade da árvore; o catálogo valida origem, afinidade e pré-requisitos antes da chamada. */
data class ProgressSkillTree(
    val entityId: String,
    val skillId: String,
    val pointCost: Int,
    val freeBase: Boolean = false,
) : Command

/** Aplica efeitos de uma habilidade desbloqueada a outro alvo, validando ambos no motor. */
data class ApplyTargetSkillEffects(
    val actorId: String,
    val targetId: String,
    val skillId: String,
    val effects: List<ActiveEffect>,
) : Command

/**
 * N-29 (Inspirar): aplica os mesmos [effects] a todos os aliados em combate de [actorId] (ver [allyIdsInCombat]).
 * Só no turno de quem usa; recusa se não houver nenhum aliado elegível. Efeitos positivos e temporários apenas.
 */
data class ApplyAllySkillEffects(
    val actorId: String,
    val skillId: String,
    val effects: List<ActiveEffect>,
) : Command

/** Reseta investimentos da árvore sem criar pontos extras. */
data class ResetSkillTreeProgress(val entityId: String) : Command

/** MU-06.3: ativa uma habilidade aprendida; [effects] já trazem a duração (fixa ou sorteada). */
data class ActivateAbility(
    val entityId: String,
    val abilityId: String,
    val declaredTrigger: AbilityTrigger,
    val trigger: AbilityTrigger,
    val effects: List<ActiveEffect>,
) : Command

/** MU-06.3: fim de rodada; desconta 1 de cada efeito temporário e remove os expirados. */
object EndEffectsRound : Command

/** Define as árvores escolhidas na ficha para que as regras sejam canônicas na campanha. */
data class SetSkillTreeLoadout(
    val entityId: String,
    val treeIds: Set<String>,
    val classOrder: List<String>,
    val elementalAffinity: String,
) : Command

/** Resgata um pergaminho de uma missão concluída; a camada de aplicação valida o estado da missão. */
data class ClaimQuestScroll(
    val entityId: String,
    val questId: String,
    val skillId: String,
    val scrollId: String,
) : Command

/** Aplica uma maldição validada pelo catálogo; resistência deve ser resolvida antes quando exigida. */
data class ApplyCurse(
    val targetId: String,
    val curseId: String,
    val sourceId: String,
    val durationRounds: Int? = null,
    val requiresResistance: Boolean = false,
    val resistanceSucceeded: Boolean? = null,
) : Command

/** Remove uma maldição aplicada, por efeito, ritual, item ou condição narrativa válida. */
data class RemoveCurse(val targetId: String, val curseId: String, val reason: String) : Command
/** Ressurreição exige justificativa explícita. */

/** M-04: registra uma falha de sobrevivência do caído; ao atingir [limit] falhas, a entidade morre. */
data class FailSurvival(val entityId: String, val limit: Int) : Command

data class Revive(val entityId: String, val reason: String) : Command

/**
 * M-04: com o herói morto e sem outro PLAYER vivo, o jogador assume um NPC vivo. A troca vale só fora de combate.
 * Quem chama garante a ordem do legado (item de renascimento antes; oferta ao jogador).
 */
data class AssumeNpc(val npcId: String) : Command

/** M-04: o herói morto consome um item de renascimento do pacote e volta com PV parcial ([EngineConfig.rebirthPercent]). */
data class UseRebirthItem(val entityId: String) : Command

/** M-04: fim da campanha (game over): só sem herói vivo, sem item de renascimento e sem NPC vivo para assumir. */
data class EndCampaign(val reason: String) : Command

data class RecordFact(val key: String, val value: String) : Command

/** I-02.1: guarda uma nota curta sobre um NPC ou lugar existente. */
data class NoteMemory(val subjectId: String, val text: String) : Command

/** Jogador descobriu algo. [believed] = informação falsa/incerta, guardada como "acreditada". */
data class LearnKnowledge(val key: String, val text: String, val source: String, val believed: Boolean = false) : Command

data class MakePromise(val id: String, val npcId: String, val text: String) : Command

data class KeepPromise(val id: String) : Command

/** 8.2.2: muda a relação de [fromId] com [toId] (quanto o primeiro gosta/confia no segundo), de -100 a 100. */
data class ChangeRelation(val fromId: String, val toId: String, val delta: Int, val reason: String) : Command

/** 8.2.3: relógio de agenda (ameaça ou plano de NPC) com [segments] casas. */
data class CreateClock(
    val id: String,
    val name: String,
    val segments: Int,
    val publicClue: String = "",
    val restTick: Int = 0,
    val moveTick: Int = 0,
    val chapterTick: Int = 0,
    val midClue: String = "",
    val consequence: String = "",
    val combatTick: Int = 0,
    val questTick: Int = 0,
) : Command

data class AdvanceClock(val id: String, val by: Int = 1) : Command

data class AddCondition(
    val entityId: String,
    val condition: String,
    val durationRounds: Int? = null,
    val damagePerRound: Int = 0,
    val damageResource: String = "hp",
    val damagePercent: Int = 0,
) : Command

data class RemoveCondition(val entityId: String, val condition: String) : Command

/** Cria/atualiza o dossiê privado de um NPC; a ficha mecânica é validada pelo pacote antes do comando. */
data class SetNpcDossier(val dossier: NpcDossier) : Command

/** PF-07.3.2: registra uma interação confirmada; a chave impede duplicar o efeito relacional. */
data class RecordNpcSocialInteraction(val record: NpcSocialInteractionRecord) : Command

data class RegisterTradeMarket(val market: TradeMarket) : Command

data class RegisterNpcVendor(val vendor: NpcVendor) : Command

data class RegisterTradeOffer(val offer: TradeOffer) : Command

/** PF-07.2.1: decremento otimista de estoque, protegido pelo valor esperado para evitar compra concorrente obsoleta. */
data class DecreaseTradeOfferStock(val offerId: String, val expectedStock: Int, val quantity: Int) : Command

data class RegisterTradeService(val service: TradeService) : Command

/** Adaptação proposta: efeitos ficam inertes até ApproveRuleAddition. */
data class ProposeRuleAddition(val rule: RegraAdicional) : Command

data class ApproveRuleAddition(val id: String) : Command

data class RejectRuleAddition(val id: String) : Command

data class SetAmbientacao(val ambientacao: Ambientacao) : Command

data class SetCampaignStyle(val style: CampaignStyle) : Command

/** DC-05.2: define o modo do documento-fonte; recusa repetir o modo atual. */
data class SetSourceMode(val mode: SourceMode) : Command

data class AddPlace(val place: Place) : Command

data class ConnectPlaces(val fromId: String, val toId: String) : Command

data class DiscoverPlace(val id: String) : Command

/**
 * LG-04: passa todos os itens do inventário de um corpo (entidade morta) para [toId]. Fora de combate é só pegar;
 * em combate o app exige antes um teste de destreza (e o turno é gasto).
 */
data class TransferBodyItems(val bodyId: String, val toId: String) : Command

/** Só o jogador pode mover-se; a IA não move a miniatura automaticamente. */
data class MoveToPlace(val id: String) : Command

/** [order] = ordem de iniciativa já decidida (ver GameEngine.rollInitiative). */
data class StartCombat(val order: List<String>) : Command

data class Defend(val entityId: String) : Command

object NextTurn : Command

object EndCombat : Command

/** Pré-requisitos tipados para evolução de uma perícia; independem do formato textual do pacote. */
@Serializable
data class AdvancementRequirement(
    val minStats: Map<String, Int> = emptyMap(),
    val requiredTraits: Set<String> = emptySet(),
    val excludedTraits: Set<String> = emptySet(),
)

/** Configurações vindas do pacote de regras. */
@Serializable
data class EngineConfig(
    /** Recurso que, ao chegar a 0, mata (ex.: "pv"). null = o sistema não mata automaticamente. */
    val deathResource: String? = "hp",
    /** M-04: o que acontece quando [deathResource] chega a 0. */
    val deathMode: DeathMode = DeathMode.PERMADEATH,
    /** M-04: ids de itens de renascimento/pergaminho de salvaguarda; vale o primeiro que o herói morto tiver. Vazio = sem. */
    val rebirthItems: Set<String> = emptySet(),
    /** M-04: percentual do recurso de morte máximo com que o herói volta ao renascer (1–100). */
    val rebirthPercent: Int = 50,
    /** XP total necessário para o nível 2, 3, 4... (crescente). Vazio = o sistema não sobe de nível por XP. */
    val levelThresholds: List<Int> = emptyList(),
    /** N-04: custo de cada nível além da tabela = fator × nível (5 → subir para o nível N custa 5 × N). 0 = a tabela é o teto. */
    val levelCostFactor: Int = 0,
    /** N-04: XP por inimigo derrotado, em % do custo do próximo nível do jogador (modulado pela diferença de nível). 0 = desligado. */
    val victoryXpPercent: Int = 0,
    /** RV-01: resultado mínimo no d6 para um NPC elegível fugir ao zerar o recurso de morte (5 = 1/3); 7 desliga a fuga. */
    val fleeThreshold: Int = DEFAULT_FLEE_THRESHOLD,
    /** Bônus de defesa da ação Defend; 0 desativa a ação. */
    val defendBonus: Int = 0,
    /** Pontos concedidos por cada nível novo, conforme declarado pelo pacote. */
    val advancementPointsPerLevel: Int = 0,
    /** MU-05.2: pontos de status concedidos por nível novo (reserva própria). */
    val statPointsPerLevel: Int = 0,
    /** MU-05.2: pontos de habilidade concedidos por nível novo (reserva própria). */
    val abilityPointsPerLevel: Int = 0,
    /** N-02: distribuição inicial única: exatamente este total de pontos de status entre os atributos... */
    val initialStatPoints: Int = 10,
    /** ...e este total de pontos de habilidade/profissão (concedidos de uma vez). */
    val initialAbilityPoints: Int = 2,
    /** MU-06.2: níveis-chave; cada um permite liberar o nível 2 de uma perícia (por missão). */
    val masteryLevels: List<Int> = emptyList(),
    /** Perícias ganham ponto só ao passar a prova (quest) dos níveis múltiplos deste valor (ex.: 5). 0 = desligado. */
    val skillTrialEvery: Int = 0,
    /** MU-07.2: níveis-chave que concedem 1 slot de magia cada (`niveis_slot_magia`). Vazio = sem magia. */
    val spellSlotLevels: List<Int> = emptyList(),
    /** Quantidade de cada recurso restaurada por nível novo, limitada ao máximo atual. */
    val levelResourceRewards: Map<String, Int> = emptyMap(),
    /** Tetos de atributos e perícias do pacote, usados ao gastar pontos de evolução. */
    val statCaps: Map<String, Int> = emptyMap(),
    val statDefaults: Map<String, Int> = emptyMap(),
    val skillCaps: Map<String, Int> = emptyMap(),
    val skillRequirements: Map<String, AdvancementRequirement> = emptyMap(),
    /** Catálogo de comércio copiado do pacote de regras; vazio em campanhas antigas ou sem pacote. */
    val tradeItemIds: Set<String> = emptySet(),
    val tradeRecipeIds: Set<String> = emptySet(),
    /** PF-07.2.2: apenas receitas de reparo podem ser contratadas como serviço NPC. */
    val tradeRepairRecipeIds: Set<String> = emptySet(),
    val tradeItemActions: Map<String, Set<String>> = emptyMap(),
) {
    /** MU-07.2: total de slots de magia no [level] (um por nível-chave alcançado). */
    fun spellSlotsFor(level: Int): Int = spellSlotLevels.count { it <= level }

    init {
        require(rebirthPercent in 1..100) { "rebirthPercent deve ficar entre 1 e 100" }
        require(defendBonus in 0..10) { "defendBonus deve ficar entre 0 e 10" }
        require(advancementPointsPerLevel in 0..100) { "advancementPointsPerLevel deve ficar entre 0 e 100" }
        require(masteryLevels.all { it > 0 } && masteryLevels.zipWithNext().all { (a, b) -> a < b }) {
            "masteryLevels deve ser positivo e estritamente crescente"
        }
        require(spellSlotLevels.all { it > 0 } && spellSlotLevels.zipWithNext().all { (a, b) -> a < b }) {
            "spellSlotLevels deve ser positivo e estritamente crescente"
        }
        require(initialStatPoints in 0..1000 && initialAbilityPoints in 0..1000) {
            "initialStatPoints e initialAbilityPoints devem ficar entre 0 e 1000"
        }
        require(statPointsPerLevel in 0..100 && abilityPointsPerLevel in 0..100) {
            "statPointsPerLevel e abilityPointsPerLevel devem ficar entre 0 e 100"
        }
        require(levelResourceRewards.values.all { it > 0 } && levelResourceRewards.keys.all { it.isNotBlank() }) {
            "recompensas de recurso por nível devem usar ids não vazios e quantidades positivas"
        }
        require(statCaps.values.all { it >= 0 } && skillCaps.values.all { it in 0..100 }) {
            "limites de evolução inválidos"
        }
        require(
            statDefaults.keys.all { it in statCaps } &&
                statDefaults.all { (id, value) -> value <= (statCaps[id] ?: Int.MIN_VALUE) },
        ) {
            "valores padrão de atributos inválidos para evolução"
        }
        require(skillRequirements.keys.all { it in skillCaps }) {
            "pré-requisitos de evolução inválidos"
        }
        require(
            skillRequirements.values.all { requirement ->
                requirement.minStats.keys.all { it in statCaps }
            },
        ) {
            "pré-requisitos de evolução referenciam atributo inexistente"
        }
        require(levelThresholds.zipWithNext().all { (a, b) -> a < b } && levelThresholds.all { it > 0 }) {
            "levelThresholds deve ser positivo e estritamente crescente"
        }
    }

    /** Nível correspondente a um total de XP. */
    fun levelFor(xp: Int): Int {
        var level = 1 + levelThresholds.count { xp >= it }
        if (levelCostFactor > 0 && levelThresholds.isNotEmpty() && level == levelThresholds.size + 1) {
            var total = levelThresholds.last().toLong()
            while (true) {
                total += levelCostFactor.toLong() * (level + 1)
                if (xp < total) break
                level++
            }
        }
        return level
    }

    /** N-04: XP necessário para sair do nível [level] para o seguinte (0 se não houver). */
    fun levelCost(level: Int): Int {
        if (levelThresholds.isEmpty()) return 0
        val i = level - 1
        return when {
            i < 0 -> 0
            i < levelThresholds.size -> levelThresholds[i] - if (i == 0) 0 else levelThresholds[i - 1]
            levelCostFactor > 0 -> levelCostFactor * (level + 1)
            else -> levelThresholds.last() - if (levelThresholds.size == 1) 0 else levelThresholds[levelThresholds.size - 2]
        }
    }

    /**
     * N-04: XP de um inimigo derrotado. Base = [victoryXpPercent] % do custo do próximo nível do jogador; inimigo mais forte paga mais
     * (+20% por nível, até 200%), mais fraco paga menos (−20% por nível, 0 a partir de 5 níveis abaixo). Mínimo 1 quando paga algo.
     */
    fun battleXp(
        playerLevel: Int,
        enemyLevel: Int,
    ): Int {
        if (victoryXpPercent <= 0) return 0
        val diff = enemyLevel - playerLevel
        val factor = if (diff <= -5) 0 else (100 + 20 * diff).coerceAtMost(200)
        if (factor == 0) return 0
        return maxOf(1, (levelCost(playerLevel).toLong() * victoryXpPercent * factor / 10000).toInt())
    }

    /**
     * MU-05.1: teto de XP por missão no nível [level] = XP necessário para subir um nível (no máximo um nível
     * por missão). Acima do último limiar vale fator × (nível + 1) (N-04) ou, sem fator, a última faixa. Sem limiares não há teto (XP não gera nível).
     */
    fun maxQuestXp(level: Int): Int {
        if (levelThresholds.isEmpty()) return Int.MAX_VALUE
        return levelCost(level.coerceAtLeast(1))
    }

    /**
     * Evento ao zerar o recurso de morte de [ent] por [amount] de dano (M-04).
     * PERMADEATH e NPCs: morte. DOWNED em PLAYER: cai; já caído e com dano > 0: morre; já caído com dano 0: nada.
     */
    internal fun zeroEvent(
        ent: Entity,
        amount: Int,
        killerId: String? = null,
        cause: String? = null,
    ): Event? =
        when {
            deathMode != DeathMode.DOWNED || ent.kind != EntityKind.PLAYER -> EntityDied(ent.id, killerId, cause)
            !ent.downed -> EntityDowned(ent.id)
            amount > 0 -> EntityDied(ent.id, killerId, cause)
            else -> null
        }
}

sealed interface Decision {
    data class Ok(val events: List<Event>) : Decision

    data class No(val reason: String) : Decision
}

internal fun combatEndEvents(state: GameState): List<Event> {
    val clockAdvances =
        state.clocks.values
            .filter { !it.full && it.combatTick > 0 }
            .map { clock ->
                val filled = minOf(clock.segments, clock.filled + clock.combatTick)
                ClockAdvanced(clock.id, filled, filled - clock.filled)
            }
    return listOf(CombatEnded) + clockAdvances
}

/** RV-01: [CombatEnded] (e relógios de combate) se, depois de [defeated], restar só um lado vivo na ordem. */
internal fun combatEndAfter(
    state: GameState,
    defeated: NpcDefeated,
): List<Event> {
    val after = state.apply(defeated)
    val order = after.combat?.order ?: return emptyList()
    val aliveKinds = order.mapNotNull { after.entities[it]?.takeIf(Entity::alive)?.kind }.distinct()
    val combatKinds = state.combat!!.order.mapNotNull { state.entities[it]?.kind }.distinct()
    return if (combatKinds.size >= 2 && aliveKinds.size < 2) combatEndEvents(state) else emptyList()
}

private fun no(reason: String) = Decision.No(reason)

/** Primeiro item de renascimento (ordem alfabética) no inventário de [ownerId], ou null. */
internal fun rebirthItemOf(
    state: GameState,
    config: EngineConfig,
    ownerId: String,
): String? = state.inventory[ownerId].orEmpty().filter { (id, qty) -> qty > 0 && id in config.rebirthItems }.keys.minOrNull()

/** Pistas públicas descrevem sinais no mundo; não podem vazar a mecânica do relógio. */
private fun invalidPublicClue(
    clue: String,
    clockId: String,
    clockName: String,
): String? {
    val text = clue.trim()
    if (text.isEmpty()) return null
    if (text.any(Char::isDigit)) return "pista pública não pode revelar contagens ou números"
    val folded = text.lowercase()
    val forbidden =
        listOf(clockId, clockName, "relógio", "casas", "segmentos")
            .filter { it.length >= 3 }
            .firstOrNull { it.lowercase() in folded }
    return forbidden?.let { "pista pública não pode revelar metadado interno: $it" }
}

fun decide(
    state: GameState,
    config: EngineConfig,
    cmd: Command,
): Decision {
    fun entity(id: String) = state.entities[id]
    if (state.endedReason != null) return no("a campanha terminou")
    when (cmd) {
        is CreateEntity ->
            return if (state.entities.containsKey(cmd.entity.id)) {
                no("entidade já existe: ${cmd.entity.id}")
            } else {
                Decision.Ok(listOf(EntityCreated(cmd.entity)))
            }

        is MarkNpcDead -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (ent.kind != EntityKind.NPC) return no("${ent.name} não é NPC")
            if (!ent.alive) return no("${ent.name} já está morto")
            return Decision.Ok(listOf(EntityDied(ent.id, null, cmd.cause)))
        }

        is RecordMilestone -> {
            if (state.milestones.containsKey(cmd.id)) return no("marco já existe: ${cmd.id}")
            if (state.milestones.size >= MILESTONES_MAX) return no("limite de $MILESTONES_MAX marcos atingido")
            if (cmd.id.isBlank()) return no("marco sem id")
            if (cmd.what.isBlank() || cmd.what.length > MILESTONE_TEXT_MAX) {
                return no(
                    "descrição do marco deve ter 1 a $MILESTONE_TEXT_MAX caracteres",
                )
            }
            if (cmd.consequence.length > MILESTONE_TEXT_MAX) return no("consequência do marco passa de $MILESTONE_TEXT_MAX caracteres")
            if (cmd.participantIds.isEmpty()) return no("o marco precisa de ao menos um participante")
            cmd.participantIds.firstOrNull { entity(it) == null }?.let { return no("participante inexistente: $it") }
            if (cmd.placeId != null && !state.places.containsKey(cmd.placeId)) return no("lugar inexistente: ${cmd.placeId}")
            val m =
                Milestone(
                    cmd.id.trim(),
                    cmd.type,
                    cmd.participantIds.distinct(),
                    cmd.what.trim(),
                    cmd.placeId,
                    state.day,
                    cmd.consequence.trim(),
                    cmd.certainty,
                    cmd.scope,
                    cmd.participantIds.distinct().associateWith { Certainty.CONFIRMED },
                )
            return Decision.Ok(listOf(MilestoneRecorded(m)))
        }

        is IssueWanted -> {
            if (cmd.id.isBlank() || state.wanted.containsKey(cmd.id)) return no("procurado sem id ou já existente: ${cmd.id}")
            if (state.wanted.size >= Wanted.WANTED_MAX) return no("limite de ${Wanted.WANTED_MAX} procurados atingido")
            if (entity(cmd.targetId) == null) return no("alvo inexistente: ${cmd.targetId}")
            if (cmd.issuerName.isBlank() || cmd.issuerName.length > Wanted.TEXT_MAX) {
                return no(
                    "emissor deve ter 1 a ${Wanted.TEXT_MAX} caracteres",
                )
            }
            if (cmd.bounty <= 0) return no("a recompensa deve ser positiva")
            if (cmd.originPlaceId !in state.places) return no("lugar de origem inexistente: ${cmd.originPlaceId}")
            if (cmd.witnessIds.isEmpty()) return no("o procurado nasce de uma testemunha")
            cmd.witnessIds.firstOrNull { entity(it) == null }?.let { return no("testemunha inexistente: $it") }
            val r =
                IssuerResources(
                    cmd.resources.gold.coerceAtLeast(0),
                    cmd.resources.men.coerceAtLeast(0),
                    cmd.resources.influence.coerceAtLeast(0),
                )
            return Decision.Ok(
                listOf(
                    WantedIssued(
                        WantedRecord(
                            cmd.id.trim(),
                            cmd.targetId,
                            cmd.issuerName.trim(),
                            cmd.issuerLevel,
                            cmd.bounty,
                            r,
                            cmd.originPlaceId,
                            cmd.witnessIds.distinct(),
                            ReachRung.RUMOR,
                            state.day,
                            state.day,
                            cmd.deadlineDay,
                        ),
                    ),
                ),
            )
        }

        is EscalateWanted -> {
            val r = state.wanted[cmd.id] ?: return no("procurado inexistente: ${cmd.id}")
            Wanted.cannotEscalate(r, cmd.groupLevel, state.day)?.let { return no(it) }
            val next = ReachRung.values().first { it.level == r.rung.level + 1 }
            val res = r.resources
            return Decision.Ok(
                listOf(
                    WantedUpdated(
                        r.copy(
                            rung = next,
                            resources =
                                IssuerResources(
                                    res.gold - next.costGold,
                                    res.men - next.costMen,
                                    res.influence - next.costInfluence,
                                ),
                        ),
                    ),
                ),
            )
        }

        is RenewWanted -> {
            val r = state.wanted[cmd.id] ?: return no("procurado inexistente: ${cmd.id}")
            if (r.status == WantedStatus.PAID || r.status == WantedStatus.PROVEN_FALSE) return no("procurado encerrado")
            val m = state.milestones[cmd.milestoneId] ?: return no("marco inexistente: ${cmd.milestoneId}")
            if (cmd.milestoneId in r.usedMilestones) return no("este marco já renovou o procurado")
            if (r.targetId !in m.participantIds) return no("o marco não envolve o alvo do procurado")
            return Decision.Ok(
                listOf(
                    WantedUpdated(
                        r.copy(
                            lastRenewedDay = state.day,
                            status = WantedStatus.ACTIVE,
                            usedMilestones = r.usedMilestones + cmd.milestoneId,
                        ),
                    ),
                ),
            )
        }

        is RespondWanted -> {
            val r = state.wanted[cmd.id] ?: return no("procurado inexistente: ${cmd.id}")
            if (!Wanted.isLive(r, state.day)) return no("o procurado não está ativo")
            val bounty = Wanted.effectiveBounty(r, state.day)
            val lower = { by: Int -> ReachRung.values().first { it.level == (r.rung.level - by).coerceAtLeast(1) } }
            val next =
                when (cmd.response) {
                    WantedResponse.PAY -> {
                        if (cmd.amount < bounty) return no("pagar exige ao menos $bounty")
                        r.copy(status = WantedStatus.PAID)
                    }
                    WantedResponse.BRIBE -> {
                        if (cmd.amount < bounty / 2) return no("subornar exige ao menos ${bounty / 2}")
                        r.copy(rung = lower(1))
                    }
                    WantedResponse.DISGUISE -> r.copy(status = WantedStatus.HIDDEN)
                    // Matar o mensageiro corta a testemunha e o alcance, mas a recompensa sobe 25%: o gesto vira notícia.
                    WantedResponse.KILL_MESSENGER -> r.copy(witnessIds = emptyList(), rung = lower(1), bounty = r.bounty + r.bounty / 4)
                    WantedResponse.PROVE_FALSE ->
                        if (r.rung.level <= 4) {
                            r.copy(
                                status = WantedStatus.PROVEN_FALSE,
                            )
                        } else {
                            r.copy(rung = lower(2))
                        }
                    WantedResponse.RECRUIT -> r.copy(rung = lower(1))
                }
            return Decision.Ok(listOf(WantedUpdated(next)))
        }

        is RegisterRelic -> {
            if (cmd.id.isBlank() || state.relics.containsKey(cmd.id)) return no("relíquia sem id ou já existente: ${cmd.id}")
            if (state.relics.size >= Wanted.RELICS_MAX) return no("limite de ${Wanted.RELICS_MAX} relíquias atingido")
            if (cmd.name.isBlank() || cmd.name.length > Wanted.TEXT_MAX || cmd.ownerName.isBlank()) return no("relíquia exige nome e dono")
            return Decision.Ok(
                listOf(
                    RelicSet(
                        Relic(
                            cmd.id.trim(),
                            cmd.name.trim(),
                            cmd.trait.trim(),
                            listOf(RelicOwner(cmd.ownerName.trim(), state.day, cmd.how.trim())),
                        ),
                    ),
                ),
            )
        }

        is TransferRelic -> {
            val rel = state.relics[cmd.id] ?: return no("relíquia inexistente: ${cmd.id}")
            if (cmd.newOwnerName.isBlank() || cmd.newOwnerName == rel.currentOwner) return no("novo dono inválido")
            return Decision.Ok(
                listOf(RelicSet(rel.copy(owners = rel.owners + RelicOwner(cmd.newOwnerName.trim(), state.day, cmd.how.trim())))),
            )
        }

        is StartRumor -> {
            if (cmd.id.isBlank() || state.rumors.containsKey(cmd.id)) return no("rumor sem id ou já existente: ${cmd.id}")
            if (state.rumors.size >= RUMORS_MAX) return no("limite de $RUMORS_MAX rumores atingido")
            if (cmd.text.isBlank() || cmd.text.length > RUMOR_TEXT_MAX) return no("texto do rumor deve ter 1 a $RUMOR_TEXT_MAX caracteres")
            if (cmd.originPlaceId !in state.places) return no("lugar de origem inexistente: ${cmd.originPlaceId}")
            val truth = cmd.truth ?: Fame.drawTruth("${cmd.id}|${state.day}")
            val rumor =
                Rumor(
                    cmd.id.trim(),
                    cmd.text.trim(),
                    cmd.originPlaceId,
                    state.day,
                    truth,
                    cmd.channel,
                    mapOf(cmd.originPlaceId to cmd.channel.startStrength),
                )
            return Decision.Ok(listOf(RumorStarted(rumor)))
        }

        is SpreadRumors -> {
            if (cmd.days !in 1..FAME_JUMP_DAYS_MAX) return no("dias de propagação devem ficar entre 1 e $FAME_JUMP_DAYS_MAX")
            return Decision.Ok(listOf(RumorsSpread(cmd.days)))
        }

        is ChangeFame -> {
            if (cmd.key.isBlank() || cmd.key.length > 80) return no("fama exige uma chave de lugar ou facção")
            if (cmd.key !in state.fame && state.fame.size >= FAME_KEYS_MAX) return no("limite de $FAME_KEYS_MAX registros de fama atingido")
            val old = state.fame[cmd.key] ?: RegionFame()
            val next =
                RegionFame((old.reach + cmd.reachDelta).coerceIn(0, 100), (old.disposition + cmd.dispositionDelta).coerceIn(-100, 100))
            return Decision.Ok(listOf(FameChanged(cmd.key.trim(), next)))
        }

        is InheritChronicle -> {
            if (state.places.isNotEmpty() || state.currentPlaceId != null) {
                return no(
                    "o mundo anterior só pode ser herdado numa campanha sem mapa",
                )
            }
            if (cmd.chronicle.places.isEmpty()) return no("o mundo anterior não tem lugares")
            if (cmd.jumpDays !in 0..FAME_JUMP_DAYS_MAX) return no("salto de tempo deve ficar entre 0 e $FAME_JUMP_DAYS_MAX dias")
            return Decision.Ok(listOf(ChronicleInherited(cmd.chronicle, cmd.jumpDays)))
        }

        is LearnMilestone -> {
            val m = state.milestones[cmd.milestoneId] ?: return no("marco inexistente: ${cmd.milestoneId}")
            if (entity(cmd.personId) == null) return no("pessoa inexistente: ${cmd.personId}")
            val cap = if (m.certainty == Certainty.CONFIRMED) cmd.certainty else maxOf(cmd.certainty, m.certainty)
            return Decision.Ok(listOf(MilestoneLearned(m.id, cmd.personId, cap)))
        }

        is ReviseMilestone -> {
            if (!state.milestones.containsKey(cmd.milestoneId)) return no("marco inexistente: ${cmd.milestoneId}")
            return Decision.Ok(listOf(MilestoneRevised(cmd.milestoneId, cmd.certainty)))
        }

        is EndNpcAlive -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!state.defeatEligible(
                    ent.id,
                )
            ) {
                return no("${ent.name} não pode terminar o combate vivo (precisa ser NPC com dossiê, não capanga nem companheiro)")
            }
            if (cmd.outcome == DefeatOutcome.SPARED && !state.spareAllowed(ent.id)) {
                return no(
                    "só NPC relevante (elite ou chefe) pode ser poupado",
                )
            }
            if (cmd.byId != null && entity(cmd.byId) == null) return no("autor inexistente: ${cmd.byId}")
            val resource = config.deathResource?.takeIf { ent.resources.containsKey(it) }
            val defeated = NpcDefeated(ent.id, cmd.outcome, cmd.byId, cmd.attitude, null, resource)
            val events = mutableListOf<Event>(defeated)
            if (state.combat != null && ent.id in state.combat.order) events += combatEndAfter(state, defeated)
            return Decision.Ok(events)
        }

        is MarkHeroDead -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (ent.kind != EntityKind.PLAYER) return no("${ent.name} não é o herói")
            if (!ent.alive) return no("${ent.name} já está morto")
            return Decision.Ok(listOf(EntityDied(ent.id, null, cmd.cause)))
        }

        is Damage -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} já está morto")
            val res = ent.resources[cmd.resource] ?: return no("recurso inexistente: ${cmd.resource}")
            if (cmd.amount < 0) return no("dano negativo")
            val absorbed = if (cmd.bypassShield) 0 else minOf(ent.shield, cmd.amount)
            val rest = cmd.amount - absorbed
            val newValue = maxOf(0, res.current - rest)
            val events = mutableListOf<Event>()
            if (absorbed > 0) events += ShieldChanged(ent.id, ent.shield - absorbed)
            if (absorbed == 0 || rest > 0) {
                events += ResourceChanged(ent.id, cmd.resource, newValue, newValue - res.current)
                if (newValue == 0 && config.deathResource == cmd.resource) {
                    config.zeroEvent(
                        ent,
                        cmd.amount,
                        cmd.sourceId,
                    )?.let { events += it }
                }
            }
            if (events.any { it is EntityDied } && state.combat != null) {
                val afterDamage = events.fold(state) { current, event -> current.apply(event) }
                val aliveKinds =
                    afterDamage.combat!!.order
                        .mapNotNull { afterDamage.entities[it]?.takeIf(Entity::alive)?.kind }
                        .distinct()
                val combatKinds =
                    state.combat.order
                        .mapNotNull { state.entities[it]?.kind }
                        .distinct()
                if (combatKinds.size >= 2 && aliveKinds.size < 2) events += combatEndEvents(state)
            }
            return Decision.Ok(events)
        }

        is GrantShield -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (cmd.amount <= 0) return no("escudo deve ser positivo")
            return Decision.Ok(listOf(ShieldChanged(ent.id, ent.shield + cmd.amount)))
        }

        is Heal -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto; cura não ressuscita (use Revive com justificativa)")
            val res = ent.resources[cmd.resource] ?: return no("recurso inexistente: ${cmd.resource}")
            if (cmd.amount < 0) return no("cura negativa")
            val newValue = minOf(res.max, res.current + cmd.amount)
            val healEvents = mutableListOf<Event>(ResourceChanged(ent.id, cmd.resource, newValue, newValue - res.current))
            if (ent.downed && config.deathResource == cmd.resource && newValue > 0) healEvents += EntityRecovered(ent.id)
            return Decision.Ok(healEvents)
        }

        is SpendResource -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            val res = ent.resources[cmd.resource] ?: return no("recurso inexistente: ${cmd.resource}")
            if (cmd.cost < 0) return no("custo negativo")
            if (res.current < cmd.cost) return no("recurso insuficiente: ${cmd.resource} ${res.current}/${cmd.cost}")
            return Decision.Ok(listOf(ResourceChanged(ent.id, cmd.resource, res.current - cmd.cost, -cmd.cost)))
        }

        is AddItem -> {
            if (entity(cmd.ownerId) == null) return no("dono inexistente: ${cmd.ownerId}")
            if (cmd.qty <= 0) return no("quantidade inválida")
            return Decision.Ok(listOf(ItemChanged(cmd.ownerId, cmd.itemId, cmd.qty)))
        }

        is SpendTraitUse -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (cmd.limit <= 0) return no("limite de usos inválido")
            if (cmd.traitId !in ent.traits) return no("${ent.name} não possui o traço ${cmd.traitId}")
            val used = state.traitUses[cmd.entityId]?.get(cmd.traitId) ?: 0
            if (used >= cmd.limit) return no("usos esgotados: ${cmd.traitId} ($used/${cmd.limit})")
            return Decision.Ok(listOf(TraitUseSpent(cmd.entityId, cmd.traitId, used + 1)))
        }

        is TameCompanion, is FeedCompanion, is PetCompanion, is ChooseCompanionAttack, is RaiseCompanionAttack,
        is LevelUpCompanion, is LearnCompanionTrick, is OrderCompanionTrick, is GainCompanionXp,
        is StableCompanion, is VisitCompanion, is SettleKennel, is BringCompanion, is RetrainCompanion, is SyncTrainerBonus,
        -> return decideCompanion(state, cmd, config)

        is AdvanceDays -> {
            if (cmd.days !in 1..365) return no("dias fora de 1..365")
            return Decision.Ok(listOf(DaysAdvanced(cmd.days)))
        }

        is ApplyScrollEnchant -> {
            val ent = entity(cmd.ownerId) ?: return no("entidade inexistente: ${cmd.ownerId}")
            if (cmd.slot != "mao" && cmd.slot != "peito") return no("pergaminho só vale para arma e peito")
            if (cmd.element == ElementPath.NONE) return no("elemento inválido")
            if (cmd.days !in 1..365) return no("dias fora de 1..365")
            if (state.equipped[cmd.ownerId]?.get(cmd.slot) != cmd.itemId) return no("a peça não está equipada em ${cmd.slot}")
            if (state.scrollEnchants[cmd.ownerId]?.get(cmd.slot)?.itemId == cmd.itemId) {
                return no(
                    "${ent.name} já tem um pergaminho nesta peça",
                )
            }
            return Decision.Ok(listOf(ScrollEnchantApplied(cmd.ownerId, cmd.slot, cmd.itemId, cmd.element, cmd.days)))
        }

        is SocketGem -> {
            val ent = entity(cmd.ownerId) ?: return no("entidade inexistente: ${cmd.ownerId}")
            if (cmd.gem.type !in Gems.TYPES) return no("tipo de gema inválido: ${cmd.gem.type}")
            if (cmd.gem.quality !in Gems.MIN_QUALITY..Gems.MAX_QUALITY) return no("qualidade da gema fora de 1..${Gems.MAX_QUALITY}")
            if (cmd.maxSockets < 1) return no("a peça não tem vaga de engaste")
            val itemId = state.equipped[cmd.ownerId]?.get(cmd.slot) ?: return no("não há peça equipada em ${cmd.slot}")
            val current = state.gems[cmd.ownerId]?.get(cmd.slot)?.takeIf { it.itemId == itemId }?.gems.orEmpty()
            if (current.size >= cmd.maxSockets) return no("a peça já usa todas as vagas (${current.size}/${cmd.maxSockets})")
            if (cmd.gem.type == "max_pv" && ent.resources["pv"] == null) return no("recurso inexistente: pv")
            return Decision.Ok(
                listOf(
                    GemSocketed(
                        cmd.ownerId,
                        cmd.slot,
                        itemId,
                        cmd.gem,
                        if (cmd.gem.type == "max_pv") mapOf("pv" to Gems.bonusOf(cmd.gem)) else emptyMap(),
                    ),
                ),
            )
        }

        is RemoveGem -> {
            val ent = entity(cmd.ownerId) ?: return no("entidade inexistente: ${cmd.ownerId}")
            val itemId = state.equipped[cmd.ownerId]?.get(cmd.slot) ?: return no("não há peça equipada em ${cmd.slot}")
            val current = state.gems[cmd.ownerId]?.get(cmd.slot)?.takeIf { it.itemId == itemId }?.gems.orEmpty()
            val gem = current.getOrNull(cmd.index) ?: return no("não há gema na posição ${cmd.index}")
            if (gem.type == "max_pv" && ent.resources["pv"] == null) return no("recurso inexistente: pv")
            return Decision.Ok(
                listOf(
                    GemRemoved(
                        cmd.ownerId,
                        cmd.slot,
                        itemId,
                        cmd.index,
                        if (gem.type == "max_pv") mapOf("pv" to -Gems.bonusOf(gem)) else emptyMap(),
                    ),
                ),
            )
        }

        is ApplyTattoo -> {
            val ent = entity(cmd.ownerId) ?: return no("entidade inexistente: ${cmd.ownerId}")
            if (cmd.scope !in Tattoos.SCOPES) return no("status inválido para marca: ${cmd.scope}")
            if (cmd.grade !in 1..Tattoos.MAX_GRADE) return no("grau do Tatuador fora de 1..${Tattoos.MAX_GRADE}")
            val marks = state.tattoos[cmd.ownerId].orEmpty()
            val covered =
                if (cmd.coverIndex == null) {
                    if (marks.size >= Tattoos.limit(ent.skillTreeLevels)) return no("${ent.name} já tem o máximo de marcas (${marks.size})")
                    null
                } else {
                    val old = marks.getOrNull(cmd.coverIndex) ?: return no("não há marca na posição ${cmd.coverIndex}")
                    if (cmd.grade <= old.grade) return no("a nova marca precisa ser de grau maior que a coberta (${old.grade})")
                    old
                }
            val pvDelta =
                (if (cmd.scope == "max_pv") Tattoos.PV_PER_GRADE * cmd.grade else 0) -
                    (if (covered?.scope == "max_pv") Tattoos.PV_PER_GRADE * covered.grade else 0)
            if (pvDelta != 0 && ent.resources["pv"] == null) return no("recurso inexistente: pv")
            return Decision.Ok(
                listOf(
                    TattooApplied(
                        cmd.ownerId,
                        cmd.scope,
                        cmd.grade,
                        cmd.coverIndex,
                        if (pvDelta != 0) mapOf("pv" to pvDelta) else emptyMap(),
                    ),
                ),
            )
        }

        is ResetTraitUses -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            val spent = state.traitUses[cmd.entityId].orEmpty()
            val targets: List<String> = if (cmd.traitIds.isEmpty()) spent.keys.toList() else cmd.traitIds.filter { it in spent }
            if (targets.isEmpty()) return no("${ent.name} não tem usos gastos para devolver")
            return Decision.Ok(listOf(TraitUsesReset(cmd.entityId, if (cmd.traitIds.isEmpty()) emptyList() else targets)))
        }

        is ConsumeItem -> {
            val ent = entity(cmd.ownerId) ?: return no("dono inexistente: ${cmd.ownerId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (cmd.qty <= 0) return no("quantidade inválida")
            val have = state.inventory[cmd.ownerId]?.get(cmd.itemId) ?: 0
            if (have < cmd.qty) return no("item ausente ou insuficiente: ${cmd.itemId} ($have/${cmd.qty})")
            if (state.equipped[cmd.ownerId].orEmpty().values.contains(cmd.itemId)) {
                return no("não é possível consumir/vender o item equipado; desequipe-o primeiro")
            }
            return Decision.Ok(listOf(ItemChanged(cmd.ownerId, cmd.itemId, -cmd.qty)))
        }

        is EquipItem -> {
            val ent = entity(cmd.ownerId) ?: return no("dono inexistente: ${cmd.ownerId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (cmd.itemId.isBlank() || cmd.slot.isBlank()) return no("item e slot são obrigatórios")
            val have = state.inventory[cmd.ownerId]?.get(cmd.itemId) ?: 0
            if (have <= 0) return no("item ausente: ${cmd.itemId}")
            if (ent.level < cmd.minLevel) return no("${ent.name} precisa do nível ${cmd.minLevel} para equipar este item")
            if (state.equipped[cmd.ownerId]?.containsKey(cmd.slot) == true) return no("slot ocupado: ${cmd.slot}")
            cmd.maxDelta.keys.firstOrNull { ent.resources[it] == null }?.let { return no("recurso inexistente: $it") }
            return Decision.Ok(listOf(EquipmentChanged(cmd.ownerId, cmd.slot, cmd.itemId, cmd.maxDelta)))
        }

        is UnequipItem -> {
            if (entity(cmd.ownerId) == null) return no("dono inexistente: ${cmd.ownerId}")
            if (cmd.slot.isBlank()) return no("slot vazio")
            if (state.equipped[cmd.ownerId]?.containsKey(cmd.slot) != true) return no("slot vazio: ${cmd.slot}")
            return Decision.Ok(listOf(EquipmentChanged(cmd.ownerId, cmd.slot, null, cmd.maxDelta)))
        }

        is GainXp -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (ent.kind != EntityKind.PLAYER) return no("só o personagem do jogador ganha XP")
            if (cmd.amount <= 0) return no("XP inválido")
            val totalXp = ent.xp.toLong() + cmd.amount.toLong()
            if (totalXp > Int.MAX_VALUE) return no("XP excede o limite suportado")
            val events = mutableListOf<Event>(XpGained(ent.id, cmd.amount))
            val newLevel = config.levelFor(totalXp.toInt())
            if (newLevel > ent.level) {
                val gainedLevels = newLevel - ent.level
                val pointsGranted = gainedLevels.toLong() * config.advancementPointsPerLevel.toLong()
                if (pointsGranted > Int.MAX_VALUE) return no("pontos de evolução excedem o limite suportado")
                val statGranted = gainedLevels.toLong() * config.statPointsPerLevel.toLong()
                val abilityGranted = gainedLevels.toLong() * config.abilityPointsPerLevel.toLong()
                if (ent.statPoints + statGranted > Int.MAX_VALUE || ent.abilityPoints + abilityGranted > Int.MAX_VALUE) {
                    return no("pontos de status ou habilidade excedem o limite suportado")
                }
                events += LevelGained(ent.id, newLevel, pointsGranted.toInt(), statGranted.toInt(), abilityGranted.toInt())
                for ((resource, perLevel) in config.levelResourceRewards) {
                    val current =
                        ent.resources[resource] ?: return no(
                            "recompensa por nível referencia recurso ausente na ficha: $resource",
                        )
                    val reward = perLevel.toLong() * gainedLevels.toLong()
                    val newValue = minOf(current.max.toLong(), current.current.toLong() + reward).toInt()
                    if (newValue != current.current) {
                        events += ResourceChanged(ent.id, resource, newValue, newValue - current.current)
                    }
                }
            }
            return Decision.Ok(events)
        }

        is AllocateAdvancement -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (cmd.statIncreases.isEmpty() && cmd.skillIncreases.isEmpty()) return no("escolha ao menos um aumento")
            if (cmd.statIncreases.values.any { it <= 0 } || cmd.skillIncreases.values.any { it <= 0 }) {
                return no("aumentos devem ser inteiros positivos")
            }
            for ((stat, increase) in cmd.statIncreases) {
                val current = ent.stats[stat] ?: config.statDefaults[stat] ?: return no("atributo inexistente na ficha: $stat")
                val cap = config.statCaps[stat] ?: return no("o pacote não define limite de evolução para o atributo: $stat")
                if (current > cap || increase > cap - current) return no("aumento ultrapassa o limite de $stat ($current/$cap)")
            }
            val projectedStats =
                ent.stats +
                    cmd.statIncreases.mapValues {
                            (key, increase) ->
                        (ent.stats[key] ?: config.statDefaults[key] ?: 0) + increase
                    }
            val projectedTraits = (ent.traits + cmd.skillIncreases.keys).distinct()
            for ((skill, increase) in cmd.skillIncreases) {
                val cap = config.skillCaps[skill] ?: return no("perícia não permitida pelo pacote: $skill")
                val current = ent.skills[skill] ?: 0
                if (current > cap || increase > cap - current) return no("aumento ultrapassa o limite de $skill ($current/$cap)")
                val requirements = config.skillRequirements[skill]
                if (requirements != null) {
                    for ((stat, minimum) in requirements.minStats) {
                        if ((projectedStats[stat] ?: 0) < minimum) return no("perícia $skill exige $stat >= $minimum")
                    }
                    val missingTraits = requirements.requiredTraits - projectedTraits.toSet()
                    if (missingTraits.isNotEmpty()) return no("perícia $skill exige os traços: ${missingTraits.joinToString()}")
                    val excluded = requirements.excludedTraits.intersect(projectedTraits.toSet())
                    if (excluded.isNotEmpty()) return no("perícia $skill não combina com: ${excluded.joinToString()}")
                }
            }
            val costLong =
                cmd.statIncreases.values.sumOf { it.toLong() } +
                    cmd.skillIncreases.values.sumOf { it.toLong() }
            if (costLong > Int.MAX_VALUE) return no("custo de evolução excede o limite suportado")
            val cost = costLong.toInt()
            if (cost > ent.advancementPoints) return no("pontos de evolução insuficientes: ${ent.advancementPoints}/$cost")
            return Decision.Ok(listOf(AdvancementAllocated(ent.id, cmd.statIncreases, cmd.skillIncreases, cost)))
        }

        is AllocateStatPoints -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (cmd.increases.isEmpty()) return no("escolha ao menos um aumento")
            if (cmd.increases.values.any { it <= 0 }) return no("aumentos devem ser inteiros positivos")
            for ((stat, increase) in cmd.increases) {
                // Fichas antigas não têm os atributos acrescentados depois (N-02): valem o padrão do pacote (0).
                val current = ent.stats[stat] ?: config.statDefaults[stat] ?: return no("atributo inexistente na ficha: $stat")
                if (current.toLong() + increase.toLong() > Int.MAX_VALUE) return no("aumento excede o limite suportado em $stat")
            }
            val cost = cmd.increases.values.sumOf { it.toLong() }
            if (cost > ent.statPoints) return no("pontos de status insuficientes: ${ent.statPoints}/$cost")
            return Decision.Ok(listOf(StatPointsAllocated(ent.id, cmd.increases, cost.toInt())))
        }

        is AdvanceSkillByTrial -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            val every = config.skillTrialEvery
            if (every <= 0) return no("este sistema não usa prova de perícia")
            if (cmd.trialLevel <= 0 || cmd.trialLevel % every != 0) return no("a prova de perícia só existe em níveis múltiplos de $every")
            if (ent.level < cmd.trialLevel) return no("a prova do nível ${cmd.trialLevel} ainda não está disponível (nível ${ent.level})")
            if (cmd.trialLevel in ent.skillTrialsClaimed) return no("a prova do nível ${cmd.trialLevel} já deu o ponto de perícia")
            val cap = config.skillCaps[cmd.skillId] ?: return no("perícia não permitida pelo pacote: ${cmd.skillId}")
            if ((ent.skills[cmd.skillId] ?: 0) >= cap) return no("a perícia ${cmd.skillId} já está no máximo ($cap)")
            return Decision.Ok(listOf(SkillTrialPassed(ent.id, cmd.skillId, cmd.trialLevel)))
        }

        is TransferBodyItems -> {
            val body = entity(cmd.bodyId) ?: return no("entidade inexistente: ${cmd.bodyId}")
            val to = entity(cmd.toId) ?: return no("entidade inexistente: ${cmd.toId}")
            if (cmd.bodyId == cmd.toId) return no("não dá para recuperar itens de si mesmo")
            if (body.alive) return no("${body.name} não é um corpo: ainda está vivo")
            if (!to.alive) return no("${to.name} está morto")
            val items = state.inventory[cmd.bodyId].orEmpty().filter { it.value > 0 }
            if (items.isEmpty()) return no("o corpo de ${body.name} não tem itens para recuperar")
            return Decision.Ok(items.flatMap { (id, qty) -> listOf(ItemChanged(body.id, id, -qty), ItemChanged(to.id, id, qty)) })
        }

        is MasterSkill -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if ((ent.skills[cmd.skillId] ?: 0) <= 0) return no("a entidade não tem a perícia: ${cmd.skillId}")
            if (cmd.skillId in ent.masteredSkills) return no("nível 2 já liberado: ${cmd.skillId}")
            val slots = config.masteryLevels.count { it <= ent.level }
            if (ent.masteredSkills.size >= slots) {
                return no(
                    "sem nível-chave disponível para liberar o nível 2 (${ent.masteredSkills.size}/$slots)",
                )
            }
            return Decision.Ok(listOf(SkillMastered(ent.id, cmd.skillId)))
        }

        is LearnSpell -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (cmd.spellId.isBlank()) return no("magia sem id")
            if (cmd.spellId in ent.spells) return no("magia já aprendida: ${cmd.spellId}")
            val slots = config.spellSlotsFor(ent.level)
            if (ent.spells.size >= slots) return no("sem slot de magia livre (${ent.spells.size}/$slots)")
            return Decision.Ok(listOf(SpellLearned(ent.id, cmd.spellId)))
        }

        is LearnAbility -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (cmd.abilityId.isBlank()) return no("habilidade sem id")
            if (cmd.cost <= 0) return no("custo da habilidade deve ser positivo")
            if (cmd.abilityId in ent.abilities) return no("habilidade já aprendida: ${cmd.abilityId}")
            if (cmd.cost > ent.abilityPoints) return no("pontos de habilidade insuficientes: ${ent.abilityPoints}/${cmd.cost}")
            return Decision.Ok(listOf(AbilityLearned(ent.id, cmd.abilityId, cmd.cost)))
        }

        is AllocateInitialBuild -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (ent.initialBuildAllocated) return no("a distribuição inicial de pontos já foi feita")
            if (cmd.skillPoints < 0 || cmd.statIncreases.values.any { it < 0 }) {
                return no(
                    "a distribuição não pode conter valores negativos",
                )
            }
            // Fichas antigas não têm os atributos acrescentados depois (N-02): valem o padrão do pacote.
            if (cmd.statIncreases.keys.any { it !in ent.stats && it !in config.statDefaults }) return no("atributo inexistente na ficha")
            val statTotal = cmd.statIncreases.values.sumOf { it.toLong() }
            if (statTotal != config.initialStatPoints.toLong()) {
                return no("distribua exatamente ${config.initialStatPoints} pontos de status entre os atributos")
            }
            if (cmd.skillPoints != config.initialAbilityPoints) {
                return no("a distribuição inicial concede exatamente ${config.initialAbilityPoints} pontos de habilidade")
            }
            for ((key, increase) in cmd.statIncreases) {
                val current = ent.stats[key] ?: config.statDefaults[key] ?: return no("atributo inexistente na ficha: $key")
                val cap = config.statCaps[key] ?: return no("o pacote não define limite para o atributo: $key")
                if (current.toLong() + increase.toLong() > cap.toLong()) return no("o atributo $key ultrapassaria o limite $cap")
            }
            if (ent.abilityPoints.toLong() + cmd.skillPoints.toLong() > Int.MAX_VALUE) {
                return no(
                    "pontos de habilidade excedem o limite suportado",
                )
            }
            return Decision.Ok(listOf(InitialBuildAllocated(ent.id, cmd.statIncreases.filterValues { it > 0 }, cmd.skillPoints)))
        }

        is AllocateInitialStats -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (ent.initialBuildAllocated) return no("a distribuição inicial de pontos de status já foi feita")
            if (cmd.statIncreases.values.any { it < 0 }) return no("a distribuição não pode conter valores negativos")
            if (cmd.statIncreases.keys.any { it !in ent.stats && it !in config.statDefaults }) return no("atributo inexistente na ficha")
            val statTotal = cmd.statIncreases.values.sumOf { it.toLong() }
            if (statTotal != config.initialStatPoints.toLong()) {
                return no("distribua exatamente ${config.initialStatPoints} pontos de status entre os atributos")
            }
            for ((key, increase) in cmd.statIncreases) {
                val current = ent.stats[key] ?: config.statDefaults[key] ?: return no("atributo inexistente na ficha: $key")
                val cap = config.statCaps[key] ?: return no("o pacote não define limite para o atributo: $key")
                if (current.toLong() + increase.toLong() > cap.toLong()) return no("o atributo $key ultrapassaria o limite $cap")
            }
            return Decision.Ok(listOf(InitialStatsAllocated(ent.id, cmd.statIncreases.filterValues { it > 0 })))
        }

        is GrantInitialAbilityPoints -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (ent.initialAbilityGranted) return no("os pontos iniciais de habilidade já foram concedidos")
            return Decision.Ok(listOf(InitialAbilityPointsGranted(ent.id, config.initialAbilityPoints)))
        }

        is ProgressSkillTree -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (cmd.skillId.isBlank()) return no("habilidade sem id")
            if (cmd.pointCost < 0) return no("custo de pontos negativo")
            val currentLevel = ent.skillTreeLevels[cmd.skillId] ?: 0
            if (cmd.freeBase) {
                if (currentLevel != 0) return no("habilidade básica já foi concedida: ${cmd.skillId}")
                if (cmd.pointCost != 0) return no("habilidade básica deve ser gratuita")
            } else {
                if (cmd.pointCost <= 0) return no("desbloqueio/evolução deve custar ao menos 1 ponto")
                if (cmd.pointCost > ent.abilityPoints) {
                    return no(
                        "pontos de habilidade insuficientes: ${ent.abilityPoints}/${cmd.pointCost}",
                    )
                }
                if (currentLevel == 0 && cmd.pointCost != 1) return no("desbloquear uma habilidade custa 1 ponto")
                if (currentLevel > 0 && cmd.pointCost != SkillTreeProgression.upgradeCost(currentLevel)) {
                    return no("custo de evolução inválido")
                }
            }
            val next =
                try {
                    SkillTreeProgression.nextLevel(currentLevel)
                } catch (
                    e: IllegalArgumentException,
                ) {
                    return no(e.message ?: "nível de habilidade inválido")
                }
            return Decision.Ok(listOf(SkillTreeProgressed(ent.id, cmd.skillId, next, cmd.pointCost, cmd.freeBase)))
        }

        is ApplyTargetSkillEffects -> {
            val actor = entity(cmd.actorId) ?: return no("usuário inexistente: ${cmd.actorId}")
            val target = entity(cmd.targetId) ?: return no("alvo inexistente: ${cmd.targetId}")
            if (!actor.alive || actor.downed) return no("usuário da habilidade está fora de combate")
            if (!target.alive || target.downed) return no("alvo está fora de combate")
            if (actor.id == target.id) return no("efeito de alvo não pode apontar para o próprio usuário")
            if ((actor.skillTreeLevels[cmd.skillId] ?: 0) <= 0 && cmd.skillId !in actor.abilities) {
                return no(
                    "habilidade não aprendida: ${cmd.skillId}",
                )
            }
            val combat = state.combat ?: return no("efeitos ativos de habilidade exigem combate")
            if (combat.current != actor.id) return no("não é o turno de quem usa a habilidade")
            if (actor.id !in combat.order || target.id !in combat.order) return no("usuário e alvo precisam participar do combate")
            if (cmd.effects.isEmpty()) return no("habilidade sem efeitos para o alvo")
            if (cmd.effects.any {
                    it.remainingRounds <= 0 || it.target.isBlank() || it.value == 0 ||
                        !it.sourceId.startsWith(
                            "habilidade:",
                        )
                }
            ) {
                return no("efeito de alvo inválido")
            }
            return Decision.Ok(listOf(TargetSkillEffectsApplied(actor.id, target.id, cmd.skillId, cmd.effects)))
        }

        is ApplyAllySkillEffects -> {
            val actor = entity(cmd.actorId) ?: return no("usuário inexistente: ${cmd.actorId}")
            if (!actor.alive || actor.downed) return no("usuário da habilidade está fora de combate")
            if ((actor.skillTreeLevels[cmd.skillId] ?: 0) <= 0 && cmd.skillId !in actor.abilities) {
                return no("habilidade não aprendida: ${cmd.skillId}")
            }
            val combat = state.combat ?: return no("inspirar aliados exige combate")
            if (combat.current != actor.id) return no("não é o turno de quem usa a habilidade")
            if (cmd.effects.isEmpty()) return no("habilidade sem efeitos para os aliados")
            if (cmd.effects.any {
                    it.remainingRounds <= 0 || it.target.isBlank() || it.value <= 0 ||
                        !it.sourceId.startsWith(
                            "habilidade:",
                        )
                }
            ) {
                return no("efeito de aliado inválido: só bônus positivos e temporários")
            }
            val allies = state.allyIdsInCombat(actor.id)
            if (allies.isEmpty()) return no("nenhum aliado em combate para receber o efeito")
            return Decision.Ok(listOf(AllySkillEffectsApplied(actor.id, allies, cmd.skillId, cmd.effects)))
        }

        is ResetSkillTreeProgress -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            val invested = ent.skillTreeInvestments.values.sumOf { it.toLong() }
            if (invested <= 0L) return no("não há pontos investidos na árvore para devolver")
            if (invested > Int.MAX_VALUE.toLong()) return no("investimento excede o limite numérico suportado")
            if (ent.abilityPoints.toLong() + invested > Int.MAX_VALUE.toLong()) return no("reset excederia o limite de pontos suportado")
            return Decision.Ok(listOf(SkillTreeProgressReset(ent.id, invested.toInt())))
        }

        is ActivateAbility -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (cmd.abilityId !in ent.abilities && (ent.skillTreeLevels[cmd.abilityId] ?: 0) <= 0) {
                return no(
                    "habilidade não aprendida: ${cmd.abilityId}",
                )
            }
            if (cmd.declaredTrigger != cmd.trigger) return no("gatilho incorreto para ${cmd.abilityId}: exige ${cmd.declaredTrigger}")
            if (cmd.effects.isEmpty()) return no("habilidade sem bônus")
            if (cmd.effects.any { it.remainingRounds <= 0 || it.target.isBlank() || it.value == 0 }) {
                return no(
                    "efeito de habilidade inválido",
                )
            }
            return Decision.Ok(listOf(AbilityActivated(ent.id, cmd.abilityId, cmd.effects)))
        }

        is EndEffectsRound -> {
            if (state.activeEffects.values.all { it.isEmpty() } && state.ignoreCooldowns.isEmpty()) {
                return no(
                    "não há efeitos temporários ativos",
                )
            }
            return Decision.Ok(listOf(EffectsRoundEnded))
        }

        is FailSurvival -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive || !ent.downed) return no("${ent.name} não está caído")
            if (cmd.limit !in 1..10) return no("limite de falhas deve ficar entre 1 e 10")
            val failures = ent.deathFailures + 1
            val events = mutableListOf<Event>(SurvivalFailed(ent.id, failures))
            if (failures >= cmd.limit) events += EntityDied(ent.id)
            return Decision.Ok(events)
        }

        is SetSkillTreeLoadout -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (cmd.treeIds.any { it.isBlank() } || cmd.classOrder.any { it.isBlank() }) return no("loadout de habilidades inválido")
            if (cmd.classOrder.size > 4) return no("personagem híbrido pode combinar no máximo quatro classes")
            if (cmd.classOrder.distinct().size != cmd.classOrder.size) return no("ordem de classes repetida")
            if (cmd.classOrder.any { it !in cmd.treeIds }) return no("a ordem de classes não corresponde às árvores escolhidas")
            if (cmd.elementalAffinity.isNotBlank() && cmd.elementalAffinity !in
                setOf(
                    "WATER",
                    "FIRE",
                    "WIND",
                    "EARTH",
                    "METAL",
                    "YIN",
                    "YANG",
                )
            ) {
                return no(
                    "afinidade elemental inválida",
                )
            }
            return Decision.Ok(listOf(SkillTreeLoadoutSet(ent.id, cmd.treeIds, cmd.classOrder, cmd.elementalAffinity)))
        }

        is ClaimQuestScroll -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("personagem está morto")
            if (state.combat != null) return no("não é possível resgatar pergaminhos durante o combate")
            if (cmd.questId.isBlank() || cmd.skillId.isBlank() || cmd.scrollId.isBlank()) return no("recompensa de missão inválida")
            val claim = "${cmd.questId}:${cmd.skillId}"
            if (claim in ent.claimedQuestRewards) return no("esta missão já foi usada para resgatar esse pergaminho")
            if ((state.inventory[ent.id]?.get(cmd.scrollId) ?: 0) > 0) return no("o pergaminho já está no inventário")
            return Decision.Ok(listOf(QuestScrollClaimed(ent.id, cmd.questId, cmd.skillId, cmd.scrollId)))
        }

        is ApplyCurse -> {
            val target = entity(cmd.targetId) ?: return no("alvo inexistente: ${cmd.targetId}")
            if (!target.alive) return no("não é possível amaldiçoar uma entidade morta")
            if (cmd.curseId.isBlank() || cmd.sourceId.isBlank()) return no("maldição exige id e origem")
            if (cmd.durationRounds != null && cmd.durationRounds <= 0) return no("duração da maldição inválida")
            if (cmd.curseId in target.appliedCurses) return no("esta maldição já está aplicada")
            if (cmd.requiresResistance && cmd.resistanceSucceeded == null) {
                return no(
                    "a resistência precisa ser resolvida antes de aplicar a maldição",
                )
            }
            if (cmd.requiresResistance && cmd.resistanceSucceeded == true) return no("o alvo resistiu à maldição")
            return Decision.Ok(listOf(CurseApplied(target.id, cmd.curseId, cmd.sourceId, cmd.durationRounds)))
        }

        is RemoveCurse -> {
            val target = entity(cmd.targetId) ?: return no("alvo inexistente: ${cmd.targetId}")
            if (cmd.curseId !in target.appliedCurses) return no("essa maldição não está aplicada")
            if (cmd.reason.isBlank()) return no("remover uma maldição exige motivo explícito")
            return Decision.Ok(listOf(CurseRemoved(target.id, cmd.curseId, cmd.reason)))
        }

        is Revive -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (ent.alive) return no("${ent.name} não está morto")
            if (cmd.reason.isBlank()) return no("ressurreição exige justificativa")
            val events = mutableListOf<Event>(EntityRevived(ent.id, cmd.reason))
            val dr = config.deathResource
            if (dr != null && ent.resources.containsKey(dr)) {
                val cur = ent.resources.getValue(dr).current
                events += ResourceChanged(ent.id, dr, 1, 1 - cur)
            }
            return Decision.Ok(events)
        }

        is AssumeNpc -> {
            val npc = entity(cmd.npcId) ?: return no("entidade inexistente: ${cmd.npcId}")
            if (npc.kind != EntityKind.NPC) return no("${npc.name} não é um NPC")
            if (!npc.alive) return no("${npc.name} está morto")
            if (state.combat != null) return no("não é possível assumir um NPC durante o combate")
            val players = state.entities.values.filter { it.kind == EntityKind.PLAYER }
            if (players.any { it.alive }) return no("o herói ainda está vivo")
            val fallen = players.firstOrNull() ?: return no("não há herói morto para ser substituído")
            if (rebirthItemOf(state, config, fallen.id) != null) return no("${fallen.name} tem um item de renascimento; ele vale primeiro")
            return Decision.Ok(listOf(NpcAssumed(npc.id, fallen.id)))
        }

        is UseRebirthItem -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (ent.kind != EntityKind.PLAYER) return no("${ent.name} não é o herói do jogador")
            if (ent.alive) return no("${ent.name} não está morto")
            val item = rebirthItemOf(state, config, ent.id) ?: return no("${ent.name} não tem item de renascimento")
            val dr = config.deathResource ?: return no("o sistema não tem recurso de morte")
            val res = ent.resources[dr] ?: return no("${ent.name} não tem o recurso $dr")
            val target = maxOf(1, res.max * config.rebirthPercent / 100).coerceAtMost(res.max)
            return Decision.Ok(
                listOf(
                    ItemChanged(ent.id, item, -1),
                    EntityRevived(ent.id, "item de renascimento: $item"),
                    ResourceChanged(ent.id, dr, target, target - res.current),
                ),
            )
        }

        is EndCampaign -> {
            if (cmd.reason.isBlank()) return no("encerrar a campanha exige motivo")
            val players = state.entities.values.filter { it.kind == EntityKind.PLAYER }
            if (players.isEmpty() || players.any { it.alive }) return no("o herói ainda está vivo")
            if (rebirthItemOf(state, config, players.first().id) != null) return no("o herói tem um item de renascimento")
            if (state.entities.values.any { it.kind == EntityKind.NPC && it.alive }) return no("ainda há NPC vivo para assumir")
            return Decision.Ok(listOf(CampaignEnded(cmd.reason.trim())))
        }

        is LearnKnowledge -> {
            if (cmd.key.isBlank()) return no("chave vazia")
            if (cmd.source.isBlank()) return no("conhecimento exige fonte (pista, teste, conversa)")
            val old = state.knowledge[cmd.key]
            if (old != null && !old.believed && cmd.believed) {
                return no("${cmd.key} já é fato confirmado; não pode voltar a ser só acreditado")
            }
            return Decision.Ok(listOf(KnowledgeGained(cmd.key, cmd.text, cmd.source, cmd.believed)))
        }

        is MakePromise -> {
            val npc = entity(cmd.npcId) ?: return no("entidade inexistente: ${cmd.npcId}")
            if (!npc.alive) return no("${npc.name} está morto")
            if (cmd.id.isBlank() || cmd.text.isBlank()) return no("promessa exige id e texto")
            if (state.promises.containsKey(cmd.id)) return no("promessa já existe: ${cmd.id}")
            return Decision.Ok(listOf(PromiseMade(cmd.id, cmd.npcId, cmd.text)))
        }

        is KeepPromise -> {
            val p = state.promises[cmd.id] ?: return no("promessa inexistente: ${cmd.id}")
            if (p.kept) return no("promessa já cumprida: ${cmd.id}")
            return Decision.Ok(listOf(PromiseKept(cmd.id)))
        }

        is ChangeRelation -> {
            val a = entity(cmd.fromId) ?: return no("entidade inexistente: ${cmd.fromId}")
            val b = entity(cmd.toId) ?: return no("entidade inexistente: ${cmd.toId}")
            if (a.id == b.id) return no("relação consigo mesmo não existe")
            if (!a.alive) return no("${a.name} está morto")
            if (cmd.delta == 0) return no("mudança de relação zerada")
            if (cmd.reason.isBlank()) return no("mudança de relação exige motivo")
            val old = state.relations[relationKey(a.id, b.id)] ?: 0
            val now = (old + cmd.delta).coerceIn(-100, 100)
            if (now == old) return no("relação já está no limite")
            return Decision.Ok(listOf(RelationChanged(a.id, b.id, now - old, now, cmd.reason.trim())))
        }

        is CreateClock -> {
            if (cmd.id.isBlank() || cmd.id.length > 80 || cmd.name.isBlank() || cmd.name.length > 120) {
                return no("relógio exige id e nome dentro dos limites")
            }
            if (cmd.segments !in 2..12) return no("relógio precisa de 2 a 12 casas")
            if (cmd.publicClue.length > 500) return no("pista pública excede 500 caracteres")
            if (cmd.midClue.length > 500) return no("pista intermediária excede 500 caracteres")
            invalidPublicClue(cmd.publicClue, cmd.id, cmd.name)?.let { return no(it) }
            invalidPublicClue(cmd.midClue, cmd.id, cmd.name)?.let { return no(it) }
            if (cmd.consequence.length > 500) return no("consequência excede 500 caracteres")
            if (cmd.restTick !in 0..cmd.segments) return no("avanço por descanso deve ficar entre 0 e o número de casas")
            if (cmd.moveTick !in 0..cmd.segments) return no("avanço por viagem deve ficar entre 0 e o número de casas")
            if (cmd.chapterTick !in 0..cmd.segments) return no("avanço por capítulo deve ficar entre 0 e o número de casas")
            if (cmd.combatTick !in 0..cmd.segments) return no("avanço por combate deve ficar entre 0 e o número de casas")
            if (cmd.questTick !in 0..cmd.segments) return no("avanço por missão deve ficar entre 0 e o número de casas")
            if (state.clocks.containsKey(cmd.id)) return no("relógio já existe: ${cmd.id}")
            return Decision.Ok(
                listOf(
                    ClockCreated(
                        cmd.id,
                        cmd.name.trim(),
                        cmd.segments,
                        cmd.publicClue.trim(),
                        cmd.restTick,
                        cmd.moveTick,
                        cmd.chapterTick,
                        cmd.midClue.trim(),
                        cmd.consequence.trim(),
                        cmd.combatTick,
                        cmd.questTick,
                    ),
                ),
            )
        }

        is AdvanceClock -> {
            val c = state.clocks[cmd.id] ?: return no("relógio inexistente: ${cmd.id}")
            if (cmd.by <= 0) return no("avanço inválido")
            if (c.full) return no("relógio já completo: ${c.name}")
            val now = minOf(c.segments, c.filled + cmd.by)
            return Decision.Ok(listOf(ClockAdvanced(c.id, now, now - c.filled)))
        }

        is AddCondition -> {
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (cmd.condition.isBlank()) return no("condição vazia")
            if (state.conditions[ent.id]?.contains(cmd.condition) == true) return no("${ent.name} já tem a condição ${cmd.condition}")
            if (cmd.durationRounds != null && cmd.durationRounds <= 0) return no("duração de condição inválida")
            if (cmd.damagePerRound < 0) return no("dano de condição negativo")
            if (cmd.damagePercent !in 0..100) return no("percentual de dano de condição fora de 0..100")
            if ((cmd.damagePerRound > 0 || cmd.damagePercent > 0) && ent.resources[cmd.damageResource] == null) {
                return no("recurso inexistente: ${cmd.damageResource}")
            }
            return Decision.Ok(
                listOf(
                    ConditionAdded(
                        ent.id,
                        cmd.condition,
                        cmd.durationRounds,
                        cmd.damagePerRound,
                        cmd.damageResource,
                        cmd.damagePercent,
                    ),
                ),
            )
        }

        is RemoveCondition -> {
            if (entity(cmd.entityId) == null) return no("entidade inexistente: ${cmd.entityId}")
            if (state.conditions[cmd.entityId]?.contains(cmd.condition) != true) return no("condição ausente: ${cmd.condition}")
            return Decision.Ok(listOf(ConditionRemoved(cmd.entityId, cmd.condition)))
        }

        is Defend -> {
            val combat = state.combat ?: return no("não há combate ativo")
            if (combat.current != cmd.entityId) return no("não é o turno de ${cmd.entityId}")
            val ent = entity(cmd.entityId) ?: return no("entidade inexistente: ${cmd.entityId}")
            if (!ent.alive) return no("${ent.name} está morto")
            if (cmd.entityId in combat.defending) return no("${ent.name} já está em postura defensiva")
            if (config.defendBonus <= 0) return no("o pacote não define bônus positivo para defender")
            return Decision.Ok(listOf(CombatantDefended(cmd.entityId)))
        }

        is StartCombat -> {
            if (state.combat != null) return no("já existe um combate ativo")
            if (cmd.order.isEmpty()) return no("combate sem participantes")
            if (cmd.order.toSet().size != cmd.order.size) return no("participante repetido na iniciativa")
            for (id in cmd.order) {
                val ent = entity(id) ?: return no("entidade inexistente: $id")
                if (!ent.alive) return no("${ent.name} está morto e não pode entrar no combate")
            }
            return Decision.Ok(listOf(CombatStarted(cmd.order)))
        }

        NextTurn -> {
            val c = state.combat ?: return no("não há combate ativo")
            val n = c.order.size
            for (step in 1..n) {
                val idx = (c.turnIndex + step) % n
                if (entity(c.order[idx])?.alive == true) {
                    val wrapped = c.turnIndex + step >= n
                    val events = mutableListOf<Event>(TurnAdvanced(idx, if (wrapped) c.round + 1 else c.round))
                    if (wrapped) {
                        events += EffectsRoundEnded
                        var tickState = state
                        for ((entityId, conditions) in state.conditionStates) {
                            for ((condition, effect) in conditions) {
                                val ent = tickState.entities[entityId] ?: continue
                                if (!ent.alive) continue
                                val resource = ent.resources[effect.damageResource]
                                if (resource == null && effect.dealsDamage) continue
                                val tickAmount = resource?.let { effect.tickDamage(it.max) } ?: 0
                                val newValue = resource?.let { maxOf(0, it.current - tickAmount) }
                                val remaining = effect.remainingRounds?.let { maxOf(0, it - 1) }
                                val tick =
                                    ConditionTicked(
                                        entityId,
                                        condition,
                                        remaining,
                                        effect.damageResource.takeIf { resource != null },
                                        newValue,
                                        if (resource == null || newValue == null) 0 else resource.current - newValue,
                                    )
                                events += tick
                                tickState = tickState.apply(tick)
                                if (resource != null && newValue == 0 && config.deathResource == effect.damageResource) {
                                    config.zeroEvent(ent, tickAmount, cause = "$CAUSE_CONDITION_PREFIX$condition")?.let { death ->
                                        events += death
                                        tickState = tickState.apply(death)
                                    }
                                }
                            }
                        }
                        val activeCombat = tickState.combat
                        if (activeCombat != null) {
                            val aliveKinds =
                                activeCombat.order
                                    .mapNotNull { tickState.entities[it]?.takeIf(Entity::alive)?.kind }
                                    .distinct()
                            val combatKinds =
                                activeCombat.order
                                    .mapNotNull { state.entities[it]?.kind }
                                    .distinct()
                            if (combatKinds.size >= 2 && aliveKinds.size < 2) {
                                events += combatEndEvents(tickState)
                            } else if (tickState.entities[activeCombat.current]?.alive != true) {
                                // Uma condição pode derrubar o combatente cujo turno acabou de começar.
                                // Avança para o próximo vivo sem abrir outra rodada nem deixar o combate preso.
                                val next =
                                    (1..activeCombat.order.size)
                                        .map { step -> (activeCombat.turnIndex + step) % activeCombat.order.size }
                                        .firstOrNull { tickState.entities[activeCombat.order[it]]?.alive == true }
                                if (next != null) {
                                    val skipDeadTurn = TurnAdvanced(next, activeCombat.round)
                                    events += skipDeadTurn
                                    tickState = tickState.apply(skipDeadTurn)
                                } else {
                                    events += combatEndEvents(tickState)
                                }
                            }
                        }
                    }
                    return Decision.Ok(events)
                }
            }
            return no("ninguém vivo no combate")
        }

        EndCombat ->
            return if (state.combat == null) no("não há combate ativo") else Decision.Ok(combatEndEvents(state))

        is RecordNpcSocialInteraction -> {
            val record = cmd.record
            val npc = entity(record.npcId) ?: return no("NPC inexistente: ${record.npcId}")
            val hero = entity(record.heroId) ?: return no("herói inexistente: ${record.heroId}")
            if (npc.kind != EntityKind.NPC || !npc.alive) return no("interação exige NPC vivo")
            if (hero.kind != EntityKind.PLAYER || !hero.alive) return no("interação exige herói vivo")
            if (record.key.isBlank() || record.key.length > 360 || record.key != record.key.trim()) return no("chave de interação inválida")
            val expectedKey = npcSocialInteractionKey(record.npcId, record.heroId, record.interactionId)
            if (record.key != expectedKey) return no("chave de interação não corresponde aos participantes")
            if (record.key in state.npcSocialInteractions) return no("interação já resolvida: ${record.key}")
            if (record.interactionId.isBlank() || record.interactionId.length > 180 || record.interactionId != record.interactionId.trim()) {
                return no("id da interação inválido")
            }
            if (record.kind.isBlank() || record.kind.length > 60 || record.kind != record.kind.trim()) {
                return no(
                    "tipo de interação inválido",
                )
            }
            if (record.placeId != state.currentPlaceId || record.placeId !in state.places) {
                return no(
                    "local da interação não é o local atual",
                )
            }
            if (state.npcDossiers[record.npcId]?.presentPlaceId != record.placeId) {
                return no(
                    "NPC não está marcado como presente neste local",
                )
            }
            return Decision.Ok(listOf(NpcSocialInteractionRecorded(record)))
        }

        is SetNpcDossier -> {
            val dossier = cmd.dossier
            val npc = entity(dossier.npcId) ?: return no("NPC inexistente: ${dossier.npcId}")
            if (npc.kind != EntityKind.NPC) return no("dossiê privado só pode pertencer a NPC")
            if (dossier.npcId.isBlank() || dossier.npcId.length > 80) return no("dossiê exige id de NPC válido")
            if (dossier.personality.length > 2000) return no("personalidade do NPC excede 2000 caracteres")
            if (dossier.age !in 0..1000) return no("idade do NPC deve ficar entre 0 e 1000 anos")
            if (dossier.identity.length > 300 || dossier.sex.length > 30 || dossier.longevityClass.length > 40) {
                return no("identidade, sexo ou classe de longevidade do NPC longos demais")
            }
            if (dossier.publicInfo.size > 10 || dossier.publicInfo.any { it.isBlank() || it.length > 300 }) {
                return no("informação pública do NPC aceita até 10 itens de até 300 caracteres")
            }
            if (dossier.goals.size > 30 || dossier.motivations.size > 30 ||
                (dossier.goals + dossier.motivations).any { it.isBlank() || it.length > 300 }
            ) {
                return no("objetivos e motivações aceitam até 30 itens de até 300 caracteres")
            }
            if (dossier.relations.size > 50 ||
                dossier.relations.any { (id, relation) ->
                    id.isBlank() || id.length > 80 || relation.isBlank() || relation.length > 300
                }
            ) {
                return no("relações do NPC inválidas")
            }
            if (dossier.secrets.size > 50 ||
                dossier.secrets.any {
                    it.id.isBlank() || it.id.length > 80 || it.text.isBlank() || it.text.length > 1000
                }
            ) {
                return no("segredos aceitam até 50 itens, id de até 80 e texto de até 1000 caracteres")
            }
            if (dossier.secrets.map { it.id }.distinct().size != dossier.secrets.size) return no("id de segredo repetido")
            val structuredProblems = dossier.structuredDataProblems()
            if (structuredProblems.isNotEmpty()) return no(structuredProblems.joinToString("; "))
            if (dossier.presentPlaceId != null && dossier.presentPlaceId !in state.places) {
                return no("local de presença do NPC não existe: ${dossier.presentPlaceId}")
            }
            dossier.knowledge.forEach { reference ->
                if (reference.factKey !in state.facts) return no("fato referenciado pelo NPC não existe: ${reference.factKey}")
                if (reference.placeId != null && reference.placeId !in state.places) {
                    return no("local referenciado pelo conhecimento do NPC não existe: ${reference.placeId}")
                }
            }
            return Decision.Ok(listOf(NpcDossierStored(dossier)))
        }

        is RegisterTradeMarket -> {
            val market = cmd.market
            if (market.id.isBlank() || market.id.length > 80 || market.id != market.id.trim()) return no("mercado exige ID válido")
            if (market.placeId.isBlank() || market.placeId.length > 80 || market.placeId != market.placeId.trim()) {
                return no(
                    "mercado exige ID de local válido",
                )
            }
            if (market.id in state.tradeMarkets) return no("mercado já existe: ${market.id}")
            if (market.placeId !in state.places) return no("local do mercado não existe: ${market.placeId}")
            return Decision.Ok(listOf(TradeMarketRegistered(market)))
        }

        is RegisterNpcVendor -> {
            val vendor = cmd.vendor
            if (vendor.id.isBlank() || vendor.id.length > 80 || vendor.id != vendor.id.trim()) return no("vendedor exige ID válido")
            if (vendor.id in state.npcVendors) return no("vendedor já existe: ${vendor.id}")
            val npc = entity(vendor.npcId) ?: return no("NPC do vendedor não existe: ${vendor.npcId}")
            if (npc.kind != EntityKind.NPC) return no("vendedor deve referenciar um NPC")
            if (vendor.marketId !in state.tradeMarkets) return no("mercado do vendedor não existe: ${vendor.marketId}")
            return Decision.Ok(listOf(NpcVendorRegistered(vendor)))
        }

        is RegisterTradeOffer -> {
            val offer = cmd.offer
            if (offer.id.isBlank() || offer.id.length > 80 || offer.id != offer.id.trim()) return no("oferta exige ID válido")
            if (offer.id in state.tradeOffers) return no("oferta já existe: ${offer.id}")
            if (offer.vendorId !in state.npcVendors) return no("vendedor da oferta não existe: ${offer.vendorId}")
            if (offer.itemId.isBlank() || offer.itemId.length > 100 || offer.itemId != offer.itemId.trim()) {
                return no(
                    "oferta exige ID de item válido",
                )
            }
            if (offer.itemId !in config.tradeItemIds) return no("item da oferta não existe no pacote ativo: ${offer.itemId}")
            if (offer.initialStock != null && offer.initialStock < 0) return no("estoque inicial não pode ser negativo")
            return Decision.Ok(listOf(TradeOfferRegistered(offer)))
        }

        is DecreaseTradeOfferStock -> {
            val offer = state.tradeOffers[cmd.offerId] ?: return no("oferta inexistente: ${cmd.offerId}")
            val current = offer.remainingStock ?: return no("estoque da oferta é desconhecido")
            if (cmd.quantity !in 1..999) return no("quantidade de compra inválida")
            if (cmd.expectedStock != current) return no("estoque da oferta mudou; atualize a loja")
            if (cmd.quantity > current) return no("estoque insuficiente")
            return Decision.Ok(listOf(TradeOfferStockChanged(offer.id, current - cmd.quantity)))
        }

        is RegisterTradeService -> {
            val service = cmd.service
            if (service.id.isBlank() || service.id.length > 80 || service.id != service.id.trim()) return no("serviço exige ID válido")
            if (service.id in state.tradeServices) return no("serviço já existe: ${service.id}")
            if (service.vendorId !in state.npcVendors) return no("vendedor do serviço não existe: ${service.vendorId}")
            val problems = service.referenceProblems()
            if (problems.isNotEmpty()) return no(problems.joinToString("; "))
            if (service.price == null || service.price < 0) return no("serviço exige preço explícito não negativo")
            service.recipeId?.let {
                if (it !in config.tradeRecipeIds) return no("receita do serviço não existe no pacote ativo: $it")
                if (it !in config.tradeRepairRecipeIds) return no("receita do serviço não é uma operação de reparo contratável: $it")
            }
            if (service.actionItemId != null && (service.actionId == null || service.actionId !in config.tradeItemActions[service.actionItemId].orEmpty())) {
                return no("ação de serviço não existe para o item no pacote ativo: ${service.actionItemId}/${service.actionId}")
            }
            return Decision.Ok(listOf(TradeServiceRegistered(service)))
        }

        is SetAmbientacao -> {
            val a = cmd.ambientacao
            if (a.id.isBlank() || a.campaignId.isBlank() || a.name.isBlank()) return no("ambientação exige id, campanha e nome")
            return Decision.Ok(listOf(AmbientacaoSet(a)))
        }
        is SetCampaignStyle -> {
            if (cmd.style.contentLimits.size > 50 || cmd.style.contentLimits.any { it.isBlank() || it.length > 300 }) {
                return no("limites de conteúdo inválidos")
            }
            if (cmd.style.difficultyParams.values.any { !it.isFinite() || it !in 0.0..10.0 }) {
                return no("parâmetros de dificuldade fora do intervalo 0..10")
            }
            return Decision.Ok(listOf(CampaignStyleSet(cmd.style)))
        }
        is SetSourceMode -> {
            if (state.sourceMode == cmd.mode) return no("a campanha já está nesse modo de fonte")
            return Decision.Ok(listOf(SourceModeSet(cmd.mode)))
        }
        is AddPlace -> {
            val p = cmd.place
            if (p.id.isBlank() || p.id.length > 80 || p.name.isBlank()) return no("local exige id válido e nome")
            if (p.name.length > 120) return no("nome do local excede 120 caracteres")
            if (p.description.length > 2000) return no("descrição do local excede 2000 caracteres")
            if (p.secret.length > 2000) return no("segredo do local excede 2000 caracteres")
            if (state.places.size >= 200) return no("limite de 200 locais por campanha atingido")
            if (state.places.containsKey(p.id)) return no("local já existe: ${p.id}")
            return Decision.Ok(listOf(PlaceAdded(p)))
        }
        is ConnectPlaces -> {
            if (cmd.fromId == cmd.toId) return no("um local não pode ligar a si mesmo")
            if (cmd.fromId !in state.places) return no("local inexistente: ${cmd.fromId}")
            if (cmd.toId !in state.places) return no("local inexistente: ${cmd.toId}")
            if (cmd.toId in state.placeLinks[cmd.fromId].orEmpty()) return no("passagem já existe")
            if (state.placeLinks[cmd.fromId].orEmpty().size >= 20 || state.placeLinks[cmd.toId].orEmpty().size >= 20) {
                return no("cada local pode ter no máximo 20 passagens")
            }
            return Decision.Ok(listOf(PlacesConnected(cmd.fromId, cmd.toId)))
        }
        is DiscoverPlace -> {
            if (cmd.id !in state.places) return no("local inexistente: ${cmd.id}")
            if (cmd.id in state.knownPlaces) return no("local já descoberto: ${cmd.id}")
            if (state.currentPlaceId != null) {
                val reachableFromKnown =
                    state.knownPlaces.any { known ->
                        cmd.id in state.placeLinks[known].orEmpty()
                    }
                if (!reachableFromKnown) return no("local não conectado a nenhuma área já descoberta")
            }
            return Decision.Ok(listOf(PlaceDiscovered(cmd.id)))
        }
        is MoveToPlace -> {
            if (cmd.id !in state.knownPlaces) return no("não é possível viajar para um local desconhecido")
            val current = state.currentPlaceId ?: return no("a campanha ainda não tem local atual")
            if (cmd.id !in state.placeLinks[current].orEmpty()) return no("não existe passagem conhecida direta para esse local")
            // A viagem avança automaticamente os relógios de agenda configurados para deslocamento.
            // Calcula cada evento a partir do estado atual e não emite avanços para relógios já completos.
            val travelTicks =
                state.travelClocks().mapNotNull { clock ->
                    val next = minOf(clock.segments, clock.filled + clock.moveTick)
                    if (next == clock.filled) null else ClockAdvanced(clock.id, next, next - clock.filled)
                }
            return Decision.Ok(listOf(PlayerMovedToPlace(cmd.id)) + travelTicks)
        }
        is ProposeRuleAddition -> {
            val rule = cmd.rule
            if (rule.id.isBlank() || rule.id.length > 80 || rule.name.isBlank() || rule.name.length > 120 ||
                rule.description.isBlank() || rule.description.length > 2000
            ) {
                return no("adaptação exige id, nome e descrição dentro dos limites")
            }
            if (rule.origin != RuleOrigin.ADAPTACAO) return no("regra adicional deve ser marcada como adaptação")
            if (rule.approved) return no("a IA não pode propor uma adaptação já aprovada")
            if (state.additionalRules.containsKey(rule.id)) return no("adaptação já existe: ${rule.id}")
            if (rule.effects.isEmpty()) return no("adaptação sem efeito mecânico explícito")
            if (rule.effects.size > 30 || rule.effects.keys.any { it.isBlank() || it.length > 80 } ||
                rule.effects.values.any { it !in -5..5 }
            ) {
                return no("efeitos da adaptação inválidos; máximo 30 escopos e bônus de -5 a +5")
            }
            if (rule.limit.isBlank() || rule.limit.length > 500) {
                return no(
                    "adaptação precisa declarar custo ou limite de até 500 caracteres",
                )
            }
            return Decision.Ok(listOf(AdditionalRuleProposed(rule)))
        }
        is ApproveRuleAddition -> {
            val rule = state.additionalRules[cmd.id] ?: return no("adaptação inexistente: ${cmd.id}")
            if (rule.approved) return no("adaptação já aprovada: ${cmd.id}")
            return Decision.Ok(listOf(AdditionalRuleApproved(cmd.id)))
        }
        is RejectRuleAddition -> {
            val rule = state.additionalRules[cmd.id] ?: return no("adaptação inexistente: ${cmd.id}")
            if (rule.approved) return no("adaptação aprovada não pode ser descartada como pendente")
            return Decision.Ok(listOf(AdditionalRuleRejected(cmd.id)))
        }

        is AdvanceLegend -> {
            val (events, reason) = Legends.advance(state, cmd.id)
            return if (reason != null) no(reason) else Decision.Ok(events)
        }

        is RecordFact ->
            return if (cmd.key.isBlank()) no("chave vazia") else Decision.Ok(listOf(FactRecorded(cmd.key, cmd.value)))

        is NoteMemory -> {
            val text = cmd.text.trim()
            if (text.isEmpty()) return no("nota vazia")
            if (text.length > MEMORY_NOTE_MAX_CHARS) return no("nota acima de $MEMORY_NOTE_MAX_CHARS caracteres")
            val isNpc = state.entities[cmd.subjectId]?.kind == EntityKind.NPC
            if (!isNpc && cmd.subjectId !in state.places) return no("assunto inexistente (só NPC ou lugar): ${cmd.subjectId}")
            if (state.memories[cmd.subjectId]?.lastOrNull() == text) return no("nota repetida")
            val updated = state.memories[cmd.subjectId].orEmpty() + text
            val events =
                buildList {
                    add(MemoryNoted(cmd.subjectId, text))
                    val compacted = MemoryRollup.compact(updated)
                    if (compacted != updated) add(MemoryRolledUp(cmd.subjectId, compacted))
                }
            return Decision.Ok(events)
        }
    }
}
