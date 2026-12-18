# Samcheon — 06. Simulação do Mundo Vivo

> **Estado deste documento:** proposta de design para o segundo mundo do RPG Solo. Invenção nova está marcada **[PROPOSTO]**. Folha de cânone [PROPOSTO] usada por consistência: mundo **Samcheon** ("Três Céus"), **Mar das Três Marés**; **Murim / Império de Cheongun / Imperador Seo Mun-gyeol**; **Abismo Carmesim / Rei dos Demônios Yeo Hwa-ran**, fronteira norte do Murim pelo **Estreito do Véu** e pela **Ponte de Ossos**; **Terras Feras / Rei das Bestas Baek Ho-jun**, fronteira sul pelo **Rio de Sangue** e pela **Floresta de Fronteira**.
>
> **Contrato do app:** motor determinístico decide dados, estado e consequências; IA só narra. Simulação é estado do motor. Rumor, cena e crônica são formas de o jogador **descobrir** estado — nunca de criá-lo.
>
> **Documento ≠ implementação.** Nada aqui afirma que esta simulação já roda no app. Ver `07-dados-e-integracao.md`.

---

## 1. Decisão do autor: Imperador é, mecanicamente, o rei

**Decisão do autor (não é proposta): o Imperador é, mecanicamente, o rei.** Não muda nada na simulação nem no esquema — só o nome/título.

- O governante supremo de cada continente ocupa, na simulação, exatamente o lugar de **rei/governante** que o motor de Mythralis já tem: sucessão, tributo, convocação, diplomacia, guerra e tratado funcionam sobre esse lugar, sem mecânica nova por causa do título.
- O que muda é só o título exibido por continente: **Imperador** no Murim (Seo Mun-gyeol, Império de Cheongun), **Rei dos Demônios** no Abismo Carmesim (Yeo Hwa-ran) e **Rei das Bestas** nas Terras Feras (Baek Ho-jun).
- Consequência prática para este documento: onde Mythralis simula "rei", Samcheon simula o governante supremo do continente, com o título local na narração e nos dados de exibição. Nenhuma regra abaixo cria um sistema separado de "império" acima do sistema de reino/governante.
- O autor cogitou inserir o Murim em Mythralis e **descartou**: Samcheon segue como **segundo mundo separado**, com simulação própria. Reaproveitar o lugar mecânico de rei não é fundir os mundos.

O mesmo vale para o mapeamento de dados em `07-dados-e-integracao.md`.

---

## 2. Princípios do mundo vivo em Samcheon

Decisões do autor que esta simulação precisa honrar:

1. **Três continentes, sem sub-raças.** Humanos só no Murim; 21 raças de demônios no Abismo Carmesim; 28 raças de feras nas Terras Feras; catálogo de 50 raças-base reaproveitado.
2. **O mundo evolui sem o jogador saber.** Guerra, sucessão, torneio e queda de seita acontecem fora da vista. O jogador descobre por rumor, ordem, refugiado, preço e consequência — não por painel onisciente.
3. **Nada forçado.** Nenhum evento de simulação obriga o jogador a cruzar fronteira, aceitar convocação sem escolha, ou seguir roteiro. O mundo pressiona; o jogador decide; a consequência é simulada.
4. **Começo fraco, subida longa.** Jogador começa fraquinho numa seita (ver `05-cultivo-e-progressao.md`) e o mundo já está girando antes dele.
5. **Personagem persiste.** Quem o jogador abandona ao trocar de história continua no mundo como NPC simulado (§11).
6. **Guerra é o normal.** Tratado é trégua temporária entre continentes que, no fundo, nunca se dão bem. Território muda de mão nos dois sentidos: humanos tomam terra demoníaca/fera; demônios e feras tomam terra humana.
7. **Governante supremo controla o continente.** Cada um cobra tributo das facções internas — no Murim, até o Culto Demoníaco humano deve tributo ao Imperador — e convoca especialistas/facções para a guerra. O Imperador é o unificador picareta que, no futuro do mundo, decide explorar os outros continentes.
8. **Evento chega por localização, não por roteiro.** Se a seita/cidade do jogador fica perto da fronteira e a fronteira pega fogo, a guerra vem até ele. Se ele está no interior cultivando, ouve rumor e preço subindo.

---

## 3. Granularidade do tempo

### 3.1. Relação com Mythralis

Mythralis simula em **blocos de 10 anos** (demografia, sucessão, política, relógios, crônica), com níveis de relevância e camadas de informação. Esse bloco é a unidade de **história do mundo**: serve para gerar passado, envelhecer gerações e mover nações entre campanhas.

