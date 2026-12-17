package dev.rpgsolo.llm

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Resultado de instalar um modelo (5.3.1). */
sealed interface InstallResult {
    data class Installed(val model: InstalledModel) : InstallResult

    data class Failed(val kind: Kind, val reason: String) : InstallResult

    enum class Kind { NOT_GGUF, HASH_MISMATCH, HASH_PENDING, INSECURE_URL, NO_URL, NO_SPACE, CANCELLED, IO }
}

/** Fonte de bytes por rede, separada para os testes (sem internet). [resumed] = o servidor atendeu a partir de `offset`. */
fun interface ByteSource {
    class Stream(val input: InputStream, val resumed: Boolean)

    fun open(
        url: String,
        offset: Long,
    ): Stream
}

/** [ByteSource] real: HTTPS com `Range` para retomar. */
object HttpByteSource : ByteSource {
    override fun open(
        url: String,
        offset: Long,
    ): ByteSource.Stream {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        if (offset > 0) c.setRequestProperty("Range", "bytes=$offset-")
        val code = c.responseCode
        if (code != 200 && code != 206) {
            c.disconnect()
            throw IOException("HTTP $code")
        }
        return ByteSource.Stream(c.inputStream, resumed = code == 206)
    }
}

/**
 * 5.3.1: instala o GGUF fora do APK, por importação de arquivo ou por download retomável, sempre com SHA-256.
 * Passos: gravar em `.part` calculando o hash, conferir o cabeçalho `GGUF`, conferir o hash oficial (se o [ModelSpec] o
 * tem) e só então promover o arquivo e gravar o registro. Falha ou cancelamento nunca deixam modelo parcial como instalado.
 */
class ModelInstaller(
    private val store: ModelStore,
    private val source: ByteSource = HttpByteSource,
) {
    /** Importa de um fluxo (seletor de arquivos do Android). Sem hash oficial no [spec], grava o calculado como não verificado. */
    fun import(
        spec: ModelSpec,
        input: InputStream,
        cancelled: () -> Boolean = { false },
        onProgress: (Long) -> Unit = {},
    ): InstallResult {
        val part = store.partFile(spec)
        part.delete()
        return try {
            part.outputStream().use { out -> copy(input, out, cancelled, onProgress) }
                ?: run {
                    part.delete()
                    return cancel()
                }
            finish(spec, part)
        } catch (e: IOException) {
            part.delete()
            InstallResult.Failed(InstallResult.Kind.IO, e.message ?: "erro de leitura/gravação")
        }
    }

    /** Baixa de `spec.url` (https), retomando o `.part` se existir. Exige o hash oficial no [spec]. */
    fun download(
        spec: ModelSpec,
        cancelled: () -> Boolean = { false },
        onProgress: (Long) -> Unit = {},
    ): InstallResult {
        val url = spec.url ?: return InstallResult.Failed(InstallResult.Kind.NO_URL, "modelo sem endereço de download")
        if (!url.startsWith("https://")) return InstallResult.Failed(InstallResult.Kind.INSECURE_URL, "o download exige https://")
        if (spec.sha256 == null) {
            return InstallResult.Failed(
                InstallResult.Kind.HASH_PENDING,
                "hash oficial deste modelo ainda não foi registrado; importe o arquivo",
            )
        }
        val part = store.partFile(spec)
        val have = if (part.isFile) part.length() else 0L
        val missing = (spec.sizeBytes ?: 0L) - have
        if (spec.sizeBytes != null && missing > store.free()) {
            return InstallResult.Failed(InstallResult.Kind.NO_SPACE, "espaço insuficiente para o modelo")
        }
        return try {
            val s = source.open(url, have)
            s.input.use { input ->
                val append = s.resumed && have > 0
                if (!append) part.delete()
                java.io.FileOutputStream(part, append).use { out ->
                    copy(input, out, cancelled, onProgress, startAt = if (append) have else 0L) ?: return cancel()
                }
            }
            finish(spec, part)
        } catch (e: IOException) {
            // O .part fica para retomar depois.
            InstallResult.Failed(InstallResult.Kind.IO, e.message ?: "falha de rede")
        }
    }

    private fun cancel() = InstallResult.Failed(InstallResult.Kind.CANCELLED, "instalação cancelada")

    /** Copia em blocos; devolve null se cancelado (o chamador mantém ou apaga o `.part`). */
    private fun copy(
        input: InputStream,
        out: java.io.OutputStream,
        cancelled: () -> Boolean,
        onProgress: (Long) -> Unit,
        startAt: Long = 0L,
    ): Long? {
        val buf = ByteArray(BUFFER)
        var total = startAt
        while (true) {
            if (cancelled()) return null
            val n = input.read(buf)
            if (n < 0) return total
            out.write(buf, 0, n)
            total += n
            onProgress(total)
        }
    }

    private fun finish(
        spec: ModelSpec,
        part: File,
    ): InstallResult {
        if (!hasGgufMagic(part)) {
            part.delete()
            return InstallResult.Failed(InstallResult.Kind.NOT_GGUF, "o arquivo não é um GGUF")
        }
        val sha = sha256Of(part)
        val expected = spec.sha256?.lowercase()
        if (expected != null && sha != expected) {
            part.delete()
            return InstallResult.Failed(InstallResult.Kind.HASH_MISMATCH, "SHA-256 não confere com o oficial")
        }
        return InstallResult.Installed(store.commit(spec, sha, part.length(), verified = expected != null))
    }

    companion object {
        private const val BUFFER = 1 shl 16

        fun hasGgufMagic(file: File): Boolean {
            if (!file.isFile || file.length() < 4) return false
            val head = ByteArray(4)
            RandomAccessFile(file, "r").use { it.readFully(head) }
            return String(head, Charsets.US_ASCII) == "GGUF"
        }

        fun sha256Of(file: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { i ->
                val buf = ByteArray(BUFFER)
                while (true) {
                    val n = i.read(buf)
                    if (n < 0) break
                    md.update(buf, 0, n)
                }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
