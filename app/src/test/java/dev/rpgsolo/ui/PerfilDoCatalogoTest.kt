package dev.rpgsolo.ui

import dev.rpgsolo.rules.TraitDef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** PF-01: perfil montado do catálogo real (JVM). Escrito, não executado (sem Gradle no ambiente). */
class PerfilDoCatalogoTest {
    private fun trait(
        id: String,
        type: String,
        name: String,
    ) = TraitDef(id, type, name, 0, emptyList(), "")

    @Test
    fun escolhasVaziasDaoPerfilVazio() {
        assertTrue(PerfilDoCatalogo.resolver(CharacterChoices()).vazio)
    }

    @Test
    fun racaSubracaClasseEOficioViramRotulos() {
        val p =
            PerfilDoCatalogo.resolver(
                CharacterChoices(raceId = "humano", subraceId = "humano-das-cidades", classId = "guerreiro", professionId = "ferreiro"),
            )
        assertEquals(listOf("humano", "humano-das-cidades"), p.origens.map { it.id })
        assertEquals(listOf("guerreiro"), p.papeis.map { it.id })
        assertEquals(listOf("ferreiro"), p.oficios.map { it.id })
        assertEquals("Ferreiro", p.oficios.single().nome)
        // PF-02: o ofício e a classe trazem tags, gancho, cenário e botão da tabela editorial.
        assertTrue("forja" in p.tags && "ferraria" in p.tags)
        assertEquals("ferraria", p.cenarios.first())
        assertTrue(p.ganchos.first().contains("{oficio}"))
        assertTrue(p.ganchos.size == p.cenarios.size && p.cenarios.size == p.botoes.size)
    }

    @Test
    fun efeitosDeclaradosNoCatalogoAcompanhamAsEscolhas() {
        val p = PerfilDoCatalogo.resolver(CharacterChoices(raceId = "anao", professionId = "ferreiro"))
        assertTrue(p.efeitos.any { it.scope == "oficios" })
        assertEquals(
            p.efeitos.size,
            p.efeitos.map {
                it.effectId
            }.filter { it.isNotBlank() }.distinct().size + p.efeitos.count { it.effectId.isBlank() },
        )
    }

    @Test
    fun hibridoTrazAsRacasDeOrigem() {
        val p = PerfilDoCatalogo.resolver(CharacterChoices(hybridId = "humano-elfo"))
        assertEquals(listOf("humano-elfo", "humano", "elfo").sorted(), p.origens.map { it.id }.sorted())
    }

    @Test
    fun mesticoLivreTemAsDuasRacasESemRacaNomeada() {
        val p = PerfilDoCatalogo.resolver(CharacterChoices(mixedRaceIds = listOf("humano", "elfo")))
        assertEquals(listOf("humano", "elfo"), p.origens.map { it.id })
    }

    @Test
    fun variasClassesSeguemAOrdemDada() {
        val p = PerfilDoCatalogo.resolver(CharacterChoices(classId = "guerreiro"), classIds = listOf("arqueiro", "guerreiro"))
        assertEquals(listOf("arqueiro", "guerreiro"), p.papeis.map { it.id })
    }

    @Test
    fun idForaDoCatalogoESumarioNuncaAdivinhado() {
        val p = PerfilDoCatalogo.resolver(CharacterChoices(raceId = "nao-existe", professionId = "tambem-nao"))
        assertTrue(p.origens.isEmpty() && p.oficios.isEmpty())
        assertTrue(p.efeitos.isEmpty())
    }

    @Test
    fun vantagensEDesvantagensVemDosTracosDaFicha() {
        val p =
            PerfilDoCatalogo.resolver(
                CharacterChoices(),
                traitDefs =
                    listOf(
                        trait("martelo-certeiro", "vantagem", "Martelo certeiro"),
                        trait("orgulho-da-obra", "desvantagem", "Orgulho da obra"),
                        trait("p1", "pericia", "Perícia"),
                    ),
            )
        assertEquals(listOf("martelo-certeiro"), p.vantagens.map { it.id })
        assertEquals(listOf("orgulho-da-obra"), p.desvantagens.map { it.id })
    }

    @Test
    fun procedenciaEAfinidadeViramRotulos() {
        val p =
            PerfilDoCatalogo.resolver(
                CharacterChoices(
                    originKind = "native",
                    originKingdomId = "kingdom.aeltharyn",
                    originCity = "Vale",
                    elementalAffinity = "FIRE",
                ),
            )
        assertEquals("kingdom.aeltharyn", p.procedencia.reinoId)
        assertEquals("Vale", p.procedencia.cidade)
        assertEquals("Afinidade: Fogo", p.marcas.single().nome)
    }

    @Test
    fun entradaSemGanchoNaoGeraGanchoMasMantemTags() {
        val p = PerfilDoCatalogo.resolver(CharacterChoices(raceId = "humano"))
        assertTrue("povo-classico" in p.tags)
        assertTrue(p.ganchos.isEmpty() && p.cenarios.isEmpty() && p.botoes.isEmpty())
    }

    @Test
    fun idSemEntradaNaoGeraGancho() {
        val p = PerfilDoCatalogo.resolver(CharacterChoices(professionId = "nao-existe"))
        assertTrue(p.tags.isEmpty() && p.ganchos.isEmpty())
    }

    @Test
    fun classeGeraGanchoComMarcadorDePapel() {
        val p = PerfilDoCatalogo.resolver(CharacterChoices(classId = "guerreiro"))
        assertTrue(p.ganchos.single().contains("{papel}"))
        assertEquals("campo-de-treino", p.cenarios.single())
    }

    @Test
    fun pontoDoOficioTraiNomeEPalavrasDeLugar() {
        val p = PerfilDoCatalogo.resolver(CharacterChoices(professionId = "ferreiro", classId = "guerreiro"))
        val ponto = p.pontos.first()
        assertEquals("Ferreiro", ponto.nome)
        assertTrue("ferraria" in ponto.palavrasDeLugar)
        assertEquals(2, p.pontos.size)
        assertTrue(ponto.texto().contains("Ferreiro"))
    }
}
