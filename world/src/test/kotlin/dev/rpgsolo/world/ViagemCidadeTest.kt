package dev.rpgsolo.world

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 4.1.1: a viagem só instancia ids que são cidades do molde (escrito, não executado; roda na validação final). */
class ViagemCidadeTest {
    @Test
    fun cidadeDoMoldeEReconhecida() {
        val mundo = Conformidade.mundo
        val cidadeId = mundo.t.getValue("cidade").first().getValue("id")
        assertTrue(InstanciacaoCena.ehCidade(mundo, cidadeId))
    }

    @Test
    fun idForaDoMoldeNaoEhCidade() {
        val mundo = Conformidade.mundo
        assertFalse(InstanciacaoCena.ehCidade(mundo, "taverna-inventada"))
        assertFalse(InstanciacaoCena.ehCidade(mundo, ""))
    }

    @Test
    fun cenaDaCidadeReconhecidaUsaOMesmoIdComoLocal() {
        val mundo = Conformidade.mundo
        val cidadeId = mundo.t.getValue("cidade").first().getValue("id")
        val cena = InstanciacaoCena.cena(mundo, null, cidadeId)
        assertNotNull(cena)
        assertEquals(cidadeId, cena!!.local.id)
    }
    @Test
    fun cenaRecebeEPreservaPerfilDoHeroi() {
        val mundo = Conformidade.mundo
        val cidadeId = mundo.t.getValue("cidade").first().getValue("id")
        val perfil = PerfilCena(professionIds = setOf("ferreiro"), roleIds = setOf("guerreiro"))
        val cena = InstanciacaoCena.cena(mundo, null, cidadeId, perfil = perfil)
        assertNotNull(cena)
        assertEquals(perfil, cena!!.perfil)
    }

    @Test
    fun chamadaLegadaUsaPerfilVazio() {
        val mundo = Conformidade.mundo
        val cidadeId = mundo.t.getValue("cidade").first().getValue("id")
        val cena = InstanciacaoCena.cena(mundo, null, cidadeId)
        assertNotNull(cena)
        assertEquals(PerfilCena(), cena!!.perfil)
    }

}
