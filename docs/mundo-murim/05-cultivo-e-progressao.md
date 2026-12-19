# Samcheon — 05. Cultivo e Progressão

> **Estado deste documento:** proposta de design para o segundo mundo do RPG Solo. Tudo que é invenção nova está marcado **[PROPOSTO]**. Nomes, geografia e governantes vêm da folha de cânone [PROPOSTO] e são usados aqui por consistência, não como cânone fechado: mundo **Samcheon** ("Três Céus"), **Mar das Três Marés**; **Murim / Império de Cheongun / Imperador Seo Mun-gyeol**; **Abismo Carmesim / Rei dos Demônios Yeo Hwa-ran**, fronteira norte do Murim pelo **Estreito do Véu** e pela **Ponte de Ossos**; **Terras Feras / Rei das Bestas Baek Ho-jun**, fronteira sul pelo **Rio de Sangue** e pela **Floresta de Fronteira**.
>
> **Contrato do app que este documento não pode quebrar:** o motor determinístico decide dados, estado, números e consequências; a IA só narra. Nenhuma regra abaixo autoriza a IA a inventar chance, dano, avanço de reino, preço, sucesso de técnica ou resultado de teste. Onde o número ainda não existe, há **lacuna explícita**, não um valor disfarçado de narração.
>
> **Documento ≠ implementação.** Nada aqui afirma que o app já implementa cultivo, técnicas, manuais ou torneios. Ver `07-dados-e-integracao.md` para o que é documento, o que é dado proposto e o que falta implementar.

---

## 1. Princípios do cultivo em Samcheon

### 1.1. O que o gênero exige

Samcheon é Murim de manhwa, não fantasia genérica com espada. Isso impõe cinco compromissos de design:

1. **Hierarquia visível e brutal.** Um discípulo de Terceira Classe não "tem chance" contra um Pico porque a história quer. A diferença de reino é diferença de espécie social e de combate. O motor precisa refletir isso em números; a IA narra o medo, o silêncio da sala, a xícara que treme — não decide se o golpe acerta.
2. **Começo fraco de verdade.** O jogador começa "fraquinho numa seita": Discípulo sem classe ou, no máximo, Terceira Classe inicial. Poder se conquista em anos de campanha, não em três cenas.
3. **Técnica é patrimônio.** Manual, linhagem de mestre e segredo de seita valem mais que ouro. Roubar um manual é roubar o futuro de uma seita.
4. **Face, dívida e juramento são moeda.** Reputação, dívida de sangue, vingança e juramento movem NPCs tanto quanto qi.
5. **O mundo não espera.** Enquanto o jogador cultiva em reclusão, guerras, torneios, sucessões e convocações acontecem (ver `06-simulacao-mundo-vivo.md`). Reclusão tem custo de oportunidade real.

### 1.2. Três continentes, três vias, uma escala

Decisão do autor: três continentes (humanos, demônios, feras), **sem sub-raças** no mundo novo, catálogo de 50 raças-base reaproveitado (humano só no Murim; 21 raças de demônios no Abismo Carmesim; 28 raças de feras nas Terras Feras). A escala de reinos abaixo é **única para os três continentes** [PROPOSTO]: é a régua comum que permite ao motor comparar um mestre de seita humana, uma especialista demoníaca e um ancião fera sem três sistemas paralelos. O que muda por continente é **a via** — como o qi é obtido, o que ele custa e o que a sociedade faz com quem sobe — não a régua.

| Via | Continente | Fonte típica do avanço | Preço típico |
|---|---|---|---|
| Cultivo ortodoxo / marcial | Murim (humanos) | Circulação, manual, mestre, elixir, reclusão | Tempo, disciplina, dívida com a seita |
| Via demoníaca | Abismo Carmesim (demônios) | Sangue, qi corrompido, pacto interno, absorção | Estabilidade mental/corporal, marca visível, dívida com casa/clã |
| Via bestial | Terras Feras (feras) | Núcleo de fera, linhagem, território, caça, despertar | Instinto, forma, vínculo com tribo/território |

> **[PROPOSTO]** "Demoníaco" existe em dois sentidos que não podem ser confundidos nos dados nem na narração:
> - **Culto Demoníaco humano**: facção humana dentro do Murim, que deve tributo ao Imperador Seo Mun-gyeol como qualquer outra. Suas técnicas são demoníacas no estilo e no preço, mas seus membros são humanos.
> - **Demônios do Abismo Carmesim**: raças do continente norte, sob Yeo Hwa-ran. Não são o Culto, não devem tributo ao Imperador e não são "a mesma coisa" para fins de facção, reputação ou guerra.

---

## 2. Reinos de cultivo

**Estrutura decidida pelo autor (2026-12-16): inicialmente 9 reinos, 9 níveis — cada reino com 9 níveis internos.** O autor rejeitou "Lenda Viva" como teto e apontou a referência de estilo: *Martial Peak* (Yang Kai), com níveis de cultivo em escada longa e ranking de armas, pílulas e artefatos na mesma escada de graus. Esclarecimento do autor: os nomes são basicamente os mesmos em todos os manhwa, não tem problema copiar — fidelidade ao gênero acima de originalidade de nomes, quanto mais fiel, melhor. Estudo e adaptação proposta em `pesquisa-murim/11-martial-peak-referencia.md`; nomes finais aguardam aprovação (`08`, itens 51–52). A escala antiga abaixo fica como registro até a nova ser aprovada.

Escala proposta, do menor para o maior:

**Discípulo (sem classe) → Terceira Classe → Segunda Classe → Primeira Classe → Pico → Transcendente → Mestre Supremo → Lenda Viva**

Regras gerais da escala:

- **Reino é estado do motor**, não título narrativo. Um NPC só é Pico se o campo de reino dele disser Pico. A IA não promove ninguém por cena bonita.
- **Dentro de cada reino há 9 níveis** (decisão do autor): nível 1 a 9 de cada reino, refinamento interno do motor; **não** é reino novo e não deve virar entidade separada sem necessidade (ver `07`).
- **Saltar reino é raro e caro.** Avanço exige acúmulo (circulação, recurso, compreensão), um gargalo vencido e, normalmente, tempo — frequentemente reclusão. Ver §7.
- **Reino alto não é imortalidade nem onipotência.** Longevidade cresce, mas doença, veneno, emboscada, número e desgaste continuam existindo. O motor decide; a narração não concede imunidade.
- **Quantidade é qualitativa por design neste documento.** Números exatos de especialistas por continente são dado de simulação (demografia/recrutamento), não promessa de texto. As faixas abaixo são ordem de grandeza para calibrar o mundo, marcadas [PROPOSTO], e devem ser substituídas pelos números que a simulação gerar quando ela existir.

### 2.1. Discípulo (sem classe)

- **Poder:** corpo treinado ou nem isso. Sabe postura, respiração básica, talvez os primeiros movimentos de uma arte externa. Contra qualquer Classe, perde — a questão é só quanto tempo demora.
- **Status:** ninguém. Externo de seita, servo de clã, filhote de tribo, recruta. É aqui que o jogador começa.
- **Longevidade:** a da raça e da vida que leva. Sem ganho de cultivo.
- **Quantos existem:** a imensa maioria dos três continentes. Todo mundo que não cultivou, ou ainda não despertou/circulou, está aqui — inclusive a maior parte da população civil, que nunca vai sair daqui.
- **Nota de design:** "sem classe" não é vergonha no mundo; é o normal. A vergonha é ser discípulo de seita grande e continuar sem classe depois da idade esperada.

### 2.2. Terceira Classe

- **Poder:** qi circulando de forma rudimentar; dantian formado ou em formação [PROPOSTO]. Golpe reforçado, passo mais leve, resistência acima do comum. Vence vários sem classe; perde para Segunda Classe em combate direto, salvo armadilha, número ou técnica superior.
- **Status:** discípulo reconhecido, guarda de escolta, soldado de elite menor, caçador jovem. Já tem nome na própria seita/clã/tribo; fora dela, é "um marcialista".
- **Longevidade:** saúde e vigor melhores; ganho de anos modesto [PROPOSTO].
- **Quantos existem:** muitos — é a base larga da pirâmide marcial. Qualquer seita média tem dezenas a centenas [PROPOSTO, ordem de grandeza].
- **Nota:** é o teto da maioria dos que cultivam. Quem para aqui não fracassou; só não é protagonista de manhwa.

### 2.3. Segunda Classe

- **Poder:** circulação estável, técnica interna consolidada, uma arte externa dominada de verdade. Já projeta qi de forma visível em golpe/arma [PROPOSTO]; luta contra grupos de Terceira Classe.
- **Status:** discípulo interno sênior, oficial de escolta, instrutor menor, nome conhecido na região. Seitas disputam jovens de Segunda Classe com potencial.
- **Longevidade:** envelhecimento visivelmente mais lento; décadas a mais que o comum [PROPOSTO].
- **Quantos existem:** bem menos que Terceira — a pirâmide aperta. Uma seita média tem um punhado a algumas dezenas [PROPOSTO].
- **Nota:** é o reino onde o jogador começa a ser "alguém" na própria seita — e a atrair dívida, rivalidade e convocação.

### 2.4. Primeira Classe

- **Poder:** qi denso e controlado; técnicas completas, não fragmentos. Um Primeira Classe sozinho muda o resultado de uma escolta, de uma defesa de vila, de um duelo de honra entre clãs menores. Contra Pico, ainda é presa — mas presa que exige atenção.
- **Status:** ancião menor, líder de filial, mestre de escolta renomado, especialista regional. Nome circula em rumores de outras províncias.
- **Longevidade:** vida longa de forma inequívoca; aparência descola da idade [PROPOSTO].
- **Quantos existem:** poucos por região. Seita grande tem alguns; seita pequena pode ter um — ou nenhum, e viver de reputação antiga [PROPOSTO].
- **Nota:** Primeira Classe é o "mestre" que o povo comum imagina quando diz mestre. Acima disso, o povo comum só conhece por lenda e medo.

### 2.5. Pico

- **Poder:** o nome diz: pico do que o cultivo comum alcança. Qi como pressão física; técnica assinatura reconhecível; um Pico segura uma passagem, uma muralha, uma fronteira local. Exércitos contam Picos, não soldados, quando planejam.
- **Status:** ancião maior, líder de seita média/grande, comandante de fronteira, especialista que governantes convocam pelo nome. O tributo e a convocação dos governantes supremos miram exatamente este nível para cima.
- **Longevidade:** séculos em potencial [PROPOSTO], se não morrer de violência — que é como a maioria morre.
- **Quantos existem:** raros. Por continente, ordem de grandeza de dezenas a poucas centenas somando todas as facções [PROPOSTO]; por seita grande, um punhado.
- **Nota:** Pico é onde a política começa a temer o indivíduo. Um Pico sem facção é problema de Estado nos três continentes.

### 2.6. Transcendente

- **Poder:** rompeu o teto do cultivo comum. O corpo e o qi se reorganizam; técnica vira quase fenômeno natural — passo que não toca o chão, palma que dobra o ar, presença que cala uma sala [PROPOSTO, como efeito narrativo de números altos, não como poder novo inventado pela IA]. Um Transcendente não se enfrenta; negocia-se, foge-se ou morre-se.
- **Status:** pilar de seita maior, guardião de clã/casa/tribo maior, nome que atravessa fronteira. Os três governantes supremos tratam Transcendentes como peças estratégicas.
- **Longevidade:** muito longa; gerações de discípulos nascem e morrem sob o mesmo ancião [PROPOSTO].
- **Quantos existem:** raríssimos. Por continente, ordem de grandeza de um a dois dígitos baixos [PROPOSTO]. Alguns estão em reclusão há décadas e contam como "existem" sem estarem disponíveis.
- **Nota:** Transcendente em reclusão é relógio, não NPC de cena: a simulação sabe que ele existe; o jogador ouve rumor (ver `06`).

