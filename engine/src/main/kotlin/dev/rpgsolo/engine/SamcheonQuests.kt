package dev.rpgsolo.engine

import kotlin.random.Random

/** Tipo de missão Samcheon (Murim/Abismo Carmesim/Terras Feras). */
enum class SamcheonQuestKind { SECUNDARIA, PRINCIPAL, EXTRA, GERADA }

/** Lugar Samcheon instalado no mundo leve (30 lugares, 3 continentes). */
data class SamcheonPlace(
    val id: String,
    val name: String,
    val continent: String,
    val force: String,
    val identity: String,
)

/** Relógio nomeado Samcheon (17); missão gerada só nasce com o relógio ativo. */
data class SamcheonClock(val id: String, val name: String, val objective: String)

/** Catálogo completo de missões Samcheon, já parseado e validado. */
data class SamcheonCatalog(
    val places: List<SamcheonPlace>,
    val clocks: List<SamcheonClock>,
    val secondaries: List<WorldSideQuest>,
    val principals: List<WorldSideQuest>,
    val generated: List<WorldSideQuest>,
) {
    val all: List<WorldSideQuest> get() = secondaries + principals + generated

    fun byId(id: String): WorldSideQuest? = all.firstOrNull { it.id == id }

    fun kindOf(quest: WorldSideQuest): SamcheonQuestKind =
        when {
            quest.id.startsWith("mission.gerada-") -> SamcheonQuestKind.GERADA
            Regex("mission\\.murim-e\\d+").matches(quest.id) ->
                SamcheonQuestKind.EXTRA
            quest.id.startsWith("mission.") -> SamcheonQuestKind.PRINCIPAL
            else -> SamcheonQuestKind.SECUNDARIA
        }
}

/** Oferta decidida pelo motor; a IA só narra a cena e pede `request_quest` com [questId] exato. */
data class SamcheonOffer(
    val quest: WorldSideQuest,
    val kind: SamcheonQuestKind,
    val day: Int,
    val placeId: String,
) {
    val questId: String get() = SamcheonQuests.questId(quest, day)
}

/**
 * Missões Samcheon pelo caminho jogável existente (padrão Legacy/Rival):
 * motor decide oferta/pré-requisito/recompensa; IA narra; app registra no QuestLog.
 * Recusar/adiar/trocar de lado são fatos do estado (`samcheon.*`), sem travar campanha.
 */
object SamcheonQuests {
    const val WORLD_ID = "world.samcheon"
    const val WORLD_NAME = "Samcheon — Jianghu / Véu Carmesim / Terras Feras"
    const val ID_PREFIX = "samcheon:"
    const val MAX_QUEST_ID_CHARS = 96
    const val POSTPONE_DAYS = 3

    fun questId(
        quest: WorldSideQuest,
        day: Int,
    ): String =
        if (quest.repeatable.startsWith("cooldown:") || quest.repeatable == "sim") {
            "$ID_PREFIX${quest.id}:$day"
        } else {
            "$ID_PREFIX${quest.id}"
        }

    fun catalogIdOf(questLogId: String): String? =
        questLogId.takeIf { it.startsWith(ID_PREFIX) }
            ?.removePrefix(ID_PREFIX)
            ?.let { raw ->
                // repetível carrega :<dia> no fim; id de catálogo nunca termina em :<número>
                val cut = raw.lastIndexOf(':')
                if (cut > 0 && raw.substring(cut + 1).toIntOrNull() != null) raw.substring(0, cut) else raw
            }

    fun isSamcheonQuest(quest: Quest): Boolean = quest.id.startsWith(ID_PREFIX)

    fun xpOf(quest: WorldSideQuest): Int =
        quest.effects.split(';').firstNotNullOfOrNull { part ->
            part.trim().takeIf { it.startsWith("xp=") }?.substringAfter('=')?.toIntOrNull()
        } ?: 0

    fun xpCap(
        offer: SamcheonOffer,
        questXpCap: Int,
    ): Int = minOf(xpOf(offer.quest), questXpCap)

    /** Relógio ativo = existe, não completou e já avançou (ou fato samcheon.relogio.<id>=ativo). */
    fun clockActive(
        state: GameState,
        clockId: String,
    ): Boolean {
        if (state.facts["samcheon.relogio.$clockId"] == "ativo") return true
        val clock = state.clocks[clockId] ?: return false
        return clock.filled in 1 until clock.segments
    }

