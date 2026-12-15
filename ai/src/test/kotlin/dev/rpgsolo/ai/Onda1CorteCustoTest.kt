package dev.rpgsolo.ai

import dev.rpgsolo.engine.AddPlace
import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.ChapterBook
import dev.rpgsolo.engine.ConnectPlaces
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.DiscoverPlace
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.InMemoryEventStore
import dev.rpgsolo.engine.MoveToPlace
import dev.rpgsolo.engine.Place
import dev.rpgsolo.engine.Resource
import dev.rpgsolo.engine.StartCombat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Onda 1 do corte de custo: fiação local, esquema/contexto, orçamento, contador e corpus zero-API. */
class Onda1CorteCustoTest {
    private fun session(defendBonus: Int = 2): CampaignSession =
        CampaignSession.create(
            InMemoryEventStore(),
            CampaignRecord("c", "T", 7L, EngineConfig(deathResource = "pv", defendBonus = defendBonus)),
        ).also { s ->
            s.executeAll(
                listOf(
                    CreateEntity(Entity("hero", "Herói", EntityKind.PLAYER, resources = mapOf("pv" to Resource(10, 10)))),
                    CreateEntity(Entity("marta", "Marta Ferreira", EntityKind.NPC, resources = mapOf("pv" to Resource(8, 8)))),
                    CreateEntity(Entity("orc", "Orc", EntityKind.NPC, resources = mapOf("pv" to Resource(6, 6)))),
                    AddPlace(Place("praca", "Praça Central")),
                    AddPlace(Place("taberna", "Taberna do Corvo")),
                    AddPlace(Place("estrada", "Estrada Velha")),
                    ConnectPlaces("praca", "taberna"),
                    ConnectPlaces("praca", "estrada"),
                    DiscoverPlace("praca"),
                    DiscoverPlace("taberna"),
                    DiscoverPlace("estrada"),
                ),
            )
        }

    @Test
    fun papeisLocaisNaoSaoExternos() {
        assertFalse(ProviderFactory.buildLocalRoles().external)
        assertFalse(
            ProviderFactory.buildRoles(ProviderKind.LOCAL, ProviderConfig("https://x", "m", "")).external,
        )
    }

    @Test
    fun liteTrocaSystemECortaContextoPreservandoAcao() {
        val seen = mutableListOf<AiRequest>()
        val delegate = object : AiProvider {
            override val name = "fake-local"
            override fun complete(request: AiRequest): AiResponse {
                seen += request
                return AiResponse("""{"narracao":"A cena segue.","intencoes":[]}""")
            }
        }
        val request = AiRequest(
            listOf(
                AiMessage(Role.SYSTEM, MasterPrompt.SYSTEM),
                AiMessage(Role.USER, "x".repeat(20_000) + "\nAÇÃO: abro a porta"),
            ),
            maxTokens = 1000,
        )
        LiteProposalProvider(delegate, litePrompt = true).complete(request)
        val sent = seen.single()
        val system = sent.messages.first { it.role == Role.SYSTEM }.content
        assertEquals(MasterPromptLite.SYSTEM, system)
        assertTrue("system lite ≈260 tok, foi ${TokenEstimator.estimate(system)}", TokenEstimator.estimate(system) <= 300)
        assertTrue(sent.maxTokens <= 260)
        val user = sent.messages.first { it.role == Role.USER }.content
        assertTrue(user.length <= MasterPromptLite.CONTEXT_TOKENS * 4 + 64)
        assertTrue(user.endsWith("AÇÃO: abro a porta"))
    }

    @Test
    fun esquemaContextualMenorQueCompletoEMenorQueAntes() {
        val typical = MasterPrompt.systemFor(
            ProposalFeature.entries.toSet() - ProposalFeature.ATTACK - ProposalFeature.LEGEND,
        )
        val noMenu = MasterPrompt.systemFor(setOf(ProposalFeature.COMBAT_NPC, ProposalFeature.QUEST))
        assertFalse("\"request_check\" opcional" in noMenu)
        assertFalse("\"request_attack\" opcional" in typical)
        assertTrue("\"request_check\" opcional" in typical)
        // Antes da Onda 1: system ≈4.527 tok (auditoria, chars/4). Trava de regressão com folga.
        assertTrue(
            "system típico ${TokenEstimator.estimate(typical)} tok",
            TokenEstimator.estimate(typical) < 2_900,
        )
        assertTrue(TokenEstimator.estimate(MasterPrompt.SYSTEM) < 3_100)
        assertTrue(TokenEstimator.estimate(noMenu) < TokenEstimator.estimate(typical))
    }

