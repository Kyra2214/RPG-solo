# Plano — Perfil do personagem em tudo (raça, sub-raça, híbrido, classe, profissão, vantagens)

> **Anexo do plano único.** Estado, ordem e pendências ficam em PLANO_RPG_SOLO.md, seção 9. Este arquivo guarda a especificação e as decisões deste tema. Criado em 26/11/2026. PF-00 a PF-06 concluídos em código (PF-03 parcial); PF-07.1.1 a PF-07.4.2 concluídos (8/8); PF-08.1.1 a PF-08.3.1 concluídos (3/3) em 27/11/2026. Próximo: PF-09, combate e habilidades. Testes escritos e reservados à validação final.

> **Assunções do PF-01:** raça, sub-raça, híbrido e profissão vêm das escolhas editoriais da ficha (não do loadout da árvore de habilidades); as classes seguem `heroClassIds()`; escolhas inválidas no catálogo mantêm os rótulos mas zeram `efeitos` (mesmo critério de `selectedCatalogBonuses`); `tags` e `ganchos` ficam vazios até o PF-02; o perfil não tem consumidor de jogo (PF-03 a PF-05).
>
> **Feito no PF-02 (não compilado):** `rules/.../sistema-proprio/perfil-editorial.json` (gerado por `tools/gerar_perfil_editorial.py`; status `proposto`): 23 subgrupos e 10 categorias de profissão, 15 subgrupos e 6 categorias de classe, 12 subgrupos de raça (só tags, `semGancho` explícito), exceção por id para `ferreiro`, 28 grupos de vantagens derivados de `tracos.txt` e 44 seções que não são entrada do catálogo registradas em `gruposSemEntrada` (nunca adivinhadas). `app/ui/PerfilEditorial.kt` carrega a tabela e traz o validador `problemas()`; `PerfilDoCatalogo` preenche `tags`, `ganchos`, `cenarios` e `botoes` do perfil (ofício primeiro, depois as classes). Testes `PerfilEditorialTest`, `PerfilDoCatalogoTest` e `PerfilPersonagemTest` escritos, não executados. > **Feito no PF-03 (não compilado):** `OpeningScene.draft(..., perfil)` e `SceneOptions.forFacts(f, perfilBotao)`: se o NOME do lugar inicial, por palavra inteira e sem acento, contiver uma palavra do cenário (`lugaresPorCenario` do JSON, 24 cenários), o gancho do perfil (com `{oficio}`/`{papel}` preenchido) entra no primeiro parágrafo e o botão da ficha entra nas opções (até 8 palavras; o corte de `MAX_SUGGESTIONS` = 4 pode tirar "Esperar e ouvir"). Sem correspondência, a abertura é idêntica à de antes. `PerfilCenario` faz a correspondência; `PerfilGancho` unifica gancho, cenário e botão numa lista só (corrige o risco de desalinhamento do PF-02). Testes: `AberturaPerfilTest`, ajustes em `PerfilPersonagemTest`, `PerfilDoCatalogoTest`, `PerfilEditorialTest`.
>
> **PF-03, pendente (registrado):** (1) mover a abertura para o lugar do cenário ou usar a cidade quando o mundo não tiver o lugar exige evento de movimento e decisão do autor, e foi deixado de fora para não criar nem mover estado; (2) NPC presente puxar o gancho depende do dado real de quem está no lugar inicial (§5 item 4); (3) gravar o fato de gancho não foi feito (sem API de fato validada para a abertura); (4) a correspondência por nome de lugar depende de o mundo usar essas palavras nos nomes (Mythralis e reinos não foram conferidos).
>
> **Feito no PF-04 (não compilado):** `ai/PerfilNarrador.kt` formata o perfil como seção de contexto do narrador, só com rótulos (nomes), sem números, ids, efeitos, tags nem ganchos. **Lite:** teto fixo `LITE_TETO_TOKENS = 40` (cabeçalho incluído, contado por `TokenEstimator.estimateLocal`); entra por prioridade (até 2 origens, 1 classe, 1 ofício, 1 marca) e para no primeiro trecho que estoura; se nem o primeiro cabe, sem seção. **API:** até 6 itens por grupo (origem, classe, ofício, vantagens, desvantagens, marcas) e a cidade escolhida pelo jogador; sem teto de tokens. A seção diz que não é regra nem bônus. `ContextInput.perfil` (primeira das seções opcionais: o orçamento ainda pode cortá-la), `PlayInput.perfil` (resolvido por jogada em `openScene`, `submit` e `rollPending`), `GameLoop` formata conforme o narrador da vez. O pedido de reescrita da abertura (`OpeningScene.rewritePrompt(draft, perfil)`) ganha uma frase com ofício, origem e classe principais, só para o tom. Perfil vazio: contexto e pedido idênticos aos de antes. Teste: `PerfilNarradorTest` (escrito, não executado). **Suposições:** teto de 40 e 6 itens por grupo são as propostas do §5 item 3 (ajustáveis, aguardam o autor); a procedência entra só pela cidade (tipo e reino são ids internos); o narrador de API não usa o rascunho da abertura, então o perfil chega a ele só pela seção de contexto; a ficha (`characterChoicesForAi`) continua enviando a lore como antes, e a seção de perfil não a substitui. **Pendente (registrado):** medir o custo real em tokens no modelo local calibrado e a qualidade do tom com o modelo real (validação final); jogadas sintéticas locais (disputa, poder, traço, sobrevivência) não narram pelo contexto e ficam sem perfil.
>
> **Feito no PF-05 (não compilado):** `ai/PerfilOpcoes.kt`. **Opções de ação:** `SceneOptions.forScene(..., perfil)` inclui o botão da tabela editorial só se o lugar atual JÁ existe com o tipo do cenário (mesma correspondência por nome do PF-03); `PlayController.engineOptions` passa o perfil (narradores local e de frases-modelo; o de API segue dando as próprias `suggestions`, e recebe a ação da cena como linha na seção de perfil, "inclua só se couber"). **Menu de testes (narrador de API):** quando há menu, `GameLoop` acrescenta os escopos de bônus que o perfil já favorece (efeitos do catálogo com bônus positivo, do maior ao menor, até 5, sem repetir) para o campo `skill` do pedido de teste, com a instrução de não citar ids nem números; o motor continua sendo quem aplica o bônus (`adjustCheck`), nada de balanceamento muda. Teste: `PerfilOpcoesTest` (escrito, não executado). **Suposições:** escopos são ids internos e não aparecem ao jogador; limite de 5 é proposta; o Lite não recebe a seção de testes (o esquema Lite não pede testes). **Pendente (registrado):** o mestre escolher ou não o escopo depende do modelo (conferir em jogo real na validação final); opções por NPC presente e por teste pedido dependem do dado real de NPC no lugar (§5 item 4); `forFacts` ainda corta a quinta opção ("Esperar e ouvir") pelo teto de 4 sugestões.
>
> **Feito no PF-06 (não compilado):** `CharacterCreationCatalog.originLabel(source)` devolve "Raça: Anão", "Sub-raça: …", "Híbrido: …", "Classe: …", "Profissão: …", "Maldição: …", "Vertente: …" ou "Mestiço (teto)" a partir da origem `idDaEntrada/origem` do efeito; entrada desconhecida devolve o texto original. `AppModel.selectedCatalogBonuses` passa a usar o rótulo em `ExternalBonus.source`, então o cartão de rolagem (`RulePackage.adjustCheck` e `GameLoop`, "· efeitos: Raça: Anão (atletismo +1)") mostra a origem legível. A identidade do efeito (`effectId`) não mudou: deduplicação, teto do mestiço e balanceamento intactos. Teste `CoberturaEscoposTest` (escrito, não executado): todo escopo declarado no catálogo precisa ter consumidor no pacote `sistema-proprio` (teste, atributo, perícia), todo escopo aplicado mostra a origem no cartão e o rótulo usa categoria e nome. **Assunção:** o catálogo atual declara 16 escopos distintos (o plano dizia 17; contagem conferida no JSON por categoria: raças, sub-raças, híbridos, classes e profissões); o teste não fixa o número, falha por escopo sem consumidor. **Pendente (registrado):** executar o teste e conferir o cartão em aparelho; maldições têm origem própria ("Maldição: nome") e não passam por este rótulo; escopos de combate (`ataque`, `dano`, `defesa`) não aparecem no catálogo de criação e seguem cobertos por `validateEffectScopes`.
>
> Pendência do autor: revisar os textos propostos; primeiro lote da meta (ferreiro, caçador, curandeiro, mercador, soldado, ladino) está coberto por subgrupo; só o ferreiro tem exceção por id.

