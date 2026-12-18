package dev.rpgsolo.llm

import java.io.InputStream
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/** Situação de um modelo para a tela de gerenciamento (5.3.2). */
enum class ModelStatus {
    /** Nada instalado. */
    ABSENT,

    /** Instalado e com SHA-256 igual ao oficial. */
    VERIFIED,

    /** Instalado por importação sem hash oficial para comparar: o hash calculado fica registrado. */
    UNVERIFIED,

    /** Importação ou download em curso. */
    INSTALLING,
}

/** O que a tela mostra de um modelo. Sem estado de interface: só dados. */
data class ModelCardState(
    val spec: ModelSpec,
    val status: ModelStatus,
    val installed: InstalledModel? = null,
    /** Bytes já gravados na instalação em curso (importação ou download). */
    val progressBytes: Long = 0L,
    /** Há endereço e hash oficial: o botão de download pode ser oferecido. */
    val canDownload: Boolean = false,
    /** Existe um `.part` de um download interrompido que pode ser retomado. */
    val canResume: Boolean = false,
    /** Última falha, já em português, até a próxima operação. */
    val error: String? = null,
    /** O motor nativo de inferência está disponível nesta versão do app (5.1.2). Sem ele o modelo só fica guardado. */
    val engineReady: Boolean = false,
) {
    /** Fração 0..1 do progresso quando o tamanho oficial é conhecido; null se não dá para calcular. */
    val progressFraction: Float?
        get() {
            val total = spec.sizeBytes?.takeIf { it > 0 } ?: return null
            return (progressBytes.toDouble() / total).coerceIn(0.0, 1.0).toFloat()
        }
}

/** Formatação de tamanhos e mensagens em português, separada para ser testada sem Android. */
object ModelText {
    /** Tamanho legível com vírgula decimal: `1,1 GB`, `250 MB`, `512 B`. */
    fun size(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = listOf("KB", "MB", "GB", "TB")
        var v = bytes.toDouble()
        var i = -1
        while (v >= 1024 && i < units.lastIndex) {
            v /= 1024
            i++
        }
        val txt =
            if (v >= 100 || v % 1.0 == 0.0) {
                String.format(Locale.ROOT, "%.0f", v)
            } else {
                String.format(Locale.ROOT, "%.1f", v).replace('.', ',')
            }
        return "$txt ${units[i]}"
    }

    /** Os 8 primeiros caracteres do hash, suficientes para o jogador conferir sem poluir a tela. */
    fun shortHash(sha: String): String = sha.take(8)

    fun failure(f: InstallResult.Failed): String =
        when (f.kind) {
            InstallResult.Kind.NOT_GGUF -> "O arquivo escolhido não é um modelo GGUF."
            InstallResult.Kind.HASH_MISMATCH -> "O SHA-256 do arquivo não confere com o oficial. O arquivo foi descartado."
            InstallResult.Kind.HASH_PENDING -> "O hash oficial deste modelo ainda não foi registrado no app. Importe o arquivo GGUF."
            InstallResult.Kind.INSECURE_URL -> "O download exige uma conexão https."
            InstallResult.Kind.NO_URL -> "Este modelo ainda não tem endereço de download. Importe o arquivo GGUF."
            InstallResult.Kind.NO_SPACE -> "Espaço insuficiente no aparelho para o modelo."
            InstallResult.Kind.CANCELLED -> "Instalação cancelada."
            InstallResult.Kind.IO -> "Falha de leitura, gravação ou rede: ${f.reason}"
        }
}

/**
 * 5.3.2: regra da tela de gerenciamento do modelo. Uma operação por vez (importar, baixar, remover), cancelável, que
 * nunca lança para a interface: toda falha vira [ModelCardState.error]. Ao instalar ou remover, religa o narrador local
 * por [syncRegistration]. O motor real ([openEngine], JNI da 5.1.2) pode não existir ainda: então o modelo fica guardado e
 * nada é registrado, e o jogo continua no `TemplateNarrator`. Não depende de Android: os fluxos de bytes vêm do chamador.
 *
 * [onChange] é chamado a cada mudança de estado (a UI o usa para recompor). As operações de instalação bloqueiam a
 * thread que as chama: o app as executa em `Dispatchers.IO`.
 */