Samcheon precisa de duas coisas ao mesmo tempo:

- **História longa** (antes do jogador, entre campanhas, durante reclusão longa): bloco de 10 anos, como Mythralis.
- **Campanha viva** (o jogador está jogando semana a semana): granularidade menor, para que guerra, torneio e convocação cheguem em ritmo de sessão, não de década.

### 3.2. Escalas propostas [PROPOSTO]

| Escala | Quando roda | O que simula |
|---|---|---|
| **Cena / dia** | Durante o jogo, por ação do jogador | Testes, combate, diálogo, viagem curta, gasto de recurso. Não é "simulação de mundo"; é o motor de cena |
| **Estação** [PROPOSTO] | Ao fechar um arco, viagem longa, reclusão curta ou salto de tempo pedido | Preços locais, rumor que viaja, torneio próximo, movimento de fronteira menor, recrutamento de seita, dívida vencendo |
| **Ano** [PROPOSTO] | Reclusão longa, salto entre arcos, fechamento de ano de campanha | Tributo anual, convocação e resposta, campanha de guerra da estação de guerra, sucessão menor, jovens mestres subindo de reino/estágio, safra/refugiados |
| **Bloco de 10 anos** | Geração de mundo, intervalo entre campanhas, reclusão de ancião, "o que aconteceu enquanto eu não jogava" | Demografia, sucessão de governantes e líderes, ascensão/queda de facções, território que mudou de mão, especialistas que viraram anciãos ou morreram, crônica de década |

Regras de uso:

- **A escala maior contém a menor.** Um bloco de 10 anos pode ser resumido sem detalhar cada estação; mas o que o bloco decidiu (cidade caiu, líder morreu) não pode ser desfeito por uma estação posterior.
- **Jogador presente muda a resolução, não a verdade.** Perto do jogador, simula-se em detalhe (NPC nomeado, cidade específica). Longe, simula-se em agregado (facção, continente) e o detalhe só nasce quando o jogador chega — coerente com o que o agregado já decidiu.
- **Salto de tempo é escolha com preço.** Reclusão, viagem e "passar o ano treinando" avançam relógios. O jogador pode escolher; não pode escolher que o mundo pare.
- **Números de taxa são lacuna explícita** (natalidade, mortalidade, chance de guerra por ano, velocidade de rumor): até existirem como dado/regra do motor, nenhum valor é inventado em narração.

### 3.3. O que simula em cada escala (detalhe)

**Estação:** mercado e preço local; caravana/rota aberta ou cortada; rumor nasce e viaja por canal; torneio anunciado/inscrição; patrulha de fronteira, incursão menor; discípulo recrutado/expulso; elixir em estoque ou em falta; dívida cobrada.

**Ano:** tributo cobrado e pago/recusado; convocação emitida e atendida/recusada; campanha militar (avanço, cerco, retirada); tratado assinado/quebrado; sucessão de líder de seita/clã/tribo; especialista sobe de reino ou morre; cidade muda de mão ou é retomada; fluxo de refugiados; safra boa/ruim mexe em preço e recrutamento.

**Bloco de 10 anos:** demografia e idade das coortes; sucessão de governante supremo; facção nasce, cresce, cai ou vira outra coisa; fronteira redesenhada; geração de jovens mestres vira anciã; manual perdido muda de dono ou some; crônica resume a década em fatos que viram rumor histórico; personagem antigo do jogador envelhece como NPC.

---

## 4. Guerra, território e fronteiras

### 4.1. Estado de guerra como normal

[Proposto, como formalização da decisão do autor] Cada par de continentes tem um **estado de relação** simulado: guerra aberta, guerra de fronteira (incursões sem campanha maior), trégua/tratado, tensão sem guerra declarada. O estado padrão de longo prazo tende à guerra de fronteira; tratado é exceção temporária com prazo e preço (§6). Paz permanente não é estado esperado deste mundo.

### 4.2. Fronteiras

