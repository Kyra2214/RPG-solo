package dev.rpgsolo.ai

import dev.rpgsolo.engine.EntityKind
import dev.rpgsolo.engine.GameState

/**
 * Abertura da campanha montada pelo motor (D4: o motor decide, o texto só é escrito por cima).
 * [text] são 2 a 3 parágrafos curtos com o lugar inicial, o NPC presente e a primeira situação; [options] são as
 * primeiras opções de ação (2 a [ProposalParser.MAX_SUGGESTIONS]).
 */
data class OpeningDraft(
    val text: String,
    val options: List<String>,
)

/**
 * O que uma cena inicial pode dizer: só nomes e a descrição pública do local atual. Nunca entram `Place.secret`,
 * o conceito ou o dossiê de NPCs, a ficha nem o texto digitado pelo jogador.
 */
internal data class SceneFacts(
    val playerName: String,
    val placeName: String?,
    val placeDescription: String?,
    val npcName: String?,
    val exits: List<String>,
) {
    companion object {
        const val MAX_EXITS = 3
        const val MAX_DESCRIPTION_CHARS = 240
        private const val MIN_SENTENCE_CHARS = 60
        private const val DEFAULT_PLAYER = "O aventureiro"

        fun of(
            state: GameState,
            playerId: String,
            sceneNpcIds: Set<String>,
        ): SceneFacts {
            val playerName = state.entities[playerId]?.name?.takeIf { it.isNotBlank() } ?: DEFAULT_PLAYER
            val currentId = state.currentPlaceId
            val place = currentId?.let { state.places[it] }
            val npcName =
                sceneNpcIds
                    .sorted()
                    .asSequence()
                    .mapNotNull { state.entities[it] }
                    .firstOrNull { it.alive && it.kind != EntityKind.PLAYER }
                    ?.name
                    ?.takeIf { it.isNotBlank() }
            val exits =
                if (currentId == null) {
                    emptyList()
                } else {
                    // As passagens são de mão dupla; a união protege contra um estado só com um dos lados.
                    val neighbours = state.placeLinks[currentId].orEmpty() + state.placeLinks.filterValues { currentId in it }.keys
                    neighbours
                        .filter { it in state.knownPlaces }
                        .mapNotNull { id -> state.places[id]?.name?.takeIf { it.isNotBlank() } }
                        .distinct()
                        .sorted()
                        .take(MAX_EXITS)
                }
            return SceneFacts(
                playerName = playerName,
                placeName = place?.name?.takeIf { it.isNotBlank() },
                placeDescription = place?.description?.let { shorten(it) },
                npcName = npcName,
                exits = exits,
            )
        }

        /** Descrição pública em uma linha, cortada em fim de frase quando passa de [MAX_DESCRIPTION_CHARS]. */
        private fun shorten(text: String): String? {
            val clean = text.replace(Regex("\\s+"), " ").trim()
            if (clean.isEmpty()) return null
            val body =
                if (clean.length <= MAX_DESCRIPTION_CHARS) {
                    clean
                } else {
                    val cut = clean.take(MAX_DESCRIPTION_CHARS)
                    val end = cut.lastIndexOfAny(charArrayOf('.', '!', '?'))
                    if (end >= MIN_SENTENCE_CHARS) cut.substring(0, end + 1) else cut.trimEnd(' ', ',', ';', ':')
                }
            return if (body.last() in ".!?…") body else "$body."
        }
    }
}

/**
 * Opções de ação geradas pelo motor a partir do estado (alternativa a pedir `suggestions` a um modelo pequeno, cujo
 * esquema Lite não as tem e não cabe mais no orçamento de [MasterPromptLite]). Determinístico: mesma cena, mesmas
 * opções. Cada opção tem até 8 palavras.
 */
object SceneOptions {
    private const val MAX_NAME_WORDS = 4

    fun forScene(
        state: GameState,
        playerId: String,
        sceneNpcIds: Set<String>,
        perfil: PerfilPersonagem = PerfilPersonagem.VAZIO,
    ): List<String> {
        val f = SceneFacts.of(state, playerId, sceneNpcIds)
        // PF-05: o botão do perfil só entra se o lugar atual já existe com o tipo do cenário (mesmo critério do PF-03).
        return forFacts(f, PerfilOpcoes.botaoDaCena(perfil, f.placeName))
    }

    internal fun forFacts(
        f: SceneFacts,
        perfilBotao: String? = null,
    ): List<String> =
        buildList {
            f.npcName?.let { add("Falar com ${short(it)}") }
            perfilBotao?.let { add(it) }
            add("Observar o lugar com atenção")
            f.exits.firstOrNull()?.let { add("Seguir para ${short(it)}") }
            add("Esperar e ouvir antes de agir")
        }.distinct().take(ProposalParser.MAX_SUGGESTIONS)

    private fun short(name: String): String = name.trim().split(Regex("\\s+")).take(MAX_NAME_WORDS).joinToString(" ")
}

/**
 * Abertura própria do modo local (roadmap do motor local): o motor monta o texto da primeira cena e as primeiras
 * opções a partir do mundo e do lugar inicial.
 * - Narrador de frases-modelo ([TemplateNarrator]): entrega o rascunho como está (determinístico, sem rede).
 * - Narrador local (Lite): recebe o rascunho em [rewritePrompt] e só o reescreve; as opções continuam as do motor.
 * - Narrador de API: segue o caminho de antes ([PlayController.OPENING_PROMPT]); o rascunho não é usado.
 */
