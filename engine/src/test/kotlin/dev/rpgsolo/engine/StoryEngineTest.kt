package dev.rpgsolo.engine

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Banco de histórias + secundárias do mundo: parser, condições, efeitos, sorteio, quadro. */
class StoryEngineTest {

    private val fixture = """
        # história-fixture pequena
        historia|fixture|História Fixture|medieval|1|30|Resumo curto
        slot|vilao|Morgath;Sombra;Corvo
        ato|ato1|1|Ato Um|1|5|Resumo do ato
        capitulo|cap1|ato1|1|Capítulo Um|2|city.teste|Descobrir a rota
        capitulo|cap2|ato1|2|Capítulo Dois|3|city.outra|Enfrentar os batedores
        cena|c1|cap1|1|narrativa|city.teste|Início|{nome}, o {raca}, ouve falar de {slot:vilao} em {cidade_atual}.
        variante|c1|raca=anao|Os anões da taverna erguem as canecas.
        variante|c1|classe=guerreiro|Sua espada pesa no cinto.
        escolha|e-mapa|c1|Comprar o mapa|c2||xp=10;ouro=20;mapa=city.sul;flag:viu-mapa;conhecimento=rota-sul;item=mapa-papel;reputacao:liga:+3
        escolha|e-anao|c1|Passagem dos anões|c2|raca=anao|
        escolha|e-nivel|c1|Porta dos veteranos|c2|nivel>=5|
        cena|c2|cap1|2|mapa|city.sul|Sul|Você chega ao sul.
        escolha|e-volta|c2|Voltar|c1||
        escolha|e-avanca|c2|Avançar pela rota|c3|mapa:city.sul;flag:viu-mapa|
        escolha|e-atalho|c2|Atalho da liga|c3|secundaria:sq-teste|
        cena|c3|cap2|1|combate|city.outra|Encontro|Batedores na estrada!
        escolha|e-luta|c3|Lutar|c4|item:mapa-papel;reputacao:liga>=3|xp=999
        escolha|e-foge|c3|Fugir|c5|!flag:covarde|flag:covarde
        cena|c4|cap2|2|narrativa|city.outra|Vitória|Você venceu.
        final|fim-bom|c4|Final bom|escolha:e-luta|Texto do final bom.
        cena|c5|cap2|3|narrativa|city.outra|Fuga|Você fugiu.
        final|fim-fuga|c5|Final da fuga||Texto do final da fuga.
        secundaria|sq-legada|cap1|Legada da história||Texto legado|Objetivo legado|xp=5;ouro=7
    """.trimIndent()

    private val worldFixture = """
        # catálogo do mundo (fixture) — formato com cena de apresentação
        secundaria|sq-teste|reputacao|city.teste|Ajuda à liga||Texto|Objetivo|reputacao:liga:+2;xp=5|nao||velho-barbado-taverna|taverna|Ei, {nome}, chega aqui.|{npc_nome} conta da liga e pede ajuda.|nenhum
        secundaria|sq-longe|dinheiro|city.longa|Escolta longe||Texto|Objetivo|ouro=10|nao||mercador|portao|Preciso de escolta.|O mercador oferece ouro pela estrada.|nenhum
        secundaria|sq-nivel|habilidade|city.teste|Treino duro|nivel>=3|Texto|Objetivo|xp=5|nao||guarda|praca|Você tem porte de quem treina.|O guarda oferece treino duro.|ponto-habilidade
        secundaria|sq-evento|caca|city.teste|Caça na neblina|evento:neblina-densa|Texto|Objetivo|ouro=30|nao|neblina-densa|cacador-ferido|mato|Ouviu isso na neblina?|O caçador pede ajuda na caça.|evento-vivo
        secundaria|sq-fecha|ajuda|city.teste|Ajuda na praça||Texto|Objetivo|ouro=5|nao|!festa-na-cidade|viuva|praca|Moço, me ajuda?|A viúva pede ajuda na praça.|nenhum
        secundaria|sq-repetivel|dinheiro|city.teste|Escolta de caravana||Texto|Objetivo|ouro=20;xp=10|sim||capitao|portao|Caravana saindo, falta escolta.|O capitão paga pela escolta.|encontro-aleatorio
        secundaria|sq-cooldown|oficio|city.teste|Reparo das pontes||Texto|Objetivo|ouro=12|cooldown:3||ferreiro|forja|Entende de ponte?|O ferreiro pede reparo nas pontes.|nenhum
        secundaria|sq-prova|habilidade|city.teste|Prova da trilha||Texto|Objetivo|xp=10|nao||peregrino|estrada|Sua perícia está pronta pra prova?|O peregrino propõe a prova da trilha.|prova-pericia
        secundaria|sq-principal|ajuda|city.teste|Referenciada pela principal||Texto|Objetivo|ouro=9|nao||bibliotecaria|biblioteca|Só quando a história mandar.|A bibliotecária espera a campanha.|principal
    """.trimIndent()

