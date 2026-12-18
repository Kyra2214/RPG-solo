package dev.rpgsolo.ui

import dev.rpgsolo.ai.SceneEntry
import dev.rpgsolo.ai.SceneJournal
import dev.rpgsolo.data.RoomEventStore

/** 4.3.2: grava o diário de cenas da campanha no Room. Campanha sem id não grava (nada a que ligar a FK). */
class DiarioCenasRoom(
    private val store: RoomEventStore,
    private val campaignId: String,
) : SceneJournal {
    override fun record(entry: SceneEntry) {
        if (campaignId.isBlank()) return
        store.appendScene(
            campaignId,
            entry.eventIndex,
            entry.day,
            entry.placeId,
            entry.npcIds,
            entry.action,
            entry.narration,
            entry.narrator,
        )
    }

    override fun replaceLast(
        eventIndex: Int,
        narration: String,
        narrator: String,
    ) {
        if (campaignId.isBlank()) return
        store.replaceLastScene(campaignId, eventIndex, narration, narrator)
    }

    override fun removeLast() {
        if (campaignId.isBlank()) return
        store.removeLastScene(campaignId)
    }
}
