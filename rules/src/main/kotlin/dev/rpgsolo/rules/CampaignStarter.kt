package dev.rpgsolo.rules

import dev.rpgsolo.engine.AeltharynWorld
import dev.rpgsolo.engine.Ambientacao
import dev.rpgsolo.engine.CampaignRecord
import dev.rpgsolo.engine.CampaignSession
import dev.rpgsolo.engine.CampaignStyle
import dev.rpgsolo.engine.Campanha
import dev.rpgsolo.engine.CreateEntity
import dev.rpgsolo.engine.EngineConfig
import dev.rpgsolo.engine.EventStore
import dev.rpgsolo.engine.ExecResult
import dev.rpgsolo.engine.Ficha
import dev.rpgsolo.engine.InheritChronicle
import dev.rpgsolo.engine.RecordFact
import dev.rpgsolo.engine.SamcheonQuests
import dev.rpgsolo.engine.WorldChronicle
import dev.rpgsolo.world.WorldTemplate
import dev.rpgsolo.world.WorldTemplates

sealed interface StartResult {
    data class Started(
        val session: CampaignSession,
        val record: CampaignRecord,
        val campanha: Campanha,
        /** null = a edição não tem pacote instalado: ficha e NPCs ficam "não validados pelo motor" (5.0.4). */
        val pkg: RulePackage?,
        val playerId: String,
        /** Avisos que o jogador deve ver antes de jogar. */
        val notes: List<String>,
    ) : StartResult

    /** Recusado na validação: nada foi gravado. */
    data class Refused(val reasons: List<String>) : StartResult
}

/**
 * Liga as camadas (Fase 5.3 / 9.1): configuração resolvida + ficha aprovada → campanha pronta para jogar.
 * Nunca mistura sistemas em silêncio: a ficha precisa ser da mesma edição da campanha.
 */
object CampaignStarter {
    /** Pacote da edição escolhida. Se houver mais de um, o último instalado vence (ex.: variante que herda do base). */
    fun packageFor(
        registry: PackageRegistry,
        editionId: String,
    ): RulePackage? = registry.installed().lastOrNull { it.edition == editionId }?.let { registry.get(it.id) }

