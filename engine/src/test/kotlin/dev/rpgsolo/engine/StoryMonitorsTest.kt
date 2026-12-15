package dev.rpgsolo.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Monitores do banco de histórias com fixtures pequenas embutidas.
 * História íntegra de referência: 1 ato, 2 capítulos, 5 cenas, 3 finais,
 * uma escolha condicionada a flag que outra escolha concede.
 * Secundárias são do mundo: fixtures de banco via [worldQuest].
 */
class StoryMonitorsTest {

    private val hero = StoryCharacter(
        name = "Teste", race = "humano", clazz = "guerreiro",
        profession = "ferreiro", homeKingdom = "reino-teste", alignment = "neutro",
    )

    private fun act(id: String = "a1", number: Int = 1, levelMax: Int = 5) =
        StoryAct(id, number, "Ato $number", 1, levelMax, "resumo")

    private fun chapter(
        id: String, number: Int, targetLevel: Int = 1, placeId: String = "cidade-teste",
    ) = StoryChapter(id, "a1", number, "Capítulo $number", targetLevel, placeId, "objetivo")

    private fun scene(
        id: String, chapterId: String, order: Int,
        kind: String = "narrativa", placeId: String = "cidade-teste",
        title: String = "Cena $id", text: String = "Texto da cena $id.",
    ) = StoryScene(id, chapterId, order, kind, placeId, title, text)

    private fun choice(
        id: String, from: String, to: String,
        condition: String = "", effects: String = "",
    ) = StoryChoice(id, from, "Escolha $id", to, condition, effects)

    private fun ending(id: String, sceneId: String, condition: String = "") =
        StoryEnding(id, sceneId, "Final $id", condition, "Texto do final $id.")

    private fun story(
        acts: List<StoryAct> = listOf(act()),
        chapters: List<StoryChapter> = listOf(chapter("c1", 1), chapter("c2", 2, targetLevel = 2)),
        scenes: List<StoryScene> = listOf(
            scene("s1", "c1", 1), scene("s2", "c1", 2),
            scene("s3", "c2", 1), scene("s4", "c2", 2), scene("s5", "c2", 3),
        ),
        choices: List<StoryChoice> = listOf(
            choice("ch1", "s1", "s2", effects = "flag:viu-o-sinal;xp=5"),
            choice("ch2", "s1", "s2", effects = "xp=5"),
            choice("ch3", "s2", "s3", condition = "flag:viu-o-sinal", effects = "xp=10"),
            choice("ch4", "s2", "s4"),
            choice("ch5", "s2", "s5"),
        ),
        endings: List<StoryEnding> = listOf(ending("e1", "s3"), ending("e2", "s4"), ending("e3", "s5")),
        sideQuests: List<StorySideQuest> = emptyList(),
        variants: List<StoryVariant> = emptyList(),
        newPlaces: List<StoryPlace> = emptyList(),
        newNpcs: List<StoryNpc> = emptyList(),
        levelMin: Int = 1,
        levelMax: Int = 30,
    ) = Story(
        id = "historia-teste", title = "Teste", filter = "medieval",
        levelMin = levelMin, levelMax = levelMax, summary = "resumo",
        slots = emptyMap(), newNpcs = newNpcs, newPlaces = newPlaces,
        acts = acts, chapters = chapters, scenes = scenes, variants = variants,
        choices = choices, sideQuests = sideQuests, endings = endings,
    )

    private fun worldQuest(
        id: String = "sq-teste",
        category: String = "dinheiro",
        placeId: String = "cidade-teste",
        condition: String = "",
        effects: String = "ouro=30;xp=5",
        repeatable: String = "nao",
        liveEvent: String = "",
        archetype: String = "velho-barbado-taverna",
        triggerPlace: String = "taverna",
        openingLine: String = "Você vai? Tenho um serviço pra quem não tem medo.",
        offerStory: String = "Ele conta a história e oferece o serviço com recompensa clara.",
        hook: String = "nenhum",
    ) = WorldSideQuest(
        id, category, placeId, "Secundária $id", condition,
        "Texto de $id.", "Objetivo de $id.", effects, repeatable, liveEvent,
        archetype, triggerPlace, openingLine, offerStory, hook,
    )

    private fun assertProblem(problems: List<String>, fragment: String) {
        assertTrue(
            "esperava problema contendo '$fragment', veio: $problems",
            problems.any { it.contains(fragment) },
        )
    }

    // ------------------------------------------------------------------ grafo

    @Test fun grafoIntegroPassa() {
        assertEquals(emptyList<String>(), StoryGraphValidator.validate(story()))
    }

    @Test fun cenaInalcancavelEhAcusada() {
        val s = story(scenes = story().scenes + scene("s-orfa", "c2", 9))
        assertProblem(StoryGraphValidator.validate(s), "cena 's-orfa' inalcançável")
    }

    @Test fun cenaSemSaidaESemFinalEhAcusada() {
        val s = story(
            scenes = story().scenes + scene("s-beco", "c2", 9),
            choices = story().choices + choice("ch-beco", "s2", "s-beco"),
        )
        assertProblem(StoryGraphValidator.validate(s), "cena 's-beco' sem saída e sem final")
    }

    @Test fun cicloSemSaidaParaFinalEhAcusado() {
        val s = story(
            scenes = story().scenes + listOf(scene("s-loop1", "c2", 8), scene("s-loop2", "c2", 9)),
            choices = story().choices + listOf(
                choice("ch-loop0", "s2", "s-loop1"),
                choice("ch-loop1", "s-loop1", "s-loop2"),
                choice("ch-loop2", "s-loop2", "s-loop1"),
            ),
        )
        val problems = StoryGraphValidator.validate(s)
        assertProblem(problems, "cena 's-loop1': nenhum caminho leva a um final")
        assertProblem(problems, "cena 's-loop2': nenhum caminho leva a um final")
    }

    @Test fun flagImpossivelEhAcusadaESceneSoPorElaTambem() {
        val s = story(
            choices = story().choices.map {
                if (it.id == "ch3") it.copy(condition = "flag:ninguem-concede") else it
            },
        )
        val problems = StoryGraphValidator.validate(s)
        assertProblem(problems, "flag 'ninguem-concede' nunca é concedida")
        assertProblem(problems, "cena 's3' só é alcançável por condição estruturalmente impossível")
    }

    @Test fun itemMapaSecundariaEReputacaoImpossiveisSaoAcusados() {
        val s = story(
            choices = story().choices + listOf(
                choice("ch-item", "s2", "s4", condition = "item:espada-que-nao-existe"),
                choice("ch-mapa", "s2", "s4", condition = "mapa:lugar-sem-mapa"),
                choice("ch-sq", "s2", "s4", condition = "secundaria:sq-que-nao-existe"),
                choice("ch-rep", "s2", "s4", condition = "reputacao:liga-teste>=99"),
            ),
        )
        val problems = StoryGraphValidator.validate(s, knownSideQuestIds = setOf("sq-teste"))
        assertProblem(problems, "item 'espada-que-nao-existe' nunca é concedido")
        assertProblem(problems, "mapa 'lugar-sem-mapa' nunca é concedido")
        assertProblem(problems, "secundária 'sq-que-nao-existe' não existe no banco do mundo")
        assertProblem(problems, "reputação 99 com 'liga-teste' inalcançável")
    }

