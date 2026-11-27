package dev.rpgsolo.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.rpgsolo.MainActivity
import dev.rpgsolo.ai.HttpReply
import dev.rpgsolo.ai.HttpTransport
import dev.rpgsolo.ui.AiTestHooks
import dev.rpgsolo.ui.confirmExternalNarratorNotice
import dev.rpgsolo.ui.openTab
import dev.rpgsolo.ui.waitForAppReady
import dev.rpgsolo.ui.waitForText
import org.junit.AfterClass
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CopyOnWriteArrayList

/** Transporte falso que só registra as chamadas; permite provar que nada sai do aparelho sem o jogador pedir. */
private class RecordingTransport : HttpTransport {
    val bodies = CopyOnWriteArrayList<String>()

    override fun post(
        url: String,
        headers: Map<String, String>,
        body: String,
    ): HttpReply {
        bodies += body
        return HttpReply(200, """{"choices":[{"message":{"content":"OK"}}],"usage":{"prompt_tokens":3,"completion_tokens":1}}""")
    }
}

/**
 * 6.3.1 (Fase 6): o narrador externo é opcional e desligado por padrão (6.1.1), só liga depois do aviso de rede e cota
 * confirmado, e o limite diário de requisições (6.1.2) aparece e pode ser trocado. Nenhuma chamada de rede acontece
 * enquanto o jogador só configura, cancela ou volta ao narrador local.
 *
 * Escrito na etapa code-first; ainda não executado (compilação e execução ficam para a validação final).
 */
@RunWith(AndroidJUnit4::class)
class ExternalNarratorConsentE2eTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun voltarAoNarradorLocalSeNecessario() {
        // O estado persiste entre testes no mesmo emulador: parte sempre do narrador local.
        val botoes = composeRule.onAllNodesWithText("Usar narrador local", substring = true)
        if (botoes.fetchSemanticsNodes().isNotEmpty()) {
            runCatching { composeRule.onNodeWithText("Usar narrador local", substring = true).performScrollTo().performClick() }
        }
        composeRule.waitForText("Narrador local ativo.", timeoutMillis = 10_000)
    }

    private fun preencherProvedorPersonalizado() {
        composeRule.onNodeWithText("Personalizado").performScrollTo().performClick()
        composeRule.onNodeWithText("Endpoint (https)").performScrollTo().performTextReplacement("https://fake.local/v1/chat/completions")
        composeRule.onNodeWithText("Modelo").performScrollTo().performTextReplacement("fake-model")
        composeRule.onNodeWithText("Chave de API").performScrollTo().performTextReplacement("chave-falsa")
    }

    @Test
    fun externoComecaDesligadoEavisoDeRedeExigeConfirmacao() {
        transport.bodies.clear()
        composeRule.waitForAppReady()
        composeRule.openTab("Config")
        voltarAoNarradorLocalSeNecessario()

        // Estado padrão: local ativo, externo desligado e explicado.
        composeRule.onNodeWithText("Narrador local ativo.", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Narrador externo (premium, opcional): desligado.", substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        preencherProvedorPersonalizado()

        // Salvar e usar abre o aviso, e Cancelar não liga o externo nem faz chamada.
        composeRule.onNodeWithText("Salvar e usar").performScrollTo().performClick()
        composeRule.waitForText("Ligar o narrador externo?")
        composeRule.onNodeWithText("Ligar o narrador externo?").assertIsDisplayed()
        composeRule.onNodeWithText("pela internet", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Para desligar, toque em", substring = true).assertIsDisplayed()
        composeRule.onAllNodesWithText("Cancelar").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Ligar o narrador externo?").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("Narrador local ativo.", substring = true).performScrollTo().assertIsDisplayed()
        assertTrue("cancelar o aviso não pode chamar a rede", transport.bodies.isEmpty())

        // Confirmar liga o externo: a ajuda muda e o provedor aparece ativo.
        composeRule.onNodeWithText("Salvar e usar").performScrollTo().performClick()
        composeRule.confirmExternalNarratorNotice()
        composeRule.onNodeWithText("Provedor ativo", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("O provedor externo é opcional.", substring = true).performScrollTo().assertIsDisplayed()
        assertTrue("ativar o externo não faz chamada sozinha", transport.bodies.isEmpty())

        // Voltar ao local: o botão fica habilitado enquanto o externo está ativo e o aviso volta a valer.
        composeRule.onNodeWithText("Usar narrador local", substring = true).performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForText("Narrador local ativo.")
        composeRule.onNodeWithText("Narrador externo (premium, opcional): desligado.", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Ativar narrador externo…").performScrollTo().performClick()
        composeRule.waitForText("Ligar o narrador externo?")
        composeRule.onAllNodesWithText("Cancelar").onFirst().performClick()
        assertTrue("nenhuma chamada de rede durante todo o fluxo de consentimento", transport.bodies.isEmpty())
    }

    @Test
    fun limiteDiarioApareceEPodeSerTrocado() {
        composeRule.waitForAppReady()
        composeRule.openTab("Config")
        composeRule.onNodeWithText("Limite diário de requisições externas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Hoje:", substring = true).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("50 por dia").performScrollTo().performClick()
        composeRule.waitForText("de 50 usadas", timeoutMillis = 5_000)
        composeRule.onNodeWithText("restam", substring = true).assertIsDisplayed()

        // Devolve o padrão para não afetar os demais testes do mesmo emulador.
        composeRule.onNodeWithText("150 por dia").performScrollTo().performClick()
        composeRule.waitForText("de 150 usadas", timeoutMillis = 5_000)
        composeRule.onNodeWithText("Cada tentativa de rede conta", substring = true).performScrollTo().assertIsDisplayed()
    }

    companion object {
        private val transport = RecordingTransport()

        @BeforeClass
        @JvmStatic
        fun instalarTransporteFalso() {
            AiTestHooks.transport = transport
        }

        @AfterClass
        @JvmStatic
        fun removerTransporteFalso() {
            AiTestHooks.transport = null
        }
    }
}
