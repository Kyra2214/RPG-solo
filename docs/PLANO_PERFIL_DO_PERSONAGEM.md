# Plano — Perfil do personagem em tudo (raça, sub-raça, híbrido, classe, profissão, vantagens)

> **Anexo do plano único.** Estado, ordem e pendências ficam em `PLANO_RPG_SOLO.md`, seção 9. Este arquivo guarda a especificação e as decisões deste tema. Criado em 26/11/2026. PF-00 a PF-06 concluídos (PF-03 parcial) em 26/11/2026 (ver `docs/relatorios/AUDITORIA_PERFIL_PF00_2026-11-26.md`); PF-07 em diante não está implementado.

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
| PF-07 | **NPCs e economia:** atitude inicial por origem/papel/ofício (tabela de reação), preços e ofertas por ofício (ferreiro conserta e vende armas), rumores que citam o ofício. | PF-02 |
| PF-08 | **Missões e mundo:** `offer_quest` filtrada pelo perfil (missão de ferraria para ferreiro), instanciação da cena pede o perfil, guildas/facções por papel e ofício. | PF-02, PF-07 |
| PF-09 | **Combate e habilidades:** conferir que classe e árvore de habilidades já ligadas (`wearerClassIds`, `SkillTrees`) valem também no combate unificado e nos companheiros. | PF-06 |
| PF-10 | **Memória longa:** legado, memorial, lendas e NPCs recorrentes passam a citar origem e ofício do herói. | PF-01 |
| PF-11 | Testes E2E, CI e conferência em aparelho (Lite real, 360 dp). | todas |

Ordem recomendada: PF-00, PF-01, PF-02, PF-03 (primeiro resultado visível), depois PF-04 a PF-06 em paralelo e por fim PF-07 a PF-11.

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