    @Test fun flagConcedidaPorSecundariaDoMundoNaoEhImpossivel() {
        val s = story(
            choices = story().choices.map {
                if (it.id == "ch3") it.copy(condition = "flag:treinou-na-trilha") else it
            },
        )
        val bank = listOf(worldQuest(effects = "flag:treinou-na-trilha;xp=5"))
        // Sem o banco, acusa; com o banco, a flag tem quem conceda.
        assertProblem(StoryGraphValidator.validate(s), "flag 'treinou-na-trilha' nunca é concedida")
        assertEquals(
            emptyList<String>(),
            StoryGraphValidator.validate(s, knownSideQuestIds = setOf("sq-teste"), worldSideQuests = bank),
        )
    }

    @Test fun finaisInsuficientesSaoAcusados() {
        val s = story(endings = listOf(ending("e1", "s3"), ending("e2", "s4")))
        assertProblem(StoryGraphValidator.validate(s), "pelo menos 3")
    }

    @Test fun escolhaParaCenaInexistenteEhAcusada() {
        val s = story(choices = story().choices + choice("ch-x", "s2", "s-que-nao-existe"))
        assertProblem(StoryGraphValidator.validate(s), "aponta para cena inexistente 's-que-nao-existe'")
    }

    @Test fun capituloSemCenaEAtoSemCapituloSaoAcusados() {
        val s = story(
            acts = listOf(act(), act("a2", number = 2)),
            chapters = listOf(
                chapter("c1", 1), chapter("c2", 2, targetLevel = 2), chapter("c-vazio", 3),
            ),
        )
        val problems = StoryGraphValidator.validate(s)
        assertProblem(problems, "capítulo 'c-vazio' sem nenhuma cena")
        assertProblem(problems, "ato 'a2' (nº 2) sem nenhum capítulo")
    }

    @Test fun condicaoEEfeitoInvalidosSaoAcusados() {
        val s = story(
            choices = story().choices + listOf(
                choice("ch-cond", "s2", "s4", condition = "magia>=3"),
                choice("ch-cond2", "s2", "s4", condition = "nivel>3"),
                choice("ch-eff", "s2", "s4", effects = "diamantes=5"),
                choice("ch-eff2", "s2", "s4", effects = "xp=-10"),
            ),
        )
        val problems = StoryGraphValidator.validate(s)
        assertProblem(problems, "tipo de condição desconhecido")
        assertProblem(problems, "sintaxe inválida em 'nivel>3'")
        assertProblem(problems, "tipo de efeito desconhecido")
        assertProblem(problems, "xp inválido")
    }

    @Test fun xpAcimaDoTetoDoNivelAlvoEhAcusado() {
        // Capítulo c1 tem nível-alvo 1: teto de um nível = 10 XP.
        val s = story(
            choices = story().choices.map {
                if (it.id == "ch1") it.copy(effects = "flag:viu-o-sinal;xp=50") else it
            },
        )
        assertProblem(StoryGraphValidator.validate(s), "concede 50 XP, acima do teto")
    }

    @Test fun secundariaEmbutidaNaCampanhaEhAcusadaComoDeprecada() {
        val s = story(
            sideQuests = listOf(
                StorySideQuest("sq-embutida", "c1", "Embutida", "", "texto", "objetivo", "xp=5"),
            ),
        )
        assertProblem(StoryGraphValidator.validate(s), "[deprecado] secundária 'sq-embutida'")
    }

    @Test fun historiaSemCenasEhAcusada() {
        val s = story(scenes = emptyList(), choices = emptyList(), endings = emptyList())
        assertProblem(StoryGraphValidator.validate(s), "sem cena inicial")
    }

    // ------------------------------------------------- banco do mundo (validador)

    @Test fun bancoDoMundoIntegroPassa() {
        val bank = listOf(
            worldQuest(),
            worldQuest(
                id = "sq-alta", category = "caca", condition = "nivel>=10",
                effects = "ouro=400;xp=40", repeatable = "cooldown:7", liveEvent = "!neblina-fechada",
            ),
            worldQuest(
                id = "sq-prova", category = "habilidade", condition = "nivel>=4;nivel<=5",
                effects = "conhecimento=trilha;xp=10", hook = "prova-pericia",
                archetype = "cacador-ferido", triggerPlace = "mato",
            ),
        )
        assertEquals(
            emptyList<String>(),
            StoryGraphValidator.validateWorldSideQuests(
                bank, knownPlaceIds = setOf("cidade-teste"), knownFactionIds = setOf("liga-teste"),
            ),
        )
    }

    @Test fun bancoDoMundoAcusaCadaDefeito() {
        val bank = listOf(
            worldQuest(id = "sq-dup"),
            worldQuest(id = "sq-dup"),
            worldQuest(id = "sq-cat", category = "magia"),
            worldQuest(id = "sq-local", placeId = "cidade-que-nao-existe"),
            worldQuest(id = "sq-faccao", effects = "reputacao:faccao-fantasma:+2"),
            worldQuest(id = "sq-cond", condition = "sorte>=3"),
            worldQuest(id = "sq-eff", effects = "gemas=3"),
            worldQuest(id = "sq-rica", effects = "ouro=9999;xp=999"),
            worldQuest(id = "sq-rep", repeatable = "as-vezes"),
            worldQuest(id = "sq-evento", liveEvent = "!!feira"),
            worldQuest(id = "sq-sem-arquetipo", archetype = ""),
            worldQuest(id = "sq-sem-lugar", triggerPlace = "canto da taverna"),
            worldQuest(id = "sq-sem-fala", openingLine = ""),
            worldQuest(id = "sq-sem-historia", offerStory = " "),
            worldQuest(id = "sq-gancho", hook = "destino"),
            worldQuest(
                id = "sq-prova-fora", category = "habilidade",
                condition = "nivel>=7", hook = "prova-pericia",
            ),
            worldQuest(id = "sq-hab-sem-gancho", category = "habilidade", hook = "nenhum"),
            worldQuest(id = "sq-pericia", effects = "pericia=trilha"),
        )
        val problems = StoryGraphValidator.validateWorldSideQuests(
            bank, knownPlaceIds = setOf("cidade-teste"), knownFactionIds = setOf("liga-teste"),
        )
        assertProblem(problems, "id duplicado: 'sq-dup'")
        assertProblem(problems, "categoria inválida 'magia'")
        assertProblem(problems, "local 'cidade-que-nao-existe' não existe")
        assertProblem(problems, "facção desconhecida 'faccao-fantasma'")
        assertProblem(problems, "tipo de condição desconhecido")
        assertProblem(problems, "tipo de efeito desconhecido")
        assertProblem(problems, "acima do teto da faixa de nível 1")
        assertProblem(problems, "repetibilidade inválida 'as-vezes'")
        assertProblem(problems, "evento_vivo mal formado '!!feira'")
        assertProblem(problems, "arquétipo ausente ou inválido")
        assertProblem(problems, "lugar_gatilho ausente ou inválido")
        assertProblem(problems, "fala_abertura vazia")
        assertProblem(problems, "historia_oferta vazia")
        assertProblem(problems, "gancho inválido 'destino'")
        assertProblem(problems, "prova-pericia fora da faixa de múltiplo de 5")
        assertProblem(problems, "categoria habilidade exige gancho")
        assertProblem(problems, "concede perícia/habilidade fora da regra")
    }

