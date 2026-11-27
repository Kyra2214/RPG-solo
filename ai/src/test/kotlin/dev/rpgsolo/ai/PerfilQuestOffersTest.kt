package dev.rpgsolo.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PerfilQuestOffersTest {
    private val ferreiro =
        PerfilPersonagem.montar(
            oficios = listOf(PerfilItem("ferreiro", "Ferreiro")),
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

    @Test
    fun ganchoDisponivelApenasNoCenarioCompativel() {
        val hookId = PerfilQuestOffers.id(ferreiro.pontos.single())
        assertTrue(PerfilQuestOffers.matches(ferreiro, "Ferraria do Norte", hookId))
        assertFalse(PerfilQuestOffers.matches(ferreiro, "Taverna do Gato", hookId))
        assertNull(PerfilQuestOffers.context(ferreiro, "Taverna do Gato"))
        val context = PerfilQuestOffers.context(ferreiro, "Ferraria do Norte")
        assertNotNull(context)
        assertTrue(context!!.contains(hookId))
        assertTrue(context.contains("Na ferraria, alguém procura Ferreiro."))
    }

    @Test
    fun identificadorDeterministicoDerivadoDoGancho() {
        val point = ferreiro.pontos.single()
        assertTrue(PerfilQuestOffers.id(point).startsWith("perfil-quest:ferraria|Ferreiro|"))
        assertTrue(PerfilQuestOffers.id(point).length <= PerfilQuestOffers.MAX_HOOK_ID_CHARS)
        assertTrue(PerfilQuestOffers.id(point) == PerfilQuestOffers.id(point.copy()))
    }
}
