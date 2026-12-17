# Mundo Murim — Jianghu / Samcheon

**Segundo mundo vivo** do RPG Solo · proposta de 2026-12-15, **decisões percorridas uma a uma com o autor em 2026-12-16** (lista de 48 decisões + itens 49–55). Fase de estudo: nada compilado. Por ordem do autor, os documentos foram para a branch `mundo-murim-samcheon` do RPG-solo (commit `45eea949`, 24 documentos em `docs/mundo-murim/`, mapa fora por ser binário) como base da futura integração; este pacote local segue sendo a cópia de trabalho e pode estar à frente da branch.
Não é implementação. **Documento ≠ implementação**, como em Mythralis.

Mundo de manhwa Murim com três continentes — **Murim** (humanos), **Abismo Carmesim** (demônios) e **Terras Feras** (feras), nomes aprovados pelo autor — aplicando a premissa de mundo vivo de Mythralis: os continentes evoluem na simulação mesmo sem uso e sem o jogador saber, nada é forçado por roteiro, guerra entre continentes é o estado normal com tratados como trégua temporária, e cada continente tem um governante supremo que cobra tributo e convoca para a guerra. **Mecanicamente, o Imperador é o rei** que o motor de Mythralis já tem — só muda o título por continente (decisão do autor).

## Documentos

| Arquivo | Conteúdo |
|---|---|
| [00-biblia-do-mundo.md](00-biblia-do-mundo.md) | Identidade, nomes propostos, tom, regras do mundo vivo, camadas de conflito, governantes supremos, diplomacia/guerra |
| [01-divisao-de-racas.md](01-divisao-de-racas.md) | As 50 raças-base alocadas (1 + 21 + 28), critério, IDs do catálogo, casos duvidosos resolvidos |
| [02-continente-humano-murim.md](02-continente-humano-murim.md) | Império e Imperador, quatro forças (Império, justos sem líder em conselho, Culto império com seitas demoníacas subordinadas, Mendigos cinza com a margem dentro), 9 seitas justas clássicas, 5 clãs modelo Tang, 10 cidades, 12 NPCs núcleo |
| [03-continente-dos-demonios.md](03-continente-dos-demonios.md) | Abismo Carmesim: Rei dos Demônios, 8 facções, 21 raças, cultivo demoníaco, 10 cidades, 12 NPCs |
| [04-continente-das-feras.md](04-continente-das-feras.md) | Terras Feras: Rei das Bestas, 10 tribos/clãs, 28 raças, cultivo bestial, 10 lugares, 12 NPCs |
| [05-cultivo-e-progressao.md](05-cultivo-e-progressao.md) | Reinos de cultivo, qi/dantian/meridianos, manuais, postos de seita, torneios, face, dívida de sangue |
| [06-simulacao-mundo-vivo.md](06-simulacao-mundo-vivo.md) | Blocos de tempo, guerra/território, tributo/convocação, tratados, sucessão, 17 relógios, crônica, sementes |
| [07-dados-e-integracao.md](07-dados-e-integracao.md) | Mapeamento ao esquema de dados existente, entidades novas candidatas, IDs, molde, plano de módulos em fases |
| [08-decisoes-pendentes.md](08-decisoes-pendentes.md) | Decisões numeradas percorridas com o autor em 2026-12-16; restam nomes exatos da escada de cultivo, aprovação do catálogo de técnicas, das missões 1–99 e das metas da estrutura espelhada |
| [09-auditoria-absorcao-murim.md](09-auditoria-absorcao-murim.md) | Auditoria da pesquisa Murim: o que entrou, o que conflitou e foi barrado, o que aguarda aprovação |
| [10-habilidades-e-tecnicas.md](10-habilidades-e-tecnicas.md) | Módulo do autor: árvore por seita/clã, níveis básico→supremo, roubar/copiar/fundir/evoluir, 265 técnicas catalogadas |
| [11-missoes.md](11-missoes.md) | Missões 1–99 em 5 arcos + 20 extras + missões geradas pelo estado do mundo [catálogo PROPOSTO] |
| [12-estrutura-mythralis-espelhada.md](12-estrutura-mythralis-espelhada.md) | Estrutura real de Mythralis auditada na cópia local e espelhada item a item, metas por continente, ondas Murim primeiro |
| [pesquisa-murim/](pesquisa-murim/README.md) | Biblioteca de conhecimento do gênero: atlas das 27 organizações do MurimVerse + módulos 01–12, classificação (A)–(E) |
| [mapa-samcheon.webp](mapa-samcheon.webp) | Mapa dos três continentes — **geografia aprovada pelo autor em 2026-12-16** |