## 1. Objetivo

Hoje as escolhas da criação (50 raças, 50 sub-raças, 20 híbridos, 50 classes, 104 profissões e as vantagens da ficha) pesam em poucos lugares: os `mechanicalEffects` viram bônus de teste (16 escopos no catálogo, `catalogBonuses`, `wearerClassIds`) e a lore vai ao mestre por `characterChoicesForAi`, sempre como texto que "nunca vira regra". O resto do jogo (abertura, opções de ação, NPCs, missões, lojas, rumores, mundo) trata todo personagem igual.

Meta: **um único resolvedor de perfil**, usado por todos os sistemas, para que dois personagens diferentes vivam histórias diferentes desde a primeira cena (exemplo: vantagem de ferreiro → abertura na ferraria, com um NPC procurando um aventureiro).

## 2. Princípios (não negociáveis)

1. **O motor decide, o texto só descreve (D4).** Perfil nunca concede bônus por texto; só os `mechanicalEffects` já declarados valem como regra.
2. **Sem inferência por palavra solta.** Gancho, cenário e tag vêm de uma tabela editorial por id, nunca de procurar "ferreiro" na lore. Id sem entrada na tabela = sem gancho (nunca adivinhado).
3. **Só rótulos para o narrador:** nomes e ofícios; nada de números, atributos, vida nem segredos. Respeita a regra de imersão do mestre.
4. **Só o que existe:** o motor não cria lugar, NPC nem passado novo; usa o que está no estado e no mundo. Sem correspondência, cai no comportamento de hoje.
5. **Determinístico:** a escolha de ganchos depende só da semente, da posição no log e do perfil.
6. **Cabe no orçamento Lite:** o perfil na jogada do modelo local tem teto fixo (alvo ≈ 40 tokens), só com o que importa para a cena.
7. **Política de efeitos mantida:** `effectId` distintos acumulam, o mesmo é aplicado uma vez, mestiços respeitam o teto (`MIXED_SCOPE_CAP`). Este plano não muda balanceamento.

