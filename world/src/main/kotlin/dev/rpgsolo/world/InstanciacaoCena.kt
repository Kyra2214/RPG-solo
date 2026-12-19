package dev.rpgsolo.world

class LocalCena(val id: String, val nome: String, val descricao: String)

class NpcCena(val id: String, val nome: String, val conceito: String)

class FaccaoCena(val id: String, val nome: String, val resumo: String)

/** PF-08.2.1: recorte imutável do perfil do herói enviado à instanciação do mundo. */
data class PerfilCena(
    val professionIds: Set<String> = emptySet(),
    val roleIds: Set<String> = emptySet(),
) {
    fun cacheKey(): String = professionIds.sorted().joinToString(",") + "|" + roleIds.sorted().joinToString(",")
}

/** O que uma cena numa cidade precisa que exista na campanha: o local, poucos NPCs vivos e as facções presentes. */
class CenaInstanciavel(
    val cidadeId: String,
    val local: LocalCena,
    val npcs: List<NpcCena>,
    val faccoes: List<FaccaoCena>,
    /** Rumores que já chegaram à cidade pelo grafo de Ecos (MI-19). */
    val rumores: List<Rumor> = emptyList(),
    /** IDs do molde usados para limpar presenças antigas quando o snapshot move ou mata um NPC. */
    val npcIdsConhecidosNoMundo: Set<String> = emptySet(),
    /** NPCs vivos que pertencem à cidade segundo o snapshot atual (não apenas os 5 selecionados para a cena). */
    val npcIdsVivosNaCidade: Set<String> = emptySet(),
    /** Perfil que solicitou a cena; a seleção por papel/ofício é aplicada na etapa PF-08.3.1. */
    val perfil: PerfilCena = PerfilCena(),
)

/**
 * Instanciação sob demanda (MI-18): a campanha só ganha uma cidade, NPCs e facções do mundo quando a cena toca neles.
 * Lê o molde e, se houver, o estado do último snapshot do mundo (quem está vivo, onde mora, quem governa hoje).
 * 🔶 ASSUMINDO: "o necessário" = o governante atual da cidade, os NPCs vivos principais e os de papel de nível 2
 * (herói, guardião, benfeitor, general), até [MAX_NPCS], e até [MAX_FACCOES] facções com presença na cidade (as lideradas
 * por NPCs escolhidos primeiro). Facções não são entidades do motor: entram como fatos; a ficha mecânica dos NPCs é
 * vazia (`rulesValidated = false` no `app`).
 */
object InstanciacaoCena {
    const val MAX_NPCS = 5
    const val MAX_FACCOES = 3

    /** 4.1.1: [id] é uma cidade do molde do mundo? (a viagem só instancia ids que o mundo conhece). */
    fun ehCidade(
        w: MundoMolde,
        id: String,
    ): Boolean = w.t["cidade"].orEmpty().any { it["id"] == id }

