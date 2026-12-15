package dev.rpgsolo.engine

/**
 * Banco de histórias (campanha-modelo 1→30) — tipos e parser do formato de dados.
 *
 * Contrato: `docs/FORMATO_BANCO_HISTORIAS.md`. Uma história = um arquivo de texto
 * (`rules/src/main/resources/historias/<id>.txt`), linhas `tipo|campo|…`, `#` = comentário.
 * Texto livre não contém `|` nem quebra de linha.
 *
 * Zero API por construção: este arquivo (e [StoryEngine]) não conhece provedor, rede nem UI;
 * é dado + regra determinística. A história sorteada é segredo do motor — a UI nunca mostra
 * id/título antes do fim.
 *
 * Correção de desenho (Alexandre, 2026-12-15): missão secundária pertence ao MUNDO
 * (Mythralis), não à campanha. A campanha autora só a missão principal e carrega gatilhos
 * que referenciam as secundárias do mundo (condição `secundaria:<id>`). Por isso a linha
 * `secundaria|` dentro de uma história está DEPRECADA: o parser ainda a aceita (compatibilidade
 * e fixtures), mas o caminho principal é o catálogo do mundo ([WorldSideQuest],
 * `mundos/mythralis/secundarias.txt`) servido por [StoryEngine.sideQuestBoard].
 */

data class Story(
    val id: String,
    val title: String,
    val filter: String,
    val levelMin: Int,
    val levelMax: Int,
    val summary: String,
    val slots: Map<String, List<String>>,
    val newNpcs: List<StoryNpc>,
    val newPlaces: List<StoryPlace>,
    val acts: List<StoryAct>,
    val chapters: List<StoryChapter>,
    val scenes: List<StoryScene>,
    val variants: List<StoryVariant>,
    val choices: List<StoryChoice>,
    /** Deprecado para histórias novas (secundária é do mundo); mantido por compatibilidade. */
    val sideQuests: List<StorySideQuest>,
    val endings: List<StoryEnding>,
)

data class StoryNpc(val id: String, val name: String, val role: String, val placeId: String)

data class StoryPlace(
    val id: String,
    val name: String,
    val kingdomId: String,
    val kind: String,
    val description: String,
)

data class StoryAct(
    val id: String,
    val number: Int,
    val title: String,
    val levelMin: Int,
    val levelMax: Int,
    val summary: String,
)

data class StoryChapter(
    val id: String,
    val actId: String,
    val number: Int,
    val title: String,
    val targetLevel: Int,
    val placeId: String,
    val objective: String,
)

data class StoryScene(
    val id: String,
    val chapterId: String,
    val order: Int,
    val kind: String,
    val placeId: String,
    val title: String,
    val text: String,
)

/** Texto complementar exibido quando [condition] vale (ver [StoryEngine.sceneText]). */
data class StoryVariant(val sceneId: String, val condition: String, val text: String)

data class StoryChoice(
    val id: String,
    val sceneId: String,
    val text: String,
    val nextSceneId: String,
    val condition: String,
    val effects: String,
)

/** Deprecado: secundária embutida na história. Novas secundárias vão ao banco do mundo. */
data class StorySideQuest(
    val id: String,
    val chapterId: String,
    val title: String,
    val condition: String,
    val text: String,
    val objective: String,
    val effects: String,
)

data class StoryEnding(
    val id: String,
    val sceneId: String,
    val title: String,
    val condition: String,
    val text: String,
)

/**
 * Secundária do banco do mundo (Mythralis). NÃO aparece em quadro/lista: nasce numa cena-gatilho
 * dentro do mundo ([StoryEngine.triggerScene]) — entrou no lugar, alguém chama o personagem.
 * [placeId] = cidade/lugar onde pode disparar; [condition] = pré-requisito (mesma DSL das
 * histórias); [liveEvent]: vazio = sempre que o pré-requisito vale, `<id>` exige o evento vivo
 * ativo, `!<id>` = o evento fecha a missão. [repeatable]: `nao`, `sim` (retorno decrescente,
 * ver [StoryEngine.completeWorldSideQuest]) ou `cooldown:<dias>`.
 * Apresentação da cena: [archetype] quem apresenta (velho-barbado-taverna, ferreiro, viuva…),
 * [triggerPlace] onde dispara (taverna, portao, estrada, mato…), [openingLine] o chamado curto,
 * [offerStory] o que conta ao investigar + oferta clara, [hook] o gancho de progressão
 * (`nenhum`, `ponto-habilidade`, `prova-pericia`, `encontro-aleatorio`, `evento-vivo`,
 * `principal`). Nome/aparência do apresentador vêm de `{npc_nome}`/`{npc_aparencia}`,
 * sorteados por semente em [StoryEngine.presentSideQuest] — nunca o mesmo velho em toda cidade.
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

private fun lineError(lineNo: Int, detail: String): Nothing =
    throw StoryFormatException("linha $lineNo: $detail")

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

private fun intField(
    value: String,
    lineNo: Int,
    name: String,
): Int = value.toIntOrNull() ?: lineError(lineNo, "campo '$name' deveria ser inteiro, veio '$value'")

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
 * Parser do arquivo de uma história. Valida, com número da linha: número de campos, inteiros,
 * ids duplicados (por tipo e chaves de slot) e referências básicas internas
 * (capítulo→ato, cena→capítulo, variante/escolha/final→cena, escolha→próxima cena,
 * secundária legada→capítulo). Referências a lugares/NPCs/facções reais do mundo NÃO são
 * validadas aqui — isso é do auditor de consistência (`StoryMonitors.kt`), que conhece os dados.
 * Condição/efeito malformados só explodem na avaliação ([StoryEngine]), também de forma ruidosa.
 */