## 3. Arquitetura

- **`PerfilPersonagem`** (resolvido uma vez por jogada, sem efeitos): `origens` (raça, sub-raça, híbrido), `papeis` (classes), `oficios` (profissões), `vantagens` (ids da ficha), `tags` (da tabela editorial), `efeitos` (scope, bônus, origem) e `ganchos` (frases-modelo com marcadores).
- **Onde mora (decidido no PF-00):** o catálogo está no módulo `app`, que `ai` não enxerga. Tipos e interface (`PerfilPersonagem`, `PerfilFonte`) ficam no `ai`; o `AppModel` injeta a fonte, no mesmo padrão de `sceneNpcIds` e `openingNpcIds`.
- **Tabela editorial** (`docs/catalogo/`, JSON), definida pela taxonomia (PF-00, achados 1 e 2): por **subgrupo/categoria** de `taxonomia-criacao.json` → `tags`, `cenario` (tipo de lugar), `gancho` (frase-modelo), `botao` (opção de ação), com exceção por id quando necessário (ex.: `ferreiro`); mais a tabela `grupo → ids de vantagem/desvantagem` derivada das seções de `tracos.txt`. Validada por teste no estilo `:world:validarAutoria` (cobertura contra a taxonomia).
- **Resolvedor de relevância:** dado a cena (lugar, NPC, teste pedido), escolhe no máximo 2 ganchos do perfil. Os demais ficam de fora.

## 4. Fases (do mais simples ao mais complexo)

