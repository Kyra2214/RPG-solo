package dev.rpgsolo.engine

import kotlinx.serialization.Serializable

@Serializable
enum class EntityKind { PLAYER, NPC }

/** Modo de morte da campanha (M-04). PERMADEATH: recurso de morte em 0 mata. DOWNED: o jogador cai antes de morrer. */
@Serializable
enum class DeathMode { PERMADEATH, DOWNED }

@Serializable
data class Resource(val current: Int, val max: Int) {
    init {
        require(max >= 0) { "max negativo" }
        require(current in 0..max) { "current fora de 0..max" }
    }
}

@Serializable
data class AppliedCurseState(
    val curseId: String,
    val sourceId: String,
    val remainingRounds: Int? = null,
) {
    init {
        require(curseId.isNotBlank()) { "maldição aplicada exige id" }
        require(sourceId.isNotBlank()) { "maldição aplicada exige origem" }
        require(remainingRounds == null || remainingRounds > 0) { "duração de maldição aplicada inválida" }
    }
}

/** Entidade genérica (jogador ou NPC). Os nomes de atributos/recursos vêm do pacote de regras. */
@Serializable
data class Entity(
    val id: String,
    val name: String,
    val kind: EntityKind,
    val stats: Map<String, Int> = emptyMap(),
    val resources: Map<String, Resource> = emptyMap(),
    /** MU-02.6: escudo; absorve dano antes do recurso de vida, exceto de ataques que ignoram defesa. */
    val shield: Int = 0,
    val alive: Boolean = true,
    /** M-04: caído (vivo, com o recurso de morte em 0). Só ocorre com [DeathMode.DOWNED] e em PLAYER. */
    val downed: Boolean = false,
    /** M-04: falhas em testes de sobrevivência desde que caiu. */
    val deathFailures: Int = 0,
    val xp: Int = 0,
    val level: Int = 1,
    /** Pontos por perícia; ids e limites vêm do pacote de regras. */
    val skills: Map<String, Int> = emptyMap(),
    /** Conceito e traços de NPCs são privados para a interface; usados pelo mestre e pelo motor. */
    val concept: String = "",
    val traits: List<String> = emptyList(),
    /** false = ficha criada sem pacote de regras para validação. */
    val rulesValidated: Boolean = true,
    /** Pontos de evolução não gastos, concedidos pelo pacote ao subir de nível. */
    val advancementPoints: Int = 0,
    /** MU-05.2: reserva de pontos de status (sem teto), separada da de habilidade. */
    val statPoints: Int = 0,
    /** MU-05.2: reserva de pontos de habilidade; o gasto entra em MU-06.3. */
    val abilityPoints: Int = 0,
    /** MU-06.2: perícias com o nível 2 liberado (por missão, em níveis-chave). */
    val masteredSkills: Set<String> = emptySet(),
    /** Níveis (múltiplos de skillTrialEvery) cuja prova de perícia já deu o ponto. Perícia só ganha ponto assim. */
    val skillTrialsClaimed: Set<Int> = emptySet(),
    /** MU-06.3: habilidades aprendidas com pontos de habilidade. */
    val abilities: Set<String> = emptySet(),
    /** MU-07.2: magias aprendidas; cada uma ocupa um slot (aquisição em MU-07.3). */
    val spells: Set<String> = emptySet(),
    /** IDs e níveis das habilidades da nova árvore de progressão, persistidos no estado canônico. */
    val skillTreeLevels: Map<String, Int> = emptyMap(),
    /** Pontos efetivamente investidos por habilidade; usados para um reset sem gerar pontos extras. */
    val skillTreeInvestments: Map<String, Int> = emptyMap(),
    /** Habilidades básicas gratuitas de origem, preservadas em nível 1 durante o reset. */
    val freeSkillIds: Set<String> = emptySet(),
    /** Marca a distribuição única dos 12 pontos iniciais do novo sistema. */
    val initialBuildAllocated: Boolean = false,
    /** Árvore de habilidades: os pontos iniciais de habilidade já foram concedidos (independe do status). */
    val initialAbilityGranted: Boolean = false,
    /** Maldições aplicadas durante a aventura, distintas da identidade Classe de Malditos. */
    val appliedCurses: Map<String, AppliedCurseState> = emptyMap(),
    /** Recompensas de pergaminhos já resgatadas, para impedir duplicação por missão. */
    val claimedQuestRewards: Set<String> = emptySet(),
    /** Árvores e afinidade persistidas para que jogador e IA usem o mesmo loadout. */
    val skillTreeTreeIds: Set<String> = emptySet(),
    val skillTreeClassOrder: List<String> = emptyList(),
    val skillTreeElement: String = "",
    /** RV-01: categoria de ameaça do NPC (nome de `ThreatCategory`); dados antigos assumem COMUM. */
    val threat: String = "COMUM",
)

