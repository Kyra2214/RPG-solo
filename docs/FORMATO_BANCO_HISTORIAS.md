# Banco de histórias — formato (campanha-modelo 1→30)

> Decisão de Alexandre (2026-12-15): em vez de gerar campanha ao vivo, pré-construir um banco de
> histórias longas com gatilhos pelo personagem (raça, classe, profissão, reino, alinhamento…).
> Na criação, o filtro escolhido (ex.: `medieval`) sorteia em segredo uma história compatível e o
> sistema segue o fluxo dela — missão principal com secundárias dentro. Custo de runtime ~zero:
> o bruto é criado uma vez na autoria. Primeiro UMA campanha completa nível 1→30 no motor;
> funcionando bem, as outras ramificam a partir dela (nova história = novo arquivo de dados, sem código novo).

## Onde vive

- Dados: `rules/src/main/resources/historias/<id>.txt` (um arquivo por história).
- Tipos + parser + executor: `engine/.../StoryBank.kt` e `StoryEngine.kt` (pacote `dev.rpgsolo.engine`).
- Monitores (validador de grafo, simulador, auditor de consistência): `engine/.../StoryMonitors.kt`.
- A história sorteada é segredo do motor: a UI nunca mostra id/título da história sorteada antes do fim.

## Formato do arquivo (linhas `tipo|campo|…`, `#` = comentário)

Texto livre não pode conter `|` nem quebra de linha. Slots no texto: `{nome}`, `{raca}`, `{classe}`,
`{profissao}`, `{reino_origem}`, `{cidade_atual}` — substituídos pelo motor na exibição.

```
historia|id|titulo|filtro|nivel_min|nivel_max|resumo_curto
slot|chave|valor1;valor2;valor3            (sorteado por semente na criação; uso: {slot:chave})
npc_novo|id|nome|papel|local_id           (NPC criado pela campanha; marcado como novo)
local_novo|id|nome|reino_id|tipo|descricao_curta
ato|id|numero|titulo|nivel_min|nivel_max|resumo
capitulo|id|ato_id|numero|titulo|nivel_alvo|local_id|objetivo
cena|id|capitulo_id|ordem|tipo|local_id|titulo|texto
variante|cena_id|condicao|texto            (substitui/complementa o texto se a condição valer)
escolha|id|cena_id|texto|proxima_cena_id|condicao|efeitos
secundaria|id|capitulo_id|titulo|condicao|texto|objetivo|efeitos
final|id|cena_id|titulo|condicao|texto
```

- `tipo` de cena: `narrativa`, `dialogo`, `exploracao`, `combate`, `descanso`, `viagem`, `mapa`
  (cena `mapa` = mecânica de conseguir conhecimento de área: NPC dá, biblioteca vende, roubo, guia…).
- Cena sem nenhuma `escolha` de saída e sem `final` é erro de grafo (validador acusa).
- `final` encerra a campanha; pelo menos 3 finais por história longa.
- Secundária é do pool do capítulo: o motor oferece as cujas condições valem; concluir aplica
  efeitos uma única vez (idempotente por id). Secundária nunca é obrigatória pra avançar o principal.

## Condições (gatilhos) — DSL pequena, `;` = E, prefixo `!` = negação

```
raca=<id>            classe=<id>          profissao=<id>       reino=<kingdom.id>
alinhamento=<id>     nivel>=<n>           nivel<=<n>
flag:<nome>          !flag:<nome>
item:<item_id>       mapa:<place_id>      (personagem conhece o mapa/lugar)
reputacao:<faction_id>>=<n>               reputacao:<faction_id><=<n>
escolha:<escolha_id> (já fez aquela escolha)
secundaria:<id>      (já concluiu aquela secundária)
```

Condição vazia = sempre verdadeira. Ids de raça/classe/profissão são os do catálogo/pacote
(ex.: `anao`, `elfo`, `humano`; classes das árvores `classe-*` sem o prefixo quando aplicável —
o validador confere contra os dados reais e acusa id inexistente).

## Efeitos — `;` separa, aplicados pelo motor uma vez por escolha/secundária

```
xp=<n>               ouro=<n>             item=<item_id>
flag:<nome>          reputacao:<faction_id>:<+n|-n>
mapa=<place_id>      (concede conhecimento do lugar — área deixa de estar escura)
conhecimento=<chave> (fato aprendido)
```