object OpeningScene {
    private val introComLugar =
        listOf(
            "{jogador} está em {lugar}, e é aqui que a história começa.",
            "Tudo começa em {lugar}, com {jogador} no centro da cena.",
            "{lugar} é o ponto de partida de {jogador}.",
        )
    private val introSemLugar =
        listOf(
            "{jogador} dá o primeiro passo da jornada.",
            "A aventura de {jogador} começa agora.",
        )
    private val comNpc =
        listOf(
            "{npc} está por perto e repara em {jogador}.",
            "{npc} cruza o olhar com {jogador}, como quem espera alguma coisa.",
            "{jogador} percebe que {npc} também está ali.",
        )
    private val semNpc =
        listOf(
            "Por ora tudo está calmo, e o primeiro movimento cabe a {jogador}.",
            "Nada pressiona {jogador} por enquanto; a escolha é de quem chegou.",
        )

    /** Monta a abertura só com o estado; a [seed] escolhe as frases (mesma seed, mesmo texto). */
    fun draft(
        state: GameState,
        playerId: String,
        sceneNpcIds: Set<String>,
        seed: Long,
        perfil: PerfilPersonagem = PerfilPersonagem.VAZIO,
    ): OpeningDraft {
        val f = SceneFacts.of(state, playerId, sceneNpcIds)
        // PF-03: só usa um gancho do perfil se o lugar inicial JÁ existir no mundo com o tipo do cenário (princípio 4);
        // sem correspondência, a abertura é a de sempre. Não move o personagem nem cria lugar, NPC ou fato.
        val ponto = PerfilCenario.pontoDoLugar(perfil, f.placeName)
        val first =
            buildString {
                append(fill(pick(if (f.placeName != null) introComLugar else introSemLugar, seed, 0), f))
                f.placeDescription?.let { append(' ').append(it) }
                ponto?.let { append(' ').append(it.texto()) }
                if (f.exits.isNotEmpty()) append(" Daqui partem caminhos conhecidos: ").append(join(f.exits)).append('.')
            }
        val second = fill(pick(if (f.npcName != null) comNpc else semNpc, seed, 1), f)
        val third =
            if (f.npcName != null) {
                fill("{npc} parece esperar que {jogador} diga ou faça alguma coisa. O que {jogador} faz?", f)
            } else {
                fill("O que {jogador} faz primeiro?", f)
            }
        return OpeningDraft(listOf(first, second, third).joinToString("\n\n"), SceneOptions.forFacts(f, ponto?.textoBotao()))
    }

    /** Pedido interno ao narrador local: reescrever o [draft] sem acrescentar fatos. Nunca aparece no chat. */
    fun rewritePrompt(
        draft: OpeningDraft,
        perfil: PerfilPersonagem = PerfilPersonagem.VAZIO,
    ): String =
        "(Início da campanha) Reescreva a abertura abaixo em 2 a 4 frases curtas, com mais atmosfera. " +
            "Mantenha o lugar, os nomes e a situação; não acrescente fatos, personagens, objetos nem segredos novos. " +
            // PF-04: o perfil só dá cor ao tom (rótulos); nunca vira fato novo nem regra.
            (PerfilNarrador.linhaDeAbertura(perfil)?.let { "O herói é: $it (só para o tom, sem inventar nada sobre isso). " } ?: "") +
            "Termine perguntando o que o jogador faz.\nAbertura: " + draft.text.replace(Regex("\\s*\\n+\\s*"), " ")

    private fun pick(
        list: List<String>,
        seed: Long,
        salt: Long,
    ): String = list[Math.floorMod(seed + salt, list.size.toLong()).toInt()]

    private fun fill(
        phrase: String,
        f: SceneFacts,
    ): String =
        phrase
            .replace("{jogador}", f.playerName)
            .replace("{lugar}", f.placeName.orEmpty())
            .replace("{npc}", f.npcName.orEmpty())

    private fun join(items: List<String>): String =
        when (items.size) {
            0 -> ""
            1 -> items[0]
            else -> items.dropLast(1).joinToString(", ") + " e " + items.last()
        }
}

/**
 * PF-03: liga o perfil ao lugar que o mundo já tem. O tipo de lugar é reconhecido só pelo NOME do lugar, por palavra
 * inteira e sem acento, usando as palavras da tabela editorial (`palavrasDeLugar`); nunca pela lore nem pela descrição.
 */
object PerfilCenario {
    /** Primeiro ponto do perfil (ofício antes de classes) cujo cenário corresponde ao nome do lugar; null se nenhum. */
    fun pontoDoLugar(
        perfil: PerfilPersonagem,
        nomeDoLugar: String?,
    ): PerfilGancho? {
        val palavras = palavras(nomeDoLugar ?: return null)
        if (palavras.isEmpty()) return null
        return perfil.pontos.firstOrNull { p -> p.palavrasDeLugar.any { it in palavras } }
    }

    internal fun palavras(texto: String): Set<String> =
        java.text.Normalizer.normalize(texto.lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotEmpty() }
            .toSet()
}
