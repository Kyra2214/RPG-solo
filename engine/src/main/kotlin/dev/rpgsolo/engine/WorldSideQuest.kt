package dev.rpgsolo.engine

/**
 * Missão de mundo (secundária/principal/extra/gerada) — formato de dados reutilizável
 * pelos mundos vivos (Samcheon hoje; Mythralis quando ganhar catálogo no mesmo formato).
 * Linha de 16 campos separados por '|', '#' = comentário; texto livre não contém '|'.
 * A oferta é decidida pelo motor; a IA só narra a cena-gatilho e pede o registro.
 */

data class WorldSideQuest(
    val id: String,
    val category: String,
    val placeId: String,
    val title: String,
    val condition: String,
    val text: String,
    val objective: String,
    val effects: String,
    val repeatable: String,
    val liveEvent: String,
    val archetype: String,
    val triggerPlace: String,
    val openingLine: String,
    val offerStory: String,
    val hook: String,
)

/** Erro de formato com número da linha (1-based), para a autoria achar o problema no arquivo. */
class StoryFormatException(message: String) : IllegalArgumentException(message)

private fun lineError(
    lineNo: Int,
    detail: String,
): Nothing = throw StoryFormatException("linha $lineNo: $detail")

private fun fieldsOf(
    raw: String,
    lineNo: Int,
    type: String,
    expected: Int,
): List<String> {
    val fields = raw.split('|').map { it.trim() }
    if (fields.size != expected) {
        lineError(lineNo, "'$type' espera $expected campos separados por '|', vieram ${fields.size}: $raw")
    }
    return fields
}

private fun requireId(
    value: String,
    lineNo: Int,
    name: String,
): String {
    if (value.isBlank()) lineError(lineNo, "campo '$name' vazio")
    return value
}

/** Registra [id] em [seen]; duplicado é erro com a linha da segunda ocorrência. */
private fun registerId(
    seen: MutableMap<String, Int>,
    id: String,
    lineNo: Int,
    kind: String,
) {
    val first = seen.put(id, lineNo)
    if (first != null) lineError(lineNo, "id duplicado de $kind: '$id' (primeira vez na linha $first)")
}

/**
 * Parser do catálogo de secundárias do mundo (`mundos/<mundo>/missoes/` + arquivos `.txt`), formato oficial
 * com cena de apresentação (16 campos):
 * `secundaria|id|categoria|local_id|titulo|condicao|texto|objetivo|efeitos|repetivel|evento_vivo|arquetipo|lugar_gatilho|fala_abertura|historia_oferta|gancho`.
 * Arquivo no formato antigo (11 campos, sem apresentação) é ERRO claro, não tolerado: secundária
 * sem cena-gatilho não existe mais. Valida categoria, repetibilidade, gancho e ids duplicados,
 * com número da linha. O `local_id` é id real dos dados do mundo — conferir existência é do
 * auditor de consistência, não daqui.
 */
object WorldSideQuestParser {
    private val categories =
        setOf("dinheiro", "habilidade", "item", "reputacao", "exploracao", "ajuda", "caca", "oficio")
    private val hooks =
        setOf("nenhum", "ponto-habilidade", "prova-pericia", "encontro-aleatorio", "evento-vivo", "principal")

    fun parse(text: String): List<WorldSideQuest> {
        val quests = mutableListOf<WorldSideQuest>()
        val ids = mutableMapOf<String, Int>()
        text.lines().forEachIndexed { index, rawLine ->
            val lineNo = index + 1
            val raw = rawLine.trim()
            if (raw.isEmpty() || raw.startsWith("#")) return@forEachIndexed
            val type = raw.substringBefore('|').trim()
            if (type != "secundaria") {
                lineError(lineNo, "catálogo do mundo só aceita linhas 'secundaria', veio '$type'")
            }
            val f = fieldsOf(raw, lineNo, type, 16)
            val id = requireId(f[1], lineNo, "id da secundaria")
            registerId(ids, id, lineNo, "secundaria do mundo")
            if (f[2] !in categories) {
                lineError(lineNo, "categoria desconhecida: '${f[2]}' (válidas: ${categories.joinToString(", ")})")
            }
            requireId(f[3], lineNo, "local_id da secundaria")
            val repeatable = f[9]
            val cooldownDays = repeatable.removePrefix("cooldown:").toIntOrNull()
            if (repeatable != "nao" && repeatable != "sim" && !(repeatable.startsWith("cooldown:") && (cooldownDays ?: 0) > 0)) {
                lineError(lineNo, "repetivel inválido: '$repeatable' (válidos: nao, sim, cooldown:<dias>)")
            }
            requireId(f[11], lineNo, "arquetipo da secundaria")
            requireId(f[12], lineNo, "lugar_gatilho da secundaria")
            if (f[15] !in hooks) {
                lineError(lineNo, "gancho desconhecido: '${f[15]}' (válidos: ${hooks.joinToString(", ")})")
            }
            quests +=
                WorldSideQuest(
                    id = id,
                    category = f[2],
                    placeId = f[3],
                    title = f[4],
                    condition = f[5],
                    text = f[6],
                    objective = f[7],
                    effects = f[8],
                    repeatable = repeatable,
                    liveEvent = f[10],
                    archetype = f[11],
                    triggerPlace = f[12],
                    openingLine = f[13],
                    offerStory = f[14],
                    hook = f[15],
                )
        }
        return quests
    }
}