/** MU-07.2: slots de magia de uma entidade: [total] pelos níveis-chave alcançados, [used] por magias aprendidas. */
data class SpellSlots(val total: Int, val used: Int) {
    val free: Int get() = (total - used).coerceAtLeast(0)
}

/** Estado canônico da campanha. Só muda aplicando eventos (ver [apply]). */
@Serializable
data class GameState(
    val entities: Map<String, Entity> = emptyMap(),
    /** dono -> (item -> quantidade) */
    val inventory: Map<String, Map<String, Int>> = emptyMap(),
    /** dono -> (slot -> item); equipar não remove o item do inventário. */
    val equipped: Map<String, Map<String, String>> = emptyMap(),
    val facts: Map<String, String> = emptyMap(),
    /** O que o jogador descobriu (2.2.3). Chave -> conhecimento. */
    val knowledge: Map<String, Knowledge> = emptyMap(),
    /** Promessas registradas por NPCs (2.2.4). Id -> promessa. */
    val promises: Map<String, Promise> = emptyMap(),
    /** "de>para" -> relação de -100 a 100 (8.2.2). Sem entrada = 0 (neutra). */
    val relations: Map<String, Int> = emptyMap(),
    /** Relógios de agenda (8.2.3). */
    val clocks: Map<String, Clock> = emptyMap(),
    /** entidade -> condições ativas (ex.: "envenenado"). */
    val conditions: Map<String, Set<String>> = emptyMap(),
    /** entidade -> condição -> duração e efeitos mecânicos. */
    val conditionStates: Map<String, Map<String, ConditionState>> = emptyMap(),
    /** null = fora de combate. */
    val combat: CombatState? = null,
    val eventCount: Int = 0,
    /** Dossiês privados e event-sourced de NPCs; a interface do jogador nunca os exibe diretamente. */
    val npcDossiers: Map<String, NpcDossier> = emptyMap(),
    /** PF-07.3.2: interações sociais já resolvidas, para impedir reaplicação do mesmo efeito. */
    val npcSocialInteractions: Map<String, NpcSocialInteractionRecord> = emptyMap(),
    /** PF-07.1.2: mercados, vendedores, ofertas e serviços só entram por declarações explícitas. */
    val tradeMarkets: Map<String, TradeMarket> = emptyMap(),
    val npcVendors: Map<String, NpcVendor> = emptyMap(),
    val tradeOffers: Map<String, TradeOffer> = emptyMap(),
    val tradeServices: Map<String, TradeService> = emptyMap(),
    /** Regras adicionais propostas pela IA; efeitos só entram na mecânica após aprovação explícita. */
    val additionalRules: Map<String, RegraAdicional> = emptyMap(),
    /** Ambientação é independente da ficha e persistida no log da campanha. */
    val ambientacao: Ambientacao? = null,
    /** Mapa textual event-sourced: segredos ficam no estado privado, não na visão do jogador. */
    val places: Map<String, Place> = emptyMap(),
    val placeLinks: Map<String, Set<String>> = emptyMap(),
    val knownPlaces: Set<String> = emptySet(),
    val currentPlaceId: String? = null,
    /** Preferências e limites de conteúdo persistidos separadamente das regras mecânicas. */
    val campaignStyle: CampaignStyle? = null,
    /** DC-05.2: modo do documento-fonte (null = campanha sem documento). */
    val sourceMode: SourceMode? = null,
    /** entidade -> traço -> usos já gastos desde o último zeramento (M-01). Sem entrada = nenhum uso. */
    val traitUses: Map<String, Map<String, Int>> = emptyMap(),
    /** N-18: dia da campanha; avança no descanso e por [AdvanceDays]. */
    val day: Int = 0,
    /** N-18: pergaminhos de elemento ativos: dono -> (slot -> encantamento temporário). */
    val scrollEnchants: Map<String, Map<String, ScrollEnchant>> = emptyMap(),
    /** N-36: marcas de Tatuador por dono, na ordem em que foram feitas; dados antigos assumem vazio. */
    val tattoos: Map<String, List<Tattoo>> = emptyMap(),
    /** N-33.4: gemas engastadas por dono e slot; dados antigos assumem vazio. */
    val gems: Map<String, Map<String, SocketedGems>> = emptyMap(),
    /** I-02.1: NPC/lugar -> notas do que importa lembrar (as mais recentes, até [MEMORY_NOTES_PER_SUBJECT]). */
    val memories: Map<String, List<String>> = emptyMap(),
    /** MU-06.3: entidade -> efeitos temporários de habilidades, com duração em rodadas gravada. */
    val activeEffects: Map<String, List<ActiveEffect>> = emptyMap(),
    /** MU-02.5: entidade -> rodadas restantes de recarga do "ignorar defesa"; some ao chegar a 0. */
    val ignoreCooldowns: Map<String, Int> = emptyMap(),
    /** N-32: animais adestrados (id da entidade NPC -> adestramento); dados antigos assumem vazio. */
    val companions: Map<String, CompanionState> = emptyMap(),
    /** N-33.2: última semana ([Kennel.weekOf]) já liquidada no criadouro; null até o primeiro animal ser adestrado. */
    val kennelWeek: Int? = null,
    /** M-04: motivo do fim da campanha (game over); null = em andamento. Encerrada, o motor recusa novos comandos. */
    val endedReason: String? = null,
    /** LG-01: legado de cada herói morto (id do herói -> legado); renascer apaga. Dados antigos assumem vazio. */
    val legacies: Map<String, HeroLegacy> = emptyMap(),
    /** RV-01: NPCs que terminaram o combate vivos (poupado, fugiu, humilhado); id do NPC -> registro. */
    val defeats: Map<String, DefeatRecord> = emptyMap(),
    /** MP-01: marcos estruturados (id -> marco); dados antigos assumem vazio. */
    val milestones: Map<String, Milestone> = emptyMap(),
    /** MP-07: fama por região ou facção (alcance e disposição). */
    val fame: Map<String, RegionFame> = emptyMap(),
    /** MP-07: rumores em circulação (id -> rumor). */
    val rumors: Map<String, Rumor> = emptyMap(),
    /** MP-06: procurados (id -> registro) e relíquias (id -> relíquia). */
    val wanted: Map<String, WantedRecord> = emptyMap(),
    val relics: Map<String, Relic> = emptyMap(),
)