XP respeita o teto existente do motor (no máximo um nível por missão — `maxQuestXp`); a curva
real do pacote próprio: nível 30 = 2.320 XP totais. A soma de XP do caminho principal + uma
fração razoável das secundárias tem que sustentar 1→30 sem farm: secundária concluída não repete.

## Tipos no código (contrato entre frentes)

```kotlin
data class Story(val id: String, val title: String, val filter: String,
                 val levelMin: Int, val levelMax: Int, val summary: String,
                 val slots: Map<String, List<String>>,
                 val newNpcs: List<StoryNpc>, val newPlaces: List<StoryPlace>,
                 val acts: List<StoryAct>, val chapters: List<StoryChapter>,
                 val scenes: List<StoryScene>, val variants: List<StoryVariant>,
                 val choices: List<StoryChoice>, val sideQuests: List<StorySideQuest>,
                 val endings: List<StoryEnding>)
data class StoryNpc(val id: String, val name: String, val role: String, val placeId: String)
data class StoryPlace(val id: String, val name: String, val kingdomId: String, val kind: String, val description: String)
data class StoryAct(val id: String, val number: Int, val title: String, val levelMin: Int, val levelMax: Int, val summary: String)
data class StoryChapter(val id: String, val actId: String, val number: Int, val title: String, val targetLevel: Int, val placeId: String, val objective: String)
data class StoryScene(val id: String, val chapterId: String, val order: Int, val kind: String, val placeId: String, val title: String, val text: String)
data class StoryVariant(val sceneId: String, val condition: String, val text: String)
data class StoryChoice(val id: String, val sceneId: String, val text: String, val nextSceneId: String, val condition: String, val effects: String)
data class StorySideQuest(val id: String, val chapterId: String, val title: String, val condition: String, val text: String, val objective: String, val effects: String)
data class StoryEnding(val id: String, val sceneId: String, val title: String, val condition: String, val text: String)

object StoryParser { fun parse(text: String): Story }   // erro com número da linha

data class StoryCharacter(val name: String, val race: String, val clazz: String,
                          val profession: String, val homeKingdom: String, val alignment: String)
@Serializable data class StoryState(val storyId: String, val seed: Long, val sceneId: String,
    val flags: Set<String> = emptySet(), val choicesMade: List<String> = emptyList(),
    val sideQuestsDone: Set<String> = emptySet(), val knownMaps: Set<String> = emptySet(),
    val items: Set<String> = emptySet(), val reputation: Map<String, Int> = emptyMap(),
    val knowledge: Set<String> = emptySet(), val xp: Int = 0, val gold: Int = 0,
    val endingId: String? = null, val slots: Map<String, String> = emptyMap())
// nível derivado do XP pela curva real (Commands/LevelCurve existente — reaproveitar, não duplicar)

object StoryEngine {
    fun draw(stories: List<Story>, filter: String, character: StoryCharacter, seed: Long): StoryState // sorteio secreto
    fun currentScene(story: Story, state: StoryState): StoryScene
    fun sceneText(story: Story, state: StoryState, character: StoryCharacter): String  // variantes + slots
    fun availableChoices(story: Story, state: StoryState, character: StoryCharacter): List<StoryChoice>
    fun choose(story: Story, state: StoryState, character: StoryCharacter, choiceId: String): StoryState
    fun availableSideQuests(story: Story, state: StoryState, character: StoryCharacter): List<StorySideQuest>
    fun completeSideQuest(story: Story, state: StoryState, character: StoryCharacter, sideQuestId: String): StoryState
    fun level(state: StoryState): Int
}
```

Monitores (`StoryMonitors.kt`): `StoryGraphValidator.validate(story): List<String>` (problemas;
vazio = íntegro), `StorySimulator.run(story, character, seed, policy): StorySimulationResult`
(personagem atravessa até um final escolhendo por política/semente, fazendo secundárias
disponíveis com probabilidade da política; resultado com final, nível, XP, capítulos, escolhas,
secundárias feitas, chamadas de API = 0 por construção — o simulador não tem provedor nenhum),
`StoryConsistencyAudit.audit(story, knownPlaceIds, knownNpcIds, knownFactionIds): List<String>`.

## Regras de autoria

