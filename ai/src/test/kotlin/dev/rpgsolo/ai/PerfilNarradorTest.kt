package dev.rpgsolo.ai

import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.InMemoryEventStore
import dev.rpgsolo.engine.Resource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** PF-04: o perfil entra no contexto do narrador só com rótulos, com teto no Lite. (Escrito; execução na validação final.) */
class PerfilNarradorTest {
    private val perfil =
        PerfilPersonagem.montar(
            origens = listOf(PerfilItem("anao", "Anão"), PerfilItem("anao-montanha", "Anão da Montanha")),
            papeis = listOf(PerfilItem("guerreiro", "Guerreiro"), PerfilItem("clerigo", "Clérigo")),
            oficios = listOf(PerfilItem("ferreiro", "Ferreiro")),
            vantagens = listOf(PerfilItem("visao-no-escuro", "Visão no Escuro")),
            desvantagens = listOf(PerfilItem("teimoso", "Teimoso")),
            marcas = listOf(PerfilItem("maldicao-x", "Maldição do Corvo")),
            procedencia = PerfilProcedencia(tipo = "cidade", reinoId = "reino-id-interno", cidade = "Pedra Alta"),
            efeitos = listOf(PerfilEfeito("forca", 2, "Raça: Anão", "e1")),
            tags = setOf("oficio-forja"),
            pontos =
                listOf(
                    PerfilGancho("ferraria", "Na ferraria, alguém procura {oficio}.", "Examinar a forja", "Ferreiro", listOf("ferraria")),
                ),
        )

    private fun session() =
        CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "T", 7L, EngineConfig(deathResource = "pv"))).also {
            it.execute(CreateEntity(Entity("hero", "Kira", EntityKind.PLAYER, resources = mapOf("pv" to Resource(10, 10)))))
        }

    @Test
    fun `perfil vazio nao gera secao em nenhum modo`() {
        assertNull(PerfilNarrador.texto(PerfilPersonagem.VAZIO, lite = true))
        assertNull(PerfilNarrador.texto(PerfilPersonagem.VAZIO, lite = false))
    }

    @Test
    fun `lite respeita o teto de tokens e traz origem classe e oficio`() {
        val texto = PerfilNarrador.texto(perfil, lite = true)
        assertNotNull(texto)
        val t = texto!!
        assertTrue(TokenEstimator.estimateLocal(t) <= PerfilNarrador.LITE_TETO_TOKENS)
        assertTrue("Anão" in t)
        assertTrue("Guerreiro" in t)
        // só a classe principal entra no Lite
        assertFalse("Clérigo" in t)
        // detalhes do modo API ficam de fora do Lite
        assertFalse("Teimoso" in t)
        assertFalse("Pedra Alta" in t)
    }

    @Test
    fun `lite com contador apertado corta por prioridade e nunca passa do teto`() {
        val contarPorPalavra: (String) -> Int = { it.split(Regex("\\s+")).size }
        val t = PerfilNarrador.texto(perfil, lite = true, contar = contarPorPalavra)
        assertNotNull(t)
        assertTrue(contarPorPalavra(t!!) <= PerfilNarrador.LITE_TETO_TOKENS)
        // um contador que cobra caro demais não deixa nem o primeiro trecho: sem seção
        assertNull(PerfilNarrador.texto(perfil, lite = true, contar = { 1000 }))
    }

    @Test
    fun `api traz mais detalhe e a cidade escolhida mas nao ids nem efeitos`() {
        val t = PerfilNarrador.texto(perfil, lite = false)!!
        listOf("Anão da Montanha", "Clérigo", "Ferreiro", "Visão no Escuro", "Teimoso", "Maldição do Corvo", "Pedra Alta").forEach {
            assertTrue("faltou $it", it in t)
        }
        assertFalse("reino-id-interno" in t)
        assertFalse("forca" in t)
        assertFalse("oficio-forja" in t)
        assertTrue("não é regra" in t || "não vira regra" in t)
    }

    @Test
    fun `secao nunca traz numeros`() {
        listOf(true, false).forEach { lite ->
            val t = PerfilNarrador.texto(perfil, lite = lite)!!
            assertFalse("sem dígitos no modo lite=$lite", t.any { it.isDigit() })
        }
    }

    @Test
    fun `api limita os itens por grupo`() {
        val muitos = PerfilPersonagem.montar(vantagens = (1..20).map { PerfilItem("v$it", "Vant$it") })
        val t = PerfilNarrador.texto(muitos, lite = false)!!
        assertEquals(PerfilNarrador.API_MAX_ITENS, Regex("Vant\\d+").findAll(t).count())
    }

    @Test
    fun `mesmo perfil gera o mesmo texto`() {
        assertEquals(PerfilNarrador.texto(perfil, lite = true), PerfilNarrador.texto(perfil, lite = true))
        assertEquals(PerfilNarrador.texto(perfil, lite = false), PerfilNarrador.texto(perfil, lite = false))
    }

    @Test
    fun `contexto inclui a secao do perfil no inicio das opcionais`() {
        val secao = PerfilNarrador.texto(perfil, lite = true)
        val user =
            ContextAssembler.build(
                ContextInput(session().state, "hero", "olho ao redor", perfil = secao, lite = true),
            ).messages.last().content
        assertTrue(secao!! in user)
        assertTrue(user.indexOf(secao) < user.indexOf("olho ao redor"))
    }

    @Test
    fun `sem perfil o contexto fica identico ao de antes`() {
        val s = session().state
        val antes = ContextAssembler.build(ContextInput(s, "hero", "olho ao redor")).messages.last().content
        val depois = ContextAssembler.build(ContextInput(s, "hero", "olho ao redor", perfil = null)).messages.last().content
        assertEquals(antes, depois)
        assertFalse("Perfil do herói" in antes)
    }

    @Test
    fun `pedido de reescrita da abertura cita ofício origem e classe sem acrescentar fatos`() {
        val draft = OpeningDraft("Kira está na Ferraria.\n\nO que Kira faz?", listOf("Observar"))
        val p = OpeningScene.rewritePrompt(draft, perfil)
        assertTrue("Ferreiro" in p)
        assertTrue("Anão" in p)
        assertTrue("Guerreiro" in p)
        assertTrue("sem inventar" in p)
        assertTrue("Kira está na Ferraria. O que Kira faz?" in p)
    }

    @Test
    fun `pedido de reescrita sem perfil e o mesmo de antes`() {
        val draft = OpeningDraft("Kira está na Ferraria.", listOf("Observar"))
        assertEquals(OpeningScene.rewritePrompt(draft), OpeningScene.rewritePrompt(draft, PerfilPersonagem.VAZIO))
        assertFalse("O herói é" in OpeningScene.rewritePrompt(draft))
    }

    @Test
    fun `linha de abertura sem oficio origem ou classe e nula`() {
        assertNull(PerfilNarrador.linhaDeAbertura(PerfilPersonagem.montar(vantagens = listOf(PerfilItem("v", "Vantagem")))))
    }
}