### 2.7. Mestre Supremo

- **Poder:** acima do Transcendente comum; referência viva de uma via inteira (espada, palma, veneno, sangue, fera). Onde um Mestre Supremo pisa, a fronteira local se move — não por decreto, por cálculo de todo mundo ao redor.
- **Status:** figura continental. Líder supremo de grande facção, ou eremita que facções visitam de joelhos. É o nível em que até o Imperador, o Rei dos Demônios e o Rei das Bestas negociam em vez de ordenar — ou ordenam sabendo o preço.
- **Longevidade:** séculos; alguns são mais velhos que as instituições que servem [PROPOSTO].
- **Quantos existem:** contáveis nos dedos por continente, e nem todos conhecidos publicamente [PROPOSTO]. Parte do terror do gênero é descobrir que existia um a mais.
- **Nota:** **Demônio Celestial** [PROPOSTO, título] é como o Murim chama o Mestre Supremo (ou Lenda Viva) do Culto Demoníaco humano — título de medo, não reino separado. A sucessão desse título é relógio próprio (ver `06`).

### 2.8. Lenda Viva

- **Poder:** o teto da escala conhecida. Não é "nível máximo de jogo"; é categoria histórica: gente cuja existência reorganizou um continente. Se um Lenda Viva age em cena, a cena é sobre isso.
- **Status:** mito com endereço — ou sem. Governantes supremos podem estar neste nível ou um degrau abaixo dele; isso é dado secreto/restrito de cada NPC, não fato público automático [PROPOSTO]. Não se assume que Seo Mun-gyeol, Yeo Hwa-ran e Baek Ho-jun têm o mesmo reino: o autor definiu que cada um controla o próprio continente, não que têm o mesmo poder pessoal. A força deles é também instituição, tributo e convocação.
- **Longevidade:** a maior da escala; ainda assim, finita e vulnerável a custo, ferida antiga e desgaste [PROPOSTO].
- **Quantos existem:** zero a pouquíssimos por continente, e a incerteza é parte do design. Um continente pode não ter nenhum vivo e viver da sombra de um morto.
- **Nota de design:** jogador alcançar Lenda Viva é arco de campanha inteira (anos simulados, não sessões contadas). O sistema não deve prometer isso como progressão normal.

### 2.9. Resumo comparativo [PROPOSTO]

| Reino | Leitura social | Quem o teme | Quantidade (qualitativo) |
|---|---|---|---|
| Discípulo (sem classe) | Ninguém / iniciante | Ninguém | A maioria do mundo |
| Terceira Classe | Discípulo reconhecido | Civis, bandidos comuns | Muitos |
| Segunda Classe | Nome regional | Seitas menores, escoltas rivais | Bem menos |
| Primeira Classe | Especialista regional | Clãs, oficiais, fronteira local | Poucos por região |
| Pico | Peça estratégica local | Governantes locais, exércitos | Raros |
| Transcendente | Pilar de facção maior | Governantes supremos (cálculo) | Raríssimos |
| Mestre Supremo | Figura continental | Todo mundo | Dedos de uma mão, por continente |
| Lenda Viva | Mito histórico | Continentes | Zero a pouquíssimos |

---

## 3. Qi, dantian, meridianos e circulação

### 3.1. Vocabulário fechado [PROPOSTO]

Para a IA narrar sem inventar sistema novo a cada cena, o vocabulário é fechado. Termos fora desta lista só entram por documento/dado, não por improviso narrativo:

- **Qi:** energia cultivada que circula pelo corpo e pode ser projetada em técnica. Não é "mana" genérica: tem densidade, pureza e afinidade de via (ortodoxa, demoníaca, bestial) [PROPOSTO].
- **Dantian:** reservatório central do qi. Capacidade e estabilidade do dantian limitam quanto qi o corpo sustenta — e portanto o reino alcançável sem romper o gargalo.
- **Meridianos:** canais por onde o qi circula. Meridiano bloqueado, danificado ou forçado é estado com consequência (dor, desvio, teto de reino), não enfeite.
- **Circulação:** o ato treinado de mover qi pelos meridianos segundo um método (técnica interna). Circulação errada, interrompida ou forçada além do reino é causa clássica de desvio de qi (§7).
- **Pressão / intenção:** efeito percebido de qi denso e vontade treinada. É narração de número alto (reino + atributos), não um teste separado inventado pela IA [PROPOSTO].
- **Núcleo de fera:** órgão/cristal de fera poderosa que concentra qi bestial; recurso de cultivo e de economia (§5). Nas Terras Feras, núcleo também pode ser parte do próprio corpo do cultivador fera [PROPOSTO].

### 3.2. O que o motor guarda e o que a IA narra

| Conceito | Motor (número/estado) | IA (narração) |
|---|---|---|
| Reino e estágio | Campo fechado do NPC/personagem | Como os outros reagem; sinais visíveis |
| Qi disponível | Recurso numérico ou faixa [PROPOSTO, ver §10] | Calor, formigamento, respiração |
| Dantian/meridianos | Estados: íntegro, bloqueado, danificado, forçado [PROPOSTO] | Dor, gosto de sangue, visão turva |
| Pureza/afinidade da via | Marcador ortodoxo/demoníaco/bestial + grau [PROPOSTO] | Cor do qi, cheiro, marca na pele |
| Pressão | Derivada de reino/atributos pelo motor | Silêncio, joelho que dobra, xícara que racha |

Regra dura: **se não está na tabela do motor, a IA descreve sensação, não concede efeito.** "Seu qi ferve" é narração; "seu qi ferve e você acerta" é decisão — e decisão é do motor.

---

## 4. Técnicas