object StoryParser {
    private val sceneKinds = setOf("narrativa", "dialogo", "exploracao", "combate", "descanso", "viagem", "mapa")

    fun parse(text: String): Story {
        var header: List<String>? = null
        var headerLine = 0
        val slots = linkedMapOf<String, List<String>>()
        val slotLines = mutableMapOf<String, Int>()
        val npcs = mutableListOf<StoryNpc>()
        val places = mutableListOf<StoryPlace>()
        val acts = mutableListOf<StoryAct>()
        val chapters = mutableListOf<StoryChapter>()
        val scenes = mutableListOf<StoryScene>()
        val variants = mutableListOf<StoryVariant>()
        val choices = mutableListOf<StoryChoice>()
        val sideQuests = mutableListOf<StorySideQuest>()
        val endings = mutableListOf<StoryEnding>()

        // id -> linha, por tipo, para duplicados e para a checagem de referências no fim.
        val npcIds = mutableMapOf<String, Int>()
        val placeIds = mutableMapOf<String, Int>()
        val actIds = mutableMapOf<String, Int>()
        val chapterIds = mutableMapOf<String, Int>()
        val sceneIds = mutableMapOf<String, Int>()
        val choiceIds = mutableMapOf<String, Int>()
        val sideQuestIds = mutableMapOf<String, Int>()
        val endingIds = mutableMapOf<String, Int>()

        // Referências a conferir depois da leitura (a ordem das linhas no arquivo é livre).
        data class Ref(val lineNo: Int, val what: String, val target: String, val targets: Map<String, Int>)

        val refs = mutableListOf<Ref>()

        text.lines().forEachIndexed { index, rawLine ->
            val lineNo = index + 1
            val raw = rawLine.trim()
            if (raw.isEmpty() || raw.startsWith("#")) return@forEachIndexed
            val type = raw.substringBefore('|').trim()
            when (type) {
                "historia" -> {
                    if (header != null) lineError(lineNo, "segunda linha 'historia' (primeira na linha $headerLine)")
                    header = fieldsOf(raw, lineNo, type, 7)
                    headerLine = lineNo
                }
                "slot" -> {
                    val f = fieldsOf(raw, lineNo, type, 3)
                    val key = requireId(f[1], lineNo, "chave do slot")
                    registerId(slotLines, key, lineNo, "slot")
                    val values = f[2].split(';').map { it.trim() }.filter { it.isNotEmpty() }
                    if (values.isEmpty()) lineError(lineNo, "slot '$key' sem nenhum valor")
                    slots[key] = values
                }
                "npc_novo" -> {
                    val f = fieldsOf(raw, lineNo, type, 5)
                    val id = requireId(f[1], lineNo, "id do npc_novo")
                    registerId(npcIds, id, lineNo, "npc_novo")
                    npcs += StoryNpc(id, f[2], f[3], f[4])
                }
                "local_novo" -> {
                    val f = fieldsOf(raw, lineNo, type, 6)
                    val id = requireId(f[1], lineNo, "id do local_novo")
                    registerId(placeIds, id, lineNo, "local_novo")
                    places += StoryPlace(id, f[2], f[3], f[4], f[5])
                }
                "ato" -> {
                    val f = fieldsOf(raw, lineNo, type, 7)
                    val id = requireId(f[1], lineNo, "id do ato")
                    registerId(actIds, id, lineNo, "ato")
                    acts += StoryAct(
                        id,
                        intField(f[2], lineNo, "numero do ato"),
                        f[3],
                        intField(f[4], lineNo, "nivel_min do ato"),
                        intField(f[5], lineNo, "nivel_max do ato"),
                        f[6],
                    )
                }
                "capitulo" -> {
                    val f = fieldsOf(raw, lineNo, type, 8)
                    val id = requireId(f[1], lineNo, "id do capitulo")
                    registerId(chapterIds, id, lineNo, "capitulo")
                    refs += Ref(lineNo, "capitulo '$id' aponta para ato inexistente", f[2], actIds)
                    chapters += StoryChapter(
                        id,
                        f[2],
                        intField(f[3], lineNo, "numero do capitulo"),
                        f[4],
                        intField(f[5], lineNo, "nivel_alvo do capitulo"),
                        f[6],
                        f[7],
                    )
                }
                "cena" -> {
                    val f = fieldsOf(raw, lineNo, type, 8)
                    val id = requireId(f[1], lineNo, "id da cena")
                    registerId(sceneIds, id, lineNo, "cena")
                    if (f[4] !in sceneKinds) {
                        lineError(lineNo, "tipo de cena desconhecido: '${f[4]}' (válidos: ${sceneKinds.joinToString(", ")})")
                    }
                    refs += Ref(lineNo, "cena '$id' aponta para capitulo inexistente", f[2], chapterIds)
                    scenes += StoryScene(id, f[2], intField(f[3], lineNo, "ordem da cena"), f[4], f[5], f[6], f[7])
                }
                "variante" -> {
                    val f = fieldsOf(raw, lineNo, type, 4)
                    refs += Ref(lineNo, "variante aponta para cena inexistente", f[1], sceneIds)
                    variants += StoryVariant(f[1], f[2], f[3])
                }
                "escolha" -> {
                    val f = fieldsOf(raw, lineNo, type, 7)
                    val id = requireId(f[1], lineNo, "id da escolha")
                    registerId(choiceIds, id, lineNo, "escolha")
                    refs += Ref(lineNo, "escolha '$id' aponta para cena inexistente", f[2], sceneIds)
                    refs += Ref(lineNo, "escolha '$id' leva para cena inexistente", f[4], sceneIds)
                    choices += StoryChoice(id, f[2], f[3], f[4], f[5], f[6])
                }
                "secundaria" -> {
                    // Deprecada em história (secundária é do mundo); aceita por compatibilidade.
                    val f = fieldsOf(raw, lineNo, type, 8)
                    val id = requireId(f[1], lineNo, "id da secundaria")
                    registerId(sideQuestIds, id, lineNo, "secundaria")
                    refs += Ref(lineNo, "secundaria '$id' aponta para capitulo inexistente", f[2], chapterIds)
                    sideQuests += StorySideQuest(id, f[2], f[3], f[4], f[5], f[6], f[7])
                }
                "final" -> {
                    val f = fieldsOf(raw, lineNo, type, 6)
                    val id = requireId(f[1], lineNo, "id do final")
                    registerId(endingIds, id, lineNo, "final")
                    refs += Ref(lineNo, "final '$id' aponta para cena inexistente", f[2], sceneIds)
                    endings += StoryEnding(id, f[2], f[3], f[4], f[5])
                }
                else -> lineError(lineNo, "tipo de linha desconhecido: '$type'")
            }
        }

        val h = header ?: throw StoryFormatException("arquivo sem linha 'historia'")
        val storyId = requireId(h[1], headerLine, "id da historia")
        val levelMin = intField(h[4], headerLine, "nivel_min da historia")
        val levelMax = intField(h[5], headerLine, "nivel_max da historia")
        if (levelMin < 1 || levelMax < levelMin) {
            lineError(headerLine, "faixa de nível inválida na historia: $levelMin..$levelMax")
        }
        if (scenes.isEmpty()) throw StoryFormatException("historia '$storyId' sem nenhuma cena")
        for (ref in refs) {
            if (ref.target !in ref.targets) lineError(ref.lineNo, "${ref.what}: '${ref.target}'")
        }
        return Story(
            id = storyId,
            title = h[2],
            filter = h[3],
            levelMin = levelMin,
            levelMax = levelMax,
            summary = h[6],
            slots = slots,
            newNpcs = npcs,
            newPlaces = places,
            acts = acts,
            chapters = chapters,
            scenes = scenes,
            variants = variants,
            choices = choices,
            sideQuests = sideQuests,
            endings = endings,
        )
    }
}