    private val story = StoryParser.parse(fixture)
    private val worldQuests = WorldSideQuestParser.parse(worldFixture)
    private val anao = StoryCharacter("Borin", "anao", "guerreiro", "ferreiro", "reino-norte", "bom")
    private val humano = StoryCharacter("Lia", "humano", "mago", "escriba", "reino-sul", "neutro")

    private fun drawn(character: StoryCharacter = anao, seed: Long = 7L): StoryState =
        StoryEngine.draw(listOf(story), "medieval", character, seed)

    // --- parser -------------------------------------------------------------

    @Test
    fun parseFixtureCompleta() {
        assertEquals("fixture", story.id)
        assertEquals(1, story.levelMin)
        assertEquals(30, story.levelMax)
        assertEquals(listOf("Morgath", "Sombra", "Corvo"), story.slots["vilao"])
        assertEquals(1, story.acts.size)
        assertEquals(2, story.chapters.size)
        assertEquals(5, story.scenes.size)
        assertEquals(2, story.variants.size)
        assertEquals(2, story.endings.size)
        assertEquals(1, story.sideQuests.size)
    }

    @Test
    fun parseErroComNumeroDaLinha() {
        val dup = fixture + "\ncena|c1|cap1|9|narrativa|city.teste|Dup|Texto."
        val e = assertThrowsStory { StoryParser.parse(dup) }
        assertTrue(e.message!!.contains("linha ${fixture.lines().size + 1}"))
        assertTrue(e.message!!.contains("duplicado"))
    }

    @Test
    fun parseReferenciaQuebradaEhErro() {
        val broken = fixture.replace("escolha|e-volta|c2|Voltar|c1|", "escolha|e-volta|c2|Voltar|cena-fantasma|")
        val e = assertThrowsStory { StoryParser.parse(broken) }
        assertTrue(e.message!!.contains("cena-fantasma"))
    }

    @Test
    fun parseTipoDesconhecidoECamposErrados() {
        assertThrowsStory { StoryParser.parse("historia|x|X|medieval|1|30|R\nbanana|1|2") }
        assertThrowsStory { StoryParser.parse("historia|x|X|medieval|1|30") }
        assertThrowsStory { StoryParser.parse("cena|c1|cap1|1|narrativa|city.teste|T|Texto.") }
    }

