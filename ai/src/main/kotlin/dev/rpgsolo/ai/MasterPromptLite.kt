package dev.rpgsolo.ai

/**
 * Roadmap do motor local, submódulo 3.1.1: prompt de sistema enxuto para o mini LLM (alvo ≈ 250 a 300 tokens, pela
 * estimativa de [TokenEstimator], contra ≈ 4,5 mil do [MasterPrompt]; problema A8).
 *
 * Princípio D4: o motor decide, a LLM escreve. Por isso aqui só ficam as regras que um modelo de ≈ 1,5B consegue
 * seguir e que o motor não garante sozinho: respeitar o resultado informado, imersão (sem números nem segredos),
 * canon e promessas, ritmo de uma cena por resposta. Tudo o que o motor valida (dano, cura, itens, XP, condições,
 * relógios, testes pedidos) fica fora do prompt: a LLM não propõe isso (ver a lista fechada de intenções, 3.1.2).
 *
 * O formato de saída (`{narracao, intencoes}`) e a lista fechada de intenções ([LiteSchema], [LiteIntent]) entram no
 * submódulo 3.1.2: [SYSTEM] é [RULES] seguido do esquema.
 */
object MasterPromptLite {
    /** Limites de tamanho (tokens estimados) verificados no teste; o esquema da 3.1.2 deve caber no restante. */
    const val RULES_MAX_TOKENS = 200
    const val SYSTEM_MAX_TOKENS = 300

    /**
     * 6.2.2: tokens do contexto da jogada (tudo menos o prompt de sistema) para o narrador local. Proposta ajustável:
     * com janela de 4096 tokens (a definir no motor JNI, 5.1.2), sobra margem para o sistema (≈ 300) e a saída (≈ 260).
     */
    const val CONTEXT_TOKENS = 1500

    val RULES: String =
        """
        Você é o mestre de um RPG solo. Escreva em português, em 2 a 4 frases curtas.
        1. O resultado do teste já foi decidido pelo motor. Narre-o sem contradizê-lo.
        2. Nunca mostre números, dados, ficha, vida ou segredos de NPC. Descreva só o que o personagem percebe.
        3. Respeite os fatos registrados, as promessas em aberto, os itens usados e as mortes.
        4. Não decida dano, cura, itens, experiência nem condições; isso é do motor.
        5. Avance uma cena por resposta e termine perguntando o que o jogador faz.
        """.trimIndent()

    /** Esquema de saída e intenções permitidas (3.1.2). */
    val SCHEMA: String = LiteSchema.TEXT

    /** Texto completo do system prompt: regras + esquema de saída com a lista fechada de intenções. */
    val SYSTEM: String = RULES + "\n\n" + SCHEMA

    /** Tamanho estimado do prompt completo, para o orçamento de contexto do narrador local. */
    fun estimatedTokens(): Int = TokenEstimator.estimateLocal(SYSTEM)
}