- **Norte — Murim × Abismo Carmesim:** Estreito do Véu e Ponte de Ossos. Ponte é gargalo: quem segura a Ponte controla passagem, pedágio, espionagem e invasão. Estreito é rota de barco, contrabando e desembarque. Perder a Ponte é evento continental; perder aldeia da margem é evento regional que vira rumor.
- **Sul — Murim × Terras Feras:** Rio de Sangue e Floresta de Fronteira. Rio é linha e recurso (travessia, pesca, erva de margem); floresta é território poroso onde tribo, caçador, seita de fronteira e fera disputam sem linha limpa. Aqui a fronteira anda por ocupação, não só por batalha.
- **Abismo Carmesim × Terras Feras:** [PROPOSTO] contato pelo Mar das Três Marés e por rotas marítimas disputadas; sem fronteira terrestre comum com o Murim no meio, a guerra entre eles é naval, de rota e de porto — e pode respingar no Murim como refugiado, pirataria e preço.

### 4.3. Conquista e cidade que muda de mão

Sequência simulável de uma conquista [PROPOSTO]:

1. **Pressão:** incursões, corte de rota, preço de grão/elixir sobe, refugiado começa a sair.
2. **Campanha:** força convocada se move; especialistas nomeados (relevância 1–2) aparecem no tabuleiro; cidade-alvo entra em cerco ou batalha de campo.
3. **Queda ou defesa:** motor decide por força, suprimento, especialista presente, muralha e acaso controlado. Jogador presente pode pesar — dentro do número, não acima dele.
4. **Ocupação:** novo dono cobra tributo, troca guarda, pode manter ou expulsar facção local, pode profanar ou respeitar templo/seita. População foge, fica ou colabora — cada escolha vira reputação e semente.
5. **Eco:** crônica registra; rumor viaja; preço reage; governante do lado perdedor convoca resposta ou negocia trégua; dívida de sangue nasce para linhagens atingidas.

Cidade que muda de mão **continua sendo a mesma cidade** (ID permanente, ver `07`): muda dono, guarda, tributo e humor — não nasce cidade nova com nome igual.

### 4.4. Refugiados e preços

- **Refugiado** é fluxo simulado com origem, destino e causa: gente de cidade caída aparece na estrada, na porta da seita, no mercado da cidade vizinha. Traz rumor de primeira mão, doença, mão de obra, talento recrutável e, às vezes, espião ou manual escondido na trouxa.
- **Preço** reage a rota cortada, cerco, safra, tributo e demanda de guerra (arma, elixir, erva, núcleo). Preço é número do motor/mercado; a IA narra a fila e o comerciante que baixa a voz. Tabela de preços é lacuna explícita até existir dado (ver `05`, §5.3).

---

## 5. Tributo e convocação

### 5.1. Tributo

- Cada governante supremo — no lugar mecânico de rei, §1 — cobra tributo das facções e territórios do próprio continente: seitas, clãs, casas, tribos, cidades. No Murim, isso inclui o Culto Demoníaco humano: ele pode ser temido, mas deve tributo como os outros; é assim que o Imperador picareta mantém a mão em todo mundo.
- **Forma do tributo** [PROPOSTO]: recurso de cultivo (elixir, erva, núcleo, manual copiado), ouro/prata, grão, serviço (escolta, guarda de fronteira), discípulo/servo enviado à corte, informação. Facção rica em técnica paga em técnica; facção de fronteira paga em sangue guardando passagem.
- **Ciclo:** cobrança em escala de ano (§3), com anúncio, prazo, entrega ou atraso. Atraso vira dívida com o trono; dívida com o trono vira convocação mais dura ou visita de cobrador especialista.

### 5.2. Convocação

- Em guerra ou ameaça, o governante convoca facções e especialistas: "protejam a fronteira", "segurem a Ponte de Ossos", "apresentem-se com tantos discípulos". A ordem desce a hierarquia: governante → facção → líder → mestre → discípulo. É assim que a guerra chega ao jogador sem roteiro: a ordem chega à seita dele.
- **Convocação é hierarquia do mundo, não script de campanha.** Se não há guerra, não há convocação. Se o jogador está longe e é fraco, a seita pode mandar outros. Se ele virou Pico, o nome dele está na lista.
- Convocação tem prazo, destino, força pedida e recompensa/punição conhecidas ou estimáveis (camada de informação conforme posto).

### 5.3. Recusa e consequências

Recusar é permitido — e simulado:

| Recusa | Consequência típica [PROPOSTO] |
|---|---|
| Atrasar tributo | Multa em recurso, cobrador, face perdida na corte |
| Esconder produção/discípulo | Se descoberto: punição exemplar, tributo aumentado, espião plantado |
| Recusar convocação menor | Reputação com governante cai; próxima convocação vem maior; facção rival ganha o favor |
| Recusar convocação de guerra | Acusação de traição; cerco político, corte de rota/mercados, líder chamado à corte |
| Rebelião aberta | Guerra interna: governante convoca as outras facções contra a rebelde; vizinhos continentais aproveitam |

