package dev.rpgsolo.ui

import dev.rpgsolo.rules.RulePackage
import org.json.JSONObject

/** Efeito tipado declarado no catálogo. Declarar não significa aplicar ao motor. */
data class CharacterCatalogEffect(
    val scope: String,
    val bonus: Int,
    val source: String = "entry",
    /** Caminho estável até a declaração no JSON; não depende do texto de lore. */
    val effectId: String = "",
)

/** Entrada editorial do catálogo de criação; efeitos mecânicos só vêm do motor de regras. */
data class CharacterCatalogEntry(
    val id: String,
    val name: String,
    val summary: String,
    val parentRaceId: String? = null,
    val lore: String = "",
    val benefit: String = "",
    val drawback: String = "",
    val hybridRaceIds: List<String> = emptyList(),
    val benefits: List<String> = emptyList(),
    val drawbacks: List<String> = emptyList(),
    val mechanicalEffects: List<CharacterCatalogEffect> = emptyList(),
)

data class CharacterChoices(
    val raceId: String = "",
    val subraceId: String = "",
    val classId: String = "",
    val professionId: String = "",
    val curseIds: List<String> = emptyList(),
    val hybridId: String = "",
    val elementalAffinity: String = "",
    val cursedClassBranchId: String = "",
    val additionalClassIds: List<String> = emptyList(),
    /** MI-26: idade do herói em anos, informada pelo jogador na criação; 0 = não informada (ficha antiga: adulto). */
    val age: Int = 0,
    /** Sexo do herói escolhido na criação: "masculino" ou "feminino"; vazio = não informado (ficha antiga). */
    val sex: String = "",
    /** Criação por abas: origem narrativa ("native", "foreigner" ou "mixed"); vazio = não informada. Não tem efeito mecânico. */
    val originKind: String = "",
    /** Id do reino da origem (por exemplo `kingdom.aeltharyn`); vazio = não informado. */
    val originKingdomId: String = "",
    /** Cidade de nascimento (nativo e mestiço) ou de residência (forasteiro); vazio = não informada. */
    val originCity: String = "",
    /** Criação por abas: evoluções das habilidades gratuitas feitas com os pontos iniciais (id da habilidade -> evoluções). */
    val initialSkillUpgrades: Map<String, Int> = emptyMap(),
    /** Mestiço livre (CG-4.12): exatamente duas raças distintas; exclui raça, sub-raça e híbrido nomeado. Vazio = não é mestiço livre. */
    val mixedRaceIds: List<String> = emptyList(),
) {
    fun toJson(): String =
        JSONObject()
            .put("raceId", raceId)
            .put("subraceId", subraceId)
            .put("classId", classId)
            .put("professionId", professionId)
            .put("hybridId", hybridId)
            .put("elementalAffinity", elementalAffinity)
            .put("cursedClassBranchId", cursedClassBranchId)
            .put("additionalClassIds", org.json.JSONArray(additionalClassIds))
            .put("curseIds", org.json.JSONArray(curseIds))
            .put("age", age)
            .put("sex", sex)
            .put("originKind", originKind)
            .put("originKingdomId", originKingdomId)
            .put("originCity", originCity)
            .put("initialSkillUpgrades", JSONObject(initialSkillUpgrades.filterValues { it > 0 }))
            .put("mixedRaceIds", org.json.JSONArray(mixedRaceIds))
            .toString()

    companion object {
        fun fromJson(raw: String?): CharacterChoices {
            if (raw.isNullOrBlank()) return CharacterChoices()
            return runCatching {
                val obj = JSONObject(raw)
                val curses = obj.optJSONArray("curseIds")
                CharacterChoices(
                    raceId = obj.optString("raceId"),
                    subraceId = obj.optString("subraceId"),
                    classId = obj.optString("classId"),
                    professionId = obj.optString("professionId"),
                    hybridId = obj.optString("hybridId"),
                    elementalAffinity = obj.optString("elementalAffinity"),
                    cursedClassBranchId = obj.optString("cursedClassBranchId"),
                    additionalClassIds =
                        (0 until (obj.optJSONArray("additionalClassIds")?.length() ?: 0)).mapNotNull {
                            obj.optJSONArray("additionalClassIds")?.optString(it)?.takeIf(String::isNotBlank)
                        },
                    age = obj.optInt("age", 0),
                    sex = obj.optString("sex"),
                    originKind = obj.optString("originKind"),
                    originKingdomId = obj.optString("originKingdomId"),
                    originCity = obj.optString("originCity"),
                    mixedRaceIds =
                        (0 until (obj.optJSONArray("mixedRaceIds")?.length() ?: 0)).mapNotNull {
                            obj.optJSONArray("mixedRaceIds")?.optString(it)?.takeIf(String::isNotBlank)
                        },
                    initialSkillUpgrades =
                        obj.optJSONObject("initialSkillUpgrades")?.let { up ->
                            up.keys().asSequence().associateWith { up.optInt(it, 0) }.filterValues { it > 0 }
                        }.orEmpty(),
                    // Migração: conceitos antigos da Classe de Malditos não são maldições lançadas.
                    curseIds = emptyList(),
                )
            }.getOrDefault(CharacterChoices())
        }
    }
}