    // --------------------------------------------------------------- simulador

    @Test fun simuladorChegaAUmFinalSemApi() {
        val result = StorySimulator.run(story(), hero, seed = 7)
        assertNotNull(result.endingId)
        assertFalse(result.stuck)
        assertEquals(0, result.apiCalls)
        assertEquals(listOf("c1", "c2"), result.chaptersVisited)
        assertTrue(result.xp >= 5)
        assertTrue(result.finalLevel >= 1)
    }

    @Test fun simuladorEhDeterministicoPorSemente() {
        val a = StorySimulator.run(story(), hero, seed = 42, worldSideQuests = listOf(worldQuest()))
        val b = StorySimulator.run(story(), hero, seed = 42, worldSideQuests = listOf(worldQuest()))
        assertEquals(a, b)
    }

    @Test fun simuladorFazSecundariaDoMundoEDestravaGatilhoDaPrincipal() {
        // Único caminho adiante exige a secundária do mundo concluída.
        val s = story(
            choices = listOf(
                choice("ch1", "s1", "s2"),
                choice("ch3", "s2", "s3", condition = "secundaria:sq-teste"),
                choice("ch4", "s2", "s4", condition = "secundaria:sq-teste"),
                choice("ch5", "s2", "s5", condition = "secundaria:sq-teste"),
            ),
        )
        val result = StorySimulator.run(
            s, hero, seed = 3, sideQuestChance = 1.0, worldSideQuests = listOf(worldQuest()),
        )
        assertFalse(result.stuck)
        assertNotNull(result.endingId)
        assertEquals(listOf("sq-teste"), result.sideQuestsDone)
        assertEquals(30, result.worldSideQuestGold)
        assertEquals(5, result.worldSideQuestXp)
    }

    @Test fun secundariaDoMundoNaoRepetivelNaoRedisparaEmNovaChegada() {
        // Dois capítulos na mesma cidade: cena-gatilho nas duas chegadas, conclui uma.
        val result = StorySimulator.run(
            story(), hero, seed = 5, sideQuestChance = 1.0,
            worldSideQuests = listOf(worldQuest()),
        )
        assertEquals(1, result.sideQuestCompletions["sq-teste"])
        assertEquals(30, result.worldSideQuestGold)
    }

    @Test fun secundariaRepetivelRepeteEntreCapitulos() {
        val result = StorySimulator.run(
            story(), hero, seed = 5, sideQuestChance = 1.0,
            worldSideQuests = listOf(worldQuest(repeatable = "sim")),
        )
        // Chegada no capítulo 1 e chegada no capítulo 2 (mesma cidade).
        // Retorno decrescente igual ao motor: 30 + 30/2 = 45 de ouro.
        assertEquals(2, result.sideQuestCompletions["sq-teste"])
        assertEquals(45, result.worldSideQuestGold)
    }

    @Test fun eventoVivoMudaDisponibilidadeEntreSementes() {
        val bank = listOf(worldQuest(liveEvent = "feira-da-cidade"))
        val comEvento = (1L..40L).map {
            StorySimulator.run(story(), hero, seed = it, sideQuestChance = 1.0, worldSideQuests = bank)
        }
        assertTrue(
            "alguma semente deveria abrir a secundária pelo evento",
            comEvento.any { it.sideQuestsDone.contains("sq-teste") },
        )
        assertTrue(
            "alguma semente deveria manter a secundária fechada sem o evento",
            comEvento.any { !it.sideQuestsDone.contains("sq-teste") },
        )
        assertTrue(comEvento.all { it.apiCalls == 0 })
    }

    @Test fun simuladorDetectaTravadoSemEscolhaESemFinal() {
        val s = story(
            choices = listOf(
                choice("ch1", "s1", "s2", condition = "flag:ninguem-concede"),
                choice("ch4", "s2", "s4"),
                choice("ch5", "s2", "s5"),
                choice("ch3", "s2", "s3"),
            ),
        )
        val result = StorySimulator.run(s, hero, seed = 1)
        assertTrue(result.stuck)
        assertEquals("s1", result.stuckSceneId)
        assertNull(result.endingId)
        assertNotNull(result.stuckReason)
    }

    @Test fun simuladorRespeitaTetoDePassosEmLoop() {
        val s = story(
            choices = listOf(
                choice("ch1", "s1", "s2"),
                choice("ch2", "s2", "s1"),
            ),
        )
        val result = StorySimulator.run(s, hero, seed = 1, maxSteps = 50)
        assertTrue(result.stuck)
        assertTrue(result.stuckReason!!.contains("teto de 50 passos"))
    }

    @Test fun curvaDeNivelBateComContrato() {
        // 2.320 XP = nível 30; um XP a menos ainda é 29.
        val rich = story(
            choices = listOf(
                choice("ch1", "s1", "s2", effects = "xp=2320"),
                choice("ch4", "s2", "s4"),
                choice("ch5", "s2", "s5"),
                choice("ch3", "s2", "s3"),
            ),
        )
        assertEquals(30, StorySimulator.run(rich, hero, seed = 1).finalLevel)
        val almost = story(
            choices = listOf(
                choice("ch1", "s1", "s2", effects = "xp=2169"),
                choice("ch4", "s2", "s4"),
                choice("ch5", "s2", "s5"),
                choice("ch3", "s2", "s3"),
            ),
        )
        // Limiar do nível 29 = 2.170 XP; 2.169 ainda é nível 28.
        assertEquals(28, StorySimulator.run(almost, hero, seed = 1).finalLevel)
    }