    @Test
    fun parseCatalogoDoMundoValida() {
        assertEquals(9, worldQuests.size)
        assertEquals("cooldown:3", worldQuests.first { it.id == "sq-cooldown" }.repeatable)
        assertThrowsStory { WorldSideQuestParser.parse("secundaria|a|categoria-errada|city.teste|T||X|O|ouro=1|nao||viuva|praca|Oi|História|nenhum") }
        assertThrowsStory { WorldSideQuestParser.parse("secundaria|a|ajuda|city.teste|T||X|O|ouro=1|talvez||viuva|praca|Oi|História|nenhum") }
        assertThrowsStory { WorldSideQuestParser.parse("secundaria|a|ajuda|city.teste|T||X|O|ouro=1|nao||viuva|praca|Oi|História|gancho-errado") }
        // formato antigo (11 campos, sem cena de apresentação) é erro claro
        assertThrowsStory { WorldSideQuestParser.parse("secundaria|a|ajuda|city.teste|T||X|O|ouro=1|nao|") }
        val dup = worldFixture + "\nsecundaria|sq-teste|ajuda|city.teste|T||X|O|ouro=1|nao||viuva|praca|Oi|História|nenhum"
        assertThrowsStory { WorldSideQuestParser.parse(dup) }
    }

    // --- sorteio ------------------------------------------------------------

    @Test
    fun sorteioDeterministicoESlots() {
        val other = StoryParser.parse(fixture.replace("historia|fixture|", "historia|outra|"))
        val a = StoryEngine.draw(listOf(story, other), "medieval", anao, seed = 42L)
        val b = StoryEngine.draw(listOf(other, story), "medieval", anao, seed = 42L)
        assertEquals(a.storyId, b.storyId) // ordem da lista não muda o sorteio
        assertEquals(a.slots, b.slots)
        assertTrue(a.slots.getValue("vilao") in listOf("Morgath", "Sombra", "Corvo"))
        assertEquals("c1", a.sceneId)
    }

    @Test
    fun sorteioRespeitaFiltroENivel() {
        try {
            StoryEngine.draw(listOf(story), "espacial", anao, seed = 1L)
            fail("filtro sem história deveria falhar")
        } catch (expected: IllegalArgumentException) {
        }
        val highLevel = StoryParser.parse(fixture.replace("|medieval|1|30|", "|medieval|5|30|"))
        try {
            StoryEngine.draw(listOf(highLevel), "medieval", anao, seed = 1L)
            fail("história nível 5+ não serve para personagem novo (nível 1)")
        } catch (expected: IllegalArgumentException) {
        }
    }

    // --- texto, variantes, slots --------------------------------------------

    @Test
    fun textoComVariantesESlots() {
        val state = drawn(anao)
        val text = StoryEngine.sceneText(story, state, anao)
        assertTrue(text.contains("Borin, o anao"))
        assertTrue(text.contains(state.slots.getValue("vilao")))
        assertTrue(text.contains("city.teste"))
        assertTrue(text.contains("Os anões da taverna"))
        assertTrue(text.contains("Sua espada pesa"))
        val other = StoryEngine.sceneText(story, drawn(humano), humano)
        assertFalse(other.contains("Os anões"))
        assertFalse(other.contains("Sua espada"))
    }

    // --- condições ----------------------------------------------------------

    @Test
    fun condicoesDeCadaTipo() {
        val base = drawn(anao)
        fun holds(cond: String, state: StoryState = base, ch: StoryCharacter = anao) =
            StoryEngine.conditionHolds(cond, state, ch)
        assertTrue(holds(""))
        assertTrue(holds("raca=anao"))
        assertFalse(holds("raca=elfo"))
        assertTrue(holds("classe=guerreiro;profissao=ferreiro"))
        assertTrue(holds("reino=reino-norte;alinhamento=bom"))
        assertTrue(holds("nivel>=1;nivel<=1"))
        assertFalse(holds("nivel>=2"))
        val rich = base.copy(
            flags = setOf("viu-mapa"),
            items = setOf("mapa-papel"),
            knownMaps = setOf("city.sul"),
            reputation = mapOf("liga" to 3),
            choicesMade = listOf("e-mapa"),
            sideQuestsDone = setOf("sq-teste"),
            liveEvents = setOf("neblina-densa"),
        )
        assertTrue(holds("flag:viu-mapa;!flag:covarde", rich))
        assertTrue(holds("item:mapa-papel;mapa:city.sul", rich))
        assertTrue(holds("reputacao:liga>=3;reputacao:liga<=5", rich))
        assertFalse(holds("reputacao:liga>=4", rich))
        assertTrue(holds("escolha:e-mapa;secundaria:sq-teste;evento:neblina-densa", rich))
        assertFalse(holds("evento:festa-na-cidade", rich))
        try {
            holds("banana=1", rich)
            fail("condição desconhecida deveria explodir")
        } catch (expected: IllegalArgumentException) {
        }
    }

