package dev.rpgsolo.engine

import kotlinx.serialization.Serializable

/** Mercado de campanha associado a um local já existente; não cria nem nomeia um estabelecimento. */
@Serializable
data class TradeMarket(
    val id: String,
    val placeId: String,
)

/** Vendedor ligado a um NPC existente e a um mercado já declarado. */
@Serializable
data class NpcVendor(
    val id: String,
    val npcId: String,
    val marketId: String,
)

/** Oferta declarada para um item do pacote; null significa estoque desconhecido e não pode ser vendido. */
@Serializable
data class TradeOffer(
    val id: String,
    val vendorId: String,
    val itemId: String,
    val initialStock: Int? = null,
    /** Estoque atual; campanhas antigas usam initialStock como valor inicial. null = desconhecido. */
    val remainingStock: Int? = initialStock,
)

/** Serviço explícito do pacote, ligado a uma receita ou ação de item existente. */
@Serializable
data class TradeService(
    val id: String,
    val vendorId: String,
    val recipeId: String? = null,
    val actionItemId: String? = null,
    val actionId: String? = null,
    /** Custo explícito em unidades da moeda base do pacote; null = serviço legado sem preço executável. */
    val price: Int? = null,
)

/** Validação local do formato; referências ao mundo e ao pacote são resolvidas nas respectivas camadas. */
fun TradeService.referenceProblems(): List<String> =
    buildList {
        val hasRecipe = !recipeId.isNullOrBlank()
        val hasActionItem = !actionItemId.isNullOrBlank()
        val hasAction = !actionId.isNullOrBlank()
        if (hasRecipe == (hasActionItem || hasAction)) add("serviço deve apontar para uma receita ou para uma ação de item, não ambos")
        if (hasActionItem != hasAction) add("ação de serviço exige ID de item e ID de ação")
        if (listOfNotNull(recipeId, actionItemId, actionId).any { it.isBlank() || it.length > 100 || it != it.trim() }) {
            add("referência de serviço deve ter até 100 caracteres e não pode ser vazia nem conter espaços externos")
        }
    }