    fun conditionHolds(
        condition: String,
        state: GameState,
        player: Entity?,
        quests: List<Quest>,
    ): Boolean {
        if (condition.isBlank()) return true
        return condition.split(';').all { raw ->
            val part = raw.trim()
            val negated = part.startsWith("!")
            val body = part.removePrefix("!")
            val holds =
                when {
                    body.startsWith("nivel>=") -> (player?.level ?: 1) >= (body.substringAfter(">=").toIntOrNull() ?: Int.MAX_VALUE)
                    body.startsWith("nivel<=") -> (player?.level ?: 1) <= (body.substringAfter("<=").toIntOrNull() ?: 0)
                    body.startsWith("evento:") -> clockActive(state, body.substringAfter(':'))
                    body.startsWith("flag:") ->
                        state.facts["samcheon.flag.${body.substringAfter(':')}"] != null ||
                            state.facts[body.substringAfter(':')] != null
                    body.startsWith(
                        "item:",
                    ) -> player?.let { state.inventory[it.id]?.get(body.substringAfter(':')) ?: 0 }?.let { it > 0 } == true
                    body.startsWith("mapa:") -> body.substringAfter(':') in state.knownPlaces
                    body.startsWith("reputacao:") -> {
                        val bits = body.split(':')
                        val need = bits.getOrNull(2)?.removePrefix(">=")?.toIntOrNull() ?: 0
                        reputation(state, bits.getOrNull(1).orEmpty()) >= need
                    }
                    body.startsWith("secundaria:") ->
                        quests.any { catalogIdOf(it.id) == body.substringAfter(':') && it.status == QuestStatus.DONE }
                    body.startsWith("escolha:") -> state.facts["samcheon.escolha.${body.substringAfter(':')}"] != null
                    else -> false
                }
            if (negated) !holds else holds
        }
    }

    fun reputation(
        state: GameState,
        force: String,
    ): Int = state.facts["samcheon.reputacao.$force"]?.toIntOrNull() ?: 0

    private fun refusedOrPostponed(
        quest: WorldSideQuest,
        state: GameState,
    ): Boolean {
        if (state.facts["samcheon.recusada.${quest.id}"] != null) return true
        val postponedDay = state.facts["samcheon.adiada.${quest.id}"]?.toIntOrNull()
        if (postponedDay != null && state.day - postponedDay < POSTPONE_DAYS) return true
        val cooldown = quest.repeatable.removePrefix("cooldown:").toIntOrNull()
        if (cooldown != null) {
            val doneDay = state.facts["samcheon.concluida.${quest.id}"]?.toIntOrNull()
            if (doneDay != null && state.day - doneDay < cooldown) return true
        }
        return false
    }

    /**
     * Oferta determinística para o lugar atual. Prioridade: gerada por relógio ativo no lugar,
     * principal/extra elegível no lugar, secundária do lugar. No máximo uma Samcheon ativa.
     * Principal numerada é molde de posição: só aparece onde o jogador está, nunca teleporta.
     */
    fun offer(
        catalog: SamcheonCatalog,
        state: GameState,
        playerId: String?,
        quests: List<Quest>,
        seed: Long,
    ): SamcheonOffer? {
        if (state.endedReason != null) return null
        if (state.facts["mundo.id"] != WORLD_ID) return null
        val placeId = state.currentPlaceId ?: return null
        if (catalog.places.none { it.id == placeId }) return null
        if (quests.any { isSamcheonQuest(it) && it.status == QuestStatus.ACTIVE }) return null
        val player = playerId?.let { state.entities[it] }
        val doneOrFailed =
            quests.filter { isSamcheonQuest(it) && it.status != QuestStatus.ACTIVE }
                .mapNotNull { catalogIdOf(it.id) }.toSet()

        fun eligible(quest: WorldSideQuest): Boolean {
            if (quest.placeId != placeId) return false
            if (quest.id in doneOrFailed && quest.repeatable == "nao") return false
            if (refusedOrPostponed(quest, state)) return false
            if (quest.liveEvent.isNotBlank() && quest.liveEvent != "-") {
                val negated = quest.liveEvent.startsWith("!")
                val active = clockActive(state, quest.liveEvent.removePrefix("!"))
                if (active == negated) return false
            }
            return conditionHolds(quest.condition, state, player, quests)
        }
        val pools =
            listOf(
                catalog.generated.filter(::eligible),
                catalog.principals.filter(::eligible),
                catalog.secondaries.filter(::eligible),
            )
        val pool = pools.firstOrNull { it.isNotEmpty() } ?: return null
        val key = seed xor (state.day.toLong() shl 16) xor placeId.hashCode().toLong()
        val quest = pool[Random(key).nextInt(pool.size)]
        return SamcheonOffer(quest, catalog.kindOf(quest), state.day, placeId)
    }