    @Test
    fun tipoOmitidoDoEsquemaContinuaAceitoPeloParser() {
        val parsed = ProposalParser.parse(
            """{"narrative":"ok","proposals":[{"type":"record_milestone","id":"m1","milestoneType":"HELP","participantIds":["hero","marta"],"what":"ajudou"}]}""",
        )
        assertTrue(parsed is ParseResult.Ok)
    }

    @Test
    fun contextoTemTetoEmCampanhaLongaEMaxTokens500() {
        val s = session()
        val huge = "palavra ".repeat(5_000)
        val request = ContextAssembler.build(
            ContextInput(
                state = s.state,
                playerEntityId = "hero",
                playerText = "olho em volta",
                recentNarrative = List(50) { "Cena $it " + huge },
                playerSheet = huge,
                checkMenu = huge,
                worldContext = huge,
                npcPrivate = List(20) { huge },
                budgetTokens = MasterPrompt.typicalTokens() + 2_000,
                schemaFeatures = setOf(ProposalFeature.COMBAT_NPC),
            ),
        )
        assertEquals(500, request.maxTokens)
        val total = request.messages.sumOf { TokenEstimator.estimate(it.content) }
        assertTrue(
            "input $total tok acima do teto system típico+2000+folga",
            total <= MasterPrompt.typicalTokens() + 2_000 + 400,
        )
        assertTrue(request.messages[1].content.contains("olho em volta"))
    }

    @Test
    fun capituloPadraoExtrativoZeroChamadaEIaComTeto() {
        val s = session()
        val book = ChapterBook().also { it.open(s, "Vila") }
        val ai = ScriptedProvider(listOf("resumo"))
        val r = ChapterSummarizer(ai).closeWithFallback(s, book, List(100) { "cena ".repeat(500) })
        assertTrue(r is ChapterSummarizer.Result.Closed)
        assertTrue((r as ChapterSummarizer.Result.Closed).extractive)
        assertEquals(0, ai.requests.size)

        val s2 = session()
        val book2 = ChapterBook().also { it.open(s2, "Vila") }
        val ai2 = ScriptedProvider(listOf("x".repeat(5_000)))
        ChapterSummarizer(ai2).closeWithSummary(s2, book2, List(100) { "cena ".repeat(500) })
        assertTrue(ai2.requests.single().messages.single().content.length <= ChapterSummarizer.MAX_AI_INPUT_CHARS)
        assertTrue((book2.chapters.single().summary ?: "").length <= ExtractiveChapterSummary.MAX_CHARS)
    }

    @Test
    fun fallbackStreamCompleteContaNoOrcamento() {
        val budget = ExternalRequestBudget(150, -1, 0, { 1_000_000_000_000L }, { 0 })
        val transport = object : HttpTransport {
            var posts = 0
            override fun post(url: String, headers: Map<String, String>, body: String): HttpReply {
                posts++
                return if ("\"stream\":true" in body || "\"stream\": true" in body) {
                    HttpReply(400, "sem stream")
                } else {
                    HttpReply(200, """{"choices":[{"message":{"content":"ok"}}]}""")
                }
            }
        }
        val provider = ProviderFactory.build(
            ProviderKind.OPENAI_COMPATIBLE,
            ProviderConfig("https://example.com/v1/chat/completions", "m", "k"),
            transport = transport,
            maxRequestsPerMinute = 20,
            budget = budget,
        )
        val response = provider.stream(AiRequest(listOf(AiMessage(Role.USER, "oi")))) {}
        assertEquals("ok", response.text)
        assertEquals("stream recusado + complete = 2 tentativas", 2, budget.used())
    }

    @Test
    fun sondaEDescobertaContamNoOrcamento() {
        val budget = ExternalRequestBudget(150, -1, 0, { 1_000_000_000_000L }, { 0 })
        val transport = object : HttpTransport {
            override fun post(url: String, headers: Map<String, String>, body: String): HttpReply =
                HttpReply(200, """{"choices":[{"message":{"content":"ok"}}]}""")
            override fun get(url: String, headers: Map<String, String>): HttpReply =
                HttpReply(200, """{"data":[{"id":"m1"}]}""")
        }
        val preset = ProviderPreset.entries.first()
        runCatching { ModelDiscovery.fetch(preset, "k", transport, budget) }
        val afterFetch = budget.used()
        assertTrue("descoberta conta", afterFetch >= 1)
        ModelProbe.select(
            "https://example.com/v1/chat/completions",
            "k",
            listOf("m1", "m2"),
            transport,
            want = 1,
            budget = budget,
        )
        assertTrue("sonda conta", budget.used() > afterFetch)
    }