const val MEMORY_NOTES_PER_SUBJECT = 5
const val MEMORY_NOTE_MAX_CHARS = 200

@Serializable
data class Promise(val id: String, val npcId: String, val text: String, val kept: Boolean = false)

/** Conhecimento descoberto pelo jogador; crenças podem ser falsas e preservam sua fonte. */
@Serializable
data class Knowledge(val key: String, val text: String, val source: String, val believed: Boolean = false)

/** Efeito mecânico de uma condição ativa; null em [remainingRounds] significa duração indefinida. */
@Serializable
data class ConditionState(
    val remainingRounds: Int?,
    val damagePerRound: Int = 0,
    val damageResource: String = "hp",
    /** N-08: dano por rodada em % do máximo do recurso (1–100, arredondado para cima, mínimo 1). 0 = usa [damagePerRound] fixo. */
    val damagePercent: Int = 0,
) {
    init {
        require(remainingRounds == null || remainingRounds > 0) { "duração de condição inválida" }
        require(damagePerRound >= 0) { "dano de condição negativo" }
        require(damagePercent in 0..100) { "percentual de dano de condição fora de 0..100" }
        require(damageResource.isNotBlank()) { "recurso de condição vazio" }
    }

    val dealsDamage: Boolean get() = damagePerRound > 0 || damagePercent > 0

    /** Dano deste tique para um recurso de máximo [resourceMax]. */
    fun tickDamage(resourceMax: Int): Int = if (damagePercent > 0) maxOf(1, (resourceMax * damagePercent + 99) / 100) else damagePerRound
}

