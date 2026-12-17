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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NpcInitialReactionTest {
    private val factKey = "hero-profession:hero:ferreiro"
    private val profile = PerfilPersonagem.montar(oficios = listOf(PerfilItem("ferreiro", "Ferreiro")))

    private fun state(
        presentPlaceId: String? = "forge",
        relation: Int = 0,
        knowsProfession: Boolean = true,
        alive: Boolean = true,
    ): GameState {
        val knowledge =
            if (knowsProfession) {
                listOf(
                    NpcKnowledgeReference(factKey, NpcKnowledgeVisibility.PRIVATE, "forge"),
                )
            } else {
                emptyList()
            }
        return GameState(
            entities =
                mapOf(
                    "hero" to Entity("hero", "Herói", EntityKind.PLAYER),
                    "smith" to Entity("smith", "Ferreiro", EntityKind.NPC, alive = alive),
                ),
            places = mapOf("forge" to Place("forge", "Ferraria")),
            currentPlaceId = "forge",
            facts = mapOf(factKey to "O herói trabalha como ferreiro."),
            npcDossiers =
                mapOf(
                    "smith" to
                        NpcDossier(
                            "smith",
                            structuredIdentity = NpcStructuredIdentity(professionId = "ferreiro"),
                            knowledge = knowledge,
                            presentPlaceId = presentPlaceId,
                        ),
                ),
            relations = mapOf("smith\u0000hero" to relation),
        )
    }

    @Test
    fun reconhecimentoExigeIdentidadeConhecimentoEPresencaExplicitos() {
        val result = NpcInitialReaction.resolve(state(), "hero", "smith", profile)
        assertEquals(NpcReactionTone.PROFESSIONAL_RECOGNITION, result?.tone)
        assertEquals("forge", result?.placeId)
        assertEquals("Ferraria", result?.placeName)
        assertEquals(factKey, result?.knownFacts?.single()?.key)
        assertTrue(result!!.contextText().contains("PRIVADO: não revelar ao jogador"))
        assertTrue(result.contextText().contains("não transformar orientação em bônus"))
    }

    @Test
    fun relacaoPreexistenteModulaOrientacaoSemAlterarNumero() {
        val hostile = state(relation = -45)
        val result = NpcInitialReaction.resolve(hostile, "hero", "smith", profile)
        assertEquals(NpcReactionTone.PROFESSIONAL_RESERVE, result?.tone)
        assertEquals(-45, result?.recordedRelation)
        assertTrue(result!!.guidance.contains("não apaga a hostilidade"))
        val friendly = NpcInitialReaction.resolve(state(relation = 40), "hero", "smith", profile)
        assertEquals(NpcReactionTone.PROFESSIONAL_WARMTH, friendly?.tone)
        assertEquals(40, friendly?.recordedRelation)
    }

    @Test
    fun dadosAusentesNpcAusenteOuMortoMantemComportamentoNeutro() {
        assertNull(NpcInitialReaction.resolve(state(presentPlaceId = null), "hero", "smith", profile))
        assertNull(NpcInitialReaction.resolve(state(knowsProfession = false), "hero", "smith", profile))
        val missingFactState = state().copy(facts = emptyMap())
        assertNull(NpcInitialReaction.resolve(missingFactState, "hero", "smith", profile))
        assertNull(NpcInitialReaction.resolve(state(alive = false), "hero", "smith", profile))
        assertNull(NpcInitialReaction.resolve(state(), "hero", "unknown", profile))
    }

    @Test
    fun regraPodeExigirOrigemEPapelExatosComConhecimentoCorrespondente() {
        val origin = "hero-origin:hero:anao"
        val role = "hero-role:hero:artesao"
        val base = state()
        val customState =
            base.copy(
                facts = base.facts + (origin to "Origem conhecida") + (role to "Papel conhecido"),
                npcDossiers =
                    base.npcDossiers + (
                        "smith" to
                            base.npcDossiers.getValue("smith").copy(
                                structuredIdentity =
                                    NpcStructuredIdentity(
                                        originId = "anao",
                                        roleId = "artesao",
                                        professionId = "ferreiro",
                                    ),
                                knowledge =
                                    base.npcDossiers.getValue("smith").knowledge +
                                        listOf(
                                            NpcKnowledgeReference(origin, NpcKnowledgeVisibility.PRIVATE, "forge"),
                                            NpcKnowledgeReference(role, NpcKnowledgeVisibility.PUBLIC, "forge"),
                                        ),
                            )
                    ),
            )
        val customProfile =
            PerfilPersonagem.montar(
                origens = listOf(PerfilItem("anao", "Anão")),
                papeis = listOf(PerfilItem("artesao", "Artesão")),
                oficios = listOf(PerfilItem("ferreiro", "Ferreiro")),
            )
        val rule =
            NpcInitialReactionRule(
                id = "origem-papel-oficio",
                heroOriginId = "anao",
                heroRoleId = "artesao",
                heroProfessionId = "ferreiro",
                npcOriginId = "anao",
                npcRoleId = "artesao",
                npcProfessionId = "ferreiro",
                guidance = "Reconhece a origem, o papel e o ofício compartilhados.",
            )
        assertEquals(rule.id, NpcInitialReaction.resolve(customState, "hero", "smith", customProfile, listOf(rule))?.ruleId)
    }
}