### 4.1. Internas e externas

- **Técnica interna (cultivo):** método de circulação, respiração, fortalecimento de dantian/meridianos. É o que faz o reino subir. Costuma ser o segredo mais guardado da seita: arte externa se vê, circulação não.
- **Técnica externa (aplicação):** o que o qi faz no mundo — golpe, passo, arma, defesa. Depende da interna: técnica externa acima do reino ou sem circulação correspondente cobra preço (desvio, lesão, qi esgotado).
- **Técnica completa vs. fragmento:** manual incompleto ensina parte do caminho. Fragmento pode ser forte e ainda assim ser armadilha: falta justamente a circulação que estabiliza o golpe (ver §5).

### 4.2. Famílias de artes [PROPOSTO]

Famílias fechadas para dado e narração consistentes. Técnica nova pertence a uma família; família nova exige documento.

| Família | Leitura | Exemplos de efeito narrado (número é do motor) |
|---|---|---|
| Espada | Precisão, intenção cortante, duelos de honra | Lâmina reforçada, corte à distância em reino alto |
| Punho | Força direta, corpo como arma | Golpe que quebra pedra/defesa |
| Palma | Pressão, empurrão, dano interno | Palma que atinge órgão sem romper pele |
| Passos | Mobilidade, evasão, perseguição | Passo leve, salto, desaparecimento curto |
| Armas diversas | Lança, bastão, adaga, leque, corrente [PROPOSTO] | Alcance, controle de espaço |
| Defesa / corpo | Pele, osso, respiração, veneno | Resistir, dissipar, endurecer |
| Ocultas | Veneno, agulha, armadilha, assassinato | Efeito tardio, difícil de atribuir |

### 4.3. Técnicas demoníacas (linhas gerais)

- **Fonte:** qi corrompido, sangue (próprio ou alheio), absorção de qi de outro, pacto interno com a própria via [PROPOSTO]. Avanço rápido é o atrativo clássico — e a armadilha.
- **Assinatura:** marca visível ou percebível (olhos, veias, cheiro, pressão fria), reputação imediata. No Murim, técnica demoníaca reconhecida em público é evento social e político, não só de combate.
- **Quem usa:** Culto Demoníaco humano (facção do Murim) e, na via própria, casas/clãs do Abismo Carmesim. Mesma família de preço, instituições diferentes.
- **Preço:** ver §7.3. Resumo: estabilidade. Quanto mais rápido sobe, mais o corpo e a mente cobram.

### 4.4. Técnicas bestiais (linhas gerais)

- **Fonte:** núcleo, linhagem, território, caça, despertar de traço da raça [PROPOSTO]. Nas Terras Feras, técnica e corpo são menos separáveis que no Murim: garra, presa, faro, pele e instinto são parte da arte.
- **Assinatura:** traço físico e comportamento; fera cultivadora não "esconde" a via como humano esconde circulação.
- **Quem usa:** tribos e clãs das Terras Feras; humanos que tentam via bestial por núcleo/elixir pagam preço de incompatibilidade [PROPOSTO].
- **Preço:** ver §7.3. Resumo: instinto e forma. Poder que vem do corpo muda o corpo.

### 4.5. Domínio de técnica

[Proposto] Domínio é grau fechado por técnica conhecida: **ouvida → lida → praticada → dominada → aperfeiçoada**. Só o motor promove grau, a partir de tempo de prática, mestre, manual completo e testes — nunca porque a cena foi bonita. Técnica "ouvida" não se usa em combate; técnica "lida" sem prática é convite a desvio.

---

## 5. Manuais, elixires e economia do cultivo

### 5.1. Manuais

- **O que é:** registro de técnica interna e/ou externa — livro, rolo, tábua, tatuagem de linhagem, memória de mestre [PROPOSTO]. Manual é **objeto com dono, cópia e história**, não item genérico de inventário.
- **Graus de manual** [PROPOSTO], espelhando a escala de reinos: manual de Terceira/Segunda/Primeira Classe, de Pico, de Transcendente, e os raríssimos acima disso, que são motivo de guerra de seitas. Grau do manual limita o que ele ensina; manual de Pico na mão de Terceira Classe não faz Pico — faz cadáver ou devedor.
- **Completo, incompleto, falso:** três estados distintos nos dados. Incompleto falta parte (circulação, estágio final, antídoto do próprio método). Falso é armadilha deliberada ou cópia corrompida. O jogador pode não saber em qual estado o manual está — **estado de certeza** se aplica: ele acredita completo; o motor sabe.
- **Cópia:** copiar manual leva tempo, exige escriba/cultivador que entenda o conteúdo e pode introduzir erro. Cópia autorizada é patrimônio da seita; cópia não autorizada é crime interno e, entre seitas, casus belli menor.
- **Roubo:** roubar manual é roubar futuro. Consequências simuladas: perseguição, recompensa, dívida de sangue, guerra de facções, preço no mercado negro. O manual roubado continua sendo o manual **daquela** seita — técnica assinatura denuncia o ladrão quando usada em público.
- **Segredo de seita:** técnica assinatura e circulação central não se ensinam a externo, não se escrevem em cópia comum e, em seita séria, nem todo interno conhece. Quem vaza segredo comete a traição máxima do gênero.
- **Manual perdido:** manual de facção extinta, de mestre morto sem herdeiro, de campo de batalha antigo. É semente clássica gerada por estado do mundo (facção caiu → manual some → rumor nasce), não roteiro (ver `06`).

### 5.2. Elixires, ervas e núcleos

