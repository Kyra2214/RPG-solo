package dev.rpgsolo.ai

import dev.rpgsolo.engine.CheckSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Submódulo 3.3.1 do roadmap do motor local. (Escrito; execução na validação final.) */
class RuleIntentClassifierTest {
    private fun opt(
        id: String,
        description: String,
    ) = CheckOption(id, description, CheckSpec(label = description, diceCount = 1, diceSides = 100, modifier = 0, difficulty = 0))

    // Espelha testes.txt do sistema-proprio: descrição = nome + " (usa atributo)".
    private val options =
        listOf(
            opt("ataque", "Ataque (usa Destreza)"),
            opt("forca", "Teste de força (usa Poder)"),
            opt("resistir", "Resistir (usa Resistência)"),
            opt("inteligencia", "Teste de inteligência (usa Inteligência)"),
            opt("sorte", "Teste de sorte"),
            opt("esquiva", "Esquiva (usa Agilidade)"),
            opt("destreza", "Teste de destreza (usa Destreza)"),
            opt("pericia", "Teste de perícia (usa Destreza)"),
        )
    private val classifier = RuleIntentClassifier(options)

    private fun testId(text: String): String? = (classifier.classify(text) as? RuleVerdict.Test)?.option?.id

    @Test
    fun `frase exata do LocalActions vira Local`() {
        assertEquals(RuleVerdict.Local(LocalAction.SHEET), classifier.classify("Ver ficha"))
        assertEquals(RuleVerdict.Local(LocalAction.REST), classifier.classify("descansar"))
    }

    @Test
    fun `texto vazio ou sem opcoes nao tem teste`() {
        assertEquals(RuleVerdict.NoCheck, classifier.classify("   "))
        assertEquals(RuleVerdict.NoCheck, RuleIntentClassifier(emptyList()).classify("ataco o goblin"))
    }

    @Test
    fun `verbos de ataque apontam o teste de ataque`() {
        assertEquals("ataque", testId("Ataco o goblin com a espada"))
        assertEquals("ataque", testId("golpeio o bandido"))
        assertEquals("ataque", testId("Disparo uma flecha no guarda"))
    }

    @Test
    fun `esquiva forca e resistencia`() {
        assertEquals("esquiva", testId("Esquivo da flecha"))
        assertEquals("forca", testId("Empurro a pedra pesada"))
        assertEquals("resistir", testId("Aguento o frio da montanha"))
    }

    @Test
    fun `destreza vence pericia pela vantagem do nome`() {
        assertEquals("destreza", testId("Escalo o muro do forte"))
    }

    @Test
    fun `inteligencia e sorte`() {
        assertEquals("inteligencia", testId("Decifro as runas da porta"))
        assertEquals("sorte", testId("Aposto tudo na sorte"))
    }

    @Test
    fun `nome do teste citado no texto decide`() {
        assertEquals("forca", testId("Faço um teste de força para abrir o portão"))
    }

    @Test
    fun `negacao descarta o verbo`() {
        val v = classifier.classify("Não ataco, falo com o guarda")
        assertEquals(RuleVerdict.NoCheck, v)
    }

    @Test
    fun `conversa e movimento sem risco ficam sem teste`() {
        assertEquals(RuleVerdict.NoCheck, classifier.classify("Pergunto ao taverneiro sobre o mapa"))
        assertEquals(RuleVerdict.NoCheck, classifier.classify("\"Boa noite, viajante\""))
        assertEquals(RuleVerdict.NoCheck, classifier.classify("Desejo boa sorte ao guarda e entro na vila"))
    }

    @Test
    fun `texto sem pista e ambiguo com todas as opcoes`() {
        val v = classifier.classify("A lua reflete no lago") as RuleVerdict.Ambiguous
        assertEquals(options, v.candidates)
    }

    @Test
    fun `empate entre forca e destreza e ambiguo`() {
        val v = classifier.classify("Arrombo a fechadura da cela") as RuleVerdict.Ambiguous
        val ids = v.candidates.map { it.id }
        assertTrue("forca" in ids && "destreza" in ids)
    }

    @Test
    fun `verbo de risco sem teste no pacote e ambiguo`() {
        val so = RuleIntentClassifier(listOf(opt("sorte", "Teste de sorte")))
        assertTrue(so.classify("Intimido o mercador") is RuleVerdict.Ambiguous)
    }

    @Test
    fun `asCheckFor devolve a spec do teste, null sem teste e usa o fallback no ambiguo`() {
        val plain = classifier.asCheckFor()
        assertEquals(options[0].spec, plain("Ataco o orc"))
        assertNull(plain("Pergunto o preço"))
        assertNull(plain("A lua reflete no lago"))
        val viaLlm = classifier.asCheckFor(fallback = { _, c -> Intent.Test(c.first { it.id == "sorte" }) })
        assertEquals(options[4].spec, viaLlm("A lua reflete no lago"))
        val warnings = mutableListOf<String>()
        val unavailable = classifier.asCheckFor(fallback = { _, _ -> Intent.Unavailable("sem rede") }, onUnavailable = { warnings += it })
        assertNull(unavailable("A lua reflete no lago"))
        assertEquals(listOf("sem rede"), warnings)
    }
}