    @Suppress("UNCHECKED_CAST")
    fun cena(
        w: MundoMolde,
        estado: Map<String, Any?>?,
        cidadeId: String,
        maxNpcs: Int = MAX_NPCS,
        maxFaccoes: Int = MAX_FACCOES,
        perfil: PerfilCena = PerfilCena(),
    ): CenaInstanciavel? {
        val cidade = w.t.getValue("cidade").firstOrNull { it["id"] == cidadeId } ?: return null
        val ent = (estado?.get("ent") as? Map<String, Map<String, Any?>>).orEmpty()
        val npcs = w.t.getValue("npc").associateBy { it.getValue("id") }

        fun cidadeDe(id: String): String? = ent[id]?.get("cidade")?.toString() ?: npcs[id]?.get("cidade")

        fun vivo(id: String): Boolean = ent[id]?.get("vivo")?.let { it == true } ?: (npcs[id]?.get("vivo") == "sim")

        fun papeis(id: String): Set<String> {
            val p = (ent[id]?.get("papeis")?.toString() ?: npcs[id]?.get("papeis") ?: "").split(';').filter { it.isNotBlank() }.toSet()
            val principal = ent[id]?.get("principal")?.let { it == true } ?: (npcs[id]?.get("principal") == "sim")
            return p + (if (principal) setOf("principal") else emptySet())
        }

        fun profissao(id: String): String? =
            (ent[id]?.get("profissao")?.toString() ?: npcs[id]?.get("profissao"))
                ?.trim()
                ?.takeIf { it.isNotEmpty() && it != "—" }

        fun compativelPerfil(id: String): Boolean =
            profissao(id)?.let { it in perfil.professionIds } == true ||
                papeis(id).any { it in perfil.roleIds }

        val aqui =
            (
                npcs.keys +
                    ent.keys.filter {
                        it.startsWith(
                            "npc.",
                        )
                    }
            ).distinct().filter { cidadeDe(it) == cidadeId && vivo(it) }.sorted()
        val governante = ent[cidadeId]?.get("governante")?.toString() ?: cidade["governante"]
        val compativeisComPerfil = aqui.filter(::compativelPerfil)
        val escolhidos =
            (
                listOfNotNull(governante).filter { it in aqui } +
                    compativeisComPerfil +
                    aqui.filter { "principal" in papeis(it) } +
                    aqui.filter { papeis(it).any { p -> p in Niveis.PAPEIS_N1 || p in Niveis.PAPEIS_N2 } }
            ).distinct().take(maxNpcs)

        // sortedWith é estável: em empate mantém a ordem canônica do molde.
        val faccoes =
            w.t.getValue("faccao").filter { cidadeId in it.getValue("presenca_cidades").split(';').map { c -> c.trim() } }
                .sortedWith(
                    compareBy { faccao ->
                        val lider = faccao["lideranca"]
                        when {
                            lider != null && lider in compativeisComPerfil && lider in escolhidos -> 0
                            lider != null && lider in compativeisComPerfil -> 1
                            lider != null && lider in escolhidos -> 2
                            else -> 3
                        }
                    },
                ).take(maxFaccoes)

        val descricao =
            listOf(
                cidade["tipo"].orEmpty(),
                cidade["localizacao"].orEmpty(),
                cidade["governo"]?.let {
                    "Governo: $it"
                }.orEmpty(),
            ).filter { it.isNotBlank() }.joinToString(" ")
        return CenaInstanciavel(
            cidadeId,
            LocalCena(cidadeId, cidade.getValue("nome").split(" — ")[0], descricao.take(2000)),
            escolhidos.map { id ->
                val r = npcs[id]
                val nome = ent[id]?.get("nome")?.toString() ?: r?.get("nome") ?: id
                val papeisTexto = papeis(id).filter { it != "principal" }.sorted().joinToString(", ")
                val conceito =
                    listOfNotNull(
                        profissao(id)?.let { "Ofício: $it" },
                        papeisTexto.takeIf { it.isNotBlank() }?.let { "Papéis: $it" },
                        (ent[id]?.get("cargo")?.toString() ?: r?.get("cargo"))?.takeIf { !it.isNullOrBlank() && it != "—" },
                        r?.get("personalidade")?.takeIf { !it.isNullOrBlank() && it != "—" },
                        r?.get("objetivo")?.takeIf { !it.isNullOrBlank() && it != "—" }?.let { "Objetivo: $it" },
                    ).joinToString(". ")
                NpcCena(id, nome, conceito.take(600))
            },
            faccoes.map { faccao ->
                val liderId = faccao["lideranca"]
                val liderNome = liderId?.let { id -> ent[id]?.get("nome")?.toString() ?: npcs[id]?.get("nome") ?: id }
                val papeisLider = liderId?.let { id -> papeis(id).filter { it != "principal" }.sorted().joinToString(", ") }
                val detalhesLider =
                    listOfNotNull(
                        liderId?.let(::profissao)?.let { "ofício: $it" },
                        papeisLider?.takeIf { it.isNotBlank() }?.let { "papéis: $it" },
                    ).joinToString("; ")
                val liderTexto =
                    liderNome?.let { nome ->
                        "Liderança: $nome" + detalhesLider.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    }
                val descricaoFaccao =
                    listOfNotNull(
                        "${faccao.getValue("nome")}: ${faccao["objetivo"].orEmpty()}",
                        liderTexto,
                    ).joinToString(". ")
                FaccaoCena(faccao.getValue("id"), faccao.getValue("nome"), descricaoFaccao.take(500))
            },
            RumoresEcos.doLugar(w, estado, cidadeId),
            npcs.keys,
            aqui.toSet(),
            perfil,
        )
    }
}
