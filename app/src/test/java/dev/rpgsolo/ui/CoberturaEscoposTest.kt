package dev.rpgsolo.ui

import dev.rpgsolo.rules.ExternalBonus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * PF-06: cobertura mecânica dos escopos de bônus do catálogo e origem visível no cartão de rolagem.
 * Escrito, não executado (a execução fica para a validação final).
 */
class CoberturaEscoposTest {
    private val pkg get() = BundledContent.load().registry.get("sistema-proprio")

    private fun escoposDoCatalogo(): Set<String> =
        (
            CharacterCreationCatalog.races + CharacterCreationCatalog.subraces + CharacterCreationCatalog.hybrids +
                CharacterCreationCatalog.classes + CharacterCreationCatalog.professions
        ).flatMap { it.mechanicalEffects }.map { it.scope }.toSet()

    @Test
    fun todoEscopoDoCatalogoTemConsumidorNoPacote() {
        val p = pkg
        assertNotNull("O pacote próprio deve estar instalado", p)
        val escopos = escoposDoCatalogo()
        assertTrue("O catálogo deve declarar escopos", escopos.isNotEmpty())
        val checks = p!!.data.checks
        val semConsumidor =
            escopos.filter { s ->
                val comoTeste = checks.any { it.id == s || it.stat == s || it.skill == s }
                val comoPericia = p.data.traits.any { it.type == "pericia" && it.id == s }
                val comoAtributo = p.data.stats.any { it.id == s }
                !(comoTeste || comoPericia || comoAtributo)
            }
        assertTrue("Escopos sem consumidor mecânico: ${semConsumidor.joinToString()}", semConsumidor.isEmpty())
    }

    @Test
    fun todoEscopoAplicadoNoMotorMostraAOrigemNoCartao() {
        val p = pkg!!
        val spec = p.data.checks.first { it.comparison != dev.rpgsolo.engine.Comparison.PERCENT }
        escoposDoCatalogo().forEach { escopo ->
            val base = p.check(spec.id, emptyMap(), 7)
            val ajustado =
                p.adjustCheck(
                    base,
                    emptyList(),
                    skill = escopo,
                    additionalBonuses = listOf(ExternalBonus(escopo, 1, "Raça: Anão", "r#0")),
                )
            assertTrue("Sem origem no cartão para $escopo: ${ajustado.label}", ajustado.label.contains("Raça: Anão"))
        }
    }

    @Test
    fun rotuloDeOrigemUsaACategoriaEONomeDaEntrada() {
        val raca = CharacterCreationCatalog.races.first()
        assertEquals("Raça: ${raca.name}", CharacterCreationCatalog.originLabel(raca.id + "/entry"))
        val classe = CharacterCreationCatalog.classes.first()
        assertEquals("Classe: ${classe.name}", CharacterCreationCatalog.originLabel(classe.id + "/entry"))
        val oficio = CharacterCreationCatalog.professions.first()
        assertEquals("Profissão: ${oficio.name}", CharacterCreationCatalog.originLabel(oficio.id + "/entry"))
    }

    @Test
    fun origemDesconhecidaOuTetoDoMesticoNaoSomeNemInventa() {
        assertEquals("inexistente/entry", CharacterCreationCatalog.originLabel("inexistente/entry"))
        assertEquals("Mestiço (teto)", CharacterCreationCatalog.originLabel("mestico/teto"))
    }
}
