package dev.rpgsolo.ai

/** Item do perfil: id estável (catálogo ou pacote) e o nome que o jogador vê. Só rótulo, nunca número nem segredo. */
data class PerfilItem(val id: String, val nome: String)

/**
 * Efeito mecânico já declarado no catálogo, só para consulta (PF-06 mostrará a origem no cartão de rolagem).
 * O perfil nunca cria nem altera efeito: quem aplica bônus continua sendo o motor de regras.
 */
data class PerfilEfeito(val scope: String, val bonus: Int, val origem: String, val effectId: String = "")

/**
 * Ponto de perfil da tabela editorial (PF-02): um gancho ligado a um tipo de lugar. Gancho, cenário e botão andam
 * juntos (uma lista só), então nunca desalinham. [nome] é o ofício ou a classe que gerou o ponto e preenche o
 * marcador `{oficio}` ou `{papel}` dos textos. [palavrasDeLugar] são as palavras (sem acento, palavra inteira) que
 * identificam o cenário pelo NOME de um lugar que já existe no mundo.
 */
data class PerfilGancho(
    val cenario: String,
    val gancho: String,
    val botao: String,
    val nome: String = "",
    val palavrasDeLugar: List<String> = emptyList(),
) {
    /** Gancho com o marcador preenchido. */
    fun texto(): String = preencher(gancho)

    /** Botão com o marcador preenchido; null se passar de [MAX_PALAVRAS_BOTAO] palavras (nome longo demais). */
    fun textoBotao(): String? = preencher(botao).takeIf { it.isNotBlank() && it.trim().split(Regex("\\s+")).size <= MAX_PALAVRAS_BOTAO }

    private fun preencher(modelo: String): String = modelo.replace("{oficio}", nome).replace("{papel}", nome).trim()

    companion object {
        const val MAX_PALAVRAS_BOTAO = 8
    }
}

/** Procedência escolhida na criação (tipo, reino e cidade). Vazia = não informada. */
data class PerfilProcedencia(val tipo: String = "", val reinoId: String = "", val cidade: String = "") {
    val vazia: Boolean get() = tipo.isBlank() && reinoId.isBlank() && cidade.isBlank()
}

/**
 * PF-01: perfil do personagem resolvido uma vez por consulta, em dados puros (sem Android, sem catálogo).
 * Princípios do plano: o motor decide e o texto só descreve (nada aqui vira regra); só rótulos para o narrador;
 * sem inferência por palavra; determinístico (a ordem de entrada é preservada).
 *
 * `tags` e `pontos` (ganchos, cenários e botões) vêm da tabela editorial (PF-02): id sem entrada na tabela = sem gancho.
 */
data class PerfilPersonagem(
    /** Raça, sub-raça, híbrido (com as raças de origem) e raças do mestiço livre. */
    val origens: List<PerfilItem> = emptyList(),
    /** Classes, na ordem do despertar (principal primeiro). */
    val papeis: List<PerfilItem> = emptyList(),
    /** Profissões. */
    val oficios: List<PerfilItem> = emptyList(),
    val vantagens: List<PerfilItem> = emptyList(),
    val desvantagens: List<PerfilItem> = emptyList(),
    /** Maldições, vertente da Classe de Malditos e afinidade elemental (só rótulos). */
    val marcas: List<PerfilItem> = emptyList(),
    val procedencia: PerfilProcedencia = PerfilProcedencia(),
    val efeitos: List<PerfilEfeito> = emptyList(),
    val tags: Set<String> = emptySet(),
    /** Ganchos da tabela editorial (ofício primeiro, depois as classes). O motor só usa um se o mundo tiver o lugar. */
    val pontos: List<PerfilGancho> = emptyList(),
) {
    /** Frases-modelo com marcadores (`{oficio}`, `{papel}`), na ordem de [pontos]. */
    val ganchos: List<String> get() = pontos.map { it.gancho }

    /** Tipos de lugar que combinam com o perfil (ex.: `ferraria`), na ordem de [pontos]. */
    val cenarios: List<String> get() = pontos.map { it.cenario }

    /** Textos de opção de ação ligados ao perfil, na ordem de [pontos]. */
    val botoes: List<String> get() = pontos.map { it.botao }

    val vazio: Boolean
        get() =
            origens.isEmpty() && papeis.isEmpty() && oficios.isEmpty() && vantagens.isEmpty() &&
                desvantagens.isEmpty() && marcas.isEmpty() && procedencia.vazia && efeitos.isEmpty() &&
                tags.isEmpty() && pontos.isEmpty()

    /** Ids de todas as entradas do perfil (sem repetição), na ordem origens, papéis, ofícios, vantagens, desvantagens, marcas. */
    fun ids(): List<String> = (origens + papeis + oficios + vantagens + desvantagens + marcas).map { it.id }.distinct()

    companion object {
        val VAZIO = PerfilPersonagem()

        /**
         * Monta o perfil limpando a entrada: ids em branco saem, repetições saem (fica a primeira), nomes em branco
         * caem para o id. Efeitos: o mesmo `effectId` entra uma vez; ids diferentes acumulam; efeito sem `effectId`
         * só é descartado se for idêntico a outro (mesmo escopo, bônus e origem). Não muda balanceamento (princípio 7).
         */
        fun montar(
            origens: List<PerfilItem> = emptyList(),
            papeis: List<PerfilItem> = emptyList(),
            oficios: List<PerfilItem> = emptyList(),
            vantagens: List<PerfilItem> = emptyList(),
            desvantagens: List<PerfilItem> = emptyList(),
            marcas: List<PerfilItem> = emptyList(),
            procedencia: PerfilProcedencia = PerfilProcedencia(),
            efeitos: List<PerfilEfeito> = emptyList(),
            tags: Set<String> = emptySet(),
            pontos: List<PerfilGancho> = emptyList(),
        ): PerfilPersonagem =
            PerfilPersonagem(
                origens = limpar(origens),
                papeis = limpar(papeis),
                oficios = limpar(oficios),
                vantagens = limpar(vantagens),
                desvantagens = limpar(desvantagens),
                marcas = limpar(marcas),
                procedencia =
                    procedencia.copy(
                        tipo = procedencia.tipo.trim(),
                        reinoId = procedencia.reinoId.trim(),
                        cidade = procedencia.cidade.trim(),
                    ),
                efeitos =
                    efeitos.filter {
                        it.scope.isNotBlank()
                    }.distinctBy { if (it.effectId.isNotBlank()) it.effectId else "${it.scope}|${it.bonus}|${it.origem}" },
                tags = tags.map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                pontos = pontos.filter { it.cenario.isNotBlank() && it.gancho.isNotBlank() }.distinctBy { it.cenario to it.texto() },
            )

        private fun limpar(itens: List<PerfilItem>): List<PerfilItem> =
            itens.filter { it.id.isNotBlank() }
                .map { if (it.nome.isBlank()) it.copy(nome = it.id) else it.copy(nome = it.nome.trim()) }
                .distinctBy { it.id }
    }
}

/**
 * Fonte do perfil, injetada pelo app (o catálogo e as escolhas moram no módulo `app`, que o `ai` não enxerga),
 * no mesmo padrão de `sceneNpcIds` e `openingNpcIds`. Chamada a cada consulta: nunca guardar o resultado entre jogadas.
 */
fun interface PerfilFonte {
    fun perfil(): PerfilPersonagem

    companion object {
        /** Sem fonte: perfil vazio (comportamento de hoje). */
        val VAZIA = PerfilFonte { PerfilPersonagem.VAZIO }
    }
}
