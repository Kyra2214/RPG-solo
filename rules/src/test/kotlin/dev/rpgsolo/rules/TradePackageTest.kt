package dev.rpgsolo.rules

import dev.rpgsolo.engine.CraftKind
import dev.rpgsolo.engine.Entity
import dev.rpgsolo.engine.EntityKind
import org.junit.Assert.assertEquals
import org.junit.Test

class TradePackageTest {
    @Test
    fun cotacaoNpcUsaDescontoDeterministicoEPrecoUnitarioIgualAoDaCompraUnitaria() {
        val pkg =
            RulePackage(
                PackageData(
                    manifest =
                        Manifest(
                            "trade-price",
                            "teste",
                            "1",
                            "1.0.0",
                            "autoral",
                            "propria",
                            LicenseStatus.VERIFICADA,
                            PackageKind.TESTE,
                        ),
                    items =
                        listOf(
                            ItemDef("pocao", "Poção", "consumivel", null, "Desc", price = 99),
                            ItemDef("sem-preco", "Amostra", "consumivel", null, "Desc"),
                        ),
                ),
            )
        val buyer =
            Entity(
                "hero",
                "Herói",
                EntityKind.PLAYER,
                skillTreeLevels = mapOf("profissao-comerciante-2" to 1),
            )
        assertEquals(95, pkg.npcOfferPrice("pocao", buyer, 1))
        assertEquals(189, pkg.npcOfferPrice("pocao", buyer, 2))
        assertEquals(null, pkg.npcOfferPrice("sem-preco", buyer, 1))
        assertEquals(null, pkg.npcOfferPrice("pocao", buyer, 0))
        assertEquals(null, pkg.npcOfferPrice("item-inexistente", buyer, 1))
        assertEquals(null, pkg.planPayment(0, 0, 95))
        assertEquals(48, pkg.npcServicePrice(50, buyer))
    }

    @Test
    fun engineConfigExposeApenasItensReceitasEAcoesDeclaradosESuportados() {
        val pkg =
            RulePackage(
                PackageData(
                    manifest =
                        Manifest(
                            "trade-test",
                            "teste",
                            "1",
                            "1.0.0",
                            "autoral",
                            "propria",
                            LicenseStatus.VERIFICADA,
                            PackageKind.TESTE,
                        ),
                    items =
                        listOf(
                            ItemDef("pocao", "Poção", "consumivel", null, "Recupera vida"),
                            ItemDef("bandagem", "Bandagem", "consumivel", null, "Curativo"),
                        ),
                    recipes = listOf(RecipeDef("reparo", "Reparo", CraftKind.REPAIR, emptyMap(), emptyMap())),
                    creation =
                        mapOf(
                            "item_pocao_acao" to "cura",
                            "item_bandagem_acao" to "acao-inexistente",
                            "item_fantasma_acao" to "cura",
                        ),
                ),
            )

        val config = pkg.engineConfig()
        assertEquals(setOf("pocao", "bandagem"), config.tradeItemIds)
        assertEquals(setOf("reparo"), config.tradeRecipeIds)
        assertEquals(setOf("reparo"), config.tradeRepairRecipeIds)
        assertEquals(mapOf("pocao" to setOf("cura")), config.tradeItemActions)
    }
}