    @Test fun cenaGatilhoRespeitaTetoPorCapituloEMedeFrequencia() {
        // Cinco chegadas alternando de lugar no mesmo capítulo, banco cheio:
        // anti-spam segura em 2 cenas-gatilho no capítulo.
        val s = story(
            chapters = listOf(chapter("c1", 1)),
            scenes = listOf(
                scene("s1", "c1", 1, placeId = "cidade-teste"),
                scene("s2", "c1", 2, placeId = "vila-teste"),
                scene("s3", "c1", 3, placeId = "cidade-teste"),
                scene("s4", "c1", 4, placeId = "vila-teste"),
                scene("s5", "c1", 5, placeId = "cidade-teste"),
                scene("s6", "c1", 6, placeId = "cidade-teste"),
                scene("s7", "c1", 7, placeId = "cidade-teste"),
            ),
            choices = listOf(
                choice("ch1", "s1", "s2"),
                choice("ch2", "s2", "s3"),
                choice("ch3", "s3", "s4"),
                choice("ch4", "s4", "s5"),
                choice("ch5", "s4", "s6"),
                choice("ch6", "s4", "s7"),
            ),
            endings = listOf(ending("e1", "s5"), ending("e2", "s6"), ending("e3", "s7")),
        )
        val bank = (1..10).map { worldQuest(id = "sq-$it") } +
            (1..10).map { worldQuest(id = "sq-vila-$it", placeId = "vila-teste") }
        val result = StorySimulator.run(s, hero, seed = 9, sideQuestChance = 1.0, worldSideQuests = bank)
        assertEquals(StorySimulator.MAX_TRIGGER_SCENES_PER_CHAPTER, result.triggerScenesFired)
        assertEquals(StorySimulator.MAX_TRIGGER_SCENES_PER_CHAPTER, result.maxTriggersInChapter)
        assertEquals(2.0, result.averageTriggersPerChapter, 0.001)
        assertEquals(mapOf("c1" to 2), result.triggersPerChapter)
        assertEquals(result.triggerScenesFired, result.triggerScenesAccepted)
    }

    @Test fun politicaRecusaEAdiaCenasGatilho() {
        val bank = listOf(worldQuest())
        val results = (1L..30L).map {
            StorySimulator.run(story(), hero, seed = it, sideQuestChance = 0.0, worldSideQuests = bank)
        }
        assertTrue(results.all { it.triggerScenesAccepted == 0 })
        assertTrue(
            "adiar deveria acontecer em alguma semente",
            results.any { it.triggerScenesPostponed > 0 },
        )
        assertTrue(
            "recusar deveria acontecer em alguma semente",
            results.any { it.triggerScenesRefused > 0 },
        )
        assertTrue(results.all {
            it.triggerScenesFired ==
                it.triggerScenesAccepted + it.triggerScenesRefused + it.triggerScenesPostponed
        })
    }

    @Test fun encontroAleatorioDisparaNoCaminhoComRecompensa() {
        val bank = listOf(
            worldQuest(
                id = "sq-resgate", category = "ajuda", placeId = "outra-cidade",
                effects = "ouro=40;xp=5", archetype = "peregrino",
                triggerPlace = "mato", hook = "encontro-aleatorio",
            ),
        )
        val results = (1L..60L).map {
            StorySimulator.run(story(), hero, seed = it, sideQuestChance = 1.0, worldSideQuests = bank)
        }
        val comEncontro = results.filter { it.randomEncountersFired > 0 }
        assertTrue("encontro aleatório deveria disparar em alguma semente", comEncontro.isNotEmpty())
        assertTrue(comEncontro.all { it.sideQuestsDone.contains("sq-resgate") })
        assertTrue(comEncontro.all { it.worldSideQuestGold >= 40 })
        assertTrue(
            "encontro é tempero: nem toda semente dispara",
            results.any { it.randomEncountersFired == 0 },
        )
    }

    @Test fun provaPericiaSoDisparaNaFaixaDoMultiploDeCinco() {
        val bank = listOf(
            worldQuest(
                id = "sq-prova", category = "habilidade", condition = "nivel>=4",
                effects = "conhecimento=trilha;xp=10", hook = "prova-pericia",
                archetype = "cacador-ferido", triggerPlace = "mato",
            ),
        )
        // Nível 1: fora da faixa, cena não dispara.
        val cedo = StorySimulator.run(story(), hero, seed = 2, sideQuestChance = 1.0, worldSideQuests = bank)
        assertEquals(0, cedo.triggerScenesFired)
        // História que começa no nível 4: faixa de chegada ao 5, dispara e aceita.
        val naFaixa = StorySimulator.run(
            story(levelMin = 4), hero, seed = 2, sideQuestChance = 1.0, worldSideQuests = bank,
        )
        assertEquals(1, naFaixa.triggerScenesAccepted)
        assertEquals(listOf("sq-prova"), naFaixa.sideQuestsDone)
    }

    // ------------------------------------------------- improvisação (mini-LLM)

    /** Mock determinístico do mini-LLM: veste a cena com raça/classe, sem mudar fato. */
    private val mockImproviser = object : SceneImproviser {
        override fun improvise(packet: ScenePacket): String =
            "A fumaça da ${packet.triggerPlace} arde nos olhos. ${packet.npcName} " +
                "mede você de cima a baixo — um ${packet.race} ${packet.clazz} não passa " +
                "despercebido. \"${packet.openingLine}\" ${packet.offerStory} " +
                "Se cumprir, são ${packet.rewardSummary}, nem uma moeda a mais."
    }

    private fun packet() = ScenePacket(
        questId = "sq-teste", archetype = "velho-barbado-taverna",
        npcName = "velho barbado taverna", npcAppearance = "",
        placeId = "cidade-teste", triggerPlace = "taverna",
        openingLine = "Você vai? Tenho um serviço pra quem não tem medo.",
        offerStory = "Ele conta a história e oferece o serviço com recompensa clara.",
        objective = "Objetivo de sq-teste.",
        rewardSummary = "30 moedas de ouro e 5 de experiência",
        characterName = "Teste", race = "humano", clazz = "guerreiro",
        profession = "ferreiro", level = 1, homeKingdom = "reino-teste",
        knownPlaceIds = setOf("cidade-teste"),
        forbidden = listOf("não nomear lugar fora dos lugares conhecidos"),
    )

    private val allPlaceNames = mapOf(
        "cidade-teste" to "Cidade Teste",
        "vale-sombrio" to "Vale Sombrio",
    )

    @Test fun improvisacaoValidaPassa() {
        val text = mockImproviser.improvise(packet())
        assertEquals(
            emptyList<String>(),
            ImprovisationValidator.validate(packet(), text, allPlaceNames),
        )
    }

    @Test fun improvisacaoRejeitaVazioGiganteEVazamentoERecompensaDivergente() {
        assertProblem(
            ImprovisationValidator.validate(packet(), "  ", allPlaceNames), "texto vazio",
        )
        assertProblem(
            ImprovisationValidator.validate(packet(), "a".repeat(2001), allPlaceNames),
            "texto gigante",
        )
        assertProblem(
            ImprovisationValidator.validate(
                packet(), "Ele sussurra sobre o Vale Sombrio e seus tesouros.", allPlaceNames,
            ),
            "nomeia 'Vale Sombrio'",
        )
        assertProblem(
            ImprovisationValidator.validate(
                packet(), "Prometo 500 moedas de ouro pelo serviço.", allPlaceNames,
            ),
            "promete 500 de ouro, divergente",
        )
        assertProblem(
            ImprovisationValidator.validate(
                packet(), "Isso rende 99 de experiência, fácil.", allPlaceNames,
            ),
            "promete 99 de experiência/XP, divergente",
        )
    }

