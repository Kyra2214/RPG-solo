package dev.rpgsolo.ui

import dev.rpgsolo.ai.PerfilEfeito
import dev.rpgsolo.ai.PerfilGancho
import dev.rpgsolo.ai.PerfilItem
import dev.rpgsolo.ai.PerfilPersonagem
import dev.rpgsolo.ai.PerfilProcedencia
import dev.rpgsolo.rules.TraitDef

/**
 * PF-01: monta o [PerfilPersonagem] (módulo `ai`) a partir das escolhas da ficha, do catálogo de criação e dos traços
 * da ficha. Só leitura: não grava nada, não infere nada por palavra e não aplica efeito (o motor de regras continua
 * sendo o único que concede bônus). Entrada sem correspondência no catálogo é ignorada, nunca adivinhada.
 */
object PerfilDoCatalogo {
    private val afinidades =
        mapOf(
            "WATER" to "Água",
            "FIRE" to "Fogo",
            "WIND" to "Vento",
            "EARTH" to "Terra",
            "METAL" to "Ferro",
            "YIN" to "Trevas",
            "YANG" to "Luz",
        )

    /**
     * @param classIds classes do herói na ordem do despertar; vazio = as das [choices] (principal + adicionais).
     * @param traitDefs traços da ficha já resolvidos no pacote ativo (os sem definição ficam de fora).
     */
    fun resolver(
        choices: CharacterChoices,
        classIds: List<String> = emptyList(),
        traitDefs: List<TraitDef> = emptyList(),
    ): PerfilPersonagem {
        val classes =
            classIds.ifEmpty { listOf(choices.classId) + choices.additionalClassIds }
                .filter { it.isNotBlank() }.distinct()
        val efetivas =
            choices.copy(classId = classes.firstOrNull().orEmpty(), additionalClassIds = classes.drop(1))

        fun item(id: String): PerfilItem? =
            id.takeIf { it.isNotBlank() }?.let(CharacterCreationCatalog::find)?.let { PerfilItem(it.id, it.name) }

        // Mestiço livre exclui raça, sub-raça e híbrido nomeado (achado 6 da auditoria).
        val origemIds =
            if (efetivas.mixedRaceIds.isNotEmpty()) {
                efetivas.mixedRaceIds
            } else {
                val ancestrais = CharacterCreationCatalog.find(efetivas.hybridId)?.hybridRaceIds.orEmpty()
                listOf(efetivas.raceId, efetivas.subraceId, efetivas.hybridId) + ancestrais
            }
        val marcas =
            listOfNotNull(item(efetivas.cursedClassBranchId)) +
                efetivas.curseIds.mapNotNull(::item) +
                listOfNotNull(
                    afinidades[efetivas.elementalAffinity]?.let { PerfilItem("afinidade:${efetivas.elementalAffinity}", "Afinidade: $it") },
                )

        // Mesmo critério de `selectedCatalogBonuses`: escolhas inválidas não geram efeito (o nome continua no perfil).
        val efeitos =
            if (CharacterCreationCatalog.validateChoices(efetivas).isEmpty()) {
                CharacterCreationCatalog.selectedEffects(efetivas).map { PerfilEfeito(it.scope, it.bonus, it.source, it.effectId) }
            } else {
                emptyList()
            }

        fun tracos(tipo: String) = traitDefs.filter { it.type == tipo }.map { PerfilItem(it.id, it.name) }

        // PF-02: tabela editorial por id/subgrupo/categoria. Ofício primeiro, depois os papéis na ordem do despertar.
        val editoriais =
            listOfNotNull(
                efetivas.professionId.takeIf { it.isNotBlank() }?.let {
                        id ->
                    PerfilEditorial.entrada("profissoes", id)?.let { it to item(id)?.nome.orEmpty() }
                },
            ) + classes.mapNotNull { id -> PerfilEditorial.entrada("classes", id)?.let { it to item(id)?.nome.orEmpty() } }
        val pontos =
            editoriais.filter { !it.first.semGancho }.map { (e, nome) ->
                PerfilGancho(e.cenario, e.gancho, e.botao, nome, PerfilEditorial.palavrasDeLugar(e.cenario))
            }
        val tags = editoriais.flatMap { it.first.tags } + origemIds.flatMap { PerfilEditorial.tagsDaRaca(it) }

        return PerfilPersonagem.montar(
            origens = origemIds.mapNotNull(::item),
            papeis = classes.mapNotNull(::item),
            oficios = listOfNotNull(item(efetivas.professionId)),
            vantagens = tracos("vantagem"),
            desvantagens = tracos("desvantagem"),
            marcas = marcas,
            procedencia = PerfilProcedencia(efetivas.originKind, efetivas.originKingdomId, efetivas.originCity),
            efeitos = efeitos,
            tags = tags.toSet(),
            pontos = pontos,
        )
    }
}