    @Test
    fun escolhasDisponiveisFiltramPorCondicao() {
        val idsAnao = StoryEngine.availableChoices(story, drawn(anao), anao).map { it.id }
        assertEquals(listOf("e-mapa", "e-anao"), idsAnao) // e-nivel exige nível 5
        val idsHumano = StoryEngine.availableChoices(story, drawn(humano), humano).map { it.id }
        assertEquals(listOf("e-mapa"), idsHumano)
    }

    // --- efeitos, idempotência, final ---------------------------------------

    @Test
    fun efeitosAplicadosEUmaVezSo() {
        var state = drawn(anao)
        state = StoryEngine.choose(story, state, anao, "e-mapa")
        assertEquals("c2", state.sceneId)
        assertEquals(10, state.xp)
        assertEquals(20, state.gold)
        assertTrue("city.sul" in state.knownMaps)
        assertTrue("viu-mapa" in state.flags)
        assertTrue("rota-sul" in state.knowledge)
        assertTrue("mapa-papel" in state.items)
        assertEquals(3, state.reputation["liga"])
        // volta e repete a mesma escolha: move, mas não reaplica efeito
        state = StoryEngine.choose(story, state, anao, "e-volta")
        state = StoryEngine.choose(story, state, anao, "e-mapa")
        assertEquals("c2", state.sceneId)
        assertEquals(10, state.xp)
        assertEquals(20, state.gold)
        assertEquals(3, state.reputation["liga"])
        assertEquals(listOf("e-mapa", "e-volta"), state.choicesMade)
    }

    @Test
    fun xpRespeitaTetoDeUmNivelPorMissao() {
        var state = drawn(anao)
        state = StoryEngine.choose(story, state, anao, "e-mapa") // xp 10 → nível 2
        assertEquals(2, StoryEngine.level(state))
        state = StoryEngine.choose(story, state, anao, "e-avanca")
        state = StoryEngine.choose(story, state, anao, "e-luta") // xp=999, teto no nível 2 = 15
        assertEquals(25, state.xp)
        assertEquals(3, StoryEngine.level(state))
    }

    @Test
    fun finalEncerraCampanha() {
        var state = drawn(anao)
        state = StoryEngine.choose(story, state, anao, "e-mapa")
        state = StoryEngine.choose(story, state, anao, "e-avanca")
        state = StoryEngine.choose(story, state, anao, "e-luta")
        assertEquals("fim-bom", state.endingId)
        assertTrue(StoryEngine.availableChoices(story, state, anao).isEmpty())
        try {
            StoryEngine.choose(story, state, anao, "e-foge")
            fail("campanha encerrada não aceita escolha")
        } catch (expected: IllegalStateException) {
        }
        // caminho da fuga chega ao outro final
        var flee = drawn(anao)
        flee = StoryEngine.choose(story, flee, anao, "e-mapa")
        flee = StoryEngine.choose(story, flee, anao, "e-avanca")
        flee = StoryEngine.choose(story, flee, anao, "e-foge")
        assertEquals("fim-fuga", flee.endingId)
        assertTrue("covarde" in flee.flags)
    }

    @Test
    fun escolhaInvalidaFalha() {
        val state = drawn(anao)
        try {
            StoryEngine.choose(story, state, anao, "e-luta") // é de outra cena
            fail("escolha de outra cena deveria falhar")
        } catch (expected: IllegalArgumentException) {
        }
        try {
            StoryEngine.choose(story, drawn(humano), humano, "e-anao") // condição não vale
            fail("escolha com condição falsa deveria falhar")
        } catch (expected: IllegalArgumentException) {
        }
    }