    @Test fun simuladorComESemImprovisadorTerminaIgualSemApi() {
        val bank = listOf(worldQuest())
        val sem = StorySimulator.run(story(), hero, seed = 11, sideQuestChance = 1.0, worldSideQuests = bank)
        val com = StorySimulator.run(
            story(), hero, seed = 11, sideQuestChance = 1.0, worldSideQuests = bank,
            improviser = mockImproviser, allPlaceNames = allPlaceNames,
        )
        assertEquals(sem.endingId, com.endingId)
        assertEquals(sem.xp, com.xp)
        assertEquals(sem.gold, com.gold)
        assertEquals(sem.choicesMade, com.choicesMade)
        assertEquals(sem.sideQuestCompletions, com.sideQuestCompletions)
        assertEquals(0, sem.apiCalls)
        assertEquals(0, com.apiCalls)
        assertTrue(com.improvisedScenesAccepted > 0)
        assertEquals(0, com.improvisedScenesRejected)
        assertTrue(com.triggerSceneTexts.first().contains("humano guerreiro"))
        // Cartão de cena mínimo medido de verdade (meta ≤ ~600 além do system Lite).
        assertTrue("cartão medido: ${com.maxSceneCardChars}", com.maxSceneCardChars > 0)
        println("CARTAO_CENA_CHARS=" + com.maxSceneCardChars)
        println("CENA_BASE=" + sem.triggerSceneTexts.first().replace("\n", " | "))
        println("CENA_IMPROVISADA_MOCK=" + com.triggerSceneTexts.first())
    }

    @Test fun mockQueVazaLugarDesconhecidoEhRejeitadoECaiNoTextoBase() {
        val leaking = object : SceneImproviser {
            override fun improvise(packet: ScenePacket): String =
                "O velho aponta para o norte: \"O Vale Sombrio guarda o resto do pagamento.\""
        }
        val result = StorySimulator.run(
            story(), hero, seed = 11, sideQuestChance = 1.0,
            worldSideQuests = listOf(worldQuest()),
            improviser = leaking, allPlaceNames = allPlaceNames,
        )
        assertEquals(0, result.improvisedScenesAccepted)
        assertTrue(result.improvisedScenesRejected > 0)
        // Jogador vê o texto-base autorado, sem o vazamento.
        assertTrue(result.triggerSceneTexts.none { it.contains("Vale Sombrio") })
        assertTrue(result.triggerSceneTexts.first().contains("Você vai?"))
        assertEquals(0, result.apiCalls)
    }

    // ------------------------------------------------------- subida 1→99

    /**
     * Fixture sintética de faixas (o banco real estendido 31–99 é de outra frente;
     * o harness é o mesmo que o coordenador roda com os dados reais): uma
     * secundária por nível pagando exatamente o custo do nível, mais prova-pericia
     * em cada faixa de múltiplo de 5 até 95.
     */
    private fun syntheticClimbBank(): List<WorldSideQuest> {
        val quests = mutableListOf<WorldSideQuest>()
        for (level in 1..98) {
            val cost = when {
                level == 1 -> 10
                level == 2 -> 15
                level == 3 -> 20
                level == 4 -> 25
                level == 5 -> 30
                else -> 5 * (level + 1)
            }
            quests += worldQuest(
                id = "sq-faixa-$level",
                condition = "nivel>=$level;nivel<=${level + 4}",
                effects = "xp=$cost;ouro=10;reputacao:liga-teste:+1",
            )
        }
        for (multiple in 5..95 step 5) {
            quests += worldQuest(
                id = "sq-prova-$multiple", category = "habilidade",
                condition = "nivel>=${multiple - 1};nivel<=$multiple",
                effects = "conhecimento=prova-$multiple",
                hook = "prova-pericia", archetype = "mestre-de-armas",
                triggerPlace = "praca",
            )
        }
        return quests
    }

    @Test fun subidaCompletaAte99ComClassesDiferentes() {
        val bank = syntheticClimbBank()
        val characters = listOf(
            hero,
            hero.copy(name = "Maga", race = "elfo", clazz = "mago", profession = "escriba"),
            hero.copy(name = "Anão", race = "anao", clazz = "clerigo", profession = "mineiro"),
        )
        for ((index, character) in characters.withIndex()) {
            val result = StoryClimbHarness.simulateClimb(
                bank, character, seed = 100L + index, story = story(),
            )
            assertFalse("travou: ${result.stuckReason}", result.stuck)
            assertEquals(99, result.reachedLevel)
            assertTrue("xp ${result.xp} deveria ser >= 24745", result.xp >= 24_745)
            assertEquals(0, result.apiCalls)
            // Sem farm: nenhuma repetível na fixture, XP de repetível é zero.
            assertEquals(0, result.xpFromRepeatable)
            // Cidade muda com reputação: subir dentro dela acumula reputação.
            assertTrue((result.reputationByFaction["liga-teste"] ?: 0) > 50)
        }
        assertEquals(
            emptyList<String>(),
            StoryGraphValidator.climbCoverageProblems(bank, characters),
        )
    }

    @Test fun coberturaAcusaFaixaSemGatilhoEProvaFaltando() {
        val bank = syntheticClimbBank().filter {
            it.id != "sq-prova-50" && !it.id.startsWith("sq-faixa-6")
        }
        // Sem faixas 60–69 (ids sq-faixa-6x), níveis altos ficam sem gatilho próprio;
        // a janela nivel<=L+4 das vizinhas não cobre tudo.
        val problems = StoryGraphValidator.climbCoverageProblems(bank, listOf(hero))
        assertProblem(problems, "sem prova-pericia na faixa do nível 50")
        assertTrue(problems.any { it.contains("sem gatilho de secundária") })
    }

    @Test fun repetivelComRetornoDecrescenteNaoSustentaSubidaSozinha() {
        // Só uma repetível: retorno decrescente mata o farm, subida trava cedo.
        val bank = listOf(
            worldQuest(id = "sq-farm", effects = "xp=50;ouro=50", repeatable = "sim"),
        )
        val result = StoryClimbHarness.simulateClimb(
            bank, hero, seed = 1, maxArrivals = 300,
        )
        assertTrue(result.stuck)
        assertTrue(
            "nível ${result.reachedLevel} com farm puro deveria ficar baixo",
            result.reachedLevel < 20,
        )
        assertEquals(0, result.apiCalls)
    }

    @Test fun curvaAte99BateComContrato() {
        // Custo 5×(L+1): nível 99 = 24.745 XP totais (fixture paga o custo exato).
        val bank = syntheticClimbBank()
        val result = StoryClimbHarness.simulateClimb(bank, hero, seed = 7)
        assertFalse(result.stuck)
        assertEquals(99, result.reachedLevel)
        assertTrue(result.xp >= 24_745)
    }