/** [order] já vem decidido (iniciativa rolada pelo motor). */
@Serializable
data class CombatState(
    val order: List<String>,
    val round: Int = 1,
    val turnIndex: Int = 0,
    /** Entidades protegidas contra o próximo ataque recebido. */
    val defending: Set<String> = emptySet(),
) {
    val current: String get() = order[turnIndex]
}

/** Relógio de agenda com preenchimento validado pelo motor. */
@Serializable
data class Clock(
    val id: String,
    val name: String,
    val segments: Int,
    val filled: Int = 0,
    /** Pista pública opcional, revelada somente quando o relógio termina; nome e contagem seguem privados. */
    val publicClue: String = "",
    /** Casas que o relógio avança sozinho a cada descanso do jogador (M-07); 0 = só avança por proposta validada. */
    val restTick: Int = 0,
    /** Casas que o relógio avança sozinhas a cada viagem do jogador para outro local (M-07); 0 = não avança. */
    val moveTick: Int = 0,
    /** Casas que o relógio avança sozinhas ao encerrar um capítulo (M-07); 0 = não avança. */
    val chapterTick: Int = 0,
    /** Pista pública opcional de meio caminho (M-07): revelada ao preenchimento cruzar a metade das casas; vazia = sem pista. */
    val midClue: String = "",
    /** Consequência privada (M-07): orientação ao mestre para quando o relógio completar; nunca vai ao jogador pelo app. */
    val consequence: String = "",
    /** Casas que o relógio avança automaticamente quando um combate termina; 0 = não avança. */
    val combatTick: Int = 0,
    /** Casas que o relógio avança quando uma missão é encerrada; 0 = não avança. */
    val questTick: Int = 0,
) {
    init {
        require(id.isNotBlank() && id.length <= 80) { "id de relógio inválido" }
        require(name.isNotBlank() && name.length <= 120) { "nome de relógio inválido" }
        require(segments in 2..12) { "relógio precisa de 2 a 12 casas" }
        require(filled in 0..segments) { "preenchimento de relógio fora dos limites" }
        require(publicClue.length <= 500) { "pista pública excede 500 caracteres" }
        require(midClue.length <= 500) { "pista intermediária excede 500 caracteres" }
        require(consequence.length <= 500) { "consequência excede 500 caracteres" }
        require(restTick in 0..segments) { "avanço por descanso fora dos limites" }
        require(moveTick in 0..segments) { "avanço por viagem fora dos limites" }
        require(chapterTick in 0..segments) { "avanço por capítulo fora dos limites" }
        require(combatTick in 0..segments) { "avanço por combate fora dos limites" }
        require(questTick in 0..segments) { "avanço por missão fora dos limites" }
    }

    val full: Boolean get() = filled >= segments

    /** Preenchimento a partir do qual a pista intermediária é revelada (metade das casas, arredondada para cima). */
    val midpoint: Int get() = (segments + 1) / 2
}

/**
 * Conhecimento do jogador, com a fonte (pista, teste, conversa).
 * [believed] = true guarda informação falsa/incerta como "acreditada", nunca como verdade.
 */

/** Chave não ambígua para a relação direcional entre duas entidades. */
internal fun relationKey(
    fromId: String,
    toId: String,
): String = "$fromId\u0000$toId"

/** N-18: encantamento temporário de pergaminho em [itemId] (arma ou peito equipado); vale enquanto [GameState.day] < [expiresDay]. */
@Serializable
data class ScrollEnchant(val itemId: String, val element: ElementPath, val expiresDay: Int)