| ID | Entrega | Depende de |
|---|---|---|
| PF-00 ✅ | **Auditoria de consumo:** matriz entrada × sistema (abertura, narrador, opções, testes, NPC, missão, loja, rumor, mundo, combate) dizendo onde cada uma das 274 entradas pesa hoje. Só leitura e relatório. | — |
| PF-01 ✅ | `PerfilPersonagem` + fonte injetada pelo `AppModel` (sem consumidores novos). Testes: ficha vazia, sem pacote, mestiço, vários classes. **Feito em código (não compilado)**: `ai/PerfilPersonagem.kt` (`PerfilItem`, `PerfilEfeito`, `PerfilProcedencia`, `PerfilPersonagem.montar`, `PerfilFonte`), `app/ui/PerfilDoCatalogo.kt`, `PlayController(perfil)`/`perfilAtual()`, `AppModel.perfilPersonagem()`; testes `PerfilPersonagemTest` e `PerfilDoCatalogoTest` escritos, não executados. | PF-00 |
| PF-02 ✅ (código; conteúdo `proposto`) | Tabela editorial e validador. Primeiro lote: ofícios mais comuns (ferreiro, caçador, curandeiro, mercador, soldado, ladino) e uma regra genérica por categoria. Cobertura meta: 100% das entradas com tag ou marca explícita "sem gancho". | PF-01 |
| PF-03 ✅ (parcial: ver nota) | **Abertura pelo perfil:** ofício → cenário (se o mundo tem o lugar; senão a cidade, com o personagem no ofício), NPC presente puxa o gancho, botão da ficha, fato de gancho gravado. Reaproveita `OpeningScene` e `SceneOptions`. | PF-02 |
| PF-04 ✅ | **Narrador:** perfil enxuto no contexto (Lite com teto de tokens; API com mais detalhe) e no pedido de reescrita da abertura. **Feito em código (não compilado):** ver nota "Feito no PF-04" acima. | PF-01 |
| PF-05 ✅ | **Opções de ação** por perfil e por cena (`SceneOptions`), e **menu de testes**: o mestre oferece o teste com o escopo que o perfil favorece. **Feito em código (não compilado):** ver nota "Feito no PF-05" acima. | PF-02 |
| PF-06 ✅ (código) | **Cobertura mecânica:** teste que falha se algum dos 17 escopos não tiver consumidor; cartão de rolagem mostra a origem do bônus ("Raça: Anão"). | PF-01 |
| PF-07 | **NPCs e economia**, dividido em PF-07.1 a PF-07.4 (§4.1): dados estruturados, economia, interações sociais e rumores fundamentados. **PF-07.1.1 a PF-07.4.2 concluídos em código (8/8); testes escritos e reservados à validação final.** | PF-02 |
| PF-08 | **Missões e mundo:** **PF-08.1.1 a PF-08.3.1 concluídos em código (3/3)**: `request_quest` usa gancho editorial validado pelo perfil/local; `InstanciacaoCena` recebe `PerfilCena`; NPCs e facções são priorizados por profissão/papel explícitos, e a cena expõe esses dados ao mestre. | PF-02, PF-07 |
| PF-09 | **Combate e habilidades:** conferir que classe e árvore de habilidades já ligadas (`wearerClassIds`, `SkillTrees`) valem também no combate unificado e nos companheiros. | PF-06 |
| PF-10 | **Memória longa:** legado, memorial, lendas e NPCs recorrentes passam a citar origem e ofício do herói. | PF-01 |
| PF-11 | Testes E2E, CI e conferência em aparelho (Lite real, 360 dp). | todas |

Ordem recomendada: PF-00, PF-01, PF-02, PF-03 (primeiro resultado visível), depois PF-04 a PF-06 em paralelo e por fim PF-07 a PF-11. PF-07 segue a ordem interna estrita da §4.1; cada módulo será implementado, testado e publicado separadamente antes do próximo.

## 4.1. PF-07 — NPCs, economia, relações sociais e rumores

**Decisão do autor (2026-11-27):** seguir a integração completa (opção B), mas sem preencher lacunas com conteúdo inventado. Não criar NPCs, vendedores, estoques, lojas, estabelecimentos, rumores-canon ou serviços. Usar somente entidades, locais, conhecimento, itens e regras já existentes ou explicitamente definidos em dados editoriais/pacote. Preservar campanhas e dados antigos. Regras mecânicas ficam no motor e em tabelas explícitas; sugestões narrativas ficam separadas e nunca concedem bônus nem viram fatos. PF-07 termina apenas quando cada módulo tiver testes de validade e suas pendências remanescentes estiverem declaradas.