    @Test
    fun contadorRegistraTentativasEDegraus() {
        val counter = SessionCounter()
        val budget = ExternalRequestBudget(
            150, -1, 0, { 1_000_000_000_000L }, { 0 },
            onAcquire = { counter.recordApiAttempt() },
        )
        budget.reserveOrThrow()
        counter.recordTurn(TurnTier.LOCAL_ACTION)
        counter.recordTurn(TurnTier.TEMPLATE)
        val stats = counter.snapshot(budget, UsageTracker())
        assertEquals(1, stats.apiCallsSession)
        assertEquals(1, stats.apiCallsToday)
        assertEquals(150, stats.dailyLimit)
        assertEquals(1, stats.turnsByTier[TurnTier.LOCAL_ACTION])
        assertTrue(stats.summaryLine().contains("API nesta sessão: 1"))
    }

    @Test
    fun corpusTurnosComunsZeroApi() {
        val external = ScriptedProvider(emptyList()) // qualquer chamada externa quebra o teste
        val counter = SessionCounter()
        val s = session()
        var attacked: String? = null
        var fled = false
        var bought: String? = null
        val resolver = LocalTurnResolver(
            attackExecutor = { target -> attacked = target; null },
            fleeExecutor = { fled = true; "Você conseguiu fugir e encerrou o combate." },
            buyExecutor = { query ->
                bought = query
                LocalResult.Done("Você compra $query.", changedState = true)
            },
        )
        val loop = GameLoop(external)
        val ctrl = PlayController(
            s, loop, "hero", "pv",
            restResources = setOf("pv"),
            counter = counter,
            localTurns = resolver,
        )
        fun played(text: String) {
            val r = ctrl.submit(text)
            assertTrue("$text -> $r", r is PlayResult.Played)
        }
        played("abrir mapa") // mapa conhecido
        played("conversar com Marta") // NPC conhecido
        played("comprar poção de cura") // oferta via executor do app
        assertEquals("pocao de cura", bought)
        played("rolar d20") // dado
        played("descansar") // descanso
        played("entrar na taberna") // entrar em lugar conhecido
        assertEquals("taberna", s.state.currentPlaceId)
        played("voltar para a Praça Central") // mover
        assertEquals("praca", s.state.currentPlaceId)
        assertTrue(ctrl.submit("seguir caminho") is PlayResult.Failed) // duas saídas: pergunta qual
        played("seguir para a Estrada Velha")
        assertEquals("estrada", s.state.currentPlaceId)
        played("voltar para a Praça Central")

        // Combate: atacar, defender, fugir — tudo local.
        s.execute(StartCombat(listOf("hero", "orc")))
        played("atacar o Orc")
        assertEquals("orc", attacked)
        played("defender")
        played("fugir")
        assertTrue(fled)

        assertEquals("zero chamada externa no corpus", 0, external.requests.size)
        val stats = counter.snapshot(null, null)
        assertEquals(0, stats.apiCallsSession)
        assertTrue((stats.turnsByTier[TurnTier.LOCAL_ACTION] ?: 0) >= 10)
    }

    @Test
    fun indisponibilidadeHonestaSemInventar() {
        val s = session()
        val resolver = LocalTurnResolver()
        // Taberna conhecida existe; já estamos na praça com passagem: resolve.
        assertTrue(resolver.resolve("entrar na taberna", s, "hero") is LocalResult.Done)
        // Comprar sem executor do app: não intercepta nem inventa loja (segue ao narrador).
        assertEquals(null, resolver.resolve("comprar espada lendária", s, "hero"))
        // Destino desconhecido: não resolve local nem recusa a exploração (segue ao mestre).
        assertEquals(null, resolver.resolve("ir para a Montanha Nunca Vista", s, "hero"))
        // NPC desconhecido: segue ao mestre.
        assertEquals(null, resolver.resolve("conversar com Zé Ninguém", s, "hero"))
    }

    @Test
    fun roteadorCaiNoLocalAntesDoTemplate() {
        val s = session()
        val api = object : NarratorPort {
            override val kind = NarratorKind.API
            override val name = "api"
            override fun narrate(turn: NarratorTurn): TurnOutcome =
                TurnOutcome.Failed("sem cota", AiError.QuotaReached(150))
        }
        val local = object : NarratorPort {
            override val kind = NarratorKind.LOCAL
            override val name = "local"
            override fun narrate(turn: NarratorTurn): TurnOutcome =
                TurnOutcome.Applied("modelo local narrou", emptyList())
        }
        val router = NarratorRouter(
            listOf(NarratorSlot(api), NarratorSlot(local), NarratorSlot(TemplateNarrator())),
        )
        val routed = router.route(
            NarratorTurn(s, AiRequest(listOf(AiMessage(Role.USER, "oi")))),
        )
        assertTrue(routed.outcome is TurnOutcome.Applied)
        assertEquals(NarratorKind.LOCAL, routed.narrator?.kind)
    }
}
