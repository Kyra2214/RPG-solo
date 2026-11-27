package dev.rpgsolo.ai

/**
 * Submódulo 2.1.2: encapsula o caminho que o `GameLoop` já usava (um [TurnRunner] padrão e, opcionalmente, um
 * [premiumRunner] para jogadas importantes) atrás do [NarratorPort]. O comportamento é o mesmo de antes:
 * a escolha entre os dois runners reproduz a regra de `GameLoop.narrate` (premium só se o motor marcou a jogada).
 */
class ApiNarrator(
    private val runner: TurnRunner,
    private val premiumRunner: TurnRunner? = null,
    override val name: String = "api",
    /** Decide se há como tentar agora (ex.: o jogador ligou o narrador externo e há provedor configurado). */
    private val available: () -> Boolean = { true },
    /**
     * Tipo declarado ao roteador. API por padrão; o app usa LOCAL enquanto o `LocalNarrator` (Fases 3 e 5) não existe,
     * para o provedor local registrado em [LocalProviderRegistry] ocupar o segundo lugar da ordem D5.
     */
    override val kind: NarratorKind = NarratorKind.API,
) : NarratorPort {

    override fun isAvailable(): Boolean = available()

    override fun narrate(turn: NarratorTurn): TurnOutcome {
        val chosen = if (turn.premium && premiumRunner != null) premiumRunner else runner
        return chosen.run(
            turn.session,
            turn.request,
            turn.menu,
            canRequest = turn.canRequest,
            playerEntityId = turn.playerEntityId,
            sceneNpcIds = turn.sceneNpcIds,
            onNarrativeChunk = turn.onNarrativeChunk,
            powers = turn.powers,
            attacks = turn.attacks,
            quests = turn.quests,
        )
    }
}
