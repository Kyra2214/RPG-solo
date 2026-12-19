package dev.rpgsolo.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TradeTest {
    private val config =
        EngineConfig(
            tradeItemIds = setOf("pocao", "bandagem"),
            tradeRecipeIds = setOf("reparo-armadura", "craft-item"),
            tradeRepairRecipeIds = setOf("reparo-armadura"),
            tradeItemActions = mapOf("pocao" to setOf("cura")),
        )

    private val state =
        GameState(
            entities =
                mapOf(
                    "npc" to Entity("npc", "Mercador", EntityKind.NPC),
                    "hero" to Entity("hero", "Herói", EntityKind.PLAYER),
                ),
            places = mapOf("town" to Place("town", "Vila")),
            tradeMarkets = mapOf("market" to TradeMarket("market", "town")),
            npcVendors = mapOf("vendor" to NpcVendor("vendor", "npc", "market")),
        )

    private fun accepts(command: Command): Boolean = decide(state, config, command) is Decision.Ok

    @Test
    fun aceitaMercadoVendedorOfertaEServicoComReferenciasDeclaradas() {
        assertTrue(accepts(RegisterTradeMarket(TradeMarket("market-2", "town"))))
        assertTrue(accepts(RegisterNpcVendor(NpcVendor("vendor-2", "npc", "market"))))
        assertTrue(accepts(RegisterTradeOffer(TradeOffer("offer", "vendor", "pocao", initialStock = 3))))
        assertTrue(accepts(RegisterTradeService(TradeService("service-recipe", "vendor", recipeId = "reparo-armadura", price = 50))))
        assertTrue(
            accepts(RegisterTradeService(TradeService("service-action", "vendor", actionItemId = "pocao", actionId = "cura", price = 0))),
        )
        assertFalse(accepts(RegisterTradeService(TradeService("non-repair", "vendor", recipeId = "craft-item", price = 5))))
    }

    @Test
    fun estoqueDesconhecidoPermaneceDesconhecidoEEstoqueZeroEhExplicito() {
        val unknown = decide(state, config, RegisterTradeOffer(TradeOffer("unknown-stock", "vendor", "pocao"))) as Decision.Ok
        val unknownState = state.apply(unknown.events.single())
        assertEquals(null, unknownState.tradeOffers.getValue("unknown-stock").initialStock)

        val zero = decide(state, config, RegisterTradeOffer(TradeOffer("zero-stock", "vendor", "pocao", initialStock = 0))) as Decision.Ok
        val zeroState = state.apply(zero.events.single())
        assertEquals(0, zeroState.tradeOffers.getValue("zero-stock").initialStock)
    }

    @Test
    fun recusaMercadoLocalVendedorItemEEstoqueInvalidos() {
        assertFalse(accepts(RegisterTradeMarket(TradeMarket("orphan-market", "missing-place"))))
        assertFalse(accepts(RegisterNpcVendor(NpcVendor("orphan-vendor", "missing-npc", "market"))))
        assertFalse(accepts(RegisterNpcVendor(NpcVendor("player-vendor", "hero", "market"))))
        assertFalse(accepts(RegisterNpcVendor(NpcVendor("orphan-market-vendor", "npc", "missing-market"))))
        assertFalse(accepts(RegisterTradeOffer(TradeOffer("orphan-offer", "missing-vendor", "pocao", 1))))
        assertFalse(accepts(RegisterTradeOffer(TradeOffer("unknown-item", "vendor", "item-inventado", 1))))
        assertFalse(accepts(RegisterTradeOffer(TradeOffer("negative-stock", "vendor", "pocao", -1))))
    }

    @Test
    fun compraEmLoteNaoAlteraPagamentoItemNemEstoqueSeUmComandoFalhar() {
        val events =
            listOf<Event>(
                EntityCreated(Entity("npc", "Mercador", EntityKind.NPC)),
                EntityCreated(Entity("hero", "Herói", EntityKind.PLAYER)),
                PlaceAdded(Place("town", "Vila")),
                TradeMarketRegistered(TradeMarket("market", "town")),
                NpcVendorRegistered(NpcVendor("vendor", "npc", "market")),
                TradeOfferRegistered(TradeOffer("offer", "vendor", "pocao", initialStock = 3)),
                ItemChanged("hero", "prata", 100),
            )
        val engine = GameEngine.restore(7L, config, events)
        val beforeCount = engine.eventCount
        val result =
            engine.executeAll(
                listOf(
                    ConsumeItem("hero", "prata", 10),
                    AddItem("hero", "pocao", 1),
                    DecreaseTradeOfferStock("offer", expectedStock = 3, quantity = 1),
                    ConsumeItem("hero", "prata", 1000),
                ),
            )
        assertTrue(result is ExecResult.Rejected)
        assertEquals(beforeCount, engine.eventCount)
        assertEquals(100, engine.state.inventory["hero"]?.get("prata"))
        assertEquals(null, engine.state.inventory["hero"]?.get("pocao"))
        assertEquals(3, engine.state.tradeOffers.getValue("offer").remainingStock)
    }

    @Test
    fun ofertaLegadaMantemEstoqueInicialComoEstoqueAtual() {
        val oldEvent =
            Codec.decodeEvent(
                """{"t":"TradeOfferRegistered","offer":{"id":"old","vendorId":"vendor","itemId":"pocao","initialStock":5}}""",
            ) as TradeOfferRegistered
        assertEquals(5, oldEvent.offer.remainingStock)
        val unknownEvent =
            Codec.decodeEvent(
                """{"t":"TradeOfferRegistered","offer":{"id":"unknown","vendorId":"vendor","itemId":"pocao"}}""",
            ) as TradeOfferRegistered
        assertEquals(null, unknownEvent.offer.remainingStock)
    }

    @Test
    fun recusaServicoSemReferenciaOuComReceitaOuAcaoInexistente() {
        assertFalse(accepts(RegisterTradeService(TradeService("no-ref", "vendor", price = 5))))
        assertFalse(
            accepts(
                RegisterTradeService(
                    TradeService("both", "vendor", recipeId = "reparo-armadura", actionItemId = "pocao", actionId = "cura", price = 5),
                ),
            ),
        )
        assertFalse(accepts(RegisterTradeService(TradeService("unknown-recipe", "vendor", recipeId = "receita-inventada", price = 5))))
        assertFalse(
            accepts(
                RegisterTradeService(
                    TradeService("unknown-action", "vendor", actionItemId = "pocao", actionId = "acao-inventada", price = 5),
                ),
            ),
        )
        assertFalse(
            accepts(
                RegisterTradeService(
                    TradeService("unknown-action-item", "vendor", actionItemId = "bandagem", actionId = "cura", price = 5),
                ),
            ),
        )
    }

    @Test
    fun taxaEReparoPodemSerConfirmadosJuntosOuEstornadosSeFaltarMaterial() {
        fun engine(materialQty: Int) =
            GameEngine.restore(
                11L,
                config,
                listOf(
                    EntityCreated(Entity("npc", "Ferreiro", EntityKind.NPC, skillTreeLevels = mapOf("profissao-ferreiro-1" to 1))),
                    EntityCreated(Entity("hero", "Herói", EntityKind.PLAYER)),
                    PlaceAdded(Place("town", "Vila")),
                    TradeMarketRegistered(TradeMarket("market", "town")),
                    NpcVendorRegistered(NpcVendor("vendor", "npc", "market")),
                    TradeServiceRegistered(TradeService("repair", "vendor", recipeId = "reparo-armadura", price = 10)),
                    ItemChanged("hero", "prata", 50),
                    ItemChanged("hero", "material", materialQty),
                ),
            )

        val success = engine(1)
        val successMark = success.mark()
        assertTrue(success.execute(ConsumeItem("hero", "prata", 10)) is ExecResult.Accepted)
        val repaired = success.attemptCraft("hero", CraftKind.REPAIR, mapOf("material" to 1), mapOf("armadura" to 1), 100)
        assertTrue(repaired is CraftResult.Done && repaired.success)
        assertEquals(40, success.state.inventory["hero"]?.get("prata"))
        assertEquals(1, success.state.inventory["hero"]?.get("armadura"))
        assertEquals(null, success.state.inventory["hero"]?.get("material"))
        assertTrue(success.eventCount > successMark)

        val insufficient = engine(0)
        val mark = insufficient.mark()
        assertTrue(insufficient.execute(ConsumeItem("hero", "prata", 10)) is ExecResult.Accepted)
        assertTrue(
            insufficient.attemptCraft("hero", CraftKind.REPAIR, mapOf("material" to 1), mapOf("armadura" to 1), 100) is CraftResult.Refused,
        )
        insufficient.rollbackTo(mark)
        assertEquals(50, insufficient.state.inventory["hero"]?.get("prata"))
        assertEquals(null, insufficient.state.inventory["hero"]?.get("armadura"))
        assertEquals(null, insufficient.state.inventory["hero"]?.get("material"))
    }

    @Test
    fun servicoSemPrecoOuComPrecoNegativoEhRecusado() {
        assertFalse(accepts(RegisterTradeService(TradeService("no-price", "vendor", recipeId = "reparo-armadura"))))
        assertFalse(accepts(RegisterTradeService(TradeService("negative-price", "vendor", recipeId = "reparo-armadura", price = -1))))
    }

    @Test
    fun mapasComerciaisAusentesEmEstadoAntigoUsamDefaultsVazios() {
        val decoded =
            Codec.decodeState(
                """{"entities":{},"inventory":{},"equipped":{},"facts":{},"knowledge":{},"promises":{},"relations":{},"clocks":{},"conditions":{},"eventCount":0}""",
            )
        assertTrue(decoded.tradeMarkets.isEmpty())
        assertTrue(decoded.npcVendors.isEmpty())
        assertTrue(decoded.tradeOffers.isEmpty())
        assertTrue(decoded.tradeServices.isEmpty())
    }

    @Test
    fun configuracaoAntigaSemCatalogosComerciaisUsaDefaultsVazios() {
        val decoded = Codec.decodeConfig("""{"deathResource":"hp"}""")
        assertTrue(decoded.tradeItemIds.isEmpty())
        assertTrue(decoded.tradeRecipeIds.isEmpty())
        assertTrue(decoded.tradeItemActions.isEmpty())
    }

    @Test
    fun eventosEEstadoComerciaisFazemRoundTrip() {
        val event = TradeOfferRegistered(TradeOffer("offer", "vendor", "pocao", initialStock = null))
        assertEquals(event, Codec.decodeEvent(Codec.encode(event)))
        val registered = state.apply(event)
        assertEquals(registered, Codec.decodeState(Codec.encode(registered)))
        val serviceEvent = TradeServiceRegistered(TradeService("repair", "vendor", recipeId = "reparo-armadura", price = 75))
        assertEquals(serviceEvent, Codec.decodeEvent(Codec.encode(serviceEvent)))
        val withService = registered.apply(serviceEvent)
        assertEquals(75, Codec.decodeState(Codec.encode(withService)).tradeServices.getValue("repair").price)
    }
}