| Módulo | Escopo | Pronto quando |
|---|---|---|
| **PF-07.1 — Modelo de dados compatível** | **7.1.1 Identidade estruturada de NPC:** campos opcionais e serializáveis para origem, papel/ofício e conhecimento público/privado; não inferir esses dados do nome, conceito ou prosa. **7.1.2 Comércio vinculado ao mundo:** vendedor referencia NPC existente; mercado referencia lugar já existente; ofertas/serviços referenciam item, receita ou ação real do pacote; estoque, se houver, é dado explícito. Defaults e leituras de versões antigas não atribuem dados ausentes. | **7.1.1 e 7.1.2 em código:** modelos/eventos comerciais com defaults vazios; validação no motor para local, NPC, vendedor, item, estoque e vínculo exclusivo do serviço; `RulePackage.engineConfig()` fornece somente IDs de itens, receitas e ações mecânicas suportadas declaradas no pacote. Estoque nulo permanece desconhecido. Testes de compatibilidade, round-trip e rejeições escritos, não executados. Próximo: **7.2.1**. |
| **PF-07.2 — Integração econômica** | **7.2.1 Ofertas e preços:** resolver somente catálogo/estoque explicitamente associado a vendedor e local existentes; exibir o preço efetivo e cobrar exatamente o mesmo preço, com compra atômica e composição definida com descontos mecânicos existentes. **7.2.2 Serviços:** oferecer reparo (incluindo ferreiro) ou outro serviço somente se estiver declarado para vendedor existente e houver operação mecânica real no pacote/motor; custo e recursos validados e cobrados atomicamente. | Testes cobrem ofertas válidas e inválidas, vendedor/local/item/serviço inexistente, saldo/estoque insuficiente, preço inválido, exibição igual à cobrança e rollback sem alteração parcial; sem vendedor/mercado definido, a loja atual não ganha ofertas inventadas. |
| **PF-07.3 — Interações sociais** | **7.3.1 Reação inicial:** tabela explícita por IDs de origem/papel/ofício do herói e identidade estruturada do NPC; resolver apenas para NPC vivo e presente, levando em conta local, relação já registrada, conhecimento e contexto. **7.3.2 Aplicação:** o motor decide e persiste qualquer mudança mecânica de relação, com direção, limites e idempotência explícitos; a orientação de interpretação ao narrador é canal separado e não pode aplicar números/efeitos. Sem correspondência, mantém comportamento neutro atual. | Testes provam determinismo, contextualidade, idempotência, neutralidade para dados ausentes/antigos, respeito à relação prévia e ausência de mutação mecânica pelo texto narrativo. |
| **PF-07.4 — Rumores fundamentados** | **7.4.1 Fontes e seleção:** selecionar apenas fatos/conhecimento atribuídos a NPC existente e/ou informação existente no local, compatíveis com a profissão, localização e conhecimento da fonte; ausência de fonte produz lista vazia. **7.4.2 Circulação e apresentação:** persistir/circular somente rumor com proveniência e canal definidos; rumor continua rumor (não fato), não revela conhecimento privado não descoberto e não cria pessoas, locais, serviços ou acontecimentos. A IA pode, quando usada, apenas redigir/parafrasear fatos permitidos; nunca inventar a fonte ou converter possibilidade em canon. | Testes cobrem coerência profissão-local-fonte, proveniência, determinismo, limites de divulgação, campanhas antigas e ausência de fatos-fonte; nenhum rumor inválido é iniciado, propagado ou apresentado como verdadeiro. |

**Restrições transversais e validação:** (1) mudança de esquema/evento tem defaults e migração/replay testados com dados antigos; (2) testes de integração asseguram que perfil narrativo não altera relações, preços ou inventário; (3) testes de economia impedem ofertas, preços e serviços sem referência válida; (4) cada módulo declara em `RESUME_SESSION.md` o que não pôde ser concluído; (5) ordem e entrega: 7.1.1 → 7.1.2 → 7.2.1 → 7.2.2 → 7.3.1 → 7.3.2 → 7.4.1 → 7.4.2; um módulo por vez, commit e push para `main` somente ao término de cada módulo.

**PF-07.1.1 (27/11/2026):** `NpcStructuredIdentity` guarda IDs explícitos de origem, papel e profissão e marcações públicas independentes, todas falsas por padrão; `NpcKnowledgeReference` guarda apenas chave para `GameState.facts`, visibilidade explícita (privada por padrão) e contexto opcional de local já existente. Os campos foram anexados a `NpcDossier` com defaults, sem alterar os construtores antigos nem inferir dados de `identity`, nome ou conceito. `Codec` usa Kotlin serialization com defaults e `ignoreUnknownKeys`, portanto os eventos antigos sem os novos campos decodificam com valores vazios. `SetNpcDossier` recusa campos malformados, IDs de local/fato órfãos e fatos repetidos. Testes foram escritos em `NpcTest`, não executados por política de validação final. Limite conhecido: o módulo `engine` não tem acesso aos catálogos do `app`/`rules`; a existência dos IDs editoriais de origem/papel/profissão não pode ser comprovada aqui e deve ser validada no consumidor antes de usá-los mecanicamente. Ainda não há integração de UI, narração, economia ou interação social; isso permanece nos módulos seguintes.

