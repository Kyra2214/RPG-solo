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

    @Test
    fun npcCompativelComOficioDoPerfilESelecionadoNaCena() {
        val mundo = Conformidade.mundo
        val cidadeEProfissao =
            mundo.t.getValue("cidade").firstNotNullOf { cidade ->
                val cidadeId = cidade.getValue("id")
                val npc =
                    mundo.t.getValue("npc")
                        .filter { it["cidade"] == cidadeId && it["vivo"] == "sim" }
                        .filter { !it["profissao"].isNullOrBlank() && it["profissao"] != "—" }
                        .sortedBy { it["id"] }
                        .firstOrNull()
                if (npc == null) null else cidadeId to npc
            }
        val (cidadeId, npc) = cidadeEProfissao
        val profissao = npc.getValue("profissao")
        val cena =
            InstanciacaoCena.cena(
                mundo,
                null,
                cidadeId,
                perfil = PerfilCena(professionIds = setOf(profissao)),
            )
        assertNotNull(cena)
        assertTrue(cena!!.npcs.any { it.id == npc.getValue("id") })
        assertTrue(cena.npcs.single { it.id == npc.getValue("id") }.conceito.contains("Ofício:"))
    }

    @Test
    fun faccaoLideradaPorNpcDoOficioDoPerfilGanhaPrioridade() {
        val mundo = Conformidade.mundo
        val escolha =
            mundo.t.getValue("cidade").firstNotNullOf { cidade ->
                val cidadeId = cidade.getValue("id")
                val faccoes =
                    mundo.t.getValue("faccao").filter {
                        cidadeId in it.getValue("presenca_cidades").split(';').map(String::trim)
                    }
                val idsLideres = faccoes.mapNotNull { it["lideranca"] }.toSet()
                val lider =
                    mundo.t.getValue("npc")
                        .filter { it["id"] in idsLideres && it["cidade"] == cidadeId && it["vivo"] == "sim" }
                        .filter { !it["profissao"].isNullOrBlank() && it["profissao"] != "—" }
                        .sortedBy { it["id"] }
                        .firstOrNull()
                if (faccoes.size < 2 || lider == null) null else Triple(cidadeId, faccoes, lider)
            }
        val (cidadeId, faccoes, lider) = escolha
        val profissao = lider.getValue("profissao")
        val idsCompativeis =
            faccoes.filter { faccao ->
                val liderId = faccao["lideranca"]
                mundo.t.getValue("npc").any { it["id"] == liderId && it["profissao"] == profissao }
            }.mapNotNull { it["id"] }.toSet()
        val cena =
            InstanciacaoCena.cena(
                mundo,
                null,
                cidadeId,
                perfil = PerfilCena(professionIds = setOf(profissao)),
            )
        assertNotNull(cena)
        assertTrue(cena!!.faccoes.isNotEmpty())
        assertTrue(cena.faccoes.first().id in idsCompativeis)
        assertTrue(cena.faccoes.first().descricao.contains("Liderança:"))
    }

    @Test
    fun npcCompativelComPapelDoPerfilESelecionadoNaCena() {
        val mundo = Conformidade.mundo
        val cidadeEPapel =
            mundo.t.getValue("cidade").firstNotNullOf { cidade ->
                val cidadeId = cidade.getValue("id")
                val npc =
                    mundo.t.getValue("npc")
                        .filter { it["cidade"] == cidadeId && it["vivo"] == "sim" }
                        .filter { !it["papeis"].isNullOrBlank() && it["papeis"] != "—" }
                        .sortedBy { it["id"] }
                        .firstOrNull()
                val papel = npc?.get("papeis")?.split(';')?.map(String::trim)?.firstOrNull { it.isNotBlank() && it != "—" }
                if (npc == null || papel == null) null else Triple(cidadeId, npc, papel)
            }
        val (cidadeId, npc, papel) = cidadeEPapel
        val cena =
            InstanciacaoCena.cena(
                mundo,
                null,
                cidadeId,
                perfil = PerfilCena(roleIds = setOf(papel)),
            )
        assertNotNull(cena)
        assertTrue(cena!!.npcs.any { it.id == npc.getValue("id") })
        assertTrue(cena.npcs.single { it.id == npc.getValue("id") }.conceito.contains("Papéis:"))
    }

    @Test
    fun faccaoLideradaPorNpcComPapelDoPerfilGanhaPrioridade() {
        val mundo = Conformidade.mundo
        val escolha =
            mundo.t.getValue("cidade").firstNotNullOf { cidade ->
                val cidadeId = cidade.getValue("id")
                val faccoes =
                    mundo.t.getValue("faccao").filter {
                        cidadeId in it.getValue("presenca_cidades").split(';').map(String::trim)
                    }
                val idsLideres = faccoes.mapNotNull { it["lideranca"] }.toSet()
                val lider =
                    mundo.t.getValue("npc")
                        .filter { it["id"] in idsLideres && it["cidade"] == cidadeId && it["vivo"] == "sim" }
                        .filter { !it["papeis"].isNullOrBlank() && it["papeis"] != "—" }
                        .sortedBy { it["id"] }
                        .firstOrNull()
                val papel = lider?.get("papeis")?.split(';')?.map(String::trim)?.firstOrNull { it.isNotBlank() && it != "—" }
                if (faccoes.size < 2 || lider == null || papel == null) null else Triple(cidadeId, faccoes, papel)
            }
        val (cidadeId, faccoes, papel) = escolha
        val idsCompativeis =
            faccoes.filter { faccao ->
                val liderId = faccao["lideranca"]
                mundo.t.getValue("npc").any { npc ->
                    npc["id"] == liderId && npc["papeis"]?.split(';')?.map(String::trim)?.contains(papel) == true
                }
            }.mapNotNull { it["id"] }.toSet()
        val cena =
            InstanciacaoCena.cena(
                mundo,
                null,
                cidadeId,
                perfil = PerfilCena(roleIds = setOf(papel)),
            )
        assertNotNull(cena)
        assertTrue(cena!!.faccoes.isNotEmpty())
        assertTrue(cena.faccoes.first().id in idsCompativeis)
        assertTrue(cena.faccoes.first().descricao.contains("Liderança:"))
    }

    @Test
    fun perfilVazioPreservaOrdemAnteriorDaCena() {
        val mundo = Conformidade.mundo
        val cidadeId = mundo.t.getValue("cidade").first().getValue("id")
        val semPerfil = InstanciacaoCena.cena(mundo, null, cidadeId)
        val perfilVazio = InstanciacaoCena.cena(mundo, null, cidadeId, perfil = PerfilCena())
        assertNotNull(semPerfil)
        assertNotNull(perfilVazio)
        assertEquals(semPerfil!!.npcs.map { it.id }, perfilVazio!!.npcs.map { it.id })
        assertEquals(semPerfil.faccoes.map { it.id }, perfilVazio.faccoes.map { it.id })
    }
}