| Recurso | Origem típica | Uso | Risco |
|---|---|---|---|
| Elixir / pílula | Alquimista de seita/clã, mercado | Acelerar circulação, romper gargalo, curar meridiano | Impureza, dependência, desvio se acima do reino |
| Erva espiritual | Montanha, floresta de fronteira, território fera | Ingrediente, consumo direto menor | Disputa de território, fera guardiã, falsificação |
| Núcleo de fera | Caça nas Terras Feras / fronteira sul | Qi bestial concentrado, forja, elixir | Incompatibilidade em humano, preço de guerra |
| Sangue / essência demoníaca [PROPOSTO] | Abismo Carmesim, via demoníaca | Avanço rápido demoníaco | Marca, instabilidade, dívida |
| Pedra/mineral de qi [PROPOSTO] | Mina disputada, ruína | Cultivo, forja, moeda de alto valor | Controle imperial/facção, contrabando |

Regras de economia que o motor precisa respeitar:

1. **Recurso de cultivo é escasso por desenho.** Se elixir fosse comum, todo mundo seria Pico. Preço, estoque e rota de suprimento são estado simulado (ver `06`: guerra e fronteira mexem em preço).
2. **Qualidade importa e pode ser falsa.** Elixir falsificado é golpe clássico de mercado e de guerra. Estado de certeza do comprador ≠ verdade do motor.
3. **Consumir acima do reino cobra.** Elixir de Pico em Segunda Classe não é atalho grátis: é teste de desvio com consequência.
4. **Tributo consome recurso.** Parte do que seita/clã/tribo produz sobe para o governante supremo. Recurso de cultivo é tributo nobre — e motivo de esconder produção (ver `06`).

### 5.3. Moeda e preço (linhas gerais)

[Proposto] Economia em camadas: moeda comum para vida civil; prata/ouro e crédito de facção para escolta, arma e serviço marcial; recurso de cultivo como moeda de alto valor entre especialistas, onde ouro não compra. Preços exatos são dado de simulação/mercado, não texto deste documento. **Lacuna explícita:** tabela de preços, câmbio e inflação de guerra ainda não existem como número; até existirem, a IA não inventa preço em cena — ou o motor fornece, ou a cena evita número fechado.

---

### 5.4. Linhagem sanguínea e despertar (decisão do autor)

**Vai ter linhagem sanguínea, clássico de manhwa** (decisão do autor, 2026-12-16). Exemplo do autor: um humano encontra uma **gota de sangue de dragão**, desperta a linhagem — mas aí vêm **vários testes de resistência, e se perder pode até morrer**. Mesma coisa com os demônios: sangue/linhagem demoníaca com testes de resistência e risco de morte.

- Despertar de linhagem é **evento raro e perigoso**, não bônus grátis nem escolha de criação de personagem: não é variação de raça jogável (regra do autor em `00` §6), é provação que acontece dentro do mundo, com origem concreta — gota de sangue, núcleo, herança adormecida, pacto de sangue.
- A provação é sequência de **testes de resistência** do motor (corpo, meridianos, mente/vontade): perder pode significar morte, desvio de qi, linhagem queimada para sempre ou corpo marcado [PROPOSTO: a tabela de consequências].
- Quem sobrevive desperta traço de linhagem — técnica, constituição, afinidade — e vira alvo: seitas, clãs, Império, Rei dos Demônios e Rei das Bestas disputam, protegem ou caçam sangue desperto [PROPOSTO: o peso político].
- **Não só dragão** (decisão do autor, 2026-12-16): linhagens dos clássicos de manhwa em geral — outras feras e criaturas clássicas, e também demoníacas — sempre com testes de resistência e risco de morte no despertar.
- Vale nos três continentes com a cor de cada um [PROPOSTO: o catálogo concreto, para aprovação]: no Murim, sangue de dragão, fênix, tigre branco, tartaruga negra, qilin, serpente que vira dragão; no Abismo, sangue demoníaco ancestral, asura, senhor do abismo, raposa de nove caudas; nas Terras Feras, linhagem de fera ancestral da própria tribo, lobo primordial, rei das feras de era passada. A lista é proposta; a regra — clássicos em geral, provação mortal — é decisão do autor.
- Balanceamento — raridade, força do traço, dificuldade e número de testes, herança para filhos — fica [PROPOSTO] para aprovação do autor (`08`, item 47). O motor decide os testes; a IA narra a febre, o sonho com o dragão e o silêncio de quem assiste.

## 6. Seita, postos, mestre e linhagem

### 6.1. Postos (Murim; equivalentes nos outros continentes)

| Posto | Quem é | Acesso |
|---|---|---|
| Discípulo externo | Recruta em prova longa; trabalho, fundamento, observação | Artes básicas, dormitório comum, nenhuma circulação central |
| Discípulo interno | Aprovado; reconhecido como da seita | Técnica interna da seita, instrutor, missões |
| Discípulo pessoal | Escolhido por um mestre específico | Linhagem direta, técnica do mestre, proteção e dívida pessoais |
| Instrutor / diácono [PROPOSTO] | Interno sênior que ensina e administra | Autoridade sobre externos/internos menores |
| Ancião | Pilar da seita; conselho, segredos, defesa | Segredo de seita, voto em sucessão |
| Líder de seita | Rosto e decisão final; responde ao Imperador pelo tributo/convocação | Tudo — e a culpa de tudo |

Equivalentes [PROPOSTO]: no Abismo Carmesim, casa/clã demoníaco com herdeiro, ancião de sangue e chefe de casa; nas Terras Feras, tribo/clã com filhote, caçador reconhecido, ancião de tribo e chefe/rei menor. Os nomes de posto por facção são dado da facção; a **função** (externo/interno/pessoal/ancião/líder) é o campo comum que o motor compara.

### 6.2. Recrutamento e prova de entrada

