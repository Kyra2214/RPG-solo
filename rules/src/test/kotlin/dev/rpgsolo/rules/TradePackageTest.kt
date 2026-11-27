package dev.rpgsolo.rules

import dev.rpgsolo.engine.CraftKind
import org.junit.Assert.assertEquals
import org.junit.Test

class TradePackageTest {
    @Test
    fun engineConfigExposeApenasItensReceitasEAcoesDeclaradosESuportados() {
        val pkg =
            RulePackage(
                PackageData(
                    manifest = Manifest("trade-test", "teste", "1", "1.0.0", "autoral", "propria", LicenseStatus.VERIFICADA, PackageKind.TESTE),
                    items = listOf(
                        ItemDef("pocao", "Poção", "consumivel", null, "Recupera vida"),
                        ItemDef("bandagem", "Bandagem", "consumivel", null, "Curativo"),
                    ),
                    recipes = listOf(RecipeDef("reparo", "Reparo", CraftKind.REPAIR, emptyMap(), emptyMap())),
                    creation = mapOf(
                        "item_pocao_acao" to "cura",
                        "item_bandagem_acao" to "acao-inexistente",
                        "item_fantasma_acao" to "cura",
                    ),
                ),
            )

        val config = pkg.engineConfig()
        assertEquals(setOf("pocao", "bandagem"), config.tradeItemIds)
        assertEquals(setOf("reparo"), config.tradeRecipeIds)
        assertEquals(mapOf("pocao" to setOf("cura")), config.tradeItemActions)
    }
}
