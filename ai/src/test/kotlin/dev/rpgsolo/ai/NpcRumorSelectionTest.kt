package dev.rpgsolo.ai

import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.GameState
import dev.rpgsolo.engine.NpcDossier
import dev.rpgsolo.engine.NpcKnowledgeReference
import dev.rpgsolo.engine.NpcKnowledgeVisibility
import dev.rpgsolo.engine.NpcStructuredIdentity
import dev.rpgsolo.engine.Place
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NpcRumorSelectionTest {
    private fun state(
        alive: Boolean = true,
        presentPlaceId: String? = "forge",
    ): GameState {
        val knowledge =
            listOf(
                NpcKnowledgeReference("fact:profession", NpcKnowledgeVisibility.PUBLIC, "forge", "ferreiro"),
                NpcKnowledgeReference("fact:role", NpcKnowledgeVisibility.PUBLIC, "forge", "artesao"),
                NpcKnowledgeReference("fact:local", NpcKnowledgeVisibility.PUBLIC, "forge", "local"),
                NpcKnowledgeReference("fact:private", NpcKnowledgeVisibility.PRIVATE, "forge", "ferreiro"),
                NpcKnowledgeReference("fact:other-place", NpcKnowledgeVisibility.PUBLIC, "village", "ferreiro"),
                NpcKnowledgeReference("fact:unknown-topic", NpcKnowledgeVisibility.PUBLIC, "forge", "politica"),
                NpcKnowledgeReference("fact:missing", NpcKnowledgeVisibility.PUBLIC, "forge", "ferreiro"),
            )
        return GameState(
            entities =
                mapOf(
                    "hero" to Entity("hero", "Herói", EntityKind.PLAYER),
                    "smith" to Entity("smith", "Ferreiro", EntityKind.NPC, alive = alive),
                ),
            places = mapOf("forge" to Place("forge", "Ferraria"), "village" to Place("village", "Vila")),
            currentPlaceId = "forge",
            facts =
                mapOf(
                    "fact:profession" to "O minério chegou à ferraria.",
                    "fact:role" to "O artesão foi visto na praça.",
                    "fact:local" to "A ponte da vila está interditada.",
                    "fact:private" to "O ferreiro esconde uma dívida.",
                    "fact:other-place" to "O minério acabou na vila.",
                    "fact:unknown-topic" to "O conselho discutiu impostos.",
                ),
            npcDossiers =
                mapOf(
                    "smith" to
                        NpcDossier(
                            "smith",
                            structuredIdentity = NpcStructuredIdentity(originId = "anao", roleId = "artesao", professionId = "ferreiro"),
                            knowledge = knowledge,
                            presentPlaceId = presentPlaceId,
                        ),
                ),
        )
    }

    @Test
    fun selecionaSomenteConhecimentoPublicoDoLocalETopicoCompativel() {
        val selected = NpcRumorSelection.select(state(), "smith", "hero")
        assertEquals(listOf("fact:profession", "fact:role", "fact:local"), selected.map { it.factKey })
        assertEquals(listOf(3, 2, 0), selected.map { it.relevance })
        assertTrue(selected.none { it.factKey == "fact:private" || it.factKey == "fact:other-place" || it.factKey == "fact:missing" })
    }

    @Test
    fun limiteEhDeterministicoENaoUltrapassaCinco() {
        assertEquals(2, NpcRumorSelection.select(state(), "smith", "hero", 2).size)
        assertTrue(NpcRumorSelection.select(state(), "smith", "hero", 99).size <= NpcRumorSelection.MAX_RUMORS)
    }

    @Test
    fun semPresencaOuNpcVivoNaoHaRumor() {
        assertTrue(NpcRumorSelection.select(state(presentPlaceId = null), "smith", "hero").isEmpty())
        assertTrue(NpcRumorSelection.select(state(alive = false), "smith", "hero").isEmpty())
        assertTrue(NpcRumorSelection.select(state(), "unknown", "hero").isEmpty())
    }
}
