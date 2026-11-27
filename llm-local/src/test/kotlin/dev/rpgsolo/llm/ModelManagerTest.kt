package dev.rpgsolo.llm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/** 5.3.2 (escrito, não executado): estados do cartão, operação única, cancelamento, remoção e religação do narrador. */
class ModelManagerTest {
    @get:Rule val pasta = TemporaryFolder()

    private val conteudo = "GGUF".toByteArray(Charsets.US_ASCII) + ByteArray(120_000) { (it % 241).toByte() }

    private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    private fun spec(
        sha: String? = sha(conteudo),
        url: String? = "https://exemplo.test/m.gguf",
    ) = ModelSpec("m1", "Modelo", "m1.gguf", sha256 = sha, sizeBytes = conteudo.size.toLong(), url = url)

    private class Registro {
        var registros = 0
        var remocoes = 0
        var mudancas = 0
    }

    private fun gerente(
        reg: Registro = Registro(),
        spec: ModelSpec = spec(),
        comMotor: Boolean = true,
        fonte: ByteSource = ByteSource { _, _ -> error("sem rede") },
    ): Pair<ModelManager, Registro> {
        val st = ModelStore(File(pasta.root, "modelos"))
        val m =
            ModelManager(
                store = st,
                installer = ModelInstaller(st, fonte),
                catalog = listOf(spec),
                openEngine = if (comMotor) ({ error("motor de teste") }) else null,
                register = { _, _ ->
                    reg.registros++
                    true
                },
                unregister = { reg.remocoes++ },
                onChange = { reg.mudancas++ },
            )
        return m to reg
    }

    @Test
    fun cartaoInicialAusenteComDownloadQuandoHaUrlEHash() {
        val (m, _) = gerente()
        val c = m.cards().single()
        assertEquals(ModelStatus.ABSENT, c.status)
        assertTrue(c.canDownload)
        assertFalse(c.canResume)
        assertNull(c.installed)
        assertNull(c.error)
    }

    @Test
    fun semHashOuUrlNaoOfereceDownload() {
        val (m, _) = gerente(spec = spec(sha = null))
        assertFalse(m.card(spec(sha = null)).canDownload)
        val (m2, _) = gerente(spec = spec(url = null))
        assertFalse(m2.card(spec(url = null)).canDownload)
    }

    @Test
    fun importarComHashOficialViraVerificadoERegistraNarrador() {
        val (m, reg) = gerente()
        val r = m.importFile(spec(), ByteArrayInputStream(conteudo))
        assertTrue(r is InstallResult.Installed)
        val c = m.card(spec())
        assertEquals(ModelStatus.VERIFIED, c.status)
        assertNotNull(c.installed)
        assertEquals(1, reg.registros)
        assertFalse(m.isBusy())
    }

    @Test
    fun importarSemHashOficialViraNaoVerificado() {
        val s = spec(sha = null)
        val (m, _) = gerente(spec = s)
        m.importFile(s, ByteArrayInputStream(conteudo))
        assertEquals(ModelStatus.UNVERIFIED, m.card(s).status)
        assertEquals(sha(conteudo), m.card(s).installed!!.sha256)
    }

    @Test
    fun semMotorNativoOModeloFicaGuardadoENadaERegistrado() {
        val (m, reg) = gerente(comMotor = false)
        m.importFile(spec(), ByteArrayInputStream(conteudo))
        assertEquals(ModelStatus.VERIFIED, m.card(spec()).status)
        assertFalse(m.card(spec()).engineReady)
        assertEquals(0, reg.registros)
        assertFalse(m.syncRegistration())
    }

    @Test
    fun arquivoQueNaoEGgufGuardaMensagemEmPortuguesENaoInstala() {
        val (m, reg) = gerente()
        val r = m.importFile(spec(), ByteArrayInputStream("não sou um modelo".toByteArray()))
        assertTrue(r is InstallResult.Failed)
        val c = m.card(spec())
        assertEquals(ModelStatus.ABSENT, c.status)
        assertEquals("O arquivo escolhido não é um modelo GGUF.", c.error)
        assertEquals(0, reg.registros)
    }

    @Test
    fun hashDiferenteDoOficialDescartaOArquivo() {
        val ruim = conteudo.copyOf().also { it[10] = (it[10] + 1).toByte() }
        val (m, _) = gerente()
        m.importFile(spec(), ByteArrayInputStream(ruim))
        val c = m.card(spec())
        assertEquals(ModelStatus.ABSENT, c.status)
        assertTrue(c.error!!.contains("SHA-256"))
    }

    @Test
    fun novaOperacaoLimpaOErroAnterior() {
        val (m, _) = gerente()
        m.importFile(spec(), ByteArrayInputStream("x".toByteArray()))
        assertNotNull(m.card(spec()).error)
        m.importFile(spec(), ByteArrayInputStream(conteudo))
        assertNull(m.card(spec()).error)
    }

    @Test
    fun cancelarNoMeioNaoMostraErroEDeixaAusente() {
        val (m, _) = gerente()
        val grande =
            object : InputStream() {
                var lidos = 0

                override fun read(): Int = if (lidos++ < 1_000_000) 0 else -1

                override fun read(
                    b: ByteArray,
                    off: Int,
                    len: Int,
                ): Int {
                    if (lidos > 0) m.cancel()
                    lidos += len
                    return if (lidos > 5_000_000) -1 else len
                }
            }
        val r = m.importFile(spec(), grande) as InstallResult.Failed
        assertEquals(InstallResult.Kind.CANCELLED, r.kind)
        val c = m.card(spec())
        assertEquals(ModelStatus.ABSENT, c.status)
        assertNull(c.error)
        assertFalse(m.isBusy())
    }

