package dev.rpgsolo.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** PF-02: cobertura da tabela editorial contra a taxonomia, o catálogo e o pacote. Escrito, não executado. */
class PerfilEditorialTest {
    @Test
    fun tabelaCarregaEPassaNoValidadorDeCobertura() {
        assertTrue(PerfilEditorial.carregada)
        val problemas = PerfilEditorial.problemas()
        assertTrue("Problemas: ${problemas.joinToString()}", problemas.isEmpty())
    }

    @Test
    fun todasAsClassesEProfissoesDoCatalogoResolvemUmaEntrada() {
        CharacterCreationCatalog.professions.forEach {
            assertNotNull(
                "sem entrada: ${it.id}",
                PerfilEditorial.entrada("profissoes", it.id),
            )
        }
        CharacterCreationCatalog.classes.forEach { assertNotNull("sem entrada: ${it.id}", PerfilEditorial.entrada("classes", it.id)) }
    }

    @Test
    fun todaRacaDoCatalogoTemTags() {
        CharacterCreationCatalog.races.forEach { assertTrue("sem tags: ${it.id}", PerfilEditorial.tagsDaRaca(it.id).isNotEmpty()) }
    }

    @Test
    fun excecaoPorIdVenceOSubgrupo() {
        val ferreiro = PerfilEditorial.entrada("profissoes", "ferreiro")!!
        val armeiro = PerfilEditorial.entrada("profissoes", "armeiro")!!
        assertEquals("ferraria", ferreiro.cenario)
        assertTrue(ferreiro.gancho != armeiro.gancho)
        assertEquals("ferraria", armeiro.cenario)
    }

    @Test
    fun idForaDoCatalogoNaoTemEntrada() {
        assertNull(PerfilEditorial.entrada("profissoes", "nao-existe"))
        assertTrue(PerfilEditorial.tagsDaRaca("nao-existe").isEmpty())
    }

    @Test
    fun vantagensDoGrupoExistemNoPacote() {
        val pkg = BundledContent.load().registry.get("sistema-proprio")
        assertNotNull(pkg)
        val grupos = PerfilEditorial.gruposComTracos()
        assertTrue(grupos.contains("ferreiro"))
        grupos.forEach { g ->
            val tracos = PerfilEditorial.tracosDoGrupo(g)
            assertTrue("grupo sem traços: $g", tracos.isNotEmpty())
            tracos.forEach { assertNotNull("traço inexistente $it em $g", pkg!!.trait(it)) }
        }
    }

    @Test
    fun secoesForaDoCatalogoFicamRegistradasENaoAdivinhadas() {
        val sem = PerfilEditorial.gruposSemEntrada()
        assertTrue(sem.isNotEmpty())
        val ids = (CharacterCreationCatalog.classes + CharacterCreationCatalog.professions).map { it.id }.toSet()
        sem.forEach { assertTrue("$it deveria estar ligada", PerfilEditorial.slug(it) !in ids) }
    }

    @Test
    fun todoCenarioUsadoTemPalavrasDeLugar() {
        listOf("ferraria", "oficina", "porto", "templo", "cidade").forEach {
            assertTrue("sem palavras: $it", PerfilEditorial.palavrasDeLugar(it).isNotEmpty())
        }
        assertTrue(PerfilEditorial.palavrasDeLugar("nao-existe").isEmpty())
    }
}