Nenhuma consequência é automática em cena: ela entra como relógio/ordem/rumor e chega ao jogador pela camada de informação dele. E recusa de NPC também acontece fora da vista: seita que recusou tributo há três anos explica por que a estrada está cheia de soldados hoje.

---

## 6. Diplomacia

- **Emissário:** NPC nomeado (relevância 2, às vezes 1) que viaja por rota com proposta, presente, ameaça velada e prazo. Emissário pode ser recebido, humilhado, preso, morto ou comprado — cada desfecho é fato com eco.
- **Negociação:** troca simulável de território, prisioneiro, recurso, casamento/aliança, passagem, tributo de fronteira, manual ou técnica. Aceitação é decisão do motor a partir de poder, custo, reputação e estado da guerra — não gentileza narrativa.
- **Tratado:** trégua temporária com termos, prazo, garantia (refém, casamento, fortaleza desmilitarizada, tributo de paz) e cláusula de quebra. Tratado não apaga dívida de sangue; só congela a cobrança oficial.
- **Quebra de tratado:** quem quebra ganha vantagem imediata e paga em reputação continental: próximo tratado custa garantia maior, emissário futuro viaja com escolta, facções neutras escolhem lado. Quebra pode ser negada ("foi facção sem ordem") — estado de certeza separa fato, alegação e crença de cada lado.
- **Troca de prisioneiros:** especialista capturado vale mais que soldado; discípulo pessoal capturado é alavanca sobre o mestre. Troca pode incluir corpo de morto importante, manual capturado ou nome de espião.
- **Diplomacia interna:** entre seitas/clãs/tribos do mesmo continente, sob o olho do governante. Aliança de seitas [PROPOSTO], casamento entre clãs, disputa de mina/erva resolvida por duelo de jovens mestres em vez de guerra aberta — porque guerra interna enfraquece a fronteira e o governante cobra.

---

## 7. Sucessão, recrutamento e vida dos especialistas

### 7.1. Sucessão do governante supremo

- Governante supremo morre, abdica, some em reclusão ou é deposto: abre-se sucessão no lugar mecânico de rei (§1), com herdeiro designado, pretendentes, facções apoiando lados e vizinhos continentais testando a fronteira durante a fraqueza.
- Sucessão não é troca de nome em ficha: é relógio com fases (morte anunciada/oculta → luto e disputa → coroação/reconhecimento → cobrança de lealdade/tributo atrasado). Jogador descobre conforme camada: corte sabe antes, fronteira sabe pelo soldado que falta.
- **Demônio Celestial** [PROPOSTO, título do líder supremo do Culto Demoníaco humano, ver `05`]: sucessão própria, interna ao Culto, mas com eco no Murim inteiro — novo Demônio Celestial renegocia (ou testa) a relação de tributo com o Imperador.

### 7.2. Sucessão de líder de seita/clã/tribo/casa

- Causas: morte (idade, guerra, duelo, desvio), reclusão definitiva, deposição, desaparecimento.
- Formas: herdeiro de linhagem, discípulo pessoal escolhido, anciãos votando, prova/duelo, golpe interno. Forma legítima varia por facção e é dado dela.
- Sucessão disputada racha facção: filial se declara independente, manual some com o perdedor, dívida de sangue interna nasce. Facção rachada é semente e, às vezes, facção nova com ID novo ligado à origem (ver `07`).

### 7.3. Recrutamento e ascensão/morte de especialistas

- **Recrutamento** em escala de estação/ano: coorte de discípulos entra, parte sai/expulsa/morre, poucos sobem. Seita em guerra recruta mais e pior; seita rica recruta menos e melhor.
- **Ascensão:** especialista sobe de reino/estágio por acúmulo, recurso, mestre e tempo (regras em `05`). Jovem mestre de torneio vira, em bloco de anos, ancião — ou cadáver famoso, ou eremita em reclusão.
- **Morte de especialista:** idade, guerra, duelo, desvio, assassinato, doença. Morte de Pico para cima é evento regional/continental: fronteira enfraquece, manual/linhagem entra em disputa, vingança é herdada.
- **Relevância decide detalhe:** governante e especialista maior (relevância 1) têm nome, idade, reino e sucessor simulados; herói/NPC secundário (relevância 2) tem arco; o resto (relevância 3) é agregado até o jogador cruzar com alguém — aí nasce nome coerente com o agregado.

---

