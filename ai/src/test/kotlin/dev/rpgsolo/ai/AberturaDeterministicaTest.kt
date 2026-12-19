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
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Abertura própria do modo local: o motor monta lugar, NPC presente e primeira situação; o narrador de frases-modelo
 * entrega o rascunho, o narrador local só o reescreve e as opções de ação vêm do motor. (Escrito; execução no CI.)
 */
class AberturaDeterministicaTest {
    private val request = AiRequest(listOf(AiMessage(Role.USER, "ignorado")))

    private fun session(withWorld: Boolean = true) =
        CampaignSession.create(InMemoryEventStore(), CampaignRecord("c", "T", 5L, EngineConfig(deathResource = "pv"))).also {
            it.executeAll(
                listOf(
                    CreateEntity(Entity("hero", "Kira", EntityKind.PLAYER, resources = mapOf("pv" to Resource(10, 10)))),
                    CreateEntity(Entity("ana", "Ana Prado", EntityKind.NPC, concept = "espiã do rei")),
                ),
            )
            if (withWorld) {
                it.executeAll(
                    listOf(
                        AddPlace(
                            Place(
                                "vila",
                                "Vila das Brumas",
                                "Casas de pedra cercam uma praça de terra batida.",
                                secret = "O poço esconde um cofre",
                            ),
                        ),
                        AddPlace(Place("bosque", "Bosque Velho", "Árvores altas.")),
                        AddPlace(Place("mina", "Mina Selada", "Fechada há anos.")),
                        ConnectPlaces("vila", "bosque"),
                        ConnectPlaces("vila", "mina"),
                        DiscoverPlace("vila"),
                        DiscoverPlace("bosque"),
                    ),
                )
            }
        }

    private fun draft(
        s: CampaignSession,
        npcs: Set<String> = setOf("ana"),
        seed: Long = 1L,
    ) = OpeningScene.draft(s.state, "hero", npcs, seed)

    @Test fun aberturaTemLugarNpcESituacaoSemVazarSegredos() {
        val d = draft(session())
        assertTrue(d.text.contains("Vila das Brumas"))
        assertTrue(d.text.contains("Casas de pedra"))
        assertTrue(d.text.contains("Ana Prado"))
        assertTrue(d.text.contains("Kira"))
        assertTrue(d.text.contains("Bosque Velho"))
        assertFalse(d.text.contains("Mina Selada"))
        assertFalse(d.text.contains("cofre"))
        assertFalse(d.text.contains("espiã"))
        assertFalse(d.text.contains("{"))
        assertEquals(3, d.text.split("\n\n").size)
        assertTrue(d.text.trimEnd().endsWith("?"))
    }

    @Test fun mesmaSeedMesmoTexto() {
        val s = session()
        assertEquals(draft(s, seed = 5L), draft(s, seed = 5L))
        assertEquals(draft(s, seed = -7L), draft(s, seed = -7L))
    }

    @Test fun opcoesDoMotorSaoCurtasEDistintas() {
        val d = draft(session())
        assertTrue(d.options.size in 2..ProposalParser.MAX_SUGGESTIONS)
        assertTrue(d.options.contains("Falar com Ana Prado"))
        assertTrue(d.options.contains("Seguir para Bosque Velho"))
        assertEquals(d.options.size, d.options.distinct().size)
        assertTrue(d.options.all { it.trim().split(Regex("\\s+")).size <= 8 })
        assertEquals(d.options, SceneOptions.forScene(session().state, "hero", setOf("ana")))
    }

    @Test fun semLugarENpcAindaAbreEOferecePcoes() {
        val d = draft(session(withWorld = false), npcs = emptySet())
        assertTrue(d.text.contains("Kira"))
        assertFalse(d.text.contains("Daqui partem"))
        assertTrue(d.options.size >= 2)
        assertFalse(d.options.any { it.startsWith("Falar com") || it.startsWith("Seguir para") })
    }

    @Test fun descricaoLongaEhCortada() {
        val longa = "Uma rua estreita sobe entre muros altos. ".repeat(30)
        val s = session(withWorld = false)
        s.executeAll(listOf(AddPlace(Place("rua", "Rua Alta", longa)), DiscoverPlace("rua")))
        val first = draft(s).text.split("\n\n").first()
        assertTrue(first.length < SceneFacts.MAX_DESCRIPTION_CHARS + 200)
        assertTrue(first.trimEnd().endsWith("."))
    }

    @Test fun pedidoDeReescritaTrazORascunhoEmUmaLinha() {
        val d = draft(session())
        val p = OpeningScene.rewritePrompt(d)
        assertTrue(p.contains("não acrescente fatos"))
        assertFalse(p.substringAfter("Abertura: ").contains("\n"))
        assertTrue(p.contains("Vila das Brumas"))
    }

    @Test fun frasesModeloEntregamAAberturaDoMotor() {
        val s = session()
        val d = draft(s)
        val chunks = mutableListOf<String>()
        val turn =
            NarratorTurn(
                s,
                request,
                input = PlayInput("hero", PlayController.OPENING_PROMPT, opening = d),
                playerEntityId = "hero",
                onNarrativeChunk = { chunks += it },
            )
        val out = TemplateNarrator().narrate(turn) as TurnOutcome.Applied
        assertEquals(d.text, out.narrative)
        assertEquals(d.options, out.suggestions)
        assertTrue(out.events.isEmpty())
        assertEquals(listOf(d.text), chunks)
        assertFalse(out.narrative.endsWith("age."))
    }

    private fun controller(
        s: CampaignSession,
        narrator: NarratorPort,
    ) = PlayController(s, GameLoop(ScriptedProvider(emptyList()), narrator = narrator), "hero", "pv", {
        null
    }, openingNpcIds = { setOf("ana") })

    @Test fun controladorAbreComFrasesModeloEMostraAsOpcoes() {
        val c = controller(session(), NarratorRouter(TemplateNarrator()))
        assertTrue(c.needsOpening())
        assertTrue(c.openScene() is PlayResult.Played)
        val line = c.lines.single()
        assertEquals(Author.MASTER, line.author)
        assertTrue(line.text.contains("Ana Prado"))
        assertTrue(c.suggestions().contains("Falar com Ana Prado"))
        assertFalse(c.needsOpening())
    }

    private class Fake(
        override val kind: NarratorKind,
    ) : NarratorPort {
        override val name: String = kind.name.lowercase()
        var lastTurn: NarratorTurn? = null

        override fun narrate(turn: NarratorTurn): TurnOutcome {
            lastTurn = turn
            return TurnOutcome.Applied("cena reescrita", emptyList())
        }
    }

    @Test fun narradorLocalRecebeORascunhoEAsOpcoesSaoDoMotor() {
        val local = Fake(NarratorKind.LOCAL)
        val c = controller(session(), local)
        assertTrue(c.openScene() is PlayResult.Played)
        val user = local.lastTurn!!.request.messages.last().content
        assertTrue(user.contains("Reescreva a abertura"))
        assertTrue(user.contains("Ana Prado"))
        assertEquals("cena reescrita", c.lines.single().text)
        assertTrue(c.suggestions().contains("Falar com Ana Prado"))
    }

    @Test fun narradorDeApiSegueOCaminhoDeSempreESemOpcoesDoMotor() {
        val api = Fake(NarratorKind.API)
        val c = controller(session(), api)
        assertTrue(c.openScene() is PlayResult.Played)
        val user = api.lastTurn!!.request.messages.last().content
        assertTrue(user.contains("Abra a história agora"))
        assertFalse(user.contains("Reescreva a abertura"))
        assertTrue(c.suggestions().isEmpty())
    }
}