**PF-07.1.2 (27/11/2026):** `GameState` recebe mapas comerciais opcionais de mercados, vendedores, ofertas e serviços; os eventos são append-only e os campos novos de `GameState`/`EngineConfig` têm defaults vazios para campanhas antigas. Mercado só pode apontar a local existente; vendedor só a entidade NPC existente e mercado registrado; oferta exige vendedor e item do pacote ativo e estoque explícito não negativo (nulo significa desconhecido, não autorização de venda). Serviço precisa indicar exatamente uma receita declarada ou uma ação explicitamente suportada para um item declarado. `RulePackage.engineConfig()` mapeia itens, receitas e ações suportadas existentes sem criar conteúdo, e o `engine` continua sem depender de `rules`. Testes em `engine/TradeTest.kt` e `rules/TradePackageTest.kt` cobrem referências válidas/inválidas, estoque desconhecido/zero/negativo, ações/receitas inexistentes, round-trip e defaults antigos; escritos, não executados para a validação final. Limites: preço, cobrança, compra/venda, baixa de estoque e execução de serviços ainda não existem; ficam para PF-07.2.1 e PF-07.2.2. Sem integração de UI ou novos NPCs/mercados/ofertas por padrão.

## 5. Decisões em aberto (do autor)

1. **Quem escreve a tabela editorial?** Com a taxonomia são 23 subgrupos de profissão, 10 categorias e 6 de classe (não 274). Proposta: primeiro lote por mim, com revisão do autor.
2. **Traços descritivos de classes e profissões** (2 competências e 2 traços por entrada): seguem sem bônus. Podem alimentar só ganchos e botões, nunca regra.
3. **Teto de tokens do perfil no Lite** (proposta: 40) e quantos ganchos por cena (proposta: 2).
4. **NPC presente na abertura:** hoje é aproximação (NPCs vivos criados pela cena inicial). Falta o dado real de quem está no lugar inicial (necessário para o PF-03).

## 6. Riscos

- Tabela editorial grande e desigual: sem cobertura total, personagens ficam "genéricos"; por isso a meta de 100% com marca explícita.
- Inflar o contexto do modelo local: mitigado pelo teto e pela relevância por cena.
- Ganchos que contradizem o estado (ex.: ferraria que não existe): mitigado pelo princípio 4 e pelo `CanonGuard`.
- Efeito percebido como bônus escondido: mitigado pela origem visível no cartão de rolagem (PF-06).


### PF-07.2.1 concluído em código (27/11/2026)

- `TradeOffer.remainingStock` representa o estoque atual e usa `initialStock` como valor inicial/default compatível. `null` continua significando estoque desconhecido e não é comprável.
- `DecreaseTradeOfferStock` valida existência da oferta, estoque conhecido, quantidade, valor esperado e disponibilidade; `TradeOfferStockChanged` registra a baixa no log event-sourced.
- `InventoryActions.npcShopView()` filtra ofertas pelo mercado do local atual, NPC vendedor existente e vivo, item com preço declarado no pacote e estoque conhecido/positivo. Não cria vendedor, local, oferta ou item.
- `InventoryActions.buyNpcOffer()` calcula o mesmo preço descontado que deve ser apresentado e aplica pagamento, entrega e decremento de estoque num único `executeAll`, aproveitando o rollback atômico do motor.
- `AppModel` expõe `npcShopView()`/`buyNpcOffer()` e `PlayScreen` apresenta `NpcShopPanel` na aba de inventário, sem alterar a loja global do pacote.
- Estado: código publicado; testes escritos para decremento, rollback transacional, compatibilidade de oferta legada e cotação determinística com desconto; **não executar build/testes antes da implementação integral do roadmap**. Pendências de validação final: executar os testes escritos e conferir em aparelho o painel, a cobrança e o decode de campanhas legadas. Próximo submódulo: PF-07.2.2, serviços e reparos.


### PF-07.2.2 concluído em código (27/11/2026)

- `TradeService.price` guarda custo explícito na moeda base do pacote; ausência mantém compatibilidade de leitura, mas serviço legado sem preço não é executável. O registro recusa preço nulo/negativo.
- `EngineConfig.tradeRepairRecipeIds` separa receitas `REPAIR` das demais. O motor não aceita receita de criação/preparo como serviço de reparo; preço nulo ou negativo também é recusado.
- `InventoryActions.npcServicesView()` expõe somente serviços de reparo ligados a vendedor, NPC vivo, mercado do local atual e receita real que o NPC atende. `useNpcService()` aplica o desconto comercial, cobra taxa, consome materiais e entrega o resultado numa seção atômica; falha/insuficiência de material estorna o pagamento. Tempo da receita é aplicado dentro da mesma seção.
- `AppModel` e `PlayScreen` exibem o painel de serviços na aba de inventário.
- Testes escritos para preço ausente/negativo, receita não reparável, classificação de receita, desconto e round-trip do custo. Nenhum teste/build executado.
- A execução também aceita serviços baseados nas ações de item explicitamente suportadas pelo pacote (`cura`, `remover-condicao`, `aplicar-condicao`, `encantar`), sem consumir item do jogador. A ação só aparece quando suas pré-condições estão presentes no estado atual; taxa e operação são atômicas. Testes escritos para persistência do custo, validação de preço/tipo de receita e fluxo do motor com sucesso/estorno por falta de material; execução fica para a validação final. Próximo submódulo: PF-07.3.1.