- Conteúdo 100% original em Mythralis; lugares/NPCs/facções pelos IDs reais dos dados
  (`rules/src/main/resources/mundos/mythralis/`). Novo só via `npc_novo`/`local_novo`.
- Sem casas/grade: combate é encontro e posição é referência de cena (perto, cobertura, ponte),
  nunca contagem de quadrados nem limite de alcance por casa.
- Área desconhecida fica escura: cena em lugar sem `mapa:` conhecido não revela nome/saídas na
  narração-base até o personagem conseguir o mapa no mundo (cenas `mapa` fazem isso acontecer).
- Narração-base em português, tom de livro; variante por gatilho onde a raça/classe/reino muda
  a cena de verdade — não encher linguiça repetida.

## Correção de desenho (Alexandre, 2026-12-15 15:49): secundária é do MUNDO, não da campanha

Missões secundárias pertencem a Mythralis (mundo vivo), não a nenhuma campanha. A campanha só
autora a missão PRINCIPAL e carrega gatilhos que referenciam as secundárias do mundo
(condição `secundaria:<id>`, reputação/item/mapa que uma secundária concede, atalho destravado).
Nenhuma secundária exclusiva embutida no arquivo da história: a linha `secundaria|` do formato
acima fica **deprecada para histórias** e passa a viver no banco do mundo.

### Banco de secundárias do mundo

- Dados: `rules/src/main/resources/mundos/mythralis/secundarias.txt` (um catálogo do mundo;
  outro mundo futuro = outro arquivo, mesmo formato).
- Linha: `secundaria|id|categoria|local_id|titulo|condicao|texto|objetivo|efeitos|repetivel|evento_vivo`
  - `categoria`: `dinheiro`, `habilidade`, `item`, `reputacao`, `exploracao`, `ajuda`, `caca`, `oficio`
  - `local_id`: cidade/lugar real onde o quadro oferece (city.* dos dados)
  - `condicao`: mesma DSL de gatilhos (nível, classe, profissão, reputação, mapa…)
  - `efeitos`: mesma DSL de efeitos; recompensa calibrada por faixa de nível do pré-requisito
  - `repetivel`: `nao`, `sim` (com retorno decrescente documentado) ou `cooldown:<dias>`
  - `evento_vivo`: id de evento do mundo que abre a secundária (vazio = sempre que pré-requisitos valem);
    prefixo `!` = evento fecha a secundária. Eventos vivos são estado do mundo (relógios/dinâmica
    existentes), passados ao motor como conjunto de ids ativos.
- Quadro na cidade: o motor expõe as disponíveis onde o personagem está, filtradas por
  pré-requisito + evento vivo + já concluídas (respeitando repetibilidade); o personagem escolhe;
  concluir aplica efeitos uma vez e persiste no estado.

### Tipos/API adicionais (contrato)

```kotlin
data class WorldSideQuest(val id: String, val category: String, val placeId: String,
    val title: String, val condition: String, val text: String, val objective: String,
    val effects: String, val repeatable: String, val liveEvent: String)
object WorldSideQuestParser { fun parse(text: String): List<WorldSideQuest> }
// StoryState ganha: val liveEvents: Set<String> = emptySet(),
//                  val sideQuestCompletions: Map<String, Int> = emptyMap()  (id -> vezes concluída; dia entra na fiação futura)
object StoryEngine {
    fun sideQuestBoard(quests: List<WorldSideQuest>, state: StoryState,
                       character: StoryCharacter, placeId: String): List<WorldSideQuest>
    fun completeWorldSideQuest(quests: List<WorldSideQuest>, state: StoryState,
                               character: StoryCharacter, questId: String): StoryState
}
```

Condição nova na DSL: `evento:<id>` (evento vivo ativo). `secundaria:<id>` em gatilho da
principal refere-se a id do banco do mundo.

### Secundárias-âncora (ids fixos que a campanha-modelo referencia; o banco do mundo as contém)

- `sq-reputacao-liga-das-rotas` — reputação com a Liga das Rotas (facção real)
- `sq-exploracao-mapa-do-sul` — conseguir mapa de área do sul (biblioteca/guia)
- `sq-item-forja-de-torvelume` — item forjado em Torvelume
- `sq-habilidade-treino-de-trilha` — treino de habilidade de trilha/sobrevivência
- `sq-dinheiro-escolta-de-caravana` — escolta paga entre cidades
- `sq-ajuda-ervas-de-orvass` — ajuda com ervas/remédios em Orvass
- `sq-caca-batedores-da-neblina` — contrato de caça perto de Brumafunda
- `sq-oficio-reparo-das-pontes` — ofício/reparo em Elarion

