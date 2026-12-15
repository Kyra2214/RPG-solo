package dev.rpgsolo.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Elenco nomeado de cidade: parser, salão de missões, aventureiros, anti-duplicidade. */
class CityCastTest {

    private val fixture = """
        estabelecimento|salao-de-missoes|Salão de Missões|salao-de-missoes|Palco social de cena, não quadro.|novo
        estabelecimento|taverna|Taverna da Ponte|taverna|Balcão e mesa do fundo.|novo
        npc|senhor|Bento Mesa-Larga|senhor das missões|salao-de-missoes|salao-de-missoes|humano|58|sim|senhor-das-missoes|40|conhecido|memória para material e preço|dia no balcão|amizade:cacadora|porta do sistema padrão|upgrade e material|novo
        npc|cacadora|Sabela Três-Cicatrizes|caçadora veterana|salao-de-missoes|salao-de-missoes|humano|44|sim|cacadora|38|respeitada|seca e leal a quem divide recompensa|manhã no salão|rivalidade:rival|parceira de caça|caça em parceria|novo
        npc|rival|Dario Presa-Alta|caçador rival|salao-de-missoes|salao-de-missoes|humano|36|sim|cacador|34|preço alto|orgulhoso e competente|manhã escolhendo contrato|rivalidade:cacadora|disputa o mesmo contrato|rivalidade de caça|novo
        parceria|cacadora|rival|rivalidade|Disputam o mesmo contrato no salão.|resgate muda a relação
    """.trimIndent()

    @Test
    fun parserLeElencoComSalaoEAventureiros() {
        val cast = CityCastParser.parse(fixture)
        assertEquals(2, cast.establishments.size)
        assertEquals(3, cast.npcs.size)
        assertEquals(1, cast.partnerships.size)
        val cacadora = cast.npcs.first { it.id == "cacadora" }
        assertEquals("cacadora", cacadora.clazz)
        assertEquals(38, cacadora.level)
        assertEquals(listOf("rivalidade" to "rival"), cacadora.relations)
        assertTrue(StoryCastAudit.auditCast(cast).isEmpty())
    }

    @Test
    fun cidadeSemSalaoDeMissoesReprova() {
        val cast = CityCastParser.parse(
            "estabelecimento|taverna|Taverna|taverna|Balcão.|novo\n" +
                "npc|dono|Vessa|dona da taverna|taverna|taverna|elfo|90|sim|taverneira|10|conhecida|ouve tudo|dia no balcão|amizade:dono|rumor|fiado|novo",
        )
        val problems = StoryCastAudit.auditCast(cast)
        assertTrue(problems.any { it.contains("salao-de-missoes") })
        assertTrue(problems.any { it.contains("consigo mesmo") })
    }

    @Test
    fun relacaoEParceriaParaForaDoElencoReprovam() {
        val cast = CityCastParser.parse(
            fixture.replace("amizade:cacadora", "amizade:fantasma")
                .replace("parceria|cacadora|rival", "parceria|cacadora|fantasma"),
        )
        val problems = StoryCastAudit.auditCast(cast)
        assertEquals(2, problems.count { it.contains("fantasma") })
    }

    @Test
    fun cenaApresentadaPorGenericoReprova() {
        val cast = CityCastParser.parse(fixture)
        val quest = WorldSideQuest(
            id = "sq-teste", category = "caca", placeId = "city.teste", title = "Caça",
            condition = "nivel>=5;nivel<=10", text = "Texto.", objective = "Caçar.",
            effects = "xp=10", repeatable = "cooldown:7", liveEvent = "",
            archetype = "cacadora-generica", triggerPlace = "salao-de-missoes",
            openingLine = "Você caça?", offerStory = "História e oferta.", hook = "nenhum",
        )
        assertTrue(StoryCastAudit.auditCast(cast, listOf(quest)).isNotEmpty())
        val named = quest.copy(archetype = "cacadora")
        assertTrue(StoryCastAudit.auditCast(cast, listOf(named)).isEmpty())
    }

    @Test
    fun duplicidadeEntreCidadesReprovaNomeEPersonalidade() {
        val elarion = CityCastParser.parse(fixture)
        val outra = CityCastParser.parse(
            fixture.replace("Bento Mesa-Larga", "Bento Mesa-Larga")
                .replace("seca e leal a quem divide recompensa", "outra personalidade qualquer"),
        )
        val problems = StoryCastAudit.auditDuplicates(mapOf("elarion" to elarion, "outra" to outra))
        assertTrue(problems.any { it.contains("nome repetido") })
        assertTrue(problems.any { it.contains("personalidade repetida") })
    }

    @Test
    fun canonicoQueCompareceEmOutraCidadeNaoEDuplicidade() {
        val residente = CityCastParser.parse(fixture.replace("|novo", "|canonico"))
        val visitante = CityCastParser.parse(fixture.replace("|novo", "|canonico-vinculado"))
        val problems = StoryCastAudit.auditDuplicates(
            mapOf("vazante" to residente, "terreiro" to visitante),
        )
        assertTrue(problems.isEmpty())
    }

    @Test
    fun parserReprovaNivelForaDaFaixaEOrigemDesconhecida() {
        try {
            CityCastParser.parse(fixture.replace("|38|respeitada|", "|138|respeitada|"))
            fail("nível 138 devia reprovar")
        } catch (expected: StoryFormatException) {
            assertTrue(expected.message!!.contains("1..99"))
        }
        try {
            CityCastParser.parse(fixture.replaceFirst("|novo", "|inventado"))
            fail("origem inventada devia reprovar")
        } catch (expected: StoryFormatException) {
            assertTrue(expected.message!!.contains("origem desconhecida"))
        }
    }
}
