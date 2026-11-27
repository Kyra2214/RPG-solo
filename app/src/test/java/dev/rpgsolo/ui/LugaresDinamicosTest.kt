package dev.rpgsolo.ui

import dev.rpgsolo.engine.AddPlace
import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.DiscoverPlace
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.InMemoryEventStore
import dev.rpgsolo.engine.MoveToPlace
import dev.rpgsolo.engine.Place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 4.1.2 (escrito, não executado; roda na validação final). */
class LugaresDinamicosTest {
    private fun sessao(): CampaignSession {
        val s = CampaignSession.create(InMemoryEventStore(), CampaignRecord("c1", "teste", 1L, EngineConfig()))
        s.executeAll(listOf(AddPlace(Place("vila", "Vila Verde", "Uma vila.")), DiscoverPlace("vila")))
        return s
    }

    @Test
    fun criaTavernaLigadaEDescobertaSemMexerNoLocalAtual() {
        val s = sessao()
        val (id, erro) = LugaresDinamicos.garantir(s, TipoLugar.TAVERNA)
        assertNull(erro)
        assertEquals("vila.dyn.taverna", id)
        assertEquals("Taverna de Vila Verde", s.state.places.getValue(id!!).name)
        assertTrue(id in s.state.knownPlaces)
        assertTrue(id in s.state.placeLinks["vila"].orEmpty())
        assertEquals("vila", s.state.currentPlaceId)
    }

    @Test
    fun pedirDeNovoNaoDuplicaNada() {
        val s = sessao()
        LugaresDinamicos.garantir(s, TipoLugar.LOJA)
        val antes = s.state.places.size
        val eventos = s.eventCount
        val (id, erro) = LugaresDinamicos.garantir(s, TipoLugar.LOJA)
        assertNull(erro)
        assertNotNull(id)
        assertEquals(antes, s.state.places.size)
        assertEquals(eventos, s.eventCount)
    }

    @Test
    fun dentroDoEstabelecimentoPedeAPartirDaOrigem() {
        val s = sessao()
        val (taverna, _) = LugaresDinamicos.garantir(s, TipoLugar.TAVERNA)
        assertNull((s.execute(MoveToPlace(taverna!!)) as? dev.rpgsolo.engine.ExecResult.Rejected)?.reason)
        val (loja, erro) = LugaresDinamicos.garantir(s, TipoLugar.LOJA)
        assertNull(erro)
        assertEquals("vila.dyn.loja", loja)
        assertTrue(loja in s.state.placeLinks["vila"].orEmpty())
        assertFalse(LugaresDinamicos.ehDinamico("vila"))
        assertEquals("vila", LugaresDinamicos.origemDe("vila.dyn.loja"))
    }

    @Test
    fun semLocalAtualRecusaComMotivo() {
        val s = CampaignSession.create(InMemoryEventStore(), CampaignRecord("c2", "vazia", 1L, EngineConfig()))
        val (id, erro) = LugaresDinamicos.garantir(s, TipoLugar.HOSPEDARIA)
        assertNull(id)
        assertNotNull(erro)
    }

    @Test
    fun idLongoRespeitaLimiteDe80() {
        val id = LugaresDinamicos.idDe("x".repeat(200), TipoLugar.HOSPEDARIA)
        assertEquals(80, id.length)
        assertTrue(id.endsWith(".dyn.hospedaria"))
    }
}