    /** Instrução fechada ao mestre: cena-gatilho, sem quadro/lista, sem inventar recompensa. */
    fun masterInstruction(offer: SamcheonOffer): String {
        val q = offer.quest
        return buildString {
            append("MISSÃO SAMCHEON OFERECIDA PELO MOTOR (${offer.kind.name.lowercase()}, id exato \"${q.id}\"): ")
            append("apresente em cena, nunca como quadro/lista. Apresentador/arquétipo: ${q.archetype}; lugar-gatilho: ${q.triggerPlace}. ")
            append("Fala de abertura: \"${q.openingLine}\" História da oferta: ${q.offerStory} ")
            append("Texto: ${q.text} Objetivo fechado: ${q.objective} Gancho: ${q.hook}. ${q.offerStory} ")
            append("Recompensa do motor (não altere, não narre como recebida): ${rewardSummary(q.effects)}. ")
            append(
                "O jogador pode recusar, adiar, falhar ou trocar de lado; o mundo cobra dentro do mundo (face, dívida, relógio), sem travar a campanha. ",
            )
            append("Só se o jogador aceitar na cena, envie request_quest sozinho com \"samcheonQuestId\":\"${q.id}\", ")
            append(
                "title e objectives copiados do objetivo acima. Se recusar/adiar/trocar de lado, narre a consequência e registre record_fact ",
            )
            append(
                "samcheon.recusada.${q.id} / samcheon.adiada.${q.id} / samcheon.lado.${q.id} com o dia/força; não invente outra missão Samcheon.",
            )
        }
    }

    fun rewardSummary(effects: String): String {
        val parts =
            effects.split(';').mapNotNull { raw ->
                val part = raw.trim()
                when {
                    part.startsWith("xp=") -> "${part.substringAfter('=')} de experiência"
                    part.startsWith("pedra_espiritual=") ->
                        "${part.substringAfter('=')} pedra(s) espiritual(is) (moeda e recurso de cultivo: gastar é gastar progresso)"
                    part.startsWith("ouro=") -> "${part.substringAfter('=')} de ouro (troco de pousada)"
                    part.startsWith(
                        "conhecimento=",
                    ) -> "técnica/conhecimento ${part.substringAfter('=')} (com pré-requisito, energia e tempo)"
                    part.startsWith("reputacao:") -> {
                        val bits = part.split(':')
                        "face ${bits.getOrNull(2).orEmpty()} diante de ${bits.getOrNull(1).orEmpty()}"
                    }
                    part.startsWith("item=") -> "item ${part.substringAfter('=')}"
                    part.startsWith("mapa=") -> "rota/lugar ${part.substringAfter('=')}"
                    part.startsWith("flag:") -> "favor/dívida ${part.substringAfter(':')}"
                    else -> null
                }
            }
        return if (parts.isEmpty()) "face e favor da casa" else parts.joinToString(", ")
    }

    /**
     * Comandos de conclusão (efeitos não-XP; XP é pago pelo fluxo QuestLog existente).
     * Pedra espiritual vira item `pedra-espiritual`; reputação/face vira fato acumulativo por força;
     * técnica vira conhecimento até o módulo de habilidades existir.
     */
    fun completionCommands(
        quest: WorldSideQuest,
        state: GameState,
        playerId: String,
    ): List<Command> {
        val commands = mutableListOf<Command>()
        quest.effects.split(';').forEach { raw ->
            val part = raw.trim()
            when {
                part.startsWith("pedra_espiritual=") -> {
                    val qty = part.substringAfter('=').toIntOrNull() ?: 0
                    if (qty > 0) commands += AddItem(playerId, "pedra-espiritual", qty)
                }
                part.startsWith("item=") -> commands += AddItem(playerId, part.substringAfter('='))
                part.startsWith("ouro=") -> {
                    val qty = part.substringAfter('=').toIntOrNull() ?: 0
                    if (qty > 0) commands += AddItem(playerId, "ouro", qty)
                }
                part.startsWith("conhecimento=") -> {
                    val key = part.substringAfter('=')
                    commands +=
                        LearnKnowledge(
                            key,
                            "Técnica/conhecimento de Samcheon: $key. Aprender cobra energia espiritual, tempo e pré-requisito.",
                            "missao:${quest.id}",
                            believed = false,
                        )
                }
                part.startsWith("reputacao:") -> {
                    val bits = part.split(':')
                    val force = bits.getOrNull(1).orEmpty()
                    val delta = bits.getOrNull(2)?.toIntOrNull() ?: 0
                    if (force.isNotBlank() && delta != 0) {
                        commands += RecordFact("samcheon.reputacao.$force", (reputation(state, force) + delta).toString())
                    }
                }
                part.startsWith("mapa=") -> commands += DiscoverPlace(part.substringAfter('='))
                part.startsWith("flag:") -> commands += RecordFact("samcheon.flag.${part.substringAfter(':')}", state.day.toString())
                part.startsWith("xp=") -> Unit
                part.isBlank() -> Unit
                else -> throw IllegalArgumentException("efeito Samcheon desconhecido: $part")
            }
        }
        commands += RecordFact("samcheon.concluida.${quest.id}", state.day.toString())
        return commands
    }