    @Test fun subidaSemSairDoPerimetroCidadeEArredores() {
        // Banco misturado com outra cidade: perímetro recorta cidade + arredores
        // (fazenda/ponte/mata do entorno) e a subida 1→99 fecha sem sair dele.
        val bank = syntheticClimbBank() + (1..98).map { level ->
            worldQuest(
                id = "sq-outra-cidade-$level", placeId = "outra-cidade",
                condition = "nivel>=$level", effects = "xp=999",
            )
        }
        val perimeter = setOf("cidade-teste", "fazenda-teste", "ponte-teste", "mata-teste")
        val result = StoryClimbHarness.simulateClimb(
            bank, hero, seed = 3, perimeterPlaceIds = perimeter,
        )
        assertFalse("travou: ${result.stuckReason}", result.stuck)
        assertEquals(99, result.reachedLevel)
        assertEquals(perimeter, result.perimeterPlaceIds)
        assertTrue(result.sideQuestCompletions.keys.none { it.startsWith("sq-outra-cidade") })
        assertEquals(0, result.apiCalls)
        assertEquals(
            emptyList<String>(),
            StoryGraphValidator.climbCoverageProblems(bank, listOf(hero), perimeterPlaceIds = perimeter),
        )
        // Perímetro errado (só a outra cidade, sem prova) acusa na cobertura.
        val problems = StoryGraphValidator.climbCoverageProblems(
            bank, listOf(hero), perimeterPlaceIds = setOf("outra-cidade"),
        )
        assertTrue(problems.any { it.contains("sem prova-pericia") })
    }

    @Test fun entradaEmQualquerNivelEncontraGatilhoDaFaixaDeImediato() {
        val bank = syntheticClimbBank()
        for (entryLevel in listOf(1, 12, 30, 55, 80)) {
            val result = StoryClimbHarness.simulateClimb(
                bank, hero, seed = 21, startLevel = entryLevel,
                targetLevel = minOf(99, entryLevel + 3),
                perimeterPlaceIds = setOf("cidade-teste"),
                externalFame = 100,
            )
            assertFalse("nível $entryLevel travou: ${result.stuckReason}", result.stuck)
            assertEquals(minOf(99, entryLevel + 3), result.reachedLevel)
            // Primeira cena já é da faixa dele: nenhuma missão baixa obrigatória.
            val faixa = result.firstTriggerFaixa!!
            assertTrue(
                "entrada nível $entryLevel, primeira faixa $faixa",
                faixa in (entryLevel - 4)..entryLevel,
            )
            assertEquals(0, result.apiCalls)
        }
    }

    @Test fun famaDeForaNaoDestravaReputacaoLocalNemTravaFaixa() {
        val bank = syntheticClimbBank() + worldQuest(
            id = "sq-so-reputacao-local", condition = "nivel>=12;reputacao:liga-teste>=50",
            effects = "xp=999;ouro=100",
        )
        val result = StoryClimbHarness.simulateClimb(
            bank, hero, seed = 4, startLevel = 12, targetLevel = 15,
            perimeterPlaceIds = setOf("cidade-teste"), externalFame = 100,
        )
        assertFalse(result.stuck)
        assertEquals(15, result.reachedLevel)
        // Fama 100 não vira reputação local: a missão de reputação não disparou,
        // mas a faixa normal sustentou a subida sem travar.
        assertFalse(result.sideQuestCompletions.containsKey("sq-so-reputacao-local"))
        assertEquals(100, result.externalFame)
    }

    @Test fun retornoACidadeNatalEmNivelAltoTemFaixaCorrespondente() {
        val result = StoryClimbHarness.simulateClimb(
            syntheticClimbBank(), hero, seed = 8, startLevel = 55, targetLevel = 60,
            perimeterPlaceIds = setOf("cidade-teste"),
        )
        assertFalse(result.stuck)
        assertEquals(60, result.reachedLevel)
        assertTrue(result.firstTriggerFaixa!! in 51..55)
    }

    @Test fun viagemEntreCidadesProgrideComMissoesDeCaminho() {
        // Cidade A -> estrada -> ponte -> cidade B, missões de caminho por faixa.
        val places = listOf("cidade-a", "estrada-teste", "ponte-teste", "cidade-b")
        val bank = places.flatMap { place ->
            (1..20).map { level ->
                worldQuest(
                    id = "sq-$place-$level", placeId = place,
                    condition = "nivel>=$level;nivel<=${level + 4}",
                    effects = "xp=${10 + level * 5};ouro=${level * 10}",
                    triggerPlace = if (place.startsWith("cidade")) "praca" else "estrada",
                )
            }
        }
        val result = StoryTravelHarness.simulateTravel(
            bank, hero, seed = 6, route = places, startLevel = 10, laps = 3,
        )
        assertTrue("deveria progredir: ${result.startLevel} -> ${result.endLevel}",
            result.endLevel > result.startLevel)
        assertTrue(result.xpGained > 0)
        assertTrue(result.goldGained > 0)
        assertEquals(places.toSet(), result.triggersByPlace.keys)
        assertEquals(0, result.apiCalls)
        // Números de economia por faixa no resultado, sem problema de escala.
        assertTrue(result.economyByBand.isNotEmpty())
        assertTrue(result.economyByBand.all { it.goldAverage > 0 })
        assertEquals(emptyList<String>(), result.economyProblems)
    }

    @Test fun economiaAcusaMiseriaFortunaEItemForaDaJanela() {
        val bank = listOf(
            worldQuest(id = "sq-fortuna", condition = "nivel>=2", effects = "ouro=5000"),
            worldQuest(id = "sq-miseria", condition = "nivel>=60", effects = "ouro=10;xp=100"),
            worldQuest(
                id = "sq-item-fora", category = "item", condition = "nivel>=10",
                effects = "item=espada-nivel-80",
            ),
            worldQuest(
                id = "sq-item-na-janela", category = "item", condition = "nivel>=30",
                effects = "item=espada-nivel-32;ouro=300",
            ),
            worldQuest(id = "sq-ajuda-sem-ouro", category = "ajuda", condition = "nivel>=60",
                effects = "xp=100"),
        )
        val problems = StoryEconomyAudit.auditRewards(bank)
        assertProblem(problems, "fortuna para o nível")
        assertProblem(problems, "miséria para o nível")
        assertProblem(problems, "fora da janela da faixa")
        assertTrue(problems.none { it.contains("sq-item-na-janela") })
        assertTrue(problems.none { it.contains("sq-ajuda-sem-ouro") })
        val curve = StoryEconomyAudit.rewardCurve(bank)
        assertTrue(curve.any { it.bandLevel == 60 && it.questCount == 2 })
    }