/**
 * Parser do catálogo de secundárias do mundo (`mundos/mythralis/secundarias.txt`), formato oficial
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
            quests += WorldSideQuest(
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

/**
 * Elenco nomeado de uma cidade (`mundos/mythralis/elenco-<cidade>.txt`) — decisão de
 * Alexandre (2026-12-15): 13 NPCs nomeados é pouco; cidade tem salão de missões, taverna,
 * biblioteca, ferreiro, curandeiro, guardas, crianças, senhoras, senhores e muito mais gente.
 * O SALÃO DE MISSOES é lugar social e de cena-gatilho, nunca quadro/lista para clicar.
 * Outros aventureiros são NPCs do elenco com classe/nível/reputação próprios: parceria,
 * rivalidade, resgate mútuo, grupo temporário, traição ou lealdade conforme a relação.
 */
data class CityEstablishment(
    val id: String,
    val name: String,
    val triggerPlace: String,
    val description: String,
    val origin: String,
)

data class CityNpc(
    val id: String,
    val name: String,
    val role: String,
    val establishmentId: String,
    val triggerPlace: String,
    val people: String,
    val age: String,
    val alive: Boolean,
    val clazz: String,
    val level: Int,
    val reputation: String,
    val personality: String,
    val routine: String,
    /** Relações declaradas: tipo -> id de outro NPC do elenco. */
    val relations: List<Pair<String, String>>,
    val arc: String,
    val hook: String,
    val origin: String,
)