    // --- secundária legada da história (compatibilidade) ---------------------

    @Test
    fun secundariaLegadaIdempotente() {
        var state = drawn(anao)
        assertEquals(listOf("sq-legada"), StoryEngine.availableSideQuests(story, state, anao).map { it.id })
        state = StoryEngine.completeSideQuest(story, state, anao, "sq-legada")
        assertEquals(5, state.xp)
        assertEquals(7, state.gold)
        assertTrue(StoryEngine.availableSideQuests(story, state, anao).isEmpty())
        val again = StoryEngine.completeSideQuest(story, state, anao, "sq-legada")
        assertEquals(state, again)
    }

    // --- secundárias do mundo ------------------------------------------------

    @Test
    fun gatilhoDisparaNoLugarCertoENoMaximoUm() {
        val state = drawn(anao)
        val scene = StoryEngine.triggerScene(worldQuests, state, anao, "city.teste", "cap1")
        assertTrue(scene != null)
        assertEquals("city.teste", scene!!.placeId)
        // elegíveis em city.teste nível 1 sem evento: sq-teste, sq-fecha, sq-repetivel, sq-cooldown
        // (fora: sq-longe outra cidade, sq-nivel nível>=3, sq-evento sem evento, sq-prova fora da
        // faixa 4-5, sq-principal só pela campanha)
        assertTrue(scene.id in listOf("sq-teste", "sq-fecha", "sq-repetivel", "sq-cooldown"))
        // determinístico: mesma chegada, mesmo estado, mesma cena
        assertEquals(scene.id, StoryEngine.triggerScene(worldQuests, state, anao, "city.teste", "cap1")!!.id)
        // lugar sem secundária elegível não dispara
        assertEquals(null, StoryEngine.triggerScene(worldQuests, state, anao, "city.vazia", "cap1"))
        // apresentação sorteia nome do apresentador e substitui slots
        val presented = StoryEngine.presentSideQuest(
            worldQuests.first { it.id == "sq-teste" }, state, anao,
        )
        assertTrue(presented.openingLine.contains("Borin"))
        assertFalse(presented.offerStory.contains("{npc_nome}"))
    }

    @Test
    fun gatilhoProvaPericiaSoNaFaixaDoMultiploDeCinco() {
        fun boardAt(xp: Int): List<String> {
            @Suppress("DEPRECATION")
            return StoryEngine.sideQuestBoard(worldQuests, drawn(anao).copy(xp = xp), anao, "city.teste").map { it.id }
        }
        assertFalse("sq-prova" in boardAt(0)) // nível 1
        assertFalse("sq-prova" in boardAt(25)) // nível 3
        assertTrue("sq-prova" in boardAt(45)) // nível 4 (faixa 4-5)
        assertTrue("sq-prova" in boardAt(70)) // nível 5
        assertFalse("sq-prova" in boardAt(100)) // nível 6
        assertTrue("sq-prova" in boardAt(220)) // nível 9 (faixa 9-10), total = 5*(9*10/2-1) = 220
        // prova de perícia em qualquer múltiplo de 5, até 95 (secundárias até nível 99)
        assertTrue("sq-prova" in boardAt(5 * (94 * 95 / 2 - 1))) // nível 94 (faixa 94-95)
        assertTrue("sq-prova" in boardAt(5 * (95 * 96 / 2 - 1))) // nível 95
        assertTrue("sq-prova" in boardAt(24745)) // nível 99 está na faixa 99-100
        assertFalse("sq-prova" in boardAt(5 * (97 * 98 / 2 - 1))) // nível 97, fora de faixa
    }