## 8. Relógios nomeados [PROPOSTO]

Relógio é pressão com fases e gatilhos: avança por tempo/evento, emite pistas públicas e, ao fechar, muda estado do mundo. ID no formato `clock.<slug>` (minúsculas, sem acento). Pista pública é o que o jogador pode perceber sem acesso restrito/secreto.

| ID | Relógio | Gatilhos de avanço | Pistas públicas |
|---|---|---|---|
| `clock.exploracao-imperial` | O Imperador Seo Mun-gyeol prepara explorar os outros continentes: frota, mapa, espião, tributo extraordinário | Anos de tributo acumulado; vitória de fronteira; sucessão resolvida; manual/rota nova | Imposto de guerra, estaleiro cheio, recrutamento de marinheiro/cultivador, rumor de "expedição" |
| `clock.guerra-ponte-de-ossos` | Campanha pela Ponte de Ossos / Estreito do Véu | Quebra de trégua; convocação atendida; sucessão fraca num dos lados | Soldado na estrada, preço de grão, refugiado do norte, ordem na seita |
| `clock.guerra-rio-de-sangue` | Pressão das Terras Feras sobre o Rio de Sangue / Floresta de Fronteira (ou avanço humano para o sul) | Safra ruim; tribo unificada; núcleo/erva disputado; tributo de fronteira recusado | Caçador que não volta, erva cara, aldeia queimada, fera vista fora do território |
| `clock.sucessao-imperial` | Sucessão de Seo Mun-gyeol (morte, doença, abdicação, golpe) | Idade/doença do Imperador; pretendente forte; guerra perdida | Corte fechada, emissário apressado, tributo suspenso, rumor contraditório |
| `clock.sucessao-abismo` | Sucessão de Yeo Hwa-ran no Abismo Carmesim | Idade/ferida; casa desafiante; derrota no Estreito | Prisioneiro que fala demais, incursão descoordenada, presente diplomático estranho |
| `clock.sucessao-mil-feras` | Sucessão de Baek Ho-jun nas Terras Feras | Desafio de tribo maior; idade; derrota no Rio de Sangue | Migração de fera, tribo pedindo passagem, caçada ritual anunciada |
| `clock.sucessao-demonio-celestial` | Sucessão do Demônio Celestial do Culto Demoníaco humano | Morte/reclusão do titular; discípulo pessoal forte; pressão imperial | Culto quieto demais, tributo atrasado, assassinato sem assinatura |
| `clock.torneio-jovens-mestres` | Torneio de jovens mestres (Aliança ou imperial) se aproxima | Calendário; anfitrião definido; guerra em trégua | Cartaz, caravana de seita, aposta, rival treinando em público |
| `clock.manual-perdido` | Manual perdido muda de mãos ou é farejado | Facção cai; tumba/ruína aberta; cópia aparece em mercado negro | Comprador estranho, escriba morto, preço de papel/pergaminho, recompensa |
| `clock.tratado-norte` | Trégua Murim × Abismo Carmesim rumo ao fim (prazo ou quebra) | Prazo vencendo; incursão negada; troca de prisioneiros travada | Emissário expulso, Ponte reforçada, comerciante vendendo estoque |
| `clock.tratado-sul` | Trégua Murim × Terras Feras rumo ao fim | Prazo; caça em território alheio; tributo de fronteira atrasado | Fera morta perto de aldeia, tribo recolhendo gente, erva sumindo do mercado |
| `clock.reclusao-anciao` | Ancião/Transcendente em reclusão prestes a sair — ou a não sair nunca | Tempo de reclusão; recurso entregue; interrupção | Seita comprando elixir raro, portão selado com guarda dobrada, discípulo pessoal nervoso |
| `clock.divida-de-sangue` | Dívida de sangue antiga sendo cobrada | Herdeiro atinge reino/idade; devedor aparece em público; torneio junta os dois | Nome antigo citado em taverna, duelo desafiado, família mudando de cidade |
| `clock.fome-e-refugiados` | Safra ruim + guerra gerando fluxo de refugiados e preço alto | Cerco; safra; rota cortada; tributo extraordinário | Fila de grão, estrada cheia, seita distribuindo comida e recrutando |
| `clock.infiltrado-mendigos` | Infiltrado do Clã dos Mendigos dentro do Clã Demoníaco, onde entrar é o mais difícil (decisão do autor, 2026-12-16; detalhe [PROPOSTO]) | Mendigos vendendo informação dos dois lados; Culto apertando vigilância sobre estrangeiros; crise entre Culto e Império | Mendigo que sabe demais, discípulo do Culto fazendo pergunta errada, rumor que só quem estava dentro saberia |
| `clock.segredos-do-estrategista` | O Estrategista, um dos Três Pilares, vende segredos do Império para dentro e para fora tentando derrubar a família imperial; o Imperador sabe de alguns vazamentos, mas não tem provas, não consegue depô-lo pela influência na corte, e matá-lo causaria revolta (decisão do autor, 2026-12-16; detalhe [PROPOSTO]) | Segredo vendido muda uma guerra/negociação; comprador age rápido demais; Guarda Pessoal e Esquadrão das Sombras apertam o cerco | Plano imperial conhecido antes da hora, inimigo esperando na rota certa, cortesão enriquecendo sem explicação |
| `clock.jogo-imperial` | O Imperador, especialista analista, enfraquece as três forças por baixo — assassinos contratados, vista grossa para massacre, atrito alimentado — enquanto a família imperial cresce (decisão do autor, 2026-12-16; detalhe [PROPOSTO]) | Uma força ficando forte demais; acusação contra o Clã Demoníaco ganhando corpo; sucessão imperial se aproximando | Assassino louco sem ligação provável com a corte, massacre que ninguém investiga, favor imperial que endivida quem recebe |

