package dev.rpgsolo.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TradeTest {
    private val config =
        EngineConfig(
            tradeItemIds = setOf("pocao", "bandagem"),
            tradeRecipeIds = setOf("reparo-armadura"),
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
        assertTrue(accepts(RegisterTradeService(TradeService("service-recipe", "vendor", recipeId = "reparo-armadura"))))
        assertTrue(accepts(RegisterTradeService(TradeService("service-action", "vendor", actionItemId = "pocao", actionId = "cura"))))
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
    fun recusaServicoSemReferenciaOuComReceitaOuAcaoInexistente() {
        assertFalse(accepts(RegisterTradeService(TradeService("no-ref", "vendor"))))
        assertFalse(accepts(RegisterTradeService(TradeService("both", "vendor", recipeId = "reparo-armadura", actionItemId = "pocao", actionId = "cura"))))
        assertFalse(accepts(RegisterTradeService(TradeService("unknown-recipe", "vendor", recipeId = "receita-inventada"))))
        assertFalse(accepts(RegisterTradeService(TradeService("unknown-action", "vendor", actionItemId = "pocao", actionId = "acao-inventada"))))
        assertFalse(accepts(RegisterTradeService(TradeService("unknown-action-item", "vendor", actionItemId = "bandagem", actionId = "cura"))))
    }

    @Test
    fun mapasComerciaisAusentesEmEstadoAntigoUsamDefaultsVazios() {
        val decoded = Codec.decodeState("""{"entities":{},"inventory":{},"equipped":{},"facts":{},"knowledge":{},"promises":{},"relations":{},"clocks":{},"conditions":{},"eventCount":0}""")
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
    }
}
