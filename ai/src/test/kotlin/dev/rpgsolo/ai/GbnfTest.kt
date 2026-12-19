package dev.rpgsolo.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Submódulo 5.4.1 (escrito, não executado): leitor e verificador GBNF e a gramática JSON genérica. */
class GbnfTest {
    private fun g(src: String) = Gbnf.parse(src)

    @Test
    fun `literal e sequencia`() {
        val x = g("""root ::= "ab" "cd"""")
        assertTrue(x.matches("abcd"))
        assertFalse(x.matches("abc"))
        assertFalse(x.matches("abcde"))
    }

    @Test
    fun `alternancia e grupo`() {
        val x = g("""root ::= "a" ("b" | "c") "d"""")
        assertTrue(x.matches("abd"))
        assertTrue(x.matches("acd"))
        assertFalse(x.matches("aed"))
    }

    @Test
    fun `sufixos estrela mais e opcional`() {
        val x = g("""root ::= "a"* "b"+ "c"?""")
        assertTrue(x.matches("b"))
        assertTrue(x.matches("aaabbc"))
        assertTrue(x.matches("bb"))
        assertFalse(x.matches("a"))
        assertFalse(x.matches("bcc"))
        assertFalse(x.matches(""))
    }

    @Test
    fun `classes com intervalo negacao e escapes`() {
        val x = g("""root ::= [a-c] [^0-9] [\n\t] [\x41-\x43] [-x]""")
        assertTrue(x.matches("az\nB-"))
        assertTrue(x.matches("cc\tAx"))
        assertFalse(x.matches("d" + "z\nB-"))
        assertFalse(x.matches("a5\nB-"))
        assertFalse(x.matches("az\nDx"))
    }

    @Test
    fun `regra em varias linhas e comentarios`() {
        val x =
            g(
                """
                # comentário
                root ::= a
                    b   # continua na linha de baixo
                a ::= "x"
                b ::= "y"
                """.trimIndent(),
            )
        assertTrue(x.matches("xy"))
        assertEquals(setOf("root", "a", "b"), x.ruleNames)
        assertTrue(x.problems().isEmpty())
    }

    @Test
    fun `repeticao de item que pode ser vazio termina`() {
        val x = g("""root ::= ("a"?)* "b"""")
        assertTrue(x.matches("aab"))
        assertTrue(x.matches("b"))
    }

    @Test
    fun `problemas de forma sao listados`() {
        val sem = g("""a ::= "x"""")
        assertTrue(sem.problems().any { it.contains("root") })
        val indefinida = g("""root ::= foo""")
        assertTrue(indefinida.problems().any { it.contains("foo") })
        val dup = g("root ::= \"a\"\nroot ::= \"b\"")
        assertTrue(dup.problems().any { it.contains("mais de uma vez") })
        assertTrue(g("""root ::= "a"""").problems().isEmpty())
    }

    @Test
    fun `regra desconhecida nao casa`() {
        assertFalse(g("""root ::= "a"""").matches("a", rule = "nada"))
    }

    @Test
    fun `erros de sintaxe lancam com posicao`() {
        listOf(
            "root ::= \"aberto",
            "root ::= [abc",
            "root ::= (\"a\"",
            "root ::= \"a\" @",
            "root \"a\"",
            "root ::= [z-a]",
            "root ::= \"\\q\"",
        )
            .forEach { src ->
                try {
                    Gbnf.parse(src)
                    fail("deveria recusar: $src")
                } catch (e: IllegalArgumentException) {
                    assertTrue(e.message!!.startsWith("GBNF:"))
                }
            }
    }

    @Test
    fun `gramatica JSON generica esta bem formada`() {
        assertTrue(Gbnf.parse(JsonGrammar.ANY_OBJECT).problems().isEmpty())
    }

    @Test
    fun `gramatica JSON generica aceita objetos validos`() {
        val x = Gbnf.parse(JsonGrammar.ANY_OBJECT)
        listOf(
            "{}",
            """{"a":1}""",
            """{"a":1,"b":[true,null,"x",-2.5e3,{"c":[]}]}""",
            """{ "a": "com \"aspas\" e \u00e9 e \n" }""",
            "{\n\"a\":0}",
        ).forEach { assertTrue("deveria aceitar: $it", x.matches(it)) }
    }

    @Test
    fun `gramatica JSON generica recusa o que nao e objeto JSON`() {
        val x = Gbnf.parse(JsonGrammar.ANY_OBJECT)
        listOf(
            "[1]",
            "\"texto\"",
            "{\"a\":}",
            "{\"a\":01}",
            "{\"a\":1,}",
            "{a:1}",
            "{\"a\":1} sobra",
            "```json\n{\"a\":1}\n```",
            "{\"a\":\"quebra\nreal\"}",
            "{\"a\":tru}",
            "",
        ).forEach { assertFalse("deveria recusar: $it", x.matches(it)) }
    }
}