    @Test fun duplicidadeDisfarcadaEntreCidadesEhAcusada() {
        val original = worldQuest(
            id = "sq-ervas-orvass", category = "ajuda", placeId = "orvass",
            condition = "nivel>=3", effects = "ouro=40;xp=10",
            archetype = "viuva", triggerPlace = "mercado",
            openingLine = "Meu filho arde em febre, preciso das ervas da mata.",
            offerStory = "A viúva conta que o filho adoeceu e pede ervas medicinais " +
                "da mata atrás da fazenda, antes do anoitecer.",
        ).copy(
            title = "Ervas para o filho doente",
            objective = "Colher ervas medicinais na mata e entregar à viúva",
            text = "A viúva espera na banca do mercado com o lenço torcido nas mãos.",
        )
        // Mesma missão, nome de NPC/cidade trocado: não conta como nova.
        val disfarcada = original.copy(
            id = "sq-ervas-brumafunda", placeId = "brumafunda",
            openingLine = "Minha filha arde em febre, preciso das ervas da mata.",
            offerStory = "A viúva conta que a filha adoeceu e pede ervas medicinais " +
                "da mata atrás da fazenda, antes do anoitecer.",
        )
        val diferente = worldQuest(
            id = "sq-escolta", category = "dinheiro", placeId = "brumafunda",
            condition = "nivel>=8", effects = "ouro=200;xp=30",
            archetype = "mercador", triggerPlace = "portao",
            openingLine = "Minha caravana parte ao amanhecer e falta escolta armada.",
            offerStory = "O mercador oferece pagamento para guardar os carros de " +
                "especiarias na estrada de pedra até a ponte de madeira.",
        ).copy(
            title = "Escolta da caravana de especiarias",
            objective = "Escoltar a caravana pela estrada até a ponte",
            text = "Carros carregados de sacas perfumadas esperam junto ao portão.",
        )
        val problems = StorySimilarityAudit.auditDuplicates(
            mapOf(
                "orvass" to listOf(original),
                "brumafunda" to listOf(disfarcada, diferente),
            ),
        )
        assertProblem(problems, "mesmo enredo disfarçado")
        assertTrue(problems.none { it.contains("sq-escolta") })
        // Dentro da mesma cidade também acusa (cidade-modelo nesta onda).
        val interna = StorySimilarityAudit.auditDuplicates(
            mapOf("orvass" to listOf(original, disfarcada.copy(placeId = "orvass"))),
        )
        assertProblem(interna, "mesmo enredo disfarçado")
    }

    @Test fun cacaPadraoRendeNaEscalaDaFaixaComFreioAntiFarm() {
        assertEquals(
            emptyList<String>(),
            StoryHuntingHarness.auditHuntingTable(StoryHuntingHarness.standardTable()),
        )
        // Tabela quebrada é acusada.
        val broken = listOf(
            HuntingBand(bandLevel = 1, goldPerHunt = 5000, xpPerHunt = 5),
            HuntingBand(bandLevel = 50, goldPerHunt = 10, xpPerHunt = 9999),
        )
        val problems = StoryHuntingHarness.auditHuntingTable(broken)
        assertProblem(problems, "fora da escala da economia")
        assertProblem(problems, "renda cai na faixa 50")
        assertProblem(problems, "caça vira atalho de subida")

        // 20 caçadas seguidas na mesma faixa: escassez morde, renda real fica
        // muito abaixo de 20× a tabela — farm da mesma caça não sustenta.
        val result = StoryHuntingHarness.simulateHuntingIncome(
            hero, seed = 5, startLevel = 30, hunts = 20,
        )
        val tableGold = StoryHuntingHarness.standardTable()
            .first { it.bandLevel == 30 }.goldPerHunt
        assertEquals(20, result.huntsCompleted)
        assertTrue(result.scarcityHits > 0)
        assertTrue(
            "renda ${result.totalGold} deveria ser < metade de ${20 * tableGold}",
            result.totalGold < 10 * tableGold,
        )
        assertTrue(result.totalGold > 0)
        assertEquals(0, result.apiCalls)
        // Faixa alta rende mais por caçada que faixa baixa (escala por nível).
        val low = StoryHuntingHarness.simulateHuntingIncome(hero, seed = 5, startLevel = 5, hunts = 3)
        val high = StoryHuntingHarness.simulateHuntingIncome(hero, seed = 5, startLevel = 80, hunts = 3)
        assertTrue(high.totalGold > low.totalGold * 5)
    }

    @Test fun duplicidadeNaoAcusaCacaPadraoRepetidaEntreCidades() {
        val caca = worldQuest(
            id = "caca-lobos", category = "caca", placeId = "orvass",
            condition = "nivel>=5", effects = "ouro=100;xp=10",
            archetype = "cacador-ferido", triggerPlace = "mata",
            openingLine = "Lobos rondam a mata e pagam por cada pele.",
            offerStory = "O caçador conta que a alcateia cresceu e a cidade paga " +
                "recompensa por pele de lobo trazida da mata.",
        ).copy(title = "Peles de lobo", objective = "Caçar lobos na mata")
        val mesmaEmOutraCidade = caca.copy(id = "caca-lobos-2", placeId = "brumafunda")
        // Sistema padrão: repetir a mecânica entre cidades é o desenho.
        assertEquals(
            emptyList<String>(),
            StorySimilarityAudit.auditDuplicates(
                mapOf("orvass" to listOf(caca), "brumafunda" to listOf(mesmaEmOutraCidade)),
            ),
        )
        // Se pedirem para incluir, aí sim acusa.
        assertProblem(
            StorySimilarityAudit.auditDuplicates(
                mapOf("orvass" to listOf(caca), "brumafunda" to listOf(mesmaEmOutraCidade)),
                excludeStandardHunting = false,
            ),
            "mesmo enredo disfarçado",
        )
    }

    @Test fun mesmoVerboMecanicoComEnredoNovoPassa() {
        // Escoltar pode repetir: o que não pode é o mesmo enredo.
        val escoltaCaravana = worldQuest(
            id = "sq-escolta-caravana", category = "dinheiro", placeId = "orvass",
            condition = "nivel>=8", effects = "ouro=200;xp=30",
            archetype = "mercador", triggerPlace = "portao",
            openingLine = "Minha caravana de especiarias parte ao amanhecer.",
            offerStory = "O mercador teme salteadores na estrada de pedra e paga " +
                "guarda armada até a ponte de madeira sobre o rio.",
        ).copy(
            title = "Escolta da caravana de especiarias",
            objective = "Escoltar a caravana pela estrada até a ponte",
            text = "Carros de sacas perfumadas esperam junto ao portão da cidade.",
        )
        val escoltaNoiva = worldQuest(
            id = "sq-escolta-noiva", category = "dinheiro", placeId = "brumafunda",
            condition = "nivel>=8", effects = "ouro=200;xp=30",
            archetype = "viuva", triggerPlace = "praca",
            openingLine = "Minha neta casa na aldeia vizinha e a névoa fechou a trilha.",
            offerStory = "A avó pede companhia para a noiva atravessar o brejo " +
                "antes da cerimônia, com o vestido bordado guardado em pano encerado.",
        ).copy(
            title = "A noiva do brejo",
            objective = "Escoltar a noiva pela trilha do brejo até a aldeia",
            text = "Sinos da capela chamam ao longe enquanto a névoa sobe do brejo.",
        )
        assertEquals(
            emptyList<String>(),
            StorySimilarityAudit.auditDuplicates(
                mapOf("orvass" to listOf(escoltaCaravana), "brumafunda" to listOf(escoltaNoiva)),
            ),
        )
    }

