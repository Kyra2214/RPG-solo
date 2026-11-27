package dev.rpgsolo.ai

/**
 * PF-05: o que o perfil acrescenta às opções de ação e ao menu de testes, sem mudar regra nem balanceamento.
 * - Opção de ação: o botão da tabela editorial (PF-02) entra só se o lugar atual JÁ existe com o tipo do cenário
 *   (mesma correspondência por nome do PF-03, [PerfilCenario]); sem correspondência, nada muda.
 * - Menu de testes: lista os escopos de bônus que o perfil já favorece (efeitos declarados no catálogo, bônus
 *   positivo). O mestre só os usa no campo `skill` do pedido de teste; quem aplica o bônus continua sendo o motor
 *   (`adjustCheck`), e o perfil não cria nem altera efeito (princípios 1 e 7 do plano).
 *
 * ASSUMINDO: escopos são ids internos do catálogo e nunca são mostrados ao jogador (a seção manda não citá-los);
 * o limite de [MAX_ESCOPOS] é proposta ajustável; só o narrador de API pede testes (o esquema Lite não tem pedido de
 * teste), então o menu de testes por perfil não vai ao Lite.
 */
object PerfilOpcoes {
    const val MAX_ESCOPOS = 5

    /** Botão do perfil para o lugar atual (texto pronto, até 8 palavras), ou null se o lugar não combina. */
    fun botaoDaCena(
        perfil: PerfilPersonagem,
        nomeDoLugar: String?,
    ): String? = PerfilCenario.pontoDoLugar(perfil, nomeDoLugar)?.textoBotao()

    /** Escopos com bônus positivo declarado, do maior bônus ao menor (empate: ordem do perfil), sem repetição. */
    fun escoposFavoraveis(perfil: PerfilPersonagem): List<String> =
        perfil.efeitos
            .filter { it.bonus > 0 && it.scope.isNotBlank() }
            .sortedByDescending { it.bonus }
            .map { it.scope.trim() }
            .distinct()
            .take(MAX_ESCOPOS)

    /** Seção do menu de testes do narrador de API; null se o perfil não favorece nenhum escopo. */
    fun secaoDeTestes(perfil: PerfilPersonagem): String? {
        val escopos = escoposFavoraveis(perfil)
        if (escopos.isEmpty()) return null
        return "Escopos de bônus que combinam com este herói (ids internos para o campo skill do pedido de teste; " +
            "use um só quando a ação do jogador realmente combinar com ele, senão deixe skill vazio; " +
            "o motor decide o bônus: não cite ids nem números): " + escopos.joinToString(", ") + "."
    }
}
