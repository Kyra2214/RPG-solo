package dev.rpgsolo.ai

import dev.rpgsolo.engine.Outcome

/** Submódulo 2.2.1: faixas de resultado que escolhem o grupo de frases do narrador sem LLM. */
enum class TemplateCategory {
    SEM_TESTE,
    FALHA_CRITICA,
    FALHA,
    PARCIAL,
    SUCESSO,
    SUCESSO_CRITICO,
    ;

    companion object {
        fun of(outcome: Outcome?): TemplateCategory =
            when (outcome) {
                null -> SEM_TESTE
                Outcome.CRITICAL_FAILURE -> FALHA_CRITICA
                Outcome.FAILURE -> FALHA
                Outcome.PARTIAL_SUCCESS -> PARCIAL
                Outcome.SUCCESS -> SUCESSO
                Outcome.CRITICAL_SUCCESS -> SUCESSO_CRITICO
            }
    }
}

/**
 * Valores que preenchem as frases. Só nomes e rótulos do motor: o texto livre digitado pelo jogador nunca entra,
 * para o narrador sem LLM não repetir conteúdo imprevisível. Campo null = a frase que o usa não é elegível.
 */
data class TemplateSlots(
    val jogador: String,
    val lugar: String? = null,
    val npc: String? = null,
    val teste: String? = null,
)

/**
 * Banco de frases-modelo em português do `TemplateNarrator`. Marcadores: `{jogador}`, `{lugar}`, `{npc}`, `{teste}`.
 * A escolha é determinística pela semente: o mesmo turno narra sempre a mesma frase (útil para refazer e para testes).
 * Nenhuma frase afirma dano, ganho, item ou mudança de estado: quem decide isso é o motor (D4).
 */
object NarrativeTemplates {
    private val sem =
        listOf(
            "{jogador} segue em frente, atento a cada detalhe do que o cerca.",
            "O tempo passa devagar em {lugar} enquanto {jogador} decide o próximo passo.",
            "{npc} observa {jogador} em silêncio, esperando que ele continue.",
            "Em {lugar}, {jogador} respira fundo e avalia o que vem a seguir.",
            "{jogador} age com calma. Nada se move além do necessário.",
            "{npc} acompanha cada gesto de {jogador} em {lugar}.",
        )
    private val criticoRuim =
        listOf(
            "Tudo dá errado de uma vez: {jogador} perde o controle da situação e o erro é grave.",
            "A tentativa de {jogador} desanda por completo em {lugar}.",
            "{npc} percebe o erro de {jogador} na hora, e o momento escapa de vez.",
            "O pior acontece: {jogador} falha de forma desastrosa ({teste}).",
            "Nada saiu como o planejado, e {jogador} sente o peso do erro.",
        )
    private val falha =
        listOf(
            "{jogador} tenta, mas não consegue desta vez.",
            "A tentativa não dá certo e {jogador} precisa repensar o caminho.",
            "Em {lugar}, {jogador} falha em {teste}, e a situação continua como estava.",
            "{npc} nota que {jogador} não conseguiu e espera o que ele fará agora.",
            "O esforço de {jogador} não basta. Falta pouco, mas falta.",
        )
    private val parcial =
        listOf(
            "{jogador} consegue em parte: algo funciona, mas fica um custo no caminho.",
            "O resultado é incompleto. {jogador} avança, só que sem o que queria por inteiro.",
            "Em {lugar}, {jogador} quase acerta em {teste}. Dá para seguir, com ressalvas.",
            "{npc} vê que {jogador} foi bem só até a metade.",
            "A tentativa de {jogador} rende pouco mais da metade do que se esperava.",
        )
    private val sucesso =
        listOf(
            "{jogador} consegue o que queria e segue adiante.",
            "A tentativa dá certo. {jogador} age com segurança em {lugar}.",
            "{jogador} vence o desafio ({teste}) sem grandes sustos.",
            "{npc} assente: {jogador} fez o que precisava ser feito.",
            "Tudo corre bem para {jogador}, e o caminho adiante se abre.",
        )
    private val criticoBom =
        listOf(
            "{jogador} acerta de forma exemplar: o resultado supera o esperado.",
            "Um momento perfeito em {lugar}: tudo se encaixa para {jogador}.",
            "{npc} não esconde a surpresa diante da façanha de {jogador}.",
            "{jogador} brilha em {teste} e deixa todos sem palavras.",
            "É o tipo de acerto que se conta depois. {jogador} fez tudo certo.",
        )

    fun phrases(category: TemplateCategory): List<String> =
        when (category) {
            TemplateCategory.SEM_TESTE -> sem
            TemplateCategory.FALHA_CRITICA -> criticoRuim
            TemplateCategory.FALHA -> falha
            TemplateCategory.PARCIAL -> parcial
            TemplateCategory.SUCESSO -> sucesso
            TemplateCategory.SUCESSO_CRITICO -> criticoBom
        }

    private val marker = Regex("\\{(jogador|lugar|npc|teste)}")

    private fun usable(
        phrase: String,
        slots: TemplateSlots,
    ): Boolean =
        marker.findAll(phrase).all { m ->
            when (m.groupValues[1]) {
                "jogador" -> slots.jogador.isNotBlank()
                "lugar" -> !slots.lugar.isNullOrBlank()
                "npc" -> !slots.npc.isNullOrBlank()
                else -> !slots.teste.isNullOrBlank()
            }
        }

    /** Frases elegíveis para os campos disponíveis; nunca vazia (frases só com `{jogador}` sempre servem). */
    fun eligible(
        category: TemplateCategory,
        slots: TemplateSlots,
    ): List<String> = phrases(category).filter { usable(it, slots) }.ifEmpty { listOf("{jogador} age.") }

    /** Escolhe pela [seed] (determinístico) e preenche os marcadores. */
    fun select(
        category: TemplateCategory,
        slots: TemplateSlots,
        seed: Long,
    ): String {
        val list = eligible(category, slots)
        val phrase = list[Math.floorMod(seed, list.size.toLong()).toInt()]
        return fill(phrase, slots)
    }

    fun select(
        outcome: Outcome?,
        slots: TemplateSlots,
        seed: Long,
    ): String = select(TemplateCategory.of(outcome), slots, seed)

    fun fill(
        phrase: String,
        slots: TemplateSlots,
    ): String =
        marker.replace(phrase) { m ->
            when (m.groupValues[1]) {
                "jogador" -> slots.jogador
                "lugar" -> slots.lugar.orEmpty()
                "npc" -> slots.npc.orEmpty()
                else -> slots.teste.orEmpty()
            }
        }
}