- **Recrutamento:** seitas recrutam por idade, talento percebido, recomendação, dívida de família, órfão de guerra, talento roubado de seita menor. Em tempo de guerra/convocação, recrutamento acelera e critério cai — com consequência de qualidade que a simulação guarda.
- **Prova de entrada** [PROPOSTO, formas]: fundamento físico, circulação básica sob observação, caráter (tentação, medo, lealdade), prova de campo menor. Prova é teste do motor com chance calculada; a IA narra a fila, o olhar do ancião, a mão que treme.
- **Talento** [PROPOSTO]: aptidão inicial é dado do personagem/NPC (oculto ou parcialmente conhecido), não sorteio narrativo a cada cena. Talento alto sem recurso/mestre estagna; talento comum com manual completo e mestre bom sobe. Isso protege o jogador fraco que joga bem — e impede o NPC "gênio" de subir sem custo simulado.
- **Recusa e expulsão:** ser recusado, expulso ou fugir da seita são estados com reputação e dívida, não reset. Seita expulsa; o mundo lembra.

### 6.3. Mestre e linhagem

- **Mestre** é relação, não só professor: proteção, técnica, nome, dívida e, um dia, sucessão ou vingança. Discípulo pessoal herda técnica e inimigos do mestre.
- **Linhagem** [PROPOSTO como conceito de dado]: cadeia mestre → discípulo pessoal → discípulo pessoal. Linhagem carrega técnica assinatura, segredo, reputação e dívida de sangue. Matar um mestre sem matar a linhagem é plantar vingança com data.
- **Mestre morto / desaparecido:** estado que gera semente (herdar manual, vingar, disputar sucessão interna, ser caçado por quem quer o segredo).
- **Trocar de mestre/seita:** possível, caro, lembrado. No Murim, trocar de seita sem liberação é traição; com liberação, é dívida paga em público.

---

## 7. Desvio, reclusão, gargalos e preço do poder

### 7.1. Desvio de qi

Desvio é o acidente central do cultivo: circulação que sai do caminho e cobra do corpo/mente.

- **Causas simuláveis:** técnica acima do reino, manual incompleto/falso, elixir impuro ou forte demais, circulação interrompida (ataque, susto, ferida), forçar gargalo sem preparo, via incompatível (humano com núcleo bestial, ortodoxo com método demoníaco).
- **Consequências em escala** [PROPOSTO]: lesão de meridiano (teto temporário), perda de estágio, queda de reino, marca/instabilidade permanente, loucura ou morte nos casos extremos. A escala é do motor; a IA narra o sangue no canto da boca.
- **Recuperação:** tempo, elixir certo, mestre que estabiliza, reclusão de cura. Nem tudo se recupera — e o que não se recupera vira fato do personagem.

### 7.2. Reclusão (fechamento para cultivar)

- **O que é:** retirar-se para cultivar sem interrupção — caverna, sala selada, território sagrado da tribo, câmara de sangue da casa [PROPOSTO]. É como gargalo sério se rompe e como ancião some do tabuleiro por anos.
- **Custo:** o mundo anda sem você. Torneio acontece, guerra chama, mestre morre, noivado se desfaz, convocação chega e a seita responde por você. Reclusão é decisão de tempo simulado, não botão de "pular para mais forte".
- **Risco:** interrupção de reclusão é agressão grave e causa de desvio. Proteger recluso é missão clássica; atacar recluso é crime de guerra entre facções.
- **Jogador em reclusão:** a campanha avança em blocos (estação/ano, ver `06`) com ecos do que aconteceu fora. O jogador escolhe sair ou continuar sabendo o preço — nada forçado, tudo consequente.

### 7.3. Gargalos e avanço

- **Gargalo:** ponto em que acúmulo não basta; exige compreensão, recurso específico, prova, combate real, ou tempo. Gargalo entre reinos é maior que entre estágios.
- **Avanço** [PROPOSTO, sequência do motor]: acúmulo suficiente → gargalo identificado (conhecido ou não pelo personagem) → condição de rompimento (recurso/mestre/reclusão/prova) → teste do motor → sucesso (reino/estágio sobe), falha (tempo/recurso perdidos, possível desvio) ou sucesso com preço (marca, lesão, dívida).
- **Avanço em combate** ("romper no meio da luta") é exceção de gênero, não rotina: só se o acúmulo já estava no limite e o motor autorizar o teste. IA não concede avanço por clímax narrativo.

### 7.4. Preço do poder demoníaco e bestial

| Via | Ganho | Preço contínuo | Preço de abuso |
|---|---|---|---|
| Demoníaca | Avanço rápido, técnica letal, medo | Marca percebível, instabilidade, fome da via [PROPOSTO] | Desvio mental/corporal, perda de controle, caça por ortodoxos |
| Bestial | Corpo, instinto, território, núcleo | Traço físico, instinto que disputa decisão, vínculo com tribo/território | Forma que não volta, instinto que vence, exílio da própria tribo |
| Ortodoxa (contraste) | Estabilidade, longevidade limpa, status | Lentidão, dependência de seita/manual/mestre | Estagnação, dívida institucional, gargalo sem atalho |

Regra de design: **nenhuma via é estritamente melhor.** Demoníaca ganha velocidade e paga estabilidade; bestial ganha corpo e paga forma/instinto; ortodoxa ganha estabilidade e paga tempo e instituição. Se uma via dominar, a simulação de três continentes desaba em um continente só.

---

## 8. Torneios, face, dívida e juramentos

### 8.1. Torneios

| Torneio | Quem convoca | O que está em jogo |
|---|---|---|
| Interno de seita/clã/tribo | Líder/anciãos | Posto, discípulo pessoal, recurso, face interna |
| Da Aliança [PROPOSTO: aliança de seitas ortodoxas do Murim] | Aliança | Ranking de jovens mestres, prestígio entre seitas, casamento/aliança |
| Imperial | Imperador Seo Mun-gyeol | Reconhecimento imperial, cargo, tributo aliviado ou aumentado, olho do trono |
| De jovens mestres | Varia (seita anfitriã, Aliança, Império) | Nome da geração: quem é o futuro Pico/Transcendente |
| De fronteira / desafio aberto [PROPOSTO] | Ninguém / costume | Provocação entre continentes, prisioneiro, passagem, humilhação pública |