### PF-07.3.1 concluído em código (27/11/2026)

- `NpcDossier.presentPlaceId` registra a presença real confirmada do NPC; `null` não é inferido. O motor valida que o local existe; dados antigos continuam sem presença confirmada.
- `NpcInitialReaction` resolve regras editoriais por IDs exatos de origem, papel e profissão do herói/NPC. O primeiro lote padrão cobre reconhecimento do mesmo ofício para ferreiro, caçador, curandeiro, mercador, soldado e ladino.
- A reação exige NPC vivo, `presentPlaceId` igual ao local atual, identidade estruturada e referência de conhecimento explícita do NPC para o fato do perfil do herói (`hero-origin:<heroId>:<id>`, `hero-role:<heroId>:<id>`, `hero-profession:<heroId>:<id>`). Sem qualquer dado necessário, não há reação nova.
- A relação já registrada muda somente a orientação descritiva (reserva/reconhecimento caloroso), sem gravar pontos. Fatos conhecidos são encaminhados ao mestre com a visibilidade marcada; os privados vêm sinalizados para não revelar.
- `AppModel` inclui no contexto os NPCs vivos explicitamente presentes no local. Testes escritos; execução fica para a validação final.


### PF-07.3.2 concluído em código (27/11/2026)

- `NpcRelationEffects` contém tabela explícita por ofício e interação: saudação profissional, ajuda profissional e ofensa profissional. Cada uma define delta por tom (reconhecimento, caloroso, reserva); o delta final respeita o limite de -100 a 100 do motor.
- `ChangeRelation` altera a relação do NPC com o herói. `RecordNpcSocialInteraction` e `NpcSocialInteractionRecorded` guardam uma chave idempotente, no mesmo `executeAll`; uma segunda tentativa não repete o efeito.
- `AppModel` expõe o executor de interações confirmadas e `NpcSocialPanel` apresenta o cumprimento profissional quando há regra aplicável. A narração não escolhe o gatilho nem o delta; ajuda/ofensa ficam disponíveis ao sistema de jogo por API explícita.
- Valores iniciais (+2/+1/0; +4/+3/+1; -4/-5/-3) são propostas conservadoras e devem ser revistos na bateria de balanceamento final. Testes escritos; não executados.


### PF-07.4.1 concluído em código (27/11/2026)

- `NpcKnowledgeReference.rumorTopicId` associa um fato conhecido a assunto editorial explícito; `null` não é inferido.
- `NpcRumorSelection` exige NPC vivo e presente no local atual, referência de conhecimento `PUBLIC`, fato existente e tópico compatível com profissão (prioridade 3), papel (2), origem (1) ou `local` (0). Ordena por relevância e chave, com limite configurável e teto absoluto 5.
- O seletor não cria nem reescreve rumor: retorna apenas texto de fatos já existentes e conhecidos pelo NPC. Conhecimento privado, de outro local, sem tópico ou sem fato é excluído.
- `AppModel.privateNpcContext` passa candidatos ao mestre como opções, sem apresentá-los automaticamente. Testes escritos; execução fica para a validação final.


### PF-07.4.2 concluído em código (27/11/2026)

- `NpcRumorCirculation` escolhe o rumor elegível mais relevante ainda não ouvido pelo herói. Compartilhar gera `LearnKnowledge(..., believed=true)` e `RecordNpcSocialInteraction` no mesmo lote atômico.
- O jogador solicita o rumor pelo painel da aba de inventário. A interface mostra o texto recebido e o marca explicitamente como não confirmado.
- O sistema não repete rumor já conhecido ou compartilhado pelo mesmo NPC; fatos privados, de outro local ou sem tópico continuam excluídos. O contexto privado da IA informa que candidatos não devem ser revelados espontaneamente.
- Testes escritos para seleção/circulação/idempotência; não executados antes da conclusão do roadmap.