/** Lê o catálogo versionado empacotado no módulo rules, sem criar regras mecânicas novas. */
object CharacterCreationCatalog {
    private val catalog: JSONObject? by lazy {
        runCatching {
            CharacterCreationCatalog::class.java.classLoader
                ?.getResourceAsStream("packages/sistema-proprio/personagem-catalogo.json")
                ?.bufferedReader(Charsets.UTF_8)?.use { JSONObject(it.readText()) }
        }.getOrNull()
    }

    private fun parseEffects(
        array: org.json.JSONArray?,
        source: String,
        stablePath: String,
    ): List<CharacterCatalogEffect> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val effect = array.optJSONObject(index) ?: return@mapNotNull null
            val scope = effect.optString("scope").trim()
            val rawBonus = effect.opt("bonus")
            val bonus = if (rawBonus is Number && rawBonus.toDouble().isFinite() && rawBonus.toDouble() % 1.0 == 0.0) rawBonus.toInt() else null
            if (scope.isBlank() || bonus == null) {
                null
            } else {
                CharacterCatalogEffect(
                    scope = scope,
                    bonus = bonus,
                    source = source,
                    effectId = "$stablePath#$index",
                )
            }
        }
    }

    private fun classEntry(classId: String): JSONObject? {
        val array = catalog?.optJSONArray("classes") ?: return null
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }.firstOrNull { it.optString("id") == classId }
    }

    /** N-13: peso de equipamento da classe (`armorWeight` no catálogo), ou null se a classe não declara. */
    fun classArmorWeight(classId: String): dev.rpgsolo.rules.ItemWeight? =
        classEntry(classId)?.optString("armorWeight")?.let { dev.rpgsolo.rules.ItemWeight.fromId(it) }

    /** N-13: tipos de arma da classe (`weaponTypes` no catálogo); vazio se a classe não declara. */
    fun classWeaponTypes(classId: String): List<String> =
        classEntry(classId)?.optJSONArray("weaponTypes")?.let { arr ->
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        }.orEmpty()

    private fun entries(key: String): List<CharacterCatalogEntry> {
        val array = catalog?.optJSONArray(key) ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val id = item.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            CharacterCatalogEntry(
                id = id,
                name = item.optString("name", id),
                summary = item.optString("summary"),
                parentRaceId = item.optString("parentRaceId").takeIf { it.isNotBlank() && it != "null" },
                lore = item.optString("lore"),
                benefit = item.optJSONArray("benefits")?.optJSONObject(0)?.optString("description").orEmpty(),
                drawback = item.optJSONArray("drawbacks")?.optJSONObject(0)?.optString("description").orEmpty(),
                hybridRaceIds =
                    item.optJSONArray("raceIds")?.let {
                            arr ->
                        (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
                    }.orEmpty(),
                benefits =
                    item.optJSONArray("benefits")?.let { arr ->
                        (0 until arr.length()).mapNotNull {
                            arr.optJSONObject(it)?.optString("description")?.takeIf {
                                    text ->
                                text.isNotBlank()
                            }
                        }
                    }.orEmpty(),
                drawbacks =
                    item.optJSONArray("drawbacks")?.let { arr ->
                        (0 until arr.length()).mapNotNull {
                            arr.optJSONObject(it)?.optString("description")?.takeIf {
                                    text ->
                                text.isNotBlank()
                            }
                        }
                    }.orEmpty(),
                mechanicalEffects =
                    parseEffects(
                        item.optJSONArray("mechanicalEffects"),
                        "entrada:" + id,
                        "$key/$id/mechanicalEffects",
                    ).toMutableList().apply {
                        listOf("benefits", "drawbacks").forEach { field ->
                            val details = item.optJSONArray(field)
                            if (details != null) {
                                for (detailIndex in 0 until details.length()) {
                                    val detail = details.optJSONObject(detailIndex) ?: continue
                                    val description = detail.optString("description", field).takeIf { it.isNotBlank() } ?: field
                                    addAll(
                                        parseEffects(
                                            detail.optJSONArray("mechanicalEffects"),
                                            "$field:" + id + ": $description",
                                            "$key/$id/$field/$detailIndex/mechanicalEffects",
                                        ),
                                    )
                                }
                            }
                        }
                    },
            )
        }
    }

    val races: List<CharacterCatalogEntry> get() = entries("races")
    val subraces: List<CharacterCatalogEntry> get() = entries("subraces")
    val hybrids: List<CharacterCatalogEntry> get() = entries("hybrids")
    val classes: List<CharacterCatalogEntry> get() = entries("classes")
    val professions: List<CharacterCatalogEntry> get() = entries("professions")
    val curses: List<CharacterCatalogEntry> get() = entries("curses")
    val cursedClassConcepts: List<CharacterCatalogEntry> get() = entries("cursedClassConcepts")
    val cursedClassBranches: List<CharacterCatalogEntry> by lazy {
        val raw =
            CharacterCreationCatalog::class.java.classLoader
                ?.getResourceAsStream("packages/sistema-proprio/habilidades-arvore.txt")
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        val loaded = dev.rpgsolo.rules.SkillTreeCatalogLoader.load(raw)
        if (!loaded.valid) {
            emptyList()
        } else {
            loaded.skills
                .filter { it.origin == dev.rpgsolo.engine.SkillOrigin.CURSED_CLASS }
                .groupBy { it.treeId }
                .map { (id, skills) ->
                    val first = skills.firstOrNull { it.scrollRank == 1 }?.name.orEmpty().substringBefore(" — ")
                    CharacterCatalogEntry(id, first.ifBlank { id }, "Vertente da Classe de Malditos: ${first.ifBlank { id }}")
                }
                .sortedBy { it.name }
        }
    }

    fun find(id: String): CharacterCatalogEntry? =
        (races + subraces + hybrids + classes + professions + curses + cursedClassBranches).firstOrNull { it.id == id }

    /**
     * PF-06: rótulo legível da origem de um efeito do catálogo para o cartão de rolagem ("Raça: Anão").
     * [source] vem de [selectedEffects] (`idDaEntrada/origemDoEfeito`). O rótulo é só texto: não entra na identidade
     * do efeito (`effectId`), então não muda a deduplicação nem o balanceamento. Entrada desconhecida devolve o texto
     * original, para nunca esconder a origem real; o teto do mestiço livre vira "Mestiço (teto)".
     */
    fun originLabel(source: String): String {
        if (source == "mestico/teto") return "Mestiço (teto)"
        val entryId = source.substringBefore('/')
        val entry = find(entryId) ?: return source
        val kind =
            when {
                races.any { it.id == entryId } -> "Raça"
                subraces.any { it.id == entryId } -> "Sub-raça"
                hybrids.any { it.id == entryId } -> "Híbrido"
                classes.any { it.id == entryId } -> "Classe"
                professions.any { it.id == entryId } -> "Profissão"
                curses.any { it.id == entryId } -> "Maldição"
                else -> "Vertente"
            }
        return "$kind: ${entry.name}"
    }

    /**
     * Retorna somente efeitos explicitamente declarados nas escolhas atuais.
     * Não infere herança, não converte lore em regra e não deduplica efeitos de fontes distintas:
     * a política de acúmulo deve ser aplicada pelo resolvedor mecânico, não pelo catálogo.
     */
    fun selectedEffects(choices: CharacterChoices): List<CharacterCatalogEffect> {
        val selectedIds =
            listOf(
                choices.raceId,
                choices.subraceId,
                choices.hybridId,
                choices.cursedClassBranchId,
                choices.classId,
                choices.professionId,
            ) + choices.additionalClassIds
        val regular =
            selectedIds
                .filter { it.isNotBlank() }
                .distinct()
                .mapNotNull(::find)
                .flatMap { entry ->
                    entry.mechanicalEffects.map { effect ->
                        effect.copy(
                            source = entry.id + "/" + effect.source,
                            effectId = effect.effectId,
                        )
                    }
                }
        return regular + mixedRaceEffects(choices.mixedRaceIds)
    }

    /** Teto dos bônus positivos somados das duas raças do mestiço livre, por escopo (decisão de 14/11/2026). */
    const val MIXED_SCOPE_CAP = 3

    /** Soma os bônus das duas raças por escopo; o total positivo de cada escopo é limitado a [MIXED_SCOPE_CAP]. Penalidades passam inteiras. */
    fun mixedRaceEffects(raceIds: List<String>): List<CharacterCatalogEffect> {
        val effects =
            raceIds.distinct().mapNotNull(::find).flatMap { entry ->
                entry.mechanicalEffects.map { it.copy(source = entry.id + "/" + it.source) }
            }
        return effects.groupBy { it.scope }.flatMap { (scope, group) ->
            val positive = group.filter { it.bonus > 0 }
            val rest = group.filter { it.bonus <= 0 }
            val total = positive.sumOf { it.bonus }
            if (total <= MIXED_SCOPE_CAP) {
                group
            } else {
                rest + CharacterCatalogEffect(scope, MIXED_SCOPE_CAP, "mestico/teto", "mestico:$scope")
            }
        }
    }

    /**
     * C-02: para cada referência inexistente (raça, sub-raça, híbrido, classe, profissão, maldição), sugere a entrada de
     * catálogo mais parecida pelo id ou nome (sem acento, maiúsculas ou separadores; contido ou a até 2 edições).
     * Só sugere: nunca altera as escolhas nem aplica efeito.
     */
    fun suggestReplacements(choices: CharacterChoices): List<String> {
        fun norm(t: String) = java.text.Normalizer.normalize(t.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("[^a-z0-9]"), "")

        fun distance(
            a: String,
            b: String,
        ): Int {
            var prev = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                val cur = IntArray(b.length + 1)
                cur[0] = i
                for (j in 1..b.length) {
                    cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                }
                prev = cur
            }
            return prev[b.length]
        }

        fun closest(
            ref: String,
            pool: List<CharacterCatalogEntry>,
        ): CharacterCatalogEntry? {
            val key = norm(ref)
            if (key.length < 3) return null
            return pool.mapNotNull { e ->
                val keys = listOf(norm(e.id), norm(e.name)).filter { it.isNotEmpty() }
                val d =
                    keys.minOf { k ->
                        when {
                            k == key -> 0
                            k.length >= 4 && key.length >= 4 && (k.contains(key) || key.contains(k)) -> 1
                            else -> distance(k, key).takeIf { it <= 2 } ?: Int.MAX_VALUE
                        }
                    }
                if (d == Int.MAX_VALUE) null else e to d
            }.minByOrNull { it.second }?.first
        }

        val out = mutableListOf<String>()

        fun check(
            label: String,
            ref: String,
            pool: List<CharacterCatalogEntry>,
        ) {
            if (ref.isBlank() || pool.any { it.id == ref }) return
            closest(ref, pool)?.let { out += "$label \"$ref\" → sugestão: ${it.name} (${it.id})" }
        }
        check("Raça", choices.raceId, races)
        check("Sub-raça", choices.subraceId, subraces)
        check("Híbrido", choices.hybridId, hybrids)
        check("Classe", choices.classId, classes)
        check("Profissão", choices.professionId, professions)
        choices.additionalClassIds.distinct().forEach { check("Classe adicional", it, classes) }
        choices.curseIds.distinct().forEach { check("Maldição", it, curses) }
        return out
    }

    /** Valida escolhas do jogador contra categorias e referências do catálogo, sem inferir regras mecânicas. */
    fun validateChoices(choices: CharacterChoices): List<String> {
        val errors = validationErrors().toMutableList()
        if (choices.raceId.isNotBlank() && races.none { it.id == choices.raceId }) errors += "Raça selecionada não existe no catálogo"
        val subrace = choices.subraceId.takeIf { it.isNotBlank() }?.let { id -> subraces.firstOrNull { it.id == id } }
        if (choices.subraceId.isNotBlank() && subrace == null) {
            errors += "Sub-raça selecionada não existe no catálogo"
        } else if (subrace != null && subrace.parentRaceId != choices.raceId) {
            errors += "A sub-raça não pertence à raça selecionada"
        }
        if (choices.hybridId.isNotBlank() && hybrids.none { it.id == choices.hybridId }) errors += "Híbrido selecionado não existe no catálogo"
        if (choices.mixedRaceIds.isNotEmpty()) {
            if (choices.mixedRaceIds.size != 2 || choices.mixedRaceIds.distinct().size != 2) {
                errors += "O mestiço livre exige duas raças distintas"
            }
            if (choices.mixedRaceIds.any { id -> races.none { it.id == id } }) errors += "Raça do mestiço não existe no catálogo"
            if (choices.raceId.isNotBlank() || choices.subraceId.isNotBlank() || choices.hybridId.isNotBlank()) {
                errors += "Escolha mestiço livre ou raça/sub-raça/híbrido, não ambos"
            }
        }
        if (choices.hybridId.isNotBlank() && (choices.raceId.isNotBlank() || choices.subraceId.isNotBlank())) errors += "Escolha raça/sub-raça ou híbrido, não ambos"
        if (choices.classId.isNotBlank() && classes.none { it.id == choices.classId }) errors += "Classe selecionada não existe no catálogo"
        if (choices.professionId.isNotBlank() &&
            professions.none {
                it.id == choices.professionId
            }
        ) {
            errors += "Profissão selecionada não existe no catálogo"
        }
        if (choices.elementalAffinity.isNotBlank() && choices.elementalAffinity !in
            setOf(
                "WATER",
                "FIRE",
                "WIND",
                "EARTH",
                "METAL",
                "YIN",
                "YANG",
            )
        ) {
            errors += "Afinidade elemental inválida"
        }
        if (choices.cursedClassBranchId.isNotBlank() &&
            cursedClassBranches.none {
                it.id == choices.cursedClassBranchId
            }
        ) {
            errors += "Vertente da Classe de Malditos inválida"
        }
        if (choices.additionalClassIds.size > 3) errors += "Um híbrido pode combinar no máximo quatro classes no total"
        if (choices.additionalClassIds.distinct().size != choices.additionalClassIds.size) errors += "Classes adicionais repetidas"
        if (choices.additionalClassIds.any {
                classes.none {
                        entry ->
                    entry.id == it
                }
            }
        ) {
            errors += "Uma classe adicional não existe no catálogo"
        }
        if (choices.classId.isBlank() && choices.additionalClassIds.isNotEmpty()) errors += "Escolha uma classe principal antes de adicionar classes híbridas"
        if (choices.classId in choices.additionalClassIds) errors += "A classe principal não pode ser repetida nas classes adicionais"
        choices.curseIds.distinct().filter {
                id ->
            curses.none { it.id == id }
        }.forEach { errors += "Maldição selecionada não existe no catálogo: $it" }
        if (choices.curseIds.size != choices.curseIds.distinct().size) errors += "Há maldições duplicadas na seleção"
        return errors.distinct()
    }

    private fun validateEffects(
        array: org.json.JSONArray,
        location: String,
        errors: MutableList<String>,
    ) {
        val seen = mutableSetOf<String>()
        for (index in 0 until array.length()) {
            val effect = array.optJSONObject(index)
            if (effect == null) {
                errors += "$location[$index] deve ser um objeto"
                continue
            }
            val scope = effect.optString("scope").trim()
            if (!Regex("[a-z0-9][a-z0-9_-]*").matches(scope)) {
                errors += "$location[$index] possui scope inválido"
            } else if (!seen.add(scope)) {
                errors += "$location declara scope duplicado: $scope"
            }
            val rawBonus = effect.opt("bonus")
            val bonus = if (rawBonus is Number && rawBonus.toDouble().isFinite() && rawBonus.toDouble() % 1.0 == 0.0) rawBonus.toInt() else null
            if (bonus == null || bonus !in -100..100) errors += "$location[$index] deve declarar bonus inteiro entre -100 e 100"
        }
    }

    /**
     * Confere escopos tipados declarados contra o pacote realmente selecionado.
     * Isto só valida compatibilidade; não aplica os efeitos ao motor.
     */
    fun validateEffectScopes(
        pkg: RulePackage,
        choices: CharacterChoices,
    ): List<String> {
        val selectedIds =
            listOf(
                choices.raceId,
                choices.subraceId,
                choices.hybridId,
                choices.cursedClassBranchId,
                choices.classId,
                choices.professionId,
            ) + choices.additionalClassIds + choices.mixedRaceIds
        // O resolvedor de testes só consome escopos de atributo, teste, perícia e combate.
        // Um ID de vantagem/poder não é, por si só, um escopo executável.
        val validScopes =
            pkg.data.stats.map { it.id }.toSet() +
                pkg.data.checks.map { it.id } +
                pkg.data.traits.filter { it.type == "pericia" }.map { it.id } +
                setOf("ataque", "dano", "defesa", "resistencia_dano")
        return selectedIds.filter { it.isNotBlank() }.distinct()
            .mapNotNull(::find)
            .flatMap { entry ->
                entry.mechanicalEffects.filter { it.scope !in validScopes }.map {
                    "Efeito declarado em ${entry.name} usa escopo '${it.scope}', inexistente no pacote ${pkg.manifest.id}"
                }
            }.distinct()
    }

    /**
     * Valida o documento bruto antes de expor as opções.
     * Entradas malformadas não podem desaparecer silenciosamente durante o parsing.
     * Este validador verifica estrutura editorial; nunca interpreta lore como regra.
     */
    fun validationErrors(): List<String> {
        val root = catalog ?: return listOf("O catálogo de criação não foi carregado do pacote de regras")
        val errors = mutableListOf<String>()
        if (root.optInt("schemaVersion", -1) != 1) errors += "Versão de esquema do catálogo ausente ou incompatível"
        if (root.optString("catalogId").isBlank()) errors += "catalogId obrigatório ausente"
        if (root.optString("packageId") != "sistema-proprio") errors += "packageId do catálogo não corresponde a sistema-proprio"

        val categoryKeys = listOf("races", "subraces", "hybrids", "classes", "professions", "curses")
        val rawEntries = mutableMapOf<String, List<JSONObject>>()
        categoryKeys.forEach { key ->
            val array = root.optJSONArray(key)
            if (array == null) {
                errors += "Categoria obrigatória ausente ou inválida: $key"
                rawEntries[key] = emptyList()
            } else {
                val entries = mutableListOf<JSONObject>()
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index)
                    if (item == null) {
                        errors += "Entrada $index inválida na categoria $key"
                        continue
                    }
                    entries += item
                    val id = item.optString("id").takeIf { it.isNotBlank() && it != "null" }
                    if (id == null) errors += "Entrada $index em $key não possui ID"
                    if (item.optString("name").isBlank() || item.optString("name") == "null") {
                        errors += "Entrada ${id ?: index} em $key não possui nome"
                    }
                    if (item.optString("summary").isBlank() || item.optString("summary") == "null") {
                        errors += "Entrada ${id ?: index} em $key não possui resumo"
                    }
                    if (item.optString("lore").isBlank() || item.optString("lore") == "null") {
                        errors += "Entrada ${id ?: index} em $key não possui lore"
                    }
                    // Cada categoria possui seu próprio esquema: classes e profissões declaram
                    // competências; raças, sub-raças e híbridos declaram traços.
                    val requiredListField =
                        when (key) {
                            "races", "subraces", "hybrids" -> "traits"
                            "classes", "professions" -> "competencies"
                            else -> null
                        }
                    if (requiredListField != null && item.optJSONArray(requiredListField) == null) {
                        errors += "Entrada ${id ?: index} em $key não declara $requiredListField como lista"
                    }
                    val effects = item.optJSONArray("mechanicalEffects")
                    if (effects == null) {
                        errors += "Entrada ${id ?: index} em $key não declara mechanicalEffects como lista"
                    } else {
                        validateEffects(effects, "mechanicalEffects da entrada ${id ?: index} em $key", errors)
                    }
                    listOf("benefits", "drawbacks").forEach { field ->
                        val value = item.opt(field)
                        if (value != null && value != JSONObject.NULL) {
                            val descriptions = item.optJSONArray(field)
                            if (descriptions == null) {
                                errors += "Campo $field da entrada ${id ?: index} em $key deve ser uma lista"
                            } else {
                                for (effectIndex in 0 until descriptions.length()) {
                                    val detail = descriptions.optJSONObject(effectIndex)
                                    val description = detail?.optString("description")
                                    if (description.isNullOrBlank() || description == "null") {
                                        errors += "Descrição ausente em $field[$effectIndex] da entrada ${id ?: index}"
                                    }
                                    if (detail != null && detail.has("mechanicalEffects") && !detail.isNull("mechanicalEffects")) {
                                        val nested = detail.optJSONArray("mechanicalEffects")
                                        if (nested == null) {
                                            errors += "mechanicalEffects de $field[$effectIndex] da entrada ${id ?: index} deve ser uma lista"
                                        } else {
                                            validateEffects(
                                                nested,
                                                "mechanicalEffects de $field[$effectIndex] da entrada ${id ?: index}",
                                                errors,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                rawEntries[key] = entries
            }
        }

        val allIds = rawEntries.values.flatten().mapNotNull { it.optString("id").takeIf(String::isNotBlank) }
        allIds.groupBy { it }.filterValues { it.size > 1 }.keys.forEach { errors += "ID duplicado no catálogo: $it" }

        val raceIds = rawEntries["races"].orEmpty().mapNotNull { it.optString("id").takeIf(String::isNotBlank) }.toSet()
        rawEntries["subraces"].orEmpty().forEach { item ->
            val id = item.optString("id", "(sem ID)")
            val parentId = item.optString("parentRaceId").takeIf { it.isNotBlank() && it != "null" }
            if (parentId == null || parentId !in raceIds) errors += "Sub-raça $id referencia raça inexistente"
        }
        rawEntries["hybrids"].orEmpty().forEach { item ->
            val id = item.optString("id", "(sem ID)")
            val ids =
                item.optJSONArray("raceIds")?.let { arr ->
                    (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() && it != "null" }
                }.orEmpty()
            if (ids.size != 2 || ids.toSet().size != 2) {
                errors += "Híbrido $id precisa referenciar duas raças distintas"
            } else if (ids.any { it !in raceIds }) {
                errors += "Híbrido $id referencia raça inexistente"
            }
        }

        // Detecta divergência entre o documento bruto e as opções efetivamente carregadas.
        val expectedByCategory = rawEntries.mapValues { (_, entries) -> entries.size }
        val loadedByCategory =
            mapOf(
                "races" to races.size,
                "subraces" to subraces.size,
                "hybrids" to hybrids.size,
                "classes" to classes.size,
                "professions" to professions.size,
                "curses" to curses.size,
            )
        expectedByCategory.forEach { (key, expected) ->
            val loaded = loadedByCategory[key] ?: 0
            if (loaded != expected) errors += "Categoria $key: $expected entradas no arquivo, mas $loaded carregadas"
        }
        return errors.distinct()
    }
}