- Torneio é **evento simulado com relógio** (anúncio → inscrição → chaveamento → resultado → eco), não cena solta. Quem não vai, perde face ou ganha fama de covarde — conforme reputação e motivo.
- Resultado de luta é do motor (reino, técnica, atributos, estado). Zebra existe porque número permite, não porque a IA quis.
- Torneio gera semente: rivalidade, lesão, manual apostado, noivado, assassinato fora da arena, recrutamento por seita maior.

### 8.2. Reputação e face

- **Face** é reputação pública por audiência: seita, Aliança, Império, fronteira, continente inimigo. Ganhar face num lugar pode perder noutro (vencer torneio imperial agrada o trono e irrita a Aliança, por exemplo).
- Face se ganha/perde em público: duelo, torneio, palavra cumprida/quebrada, tributo pago/recusado, discípulo que envergonha o mestre.
- Motor guarda reputação por facção/audiência (entidade `reputacao` existente, ver `07`); IA narra o sussurro, o brinde que não vem, a porta que se abre.

### 8.3. Dívida de sangue e vingança

- **Dívida de sangue:** obrigação nascida de morte/ferida/humilhação grave contra pessoa, linhagem ou facção. Tem credor, devedor, origem e estado (aberta, cobrada, paga, perdoada, herdada).
- **Vingança** é dívida cobrada em sangue. Linhagem herda dívida dos dois lados: filho do morto deve vingar; filho do matador é alvo. É motor de campanha longa sem roteiro — basta o estado existir.
- **Pagamento sem sangue:** compensação, manual, território, casamento, serviço, exílio. Negociação é cena; aceitação é decisão de NPC pelo motor (reputação, poder, custo), não gentileza da IA.
- **Dívida de favor** [PROPOSTO, irmã da de sangue]: vida salva, técnica ensinada, recurso dado. No Murim, favor não pago é face perdida; favor cobrado na hora errada é convocação disfarçada.

### 8.4. Juramentos

- Juramento é compromisso com testemunha (céu, seita, ancião, sangue) e consequência de quebra: face, expulsão, caça, desvio [PROPOSTO, conforme tipo]. Tipos: de discípulo, de irmandade jurada, de vingança, de serviço ao governante, de silêncio sobre segredo.
- Juramento quebrado não some: vira fato, reputação e, frequentemente, semente.

---

## 9. Progressão do jogador

Arco esperado, sem forçar roteiro:

1. **Fraquinho na seita:** Discípulo sem classe/externo. Aprende fundamento, conhece postos, erra, deve favor.
2. **Reconhecido:** interno, Terceira/Segunda Classe. Missões, rival, primeiro torneio, primeira dívida séria.
3. **Nome regional:** Segunda/Primeira Classe. Escolta, fronteira, manual disputado, olho de seita maior/Aliança/Império.
4. **Peça no tabuleiro:** Primeira Classe/Pico. Convocação, tributo, guerra de fronteira, sucessão da própria seita.
5. **Figura continental:** Pico/Transcendente em diante. Negocia com governante, segura fronteira, vira lenda ou cadáver famoso.
6. **Persistência:** parou de jogar aquele personagem? Ele continua no mundo como NPC simulado — envelhece, ensina, pode morrer, pode ser encontrado pela próxima história (ver `06`).

Nada disso é obrigatório: jogador pode ficar 50 sessões só no Murim, nunca cruzar fronteira, nunca ir a torneio imperial. O mundo evolui; o jogador escolhe onde pisa. Consequência não é coerção.

---

## 10. Conversa com o sistema próprio (sem quebrar o motor)

### 10.1. O que já existe (premissa)

Sistema próprio do app: **atributos, perícias 0–5, pontos de evolução/status/habilidade por nível, testes por pontos com chance calculada pelo motor.** Este documento não redesenha esse sistema; propõe o **mapeamento** do cultivo sobre ele.

### 10.2. Mapeamento proposto [PROPOSTO]

| Conceito Murim | Mapeamento proposto | Observação |
|---|---|---|
| Reino de cultivo | Faixa de nível/poder derivada + campo fechado próprio | Reino é estado legível (Pico é Pico); nível é número interno. Os dois coexistem: motor deriva um do outro por tabela fechada |
| Estágio no reino | Subfaixa dentro da faixa do reino | Inicial/intermediário/tardio/pico-do-reino |
| Qi / dantian | Recurso derivado de atributos + reino [PROPOSTO] | Gasto/recuperação por técnica e descanso; fórmula é lacuna (§10.4) |
| Técnica conhecida | Habilidade com grau de domínio (§4.5) | Comprada/evoluída com pontos de habilidade + pré-requisitos (manual, mestre, reino mínimo) |
| Arte de espada/punho/palma/passos | Perícia 0–5 da família + técnicas específicas | Perícia mede fundamento; técnica mede aplicação nomeada |
| Circulação / cultivo | Perícia própria 0–5 [PROPOSTO] | Governa avanço, desvio e recuperação; teto ligado ao reino |
| Elixir/manual/mestre | Pré-requisito e modificador de teste | Não são pontos: são condição de mundo. Sem manual, não há onde gastar ponto |
| Face/reputação | Entidade `reputacao` existente | Não é atributo do personagem; é relação com audiência |
| Dívida/juramento | Fato/relação com estado (ver `07`) | Não é número de ficha; é obrigação simulada |
| Desvio/lesão de meridiano | Estado/condição com duração e teto | Afeta testes até recuperar; pode ser permanente |

### 10.3. O que é número do motor e o que é só narração

**Motor decide (número/estado):** reino e estágio; sucesso/falha e chance de todo teste (combate, prova, avanço, desvio, cópia de manual); dano e lesão; gasto de qi; preço e estoque; quem venceu torneio; se NPC aceita pagamento de dívida; se convocação chega e o que a recusa custa; envelhecimento, morte e sucessão.

