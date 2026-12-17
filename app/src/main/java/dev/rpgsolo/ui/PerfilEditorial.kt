package dev.rpgsolo.ui

import dev.rpgsolo.ai.PerfilGancho
import org.json.JSONObject

/** Entrada da tabela editorial do perfil (PF-02). `semGancho` = marca explícita de que a entrada não gera gancho. */
data class EntradaEditorial(
    val tags: List<String>,
    val cenario: String = "",
    val gancho: String = "",
    val botao: String = "",
    val semGancho: Boolean = false,
)

/**
 * PF-02: tabela editorial do perfil (`perfil-editorial.json`, gerada por `tools/gerar_perfil_editorial.py`).
 * Resolução por id: exceção do id, depois o subgrupo da taxonomia, depois a categoria; nada é procurado em texto
 * (princípio 2 do plano). Id sem entrada devolve null = sem gancho. O conteúdo é `proposto` até a revisão do autor.
 */
object PerfilEditorial {
    private const val RECURSO = "packages/sistema-proprio/perfil-editorial.json"
    private val MARCADORES = Regex("\\{([a-z]+)\\}")

    private val raiz: JSONObject? by lazy { carregar() }

    private fun carregar(): JSONObject? =
        runCatching {
            PerfilEditorial::class.java.classLoader?.getResourceAsStream(RECURSO)
                ?.bufferedReader(Charsets.UTF_8)?.use { JSONObject(it.readText()) }
        }.getOrNull()

    /** Mesma regra do gerador: sem acento, minúsculas, separadores viram hífen ("Caçador de monstros" -> "cacador-de-monstros"). */
    fun slug(texto: String): String =
        java.text.Normalizer.normalize(texto.lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "").replace(Regex("[^a-z0-9]+"), "-").trim('-')

    val carregada: Boolean get() = raiz != null

