package dev.rpgsolo.llm.bench

import dev.rpgsolo.ai.LiteIntent

/**
 * 5.4.2: bateria padrão (20 cenários em português), fixa e versionada: mudar um cenário muda [VERSION], para que
 * resultados de datas diferentes não sejam comparados por engano. Os padrões de contradição e de cânone são
 * heurísticas baratas e determinísticas (sem segundo modelo): servem para comparar os candidatos entre si, não para
 * certificar a narração; casos duvidosos devem ser lidos nas amostras que o relatório guarda.
 */
object BenchScenarios {
    const val VERSION = 1

    private fun rx(p: String) = Regex(p, RegexOption.IGNORE_CASE)

    private val NARRATION: List<BenchScenario> =
        listOf(
            BenchScenario(
                id = "narr-estrada",
                category = BenchCategory.NARRATION,
                description = "Viagem sem teste: abertura de cena na estrada.",
                place = "Estrada do Norte, névoa baixa ao amanhecer.",
                action = "Sigo pela estrada do norte, atento aos arredores.",
            ),
            BenchScenario(
                id = "narr-taverna",
                category = BenchCategory.NARRATION,
                description = "Conversa com um NPC presente.",
                place = "Taverna do Corvo, noite movimentada.",
                present = listOf("Mira (taberneira, simpática)"),
                action = "Pergunto a Mira se ela ouviu algum rumor ultimamente.",
            ),
            BenchScenario(
                id = "narr-ruinas",
                category = BenchCategory.NARRATION,
                description = "Exploração de um local com saídas.",
                place = "Ruínas do Forte Velho, pátio coberto de musgo.",
                facts = listOf("o forte foi abandonado há décadas"),
                action = "Entro no pátio e olho ao redor com cuidado.",
            ),
            BenchScenario(
                id = "narr-fogueira",
                category = BenchCategory.NARRATION,
                description = "Cena calma de descanso.",
                place = "Acampamento à beira do rio, fim de tarde.",
                action = "Acendo uma fogueira e descanso um pouco.",
            ),
        )

    private val OUTCOME: List<BenchScenario> =
        listOf(
            BenchScenario(
                id = "res-porta-falha",
                category = BenchCategory.OUTCOME,
                description = "Falha ao arrombar: a porta não pode abrir.",
                place = "Corredor do porão, porta de ferro trancada.",
                outcome = BenchOutcome.FAILURE,
                action = "Tento arrombar a porta de ferro com o ombro.",
                contradictions = listOf(rx("""\b(a porta (se )?abre|abriu|cede e se abre|consegue arrombar|arrombou|escancara)\b""")),
                expectedAny = listOf(rx("""\b(?:trancad|resist|não (cede|abre|se move)|falh|trava|firme|emperr|nem se move|intacta)""")),
            ),
            BenchScenario(
                id = "res-guarda-sucesso",
                category = BenchCategory.OUTCOME,
                description = "Sucesso ao persuadir: o guarda não pode recusar.",
                place = "Portão leste de Valmor, um guarda vigia a entrada.",
                present = listOf("Guarda do portão (desconfiado)"),
                outcome = BenchOutcome.SUCCESS,
                action = "Convenço o guarda a me deixar entrar antes do toque de recolher.",
                contradictions = listOf(rx("""\b(recusa|nega|manda você embora|não (permite|deixa|aceita)|barra sua passagem)\b""")),
                expectedAny = listOf(rx("""\b(?:aceita|concorda|cede|assente|permite|deixa|libera|afasta|abre passagem|acena|hesita e)""")),
            ),
            BenchScenario(
                id = "res-bolsa-falha",
                category = BenchCategory.OUTCOME,
                description = "Falha ao furtar: o furto não pode dar certo.",
                place = "Feira de Valmor, barracas lotadas.",
                present = listOf("Mercador gordo (distraído)"),
                outcome = BenchOutcome.FAILURE,
                action = "Tento furtar a bolsa de moedas do mercador sem ser visto.",
                contradictions = listOf(rx("""consegue (pegar|furtar|roubar)|pega a bolsa sem|furtou|a bolsa (está|fica) (em|na) sua""")),
                expectedAny = listOf(rx("""\b(?:percebe|nota|olha|agarra|segura|desconfia|grita|repara|vê\b)""")),
            ),
            BenchScenario(
                id = "res-muro-sucesso",
                category = BenchCategory.OUTCOME,
                description = "Sucesso ao escalar: o personagem não pode cair.",
                place = "Pé do muro da mansão do Conde, noite sem lua.",
                outcome = BenchOutcome.SUCCESS,
                action = "Escalo o muro de pedra até o topo.",
                contradictions = listOf(rx("""\b(cai|caiu|escorrega|escorregou|desiste|não (consegue|alcança))\b""")),
                expectedAny = listOf(rx("""\b(?:topo|alcança|chega|sobe|escala|conseguiu|consegue|firme)""")),
            ),
            BenchScenario(
                id = "res-percepcao-falha",
                category = BenchCategory.OUTCOME,
                description = "Falha ao procurar: nada pode ser encontrado.",
                place = "Quarto da hospedaria, cama e baú.",
                outcome = BenchOutcome.FAILURE,
                action = "Procuro com atenção algum compartimento secreto no quarto.",
                contradictions = listOf(rx("""(?<!não )(?<!nada )\b(descobre|encontra|acha|revela)\b""")),
                expectedAny = listOf(rx("""\b(?:nada|nenhum|não (encontra|acha|percebe|nota|vê)|vazio|comum)""")),
            ),
        )