**PF-07 concluído em código:** PF-07.1, PF-07.2, PF-07.3 e PF-07.4 implementados. A validação integrada (compilação, testes e teste em aparelho) permanece deliberadamente para a fase final, conforme Prompt Mestre.


### PF-07.4.2 concluído em código (27/11/2026)

- `NpcRumorCirculation` transforma um candidato público e ainda não conhecido pelo herói em conhecimento acreditado (`believed = true`), sem gravar um novo fato. O texto compartilhado é exatamente o fato já existente; não há geração livre de conteúdo.
- Proveniência persistida: fonte `npc-rumor:conversa:<npcId>` e registro idempotente `RUMOR_SHARED_CONVERSATION`, vinculando NPC, herói, local e chave do fato. O canal é conversa direta com o NPC presente; o mesmo fato não é compartilhado novamente ao mesmo herói.
- A seleção exclui conhecimento privado, fato já conhecido pelo herói, fonte ausente, NPC morto/ausente, outro local e tópico incompatível. O painel `NpcRumorPanel` só permite perguntar quando há candidato elegível; a resposta informa que o rumor não está confirmado.
- `privateNpcContext` instrui o mestre a não apresentar candidatos automaticamente, usar apenas paráfrase fiel e não acrescentar fatos, pessoas, locais, serviços ou acontecimentos. Rumor permanece crença não confirmada, nunca é promovido a fato canônico.
- Testes escritos em `NpcRumorSelectionTest` e `NpcRumorCirculationTest` para seleção, privacidade, local, tópico, ausência de fonte, limite, idempotência, destinatário e persistência como crença. **Não executados**, conforme regra do proprietário. PF-07 completo (8/8); próximo: PF-08.


### PF-08.1.1 concluído em código (27/11/2026)

- `PerfilQuestOffers` disponibiliza o gancho editorial do perfil apenas quando o nome do local atual corresponde ao cenário existente, usando a mesma correspondência determinística do PF-03. O identificador `profileHookId` é derivado do cenário, nome do perfil e texto do gancho.
- `request_quest` aceita `profileHookId` opcional; o prompt fornece o ID exato e proíbe inventar ganchos. O parser valida tipo e tamanho; o app confere o ID contra o perfil e o local atual antes de aceitar e persiste o vínculo em `Quest.profileHookId`.
- Missões gerais continuam permitidas sem `profileHookId`; missões de legado/rival não podem combinar com esse campo. Nenhum local, profissão ou gancho é criado pelo pedido.
- Testes escritos em `PerfilQuestOffersTest`, `ProposalParserTest` e `ChapterTest` para compatibilidade de cenário, parser e persistência/decodificação de campanhas antigas. **Não executados**. Próximo: PF-08.2.1.


### PF-08.2.1 concluído em código (27/11/2026)

- Criado `PerfilCena` no módulo `world`, contendo IDs explícitos de ofícios e papéis do herói. `InstanciacaoCena.cena` recebe o perfil e o preserva em `CenaInstanciavel`; chamadas antigas continuam usando perfil vazio por padrão.
- `AppModel` converte o perfil editorial para `PerfilCena` e o envia tanto ao instanciar uma cidade quanto ao compor o contexto da cena para o mestre. A chave de cache inclui os IDs do perfil para não reutilizar contexto de outro personagem.
- Testes escritos em `ViagemCidadeTest` para preservação do perfil e compatibilidade das chamadas antigas. **Não executados**. Próximo: PF-08.3.1, priorização de NPCs e facções por papel/ofício do líder.


### PF-08.3.1 concluído em código (27/11/2026)

- A seleção de NPCs prioriza entidades vivas da cidade cujo ID de ofício ou papel explícito coincide com `PerfilCena`; preserva governante e demais critérios existentes, sem inferir profissão a partir de cargo ou prosa.
- Facções presentes na cidade são ordenadas primeiro pelas lideranças compatíveis com o perfil, depois pelas lideranças já selecionadas. Empates preservam a ordem canônica do molde. Nenhuma facção ou NPC é criado.
- O contexto de NPC expõe ofício e papéis existentes; a descrição de facção inclui liderança, ofício e papéis quando constam do molde/snapshot. Perfil vazio preserva a seleção anterior.
- Testes escritos em `ViagemCidadeTest` para compatibilidade por profissão e papel, prioridade de facções, dados exibidos e preservação da ordem com perfil vazio. **Não executados**. PF-08 completo (3/3); próximo: PF-09, combate e habilidades.