    @Test
    fun gatilhoEventoVivoAbreEFecha() {
        val foggy = drawn(anao).copy(liveEvents = setOf("neblina-densa", "festa-na-cidade"))
        @Suppress("DEPRECATION")
        val pool = StoryEngine.sideQuestBoard(worldQuests, foggy, anao, "city.teste").map { it.id }
        assertTrue("sq-evento" in pool) // evento abre
        assertFalse("sq-fecha" in pool) // evento fecha (!festa-na-cidade)
        assertFalse("sq-principal" in pool) // gancho principal nunca dispara sozinho
    }

    @Test
    fun cooldownNaoPipocaNoMesmoLugarECapitulo() {
        var state = drawn(anao)
        val first = StoryEngine.triggerScene(worldQuests, state, anao, "city.teste", "cap1")!!
        state = StoryEngine.postponeSideQuest(worldQuests, state, first.id, "cap1")
        // mesma chegada (lugar+capítulo): nada de segunda cena pipocando
        assertEquals(null, StoryEngine.triggerScene(worldQuests, state, anao, "city.teste", "cap1"))
        // capítulo seguinte no mesmo lugar: pode disparar de novo (adiada pode voltar)
        assertTrue(StoryEngine.triggerScene(worldQuests, state, anao, "city.teste", "cap2") != null)
        // teto por capítulo: 2 respostas no cap1 em lugares diferentes fecham o capítulo
        var capped = drawn(anao)
        capped = StoryEngine.postponeSideQuest(worldQuests, capped, "sq-teste", "cap1")
        capped = StoryEngine.postponeSideQuest(worldQuests, capped, "sq-longe", "cap1")
        assertEquals(null, StoryEngine.triggerScene(worldQuests, capped, anao, "city.longa", "cap1"))
        assertTrue(StoryEngine.triggerScene(worldQuests, capped, anao, "city.longa", "cap2") != null)
    }

    @Test
    fun aceitarRecusarAdiarEstados() {
        var state = drawn(anao)
        state = StoryEngine.postponeSideQuest(worldQuests, state, "sq-teste", "cap1")
        assertTrue("sq-teste" in state.postponedSideQuests)
        assertEquals("city.teste", state.lastTriggerPlaceId)
        assertEquals("cap1", state.lastTriggerChapterId)
        state = StoryEngine.acceptSideQuest(worldQuests, state, anao, "sq-teste", "cap2")
        assertTrue("sq-teste" in state.activeSideQuests)
        assertFalse("sq-teste" in state.postponedSideQuests)

        var refused = StoryEngine.refuseSideQuest(worldQuests, drawn(anao), "sq-teste", "cap1")
        assertTrue("sq-teste" in refused.refusedSideQuests)
        // recusada não redispara igual, nem em outro capítulo
        @Suppress("DEPRECATION")
        val pool = StoryEngine.sideQuestBoard(worldQuests, refused, anao, "city.teste").map { it.id }
        assertFalse("sq-teste" in pool)
        try {
            refused = StoryEngine.acceptSideQuest(worldQuests, refused, anao, "sq-teste", "cap2")
            fail("recusada não aceita depois")
        } catch (expected: IllegalStateException) {
        }
    }

    @Test
    fun concluirAposAceitarAplicaUmaVezEPersisteContagem() {
        var state = drawn(anao)
        try {
            StoryEngine.completeWorldSideQuest(worldQuests, state, anao, "sq-teste")
            fail("concluir sem aceitar deveria falhar")
        } catch (expected: IllegalStateException) {
        }
        state = StoryEngine.acceptSideQuest(worldQuests, state, anao, "sq-teste", "cap1")
        state = StoryEngine.completeWorldSideQuest(worldQuests, state, anao, "sq-teste")
        assertEquals(5, state.xp)
        assertEquals(2, state.reputation["liga"])
        assertEquals(1, state.sideQuestCompletions["sq-teste"])
        assertFalse("sq-teste" in state.activeSideQuests)
        // não repetível: não volta ao pool nem aceita de novo
        @Suppress("DEPRECATION")
        assertFalse("sq-teste" in StoryEngine.sideQuestBoard(worldQuests, state, anao, "city.teste").map { it.id })
        try {
            StoryEngine.acceptSideQuest(worldQuests, state, anao, "sq-teste", "cap2")
            fail("não repetível concluída não aceita de novo")
        } catch (expected: IllegalStateException) {
        }
    }