    @Test
    fun duranteInstalacaoOCartaoMostraProgressoEOutraOperacaoERecusada() {
        val visto = mutableListOf<ModelStatus>()
        var recusouOutra = false
        val st = ModelStore(File(pasta.root, "modelos"))
        lateinit var m: ModelManager
        m =
            ModelManager(
                store = st,
                catalog = listOf(spec()),
                openEngine = null,
                register = { _, _ -> true },
                unregister = {},
                onChange = {
                    visto += m.card(spec()).status
                    if (m.isBusy() && m.importFile(spec(), ByteArrayInputStream(conteudo)) == null) recusouOutra = true
                },
            )
        m.importFile(spec(), ByteArrayInputStream(conteudo))
        assertTrue(ModelStatus.INSTALLING in visto)
        assertTrue(recusouOutra)
        assertEquals(ModelStatus.VERIFIED, m.card(spec()).status)
    }

    @Test
    fun fracaoDeProgressoUsaOTamanhoOficial() {
        val s = spec()
        assertEquals(0.5f, ModelCardState(s, ModelStatus.INSTALLING, progressBytes = conteudo.size / 2L).progressFraction!!, 0.001f)
        assertNull(ModelCardState(spec().copy(sizeBytes = null), ModelStatus.INSTALLING, progressBytes = 10).progressFraction)
        assertEquals(1f, ModelCardState(s, ModelStatus.INSTALLING, progressBytes = Long.MAX_VALUE / 2).progressFraction!!, 0.001f)
    }

    @Test
    fun removerApagaArquivoRegistroEPartESoltaOMotorAntes() {
        val (m, reg) = gerente()
        m.importFile(spec(), ByteArrayInputStream(conteudo))
        val antes = reg.remocoes
        val arquivo = m.card(spec()).installed!!.file
        assertTrue(arquivo.isFile)
        assertTrue(m.remove(spec()))
        assertFalse(arquivo.exists())
        assertEquals(ModelStatus.ABSENT, m.card(spec()).status)
        assertTrue(reg.remocoes > antes)
    }

    @Test
    fun removerQuandoNaoHaNadaEInofensivo() {
        val (m, _) = gerente()
        assertTrue(m.remove(spec()))
        assertEquals(ModelStatus.ABSENT, m.card(spec()).status)
    }

    @Test
    fun downloadInterrompidoMantemPartEOferecerRetomada() {
        val fonte =
            ByteSource { _, _ ->
                ByteSource.Stream(
                    object : InputStream() {
                        var n = 0

                        override fun read(): Int = if (n++ < 1000) 1 else throw java.io.IOException("queda de rede")
                    },
                    resumed = false,
                )
            }
        val (m, _) = gerente(fonte = fonte)
        val r = m.download(spec()) as InstallResult.Failed
        assertEquals(InstallResult.Kind.IO, r.kind)
        val c = m.card(spec())
        assertEquals(ModelStatus.ABSENT, c.status)
        assertTrue(c.canResume)
        assertTrue(c.error!!.contains("queda de rede"))
    }

    @Test
    fun downloadSemHashOficialEhRecusadoComMensagem() {
        val s = spec(sha = null)
        val (m, _) = gerente(spec = s)
        val r = m.download(s) as InstallResult.Failed
        assertEquals(InstallResult.Kind.HASH_PENDING, r.kind)
        assertTrue(m.card(s).error!!.contains("Importe o arquivo GGUF"))
    }

    @Test
    fun syncRegistrationRegistraSoComModeloEMotor() {
        val (m, reg) = gerente()
        assertFalse(m.syncRegistration())
        m.importFile(spec(), ByteArrayInputStream(conteudo))
        val r0 = reg.registros
        assertTrue(m.syncRegistration())
        assertEquals(r0 + 1, reg.registros)
    }

    @Test
    fun importFromComFluxoNuloViraFalhaEmPortugues() {
        val (m, _) = gerente()
        val r = m.importFrom(spec()) { null } as InstallResult.Failed
        assertEquals(InstallResult.Kind.IO, r.kind)
        assertTrue(m.card(spec()).error!!.contains("não foi possível abrir o arquivo escolhido"))
        assertFalse(m.isBusy())
    }

    @Test
    fun importFromFechaOFluxoEInstala() {
        val (m, _) = gerente()
        var fechado = false
        val fluxo =
            object : java.io.ByteArrayInputStream(conteudo) {
                override fun close() {
                    fechado = true
                    super.close()
                }
            }
        assertTrue(m.importFrom(spec()) { fluxo } is InstallResult.Installed)
        assertTrue(fechado)
        assertEquals(ModelStatus.VERIFIED, m.card(spec()).status)
    }

    @Test
    fun formatoDeTamanhoUsaVirgulaDecimal() {
        assertEquals("512 B", ModelText.size(512))
        assertEquals("1 KB", ModelText.size(1024))
        assertEquals("1,5 MB", ModelText.size(1_572_864))
        assertEquals("250 MB", ModelText.size(250L * 1024 * 1024))
        assertEquals("1,1 GB", ModelText.size(1_181_116_006L))
        assertEquals("abcdef12", ModelText.shortHash("abcdef1234567890"))
    }
}
