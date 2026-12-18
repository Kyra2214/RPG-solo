package dev.rpgsolo.ai

import dev.rpgsolo.engine.AddPlace
import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** PF-05: opções de ação e escopos de teste ligados ao perfil, sem mudar regra. (Escrito; execução na validação final.) */
class PerfilOpcoesTest {
    private val ferreiro =
        PerfilPersonagem.montar(
            oficios = listOf(PerfilItem("ferreiro", "Ferreiro")),
            efeitos =
                listOf(
                    PerfilEfeito("forja", 1, "Ofício: Ferreiro", "e1"),
                    PerfilEfeito("forca", 3, "Raça: Anão", "e2"),
                    PerfilEfeito("furtividade", -2, "Desvantagem", "e3"),
                    PerfilEfeito("forca", 2, "Classe: Guerreiro", "e4"),
                ),
            pontos =
                listOf(
                    PerfilGancho(
                        "ferraria",
                        "Na ferraria, alguém procura {oficio}.",
                        "Examinar a forja",
                        "Ferreiro",
                        listOf("ferraria", "forja"),
                    ),
                ),
        )

    private fun state(lugar: String) =
        CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "T", 3L, EngineConfig(deathResource = "pv"))).also {
            it.executeAll(
                listOf(
                    CreateEntity(Entity("hero", "Kira", EntityKind.PLAYER, resources = mapOf("pv" to Resource(10, 10)))),
                    AddPlace(Place("l", lugar, "Um lugar.")),
                    DiscoverPlace("l"),
                ),
            )
        }.state

    @Test
    fun `botao do perfil entra so quando o lugar combina com o cenario`() {
        assertTrue("Examinar a forja" in SceneOptions.forScene(state("Ferraria do Norte"), "hero", emptySet(), ferreiro))
        assertFalse("Examinar a forja" in SceneOptions.forScene(state("Taverna do Gato"), "hero", emptySet(), ferreiro))
    }

    @Test
    fun `sem perfil as opcoes da cena sao as de antes`() {
        val s = state("Ferraria do Norte")
        assertEquals(SceneOptions.forScene(s, "hero", emptySet()), SceneOptions.forScene(s, "hero", emptySet(), PerfilPersonagem.VAZIO))
    }

    @Test
    fun `opcoes continuam deterministicas e dentro do limite`() {
        val s = state("Ferraria do Norte")
        val a = SceneOptions.forScene(s, "hero", emptySet(), ferreiro)
        assertEquals(a, SceneOptions.forScene(s, "hero", emptySet(), ferreiro))
        assertTrue(a.size <= ProposalParser.MAX_SUGGESTIONS)
    }

    @Test
    fun `escopos favoraveis ignoram bonus negativo e repeticao e ordenam pelo maior bonus`() {
        assertEquals(listOf("forca", "forja"), PerfilOpcoes.escoposFavoraveis(ferreiro))
    }

    @Test
    fun `escopos respeitam o limite`() {
        val muitos = PerfilPersonagem.montar(efeitos = (1..12).map { PerfilEfeito("s$it", it, "o", "e$it") })
        assertEquals(PerfilOpcoes.MAX_ESCOPOS, PerfilOpcoes.escoposFavoraveis(muitos).size)
    }

    @Test
    fun `secao de testes cita escopos mas manda nao citar ids nem numeros e e nula sem escopo`() {
        val t = PerfilOpcoes.secaoDeTestes(ferreiro)!!
        assertTrue("forca, forja" in t)
        assertTrue("não cite ids nem números" in t)
        assertNull(PerfilOpcoes.secaoDeTestes(PerfilPersonagem.VAZIO))
        assertNull(PerfilOpcoes.secaoDeTestes(PerfilPersonagem.montar(efeitos = listOf(PerfilEfeito("x", -1, "o", "e")))))
    }

    @Test
    fun `perfil da api traz a acao da cena e o lite nunca traz`() {
        val api = PerfilNarrador.texto(ferreiro, lite = false, botaoDaCena = "Examinar a forja")!!
        assertTrue("Examinar a forja" in api)
        val lite = PerfilNarrador.texto(ferreiro, lite = true, botaoDaCena = "Examinar a forja")!!
        assertFalse("Examinar a forja" in lite)
        assertTrue(TokenEstimator.estimateLocal(lite) <= PerfilNarrador.LITE_TETO_TOKENS)
    }

    @Test
    fun `botao da cena sem correspondencia e nulo`() {
        assertNull(PerfilOpcoes.botaoDaCena(ferreiro, "Taverna do Gato"))
        assertNull(PerfilOpcoes.botaoDaCena(ferreiro, null))
    }
}
