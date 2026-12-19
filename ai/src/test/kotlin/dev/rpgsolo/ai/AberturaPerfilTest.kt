package dev.rpgsolo.ai

import dev.rpgsolo.engine.AddPlace
import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.ConnectPlaces
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.DiscoverPlace
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.InMemoryEventStore
import dev.rpgsolo.engine.Place
import dev.rpgsolo.engine.Resource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** PF-03: a abertura usa o perfil só quando o lugar inicial já existe no mundo com o tipo do cenário. (Escrito; execução no CI.) */
class AberturaPerfilTest {
    private val ferreiro =
        PerfilPersonagem.montar(
            oficios = listOf(PerfilItem("ferreiro", "Ferreiro")),
            pontos =
                listOf(
                    PerfilGancho(
                        "ferraria",
                        "Na ferraria, alguém procura um aventureiro que também entenda de {oficio}.",
                        "Pegar o martelo e examinar a forja",
                        "Ferreiro",
                        listOf("ferraria", "forja"),
                    ),
                ),
        )

    private fun session(placeName: String) =
        CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "T", 5L, EngineConfig(deathResource = "pv"))).also {
            it.executeAll(
                listOf(
                    CreateEntity(Entity("hero", "Kira", EntityKind.PLAYER, resources = mapOf("pv" to Resource(10, 10)))),
                    CreateEntity(Entity("ana", "Ana Prado", EntityKind.NPC)),
                    AddPlace(Place("lugar", placeName, "Fumaça sobe do telhado baixo.")),
                    AddPlace(Place("rua", "Rua Larga", "Calçada de pedra.")),
                    ConnectPlaces("lugar", "rua"),
                    DiscoverPlace("lugar"),
                    DiscoverPlace("rua"),
                ),
            )
        }

    private fun draft(
        s: CampaignSession,
        perfil: PerfilPersonagem,
    ) = OpeningScene.draft(s.state, "hero", setOf("ana"), 1L, perfil)

    @Test fun lugarCombinandoComOCenarioUsaOGanchoComOOficio() {
        val d = draft(session("Ferraria do Velho Brás"), ferreiro)
        assertTrue(d.text.contains("Na ferraria, alguém procura um aventureiro que também entenda de Ferreiro."))
        assertTrue(d.options.contains("Pegar o martelo e examinar a forja"))
        assertFalse(d.text.contains("{"))
        assertTrue(d.options.all { it.trim().split(Regex("\\s+")).size <= 8 })
        assertTrue(d.options.size <= ProposalParser.MAX_SUGGESTIONS)
    }

    @Test fun lugarSemCorrespondenciaDaAAberturaDeSempre() {
        val s = session("Praça do Mercado Velho")
        assertEquals(draft(s, PerfilPersonagem.VAZIO), draft(s, ferreiro))
    }

    @Test fun perfilVazioNaoMudaNada() {
        val s = session("Ferraria do Velho Brás")
        assertEquals(OpeningScene.draft(s.state, "hero", setOf("ana"), 1L), draft(s, PerfilPersonagem.VAZIO))
    }

    @Test fun reconheceSoPalavraInteiraSemAcento() {
        assertNotNull(PerfilCenario.pontoDoLugar(ferreiro, "A FERRARIA do Brás"))
        assertNull(PerfilCenario.pontoDoLugar(ferreiro, "Ferrariazinha"))
        assertNull(PerfilCenario.pontoDoLugar(ferreiro, null))
        assertNull(PerfilCenario.pontoDoLugar(ferreiro, "  "))
        assertEquals(setOf("forja", "d", "ouro"), PerfilCenario.palavras("Forja d'Ouro"))
    }

    @Test fun primeiroPontoQueCombinaVenceNaOrdemDoPerfil() {
        val a = PerfilGancho("oficina", "ga", "ba", "A", listOf("oficina"))
        val b = PerfilGancho("ferraria", "gb", "bb", "B", listOf("ferraria"))
        val p = PerfilPersonagem.montar(pontos = listOf(a, b))
        assertEquals("gb", PerfilCenario.pontoDoLugar(p, "Ferraria")!!.gancho)
        assertEquals("ga", PerfilCenario.pontoDoLugar(p, "Oficina e Ferraria")!!.gancho)
    }

    @Test fun mesmaSeedMesmoTextoComPerfil() {
        val s = session("Ferraria do Velho Brás")
        assertEquals(draft(s, ferreiro), draft(s, ferreiro))
    }

    @Test fun naoVazaSegredoNemMoveOPersonagem() {
        val s = session("Ferraria do Velho Brás")
        val antes = s.state.currentPlaceId
        draft(s, ferreiro)
        assertEquals(antes, s.state.currentPlaceId)
    }
}