Regras dos relógios:

- Relógio **não é roteiro**: ele avança, emite pista e fecha com mudança de estado mesmo se o jogador ignorar. Jogador pode intervir (ajudar, atrapalhar, lucrar) e o motor recalcula — intervir não é "parar o relógio por cena".
- Relógio fechado pode **abrir outro**: guerra fecha → refugiados abre; sucessão fecha → exploração imperial acelera; manual encontrado → dívida de sangue abre.
- Fases e limiares numéricos são lacuna explícita até virarem dado/regra; o documento fixa nome, gatilho qualitativo e pista.

---

## 9. Crônica, ecos, relevância e informação

### 9.1. Crônica e ecos

- **Crônica:** registro de fatos do mundo por bloco/ano: quem caiu, quem sucedeu, que cidade mudou de mão, que tratado quebrou. É a memória do motor, não texto para o jogador ler inteiro.
- **Eco:** forma como fato distante chega perto: rumor, preço, refugiado, ordem, luto na seita, nome novo no torneio. Eco tem atraso e distorção conforme distância e canal.
- Fato sem eco é fato que o jogador ainda não sabe — e pode nunca saber, se ficar no interior. Isso é design, não falha.

### 9.2. Níveis de relevância (como Mythralis)

| Nível | Quem | Detalhe simulado |
|---|---|---|
| 1 | Nações/continentes, governantes supremos (lugar de rei, §1), especialistas maiores | Nome, idade, reino, sucessor, relação, relógio próprio |
| 2 | Heróis, NPCs secundários, líderes de facção, emissários, jovens mestres | Arco, reputação, dívida, ascensão/morte |
| 3 | Resto: população, discípulo comum, soldado, aldeão | Agregado (número, humor, preço); ganha nome ao cruzar com o jogador |

### 9.3. Camadas de informação e estado de certeza

Camadas herdadas de Mythralis: **público** (todo mundo sabe), **local** (quem está lá sabe), **restrito** (posto/facção sabe), **secreto** (poucos ou ninguém sabe). Estado de certeza separa **fato do motor**, **crença de NPC/jogador** e **lacuna explícita** (nem o documento finge saber).

Aplicação em Samcheon:

- Jogador discípulo externo sabe o público e parte do local. Convocação ele descobre pela ordem que desce; guerra distante, por rumor e preço; sucessão imperial, por luto oficial e boato contraditório.
- Manual falso: fato secreto do motor, crença pública de verdadeiro, certeza do jogador só após teste/consequência.
- Reino real de governante/ancião em reclusão: restrito/secreto. Rumor exagera para cima e para baixo.
- IA narra só o que a camada do personagem permite; NPC não vaza secreto por simpatia narrativa. Se o jogador quer saber mais, joga para subir de posto, pagar informante ou ir ver — e o motor decide o que ele descobre.

---

## 10. Sementes de aventura geradas pelo estado

Semente é situação nascida de estado simulado (guerra, dívida, sucessão, preço, relógio), não missão escrita à mão com final previsto. Exemplos [PROPOSTO] — cada um só existe se o estado que o gera existir:

1. **Escolta de tributo:** seita deve entregar elixir à corte; rota passa perto da Floresta de Fronteira e preço de escolta subiu. Estado gerador: tributo devido + fronteira tensa.
2. **Refugiado com manual:** família fugindo de cidade caída esconde manual da seita extinta na trouxa; comprador do mercado negro já farejou. Estado: cidade mudou de mão + `clock.manual-perdido`.
3. **Convocação chegou:** ordem imperial manda a seita guardar passagem; mestre escolhe quem vai e quem fica. Estado: guerra de fronteira + convocação atendida pela facção.
4. **Torneio e rival:** jovem mestre rival inscreveu-se; aposta inclui técnica menor e face das duas seitas. Estado: `clock.torneio-jovens-mestres` + reputação cruzada.
5. **Dívida herdada:** herdeiro de dívida de sangue atingiu Primeira Classe e desafiou o devedor em público. Estado: `clock.divida-de-sangue` + ascensão simulada.
6. **Elixir falsificado:** lote falso adoeceu discípulos; trilha leva a comerciante protegido por clã. Estado: mercado + qualidade falsa + reputação.
7. **Emissário preso:** emissário do Abismo Carmesim foi detido na Ponte de Ossos; troca de prisioneiros travou. Estado: diplomacia + `clock.tratado-norte`.
8. **Sucessão rachada:** líder de seita vizinha morreu; dois discípulos pessoais disputam e um sumiu com a cópia do manual. Estado: sucessão de facção + manual em disputa.
9. **Erva da floresta:** erva rara floresceu na Floresta de Fronteira; tribo fera considera território sagrado. Estado: recurso sazonal + fronteira sul porosa.
10. **Cobrador do trono:** facção atrasou tributo; cobrador especialista vem "conversar" e recruta informante local. Estado: tributo atrasado + consequência de recusa.
11. **Ancião em reclusão:** reclusão de Transcendente precisa de elixir específico ou de guarda contra interrupção. Estado: `clock.reclusao-anciao` + recurso escasso.
12. **Preço do grão:** cerco cortou rota; comerciante estoca, seita distribui, multidão cobra. Estado: guerra + `clock.fome-e-refugiados`.
13. **Discípulo expulso:** expulso de seita rival oferece segredo menor em troca de abrigo — verdade, armadilha ou os dois. Estado: expulsão simulada + estado de certeza.
14. **Núcleo grande:** fera poderosa morta perto do Rio de Sangue; núcleo vale fortuna e três lados reivindicam. Estado: caça/evento de fronteira + economia de cultivo.
15. **O mendigo de dentro:** um integrante do Clã Demoníaco é, na realidade, infiltrado do Clã dos Mendigos; descoberto, vira crise entre Culto e Império e o tratado de aliança treme. Estado: `clock.infiltrado-mendigos` + vigilância do Culto.
16. **Assassino sem dono:** assassinos loucos tentam enfraquecer uma das três forças e ninguém investiga a fundo; a trilha, se seguida, aponta para perto demais da corte. Estado: `clock.jogo-imperial` + força-alvo em ascensão.
17. **Segredo à venda:** um segredo do Império — rota de exército, fraqueza de muralha, sucessão — aparece à venda para todos os lados ao mesmo tempo; quem comprar primeiro muda a guerra. Estado: `clock.segredos-do-estrategista` + comprador interessado.

Regra: semente **oferece** situação; jogador pode ignorar, e o estado segue (outro resolve, piora, vira crônica). Ignorar semente não trava campanha.

---

## 11. Personagem do jogador como NPC; NPCs recorrentes

- Ao trocar de história/personagem, o personagem antigo **persiste no mundo como NPC simulado**: mantém ID, reino, facção, dívida, reputação e idade; envelhece por estação/ano/bloco; pode subir de posto, virar mestre, entrar em reclusão, morrer em guerra ou de idade.
- Novo personagem pode encontrar o antigo: como mestre, rival, ancião, lenda local, nome em crônica ou túmulo. O encontro usa o estado atual dele, não a ficha congelada de quando era jogado.
- Personagem antigo não ganha proteção de protagonista: se a simulação o mata, ele morre — e a crônica registra. Se o jogador voltar a jogá-lo (se o app permitir), volta ao estado simulado, com o tempo que passou.
- **NPCs recorrentes entre campanhas:** relevância 1–2 persistem com ID permanente entre histórias no mesmo mundo. O jovem mestre que o jogador venceu pode ser o ancião que o próximo personagem encontra; o emissário poupado pode voltar como negociador. Continuidade é do mundo, não da campanha.
- Lacuna explícita: regras de "voltar a jogar" personagem persistido, e de quanto detalhe de ficha antiga o motor guarda, ainda não estão decididas.

