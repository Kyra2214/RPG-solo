package dev.rpgsolo.ai

/** Uma jogada narrada para o diário de cenas (4.3.2); a prosa é persistida para a retomada não depender de IA (A7). */
data class SceneEntry(
    /** Quantos eventos o motor tinha ao fim da jogada. */
    val eventIndex: Int,
    val day: Int,
    val placeId: String?,
    val npcIds: List<String>,
    val action: String,
    val narration: String,
    /** Nome do [NarratorKind] que narrou (API, LOCAL ou TEMPLATE). */
    val narrator: String,
)

/**
 * Destino do diário de cenas. O [PlayController] chama estes métodos já dentro do turno exclusivo; qualquer exceção é
 * engolida por ele (o diário nunca derruba nem desfaz uma jogada).
 */
interface SceneJournal {
    /** Nova cena ao fim de uma jogada narrada. */
    fun record(entry: SceneEntry)

    /** Refazer narração ou gastar sorte: troca só a prosa (e o narrador) da última cena. */
    fun replaceLast(
        eventIndex: Int,
        narration: String,
        narrator: String,
    )

    /** Desfazer a última jogada narrada: remove a última cena. */
    fun removeLast()
}