## Contagens verificadas

- Raças-base: **50 IDs únicos** em `01` — 1 humano + 21 demônios + 28 feras; as 21 e as 28 citadas nos documentos dos continentes.
- Lugares: **10 por continente** (30 no total), cada um com ID permanente `city.`/`settlement.`.
- NPCs principais: **12 por continente** (36 no total), cada um com ID `npc.`, agenda e pressão.
- Relógios nomeados: **17** `clock.` em `06`, incluindo `clock.exploracao-imperial`, `clock.infiltrado-mendigos`, `clock.jogo-imperial` e `clock.segredos-do-estrategista` (decisões do autor em 2026-12-16).

## Como ler

Sem etiqueta = decisão do autor. **[PROPOSTO]** = invenção desta proposta, aguardando aprovação em `08-decisoes-pendentes.md`. Comece por `00` e `08`; os continentes (`02`–`04`) são a parte mais longa e podem ser lidos um de cada vez, como Mythralis foi escrito reino a reino.

## Estado após a rodada de decisões (2026-12-16)

A lista de 48 decisões foi percorrida uma a uma com o autor, com recomendação em cada pergunta. Consolidado no pacote: quatro forças com a margem dentro dos Mendigos; Aliança ortodoxa sem líder, conselho parcial que não impede lutas; clãs-família não subordinados, especialidade fechada modelo Tang; Culto como império da área dele, com seitas demoníacas inferiores subordinadas e Demônio Celestial como deus com herdeiros em guerra sangrenta; Rei das Bestas pelo batismo de raios (atual com 13, anteriores com 12), sem guerra entre as bestas; feras despertando por cultivo (animal até Segunda Classe, consciência e fala na Primeira, forma humana parcial no Pico, completa no Transcendente — equivalência a fechar na nova escada); seres mágicos guardiões das feras, nascidos de concentração de magia; 9 reinos × 9 níveis estilo Martial Peak, ranking de armas/pílulas/artefatos e nomes clássicos fiéis (Shaolin, Mount Hua, Namgung, Tang); pedras espirituais como moeda e recurso de cultivo; bagunça no máximo com janela legível; linhagem sanguínea rara e mortal; habilidades como módulo separado do autor.

**Pendências que restam de verdade:** nomes exatos da escada de cultivo estilo Martial Peak (item 51), ranking de itens (52), aprovação/correção do catálogo de 265 técnicas e do esqueleto de habilidades já decidido com ele (53), das missões 1–99 + extras (54) e das metas da estrutura espelhada (55). Nada de compilar — fase de estudo. Nenhum push novo sem ordem dele.

**Estrutura:** copiar a estrutura de Mythralis para o Murim (confirmado pelo autor em 2026-12-16) — molde, módulos e crescimento em ondas espelhados, conteúdo próprio do Jianghu/Samcheon/Véu Carmesim, sem trazer o conteúdo de Mythralis para dentro.

Escala igual à de Mythralis em tudo: cidades, reinos/continentes, elenco e módulos no mesmo tamanho e estrutura, crescendo em ondas até a escala final comparável, milhares nomeados (autor, 2026-12-16).

Missões: autor autorizou implementar todas (2026-12-16), em todas as cidades e reinos, estilo Mythralis, absorvendo manhwa 100% fiel. Dados em `missoes-dados/`: 2.970 secundárias (30 lugares × 99), `principais.txt` 99+20 extras, `geradas.txt` 51 por relógio/continente, catálogo JSON, lugares, relógios e manifesto — 3.140 missões verificadas (16 campos, ids/títulos/textos únicos, elenco nomeado por cidade), revisão editorial fina concluída. Integração implementada localmente no repo (mundo leve jogável pelo caminho QuestLog/request_quest, sem UI nova); compilação/teste Gradle bloqueados pelo ambiente (download do Gradle/JDK), sem declarar verde. Relatório em `13-missoes-implementacao-relatorio.md`. Push só com aprovação dele.