---

## 12. Lacunas explícitas desta simulação

1. Taxas demográficas, de recrutamento, de ascensão e de morte por reino/raça.
2. Probabilidade e duração de guerra/trégua; força militar comparável entre continentes.
3. Valores de tributo, preço e suprimento; fórmula de preço sob cerco/safra.
4. Limiares numéricos de cada relógio e velocidade/atraso de rumor por canal.
5. Regra de conquista (força, cerco, suprimento) e de ocupação.
6. Herança de dívida/reputação entre gerações e entre campanhas.

Até virarem regra/dado do motor, essas lacunas não são preenchidas por narração.

## 13. Absorção da pesquisa Murim (2026-12-16) [PROPOSTO]

Mecanismos de simulação absorvidos do gênero (auditoria em `09-auditoria-absorcao-murim.md`). Nenhum relógio novo nesta passada: os mecanismos alimentam os 17 relógios existentes.

- **Tributo como relógio econômico:** cota por força (prata, grão, erva, recruta); atraso vira dívida, dívida vira alavanca do Estrategista e das casas mercantis. Livro imperial e livro do Culto contam o mesmo comboio de formas diferentes — a divergência é o evento.
- **Logística do exército de 2M+:** imposto de terra, monopólio tipo sal/ferro, celeiros e compra via associações mercantis; moeda com peso e comboio escoltado como alvo de bandoleiro, pirata e infiltrado. Convocação chega primeiro como papel, depois como coluna de suprimento.
- **Tempo por corredor, zona de influência:** viagem por rota com passo aberto/fechado, rio cheio e maré, sem distância inventada; influência ortodoxa se projeta por cidade/rota/vila e se sobrepõe — sobreposição gera incidente orgânico. Mendigos têm capilaridade sem território; Sapa ocupa margem urbana/fluvial.
- **Passagem como instituição:** Ponte de Ossos/Estreito do Véu e travessias do Rio de Sangue com pedágio, torre, guarnição, estação que fecha e contrabando que contorna. Quem guarda cobra — e é acusado de trair quando deixa passar. Tratado quebrado por incidente de pedágio/comboio é mais crível que declaração solene.
- **Diplomacia por garantia viva:** refém, casamento, discípulo convidado e juramento sustentam acordo entre continentes e dentro do continente; conferência com ranking público (convite, assento e delegação declaram hierarquia; grau do convite ao Clã Demoníaco como insulto ou generosidade calculada); aliança nova de seitas menores como válvula e peão financiável por baixo; seclusão/neutralidade com custo como estado intermediário.
- **Pressão econômica sem sanção moderna:** bloqueio de rota, corte de erva/pílula, auditoria fiscal, boicote de reputação. Embargo entre continentes, se existir, é construção de Samcheon a partir de bloqueio de rota/mercado de fronteira — o gênero não oferece modelo codificado (lacuna registrada na pesquisa).
- **Rumor plantado e prova forjada** como armas baratas do jogo imperial e do Estrategista, alimentando `clock.jogo-imperial` e `clock.segredos-do-estrategista`; polícias secretas rivais explicam saber sem provar.
- **Falência e mobilidade de nível:** seita menor endividada comprada/vassalizada; clã vassalo subindo por torneio, guerra ou casamento; vaga das Nove Espadas e dos cinco clãs como disputa simulada. Vácuo de poder (morte, reclusão, queda) como gerador de eventos sem roteiro.

## Intensidade do mundo (direção do autor, 2026-12-16)

O Murim é **o mundo da bagunça, o mundo da guerra**. Tratado de paz é **só respiro** — exceção curta entre guerras, não estado normal. Tem que ter **mais assassinato, mais traição: é a essência do Murim**. Na simulação, frequência e peso de guerra, assassinato e traição sobem nos relógios e nos eventos: emboscada de herdeiro, mestre envenenado pelo discípulo, aliança vendida na véspera da batalha, assassino contratado por quem assinou a trégua. Paz longa demais é sinal de que alguém está preparando algo pior.

Calibragem aprovada pelo autor: **bagunça no máximo** — guerra, assassinato e traição frequentes, paz curta — **com janela legível para o jogador respirar e escolher lado**. O mundo não para, mas o jogador precisa conseguir ler o que está acontecendo, se recuperar e decidir de que lado fica antes da próxima onda cair em cima dele.