## Segundo refino (Alexandre, 2026-12-15 15:51): nada de quadro — cena-gatilho

Secundária não aparece em quadro/lista. Ela nasce numa **cena dentro do mundo**: entrou na
cidade, um senhor barbado no canto da taverna chama o personagem; investigar revela a história
e a oferta; aceitar/recusar/adiar é escolha registrada. Encontro no caminho idem (alguém atrás
do mato pra salvar, recompensa um bônus). Tudo engatilhado dentro do fluxo da principal.

### Ganchos reais de progressão (verificados nas regras, não inventados)

Pacote próprio (`criacao.txt` + `Commands.kt`):
- **Todo nível:** +1 ponto de status e +1 ponto de habilidade (`pontos_status_por_nivel=1`,
  `pontos_habilidade_por_nivel=1`). Não há gancho exclusivo do nível 7 — o gancho é o ponto
  novo a cada nível: cena de treino/mestre aparece quando há ponto pra investir/aprender.
- **Níveis múltiplos de 5 (5, 10, 15, 20, 25, 30): prova de perícia** — única forma de perícia
  ganhar ponto (`nivel_missao_pericia=5`, `AdvanceSkillByTrial`); quest comum NÃO dá ponto de
  perícia. É o gancho narrativo perfeito: a cena-gatilho de habilidade nas faixas 4–5, 9–10, …
  é a prova chegando pelo mundo (velho da taverna, mestre, rival), e a recompensa é o ponto
  pelo caminho que a regra manda — nunca atalho.
- Slots de magia e níveis-chave de perícia existem no motor mas estão **vazios** no pacote
  próprio (`niveis_slot_magia`/`niveis_chave_pericia` ausentes) — não amarrar gatilho neles.

### Cena de apresentação no banco do mundo

Cada secundária ganha campos de apresentação (linha continua uma só; campos novos no fim):

```
secundaria|id|categoria|local_id|titulo|condicao|texto|objetivo|efeitos|repetivel|evento_vivo|arquetipo|lugar_gatilho|fala_abertura|historia_oferta|gancho
```

- `arquetipo`: quem apresenta (velho-barbado-taverna, ferreiro, viuva, guarda, mercador,
  crianca, peregrino, cacador-ferido, bibliotecaria, capitao…) — nome/aparência por slots
  sorteados com semente (`{npc_nome}`, `{npc_aparencia}`), nunca o mesmo velho em toda cidade.
- `lugar_gatilho`: onde dispara (taverna, portao, mercado, estrada, mato, ponte, ruina,
  biblioteca, forja, cais, praca, estrada-noite…).
- `fala_abertura`: o chamado curto ("Você vai? …" — o gancho de curiosidade).
- `historia_oferta`: o que ele conta ao investigar + oferta clara (objetivo e recompensa ditos
  na cena, sem número de bastidor além do que o personagem saberia).
- `gancho`: `nenhum`, `ponto-habilidade` (dispara com ponto novo/nível recente),
  `prova-pericia` (faixa dos múltiplos de 5), `encontro-aleatorio`, `evento-vivo`, `principal`
  (referenciada por gatilho da campanha).

### Disparo, escolha e frequência

- Disparo combina: lugar atual + condição (nível/faixa, classe, raça, profissão, reputação,
  mapa, evento vivo) + capítulo da principal quando referenciada + aleatoriedade com semente.
- **Cooldown anti-spam:** no máximo 1 cena-gatilho de secundária por chegada a lugar novo e
  teto por capítulo (calibrar na simulação; encontro aleatório é tempero). Estado guarda
  última cena-gatilho (lugar/capítulo) e recusadas/adiadas.
- Escolhas da cena: **aceitar** (entra ativa no estado), **recusar** (registra; pode fechar
  pra sempre ou esfriar reputação quando o texto disser), **adiar** (volta depois; pode
  expirar se o evento vivo passar). Concluir aplica efeitos uma vez.