    @Test fun fluxoDeUpgradeComMapaEscuroEProgressoParcial() {
        val recipe = UpgradeRecipe("conjunto-teste", mapOf("gemas" to 50, "aco-forte" to 30))
        val sources = listOf(
            MaterialSource("gemas", "mina-conhecida", "Mina Conhecida"),
            MaterialSource("aco-forte", "forja-oculta", "Forja Oculta"),
        )
        val result = StoryUpgradeHarness.simulateUpgradeFlow(
            recipe, sources, hero, level = 30,
            knownMaps = setOf("mina-conhecida"), seed = 3,
        )
        assertTrue(result.complete)
        assertTrue(result.upgradeApplied)
        assertEquals(50, result.materialsCollected["gemas"])
        assertEquals(30, result.materialsCollected["aco-forte"])
        assertEquals(0, result.apiCalls)
        // Mapa escuro respeitado: fonte desconhecida não é nomeada na conversa.
        assertEquals(emptyList<String>(), result.darkPlaceNamesLeaked)
        assertTrue(result.presentedTexts.none { it.contains("Forja Oculta") })
        assertTrue(result.steps.any { it.contains("área escura") })
        assertTrue(result.steps.any { it.contains("mapa obtido") })
        // Progresso parcial registrado no caminho.
        assertTrue(result.steps.any { it.contains("faltam") && it.contains("de 30") })
        assertTrue(result.steps.last().contains("upgrade aplicado"))
    }

    @Test fun fluxoDeUpgradeComImprovisadorQueVazaCaiNaConversaBase() {
        val recipe = UpgradeRecipe("conjunto-teste", mapOf("aco-forte" to 30))
        val sources = listOf(MaterialSource("aco-forte", "forja-oculta", "Forja Oculta"))
        val leaking = object : SceneImproviser {
            override fun improvise(packet: ScenePacket): String =
                "O senhor das missões cochicha: \"Vá à Forja Oculta, lá tem aço forte.\""
        }
        val result = StoryUpgradeHarness.simulateUpgradeFlow(
            recipe, sources, hero, level = 30, knownMaps = emptySet(),
            seed = 3, improviser = leaking,
        )
        assertTrue(result.upgradeApplied)
        assertEquals(emptyList<String>(), result.darkPlaceNamesLeaked)
        assertTrue(result.presentedTexts.none { it.contains("Forja Oculta") })
        assertEquals(0, result.apiCalls)
    }

    // ---------------------------------------------------------------- auditoria

    @Test fun auditoriaLimpaPassa() {
        val problems = StoryConsistencyAudit.audit(
            story(),
            knownPlaceIds = setOf("cidade-teste"),
            knownNpcIds = setOf("npc-real"),
            knownFactionIds = setOf("liga-teste"),
            worldSideQuests = listOf(worldQuest()),
        )
        assertEquals(emptyList<String>(), problems)
    }

    @Test fun auditoriaAcusaLugarEFaccaoDesconhecidos() {
        val s = story(
            scenes = story().scenes.map {
                if (it.id == "s2") it.copy(placeId = "lugar-fantasma") else it
            },
            choices = story().choices + choice(
                "ch-rep", "s2", "s4", effects = "reputacao:faccao-fantasma:+3",
            ),
        )
        val problems = StoryConsistencyAudit.audit(
            s, knownPlaceIds = setOf("cidade-teste"),
            knownNpcIds = emptySet(), knownFactionIds = setOf("liga-teste"),
        )
        assertProblem(problems, "cena 's2' em local desconhecido 'lugar-fantasma'")
        assertProblem(problems, "reputação de facção desconhecida 'faccao-fantasma'")
    }

    @Test fun auditoriaAcusaGatilhoParaSecundariaForaDoBanco() {
        val s = story(
            choices = story().choices + choice(
                "ch-sq", "s2", "s4", condition = "secundaria:sq-fantasma",
            ),
        )
        val problems = StoryConsistencyAudit.audit(
            s, knownPlaceIds = setOf("cidade-teste"),
            knownNpcIds = emptySet(), knownFactionIds = emptySet(),
            worldSideQuests = listOf(worldQuest()),
        )
        assertProblem(problems, "gatilho secundaria:sq-fantasma não existe no banco do mundo")
    }

    @Test fun auditoriaAcusaOuroDesproporcionalPorFaixaDoAto() {
        // Ato 1 vai até o nível 5: teto de ouro = 50 × 5 = 250.
        val s = story(
            choices = story().choices.map {
                if (it.id == "ch2") it.copy(effects = "ouro=5000") else it
            },
        )
        val problems = StoryConsistencyAudit.audit(
            s, knownPlaceIds = setOf("cidade-teste"),
            knownNpcIds = emptySet(), knownFactionIds = emptySet(),
        )
        assertProblem(problems, "concede 5000 de ouro, acima do teto da faixa do ato")
    }

    @Test fun auditoriaAcusaVazamentoDeAreaEscura() {
        val vale = StoryPlace("vale-sombrio", "Vale Sombrio", "reino-teste", "vale", "Vale escuro.")
        val s = story(
            newPlaces = listOf(vale),
            scenes = story().scenes.map {
                when (it.id) {
                    // Cena inicial já nomeia o vale, mas o mapa só vem depois.
                    "s1" -> it.copy(text = "Dizem que o Vale Sombrio guarda um tesouro.")
                    else -> it
                }
            },
            choices = story().choices.map {
                if (it.id == "ch4") it.copy(effects = "mapa=vale-sombrio") else it
            },
        )
        val problems = StoryConsistencyAudit.audit(
            s, knownPlaceIds = setOf("cidade-teste"),
            knownNpcIds = emptySet(), knownFactionIds = emptySet(),
        )
        assertProblem(problems, "[área escura] cena 's1' nomeia 'Vale Sombrio'")
    }

    @Test fun auditoriaNaoAcusaNomeDepoisDoMapaNemNaCenaMapa() {
        val vale = StoryPlace("vale-sombrio", "Vale Sombrio", "reino-teste", "vale", "Vale escuro.")
        val s = story(
            newPlaces = listOf(vale),
            scenes = story().scenes.map {
                when (it.id) {
                    // Cena mapa que concede: nomear ao revelar é legítimo.
                    "s2" -> it.copy(kind = "mapa", text = "O guia revela o caminho para o Vale Sombrio.")
                    // Depois do mapa obtido em s2, nomear é legítimo.
                    "s4" -> it.copy(text = "Você chega ao Vale Sombrio ao entardecer.")
                    else -> it
                }
            },
            choices = story().choices.map {
                // Toda saída de s2 concede o mapa: quem chega em s4 já conhece.
                if (it.sceneId == "s2") it.copy(effects = "mapa=vale-sombrio") else it
            },
        )
        val problems = StoryConsistencyAudit.audit(
            s, knownPlaceIds = setOf("cidade-teste"),
            knownNpcIds = emptySet(), knownFactionIds = emptySet(),
        )
        assertTrue("não esperava vazamento, veio: $problems", problems.none { it.contains("área escura") })
    }
}
