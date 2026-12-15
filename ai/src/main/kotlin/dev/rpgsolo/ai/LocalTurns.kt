package dev.rpgsolo.ai

import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.Defend
import dev.rpgsolo.engine.Dice
import dev.rpgsolo.engine.ExecResult
import dev.rpgsolo.engine.MoveToPlace
import dev.rpgsolo.engine.NextTurn

/**
 * Onda 1 (turno comum = Porta 1): intenções claras com entidades/lugares conhecidos resolvem no motor,
 * sem narrador externo. Intenção ambígua ou desconhecida devolve null e segue para o narrador;
 * alvo conhecido mas impossível devolve recusa honesta, sem inventar e sem chamar API.
 * Os executores de ataque/fuga/compra vêm do app (pacote de regras); sem executor, recusa honesta.
 */
class LocalTurnResolver(
    private val attackExecutor: ((String) -> String?)? = null,
    private val fleeExecutor: (() -> String?)? = null,
    private val buyExecutor: ((String) -> LocalResult)? = null,
) {
    private var rolls = 0

    fun resolve(
        text: String,
        session: CampaignSession,
        playerId: String,
        sceneNpcIds: Set<String> = emptySet(),
    ): LocalResult? {
        val n = LocalActions.normalize(text)
        if (n.isBlank()) return null
        val state = session.state
        val words = n.split(' ').toSet()

        // Abrir mapa conhecido: só lugares descobertos; desconhecido continua escuro.
        if ("mapa" in words && (words.size <= 4 || words.any { it in setOf("abrir", "ver", "consultar", "mostrar", "olhar") })) {
            val known = state.knownPlaces.mapNotNull { state.places[it] }.sortedBy { it.name }
            if (known.isEmpty()) return LocalResult.Refused("Você ainda não conhece nenhum lugar para marcar no mapa.")
            val current = state.currentPlaceId?.let { state.places[it]?.name }
            val exits = state.currentPlaceId?.let { state.placeLinks[it].orEmpty() }
                ?.filter { it in state.knownPlaces }?.mapNotNull { state.places[it]?.name }?.sorted().orEmpty()
            return LocalResult.Done(
                buildString {
                    append("Mapa conhecido: ").append(known.joinToString { it.name }).append('.')
                    if (current != null) append(" Você está em $current.")
                    if (exits.isNotEmpty()) append(" Passagens conhecidas daqui: ").append(exits.joinToString()).append('.')
                },
            )
        }

        // Rolar dado solto: motor rola, sem consequência inventada.
        val diceMatch = Regex("""\b(?:rolar|rola|jogar|joga|lancar|lanca)\b.*\bd(\d{1,3})\b""").find(n)
        if (diceMatch != null || (words.any { it in setOf("rolar", "rola") } && "dado" in words)) {
            val sides = diceMatch?.groupValues?.get(1)?.toIntOrNull() ?: 20
            if (sides !in 2..1000) return LocalResult.Refused("Dado inválido: escolha entre d2 e d1000.")
            rolls++
            val result = Dice(session.engine.seed + session.eventCount * 1_000_003L + rolls * 97L).roll(1, sides)
            return LocalResult.Done("Você rola 1d$sides: ${result.dice.first()}.")
        }

        val combat = state.combat
        val opponents = combat?.order.orEmpty().filter { it != playerId }
            .mapNotNull { state.entities[it] }.filter { it.alive }

        // Atacar alvo conhecido do combate.
        if (words.any { it in setOf("atacar", "ataco", "bater", "golpear", "golpeio") }) {
            if (combat == null) return null // sem combate, pode ser narrativa/ameaça: o mestre decide a cena
            val target = opponents.firstOrNull { matchesName(n, it.name) }
                ?: opponents.singleOrNull()
                ?: return LocalResult.Refused("Atacar quem? Alvos no combate: ${opponents.joinToString { it.name }}.")
            val executor = attackExecutor ?: return null // sem executor do app, segue ao narrador
            val refusal = executor(target.id)
            return if (refusal == null) {
                LocalResult.Done("Você ataca ${target.name}. O resultado está no painel de combate.", changedState = true)
            } else {
                LocalResult.Refused(refusal)
            }
        }

        // Defender no próprio turno.
        if (words.any { it in setOf("defender", "defesa", "defendo", "bloquear", "bloqueio") } && combat != null) {
            return when (val r = session.executeAll(listOf(Defend(playerId), NextTurn))) {
                is ExecResult.Accepted ->
                    LocalResult.Done("Você assume postura defensiva e passa o turno.", changedState = true)
                is ExecResult.Rejected -> LocalResult.Refused(r.reason)
            }
        }

        // Fugir do combate.
        if (words.any { it in setOf("fugir", "fujo", "escapar", "escapo", "retirar") } && combat != null) {
            val executor = fleeExecutor ?: return null
            val message = executor()
            return if (message == null) {
                LocalResult.Done("Você tenta fugir.", changedState = true)
            } else {
                LocalResult.Done(message, changedState = true)
            }
        }

        // Comprar item de oferta conhecida (executor do app valida mercado, preço e estoque).
        if (words.any { it in setOf("comprar", "compro", "adquirir") }) {
            val query = n.substringAfter("comprar").substringAfter("compro").substringAfter("adquirir").trim()
                .removePrefix("o ").removePrefix("a ").removePrefix("um ").removePrefix("uma ")
            if (query.isBlank()) return LocalResult.Refused("Comprar o quê? Diga o item da oferta.")
            val executor = buyExecutor ?: return null
            return executor(query)
        }

        // Conversar com NPC conhecido presente: abre a conversa sem inventar fala nem fato.
        if (words.any { it in setOf("conversar", "falar", "falo", "perguntar", "pergunto", "cumprimentar") }) {
            val candidates = state.entities.values.filter { it.id != playerId && it.alive }
                .filter { sceneNpcIds.isEmpty() || it.id in sceneNpcIds || matchesName(n, it.name) }
            val npc = candidates.firstOrNull { matchesName(n, it.name) }
            if (npc != null) {
                val relation = state.relations.entries.firstOrNull { (k, _) ->
                    val pair = k.split('\u0000')
                    pair.size == 2 && npc.id in pair && playerId in pair
                }?.value
                val promises = state.promises.values.filter { it.npcId == npc.id && !it.kept }
                return LocalResult.Done(
                    buildString {
                        append("${npc.name} está aqui e volta a atenção para você.")
                        if (relation != null) append(" Relação: ${ContextAssembler.relationWord(relation)}.")
                        if (promises.isNotEmpty()) append(" Promessa em aberto: ${promises.first().text}")
                        append(" O que você diz?")
                    },
                )
            }
            return null // NPC desconhecido/ambíguo: narrativa segue para o mestre, sem inventar presença
        }

        // Mover / seguir caminho / entrar em lugar conhecido.
        val moveVerbs = setOf("ir", "vou", "seguir", "sigo", "entrar", "entro", "voltar", "volto", "viajar", "andar", "caminhar")
        if (words.any { it in moveVerbs }) {
            val current = state.currentPlaceId
            val exits = current?.let { state.placeLinks[it].orEmpty() }.orEmpty()
                .filter { it in state.knownPlaces }.mapNotNull { state.places[it] }
            val knownPlaces = state.knownPlaces.mapNotNull { state.places[it] }
            val target = knownPlaces.firstOrNull { matchesName(n, it.name) }
                ?: if (words.any { it in setOf("taberna", "taverna", "estalagem", "pousada") }) {
                    exits.firstOrNull { place ->
                        val pn = LocalActions.normalize(place.name)
                        listOf("taberna", "taverna", "estalagem", "pousada").any { it in pn }
                    } ?: return LocalResult.Refused(
                        "Você não conhece nenhuma taberna/estalagem com passagem direta daqui; não vou inventar uma.",
                    )
                } else {
                    null
                }
            if (target != null) {
                if (target.id == current) return LocalResult.Done("Você já está em ${target.name}.")
                if (target.id !in exits.map { it.id }) {
                    return LocalResult.Refused(
                        "Você conhece ${target.name}, mas não há passagem conhecida direta daqui até lá.",
                    )
                }
                return when (val r = session.execute(MoveToPlace(target.id))) {
                    is ExecResult.Accepted -> LocalResult.Done("Você segue para ${target.name}.", changedState = true)
                    is ExecResult.Rejected -> LocalResult.Refused(r.reason)
                }
            }
            if (words.any { it in setOf("caminho", "estrada", "trilha") }) {
                return when {
                    exits.isEmpty() -> LocalResult.Refused("Não há caminho conhecido saindo daqui.")
                    exits.size == 1 -> {
                        val only = exits.single()
                        when (val r = session.execute(MoveToPlace(only.id))) {
                            is ExecResult.Accepted -> LocalResult.Done("Você segue o caminho até ${only.name}.", changedState = true)
                            is ExecResult.Rejected -> LocalResult.Refused(r.reason)
                        }
                    }
                    else -> LocalResult.Refused(
                        "Há mais de um caminho conhecido: ${exits.joinToString { it.name }}. Qual você segue?",
                    )
                }
            }
            return null // destino desconhecido: exploração narrativa, o mestre pode revelar/criar
        }

        return null
    }

    private fun matchesName(normalizedText: String, name: String): Boolean {
        val nn = LocalActions.normalize(name)
        if (nn.isBlank()) return false
        if (nn in normalizedText) return true
        val first = nn.split(' ').firstOrNull { it.length >= 3 } ?: return false
        return Regex("""\b${Regex.escape(first)}\b""").containsMatchIn(normalizedText)
    }
}
