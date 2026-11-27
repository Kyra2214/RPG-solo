package dev.rpgsolo.llm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** 5.3.1 (escrito, não executado): importação e download com SHA-256, cabeçalho GGUF, retomada e cancelamento. */
class ModelInstallerTest {
    @get:Rule val pasta = TemporaryFolder()

    private val conteudo = "GGUF".toByteArray(Charsets.US_ASCII) + ByteArray(200_000) { (it % 251).toByte() }

    private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    private fun spec(
        sha: String? = sha(conteudo),
        url: String? = "https://exemplo.test/m.gguf",
    ) = ModelSpec("m1", "Modelo", "m1.gguf", sha256 = sha, sizeBytes = conteudo.size.toLong(), url = url)

    private fun store() = ModelStore(File(pasta.root, "modelos"))

    private class Fonte(private val bytes: ByteArray, private val aceitaRange: Boolean = true) : ByteSource {
        var ultimoOffset = -1L

        override fun open(
            url: String,
            offset: Long,
        ): ByteSource.Stream {
            ultimoOffset = offset
            val de = if (aceitaRange) offset.toInt() else 0
            return ByteSource.Stream(ByteArrayInputStream(bytes, de, bytes.size - de), resumed = aceitaRange && offset > 0)
        }
    }

    @Test
    fun importaComHashOficialEMarcaVerificado() {
        val st = store()
        val r = ModelInstaller(st).import(spec(), ByteArrayInputStream(conteudo))
        assertTrue(r is InstallResult.Installed)
        val m = (r as InstallResult.Installed).model
        assertTrue(m.verified)
        assertEquals(conteudo.size.toLong(), m.sizeBytes)
        assertEquals(st.pathOf("m1"), m.file.absolutePath)
        assertFalse(st.partFile(spec()).exists())
    }

    @Test
    fun importaSemHashOficialComoNaoVerificado() {
        val st = store()
        val r = ModelInstaller(st).import(spec(sha = null), ByteArrayInputStream(conteudo)) as InstallResult.Installed
        assertFalse(r.model.verified)
        assertEquals(sha(conteudo), r.model.sha256)
    }

    @Test
    fun recusaHashErradoEArquivoQueNaoEGguf() {
        val st = store()
        val errado = ModelInstaller(st).import(spec(sha = "0".repeat(64)), ByteArrayInputStream(conteudo))
        assertEquals(InstallResult.Kind.HASH_MISMATCH, (errado as InstallResult.Failed).kind)
        assertNull(st.pathOf("m1"))
        val lixo = ModelInstaller(st).import(spec(), ByteArrayInputStream("NAOGGUF".toByteArray()))
        assertEquals(InstallResult.Kind.NOT_GGUF, (lixo as InstallResult.Failed).kind)
        assertNull(st.pathOf("m1"))
    }

    @Test
    fun cancelarNaImportacaoNaoDeixaNada() {
        val st = store()
        val r = ModelInstaller(st).import(spec(), ByteArrayInputStream(conteudo), cancelled = { true })
        assertEquals(InstallResult.Kind.CANCELLED, (r as InstallResult.Failed).kind)
        assertFalse(st.partFile(spec()).exists())
        assertNull(st.pathOf("m1"))
    }

    @Test
    fun downloadExigeHttpsHashEEndereco() {
        val st = store()
        val i = ModelInstaller(st, Fonte(conteudo))
        assertEquals(InstallResult.Kind.INSECURE_URL, (i.download(spec(url = "http://x/m.gguf")) as InstallResult.Failed).kind)
        assertEquals(InstallResult.Kind.HASH_PENDING, (i.download(spec(sha = null)) as InstallResult.Failed).kind)
        assertEquals(InstallResult.Kind.NO_URL, (i.download(spec(url = null)) as InstallResult.Failed).kind)
    }

    @Test
    fun downloadCompletoEmitidoProgressoEConfereHash() {
        val st = store()
        var ultimo = 0L
        val r = ModelInstaller(st, Fonte(conteudo)).download(spec(), onProgress = { ultimo = it })
        assertTrue(r is InstallResult.Installed)
        assertEquals(conteudo.size.toLong(), ultimo)
    }

    @Test
    fun downloadRetomaDoPartEServidorSemRangeRecomeca() {
        val st = store()
        st.partFile(spec()).writeBytes(conteudo.copyOfRange(0, 1000))
        val f = Fonte(conteudo)
        assertTrue(ModelInstaller(st, f).download(spec()) is InstallResult.Installed)
        assertEquals(1000L, f.ultimoOffset)
        val st2 = ModelStore(File(pasta.root, "outra"))
        st2.partFile(spec()).writeBytes(conteudo.copyOfRange(0, 1000))
        assertTrue(ModelInstaller(st2, Fonte(conteudo, aceitaRange = false)).download(spec()) is InstallResult.Installed)
    }

    @Test
    fun falhaDeRedeMantemOPartParaRetomar() {
        val st = store()
        st.partFile(spec()).writeBytes(conteudo.copyOfRange(0, 500))
        val quebrada =
            object : ByteSource {
                override fun open(
                    url: String,
                    offset: Long,
                ): ByteSource.Stream = throw IOException("sem rede")
            }
        val r = ModelInstaller(st, quebrada).download(spec())
        assertEquals(InstallResult.Kind.IO, (r as InstallResult.Failed).kind)
        assertEquals(500L, st.partFile(spec()).length())
    }

    @Test
    fun registroSoValeComArquivoDoMesmoTamanhoERemoverLimpaTudo() {
        val st = store()
        ModelInstaller(st).import(spec(), ByteArrayInputStream(conteudo))
        st.modelFile(spec()).appendBytes(byteArrayOf(1))
        assertNull(st.installed("m1"))
        ModelInstaller(st).import(spec(), ByteArrayInputStream(conteudo))
        assertTrue(st.remove(spec()))
        assertNull(st.pathOf("m1"))
        assertFalse(st.remove(spec()))
    }
}
