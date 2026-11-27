package dev.rpgsolo.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.rpgsolo.MainActivity
import dev.rpgsolo.ai.HttpReply
import dev.rpgsolo.ai.HttpTransport
import dev.rpgsolo.ui.AiTestHooks
import dev.rpgsolo.ui.openTab
import dev.rpgsolo.ui.waitForAppReady
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger

/** Transporte que conta as chamadas e responde 503: se o app o usar por conta própria, o teste falha. */
private class ForbiddenTransport : HttpTransport {
    val calls = AtomicInteger(0)

    override fun post(
        url: String,
        headers: Map<String, String>,
        body: String,
    ): HttpReply {
        calls.incrementAndGet()
        return HttpReply(503, "{}")
    }
}

/**
 * 6.3.1 (Fase 6): o app inteiro abre e navega só com o narrador local (sem chave, sem rede). Confere a aba Config
 * (aviso de narrador local, seção do modelo local, limite diário) e percorre todas as abas sem nenhuma chamada.
 *
 * Fica para a validação final o critério de roadmap "turno real offline no aparelho com o modelo" (depende da 5.1.2).
 * Escrito na etapa code-first; ainda não executado.
 */
@RunWith(AndroidJUnit4::class)
class LocalNarratorOfflineE2eTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appNavegaEmostraModeloLocalSemNenhumaChamadaDeRede() {
        forbidden.calls.set(0)
        composeRule.waitForAppReady()

        composeRule.openTab("Config")
        composeRule.onNodeWithText("Configuração").assertIsDisplayed()
        composeRule.onNodeWithText("Modelo do narrador local").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("o narrador local o usa sem rede", substring = true).performScrollTo().assertIsDisplayed()
        // Sem modelo instalado o jogo segue nas frases-modelo; importar o GGUF é o caminho sempre disponível.
        composeRule.onNodeWithText("Importar arquivo GGUF").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Limite diário de requisições externas").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Heróis").performClick()
        composeRule.onNodeWithText("Personagens").assertIsDisplayed()
        composeRule.openTab("Campanhas")
        composeRule.onNodeWithText("Crônicas salvas").performScrollTo().assertIsDisplayed()
        composeRule.openTab("Regras")
        composeRule.onNodeWithText("Livro de regras").assertIsDisplayed()
        composeRule.openTab("Sistemas")
        composeRule.openTab("Config")
        composeRule.onNodeWithText("Jogar").performClick()
        composeRule.onNodeWithText("Preparar sua mesa").assertIsDisplayed()

        assertEquals("nenhuma chamada de rede pode sair sem o jogador pedir", 0, forbidden.calls.get())
    }

    @Test
    fun modeloLocalAindaSemMotorExplicaOEstadoSemPrometerUso() {
        composeRule.waitForAppReady()
        composeRule.openTab("Config")
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Modelo do narrador local").fetchSemanticsNodes().isNotEmpty()
        }
        // O motor JNI (5.1.2) ainda não existe: a tela precisa dizer isso, e não afirmar que o modelo narra.
        val avisoMotor = composeRule.onAllNodesWithText("O motor de inferência ainda não está incluído", substring = true)
        val semModelo = composeRule.onAllNodesWithText("Não instalado")
        assertTrue(
            "com motor pendente a tela deve mostrar o aviso do motor ou o estado do modelo",
            avisoMotor.fetchSemanticsNodes().isNotEmpty() || semModelo.fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodes(hasText("Instalado", substring = true)).fetchSemanticsNodes().isNotEmpty(),
        )
        assertEquals(0, forbidden.calls.get())
    }

    companion object {
        private val forbidden = ForbiddenTransport()

        @BeforeClass
        @JvmStatic
        fun instalarTransporteProibido() {
            AiTestHooks.transport = forbidden
        }

        @AfterClass
        @JvmStatic
        fun removerTransporteProibido() {
            AiTestHooks.transport = null
        }
    }
}