    /** Comandos de recusa/adiamento/falha/troca de lado (consequência dentro do mundo). */
    fun refusalCommands(
        quest: WorldSideQuest,
        state: GameState,
    ): List<Command> = listOf(RecordFact("samcheon.recusada.${quest.id}", state.day.toString()))

    fun postponeCommands(
        quest: WorldSideQuest,
        state: GameState,
    ): List<Command> = listOf(RecordFact("samcheon.adiada.${quest.id}", state.day.toString()))

    fun failureCommands(
        quest: WorldSideQuest,
        state: GameState,
    ): List<Command> = listOf(RecordFact("samcheon.falhou.${quest.id}", state.day.toString()))

    fun sideSwitchCommands(
        quest: WorldSideQuest,
        state: GameState,
        newForce: String,
        oldForce: String?,
    ): List<Command> {
        val commands = mutableListOf<Command>(RecordFact("samcheon.lado.${quest.id}", newForce))
        commands += RecordFact("samcheon.reputacao.$newForce", (reputation(state, newForce) + 2).toString())
        if (!oldForce.isNullOrBlank() && oldForce != newForce) {
            commands += RecordFact("samcheon.reputacao.$oldForce", (reputation(state, oldForce) - 2).toString())
        }
        return commands
    }

    /** Instala o mundo leve Samcheon: 30 lugares conectados por continente/fronteira + 17 relógios. */
    fun install(
        session: CampaignSession,
        catalog: SamcheonCatalog,
    ): ExecResult {
        if (session.state.places.isNotEmpty() || session.state.currentPlaceId != null) {
            return ExecResult.Rejected("Samcheon só pode ser instalado numa campanha sem mapa prévio", 0)
        }
        val commands = mutableListOf<Command>()
        catalog.places.forEach { place ->
            commands +=
                AddPlace(
                    Place(
                        id = place.id,
                        name = place.name,
                        description = "${place.continent}. ${place.identity}",
                        secret = "Força dominante: ${place.force}. Missões nascem em cena-gatilho; salão de missões é lugar social, nunca quadro/lista.",
                    ),
                )
        }
        // Rotas: cadeia dentro de cada continente + fronteiras clássicas (Ponte de Ossos, Rio de Sangue, Três Marés).
        catalog.places.groupBy { it.continent }.values.forEach { places ->
            places.zipWithNext().forEach { (a, b) -> commands += ConnectPlaces(a.id, b.id) }
        }
        listOf(
            "city.bukmun" to "city.ponte-de-ossos",
            "city.namgang" to "city.vau-do-sangue",
            "city.haepo" to "city.porto-do-veu",
            "city.haepo" to "city.porto-da-mare-lenta",
            "city.mare-errante" to "city.porto-da-mare-lenta",
        ).forEach { (a, b) ->
            if (catalog.places.any { it.id == a } && catalog.places.any { it.id == b }) {
                commands += ConnectPlaces(a, b)
            }
        }
        // DiscoverPlace já define o lugar atual; MoveToPlace para o mesmo lugar seria rejeitado (sem auto-passagem).
        commands += DiscoverPlace("city.seonggeom")
        catalog.clocks.forEach { clock ->
            commands +=
                CreateClock(
                    id = clock.id,
                    name = clock.name.take(120),
                    segments = 6,
                    publicClue = "Preço, refugiado, ordem ou rumor anuncia a próxima onda antes de fechar.",
                    midClue = "A janela para escolher lado está estreitando.",
                    consequence = clock.objective.take(500),
                    questTick = 1,
                )
        }
        commands += RecordFact("mundo.id", WORLD_ID)
        commands += RecordFact("mundo.nome", WORLD_NAME)
        commands += RecordFact("mundo.origem", "preconfigurado")
        commands +=
            RecordFact(
                "samcheon.missoes",
                "secundarias=${catalog.secondaries.size};principais=${catalog.principals.size};geradas=${catalog.generated.size}",
            )
        return session.executeAll(commands)
    }
}
