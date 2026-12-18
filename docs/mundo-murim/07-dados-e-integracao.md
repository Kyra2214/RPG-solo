# Samcheon — 07. Dados e Integração

> **Estado deste documento:** proposta de mapeamento para o segundo mundo do RPG Solo. Invenção nova está marcada **[PROPOSTO]**. Folha de cânone [PROPOSTO] usada por consistência: mundo **Samcheon** ("Três Céus"), **Mar das Três Marés**; **Murim / Império de Cheongun / Imperador Seo Mun-gyeol**; **Abismo Carmesim / Rei dos Demônios Yeo Hwa-ran**, fronteira norte do Murim pelo **Estreito do Véu** e pela **Ponte de Ossos**; **Terras Feras / Rei das Bestas Baek Ho-jun**, fronteira sul pelo **Rio de Sangue** e pela **Floresta de Fronteira**.
>
> **Documento ≠ implementação.** Este documento propõe dado e ordem de trabalho. Não afirma que entidade, arquivo ou tela exista no app, e não promete código, prazo ou entrega.

---

## 1. Decisão do autor: Imperador é, mecanicamente, o rei

**Decisão do autor (não é proposta): o Imperador é, mecanicamente, o rei.** Não muda nada na simulação nem no esquema — só o nome/título.

- O governante supremo de cada continente ocupa, no esquema de dados e na simulação, exatamente o lugar de **rei/governante** que o motor de Mythralis já tem: sucessão, tributo, convocação, diplomacia, guerra e tratado operam sobre esse lugar, sem entidade nova e sem mecânica separada por causa do título.
- O que muda é só o título exibido por continente: **Imperador** no Murim (Seo Mun-gyeol), **Rei dos Demônios** no Abismo Carmesim (Yeo Hwa-ran) e **Rei das Bestas** nas Terras Feras (Baek Ho-jun). Título é campo de exibição do governante/continente, não tipo novo de entidade.
- Consequência para o mapeamento abaixo: **não** se propõe entidade `imperio` acima de `reino`, nem `imperador` acima de rei/governante. Onde este documento diz "governante supremo", leia-se o rei/governante do motor com título local.
- O autor cogitou inserir o Murim em Mythralis e **descartou**: Samcheon segue como **segundo mundo separado**. Reaproveitar esquema e lugar mecânico não é fundir os mundos nem misturar dados.

---

## 2. Premissas herdadas de Mythralis

O que Samcheon reaproveita como premissa, sem redesenhar:

- **Motor determinístico decide; IA só narra.** Dado é estado do motor; narração não cria campo, número ou fato.
- **IDs permanentes:** entidade mantém o mesmo ID ao mudar de dono, posto, reino de cultivo ou estado. Nome exibido pode mudar; ID, não.
- **Camadas de informação:** público, local, restrito, secreto.
- **Estado de certeza:** fato do motor ≠ crença de personagem ≠ lacuna explícita.
- **Esquema de dados texto com `|`** como formato do molde, no espírito do molde de Mythralis em `rules/src/main/resources/mundos/mythralis/` (120 arquivos).
- **Entidades existentes:** `reino`, `cidade`, `assentamento`, `npc`, `faccao`, `rota`, `relogio`, `evento`, `semente`, `misterio`, `fato`, `reputacao`, `canal`, `cena`.
- **Simulação:** blocos de 10 anos como unidade de história, níveis de relevância 1 (nações/reis), 2 (heróis/NPCs secundários), 3 (resto), relógios, crônica.
- **Sistema próprio:** atributos, perícias 0–5, pontos de evolução/status/habilidade por nível, testes por pontos com chance calculada pelo motor (mapeamento do cultivo em `05-cultivo-e-progressao.md`, §10).
- **37 módulos por reino** como espírito de organização de Mythralis — adaptado a 3 continentes na §8, não copiado módulo a módulo.

---

## 3. Mapeamento para o esquema existente

Princípio: **reaproveitar antes de inventar.** Entidade nova só onde a existente não guarda o estado sem mentir (ver §4).

### 3.1. Tabela geral