    fun start(
        store: EventStore,
        registry: PackageRegistry,
        catalog: Catalog?,
        ready: ConfigResult.Ready,
        config: CampaignConfig,
        ficha: Ficha,
        campaignId: String,
        name: String,
        seed: Long,
        /** Ambientação em texto livre (9.1/4A.1.3); se nula, usa o nome da primeira ambientação do catálogo. */
        customSetting: String? = null,
        /** ID explícito do mundo a instalar; nulo preserva o comportamento de ambientação livre. */
        worldId: String? = null,
        /** MP-07: instantâneo do mundo anterior; obrigatório com [WorldOptions.PREVIOUS]. */
        chronicle: WorldChronicle? = null,
        /** MP-07: dias que passam entre o fim da campanha anterior e o começo desta. */
        jumpDays: Int = 0,
    ): StartResult {
        val edition = ready.edition
        val problems = mutableListOf<String>()
        if (name.isBlank()) problems += "dê um nome à campanha"
        if (store.campaign(campaignId) != null) problems += "já existe uma campanha com o id $campaignId"
        if (worldId != null && worldId != AeltharynWorld.ID && worldId != WorldTemplates.MYTHRALIS && worldId != SamcheonQuests.WORLD_ID && worldId != WorldOptions.PREVIOUS) {
            problems += "mundo não suportado: $worldId"
        }
        if (worldId == WorldOptions.PREVIOUS && chronicle == null) problems += "o mundo anterior precisa do instantâneo da campanha de origem"
        // MI-09: o molde de Mythralis precisa carregar sem erro antes de a campanha ser vinculada a ele.
        val template: WorldTemplate? =
            if (worldId == WorldTemplates.MYTHRALIS) {
                runCatching { WorldTemplates.mythralis }
                    .onFailure { problems += "molde de Mythralis indisponível: ${it.message}" }
                    .getOrNull()
            } else {
                null
            }
        if (worldId == AeltharynWorld.ID) {
            problems += AeltharynWorld.validate().map { "catálogo de mundo inválido: $it" }
        }
        val samcheonCatalog =
            if (worldId == SamcheonQuests.WORLD_ID) {
                runCatching { SamcheonCatalogLoader.catalog }
                    .onFailure { problems += "catálogo Samcheon indisponível: ${it.message}" }
                    .getOrNull()
            } else {
                null
            }
        if (ficha.system.editionId != edition.id) {
            problems += "a ficha é de ${ficha.system.editionId}, mas a campanha usa ${edition.id}; fichas de sistemas diferentes não se misturam"
        }
        val pkg = packageFor(registry, edition.id)
        if (pkg != null && ficha.system.editionId == edition.id) {
            val report = pkg.validateCharacter(ficha.stats, ficha.traits, skills = ficha.skills)
            if (!report.valid) problems += report.errors.map { "ficha inválida pelo pacote: $it" }
        }
        if (problems.isNotEmpty()) return StartResult.Refused(problems)

        val settingName =
            if (worldId == AeltharynWorld.ID) {
                AeltharynWorld.NAME
            } else if (worldId == SamcheonQuests.WORLD_ID) {
                SamcheonQuests.WORLD_NAME
            } else if (template != null) {
                template.nome
            } else {
                customSetting?.trim()?.takeIf { it.isNotEmpty() }
                    ?: config.settingIds.firstNotNullOfOrNull { catalog?.entry(it)?.name }
                    ?: "Ambientação livre"
            }
        val tone = config.toneIds.mapNotNull { catalog?.entry(it)?.name }.joinToString(", ")
        val campanha =
            Campanha(
                id = campaignId,
                fichaId = ficha.id,
                system = ficha.system,
                ambientacao = Ambientacao(id = "amb-$campaignId", campaignId = campaignId, name = settingName, tone = tone),
                style =
                    CampaignStyle(
                        settingIds = config.settingIds,
                        structureIds = config.structureIds,
                        philosophyIds = config.philosophyIds,
                        toneIds = config.toneIds,
                        difficultyId = config.difficulty.levelId,
                        difficultyParams = config.difficulty.params,
                        progressionId = config.progressionId,
                        contentLimits = config.contentLimits,
                    ),
            )

        val record = CampaignRecord(campaignId, name.trim(), seed, pkg?.engineConfig() ?: EngineConfig())
        val session = CampaignSession.create(store, record)
        when (val r = session.execute(CreateEntity(ficha.toEntity().copy(rulesValidated = pkg != null)))) {
            is ExecResult.Accepted -> {}
            is ExecResult.Rejected -> {
                // Defesa: em campanha recém-criada isso não deveria ocorrer; zera o log para não ficar estado pela metade.
                store.truncate(campaignId, 0)
                return StartResult.Refused(listOf("não foi possível criar o personagem: ${r.reason}"))
            }
        }

        if (worldId == AeltharynWorld.ID) {
            when (val installed = AeltharynWorld.install(session)) {
                is ExecResult.Accepted -> {}
                is ExecResult.Rejected -> {
                    store.truncate(campaignId, 0)
                    return StartResult.Refused(listOf("não foi possível instalar Aeltharyn: ${installed.reason}"))
                }
            }
        }

        if (worldId == SamcheonQuests.WORLD_ID && samcheonCatalog != null) {
            when (val installed = SamcheonQuests.install(session, samcheonCatalog)) {
                is ExecResult.Accepted -> {}
                is ExecResult.Rejected -> {
                    store.truncate(campaignId, 0)
                    return StartResult.Refused(listOf("não foi possível instalar Samcheon: ${installed.reason}"))
                }
            }
        }

        // MP-07: a campanha herda o mapa, o dia, a fama e os rumores da anterior e começa num lugar vizinho.
        if (worldId == WorldOptions.PREVIOUS && chronicle != null) {
            val inherited = session.execute(InheritChronicle(chronicle, jumpDays))
            if (inherited is ExecResult.Rejected) {
                store.truncate(campaignId, 0)
                return StartResult.Refused(listOf("não foi possível herdar o mundo anterior: ${inherited.reason}"))
            }
        }

        // MI-09: vínculo campanha → mundo. Só o molde é apontado; cidades, NPCs e facções entram no log quando a cena os tocar (MI-18).
        template?.let { t ->
            val link =
                listOf(
                    "mundo.id" to t.id,
                    "mundo.nome" to t.nome,
                    "mundo.origem" to "preconfigurado",
                    "mundo.molde_hash" to t.hashMolde,
                    "mundo.dinamica_hash" to t.hashDinamica,
                )
            for ((key, value) in link) {
                val recorded = session.execute(RecordFact(key, value))
                if (recorded is ExecResult.Rejected) {
                    store.truncate(campaignId, 0)
                    return StartResult.Refused(listOf("não foi possível vincular a campanha a ${t.nome}: ${recorded.reason}"))
                }
            }
        }

        val notes = ready.notes.toMutableList()
        if (pkg == null) notes += "não há pacote de regras instalado para ${edition.id}: a ficha e os NPCs não são validados pelo motor"
        if (worldId == AeltharynWorld.ID) {
            val activeNpcCount = AeltharynWorld.figures.count { it.aliveAtStart }
            notes += "Aeltharyn instalado: dez cidades, mapa conectado, sete relógios e $activeNpcCount NPCs ativos com dossiês privados; só Elarion começa descoberta."
        }
        if (worldId == WorldOptions.PREVIOUS) {
            notes += "Mundo anterior herdado: mapa, fama e rumores continuam; a campanha começa num lugar vizinho, $jumpDays dia(s) depois."
        }
        if (worldId == SamcheonQuests.WORLD_ID && samcheonCatalog != null) {
            notes +=
                "Samcheon instalado (mundo leve): 3 continentes, ${samcheonCatalog.places.size} lugares, " +
                "${samcheonCatalog.clocks.size} relógios, ${samcheonCatalog.secondaries.size} secundárias, " +
                "99 principais + 20 extras e ${samcheonCatalog.generated.size} geradas por estado. " +
                "Começa em Seonggeom; simulação viva completa, elenco e cultivo são ondas seguintes."
        }
        template?.let { t ->
            notes +=
                "${t.nome} vinculado: ${t.reinos.size} reinos, ${t.cidades} cidades e ${t.npcs} NPCs no molde. " +
                "Cidades, NPCs e facções ainda não entram na campanha; isso vem com a instanciação sob demanda (MI-18)."
        }
        return StartResult.Started(session, record, campanha, pkg, ficha.id, notes)
    }
}
