package dev.rpgsolo.ui

import dev.rpgsolo.engine.AddPlace
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.Command
import dev.rpgsolo.engine.ConnectPlaces
import dev.rpgsolo.engine.DiscoverPlace
import dev.rpgsolo.engine.ExecResult
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.Place

/** Tipos de estabelecimento que a campanha cria sob demanda dentro de um local (4.1.2). */
enum class TipoLugar(val sufixo: String, val rotulo: String, val descricao: String) {
    TAVERNA("taverna", "Taverna", "Salão de teto baixo, com mesas de madeira, cheiro de cerveja e conversas à meia-voz."),
    HOSPEDARIA("hospedaria", "Hospedaria", "Casa de quartos simples para viajantes, com um balcão na entrada e escadas rangendo."),
    LOJA("loja", "Loja", "Balcão e prateleiras com mercadorias variadas; o dono observa quem entra."),
}

/**
 * Lugares dinâmicos (4.1.2): taverna, hospedaria e loja entram como `Place` da campanha (nunca no molde do mundo),
 * ligados ao local de origem e já descobertos. Idempotente: o id é determinístico (`<origem>.dyn.<tipo>`), então pedir o
 * mesmo estabelecimento de novo não cria nada. Quem está dentro de um estabelecimento pede a partir do local de origem
 * dele (sem estabelecimento dentro de estabelecimento).
 * ASSUMINDO: nome = "<Tipo> de <nome do local de origem>"; descrição fixa por tipo (sem IA); um estabelecimento de cada
 * tipo por local de origem.
 */
object LugaresDinamicos {
    const val MARCA = ".dyn."
    private const val MAX_ID = 80
    private const val MAX_NOME = 120

    /** Local de origem de [placeId]: o próprio, ou o antes da marca se for um estabelecimento dinâmico. */
    fun origemDe(placeId: String): String = placeId.substringBefore(MARCA)

    fun ehDinamico(placeId: String): Boolean = MARCA in placeId

    fun idDe(
        origemId: String,
        tipo: TipoLugar,
    ): String {
        val sufixo = MARCA + tipo.sufixo
        return origemId.take(MAX_ID - sufixo.length) + sufixo
    }

    /** `null` em [Pedido.erro] = pedido válido; [comandos] vazio = o estabelecimento já existe e está ligado e descoberto. */
    class Pedido(val id: String, val comandos: List<Command>, val erro: String? = null)

    fun comandos(
        tipo: TipoLugar,
        state: GameState,
    ): Pedido {
        val atual = state.currentPlaceId ?: return Pedido("", emptyList(), "a campanha ainda não tem local atual")
        val origemId = origemDe(atual)
        val origem = state.places[origemId] ?: return Pedido("", emptyList(), "local de origem inexistente: $origemId")
        val id = idDe(origemId, tipo)
        val cmds = ArrayList<Command>()
        if (id !in state.places) {
            val nome = "${tipo.rotulo} de ${origem.name}".take(MAX_NOME)
            cmds += AddPlace(Place(id, nome, tipo.descricao))
        }
        if (id !in state.placeLinks[origemId].orEmpty()) cmds += ConnectPlaces(origemId, id)
        if (id !in state.knownPlaces) cmds += DiscoverPlace(id)
        return Pedido(id, cmds)
    }

    /** Devolve o id do estabelecimento (cria se faltar) ou o motivo da recusa; a campanha não muda se o lote for recusado. */
    fun garantir(
        session: CampaignSession,
        tipo: TipoLugar,
    ): Pair<String?, String?> {
        val pedido = comandos(tipo, session.state)
        if (pedido.erro != null) return null to pedido.erro
        if (pedido.comandos.isEmpty()) return pedido.id to null
        return when (val r = session.executeAll(pedido.comandos)) {
            is ExecResult.Accepted -> pedido.id to null
            is ExecResult.Rejected -> null to r.reason
        }
    }
}