| Entidade existente | Uso em Samcheon | Observação |
|---|---|---|
| `reino` | Cada continente como unidade política maior: Murim/Império de Cheongun, Abismo Carmesim, Terras Feras | Governante supremo no lugar mecânico de rei (§1); título é exibição. Não criar entidade `continente` separada sem necessidade — ver §4.6 |
| `cidade` | Cidade murim, cidade-porto do Estreito, cidade de fronteira, capital de casa/tribo maior | Muda de dono sem mudar ID; dono atual é campo, não identidade |
| `assentamento` | Aldeia, posto de fronteira, acampamento de tribo, filial de seita, porto menor | Escala abaixo de cidade; pode crescer/cair de categoria mantendo ID |
| `npc` | Governante, líder de facção, mestre, discípulo, emissário, jovem mestre, personagem antigo do jogador | Inclui reino de cultivo, facção, posto, dívida e reputação por referência |
| `faccao` | Seita, clã, casa demoníaca, tribo fera, Aliança de seitas [PROPOSTO], Culto Demoníaco humano | Tipo de facção é campo; função (líder, ancião, membro) é comum |
| `rota` | Estrada, rota de caravana, travessia do Estreito do Véu, Ponte de Ossos como passagem, trilha da Floresta de Fronteira, rota marítima do Mar das Três Marés | Rota aberta/cortada/ disputada alimenta preço, rumor e guerra |
| `relogio` | Relógios nomeados de `06`, §8 (`clock.<slug>`) | Fases, gatilhos e pistas públicas como campos |
| `evento` | Batalha, cerco, torneio, sucessão, quebra de tratado, queda de cidade | Evento ocorrido vira fato/crônica; evento futuro é relógio, não evento |
| `semente` | Sementes geradas por estado (`06`, §10) | Semente guarda estado gerador; ignorada, expira ou vira fato |
| `misterio` | Manual perdido, reino real de ancião, identidade de espião, origem de técnica | Mistério tem verdade do motor, crenças e camada de informação |
| `fato` | Fato de crônica: morte, conquista, juramento quebrado, dívida criada/paga | Fato é imutável; interpretação muda, fato não |
| `reputacao` | Face por audiência: seita, Aliança, corte imperial, fronteira, continente inimigo | Relação entre NPC/facção e audiência, não atributo solto |
| `canal` | Canal de rumor/informação: mercado, taverna, caravana, emissário, refugiado, ordem oficial | Canal tem velocidade, alcance e distorção [PROPOSTO como campos] |
| `cena` | Cena jogável ancorada em lugar, NPCs presentes e camada de informação do jogador | Cena consome estado; não cria estado fora do motor |

### 3.2. Campo a campo (linhas gerais)

Sem fechar esquema final — campos abaixo são o mínimo conceitual para o dado não mentir. Nome exato de campo, tipo e obrigatoriedade são decisão de implementação posterior.

**`reino` (continente/império):** ID; nome exibido; título do governante (Imperador / Rei dos Demônios / Rei das Bestas); governante atual (ref. `npc`, no lugar de rei); capital (ref. `cidade`); estado de relação com cada outro reino (guerra, guerra de fronteira, trégua, tensão); tratado vigente (ref., se existir — ver §4.4); camada de informação do que é público sobre ele.

**`cidade` / `assentamento`:** ID; nome; reino dono atual; facção controladora local (se houver); fronteira associada (norte/sul/nenhuma); população em faixa/agregado (relevância 3); função (porto, mercado, fortaleza, sede de seita/clã/tribo); estado (íntegra, cercada, ocupada, arruinada, reconstruindo); rotas ligadas.

**`npc`:** ID; nome; raça (do catálogo de 50, sem sub-raça); continente de origem; idade/faixa; reino de cultivo e estágio (escala de `05`); via (ortodoxa/demoníaca/bestial); facção e posto (externo/interno/pessoal/ancião/líder ou equivalente); mestre/linhagem (ref., ver §4.3); relevância (1/2/3); vivo/morto/desaparecido/em reclusão; localização conhecida (cidade/assentamento) e localização real, se diferirem (camada secreta); reputações e dívidas por referência; marcador de personagem antigo do jogador, quando for o caso.

**`faccao`:** ID; nome; tipo (seita, clã, casa, tribo, aliança, culto, corte); reino/continente; sede; líder atual (ref. `npc`); técnica assinatura (ref., ver §4.1); estado (ativa, rachada, extinta, ocupada, em guerra); relação com governante (tributo em dia/atrasado/recusado); relação com outras facções; camada de informação dos segredos dela.