    private fun ler(o: JSONObject?): EntradaEditorial? {
        o ?: return null
        val tags = o.optJSONArray("tags")?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } }.orEmpty()
        return EntradaEditorial(tags, o.optString("cenario"), o.optString("gancho"), o.optString("botao"), o.optBoolean("semGancho", false))
    }

    /** [tipo] é "classes" ou "profissoes" (chave do catálogo e da taxonomia). */
    fun entrada(
        tipo: String,
        id: String,
    ): EntradaEditorial? {
        val secao = raiz?.optJSONObject(tipo) ?: return null
        secao.optJSONObject("excecoes")?.optJSONObject(id)?.let { return ler(it) }
        val grupo = CriacaoTaxonomia.grupo(tipo, id) ?: return null
        return ler(secao.optJSONObject("subgrupos")?.optJSONObject(grupo.subgrupo))
            ?: ler(secao.optJSONObject("categorias")?.optJSONObject(grupo.categoria))
    }

    /** Tags da raça pelo subgrupo da taxonomia (raça não gera gancho nesta fase). */
    fun tagsDaRaca(id: String): List<String> {
        val grupo = CriacaoTaxonomia.grupo("racas", id) ?: return emptyList()
        return ler(raiz?.optJSONObject("racas")?.optJSONObject("subgrupos")?.optJSONObject(grupo.subgrupo))?.tags.orEmpty()
    }

    /** Palavras (sem acento, palavra inteira) que identificam o cenário pelo nome de um lugar existente. */
    fun palavrasDeLugar(cenario: String): List<String> =
        raiz?.optJSONObject("lugaresPorCenario")?.optJSONArray(cenario)?.let {
                a ->
            (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }
        }.orEmpty()

    /** Ids de vantagem/desvantagem ligados ao grupo (classe ou profissão), derivados das seções de `tracos.txt`. */
    fun tracosDoGrupo(id: String): List<String> =
        raiz?.optJSONObject("vantagensPorGrupo")?.optJSONArray(id)?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty()

    /** Ids de grupo com vantagens ligadas e nomes de seção que não são entrada do catálogo (nunca adivinhados). */
    fun gruposComTracos(): Set<String> = raiz?.optJSONObject("vantagensPorGrupo")?.keys()?.asSequence()?.toSet().orEmpty()

    fun gruposSemEntrada(): List<String> =
        raiz?.optJSONArray("gruposSemEntrada")?.let { a ->
            (0 until a.length()).map {
                a.optString(it)
            }
        }.orEmpty()

    /**
     * Validador de cobertura (estilo `:world:validarAutoria`): vazio = tabela coerente com a taxonomia e o catálogo.
     * Confere subgrupos e categorias, gancho/cenário/botão (ou `semGancho` explícito), marcadores válidos, exceções
     * com id do catálogo e grupos de vantagens com id do catálogo. Os ids de traço contra o pacote ficam no teste.
     */
    fun problemas(): List<String> {
        val r = raiz ?: return listOf("perfil-editorial.json não encontrado ou ilegível")
        val out = mutableListOf<String>()
        if (r.optString("status").isBlank()) out += "status ausente"
        val taxo =
            runCatching {
                CriacaoTaxonomia::class.java.classLoader?.getResourceAsStream(
                    "packages/sistema-proprio/taxonomia-criacao.json",
                )?.bufferedReader(Charsets.UTF_8)?.use {
                    JSONObject(it.readText())
                }
            }.getOrNull()
                ?: return out + "taxonomia-criacao.json não encontrada"

        fun conferir(
            rotulo: String,
            e: EntradaEditorial?,
            marcador: String?,
        ) {
            if (e == null) {
                out += "$rotulo: sem entrada"
                return
            }
            if (e.tags.isEmpty()) out += "$rotulo: sem tags"
            if (e.semGancho) return
            if (e.cenario.isBlank() || e.gancho.isBlank() || e.botao.isBlank()) {
                out += "$rotulo: faltam cenário, gancho ou botão (ou marque semGancho)"
                return
            }
            val usados = (MARCADORES.findAll(e.gancho) + MARCADORES.findAll(e.botao)).map { it.groupValues[1] }.toSet()
            if (marcador != null && (usados - marcador).isNotEmpty()) out += "$rotulo: marcador desconhecido ${usados - marcador}"
            if (marcador == null && usados.isNotEmpty()) out += "$rotulo: marcador não permitido $usados"
        }
        for ((tipo, marcador) in listOf("profissoes" to "oficio", "classes" to "papel")) {
            val itens = taxo.optJSONObject(tipo) ?: continue
            val secao = r.optJSONObject(tipo)
            val subs = itens.keys().asSequence().map { itens.getJSONObject(it).optString("subgrupo") }.toSet()
            val cats = itens.keys().asSequence().map { itens.getJSONObject(it).optString("categoria") }.toSet()
            subs.forEach { conferir("$tipo/subgrupo/$it", ler(secao?.optJSONObject("subgrupos")?.optJSONObject(it)), marcador) }
            cats.forEach { conferir("$tipo/categoria/$it", ler(secao?.optJSONObject("categorias")?.optJSONObject(it)), marcador) }
            secao?.optJSONObject("excecoes")?.keys()?.forEach { id ->
                if (!itens.has(id)) out += "$tipo/excecao/$id: id fora do catálogo"
                conferir("$tipo/excecao/$id", ler(secao?.optJSONObject("excecoes")?.optJSONObject(id)), marcador)
            }
            itens.keys().forEach { id -> if (entrada(tipo, id) == null) out += "$tipo/$id: sem entrada resolvida" }
        }
        val racas = taxo.optJSONObject("racas")
        racas?.keys()?.asSequence()?.map { racas.getJSONObject(it).optString("subgrupo") }?.toSet().orEmpty().forEach {
            val e = ler(r.optJSONObject("racas")?.optJSONObject("subgrupos")?.optJSONObject(it))
            if (e == null) {
                out += "racas/subgrupo/$it: sem entrada"
            } else if (e.tags.isEmpty()) {
                out += "racas/subgrupo/$it: sem tags"
            }
        }
        val usados = mutableSetOf<String>()
        for (tipo in listOf("profissoes", "classes")) {
            val secao = r.optJSONObject(tipo) ?: continue
            for (grupo in listOf("subgrupos", "categorias", "excecoes")) {
                val g = secao.optJSONObject(grupo) ?: continue
                g.keys().forEach { k ->
                    val e = ler(g.optJSONObject(k)) ?: return@forEach
                    if (!e.semGancho && e.cenario.isNotBlank()) {
                        usados += e.cenario
                        if (e.botao.split(
                                Regex("\\s+"),
                            ).size > PerfilGancho.MAX_PALAVRAS_BOTAO
                        ) {
                            out += "$tipo/$grupo/$k: botão com mais de ${PerfilGancho.MAX_PALAVRAS_BOTAO} palavras"
                        }
                    }
                }
            }
        }
        usados.filter { palavrasDeLugar(it).isEmpty() }.forEach { out += "lugaresPorCenario/$it: sem palavras de lugar" }
        val validos =
            (
                taxo.optJSONObject(
                    "classes",
                )?.keys()?.asSequence()?.toSet().orEmpty()
            ) + (taxo.optJSONObject("profissoes")?.keys()?.asSequence()?.toSet().orEmpty())
        gruposComTracos().filter { it !in validos }.forEach { out += "vantagensPorGrupo/$it: id fora do catálogo" }
        return out
    }
}
