# 12 — Estrutura de Mythralis espelhada para o Murim

**Estado:** auditoria de leitura da cópia local `~/workspace/rpg-solo-local/RPG-solo-main/`
(main `ba4d29cd`), feita em 2026-12-16. Nada compilado, nenhum teste rodado, nada
para o GitHub. Contagens abaixo foram contadas nos arquivos de código e de dados
(`find`/`grep`/`wc` e leitura das tabelas), não copiadas da documentação. Onde o
número é meta ou ordem de crescimento, está marcado **[PROPOSTO]**. Onde Mythralis
tem lacuna ou inconsistência, a lacuna fica explícita — espelhar a estrutura não é
copiar o buraco.

**Decisões do autor que este documento aplica:**

- Copiar a **estrutura** de Mythralis para o Murim, na mesma escala — cidades,
  reinos/continentes, elenco e módulos — com conteúdo próprio:
  **Jianghu** (humanos), **Samcheon** (feras), **Véu Carmesim** (demônios).
- Três continentes: Murim, **Abismo Carmesim** e **Terras Feras**, com as
  **quatro forças** no Murim.
- Crescimento em **ondas**, Murim primeiro.
- Elenco final de **milhares de nomeados**; os **12 NPCs e 10 lugares por
  continente** do pacote atual são só o **núcleo inicial**.

---

## 1. Como ler a escala: o problema dos 5 reinos × 3 continentes

Mythralis tem **5 reinos** num continente (Valdoren). O Murim tem **3 continentes**.
"Mesma escala" tem duas leituras, e este documento usa as duas, sem esconder a
diferença:

1. **Escala por unidade (piso espelhado):** cada continente do Murim do tamanho de
   um reino de Mythralis. Total do mundo novo = 3/5 do total de Mythralis.
2. **Escala de mundo (teto equivalente):** o mundo novo inteiro do tamanho de
   Mythralis inteiro. Cada continente precisaria ser ~1,67× um reino médio.

A decisão do autor ("tudo igual em escala" + "milhares nomeados") aponta para a
leitura 2 no elenco e, no mínimo, para a leitura 1 em tudo o resto. As metas da
seção 9 dão o piso por continente e o total dos três; onde o piso já supera o
total de Mythralis (porque uso o reino mais maduro como régua, não a média com
reino incompleto), isso está dito.

**A régua não é a média.** Mythralis cresceu em ondas e os reinos não estão no
mesmo ponto: Aeltharyn (reino 1) é o mais fundo em NPCs e assentamentos; os
reinos 3–5 não têm assentamento nenhum no molde. Espelhar a média espelharia a
incompletude. A régua deste documento é a **faixa observada** por reino, com o
reino maduro como referência de fechamento de onda.

---

## 2. O projeto: 7 módulos

`settings.gradle.kts` inclui 7 módulos. Contagem de arquivos Kotlin (main/teste)
e linhas do main, contadas no código:

| Módulo | Papel | .kt main | .kt teste | Linhas main |
|---|---|---:|---:|---:|
| `app` | UI Android/Compose, criação, telas de campanha e simulação | 65 | 22 | 19.554 |
| `engine` | Motor determinístico de jogo (combate, NPC, lugares, legado, rival, comércio…) | 63 | 56 | 13.165 |
| `ai` | Narrador/IA, fluxo de campanha, reação e rumor de NPC, ofertas de missão | 60 | 63 | 10.363 |
| `rules` | Pacotes de regra, catálogos, criação de personagem, campanha | 18 | 47 | 4.715 |
| `world` | **Mundo vivo**: molde, estado, motores de simulação, validador, crônica | 36 | 8 | 5.565 |
| `data` | Room: campanhas, fichas, missões, mundos, snapshots, crônica | 4 | 1 | 1.850 |
| `llm-local` | LLM local (llama.cpp) | 20 | 11 | 2.482 |
| **Total** | | **266** | **208** | **57.694** |

Total do repositório (sem `.git`): 1.496 arquivos, 476 `.kt`, 252 `.md`, 12 `.json`.

**O que isso significa para o Murim:** módulo não se duplica por mundo. O mundo
novo entra como **dado** (molde em `rules/src/main/resources/mundos/<novo>/`) mais
o registro do molde no código. Hoje isso está preso a Mythralis em pontos
concretos, contados por busca no código main:

- `world/WorldTemplate.kt`: `WorldTemplates` conhece **um** molde
  (`world.mythralis`, nome e descrição fixos no código; o comentário diz "Hoje só
  Mythralis").
- `world/MoldeManifesto.kt`: raiz de recursos fixa `mundos/mythralis`.
- `app/CriacaoDados.kt` e `app/HeroisProntos.kt`: leem
  `mundos/mythralis/...` direto do classpath.
- `rules/WorldOptions.kt` e `rules/CampaignStarter.kt`: opção de mundo e início
  de campanha tratam Mythralis pelo ID.
- 21 arquivos `.kt` do main citam "mythralis" (9 em `app`, 10 em `world`, 2 em
  `rules`; no `engine` há ainda `AeltharynWorld.kt`, o mundo antigo de um reino).

Ou seja: a **estrutura** (carregador de molde, estado, motores, validador) já é
genérica e reaproveitável; o **registro** de um segundo molde é trabalho de
integração futuro, fora deste pacote de documentos. Nada disso foi tocado.

---

## 3. O molde de Mythralis: 137 arquivos

`rules/src/main/resources/mundos/mythralis/` — o dado que o app carrega:

| Pasta | Arquivos | O que é |
|---|---:|---|
| `reinos/<5 reinos>/dados/` | 114 | As tabelas de cada reino (22–23 arquivos por reino) |
| `dinamica/` | 13 | Taxas e regras dos motores de simulação |
| `mundo/` | 5 | Bíblia mínima, calendário, geografia mestra, povos, nomes (M-01, M-02, M-04, M-05, M-10) |
| `geografia/` | 1 | `geografia.txt`: 17 feições em registro |
| `derivados/` | 1 | `subracas-em-prosa.txt`: 50 sub-raças citadas na prosa |
| `referencia/dados-brutos/` | 1 | Cópia do catálogo de personagem (JSON) |
| raiz | 2 | `manifesto.txt` (hashes) + `herois-prontos.json` (6 heróis) |
| **Total** | **137** | 126 `.txt`, 9 `.md`, 2 `.json`; 12.904 linhas |

O `manifesto.txt` declara: `arquivos_molde=120`, `arquivos_dinamica=13`,
`arquivos_derivados=1` (134), gerado por `Mythralis/motor/exportar_molde.py`,
"não editar à mão", com sha256 por arquivo. Os 3 arquivos fora do manifesto são
o próprio manifesto, `herois-prontos.json` e `geografia/geografia.txt`.

**Formato das tabelas:** texto puro, `# esquema=1` na primeira linha, cabeçalho
com campos separados por `|`, um registro por linha, campo `fonte` em quase toda
tabela (de onde o dado veio, inclusive `proposto (F1)` quando aguarda o autor) e
`?`/`—` para lacuna explícita. É esse formato — não JSON, não banco — que o
Murim espelha quando virar dado.

### 3.1 Os 5 reinos

| # | Reino | Tema (de `reino.txt`) | Capital | Estado |
|---|---|---|---|---|
| 01 | Aeltharyn | Reino das Florestas, Coroa Élfica e pactos | Elarion | `em_composicao` |
| 02 | Coroas de Pedra | Montanhas e cidades subterrâneas | Pedra-Ata | `em_composicao` |
| 03 | Véu dos Malditos | Neblina, charcos e pactos, rei conquistado em batalha | Morrovéu | `em_composicao` |
| 04 | Vale Palancar | Clãs em marcha, Assembleia de Clãs | — (sem capital fixa) | `em_composicao` |
| 05 | Mythralis | Três coroas rivais + cidade livre Meiovau | — (três capitais) | `em_composicao` |

Todos os cinco estão `em_composicao`: nem Mythralis está "fechado". Cada reino
tem 1 registro em `reino.txt` e 1 em `calendario.txt` (calendário próprio por
reino, com conversão entre eles em M-02).

### 3.2 Registros por tipo de tabela, por reino (contagem real)

Registro = linha de dado (sem `# esquema=1` e sem cabeçalho).

| Tabela (`dados/`) | 01 Aeltharyn | 02 Coroas | 03 Véu | 04 Palancar | 05 Mythralis | **Total** | Faixa/reino |
|---|---:|---:|---:|---:|---:|---:|---|
| `cidade` | 10 | 10 | 8 | 8 | 10 | **46** | 8–10 |
| `assentamento` | 20 | 20 | 0 | 0 | 0 | **40** | 0 ou 20 |
| `npc` | 95 | 45 | 30 | 25 | 38 | **233** | 25–95 |
| — dos quais `principal=sim` | 11 | 12 | 12 | 12 | 12 | **59** | 11–12 |
| `faccao` | 10 | 14 | 11 | 14 | 15 | **64** | 10–15 |
| `relogio` | 7 | 7 | 8 | 8 | 10 | **40** | 7–10 |
| `evento` | 13 | 13 | 12 | 12 | 12 | **62** | 12–13 |
| `misterio` | 8 | 6 | 9 | 10 | 10 | **43** | 6–10 |
| `fato` | 66 | 41 | 41 | 42 | 44 | **234** | 41–66 |
| `semente` | 90 | 90 | 24 | 24 | 30 | **258** | 24–90 |
| `cena` | 5 | 6 | 6 | 7 | 7 | **31** | 5–7 |
| `canal` | 10 | 11 | 11 | 11 | 11 | **54** | 10–11 |
| `rota` | 17 | 13 | 10 | 6 | 9 | **55** | 6–17 |
| `recurso` | 37 | 84 | 51 | 64 | 89 | **325** | 37–89 |
| `relacao` | 78 | 91 | 74 | 81 | 91 | **415** | 74–91 |
| `reputacao` | 20 | 24 | 19 | 22 | 25 | **110** | 19–25 |
| `povo_no_reino` | 16 | 12 | 11 | 12 | 9 | **60** | 9–16 |
| `resumo` | 142 | 96 | 57 | 55 | 73 | **423** | derivado |
| `calendario` | 1 | 1 | 1 | 1 | 1 | **5** | 1 |
| `reino` | 1 | 1 | 1 | 1 | 1 | **5** | 1 |
| `excecoes` | 82 | 6 | 6 | 2 | 0 | **96** | validador |
| `ids_aposentados` | 0 | 0 | 0 | 0 | 0 | **0** | vazio |
| `relatorio-validador` (.txt+.md) | 136 | 102 | 45 | 27 | 24 | **334** | validador |

Leituras que importam:

- **`resumo` é derivado, não autoria:** 423 = NPCs (233) + cidades (46) +
  assentamentos (40) + facções (64) + relógios (40). Um resumo curto por
  entidade, com vizinhança e camada máxima de informação. Quem escreve NPC/cidade
  ganha o resumo como camada de contexto — mas ele existe como arquivo e precisa
  ser gerado/mantido.
- **`semente` segue padrão por lugar:** reinos 1–2 têm 90 = 30 lugares
  (10 cidades + 20 assentamentos) × 3 portes (P/M/G, 30 de cada); reinos 3–5 têm
  3 por cidade (8×3=24, 10×3=30) porque não têm assentamento no molde. Semente
  é o gancho de aventura ancorado num lugar, com ameaça, agentes, abordagens,
  "se ninguém age" e relógio/evento ligado.
- **`assentamento` só existe nos reinos 1–2** (20 cada, todos com
  `tipo=indefinida` e população `pequena`). Nos reinos 3–5 o arquivo existe com
  cabeçalho e zero registros. É a lacuna estrutural mais visível do molde.
- **NPC principal é ~12 por reino** — exatamente a escala do núcleo atual do
  Murim (12 por continente). O que Mythralis tem além são os **secundários
  nomeados**: 233 − 59 = 174, concentrados em Aeltharyn (84 dos 95).
- NPCs: 180 vivos, 53 mortos no molde (mortos fazem parte do elenco: história,
  sucessão, dívida). Papéis (`papeis`): herói 64, outro 59, guardião 45,
  benfeitor 44, governante 29, general 10, herdeiro 4 (um NPC pode ter mais de
  um papel).
- `fato` tem camada de informação: público/local/restrito/secreto — é o que
  separa o que o jogador pode saber do que o motor guarda.
- `relacao` (415) liga NPC/facção com tipo (aliança, tensão, rivalidade, medo,
  dívida, vínculo de cargo) e certeza. `vínculo de cargo` é o que alimenta os
  postos e a sucessão no estado inicial.
- `recurso` é linha recurso×localidade (produção/reserva/demanda em escala
  ordinal). **Inconsistência real:** nos reinos 1–2 o recurso é ID normalizado
  (5 e 12 recursos distintos); nos reinos 3–5 virou texto livre (50, 61 e 86
  "recursos" distintos, incluindo `dependência: ...` e `falta: ...`). Espelhar
  o formato normalizado, não o texto livre.
- `excecoes` e `relatorio-validador` são saída do validador (ex.: 82 exceções em
  Aeltharyn, quase todas "NPC sem classe no cânone" — lacuna deliberada
  registrada, não erro escondido). `ids_aposentados` existe e está vazio nos 5.

### 3.3 Esquema de campos (cabeçalhos reais)

| Tabela | Campos |
|---|---|
| `reino` | id, nome, mundo, tema, estado, capital, calendario, fonte |
| `cidade` | id, reino, nome, tipo, populacao_faixa, localizacao, governo, governante, economia, defesas, **locais**, problemas, faccoes, rumores, lenda, funcao, povos, acesso, recurso_chave, fonte (20 campos) |
| `assentamento` | id, reino, cidade_mae, nome, tipo, populacao_faixa, lideranca, obrigacao, interesse_local, tensao, acesso, fonte |
| `npc` | id, reino, nome, idade, povo, subraca, classe, profissao, cidade, faccao, cargo, papeis, principal, vivo, personalidade, objetivo, limites, capacidades, agenda, pressao, tom, resumo, fonte (23 campos) |
| `faccao` | id, reino, nome, lideranca, objetivo, recursos, metodos, tensao, aliados, rivais, presenca_cidades, presenca_assentamentos, fonte |
| `relogio` | id, reino, nome, segmentos, progresso, move, trava, paga, completa, inacao, entidades, fonte |
| `evento` | id, reino, nome, gatilho, relogio, cadeia, cidades_e_assentamentos, recursos, pessoas_e_faccoes, rotas, fonte |
| `misterio` | id, reino, nome, fatos_confirmados, hipoteses_abertas, a_verdade_nao_pode_ser, evidencia_para_resolver, entidades, relogio_evento, fonte |
| `fato` | id, reino, entidade, fato, camada, estado, quem_sabe, evidencia, caminho, como_descobrir, marcador, fonte |
| `semente` | id, reino, entidade, porte, ameaca, titulo, gancho, agentes, abordagens_possiveis, se_ninguem_age, relogio_evento, fonte |
| `cena` | id, reino, titulo, entra_ids, caracteres, nao_entra, fonte |
| `canal` | id, reino, nome, funcao, o_que_o_canone_diz, limite, entidades, fonte |
| `rota` | id, reino, de, para, meio, duracao_min, duracao_max, unidade, estado, condicao, fonte |
| `recurso` | recurso, localidade, papel, producao, reserva, demanda, estado_evidencia, nota, fonte |
| `relacao` | origem, destino, destino_texto, tipo, descricao, fonte, certeza |
| `reputacao` | id, reino, entidade, ganha_disposicao, perde_disposicao, quem_reage, canais, fonte |
| `povo_no_reino` | povo, reino, relacao, cidades, nota, fonte |
| `calendario` | id, meses, dias_por_mes, dias_de_transicao, estacoes, ano_inicial, estacao_inicial, fonte |
| `resumo` | id, reino, tipo, nome, resumo, vizinhança, camada_max, fonte |

Detalhe de escala dentro da cidade: o campo `locais` nomeia os lugares internos
(ex.: Elarion tem 6). Somando os 5 reinos, são ~197 locais internos nomeados
dentro das 46 cidades (32–53 por reino). Cidade em Mythralis não é um ponto no
mapa: é um conjunto de lugares jogáveis.

---

## 4. Catálogos do sistema próprio (compartilhados, não são "de Mythralis")

Em `rules/src/main/resources/packages/sistema-proprio/` e `catalogs/`:

| Catálogo | Contagem real |
|---|---|
| Raças (`personagem-catalogo.json`) | **50** |
| Sub-raças | **50** (1–3 por raça-mãe; só 26 raças têm sub-raça) |
| Classes | **50** |
| Profissões | **104** |
| Híbridos | 20 |
| Conceitos de classe amaldiçoada | 100 (+ 100 maldições lançadas em `maldicoes-lancadas.txt`) |
| Habilidades (`habilidades-arvore.txt`) | **1.306 nós** em 296 árvores: 350 de classe (50×7), 520 de profissão (104×5), 336 de classe amaldiçoada (42×8), 50 de raça, 50 de sub-raça |
| Arquétipos | 72 (+ 72 linhas de opções) |
| Itens | 161 (102 narrativos, 37 consumíveis, 22 equipamentos) |
| Receitas de ofício | 103 |
| Traços | 440 (221 vantagens, 197 desvantagens, 16 perícias, 6 poderes) |
| Companheiros | 63 linhas (corpos, ataques, etc.) |
| Estilos de cenário (`catalog/estilos.txt`) | 153 |

Uso real no molde: os 233 NPCs usam **28 classes distintas** (mais `—` em 71
registros, lacuna registrada em `excecoes`) e **52 profissões distintas** das 104.
Povo dos NPCs cobre as 50 raças (mais `?` em 18 registros de Aeltharyn);
sub-raça preenchida em 124 dos 233.

**Para o Murim:** as 50 raças são reaproveitadas e divididas 1 + 21 + 28
(documento `01`), **sem sub-raças** (decisão do autor) — ou seja, `derivados/` e
a metade "subraca" dos catálogos **não** se espelham. Classes/profissões são do
sistema e continuam valendo como ficha; o que o Murim acrescenta por cima é
cultivo, posto na casa e árvore de técnicas da seita/clã (documentos `05` e
`10`). As 265 técnicas catalogadas na pesquisa (`pesquisa-murim/12`) são o
equivalente murim dos nós de habilidade, mas organizadas **por casa**, não por
classe: ainda não são nós com grau, pré-requisito e custo no formato de
`habilidades-arvore.txt`.

---

## 5. Simulação (módulo `world`)

### 5.1 Motores: 12

`Motores.todos()` roda, nesta ordem:

| Motor | Frequência | Arquivo |
|---|---|---|
| demografia | anual | `MotoresPessoas.kt` |
| sucessão | anual | `MotoresPessoas.kt` |
| relógios | lunar | `MotoresPessoas.kt` |
| eventos | lunar | `MotoresPessoas.kt` |
| política | anual | `MotoresMundo.kt` (843 linhas) |
| economia | sazonal | `MotoresMundo.kt` |
| ecos | diária | `MotoresMundo.kt` |
| mistérios | anual | `MotoresMundo.kt` |
| diplomacia | anual | `MotoresMundo.kt` |
| fronteira | anual | `MotoresMundo.kt` |
| guerra | anual | `MotoresMundo.kt` |
| povos | anual | `MotoresMundo.kt` |

Mais: `Simulador` (rodadas, snapshots, saúde), `Estado` (estado inicial derivado
do molde), `Invariantes` (450 linhas de checagens), `ValidadorMundo` +
`ValidadorAutoria`, `Cronica`, `ContextoMestre` (o que entra no contexto do
narrador), `InstanciacaoCena`, `Niveis`/`ResumoNiveis` (relevância e resumo por
camada), `RumoresEcos`, `GeografiaMundo`, `CalendarioReino`, `Nomes` (gerador de
nome de NPC simulado), `MotorHeroi`, `RamificacaoMundo`, `RetencaoMundo`,
`MundoStore`. São 36 arquivos Kotlin no main do `world`.

**Estado inicial derivado** (`Estado.kt`): do molde nascem entidades de NPC,
relógio, facção (liderança), cidade (governante), mistério, evento, rota,
`econ.<recurso>@<localidade>`, `posto.<cidade/facção>` (cargo com titular, para
sucessão), `crown.<reino>`, `front.<reino>+<reino>` (fronteira entre reinos
vizinhos), `pacto.<par>`, `laco.<cidade>@<povo>+<povo>` e `par.<facção>+<facção>`
(aliados/rivais). Ou seja: fronteira, pacto, posto e economia **não são tabelas
do molde** — são derivados das tabelas que existem. O Murim ganha isso de graça
se entregar as tabelas no mesmo formato; guerra permanente e tratado como trégua
(documento `06`) são exatamente `front.` + `pacto.` + motores de
fronteira/diplomacia/guerra.

**Elenco que cresce sozinho:** a sucessão, quando um posto fica vago além do
prazo, cria NPC novo (`npc.sim-%05d`) com nome gerado por `Nomes.gerar` (padrão
de M-10, sem repetir nome do molde). É assim que Mythralis passa dos 233
nomeados do molde para um elenco histórico maior ao longo dos anos simulados —
mas o molde em si **não** tem milhares de nomeados. Ver seção 9.2.

### 5.2 Dinâmica: 13 arquivos, 240 registros

| Arquivo | Registros | Conteúdo |
|---|---:|---|
| `longevidade.txt` | 100 | Classe de longevidade por raça (50) e sub-raça (50) |
| `relogios_dinamica.txt` | 40 | Taxa/pressões/travas de cada relógio do molde (1 por relógio) |
| `limiares.txt` | 23 | Limiares e taxas dos motores de pessoas |
| `povos.txt` | 17 | Laços entre povos por cidade, pactos |
| `economia.txt` | 13 | Escalas e taxas de economia/rotas |
| `diplomacia.txt` | 10 | Tratados, rupturas |
| `guerra.txt` | 8 | Guerra, baixas, paz, queda de coroa |
| `ecos.txt` | 7 | Taxas de ecos/rumor |
| `fronteira.txt` | 7 | Tensão entre reinos vizinhos, regime selado |
| `classes_longevidade.txt` | 6 | Maturidade, vida máxima, mortalidade por classe |
| `faixas_etarias.txt` | 5 | Jovem/adulta/madura/idosa por fração da vida |
| `invariantes.txt` | 2 | Faixas de alerta |
| `misterios.txt` | 2 | Taxas do motor de mistérios |

89 registros são chave/valor de taxa (`chave|valor|descricao|motor|fonte|etiqueta`).
Para o Murim: os 13 arquivos se espelham; `longevidade` cai para 50 linhas (sem
sub-raça) e precisa conversar com cultivo (quem cultiva vive mais — documento
`05`); `relogios_dinamica` cresce junto com os relógios novos; as taxas de
guerra/diplomacia/fronteira são o lugar onde "guerra é o estado normal" vira
número, em vez de frase.

### 5.3 Geografia em registro

`geografia.txt`: **17 feições** (1 continente, 3 cordilheiras, 3 rios, 2 mares,
vulcões, floresta, costa, ilha, pântano, planalto, neblina, deserto), só posição
relativa e elevação, sem coordenadas. Distribuição desigual: 8 ligadas a
Aeltharyn, 3 a Palancar, 2 a Coroas, 1 ao Véu, 1 a Mythralis, 2 sem reino
(continente e mar). O mapa do Murim já foi aprovado pelo autor
(`mapa-samcheon.webp`), mas **não existe ainda a lista de feições em registro**
equivalente.

### 5.4 Persistência (`data`)

Room, `RpgDatabase` versão 14, 19 entidades: campanhas, eventos, fichas,
campanha_meta, capítulos, **missões** (`MissaoRow`), snapshots, linha do tempo,
diário de cenas, fontes (+ vínculos e pipeline), canon facts, mundos,
mundo snapshots, mundo crônica, campanha↔mundo, rascunho de criação e
personagem recorrente. Mundo vivo persiste como registro de mundo + snapshots +
crônica, vinculado à campanha — o Murim usa a mesma estrutura, sem tabela nova
por continente.

---

## 6. Missões e campanha: o que existe e o que não existe

**Não existe tabela de missão no molde de Mythralis.** Busca por "missão" nos
dados do molde: 3 ocorrências soltas em texto. O que existe:

- **`semente` (258):** gancho ancorado em lugar, por porte P/M/G — é a matéria
  prima de missão gerada pelo estado do mundo.
- **`evento` (62) + `relogio` (40):** o que dispara e encadeia.
- **`cena` (31):** cena de teste com o que entra e o que **não** entra no
  contexto (orçamento de caracteres) — é o molde de "como a cena consome o
  mundo sem vazar segredo".
- **`canal` (54):** por onde a informação chega ao jogador (cartaz, caçador de
  pessoas, mensageiro…), com limite do que o canal prova.
- No código: `MissaoRow` (persistência), `LegacyQuests` e `RivalQuests` no
  `engine` (ofertas geradas de legado/rival), `PerfilQuestOffers` no `ai`
  (oferta conforme perfil), `CampaignConfig`/`CampaignStarter` no `rules`.

A **campanha numerada de missões 1 a 99 + extras** (documento `11`, módulo do
autor) é, portanto, uma **camada nova** sobre essa estrutura — não tem
equivalente pronto em Mythralis para copiar. O espelho honesto é: sementes,
eventos, relógios, canais e cenas alimentam as missões numeradas; a numeração,
o arco e as extras são desenho do autor, ainda aberto.

---

## 7. A camada de autoria por trás do molde

O molde não nasceu em tabela. Atrás dele, na cópia local:

- `Mythralis/` inteiro: **450 arquivos** (185 `.md`, 127 `.txt`, 93 `.csv`,
  42 `.py`, 2 `.kt`, 1 `.json`), ~492 mil palavras nos `.md`.
- `Mythralis/reinos/`: **335 arquivos**, ~348 mil palavras. Cada reino tem
  **65–68 arquivos**: 43–45 de autoria (documentos numerados 01–16: reino,
  assentamentos e rede política, instituições/justiça/pactos, economia/leis,
  modelo operacional e aventuras, mapa esquemático, registros de rotas e
  recursos, matriz material, matriz de povos, fechamento; planilhas 12–15:
  assentamentos, competências, conhecimento, demografia, eventos, facções,
  fichas, recursos, registro mestre, relações, relógios, voz, canais, mistérios
  e limites, reação ao jogador, reputação, sementes, camadas de informação,
  resumos de contexto, cenas de teste) + `dados/` com as 22–23 tabelas do molde.
- Palavras por reino (`.md`): Aeltharyn ~94 mil, Coroas ~69 mil, Mythralis ~69
  mil, Palancar ~61 mil, Véu ~54 mil.
- `Mythralis/motor/`: 35 arquivos Python — o motor original (carregador,
  estado, simulador, validador, exportador do molde, 12 motores em
  `motores/`, testes F3–F8) do qual o módulo `world` em Kotlin é a porta.
- `Mythralis/plano/`: 38 arquivos (modelo de reino, esquema de dados, contratos
  de fronteira entre reinos, conversores reino a reino, relatórios de validação).
- `Mythralis/dinamica/`: os mesmos 13 arquivos + LEIA-ME. `Mythralis/mundo/`:
  os mesmos 5 documentos M. `Mythralis/referencia/`: 17 arquivos (raças,
  sub-raças, híbridos, classes, profissões, matriz de povos por reino).

**O pacote Murim hoje:** 13 documentos (`00`–`11` + README), ~58 mil palavras,
mais `pesquisa-murim/` com 14 arquivos e ~62 mil palavras, e o mapa. Total
~120 mil palavras — ou seja, o pacote inteiro está na escala de **um reino e
meio** de Mythralis em volume de autoria, e ainda sem nenhuma tabela de dado.
Isso não é defeito: é o ponto de partida. Mas é a medida real da distância até
"mesma escala".

---

## 8. Mapa item a item: Mythralis → Murim

"Já temos" = o que o pacote `00`–`11` + pesquisa já contém, contado. "Falta" =
o que precisa existir para fechar na mesma escala. Contagem do pacote conferida
nos documentos: 10 lugares e 12 NPCs por continente (30 e 36 no total), 17
relógios nomeados em `06`, 50 raças divididas 1+21+28 em `01`, 265 técnicas na
pesquisa `12`.

| Item | Mythralis (real) | Equivalente Murim | Já temos | Falta |
|---|---|---|---|---|
| Unidades políticas | 5 reinos, 1 continente | 3 continentes = 3 `reino` no molde | 3 continentes definidos (`02`–`04`), governante supremo em cada | Registro `reino` de cada um; decidir se as quatro forças do Murim são facções ou camada acima |
| Bíblia do mundo | M-01 (38 linhas) + M-02/04/05/10 | `00` + `01` + `05` | Bíblia, raças, cultivo escritos | Calendário/conversão entre continentes; nomes/convenções por continente (equivalente ao M-10) |
| Cidades | 46 (8–10/reino), 20 campos, ~197 locais internos | Cidade murim, do Abismo, das Feras | 10 lugares/continente em prosa (Feras: 6 `city.` + 4 `settlement.`) | Ficha completa de 20 campos por cidade, incl. locais internos nomeados, governo, governante, rumores, lenda |
| Assentamentos | 40 (20+20; reinos 3–5: **0**) | Aldeia, posto de fronteira, filial de seita, acampamento de tribo | 4 nas Terras Feras (dentro dos 10 lugares) | ~20 por continente (ver meta) — é a maior falta de lugares |
| NPCs principais | 59 (11–12/reino) | Núcleo de cada continente | 12/continente, 36 no total, com agenda e pressão | Ficha de 23 campos (idade, classe, profissão, facção, cargo, papéis, limites, capacidades, tom, resumo) |
| NPCs secundários nomeados | 174 (total 233) | Elenco além do núcleo | Nomes citados nas forças/casas, sem ficha nem contagem fechada | O grosso do elenco: ver meta de milhares (9.2) |
| Facções | 64 (10–15/reino) | Seitas, clãs, casas, tribos, forças | Murim: 9 seitas justas + 5 clãs + 4 frentes Sapa + Culto + Império/Aliança; Abismo: 8; Feras: 10 tribos | Definir nível de contagem (força guarda-chuva × casa jogável); ficha de facção com presença em cidades/assentamentos |
| Relógios | 40 (7–10/reino) + 40 linhas de dinâmica | Pressões de guerra, sucessão, tratado, torneio… | 17 nomeados em `06` (mundo inteiro) | ~8–10 por continente + linha de dinâmica de cada um (taxa, pressões, travas) |
| Eventos | 62 (12–13/reino) | Batalha, cerco, torneio, quebra de tratado | Conflitos e sementes em prosa (`02` §11, `03` §12, `04` §12) | Registro de evento com gatilho e cadeia de consequências |
| Mistérios | 43 (6–10/reino) | Manual perdido, espião, origem de técnica | Mistérios implícitos na prosa | Registro com fatos confirmados, hipóteses, "a verdade não pode ser", evidência |
| Fatos | 234 (41–66/reino), 4 camadas | Fato de crônica com camada e quem sabe | História em prosa | Registro de fato por entidade, com camada público/local/restrito/secreto |
| Sementes | 258 (3 por lugar, portes P/M/G) | Gancho por cidade/assentamento | Sementes em prosa, sem ID nem porte | 3 por lugar quando os lugares fecharem; ID `seed.` por semente |
| Missões numeradas | **Não existe** no molde | Missões 1–99 + extras (`11`) | Direção do autor registrada | Desenho com o autor; camada nova sobre sementes/eventos |
| Cenas | 31 (5–7/reino) | Cena jogável com orçamento de contexto | Nada ainda | Cena de teste por continente (o que entra / não entra) |
| Canais | 54 (10–11/reino) | Cartaz, caravana, emissário, rede de mendigos… | Canais implícitos (Mendigos, mercado negro) | Registro de canal com função e limite |
| Rotas | 55 (6–17/reino) | Estrada, caravana, Ponte de Ossos, Mar das Três Marés | Fronteiras e travessias descritas | Registro de rota com duração min/max e estado; rotas entre continentes |
| Recursos | 325 linhas (37–89/reino) | Pedra espiritual, erva, núcleo de fera, grão, ferro… | Economia em prosa (`02` §10, `03` §10, `04` §10) | Linhas recurso×localidade com ID normalizado (não repetir o texto livre dos reinos 3–5) |
| Relações | 415 (74–91/reino) | Aliança, dívida de sangue, rivalidade, vínculo de cargo | Relações narradas entre forças e NPCs | Registro de relação com tipo e certeza; vínculo de cargo para sucessão |
| Reputação | 110 (19–25/reino) | Face por cidade/facção/audiência | Face descrita em `05` | Registro por entidade: o que ganha/perde disposição, quem reage, por qual canal |
| Povos por unidade | 60 linhas (9–16/reino) | Raças por continente | **Completo:** 1 + 21 + 28 = 50, sem repetição | Só o registro em tabela (relação, cidades) |
| Calendário | 5 (1/reino) + conversão | 1 por continente | Estações/clima em prosa | Registro de calendário + conversão entre os três |
| Geografia | 17 feições em registro | Feições dos 3 continentes | Mapa aprovado pelo autor | Lista de feições em registro (posição relativa, elevação, vizinhos) |
| Heróis prontos | 6 (1–2/reino) | Herói pronto por continente | Nada ainda | 2 por continente **[PROPOSTO]** = 6, mesma escala total |
| Raças/classes/profissões | 50/50/104 no catálogo | Mesmo catálogo + cultivo/posto | Raças divididas; cultivo em `05` | Mapear posto de casa e reino de cultivo na ficha (campo, não catálogo novo) |
| Sub-raças | 50 | **Não espelhar** (decisão do autor) | — | Nada: ausência deliberada |
| Habilidades/técnicas | 1.306 nós (classe/profissão/raça) | Árvore por seita/clã/casa (`10`) | 265 técnicas catalogadas por casa na pesquisa | Converter em nós com grau, nível, pré-requisito, custo e preço da via; árvores do Abismo e das Feras além do tronco |
| Dinâmica | 13 arquivos, 240 registros | Mesmos 13, taxas do Murim | Relógios e regras em prosa (`06`) | Arquivos de taxa; longevidade de 50 raças × cultivo |
| Resumo por entidade | 423 (derivado) | Resumo de cada NPC/cidade/facção/relógio | Resumos em prosa nos documentos | Gerar junto com as tabelas |
| Validador/exceções | Relatórios por reino; 96 exceções | Mesmo validador sobre o molde novo | Nada ainda | Rodar quando houver tabela; exceção registrada, não escondida |
| Manifesto/hash | 120+13+1 arquivos com sha256 | Manifesto do molde novo | Nada ainda | Gerar na exportação do molde |
| Camada de autoria | 65–68 arquivos/reino, 54–94 mil palavras/reino | Documentos por continente | 1 documento grande por continente + pesquisa | Crescer em ondas (seção 10), sem precisar copiar o formato 01–16 |

---

## 9. Metas equivalentes para os 3 continentes

### 9.1 Meta de molde por continente **[PROPOSTO]**

Piso = faixa do reino maduro de Mythralis. "Hoje" = núcleo atual do pacote.

| Item | Meta por continente | Meta 3 continentes | Hoje (por continente) | Falta aprox. |
|---|---:|---:|---:|---:|
| Cidades | 10 | 30 | 10 lugares (Feras: 6 cidades) | Ficha completa; +4 cidades nas Feras ou reclassificar |
| Assentamentos | 20 | 60 | 0 / 0 / 4 | ~56 |
| Lugares jogáveis (cidade+assent.) | 30 | 90 | 10 | 60 |
| Locais internos de cidade | ~40–53 | ~120–160 | citados em prosa | Nomear em ficha |
| NPCs principais | 12 | 36 | 12 | Ficha completa |
| NPCs nomeados no molde | 45–95 | 135–285 | 12 | 99–249 (ver 9.2) |
| Facções (casas jogáveis) | 10–15 | 30–45 | Murim ~19 nomes, Abismo 8, Feras 10 | Definir nível; fichas |
| Relógios | 8–10 | 24–30 | 17 no mundo todo | 7–13 + dinâmica |
| Eventos | 12–13 | 36–39 | 0 em registro | 36–39 |
| Mistérios | 6–10 | 18–30 | 0 em registro | 18–30 |
| Fatos | 41–66 | 123–198 | 0 em registro | 123–198 |
| Sementes | 90 (30 lugares × P/M/G) | 270 | prosa, sem ID | 270 em registro |
| Cenas de teste | 5–7 | 15–21 | 0 | 15–21 |
| Canais | 10–11 | 30–33 | implícitos | 30–33 em registro |
| Rotas | 13–17 | 39–51 | fronteiras descritas | Registro completo |
| Linhas de recurso | 60–90 | 180–270 | prosa | Registro normalizado |
| Relações | 74–91 | 222–273 | narradas | Registro |
| Reputação | 19–25 | 57–75 | conceito (face) | Registro |
| Povo no continente | 1 / 21 / 28 | 50 | **50, completo** | Só tabela |
| Calendário | 1 | 3 | prosa | Registro + conversão |
| Heróis prontos | 2 | 6 | 0 | 6 |
| Feições geográficas | 10–15 | 30–45 | mapa aprovado | Registro |
| Resumo derivado | ~150 | ~450 | prosa | Gerar das tabelas |
| Arquivos de tabela | 22–23 | ~66–69 + dinâmica/mundo | 0 | Todos |

Comparando com o total de Mythralis: no piso acima, o Murim fecha **acima** de
Mythralis em assentamentos (60 × 40), lugares (90 × 86), sementes (270 × 258) e
resumos, porque a régua é o reino maduro e Mythralis tem três reinos sem
assentamento. Em NPCs de molde, 135–285 contra 233: o teto da faixa (95 por
continente, escala de Aeltharyn) já supera o total de Mythralis.

### 9.2 O elenco de milhares: onde os milhares moram **[PROPOSTO]**

Fato contado: o molde de Mythralis tem **233 NPCs nomeados**, não milhares. Os
milhares do autor, portanto, não saem de copiar a contagem do molde — saem de
três camadas somadas, e a meta precisa dizer quanto vem de cada uma para não
virar promessa vazia:

| Camada | O que é | Escala **[PROPOSTO]** por continente |
|---|---|---:|
| 1. Principais | Ficha completa, agenda, pressão (o núcleo atual) | 12 |
| 2. Secundários de molde | Nomeados com ficha, como os 174 de Mythralis | até ~83 (fechar 95, escala Aeltharyn) |
| 3. Terciários nomeados | Nome, casa/facção, cidade, posto, uma linha de função e tensão — discípulo, ancião menor, oficial, chefe de aldeia, capitão de caravana | ~200 |
| 4. Nomeados persistentes gerados | Criados pela simulação e guardados (sucessão, recrutamento, nascimento de especialista), com nome próprio do padrão do continente, posto e história na crônica | o resto, até passar de 1.000 |

Meta operacional proposta: **≥ 1.000 nomeados por continente, ≥ 3.000 no
mundo**, contando as quatro camadas, com as camadas 1–2 em ficha de molde, a 3
em registro curto e a 4 nascendo da simulação com nome e posto persistentes
(não figurante descartável). O número exato e o corte entre camadas são decisão
do autor; o que a auditoria garante é que, sem as camadas 3 e 4, "milhares" não
fecha — nem Mythralis fecha.

Para a camada 4 funcionar no Murim, falta o equivalente ao M-10: **padrão de
nome por continente e por casa/raça** (nome murim, nome do Véu Carmesim, nome
das Terras Feras), para o gerador não produzir nome de Mythralis com roupa nova.

### 9.3 Técnicas **[PROPOSTO]**

Mythralis/sistema: 1.306 nós. Pesquisa Murim: 265 técnicas por casa. A meta não
é "1.306 técnicas murim" — é cada casa jogável com árvore fechada no formato de
nó (grau, nível básico→supremo, pré-requisito, custo em energia/tempo, preço da
via, casa dona). Com ~30–45 casas e árvores de 5–13 nós como as já catalogadas
(Shaolin 13, Culto 23 no topo), a ordem de grandeza fecha em **300–450 nós**
só do Jianghu, mais o tronco do Abismo (5 vias) e das Feras (corpo, movimento,
natureza, transformação, linhagem) crescendo para árvore cheia nas ondas deles.

---

## 10. Ordem de crescimento em ondas **[PROPOSTO na ordem fina]**

Decisão do autor: Murim primeiro. A estrutura real de Mythralis sugere o resto:
lá, o reino 1 (Aeltharyn) foi o mais fundo e virou a régua; os seguintes
fecharam mais rasos em NPC e sem assentamento. Para não repetir o raso, cada
onda aqui fecha o continente inteiro no piso da seção 9.1 antes de abrir a
próxima — e a onda seguinte reaproveita o formato já validado.

### Onda 0 — Fundação comum (antes de qualquer continente fechar)

1. Esquema de tabela do Murim: os 22 tipos de `dados/` com os mesmos campos,
   mais os campos novos que o Murim exige (reino de cultivo, posto na casa,
   força guarda-chuva) decididos uma vez só.
2. Padrão de nomes por continente (equivalente ao M-10) e calendário dos três
   com conversão.
3. Geografia em registro a partir do mapa aprovado (feições, fronteiras,
   travessias: Ponte de Ossos/Estreito do Véu, Rio de Sangue, Mar das Três
   Marés).
4. Dinâmica base: os 13 arquivos com taxas do Murim (guerra como estado normal
   vira número em `guerra`/`fronteira`/`diplomacia`).

### Onda 1 — Jianghu (Murim humano) até o piso completo

1. As quatro forças em registro de facção, com o nível de contagem decidido
   (força × casa): Império, justos em conselho, Culto com seitas subordinadas,
   Mendigos com a margem dentro.
2. 10 cidades com ficha de 20 campos + 20 assentamentos (aldeia, posto,
   filial de seita, porto menor), rotas entre eles e para as duas fronteiras.
3. Elenco: 12 principais em ficha completa → secundários até a faixa 45–95 →
   terciários nomeados por casa e cidade.
4. Relógios do continente (8–10, incluindo os já nomeados de jogo imperial,
   estrategista e infiltrado), eventos, mistérios, fatos por camada, canais
   (rede de mendigos como canal é o diferencial do Murim).
5. Sementes 3 por lugar (90), reputação/face por cidade e casa, relações com
   vínculo de cargo (postos das casas para sucessão).
6. Árvores de técnicas das casas do Jianghu em nós; heróis prontos do
   continente; cenas de teste.
7. Missões numeradas do arco humano desenhadas com o autor sobre as sementes
   (documento `11`), sem fechar sem ele.

### Onda 2 — Abismo Carmesim (Véu Carmesim) no mesmo piso

Mesma sequência da onda 1, com o conteúdo próprio: 21 raças em
`povo_no_reino`, 8 facções atuais crescendo para a faixa 10–15 de casas,
cidades do Abismo + 20 assentamentos, elenco 12 → 45–95 → terciários,
relógios de sucessão e de fronteira norte, técnicas das 5 vias (pacto, sombra,
sangue, sonho, elemento) de tronco para árvore, canais próprios (prisioneiro,
emissário, culto humano como ponte de informação). As rotas e relógios de
fronteira com o Jianghu são revisados dos dois lados nesta onda.

### Onda 3 — Terras Feras (Samcheon) no mesmo piso

Idem: 28 raças, 10 tribos/clãs na faixa de casas, lugares reclassificados
(10 cidades + 20 assentamentos, sem perder os IDs já dados), elenco com
especialistas anciãos e seres guardiões, cultivo bestial e transformação na
ficha, técnicas de corpo/linhagem, relógios do Rio de Sangue e da sucessão pelo
batismo de raios, canais de fronteira sul.

### Onda 4 — Mundo inteiro amarrado

1. Fronteiras entre os três continentes como sistema: `front.`/`pacto.` dos
   três pares, tratados com prazo, guerra permanente com trégua legível.
2. Elenco de milhares: terciários completos + nomeados persistentes gerados
   com padrão de nome por continente, até a meta da seção 9.2.
3. Missões 1–99 + extras atravessando os três continentes, com o autor.
4. Validador sobre o molde inteiro, exceções registradas, manifesto com hash,
   resumos derivados gerados.
5. Só então integração no código: registro do segundo molde ao lado de
   Mythralis (os 21 pontos de acoplamento da seção 2), sem tocar no conteúdo
   de Mythralis.

Critério de fechamento de cada onda **[PROPOSTO]**: contagens da seção 9.1
atingidas em registro (não em prosa), toda entidade com ID permanente e
`fonte`, lacuna marcada com `?` em vez de inventada, e aprovação do autor
antes de virar cânone — como o pacote já faz.

---

## 11. Lacunas e inconsistências de Mythralis que não se espelham

Registradas para o Murim não herdar o buraco achando que é estrutura:

1. **Assentamento zerado nos reinos 3–5** e `tipo=indefinida` nos 40 que
   existem. No Murim, assentamento nasce com tipo (aldeia, posto, filial,
   acampamento) desde a onda 1.
2. **`recurso` em texto livre nos reinos 3–5** (50–86 "recursos" distintos com
   `dependência:`/`falta:` dentro do campo). No Murim, recurso é ID normalizado
   desde o início; dependência e falta vão para `nota`/`estado_evidencia`.
3. **NPC sem classe** em 71 registros e **povo `?`** em 18 — em Mythralis são
   exceções registradas no validador. No Murim, classe/posto e raça são campo
   obrigatório da ficha, ou exceção explícita aprovada.
4. **Geografia desigual** (8 feições de Aeltharyn, 1 do Véu, 1 de Mythralis).
   No Murim, feição por continente na mesma faixa.
5. **Documentos M com buraco de numeração** (M-01, M-02, M-04, M-05, M-10; não
   há M-03 nem M-06–M-09 no molde). O pacote Murim já tem numeração própria
   contínua; manter assim.
6. **Catálogo duplicado** (`referencia/dados-brutos/personagem-catalogo.json`
   dentro do molde e o original em `packages/sistema-proprio/`, com diferença
   de campos). Um catálogo só, referenciado.
7. **Todos os reinos `em_composicao`** e relatórios de validador com centenas
   de avisos (334 linhas): Mythralis também é obra em andamento. A meta do
   Murim é a escala, não um Mythralis idealizado que não existe.

---

## 12. Resumo para o autor

- Mythralis real: **5 reinos, 46 cidades, 40 assentamentos, 233 NPCs (59
  principais), 64 facções, 40 relógios, 62 eventos, 43 mistérios, 234 fatos,
  258 sementes, 31 cenas, 54 canais, 55 rotas, 415 relações, 110 reputações**,
  em 137 arquivos de molde + 13 de dinâmica, sobre 7 módulos de código e uma
  camada de autoria de 450 arquivos/~492 mil palavras.
- O pacote Murim hoje tem o **núcleo** na escala certa (10 lugares e 12 NPCs
  por continente = cidade e NPC principal de um reino), as 50 raças divididas,
  17 relógios, 265 técnicas catalogadas e ~120 mil palavras com a pesquisa.
- O que falta para a mesma escala é, em ordem de tamanho: **assentamentos
  (60), elenco além do núcleo (até milhares, em camadas), sementes/eventos/
  mistérios/fatos/relações em registro, dinâmica em arquivo de taxa, e a
  conversão de tudo que hoje é prosa em tabela com ID e fonte.**
- Ordem proposta: fundação comum → Jianghu completo → Abismo Carmesim →
  Terras Feras → mundo amarrado, cada onda fechando no piso da seção 9.1
  antes da próxima abrir.