**`rota`:** ID; nome; origem/destino; tipo (estrada, ponte, estreito, rio, floresta, mar); estado (aberta, perigosa, cortada, disputada); quem controla cada ponta; custo/tempo em faixa [PROPOSTO]; canal de rumor que ela carrega.

**`relogio`:** ID `clock.<slug>`; nome; fases; gatilhos; pistas públicas por fase; estado atual; o que muda no mundo ao fechar; camada de informação de cada fase.

**`evento` / `fato`:** ID; tipo; data (ano/estação/bloco); participantes (refs.); lugar; resultado; camada de informação; fato derivado para crônica. Evento é o acontecimento; fato é o registro imutável dele.

**`semente`:** ID; estado gerador (refs. a relógio/facção/cidade/dívida); lugar; NPCs envolvidos; janela de validade; desfecho se ignorada.

**`misterio`:** ID; pergunta; verdade do motor (secreta); crenças por audiência; pistas e canais; estado (aberto, resolvido para quem, ainda secreto para quem).

**`reputacao`:** sujeito (npc/facção); audiência (facção, corte, fronteira, continente); valor/faixa; origem (fato que gerou); camada (face é pública por definição, mas o motivo pode ser restrito).

**`canal`:** ID; tipo; alcance; velocidade/atraso [PROPOSTO]; distorção típica; quem controla (se alguém).

**`cena`:** ID; lugar; participantes; camada de informação do jogador na cena; estado que a cena pode consumir/alterar via motor. Cena não guarda verdade própria.

---

## 4. O que exigiria entidade nova [PROPOSTO]

Cada proposta abaixo traz justificativa e a alternativa de reaproveitar existente — porque entidade nova custa esquema, exportação, simulação e manutenção. Nenhuma está aprovada por este documento; são candidatas para decisão do autor/implementação.

### 4.1. Técnica / manual [PROPOSTO]

- **Justificativa:** técnica tem família (espada/punho/palma/passos etc.), grau, pré-requisito de reino, via e dono/linhagem; manual é objeto com cópias, estado (completo/incompleto/falso), dono atual e histórico de roubo. Guardar isso como texto solto em `npc`/`faccao` impede simular roubo, cópia, segredo e mercado negro.
- **Alternativa de reaproveitamento:** técnica como `fato`/`misterio` e manual como item narrativo de cena. Funciona para menção; falha para estado (quem tem a cópia? ela é falsa? quem sabe?). Se o jogo não for simular manual como objeto, não criar entidade.
- **Forma candidata:** `technique.<slug>` para a técnica e, só se necessário, registro de cópia/manual ligado a ela.

### 4.2. Reino de cultivo [PROPOSTO — provavelmente campo, não entidade]

- **Justificativa para entidade:** se reino tiver regra própria (longevidade, teto, custo de avanço por reino/raça), uma tabela de reinos evita repetir regra em cada NPC.
- **Alternativa (preferida neste documento):** reino e estágio como **campo fechado** de `npc` (escala de 8 reinos de `05`), com tabela de regras no motor/documento. Entidade só se a tabela virar dado editável do molde.

### 4.3. Linhagem de mestre [PROPOSTO]

- **Justificativa:** cadeia mestre → discípulo pessoal carrega técnica, segredo, dívida e vingança herdada. Relação simples "mestre atual" em `npc` não guarda cadeia nem dívida herdada por geração.
- **Alternativa:** campo `mestre` em `npc` + `fato` para morte/vingança. Resolve um nível; linhagem longa vira consulta recursiva frágil. Criar entidade só se herança de dívida/técnica for simulada de verdade.

### 4.4. Tratado [PROPOSTO]

- **Justificativa:** tratado tem partes, termos, prazo, garantia, cláusula de quebra e estado (vigente, vencendo, quebrado, negado). É objeto diplomático com relógio próprio (`clock.tratado-norte`, `clock.tratado-sul`).
- **Alternativa:** estado de relação em `reino` + `evento` de assinatura/quebra + `relogio` de vencimento. Resolve trégua simples; falha quando termos/garantias precisam ser consultados por negociação e troca de prisioneiros.

### 4.5. Território / fronteira [PROPOSTO]