data class CityPartnership(
    val npcA: String,
    val npcB: String,
    val kind: String,
    val description: String,
    val relationCondition: String,
)

data class CityCast(
    val establishments: List<CityEstablishment>,
    val npcs: List<CityNpc>,
    val partnerships: List<CityPartnership>,
)

object CityCastParser {
    private val origins = setOf("canonico", "canonico-vinculado", "novo-existente", "novo")
    private val partnershipKinds = setOf("parceria", "rivalidade", "grupo-temporario")

    fun parse(text: String): CityCast {
        val establishments = mutableListOf<CityEstablishment>()
        val npcs = mutableListOf<CityNpc>()
        val partnerships = mutableListOf<CityPartnership>()
        val establishmentIds = mutableMapOf<String, Int>()
        val npcIds = mutableMapOf<String, Int>()
        text.lines().forEachIndexed { index, rawLine ->
            val lineNo = index + 1
            val raw = rawLine.trim()
            if (raw.isEmpty() || raw.startsWith("#")) return@forEachIndexed
            when (val type = raw.substringBefore('|').trim()) {
                "estabelecimento" -> {
                    val f = fieldsOf(raw, lineNo, type, 6)
                    val id = requireId(f[1], lineNo, "id do estabelecimento")
                    registerId(establishmentIds, id, lineNo, "estabelecimento")
                    if (f[5] !in origins) lineError(lineNo, "origem desconhecida: '${f[5]}'")
                    establishments += CityEstablishment(id, f[2], f[3], f[4], f[5])
                }
                "npc" -> {
                    val f = fieldsOf(raw, lineNo, type, 18)
                    val id = requireId(f[1], lineNo, "id do npc")
                    registerId(npcIds, id, lineNo, "npc do elenco")
                    if (f[8] !in setOf("sim", "nao")) {
                        lineError(lineNo, "vivo inválido: '${f[8]}' (válidos: sim, nao)")
                    }
                    val level = f[10].toIntOrNull()
                        ?: lineError(lineNo, "nivel do npc não é inteiro: '${f[10]}'")
                    if (level !in 1..99) lineError(lineNo, "nivel do npc fora de 1..99: $level")
                    if (f[17] !in origins) lineError(lineNo, "origem desconhecida: '${f[17]}'")
                    val relations = f[14].split(';').map { it.trim() }.filter { it.isNotEmpty() }
                        .map { rel ->
                            val parts = rel.split(':', limit = 2)
                            if (parts.size != 2 || parts.any { it.isBlank() }) {
                                lineError(lineNo, "relacao mal formada: '$rel' (esperado tipo:id)")
                            }
                            parts[0].trim() to parts[1].trim()
                        }
                    npcs += CityNpc(
                        id = id, name = f[2], role = f[3], establishmentId = f[4],
                        triggerPlace = f[5], people = f[6], age = f[7], alive = f[8] == "sim",
                        clazz = f[9], level = level, reputation = f[11], personality = f[12],
                        routine = f[13], relations = relations, arc = f[15], hook = f[16],
                        origin = f[17],
                    )
                }
                "parceria" -> {
                    val f = fieldsOf(raw, lineNo, type, 6)
                    if (f[3] !in partnershipKinds) {
                        lineError(lineNo, "tipo de parceria desconhecido: '${f[3]}' " +
                            "(válidos: ${partnershipKinds.joinToString(", ")})")
                    }
                    partnerships += CityPartnership(f[1], f[2], f[3], f[4], f[5])
                }
                else -> lineError(lineNo, "elenco só aceita estabelecimento/npc/parceria, veio '$type'")
            }
        }
        return CityCast(establishments, npcs, partnerships)
    }
}