    @Test
    fun repetivelTemRetornoDecrescenteECooldownNaoRepeteSemDia() {
        var state = drawn(anao)
        state = StoryEngine.acceptSideQuest(worldQuests, state, anao, "sq-repetivel", "cap1")
        state = StoryEngine.completeWorldSideQuest(worldQuests, state, anao, "sq-repetivel")
        assertEquals(20, state.gold)
        assertEquals(10, state.xp)
        state = StoryEngine.acceptSideQuest(worldQuests, state, anao, "sq-repetivel", "cap2")
        state = StoryEngine.completeWorldSideQuest(worldQuests, state, anao, "sq-repetivel")
        assertEquals(30, state.gold) // 2ª vez: metade (20/2)
        assertEquals(15, state.xp) // 2ª vez: metade (10/2)
        assertEquals(2, state.sideQuestCompletions["sq-repetivel"])

        var cd = StoryEngine.acceptSideQuest(worldQuests, drawn(anao), anao, "sq-cooldown", "cap1")
        cd = StoryEngine.completeWorldSideQuest(worldQuests, cd, anao, "sq-cooldown")
        assertEquals(12, cd.gold)
        try {
            StoryEngine.acceptSideQuest(worldQuests, cd, anao, "sq-cooldown", "cap2")
            fail("cooldown sem dia no estado não repete (conservador)")
        } catch (expected: IllegalStateException) {
        }
    }

    @Test
    fun gatilhoDaPrincipalDisparaAposSecundariaDoMundo() {
        var state = drawn(anao)
        state = StoryEngine.choose(story, state, anao, "e-anao") // chega em c2 sem o mapa
        assertFalse("e-atalho" in StoryEngine.availableChoices(story, state, anao).map { it.id })
        state = StoryEngine.acceptSideQuest(worldQuests, state, anao, "sq-teste", "cap1")
        state = StoryEngine.completeWorldSideQuest(worldQuests, state, anao, "sq-teste")
        assertTrue("e-atalho" in StoryEngine.availableChoices(story, state, anao).map { it.id })
        state = StoryEngine.choose(story, state, anao, "e-atalho")
        assertEquals("c3", state.sceneId)
    }

    // --- improvisação local dentro da cena-gatilho ---------------------------

    /** Mock determinístico do mini-LLM local (na VM o modelo real não roda). */
    private class MockImproviser(private val output: (ScenePacket) -> String?) : SceneImproviser {
        override fun improvise(packet: ScenePacket): String? = output(packet)
    }

    @Test
    fun pacoteFechadoDaCena() {
        val quest = worldQuests.first { it.id == "sq-repetivel" }
        val state = drawn(anao).copy(knownMaps = setOf("city.sul"))
        val packet = StoryEngine.scenePacket(quest, state, anao)
        assertEquals("sq-repetivel", packet.questId)
        assertEquals("capitao", packet.archetype)
        assertTrue(packet.npcName.isNotBlank())
        assertEquals("20 moedas de ouro e 10 de experiência", packet.rewardSummary)
        assertEquals(setOf("city.sul", "city.teste"), packet.knownPlaceIds)
        assertTrue(packet.forbidden.any { it.contains("não alterar o objetivo") })
        assertTrue(packet.forbidden.any { it.contains("área escura") })
        assertEquals(1, packet.level)
        val card = StoryEngine.sceneCard(packet)
        println("CARTAO_CENA_CHARS=" + card.length)
        println(card)
        assertTrue("cartão de cena estourou ~600 caracteres: ${card.length}", card.length <= 600)
        assertFalse(card.contains("cap1")) // sem histórico/estado da campanha no cartão
    }