- **Justificativa:** fronteira norte (Estreito do Véu/Ponte de Ossos) e sul (Rio de Sangue/Floresta de Fronteira) têm estado próprio (quem segura a Ponte, que margem é de quem) que não é só soma das cidades.
- **Alternativa:** fronteira como conjunto de `cidade`/`assentamento`/`rota` com dono atual, e estado derivado. Provavelmente suficiente no início; entidade de território só se conquista parcial (margem, floresta, passagem) precisar de dono sem cidade.

### 4.6. Tributo / convocação [PROPOSTO]

- **Justificativa:** tributo devido/pago/atrasado e convocação emitida/atendida/recusada são obrigações com prazo, valor/força pedida e consequência — o coração da relação governante↔facção (no lugar mecânico de rei, §1).
- **Alternativa:** campos de estado em `faccao` (tributo em dia/atrasado) + `evento` de cobrança/convocação + `relogio` de prazo. Resolve o presente; histórico de obrigação (quem deve o quê desde quando) pede entidade ou registro próprio.

### 4.7. O que explicitamente NÃO vira entidade nova

- **Imperador/império:** decisão do autor, §1 — lugar de rei, título de exibição.
- **Continente:** começa como `reino`; entidade separada só se geografia e política precisarem divergir (ex.: território sem dono entre continentes). [PROPOSTO como não-criação inicial]
- **Face:** é `reputacao` por audiência, não atributo novo.
- **Dívida de sangue / juramento:** começa como `fato` + relação entre NPCs/facções com estado; entidade própria só se cobrança/herança for simulada em detalhe. [PROPOSTO]

---

## 5. IDs permanentes propostos [PROPOSTO]

Regras: minúsculas, sem acento, slug com hífen, prefixo de tipo, ID nunca reutilizado nem renomeado quando nome/dono muda.

| Prefixo | Uso | Exemplos reais (folha de cânone) |
|---|---|---|
| `continent.` | Só se continente virar entidade separada de `reino` (§4.7); reservado, não usado no início | `continent.murim`, `continent.abismo-carmesim`, `continent.terras-feras` |
| `kingdom.` | `reino` (continente/império no lugar mecânico) | `kingdom.cheongun`, `kingdom.abismo-carmesim`, `kingdom.terras-feras` |
| `city.` | `cidade` | `city.ponte-de-ossos` [PROPOSTO como cidade-ponte, se existir como cidade], capitais a nomear em documento próprio |
| `settlement.` | `assentamento` | `settlement.estreito-do-veu` [PROPOSTO como posto/porto], `settlement.floresta-de-fronteira` [PROPOSTO] |
| `faction.` | `faccao` (seita/clã/casa/tribo/culto/aliança) | `faction.culto-demonico` [PROPOSTO], demais seitas/clãs/tribos a nomear |
| `npc.` | `npc` | `npc.seo-mun-gyeol`, `npc.yeo-hwa-ran`, `npc.baek-ho-jun` |
| `route.` | `rota` | `route.ponte-de-ossos`, `route.estreito-do-veu`, `route.rio-de-sangue`, `route.mar-das-tres-mares` |
| `clock.` | `relogio` | `clock.exploracao-imperial`, `clock.guerra-ponte-de-ossos`, `clock.sucessao-imperial` (lista completa em `06`, §8) |
| `seed.` | `semente` | `seed.escolta-de-tributo`, `seed.manual-do-refugiado` [PROPOSTO] |
| `technique.` | Técnica, se entidade for criada (§4.1) | `technique.<familia>-<nome>` [PROPOSTO, sem técnica nomeada ainda] |
| `event.` / `fact.` | `evento` / `fato` | `event.<slug-com-ano>` [PROPOSTO] |
| `mystery.` | `misterio` | `mystery.manual-perdido` [PROPOSTO] |
| `treaty.` | Tratado, se entidade for criada (§4.4) | `treaty.tregua-do-veu` [PROPOSTO] |

Notas:

- Slug deriva do nome na criação e **congela**: se a cidade da Ponte de Ossos for conquistada e renomeada pelos demônios, o ID continua o mesmo; nome exibido vira campo com camada de informação (cada lado chama de um jeito).
- Personagem antigo do jogador mantém o `npc.` dele ao persistir (ver `06`, §11).
- Prefixo em inglês ou português é decisão de esquema a fechar uma vez, espelhando o que Mythralis já usa — este documento propõe os prefixos acima e registra a decisão como pendente, não como fato do código atual.