**IA narra (sem decidir):** sensação do qi, estilo da técnica, medo e face na sala, rumor ouvido, descrição de manual/elixir/paisagem, diálogo dentro do que o NPC sabe (camadas de informação, ver `06`), eco de crônica em linguagem de cena.

**Fronteira dura:** se a frase da IA muda estado ("você avançou", "ele aceitou", "o elixir era verdadeiro", "ninguém viu"), ela só pode ser escrita **depois** que o motor decidiu e registrou. Antes disso, é proposta de cena, não fato.

### 10.4. Lacunas explícitas (não inventar em cena)

1. Tabela exata reino ↔ faixa de nível e pontos por nível.
2. Fórmula de qi (capacidade, gasto por técnica, recuperação).
3. Chance-base e modificadores de avanço de gargalo e de desvio.
4. Dano/lesão por família de técnica e por diferença de reino.
5. Preços, salários, tributo em número e economia de recurso de cultivo.
6. Taxa de envelhecimento/longevidade por reino e por raça (50 raças-base).
7. Efeito numérico de talento, pureza de via e qualidade de elixir/manual.
8. Regras de combate em grupo, emboscada e diferença brutal de reino (quando o teste nem é rolado porque o resultado é certo).

Enquanto a lacuna existe, o comportamento correto é: motor usa o que já tem (atributos/perícias/testes por pontos), IA narra sem fechar número, e o documento registra a lacuna. Lacuna explícita é design; número inventado pela IA é bug.

---

## 11. Resumo para os outros documentos

- Escala única de 8 reinos [PROPOSTO] para os três continentes; via muda, régua não.
- Técnica/manual/mestre/linhagem são patrimônio e relação, não só item de ficha — exigem dado próprio ou reaproveitamento cuidadoso (ver `07`).
- Reclusão, torneio, dívida e convocação ligam progressão pessoal à simulação do mundo (ver `06`): subir de reino muda o que o mundo pede de você.
- Mapeamento sobre atributos/perícias 0–5/pontos/testes por pontos é proposta; fórmulas são lacuna explícita até decisão e implementação.

## 12. Absorção da pesquisa Murim (2026-12-16) [PROPOSTO]

Comparação de escalas obra a obra em `pesquisa-murim/09-hierarquia-marcial.md`, sem fundir escadas. O que entra como detalhe proposto:

- **Tronco validado:** Terceira → Segunda → Primeira Classe → Pico → Transcendente é o tronco comum do gênero (A); leitor de manhwa reconhece sem explicação. "Discípulo" é estado/vínculo, não reino. Fechar em Mestre Supremo → Lenda Viva evita inflação de tetos (Mítico, Imortal, Vazio, Fusão Divina); Lenda Viva tende a reclusão/mito, teto que não governa.
- **Convenção própria registrada:** em *Nano Machine*, "Supreme Master" fica dois degraus acima do Transcendente; em Samcheon, Mestre Supremo comprime o topo. Não é erro a corrigir pelo cânone de prateleira — é convenção do mundo, e a IA narra pela régua de Samcheon.
- **Subestágios só no motor [PROPOSTO]:** entrada/estabelecido/ápice de Pico em diante como profundidade numérica interna; no mundo, diz-se "mestre de Pico" e estima-se o resto por reputação. Vocabulário fechado não incha.
- **Três eixos separados:** reino (motor), cargo/cadeira (política) e reconhecimento (lista/apelido diegético, podendo estar errado). Ortodoxos, Culto e Mendigos publicam listas divergentes dos mais fortes, com omissões por interesse; nenhuma lista é a escala.
- **Cadeiras escassas com vacância [PROPOSTO]:** Nove Espadas com vaga numerada; promoção por vacância, derrota formal ou nomeação imperial contestada. Disputa pela cadeira vaga é relógio natural sem forçar enredo.
- **Requisito de reino para cargo, com exceção política:** ancião exige em geral Pico/Transcendente; jovem mestre herda cargo sem reino. Cargo abaixo do requisito é onde golpe e humilhação nascem; registrar no estado.
- **Ancião supremo como veto silencioso:** aposentado em reclusão de reino aproximadamente conhecido não governa, impede — inclusive impede Imperador e Demônio Celestial de tratarem a seita como vassala simples.
- **Técnica secreta e arma lendária como objetos de estado:** dono, guardião, quem conhece qual capítulo, quem reivindica; efeito numérico fechado no motor, narração livre no estilo. Idade × reino como marcador de anomalia (jovem demais para o reino = talento, elixir, técnica proibida ou mentira de lista). Dantian destruído como morte social, não só lesão.
- **Não importar números da compilação:** expectativa de vida, notas de seita/arma e formações do MurimVerse são invenção de template (C), sem valor de balanceamento.

**Habilidades/técnicas ficam para depois** (decisão do autor, 2026-12-16): módulo separado, com as ideias próprias dele, quando ele quiser ser mais específico. Não fechar desenho de habilidades sem ele trazer as ideias.

**Economia dupla** (correção do autor, 2026-12-16): não é só dinheiro — tem **moedas/pedras espirituais, que valem mais que dinheiro para os cultivadores**. Num mundo de cultivo a moeda comum tem pouco peso; **o que manda são as pedras espirituais**. Moeda comum é do povo, da pousada e do imposto; pedra espiritual é a moeda real do cultivo — paga manual, pílula, artefato, entrada em leilão de seita e favor de especialista. Pedras têm graus e qualidade amarrados ao ranking estilo Martial Peak: pedra de grau alto não se troca por monte de moeda comum, porque quem cultiva não come prata.

E cultivador **usa a pedra espiritual para cultivar, absorvendo a energia dela** (completo do autor, 2026-12-16): pedra espiritual é **moeda e recurso de cultivo ao mesmo tempo**. Gastar pedra é gastar progresso — cada compra com pedra é nível que não subiu, e cada avanço absorvendo pedra é fortuna queimada. É essa tensão que faz pedra de grau alto valer guerra de seita.