    @Test
    fun improvisacaoValidaEhUsadaEFalhasCaemNoTextoBase() {
        val quest = worldQuests.first { it.id == "sq-repetivel" }
        val state = drawn(anao)
        val base = StoryEngine.presentTriggerScene(quest, state, anao, improviser = null)
        assertTrue(base.contains("Caravana saindo"))
        assertTrue(base.contains("capitão paga"))

        val good = MockImproviser { packet ->
            "O capitão ${packet.npcName} acena do portão. \"Borin, a caravana paga 20 moedas de ouro.\""
        }
        val improvised = StoryEngine.presentTriggerScene(quest, state, anao, good)
        assertTrue(improvised.contains("acena do portão"))

        // recompensa divergente, lugar desconhecido, vazio, gigante, null e exceção: texto-base
        val badOutputs = listOf<SceneImproviser>(
            MockImproviser { "Pago 500 moedas de ouro, confia." },
            MockImproviser { "A gente se encontra em city.fantasma ao amanhecer." },
            MockImproviser { "   " },
            MockImproviser { "x".repeat(5000) },
            MockImproviser { null },
            MockImproviser { throw RuntimeException("modelo ausente") },
        )
        for (bad in badOutputs) {
            assertEquals(base, StoryEngine.presentTriggerScene(quest, state, anao, bad))
        }
    }

    @Test
    fun estadoFinalIdenticoComESemImprovisacao() {
        val quest = worldQuests.first { it.id == "sq-repetivel" }
        fun play(improviser: SceneImproviser?): StoryState {
            var state = drawn(anao)
            StoryEngine.presentTriggerScene(quest, state, anao, improviser) // só apresenta
            state = StoryEngine.acceptSideQuest(worldQuests, state, anao, quest.id, "cap1")
            return StoryEngine.completeWorldSideQuest(worldQuests, state, anao, quest.id)
        }
        val without = play(null)
        val withMock = play(MockImproviser { "Cena improvisada pelo mock, sem mudar fato nenhum." })
        val withFailure = play(MockImproviser { throw RuntimeException("sem GGUF") })
        assertEquals(without, withMock)
        assertEquals(without, withFailure)
        assertEquals(20, without.gold)
    }

    // --- nível / XP ----------------------------------------------------------

    @Test
    fun nivelPelaCurvaRealDoPacote() {
        fun levelAt(xp: Int) = StoryEngine.level(StoryState("fixture", 0L, "c1", xp = xp))
        assertEquals(1, levelAt(0))
        assertEquals(1, levelAt(9))
        assertEquals(2, levelAt(10))
        assertEquals(6, levelAt(100))
        assertEquals(10, levelAt(270))
        assertEquals(29, levelAt(2319))
        assertEquals(30, levelAt(2320)) // nível 30 = 2.320 XP totais (progressao.txt + fator 5)
        // sem teto escondido acima de 30: secundárias do mundo vão até o nível 99
        assertEquals(98, levelAt(24744))
        assertEquals(99, levelAt(24745)) // total 99 = 5*(99*100/2 - 1) = 24.745
        assertEquals(100, levelAt(25245))
    }

    @Test
    fun estadoSerializaERestaura() {
        val state = drawn(anao).copy(
            flags = setOf("viu-mapa"),
            liveEvents = setOf("neblina-densa"),
            sideQuestCompletions = mapOf("sq-teste" to 1),
            xp = 42,
        )
        val json = Json.encodeToString(StoryState.serializer(), state)
        assertEquals(state, Json.decodeFromString(StoryState.serializer(), json))
    }

    private fun assertThrowsStory(block: () -> Unit): StoryFormatException {
        try {
            block()
        } catch (e: StoryFormatException) {
            return e
        }
        fail("esperava StoryFormatException")
        throw AssertionError("inalcançável")
    }
}