---

## 6. Molde proposto [PROPOSTO]

### 6.1. Caminho e espírito

Molde em `rules/src/main/resources/mundos/samcheon/` [PROPOSTO], espelhando `rules/src/main/resources/mundos/mythralis/` (120 arquivos): mesmo formato de dados texto com `|`, mesma ideia de manifesto/hash e exportação, conteúdo próprio de Samcheon. Espelhar estrutura não é copiar conteúdo nem fundir mundos (§1).

### 6.2. Estrutura de pastas candidata [PROPOSTO]

```text
rules/src/main/resources/mundos/samcheon/
  manifesto.*            (nome/versão do molde, hash, contagem de arquivos)
  continentes/           (reino: Cheongun, Abismo Carmesim, Terras Feras)
  cidades/
  assentamentos/
  faccoes/               (seitas, clãs, casas, tribos, culto, aliança)
  npcs/                  (relevância 1–2 nomeados; relevância 3 como agregado)
  rotas/
  relogios/
  eventos/               (história inicial / crônica de partida)
  sementes/
  misterios/
  fatos/
  reputacoes/
  canais/
  cenas/
  tecnicas/              (só se §4.1 for aprovado)
  tratados/              (só se §4.4 for aprovado)
```

Nomes exatos de pasta/arquivo devem espelhar os de Mythralis quando a implementação começar; a lista acima é mapa conceitual, não árvore aprovada.

### 6.3. Manifesto, hash e exportação

- **Manifesto:** identifica molde, versão, mundo (`samcheon`) e inventário de arquivos, para o app saber o que carregou e detectar molde incompleto/adulterado.
- **Hash:** integridade do molde exportado, no mesmo espírito de Mythralis; hash muda quando dado muda, e mudança de hash sem mudança de versão é erro a investigar, não detalhe.
- **Exportação:** gerar o molde a partir da fonte de design (documentos/dados de trabalho) de forma repetível, com validação: ID duplicado, referência quebrada (facção sem líder, cidade sem reino, relógio sem gatilho), raça fora do catálogo de 50, sub-raça indevida, humano fora do Murim. Validação reprova exportação; não "corrige" em silêncio.
- **Lacuna explícita:** formato exato do manifesto, algoritmo de hash e ferramenta de exportação seguem o que Mythralis já faz; este documento não inventa um segundo padrão.

---

## 7. Documento, implementação e integração atual

### 7.1. O que é documento (agora)

- `05-cultivo-e-progressao.md`: escala, vias, técnicas, manuais, postos, torneios e mapeamento sobre o sistema próprio.
- `06-simulacao-mundo-vivo.md`: tempo, guerra, tributo/convocação, diplomacia, sucessão, relógios, sementes e persistência.
- Este `07`: mapeamento de dados, entidades candidatas, IDs, molde proposto e plano em fases.
- Folha de cânone [PROPOSTO]: nomes e geografia de partida. Nome em documento não é dado carregado pelo app.

### 7.2. O que ainda não é implementação

Sem prometer código: não há, por este documento, molde `samcheon/` criado, entidade nova aprovada, simulação de três continentes rodando, cultivo no sistema de testes, tela de escolha com Samcheon jogável, nem NPC/facção/cidade de Samcheon em dado. Cada item desses é trabalho futuro com decisão e teste próprios.

### 7.3. Integração parcial atual e o que faltaria

Premissa dada: a integração atual é parcial — o app usa o módulo `world` só na escolha do mundo (MI-09), e o mundo existente é Mythralis. Para Samcheon sair de documento, faltaria, em linhas gerais e sem ordem prometida:

1. Decidir entidades novas (§4) e fechar esquema/IDs (§5).
2. Criar o molde `samcheon/` (§6) com dado inicial mínimo e validação.
3. Ensinar a simulação a rodar três continentes com fronteiras norte/sul, tributo/convocação e relógios de `06` — reaproveitando o lugar de rei para os três governantes (§1).
4. Ligar cultivo/técnica/manual ao sistema próprio (atributos/perícias 0–5/pontos/testes) conforme mapeamento e lacunas de `05`, §10.
5. Fazer cena/narração consumir camada de informação e estado de certeza de Samcheon sem vazar secreto.
6. Persistência de personagem como NPC e continuidade entre campanhas (`06`, §11).
7. Testes: dado válido, simulação determinística (mesma semente/estado → mesmo resultado), ID permanente sob conquista/sucessão, e não-regressão de Mythralis.