- API do motor (substitui o "quadro"): `triggerScene(quests, state, character, placeId,
  chapterId): WorldSideQuest?` devolve no máximo uma cena-gatilho elegível (sorteio por
  semente entre elegíveis, respeitando cooldown), `acceptSideQuest`, `refuseSideQuest`,
  `postponeSideQuest`, `completeWorldSideQuest`. `sideQuestBoard` fica deprecado/removido —
  nada de lista de missões na cara do jogador.
- Estado ganha: `activeSideQuests: Set<String>`, `refusedSideQuests: Set<String>`,
  `postponedSideQuests: Set<String>`, `lastTriggerPlaceId: String?`,
  `lastTriggerChapterId: String?`.

## Terceiro refino (Alexandre, 2026-12-15 15:54): a LLM brilha dentro da cena-gatilho

Dentro de cada cena-gatilho, o **mini-LLM local improvisa na hora** — narração, fala do NPC,
clima do lugar, reação à raça/classe/escolha do jogador. O motor entrega um **pacote fechado**
e mantém fato, objetivo, recompensa e estado; a LLM só veste a cena. Sem modelo instalado,
com demora ou saída incoerente, cai no **texto-base autorado** sem travar o jogo. Nunca API.

### Pacote fechado da cena (motor → improvisador)

```kotlin
data class ScenePacket(
    val questId: String, val archetype: String, val npcName: String, val npcAppearance: String,
    val placeId: String, val triggerPlace: String,          // taverna, estrada, mato…
    val openingLine: String, val offerStory: String,        // texto-base autorado (fallback)
    val objective: String, val rewardSummary: String,       // o que a oferta promete, em palavras do mundo
    val characterName: String, val race: String, val clazz: String,
    val profession: String, val level: Int, val homeKingdom: String,
    val knownPlaceIds: Set<String>,                          // só isto pode ser nomeado
    val forbidden: List<String>,                             // o que NÃO pode mudar/vazar
)
interface SceneImproviser { fun improvise(packet: ScenePacket): String? }  // null = usa texto-base
```

- `forbidden` é montado pelo motor e inclui sempre: não alterar objetivo nem recompensa, não
  prometer item/ouro/XP fora do pacote, não nomear lugar fora de `knownPlaceIds` (área escura
  continua escura), não decidir aceite/recusa pelo jogador, não inventar NPC com poder de
  mudar estado. O prompt Lite do mini-LLM recebe o pacote e essas travas; saída é só texto de
  cena (narração + fala), sem JSON de proposta — estado muda só pelas escolhas do jogador
  validadas pelo motor (`accept/refuse/postpone/complete`).
- **Validador da improvisação** (`StoryMonitors`): confere a saída contra o pacote — rejeita
  (e cai no texto-base) se nomear lugar desconhecido, prometer recompensa diferente da do
  pacote (números de ouro/XP divergentes), ou vier vazia/gigante. Rejeição é silenciosa pro
  jogador: ele vê o texto-base, o jogo não trava.
- **Fallback honesto:** sem GGUF instalado, timeout ou validação reprovada → texto-base
  autorado da cena (`fala_abertura` + `historia_oferta` com slots). O texto-base precisa ser
  bom sozinho; improvisação é brilho, não muleta.
- **Simulação com e sem mini-LLM:** mock determinístico do improvisador (na VM o modelo real
  não roda) prova o mesmo estado final nos dois caminhos e contador de API em zero. Medição
  de qualidade/velocidade do modelo real fica pro aparelho, registrada como pendência.
- Relatório mostra a mesma cena-gatilho em duas versões: texto-base e improvisada (mock
  rotulado como mock se o modelo real não rodar aqui — nunca fingir saída de modelo).

### Cartão de cena mínimo (Alexandre, 2026-12-15 15:55)

"A mini LLM não precisa de contexto, não precisa seguir lógica grande." O pacote é um cartão
de cena mínimo e **sem estado**: quem/onde/tom/objetivo em poucas linhas, sem histórico da
campanha, sem lógica de progressão, sem inventário inteiro, sem capítulos anteriores. Quem
lembra e decide é o motor; o modelo improvisa aquela cena e esquece. Prompt curto = resposta
rápida e modelo pequeno viável no Redmi. Meta: cartão renderizado ≤ ~600 caracteres além do
system Lite; o tamanho real medido entra no relatório da campanha-modelo.
