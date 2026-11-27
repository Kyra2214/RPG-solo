package dev.rpgsolo.llm

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

/**
 * 5.3.1: descrição de um modelo GGUF instalável. [sha256] (64 hex) é o hash oficial do arquivo; null = ainda não
 * conferido (então o download é recusado e a importação grava o hash calculado como "não verificado").
 */
data class ModelSpec(
    val id: String,
    val displayName: String,
    val fileName: String,
    val sha256: String? = null,
    val sizeBytes: Long? = null,
    /** Endereço https de download, se houver. */
    val url: String? = null,
)

/** Modelo já instalado fora do APK (pasta de dados do app). [verified] = o hash bateu com o oficial do [ModelSpec]. */
data class InstalledModel(
    val id: String,
    val file: File,
    val sha256: String,
    val sizeBytes: Long,
    val verified: Boolean,
)

/**
 * 5.3.1: pasta dos modelos e o registro do que está instalado (um `.properties` por modelo). O GGUF fica fora do APK:
 * o app passa uma pasta como `filesDir/modelos`. Só confia no que o registro diz se o arquivo existe com o mesmo tamanho.
 */
class ModelStore(private val dir: File) {
    init {
        dir.mkdirs()
    }

    private fun meta(id: String) = File(dir, "$id.properties")

    fun modelFile(spec: ModelSpec) = File(dir, spec.fileName)

    /** Arquivo temporário do download/importação em curso (permite retomar). */
    fun partFile(spec: ModelSpec) = File(dir, spec.fileName + ".part")

    fun free(): Long = dir.usableSpace

    fun installed(id: String): InstalledModel? {
        val m = meta(id).takeIf { it.isFile } ?: return null
        val p = Properties().apply { m.inputStream().use { load(it) } }
        val file = File(dir, p.getProperty("file") ?: return null)
        val size = p.getProperty("size")?.toLongOrNull() ?: return null
        val sha = p.getProperty("sha256") ?: return null
        if (!file.isFile || file.length() != size) return null
        return InstalledModel(id, file, sha, size, p.getProperty("verified") == "true")
    }

    fun pathOf(id: String): String? = installed(id)?.file?.absolutePath

    /** Promove o `.part` a arquivo final e grava o registro. Troca atômica; o registro só vem depois do arquivo. */
    fun commit(
        spec: ModelSpec,
        sha256: String,
        sizeBytes: Long,
        verified: Boolean,
    ): InstalledModel {
        val target = modelFile(spec)
        Files.move(partFile(spec).toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        val p =
            Properties().apply {
                setProperty("file", spec.fileName)
                setProperty("size", sizeBytes.toString())
                setProperty("sha256", sha256)
                setProperty("verified", verified.toString())
            }
        val tmp = File(dir, "${spec.id}.properties.tmp")
        tmp.outputStream().use { p.store(it, null) }
        Files.move(tmp.toPath(), meta(spec.id).toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        return InstalledModel(spec.id, target, sha256, sizeBytes, verified)
    }

    /** Remove o modelo, o registro e qualquer `.part`. Devolve true se havia algo a remover. */
    fun remove(spec: ModelSpec): Boolean {
        var any = false
        for (f in listOf(modelFile(spec), partFile(spec), meta(spec.id))) if (f.exists() && f.delete()) any = true
        return any
    }
}