---

## 8. Plano de módulos em fases [PROPOSTO]

No espírito dos 37 módulos por reino de Mythralis, adaptado a **3 continentes**: em vez de repetir tudo por reino, módulos comuns uma vez + conteúdo por continente. Ordem sugerida; cada fase fecha por critério verificável, não por sensação de pronto.

### Fase 0 — Decisões de esquema

- Fechar: entidades novas (§4), prefixos de ID (§5), campos mínimos (§3.2), título de governante como exibição (§1).
- **Critério de fechamento:** documento de esquema aprovado pelo autor; nenhuma entidade "talvez" restante sem dono da decisão.

### Fase 1 — Molde mínimo jogável em dado

- `reino` ×3, capitais e cidades/assentamentos de fronteira, facções principais (incl. Culto Demoníaco humano), NPCs relevância 1 (três governantes) e 2 essenciais, rotas da Ponte/Estreito/Rio/Floresta/Mar.
- **Critério:** molde exporta com manifesto/hash, validação passa (sem referência quebrada, sem sub-raça, humano só no Murim) e carrega sem tocar Mythralis.

### Fase 2 — Mundo vivo básico

- Relógios nomeados (`06`, §8), tributo/convocação, estado de relação entre continentes, guerra de fronteira e cidade mudando de mão, crônica e eco por canal.
- **Critério:** simulação determinística em estação/ano/bloco muda estado de forma repetível e registrada em fato/crônica; jogador descobre por camada de informação, não por vazamento.

### Fase 3 — Cultivo no sistema próprio

- Reino/estágio, via, técnica/domínio, manual como estado (se aprovado), desvio/reclusão/gargalo ligados a atributos/perícias/pontos/testes.
- **Critério:** avanço, desvio e torneio são decididos pelo motor com chance calculada; IA narra sem fechar número; lacunas de `05`, §10.4, fechadas ou explicitamente adiadas.

### Fase 4 — Sociedade marcial

- Postos de seita/clã/tribo, recrutamento/prova, mestre/linhagem, face por audiência, dívida de sangue/juramento, torneios com chaveamento simulado.
- **Critério:** jogador fraco entra numa seita, sobe de posto/reino por estado simulado e atrai dívida/convocação coerentes; NPC faz o mesmo fora da vista.

### Fase 5 — Diplomacia e sucessão completas

- Emissário, tratado e quebra, troca de prisioneiros, sucessão de governante/líder/Demônio Celestial, exploração imperial como relógio de longo prazo.
- **Critério:** tratado assina, vence e quebra por estado; sucessão muda governante sem trocar ID de reino/facção; fronteira reage à fraqueza sucessória.

### Fase 6 — Persistência e continuidade

- Personagem antigo como NPC, NPCs recorrentes entre campanhas, bloco de 10 anos entre histórias.
- **Critério:** trocar de história e voltar encontra o mundo avançado e o personagem antigo no estado simulado (vivo, ancião, morto ou lenda), com crônica que explica.

### Fase 7 — Conteúdo por continente (expansão contínua)

- Módulos de conteúdo por continente no espírito dos 37 por reino: geografia, facções, especialistas, técnicas, recursos, mistérios e sementes de Cheongun, Abismo Carmesim e Terras Feras, um continente de cada vez sem quebrar os outros.
- **Critério por módulo:** dado válido, relógio/semente ligado a estado (não roteiro), camada de informação revisada e não-regressão dos módulos anteriores.

---

## 9. Lacunas explícitas

1. Nome exato de campos, tipos e obrigatoriedade no formato texto com `|`.
2. Prefixos de ID em inglês vs. português, conforme padrão real de Mythralis.
3. Quais entidades de §4 nascem de fato — decisão do autor/implementação.
4. Capitais, seitas, clãs, tribos e técnicas nomeadas além da folha de cânone.
5. Manifesto/hash/exportação: seguir Mythralis, sem segundo padrão inventado aqui.
6. Ordem real e esforço de implementação: este plano sugere ordem e critério; não promete código nem prazo.