class ModelManager(
    private val store: ModelStore,
    private val installer: ModelInstaller = ModelInstaller(store),
    private val catalog: List<ModelSpec> = ModelCatalog.ALL,
    private val openEngine: ((String) -> UnloadableEngine)? = null,
    private val register: (
        modelPath: () -> String?,
        open: (String) -> UnloadableEngine,
    ) -> Boolean = { path, open -> LocalLlm.register(path, open) },
    private val unregister: () -> Unit = LocalLlm::unregister,
    private val onChange: () -> Unit = {},
) {
    private val busy = AtomicBoolean(false)
    private val cancel = AtomicBoolean(false)

    @Volatile private var installingId: String? = null

    @Volatile private var progress: Long = 0L

    @Volatile private var errors: Map<String, String> = emptyMap()

    /** Cartões de todos os modelos do catálogo, na ordem do catálogo. */
    fun cards(): List<ModelCardState> = catalog.map { card(it) }

    fun card(spec: ModelSpec): ModelCardState {
        val installed = store.installed(spec.id)
        val installing = installingId == spec.id
        val status =
            when {
                installing -> ModelStatus.INSTALLING
                installed == null -> ModelStatus.ABSENT
                installed.verified -> ModelStatus.VERIFIED
                else -> ModelStatus.UNVERIFIED
            }
        return ModelCardState(
            spec = spec,
            status = status,
            installed = installed,
            progressBytes = if (installing) progress else 0L,
            canDownload = spec.url != null && spec.sha256 != null,
            canResume = !installing && installed == null && store.partFile(spec).let { it.isFile && it.length() > 0 },
            error = errors[spec.id],
            engineReady = openEngine != null,
        )
    }

    /** Há uma instalação em curso. */
    fun isBusy(): Boolean = busy.get()

    /** Pede o cancelamento da instalação em curso; o `.part` de um download é mantido para retomar. */
    fun cancel() {
        cancel.set(true)
    }

    /** Importa o GGUF escolhido pelo jogador (fluxo do seletor de arquivos). Devolve o resultado, ou null se ocupado. */
    fun importFile(
        spec: ModelSpec,
        input: InputStream,
    ): InstallResult? = run(spec) { installer.import(spec, input, cancelled = { cancel.get() }, onProgress = ::tick) }

    /**
     * Como [importFile], mas abre o fluxo só depois de reservar a operação e o fecha ao terminar. [open] devolve null
     * quando o seletor de arquivos não consegue abrir o item escolhido: vira falha em português, sem lançar.
     */
    fun importFrom(
        spec: ModelSpec,
        open: () -> InputStream?,
    ): InstallResult? =
        run(spec) {
            val input = open()
            if (input == null) {
                InstallResult.Failed(InstallResult.Kind.IO, "não foi possível abrir o arquivo escolhido")
            } else {
                input.use { installer.import(spec, it, cancelled = { cancel.get() }, onProgress = ::tick) }
            }
        }

    /** Baixa (ou retoma) o modelo oficial. Devolve o resultado, ou null se ocupado. */
    fun download(spec: ModelSpec): InstallResult? =
        run(spec) { installer.download(spec, cancelled = { cancel.get() }, onProgress = ::tick) }

    /**
     * Remove o modelo, o registro e o `.part`, e libera o motor. Recusa (false) se uma instalação estiver em curso.
     * Remover o que não existe é inofensivo.
     */
    fun remove(spec: ModelSpec): Boolean {
        if (!busy.compareAndSet(false, true)) return false
        try {
            // O motor precisa soltar o arquivo antes de apagá-lo.
            unregister()
            store.remove(spec)
            errors = errors - spec.id
        } finally {
            busy.set(false)
            syncRegistration()
            onChange()
        }
        return true
    }

    /**
     * Religa o narrador local ao estado do disco. Registra só se houver motor nativo e algum modelo instalado; senão
     * desregistra. Devolve true se há provedor local registrado. Chamada ao abrir o app e após cada mudança.
     */
    fun syncRegistration(): Boolean {
        val open = openEngine
        val spec = catalog.firstOrNull { store.installed(it.id) != null }
        if (open == null || spec == null) {
            unregister()
            return false
        }
        return register({ store.pathOf(spec.id) }, open)
    }

    private fun tick(total: Long) {
        progress = total
        onChange()
    }

    private fun run(
        spec: ModelSpec,
        op: () -> InstallResult,
    ): InstallResult? {
        if (!busy.compareAndSet(false, true)) return null
        cancel.set(false)
        installingId = spec.id
        progress = 0L
        errors = errors - spec.id
        onChange()
        val result =
            try {
                // Se já havia um modelo carregado, o motor solta o arquivo antes de ele ser substituído.
                unregister()
                op()
            } catch (e: Exception) {
                InstallResult.Failed(InstallResult.Kind.IO, e.message ?: "erro inesperado")
            }
        installingId = null
        if (result is InstallResult.Failed && result.kind != InstallResult.Kind.CANCELLED) {
            errors = errors + (spec.id to ModelText.failure(result))
        }
        busy.set(false)
        syncRegistration()
        onChange()
        return result
    }
}
