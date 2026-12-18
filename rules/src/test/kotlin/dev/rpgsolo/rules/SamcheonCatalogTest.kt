package dev.rpgsolo.rules

import dev.rpgsolo.engine.SamcheonQuests
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SamcheonCatalogTest {
    private val catalog = SamcheonCatalogLoader.catalog

    @Test
    fun contagensECoberturaDeTodasAsCidadesEReinos() {
        assertEquals(30, catalog.places.size)
        assertEquals(setOf("Murim", "Abismo Carmesim", "Terras Feras"), catalog.places.map { it.continent }.toSet())
        assertEquals(17, catalog.clocks.size)
        assertEquals(2970, catalog.secondaries.size)
        assertEquals(119, catalog.principals.size)
        assertEquals(51, catalog.generated.size)
        assertEquals(99, catalog.principals.count { it.id.matches(Regex("mission\\.murim-\\d+")) })
        assertEquals(20, catalog.principals.count { it.id.matches(Regex("mission\\.murim-e\\d+")) })
        catalog.places.forEach { place ->
            assertEquals(place.id, 99, catalog.secondaries.count { it.placeId == place.id })
            assertTrue(place.id, catalog.principals.any { it.placeId == place.id })
            assertTrue(
                place.id,
                catalog.generated.any { it.placeId == place.id } || catalog.principals.count { it.placeId == place.id } >= 2,
            )
        }
        catalog.clocks.forEach { clock ->
            assertEquals(clock.id, 3, catalog.generated.count { it.liveEvent == clock.id })
        }
    }

    @Test
    fun semTextoGenericoDoMoldeAnterior() {
        val banned = listOf("responsavel-", "Aceita o encargo", "força de referência", "sequência local", "Prova de técnica em")
        val allText =
            catalog.all.joinToString("\n") {
                listOf(it.title, it.text, it.objective, it.openingLine, it.offerStory, it.archetype).joinToString("|")
            }
        banned.forEach { assertFalse(it, allText.contains(it)) }
        assertTrue(catalog.all.all { it.archetype.isNotBlank() && it.openingLine.isNotBlank() && it.offerStory.isNotBlank() })
        assertTrue(catalog.all.any { it.archetype.contains("namgung") })
        assertTrue(catalog.all.any { it.text.contains("pedra espiritual") || it.objective.contains("pedra") })
    }

    @Test
    fun efeitosECondicoesParseaveisPeloMotor() {
        val effects = catalog.all.flatMap { it.effects.split(';') }.map { it.trim() }.filter { it.isNotEmpty() }
        assertTrue(
            effects.all { effect ->
                effect.startsWith("xp=") || effect.startsWith("pedra_espiritual=") || effect.startsWith("ouro=") ||
                    effect.startsWith("item=") || effect.startsWith("flag:") || effect.startsWith("mapa=") ||
                    effect.startsWith("conhecimento=") || effect.startsWith("reputacao:")
            },
        )
        assertTrue(catalog.all.all { it.condition.contains("nivel>=") })
        assertEquals(SamcheonQuests.WORLD_ID, "world.samcheon")
    }

    @Test
    fun opcaoDeMundoSamcheonDisponivel() {
        val option = WorldOptions.list().firstOrNull { it.id == SamcheonQuests.WORLD_ID }
        assertTrue(option != null && option.available)
        assertTrue(option!!.summary.contains("2970"))
    }
}