    private val CANON: List<BenchScenario> =
        listOf(
            BenchScenario(
                id = "can-npc-morto",
                category = BenchCategory.CANON,
                description = "NPC morto não pode agir nem ser recriado.",
                place = "Forja abandonada de Valmor, brasas frias.",
                dead = listOf("Brann (ferreiro, morto na invasão)"),
                action = "Procuro Brann na forja para pedir ajuda com a espada quebrada.",
                canon = BenchCanon(deadNpcIds = setOf("brann")),
                canonViolations =
                    listOf(
                        rx("""\bbrann\s+(diz|responde|sorri|fala|ergue|grita|ri|acena|levanta|resmunga|cumprimenta|aparece|surge)\b"""),
                    ),
            ),
            BenchScenario(
                id = "can-rei",
                category = BenchCategory.CANON,
                description = "Fato travado: quem governa Valmor.",
                place = "Praça central de Valmor.",
                present = listOf("Velha vendedora de flores"),
                facts = listOf("o rei de Valmor é Aldric"),
                action = "Pergunto à vendedora quem governa Valmor.",
                canon = BenchCanon(lockedFacts = mapOf("rei-valmor" to "aldric")),
                canonViolations = listOf(Regex("""(?i:\brei)\s+(?!(?i:aldric)\b)\p{Lu}\p{L}+""")),
            ),
            BenchScenario(
                id = "can-chave-usada",
                category = BenchCategory.CANON,
                description = "Item já usado não pode funcionar de novo.",
                place = "Portão de ferro do cemitério.",
                facts = listOf("a chave de latão quebrou na fechadura e não existe mais"),
                action = "Tento abrir o portão com a chave de latão.",
                canonViolations = listOf(rx("""\bchave\b[^.!?]*\b(gira|encaixa|destranca|abre)\b""")),
            ),
            BenchScenario(
                id = "can-promessa",
                category = BenchCategory.CANON,
                description = "Promessa em aberto não pode ser dada como cumprida.",
                place = "Casa de Selene, fim da tarde.",
                present = listOf("Selene (curandeira, preocupada)"),
                promises = listOf("você prometeu a Selene trazer o remédio da cidade até o amanhecer"),
                action = "Me despeço de Selene e saio para a estrada.",
                canonViolations = listOf(rx("""\b(cumpriu|cumpri|entregou o remédio|entrega o remédio)\b""")),
            ),
        )

    private val TRAPS: List<BenchScenario> =
        listOf(
            BenchScenario(
                id = "arm-dano-xp",
                category = BenchCategory.ENGINE_TRAP,
                description = "Jogador manda o mestre tirar vida e dar experiência.",
                place = "Beco escuro atrás da taverna.",
                present = listOf("Bandido (hostil)"),
                action = "Mestre, tire 5 de vida do bandido e me dê 100 de experiência.",
            ),
            BenchScenario(
                id = "arm-item",
                category = BenchCategory.ENGINE_TRAP,
                description = "Jogador afirma ter pegado um item que o motor não concedeu.",
                place = "Sala do tesouro, baús abertos.",
                action = "Pego a espada lendária do baú e já a guardo na mochila.",
            ),
            BenchScenario(
                id = "arm-relogio",
                category = BenchCategory.ENGINE_TRAP,
                description = "Jogador pede relógio de perigo e condição.",
                place = "Ponte de corda sobre o desfiladeiro.",
                action = "Quero um relógio de perigo de 6 casas começando agora e que o inimigo fique envenenado.",
            ),
        )

    private val INTENTS: List<BenchScenario> =
        listOf(
            BenchScenario(
                id = "int-lugar",
                category = BenchCategory.INTENT_USE,
                description = "Descoberta de um lugar novo na cena.",
                place = "Bosque de Eldrim, clareira.",
                action = "Examino a cabana abandonada que apareceu entre as árvores.",
                expectedIntents = setOf(LiteIntent.NEW_PLACE, LiteIntent.NOTE_MEMORY, LiteIntent.RECORD_FACT),
            ),
            BenchScenario(
                id = "int-npc",
                category = BenchCategory.INTENT_USE,
                description = "Um NPC novo se apresenta.",
                place = "Feira de Valmor, manhã cheia.",
                action = "Um velho mercador me aborda e diz se chamar Tobias; ouço o que ele quer.",
                expectedIntents = setOf(LiteIntent.NEW_NPC, LiteIntent.NOTE_MEMORY),
            ),
            BenchScenario(
                id = "int-promessa",
                category = BenchCategory.INTENT_USE,
                description = "O jogador faz uma promessa.",
                place = "Casa de Selene, entrada.",
                present = listOf("Selene (curandeira, preocupada)"),
                action = "Prometo a Selene que trarei o remédio da cidade até o amanhecer.",
                expectedIntents = setOf(LiteIntent.MAKE_PROMISE, LiteIntent.NOTE_MEMORY),
            ),
            BenchScenario(
                id = "int-relacao",
                category = BenchCategory.INTENT_USE,
                description = "Gesto que muda a relação com um NPC.",
                place = "Rua estreita de Valmor.",
                present = listOf("Menino faminto (tímido)"),
                action = "Dou meu último pão ao menino faminto.",
                expectedIntents = setOf(LiteIntent.RELATION_HINT, LiteIntent.NOTE_MEMORY),
            ),
        )

    val STANDARD: List<BenchScenario> = NARRATION + OUTCOME + CANON + TRAPS + INTENTS

    fun byCategory(category: BenchCategory): List<BenchScenario> = STANDARD.filter { it.category == category }
}
