package dev.rpgsolo.ai

/**
 * PF-04: o perfil do personagem como seção de contexto do narrador, só com rótulos (nomes de raça, classe, ofício,
 * vantagens...). Princípios do plano: o motor decide e o texto só descreve (a seção diz que NÃO é regra nem bônus);
 * nada de números, atributos, vida nem segredos; só o que está no perfil (nenhum lugar, NPC ou passado novo);
 * determinístico (a ordem do perfil é preservada).
 *
 * - **Lite** (narrador local): teto fixo de [LITE_TETO_TOKENS] tokens, contados pelo contador do modelo local
 *   ([TokenEstimator.estimateLocal]), cabeçalho incluído. Entra por prioridade (origem, classe, ofício, marca) e para
 *   no primeiro trecho que estoura o teto; se nem o primeiro cabe, não há seção.
 * - **API** (narrador externo): mais detalhe, com limite de [API_MAX_ITENS] itens por grupo e sem teto de tokens
 *   (o orçamento geral do pedido ainda pode cortar a seção, ver `ContextAssembler`).
 *
 * ASSUMINDO: a procedência entra só pela cidade escolhida pelo jogador (texto livre); o tipo e o reino são ids
 * internos e não são rótulos legíveis. `tags` e `ganchos` não entram: são para a abertura (PF-03) e as opções (PF-05).
 */
object PerfilNarrador {
    /** Proposta do plano (§5 item 3), ajustável: teto de tokens do perfil no narrador local. */
    const val LITE_TETO_TOKENS = 40

    /** Itens por grupo no narrador de API. */
    const val API_MAX_ITENS = 6

    /** Itens de origem usados no Lite (ex.: raça e sub-raça). */
    private const val LITE_MAX_ORIGENS = 2

    private const val CABECALHO_LITE = "Perfil do herói (só cor, não é regra):"
    private const val CABECALHO_API =
        "Perfil do herói (rótulos só para dar cor à narração; não vira regra nem bônus; " +
            "mencione só quando a cena pedir e nunca com números):"

    /**
     * Seção de contexto do perfil, ou null se o perfil não tem nada a dizer (vazio, só efeitos/tags) ou, no Lite, se
     * nem o primeiro trecho cabe no teto. [contar] mede tokens; o padrão é o contador do modo (local no Lite).
     */
    fun texto(
        perfil: PerfilPersonagem,
        lite: Boolean,
        contar: (String) -> Int = if (lite) TokenEstimator::estimateLocal else TokenEstimator::estimate,
        botaoDaCena: String? = null,
    ): String? {
        if (perfil.vazio) return null
        return if (lite) textoLite(perfil, contar) else textoApi(perfil, botaoDaCena)
    }

    private fun textoLite(
        perfil: PerfilPersonagem,
        contar: (String) -> Int,
    ): String? {
        val trechos =
            listOfNotNull(
                trecho("Origem", perfil.origens.take(LITE_MAX_ORIGENS)),
                trecho("Classe", perfil.papeis.take(1)),
                trecho("Ofício", perfil.oficios.take(1)),
                trecho("Marca", perfil.marcas.take(1)),
            )
        val aceitos = mutableListOf<String>()
        for (t in trechos) {
            val candidato = montar(CABECALHO_LITE, aceitos + t)
            if (contar(candidato) > LITE_TETO_TOKENS) break
            aceitos += t
        }
        return if (aceitos.isEmpty()) null else montar(CABECALHO_LITE, aceitos)
    }

    private fun textoApi(
        perfil: PerfilPersonagem,
        botaoDaCena: String?,
    ): String? {
        val trechos =
            listOfNotNull(
                trecho("Origem", perfil.origens.take(API_MAX_ITENS)),
                trecho("Classe", perfil.papeis.take(API_MAX_ITENS)),
                trecho("Ofício", perfil.oficios.take(API_MAX_ITENS)),
                trecho("Vantagens", perfil.vantagens.take(API_MAX_ITENS)),
                trecho("Desvantagens", perfil.desvantagens.take(API_MAX_ITENS)),
                trecho("Marcas", perfil.marcas.take(API_MAX_ITENS)),
                perfil.procedencia.cidade.trim().takeIf { it.isNotEmpty() }?.let { "Veio de: $it" },
                // PF-05: só quando o lugar atual já existe com o tipo do cenário; o Lite usa as opções do motor.
                botaoDaCena?.trim()?.takeIf { it.isNotEmpty() }?.let { "Ação ligada ao ofício nesta cena (inclua em suggestions só se couber): $it" },
            )
        return if (trechos.isEmpty()) null else montar(CABECALHO_API, trechos)
    }

    /**
     * Frase curta para o pedido de reescrita da abertura (narrador local): ofício, origem e classe principais.
     * null se o perfil não tem nenhum deles.
     */
    fun linhaDeAbertura(perfil: PerfilPersonagem): String? {
        val partes =
            listOfNotNull(
                perfil.oficios.firstOrNull()?.nome,
                perfil.origens.firstOrNull()?.nome,
                perfil.papeis.firstOrNull()?.nome,
            ).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return partes.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    private fun trecho(
        rotulo: String,
        itens: List<PerfilItem>,
    ): String? {
        val nomes = itens.map { it.nome.trim() }.filter { it.isNotEmpty() }.distinct()
        return if (nomes.isEmpty()) null else "$rotulo: ${nomes.joinToString(", ")}"
    }

    private fun montar(
        cabecalho: String,
        trechos: List<String>,
    ): String = cabecalho + "\n" + trechos.joinToString("\n") { "- $it" }
}
