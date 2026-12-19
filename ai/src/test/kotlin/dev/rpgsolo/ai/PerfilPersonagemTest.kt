package dev.rpgsolo.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** PF-01: tipos puros do perfil (sem catálogo). Escritos, não executados (sem Gradle no ambiente). */
class PerfilPersonagemTest {
    private fun item(
        id: String,
        nome: String = id,
    ) = PerfilItem(id, nome)

    @Test
    fun fichaVaziaDaPerfilVazio() {
        val p = PerfilPersonagem.montar()
        assertTrue(p.vazio)
        assertEquals(PerfilPersonagem.VAZIO, p)
        assertTrue(p.ids().isEmpty())
        assertTrue(p.tags.isEmpty() && p.ganchos.isEmpty())
    }

    @Test
    fun semFonteOPerfilEVazio() {
        assertTrue(PerfilFonte.VAZIA.perfil().vazio)
    }

    @Test
    fun montarLimpaIdsEmBrancoERepeticoes() {
        val p =
            PerfilPersonagem.montar(
                papeis = listOf(item("guerreiro", "Guerreiro"), item(" ", "x"), item("guerreiro", "Outro"), item("arqueiro", "")),
            )
        assertEquals(listOf("guerreiro", "arqueiro"), p.papeis.map { it.id })
        assertEquals("Guerreiro", p.papeis[0].nome)
        assertEquals("arqueiro", p.papeis[1].nome)
    }

    @Test
    fun variosPapeisPreservamAOrdemDoDespertar() {
        val p = PerfilPersonagem.montar(papeis = listOf(item("c"), item("a"), item("b")))
        assertEquals(listOf("c", "a", "b"), p.papeis.map { it.id })
    }

    @Test
    fun mesticoMantemAsDuasOrigens() {
        val p = PerfilPersonagem.montar(origens = listOf(item("humano"), item("elfo")))
        assertEquals(2, p.origens.size)
        assertFalse(p.vazio)
    }

    @Test
    fun efeitosComMesmoIdEntramUmaVezEIdsDiferentesAcumulam() {
        val p =
            PerfilPersonagem.montar(
                efeitos =
                    listOf(
                        PerfilEfeito("oficios", 1, "anao/a", "e1"),
                        PerfilEfeito("oficios", 1, "ferreiro/a", "e1"),
                        PerfilEfeito("oficios", 1, "ferreiro/b", "e2"),
                        PerfilEfeito("", 1, "x", "e3"),
                    ),
            )
        assertEquals(listOf("e1", "e2"), p.efeitos.map { it.effectId })
    }

    @Test
    fun efeitoSemIdSoCaiSeForIdentico() {
        val p =
            PerfilPersonagem.montar(
                efeitos = listOf(PerfilEfeito("atletismo", 1, "a"), PerfilEfeito("atletismo", 1, "a"), PerfilEfeito("atletismo", 1, "b")),
            )
        assertEquals(2, p.efeitos.size)
    }

    @Test
    fun procedenciaSoComEspacosContaComoVazia() {
        val p = PerfilPersonagem.montar(procedencia = PerfilProcedencia("  ", " ", ""))
        assertTrue(p.procedencia.vazia)
        assertTrue(p.vazio)
    }

    @Test
    fun idsJuntaTudoSemRepetir() {
        val p =
            PerfilPersonagem.montar(
                origens = listOf(item("a")),
                oficios = listOf(item("b")),
                vantagens = listOf(item("a")),
                marcas = listOf(item("c")),
            )
        assertEquals(listOf("a", "b", "c"), p.ids())
    }

    @Test
    fun camposEditoriaisLimpamBrancosERepeticoes() {
        val ponto = PerfilGancho("ferraria", "Gancho {oficio}", "Botão {oficio}", "Ferreiro", listOf("ferraria"))
        val p = PerfilPersonagem.montar(tags = setOf(" forja ", ""), pontos = listOf(ponto, ponto, PerfilGancho("", "x", "y")))
        assertEquals(setOf("forja"), p.tags)
        assertEquals(listOf(ponto), p.pontos)
        assertEquals(listOf("Gancho {oficio}"), p.ganchos)
        assertEquals(listOf("ferraria"), p.cenarios)
        assertFalse(p.vazio)
    }

    @Test
    fun ganchoCenarioEBotaoNuncaDesalinham() {
        val a = PerfilGancho("oficina", "g1", "b1", "A")
        val b = PerfilGancho("oficina", "g2", "b2", "B")
        val p = PerfilPersonagem.montar(pontos = listOf(a, b))
        assertEquals(listOf("g1", "g2"), p.ganchos)
        assertEquals(listOf("oficina", "oficina"), p.cenarios)
        assertEquals(listOf("b1", "b2"), p.botoes)
    }

    @Test
    fun marcadoresSaoPreenchidosEBotaoLongoEDescartado() {
        val p = PerfilGancho("ferraria", "Em {oficio}, algo.", "Usar {oficio} agora", "Ferreiro")
        assertEquals("Em Ferreiro, algo.", p.texto())
        assertEquals("Usar Ferreiro agora", p.textoBotao())
        val longo = PerfilGancho("x", "g", "Usar o ofício de {oficio} com muito cuidado hoje", "Mestre das Mil e Uma Lâminas")
        assertEquals(null, longo.textoBotao())
    }

    @Test
    fun soUmPontoJaTiraOPerfilDeVazio() {
        assertFalse(PerfilPersonagem.montar(pontos = listOf(PerfilGancho("porto", "g", "b"))).vazio)
    }
}
