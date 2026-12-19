# Samcheon — Continente Humano: Murim [PROPOSTO]

> **Estado do documento:** proposta de worldbuilding para aprovação. Tudo o que não vem da folha de cânone compartilhada está marcado como **[PROPOSTO]** — nomes de lugares, seitas, clãs, cidades, NPCs, técnicas, instituições e números. Nada aqui é implementação; é desenho de mundo para o motor de simulação e para a narração.
>
> **Folha de cânone respeitada (sem alteração):** o mundo é **Samcheon, "os Três Céus"**; três continentes em volta do **Mar das Três Marés**. O continente humano é **Murim (Continente Central)**, a leste, governado pelo **Império de Cheongun** e pelo **Imperador Seo Mun-gyeol**. A noroeste fica o **Abismo Carmesim** (demônios), governado pela **Rei dos Demônios, Yeo Hwa-ran**, separado do Murim pelo **Estreito do Véu** e pela **Ponte de Ossos** (fronteira norte). Ao sul/sudeste ficam as **Terras Feras**, governadas pelo **Rei das Bestas, Baek Ho-jun**, separadas do Murim pelo **Rio de Sangue** e pela **Floresta de Fronteira** (fronteira sul). No Murim só vive a raça **humano**. O **Culto Demoníaco** é humano — nome e fama —, liderado pelo **Demônio Celestial**, distinto dos demônios reais do Abismo Carmesim, que o Culto odeia mas é acusado de servir. Sem sub-raças no mundo novo.

## Princípios de funcionamento (como este continente entra na simulação)

1. **Mundo vivo, sem roteiro forçado.** O Murim evolui em blocos de tempo mesmo sem o jogador: seitas disputam discípulos e prestígio, clãs negociam casamentos, preços sobem e descem, a fronteira esquenta ou esfria. Nenhum evento "tem que acontecer" na campanha do jogador; eventos nascem do estado do mundo e chegam a ele pela posição que ele ocupa (a seita dele, a cidade onde está, a estrada que pegou).
2. **Murim clássico jogável por inteiro.** Um jogador pode passar 50 sessões só aqui: entrar fraquinho numa seita, aprender técnica, subir de classe, virar jovem mestre, casar, fundar escolta, envelhecer. As outras terras continuam simulando "lá fora" — notícias, refugiados, preços e ordens imperiais são a forma como elas vazam para dentro do Murim clássico.
3. **Hierarquia é o canal da guerra.** Não há "missão principal" imposta. Se a guerra estourar e o Imperador ordenar a defesa, a ordem desce: Imperador → burocracia e Guarda Imperial → Aliança Murim / Culto / clãs → seita do jogador → discípulo. O jogador pode obedecer, negociar, desertar, fingir doença ou trocar de lado — tudo com consequência social simulada, nenhuma com trava de roteiro.
4. **Personagem persiste.** Se o jogador largar uma história e começar outra no mesmo mundo, o personagem antigo continua vivendo no Murim como NPC: envelhece, pode virar ancião da seita, morrer numa guerra de fronteira ou ser citado como lenda local. O mundo não reseta por campanha.
5. **Guerra é o normal; paz é trégua.** Humanos, demônios e feras não se entendem de verdade. Tratados, mercados de fronteira e casamentos diplomáticos existem, mas são pausas táticas que qualquer lado rompe quando compensa. Território muda de mão nos dois sentidos: o Murim pode tomar terra do Abismo e das Terras Feras, e perder a sua.
6. **Três forças sob o Império** (decisão do autor, 2026-12-16). O Império é a autoridade no papel, com poder muito alto, acima de todos. Abaixo dele o Murim se separa em três forças em atrito permanente: as **seitas ortodoxas** (top seitas no topo, clãs-família ao lado sem subordinação — abaixo em tamanho/tradição, iguais um a um em especialista —, escolas menores e famílias abaixo; maior harmonia com o Império), o **Clã Demoníaco** (mais na dele, junto às muralhas da fronteira norte, ligado ao Império pelo tratado de aliança antigo, sem se ver como vassalo) e o **Clã dos Mendigos**, a terceira força, espalhado pelo continente inteiro dentro do Império, das seitas e dos clãs, maior rede de informação do Murim, aliado de todos no discurso e atrás da própria vantagem na prática — inclusive com a possibilidade de um infiltrado seu dentro do Clã Demoníaco, onde entrar é o mais difícil. O Sapa é a margem não ortodoxa que lucra com o atrito, não uma quarta força.
7. **Anti-invenção na narração.** IDs permanentes (`city.<slug>`, `npc.<slug>`, minúsculas, sem acento) identificam o que existe. A IA narra a partir do estado; ela não cria seita, cidade ou mestre novo sem registro. O que está neste documento é o inventário inicial proposto desse registro para o continente humano.

**Escala de cultivo usada nas fichas [PROPOSTO]:** Discípulo → Terceira Classe → Segunda Classe → Primeira Classe → Pico → Transcendente → Mestre Supremo → Lenda Viva. É uma escala de reputação e poder prático no江湖 (mundo marcial), não uma garantia matemática: um Primeira Classe com veneno, terreno e preparo mata um Pico descuidado, e todo mundo no Murim sabe disso.

---

## 1. Geografia do Murim [PROPOSTO]

O Murim é o continente central e oriental de Samcheon, banhado a leste pelo Mar das Três Marés. É o menor dos três em área bruta e o mais densamente povoado: terras agrícolas boas, rios navegáveis, estradas imperiais e uma população humana que compensa em número, organização e técnica marcial o que não tem em força bruta ou longevidade.

### 1.1 Regiões [PROPOSTO]

| Região [PROPOSTO] | Onde | Caráter | Quem manda de fato |
|---|---|---|---|
| Planície Central Imperial | Centro do continente, em volta da capital | Arrozais, estradas retas, postos de correio, impostos pagos em dia. O Murim "oficial". | Burocracia imperial; seitas presentes, mas vigiadas |
| Cinturão das Montanhas do Dao | Centro-oeste, cordilheira de picos e vales | Mosteiros, seitas taoístas e de espada, eremitas, manuais escondidos em cavernas. | Seitas justas; o Imperador cobra tributo e finge não ver o resto |
| Norte do Véu | Faixa norte, rumo ao Estreito do Véu e à Ponte de Ossos | Frio, vento, fortalezas, cemitérios de guerra, contrabando com o Abismo. | Guarda Imperial e seitas de fronteira |
| Margem do Rio de Sangue | Faixa sul, ao longo do Rio de Sangue e da Floresta de Fronteira | Calor úmido, mata fechada, emboscadas, aldeias que mudam de lado conforme o ano. | Clãs arqueiros, companhias mercenárias, aldeões que não confiam em ninguém |
| Costa das Três Marés | Leste, portos e falésias | Comércio marítimo, piratas, salinas, notícias dos outros continentes chegam primeiro aqui. | Clãs comerciantes e a marinha imperial |
| Sertão Cinzento | Sudoeste interior, terras secas e minas | Ferro, carvão, cassinos, Sapa, gente que não quer ser encontrada. | Sapa e clãs ferreiros; a lei imperial é uma sugestão |
| Vale das Cem Ervas | Sudeste montanhoso, vales úmidos | Ervas medicinais e venenosas, elixires, médicos e envenenadores da mesma família. | Seita médica e clã do veneno, em guerra fria permanente |

### 1.2 Fronteira norte — demônios (Abismo Carmesim)

A fronteira norte é a mais antiga e a mais odiada. O **Estreito do Véu** é uma faixa de mar estreita, de névoa quase permanente, onde navios somem e onde, em noites calmas, ouvem-se sinos do outro lado. A **Ponte de Ossos** é a única passagem terrestre firme: uma ponte-causaçada de pedra e osso [PROPOSTO: construída sobre os destroços de exércitos antigos, e cada geração acrescenta os seus mortos à estrutura — literalmente, como material de reparo e como recado].

- **Do lado humano [PROPOSTO]:** fortalezas em cadeia, torres de sinal com fumaça e espelhos, guarnições rotativas pagas pelo tributo das seitas. A cidade-fortaleza de Bukmun (ver §8) guarda a cabeceira humana da Ponte.
- **Regras não escritas [PROPOSTO]:** ninguém cruza a Ponte de dia sem bandeira de trégua; à noite, todo mundo cruza — contrabandistas, espiões, desertores e coisas piores. Prisioneiros são trocados em datas fixas, com cerimônia e insultos ritualizados.
- **O que vaza para o Murim:** refugiados humanos de aldeias tomadas, ferro e cristal do Abismo no mercado negro, doenças novas, e a acusação eterna contra o Culto Demoníaco ("vocês servem a eles"), que o Culto rebate com ódio genuíno e demonstrações públicas de crueldade contra prisioneiros demoníacos — o que só piora a fama.

### 1.3 Fronteira sul — feras (Terras Feras)

A fronteira sul é menos uma linha e mais uma zona. O **Rio de Sangue** corre largo e lento, vermelho de sedimentos (e, dizem os velhos, de outra coisa), e além dele a **Floresta de Fronteira** engole estradas em uma estação. Aldeias ribeirinhas pagam "proteção" a quem estiver mais perto: coletor imperial num ano, bando fera no outro, companhia mercenária no terceiro.

- **Do lado humano [PROPOSTO]:** não há muralha contínua — há torres, aldeias-fortaleza, patrulhas de clãs arqueiros e recompensas por cabeça de batedor fera. A cidade de Namgang (ver §8) é o último porto fluvial confiável antes da mata.
- **Regras não escritas [PROPOSTO]:** mercado de trégua na margem em lua cheia, onde humanos e feras trocam peles, ervas, sal e prisioneiros sem se matarem — quase sempre. Quem quebra o mercado perde o direito de voltar, dos dois lados.
- **O que vaza para o Murim:** peles e presas valiosas, ervas que só crescem na mata, mercenários feras em cidades humanas (raros, caros, vigiados), e a sensação permanente de que a mata está avançando um palmo por ano.

### 1.4 Rotas [PROPOSTO]

- **Estrada Imperial do Centro:** capital → planície → costa. Pavimentada, com postos de correio e hospedarias licenciadas. É por ela que ordens, tributos e convocações viajam rápido — e por ela que um fugitivo é procurado primeiro.
- **Caminho das Montanhas:** trilha de seita em seita pelo Cinturão do Dao. Lento, bonito, cheio de duelos de jovens mestres e de monges que testam viajantes com enigmas e socos.
- **Rota do Norte:** capital → Bukmun → Ponte de Ossos. Estrada militar; em tempo de guerra vira fila de carroças de grão e ferro, e o preço de tudo no norte dobra.
- **Rota do Rio:** Namgang desce o Rio de Sangue até o mar. Barcos de carga, escoltas marciais, piratas fluviais e o mercado de trégua.
- **Rota do Sal:** das salinas da costa para o interior. O sal é monopólio imperial; a rota é vigiada e o contrabando dela financia metade do Sapa.
- **Trilhas sem nome:** contrabando norte, fuga para o Sertão Cinzento, peregrinação de mendigos-informantes. Quem conhece as trilhas vale dinheiro; quem as desenha num mapa vale mais morto.

### 1.5 Clima e estações [PROPOSTO]

Quatro estações marcadas, com inverno duro no norte e monção no sul. A simulação usa as estações como relógio prático: inverno fecha a Ponte de Ossos para exércitos (mas não para batedores); monção incha o Rio de Sangue e corta a fronteira sul; colheita enche os celeiros e os cofres — e é quando o Imperador cobra tributo e quando campanhas são lançadas, porque exército marcha de barriga cheia.

---

## 2. O Império de Cheongun e o Imperador Seo Mun-gyeol

### 2.1 Como ele unificou o reino humano [PROPOSTO no detalhe; o fato é cânone]

Antes de Seo Mun-gyeol, o Murim era um mosaico: reinos pequenos, cidades-seita, clãs que eram estados, e um江湖 que obedecia só a si mesmo. Ele não unificou vencendo todos em batalha — unificou **comprando, casando, perdoando dívidas, vazando segredos e deixando os inimigos se matarem entre si** antes de oferecer a paz com o nome dele em cima.

O método, como os historiadores imperiais o contam e como os velhos das seitas o corrigem em voz baixa [PROPOSTO]:

1. **Começou pequeno e útil.** Herdeiro de um reino médio da planície central, Seo Mun-gyeol fez-se indispensável: arbitrava disputas entre seitas, emprestava grão em ano de fome, guardava reféns "para educação" e devolvia-os bem tratados e bem doutrinados.
2. **Vendeu proteção contra os outros continentes.** Cada incursão demoníaca pelo norte e cada razia fera pelo sul era prova viva do discurso dele: "sozinhos, vocês são aldeias; juntos sob uma bandeira, somos um império". Ele não precisava inventar o medo — só precisava ser o único com um plano, um celeiro e um exército pago em dia.
3. **Comprou o江湖 em vez de esmagá-lo.** Às seitas justas ofereceu reconhecimento oficial, terras e lugar na Aliança Murim sob patrocínio imperial. Aos clãs, monopólios e casamentos. Ao Sapa, anistia seletiva e licença para existir onde não atrapalhasse. Com o Culto Demoníaco, o acordo mais escandaloso: um **tratado de aliança** feito há muito tempo entre o antigo Demônio Celestial e o Imperador. O Culto não se vê como vassalo do Império — nem o Demônio Celestial atual, nem os do Culto: para eles é aliança entre iguais, com o Culto segurando as muralhas da fronteira norte. O Império registra o mesmo tratado como existência tolerada e território reconhecido em troca de tributo e serviço de fronteira.
4. **Escolheu duas guerras curtas e venceu as duas.** Contra quem recusou tudo, foi implacável e rápido — e depois perdoou os sobreviventes em público, com banquete. A mensagem ficou: resistir custa tudo; ajoelhar custa só o orgulho, e ele devolve parte do orgulho em títulos.
5. **Corou-se Imperador de Cheongun** e, no mesmo decreto, confirmou cada seita, clã e até o Culto nos seus lugares — desde que pagassem tributo e atendessem à convocação. Unificação por contrato, não por ocupação: é por isso que o Murim continua parecendo o Murim clássico de manhwa, com seitas, jovens mestres e duelos — só que agora há um teto sobre todos, e o teto tem nome, endereço e cobradores.

O apelido que ninguém usa na frente dele — **o picareta** — vem daí: ele sempre sai do acordo com mais do que entrou, e a outra parte só percebe anos depois. Mestres supremos que poderiam vencê-lo num duelo descobrem que o duelo nunca acontece: há sempre um banquete, um casamento, uma dívida antiga, um discípulo refém bem tratado ou uma guerra na fronteira que torna o duelo "inoportuno".

### 2.2 O Imperador como pessoa e como força da simulação [PROPOSTO]

- **Cultivo:** oficialmente Mestre Supremo; na prática, ninguém vivo viu Seo Mun-gyeol lutar a sério em décadas. A dúvida é uma arma: cada facção estima a força dele pelo próprio medo. (Ficha em §9, `npc.seo-mun-gyeol`.)
- **Estilo:** cortesão, paciente, engraçado quando quer, com memória perfeita para favores e ofensas. Prefere um inimigo endividado a um inimigo morto — morto não paga tributo nem guarda fronteira.
- **Fraquezas reais [PROPOSTO]:** idade avançando; sucessão não resolvida em público (filhos e sobrinhos competindo em silêncio); dependência do tributo das seitas para sustentar as duas fronteiras; e o fato de que o sistema inteiro é costurado na pessoa dele — se ele cair, cada contrato vira papel.
- **O que ele quer agora:** consolidar, encher celeiros e cofres, mapear os outros continentes e preparar a exploração deles (ver §2.6). Não por glória vazia: por cálculo. Quem chegar primeiro às riquezas do Abismo e das Terras Feras define o próximo século — e ele não pretende deixar Yeo Hwa-ran nem Baek Ho-jun chegarem antes.

### 2.2.1 As Nove Espadas e os Três Pilares (decisão do autor, 2026-12-16)

O Império tem as **Nove Espadas**: os nove guerreiros mais poderosos do Império. Entre eles estão os **Três Pilares**, que são quem rege o Império no dia a dia, abaixo do Imperador. Nomes dos nove e dos três: pendentes, decisão do autor.

1. **O General, líder do exército.** Comanda as tropas na defesa do reino: **mais de dois milhões de soldados** que protegem o reino humano, nas muralhas, fronteiras e guarnições. É a força bruta organizada do Império — o que as três forças do Murim não têm em número, o exército imperial tem.
2. **O Estrategista, conselheiro do Imperador.** É quem faz o reino fluir: administração, estratégia, corte, números. Mas ele tem um segredo: **é sádico**, vive em conflito constante com o Imperador, e o Imperador **não consegue depor ele**, porque ele tem influência demais na corte. Pior: **ele vende segredos do Império para todos** — para dentro e para fora do Império — tentando derrubar a família imperial. O homem que faz o reino funcionar é o mesmo que vaza o reino por dentro, e todo mundo que compra segredo dele, de seita ortodoxa a casa do Abismo, vira peça no jogo dele. E o pior: **o Imperador sabe de alguns vazamentos, mas não pode fazer nada, porque não tem provas** — e se mandar matar a Segunda Espada, **vai ter revolta**: a corte, os clientes e os devedores do Estrategista se levantam, e o reino que ele faz fluir para de fluir. O especialista analista está preso ao próprio analista traidor. Os dois **brigam intelectualmente**, em silêncio e em público disfarçado de debate de corte: o Imperador sabe que o Segundo quer a queda da família imperial, e o Imperador quer ele morto — mas o Estrategista tem **os aristocratas como aliados, não todos, mas alguns muito influentes**, e é essa rede que torna qualquer prova, deposição ou assassinato um risco de revolta. Cada audiência entre os dois é uma partida em que um testa o que o outro sabe.
3. **O líder da Guarda Pessoal do Imperador.** Faz a defesa direta do Imperador. Ele e o **Esquadrão das Sombras** são os leais à família imperial, ligados por um **contrato de sangue** — cuja origem e regras ficam para desenvolver depois, com o autor.

Os outros seis das Nove Espadas: postos, nomes e lealdades pendentes. A tensão estrutural é clara: dos Três Pilares que regem o Império, um comanda o exército, um vende o Império por dentro e um protege o Imperador com contrato de sangue. O especialista analista no trono sabe disso — e governa mesmo assim, porque depor o Estrategista custaria a corte, e a corte é onde o reino flui.

### 2.3 Tributo: o preço de existir [PROPOSTO]

Toda facção reconhecida paga tributo ao Império. Não é só dinheiro — é uma mistura desenhada para amarrar cada um pelo que ele tem de mais valioso:

| Quem paga | Paga em quê [PROPOSTO] | O que recebe em troca |
|---|---|---|
| Seitas justas | Serviço de fronteira rotativo, discípulos para a Guarda Imperial, elixires e médicos em campanha, imposto sobre terras | Reconhecimento, terras, proteção legal contra clãs e Sapa, lugar na Aliança |
| Clãs marciais | Dinheiro, produtos (ferro, armas, transporte), jovens mestres em serviço imperial por temporadas | Monopólios regionais, títulos, casamentos com a nobreza menor |
| Culto Demoníaco | O que o Império chama de tributo mais pesado em serviço — guarnições nas muralhas da fronteira norte, batedores, prisioneiros demoníacos entregues vivos — e o Culto chama de contribuição de aliado | Existência tolerada, território reconhecido, não ser caçado pela Aliança com bênção imperial; para o Culto, nada disso é favor: é o tratado entre iguais |
| Sapa (quando paga) | Dinheiro sem perguntas, informações, "taxas" de cassino e mercado | Ser ignorado — até deixar de pagar |
| Cidades e aldeias | Grão, sal, trabalho, recrutas | Estrada, correio, guarnição, juiz imperial |

Atrasar tributo não gera invasão imediata; gera **auditoria** — e auditor imperial com escolta marcial é uma humilhação pública que custa prestígio, discípulos e casamentos. Recusar tributo é declarar-se fora do contrato: perde-se a proteção imperial e qualquer rival pode atacar com a lei do lado dele. É assim que o Imperador governa sem precisar de exército em cada montanha.

### 2.4 Convocação imperial [PROPOSTO]

Quando a guerra aperta, o Imperador emite a **convocação**: ordem selada que desce pela hierarquia nomeando quantos lutadores, de que classe mínima, cada facção deve apresentar, onde e até quando.

- A Aliança Murim distribui a cota entre as seitas justas; cada seita escolhe quem vai (e quem fica — decisão que gera drama interno: mandar o melhor discípulo é honra e risco; mandar o pior é vergonha descoberta no campo).
- O Culto recebe cota própria, geralmente para a fronteira norte, onde a crueldade dele contra demônios reais é útil e onde, se ele sangrar, ninguém no Murim chora.
- Clãs mandam jovens mestres e escoltas; o Sapa "voluntaria" mercenários por preço dobrado.
- **Para o jogador:** a convocação chega pela seita/clã dele, com nome, prazo e consequência. Ir pode significar glória, técnica nova aprendida em campanha, ferimento, amizade com gente de outras facções ou morte. Não ir pode significar punição, fuga, vida de renegado ou proteção de um patrono. Nada disso é roteiro: é a hierarquia funcionando, e o jogador reagindo dentro dela.

### 2.5 Burocracia imperial × seitas [PROPOSTO]

O atrito permanente do Murim é entre dois mundos que se desprezam educadamente:

- **A burocracia** (ministérios, censores, coletores, juízes, registros de terra e de discípulos) acredita em papel, carimbo e precedente. Para ela, seita é uma associação armada tolerada; mestre supremo é um contribuinte difícil.
- **O江湖** (seitas, clãs, Sapa, Culto) acredita em reputação, juramento, linhagem de técnica e vingança de sangue. Para ele, burocrata é um covarde com pincel — até o dia em que o pincel corta o tributo, fecha a estrada ou declara a seita "não reconhecida".
- **Onde colidem:** registro de discípulos (o Império quer saber quantos lutadores cada seita tem; as seitas mentem), manuais marciais (o Império quer cópias arquivadas "para preservação"; nenhuma seita entrega a técnica-assinatura verdadeira), duelos (legais com testemunhas e registro; ilegais quando matam herdeiro de clã importante), e casamento (a burocracia registra; o江湖 decide por prestígio e técnica).
- **A Guarda Imperial [PROPOSTO]** é a ponte e a ameaça: corpo de elite formado por discípulos cedidos pelas seitas, clãs e até pelo Culto, treinados juntos, leais ao Imperador acima da origem. Serve para guardar a capital, escoltar auditores e convocações — e para lembrar a cada seita que um filho dela veste o uniforme imperial. Comandante em §9, `npc.jin-mu-yeong`.

### 2.6 O relógio da exploração [PROPOSTO]

O futuro que o cânone anuncia — o Imperador decidir explorar os outros continentes — entra na simulação como um **relógio de longo prazo**, não como evento marcado:

- **Sinais fracos (anos iniciais):** cartógrafos imperiais comprando mapas de contrabandistas; recompensas por prisioneiros vivos e por "relatos verificáveis" do Abismo e das Terras Feras; portos recebendo verba para docas maiores; jovens mestres incentivados a servir na fronteira "para conhecer o inimigo".
- **Sinais fortes:** frota de exploração sendo montada na costa; embaixadas (espiões com título) trocadas sob trégua; estoque estratégico de grão, ferro e elixires crescendo além do consumo de defesa; convocação de "voluntários" com promessa de terras do outro lado.
- **O gatilho não é data, é condição [PROPOSTO]:** celeiros cheios + fronteira estável por um ciclo + sucessão minimamente amarrada + uma oportunidade (guerra civil no Abismo, seca nas Terras Feras, um tratado rompido pelo outro lado que sirva de pretexto). Se as condições não vierem, a exploração atrasa décadas e o jogador pode viver a vida inteira no Murim clássico sem ver uma vela imperial partir. Se vierem, a ordem desce pela hierarquia como qualquer convocação — maior, mais longe, com promessa de terra e título para quem voltar.
- **Espelho nos outros continentes:** Yeo Hwa-ran e Baek Ho-jun têm os próprios relógios. A corrida é o motor de fundo do mundo: cada lado explora, espiona e se arma porque sabe que os outros também estão fazendo isso.

---

## 3. A Aliança Murim (facção justa) [PROPOSTO]

A **Aliança Murim** é a confederação das seitas e clãs justos (ortodoxos) do continente: não um governo, mas um pacto de defesa mútua, arbitragem de disputas, padrões de conduta e representação coletiva diante do Imperador.

### 3.1 Estrutura [PROPOSTO]

- **Líder da Aliança:** eleito (na prática, negociado) entre os mestres das grandes seitas para mandato longo, com sede itinerante que costuma ficar na cidade-seita de Seonggeom ou na capital, conforme o vento político. O líder atual está em §9 (`npc.han-seok-jun`). O cargo dá prestígio enorme e poder real limitado: ele convoca, arbitra, propõe cotas de convocação e fala pelo江湖 justo — mas cada seita guarda a própria montanha, técnica e orgulho.
- **Conselho de Anciãos:** um representante por grande seita e clã justo. Decide por consenso forçado: votações raras, banquetes longos, e a ameaça silenciosa de uma seita simplesmente não aparecer na próxima guerra.
- **Salão de Arbitragem:** onde disputas de território, técnica roubada, casamento desfeito e vingança de sangue são julgadas "pela lei do江湖" — testemunhas, juramentos e, quando tudo falha, duelo regulado entre campeões.
- **Registro de Jovens Mestres:** lista pública e ferozmente disputada dos talentos da geração, alimentada por torneios, feitos de fronteira e fofoca de mendigos-informantes. Estar nela vale casamento, discípulos e preço de escolta; sair dela por derrota ou escândalo custa o mesmo, ao contrário.
- **Tesouro comum:** financiado por cotas das seitas; paga viúvas de fronteira, recompensas por criminosos do Sapa e o banquete anual onde tudo é decidido de verdade.

### 3.2 Como convive sob o Imperador [PROPOSTO]

A Aliança é, ao mesmo tempo, **escudo e coleira** — e os dois lados sabem:

- Para as seitas, a Aliança negocia coletivamente o tributo e a cota de convocação, impedindo o Imperador de apertar uma seita isolada até quebrá-la.
- Para o Imperador, a Aliança é um interlocutor único que pode ser cobrado, subornado com honrarias e responsabilizado: "controle os seus jovens mestres, ou eu controlo".
- O líder da Aliança recebe título imperial e lugar na corte — honra que metade do江湖 vê como reconhecimento e a outra metade como domesticação. Cada líder vive esse fio de navalha; o atual é acusado, em sussurro, de ser "o melhor ministro que o Imperador não precisou nomear".
- **Linha vermelha dos dois lados:** o Imperador não nomeia patriarca de seita nem proíbe técnica; a Aliança não mantém exército permanente nem negocia com os outros continentes por conta própria. Quem cruzar a linha primeiro paga o preço político — e a simulação cobra.

### 3.3 O que a Aliança faz no dia a dia da simulação [PROPOSTO]

Arbitra disputas (gerando missões de escolta, investigação e duelo), organiza o torneio de jovens mestres, distribui cotas de fronteira, emite cartas de recomendação que abrem portas em cidades justas, e mantém a lista de procurados do Sapa e do Culto quando o Culto passa do limite tolerado. Para um discípulo iniciante, a Aliança é o "mundo grande" que ele ouve falar na montanha e só encontra quando desce dela.

---

## 4. Seitas justas [PROPOSTO] — 9 seitas

Nomes originais, arquétipos clássicos de manhwa Murim. "Posto na Aliança" é prestígio prático (quem senta onde, quem é ouvido primeiro), não hierarquia formal. Líderes citados por título; os que são NPCs principais estão fichados em §9.

### 4.1 Seita da Espada Celeste Serena [PROPOSTO]
- **Arquétipo:** espada ortodoxa, a "primeira seita" aos olhos do público.
- **Sede:** Monte Seonggeom, sobre a cidade-seita de Seonggeom (§8), no Cinturão das Montanhas do Dao.
- **Técnica-assinatura [PROPOSTO]:** *Espada do Céu Quieto* — cortes econômicos, postura imóvel, o golpe único que decide; discípulos treinam anos de forma antes do primeiro fio de qi na lâmina.
- **Posto na Aliança:** topo simbólico; fornece com frequência o líder da Aliança ou o seu maior rival.
- **Tensão:** orgulho de linhagem contra o clã de espada Lee (quem é a "verdadeira" espada do Murim?); discípulos cedidos à Guarda Imperial voltam leais ao Imperador e são vistos como meio-estrangeiros na própria montanha.
- **Para o jogador:** começo clássico de protagonista — disciplina dura, técnica limpa, política interna entre linhagens de mestres.

### 4.2 Templo do Punho de Bronze [PROPOSTO]
- **Arquétipo:** monges guerreiros, punho e corpo de ferro.
- **Sede:** mosteiro-fortaleza no norte da planície central, a meio caminho da fronteira [PROPOSTO].
- **Técnica-assinatura [PROPOSTO]:** *Corpo de Sino de Bronze* — endurecimento corporal, punhos e antebraços como maças; monges de alto nível ignoram lâminas comuns e cobram caro por isso em joelhos e coluna na velhice.
- **Posto na Aliança:** respeitadíssimo, pouco político; é o voto moral do Conselho.
- **Tensão:** voto de não-matar contra serviço de fronteira onde matar é o trabalho; monges jovens que querem glória contra anciãos que querem silêncio. Aceita órfãos de guerra — e a fronteira produz órfãos sem parar.
- **Para o jogador:** caminho do corpo e da paciência; missões de escolta de peregrinos e defesa de aldeias.

### 4.3 Pavilhão do Dao Vazio [PROPOSTO]
- **Arquétipo:** taoístas, espada e talismã, qi e longevidade.
- **Sede:** picos altos e neblina do Cinturão do Dao, acessível por escadaria de pedra e teimosia [PROPOSTO].
- **Técnica-assinatura [PROPOSTO]:** *Palma do Vazio que Retorna* — redireciona força alheia, passos que "não estão onde o golpe chega"; também guardam técnicas de respiração e longevidade que o Imperador cobiça discretamente.
- **Posto na Aliança:** alto e distante; faltam a reuniões e são perdoados porque ninguém quer brigar com quem vive 120 anos.
- **Tensão:** desapego pregado contra tesouro de elixires acumulado; eremitas que abandonam a seita levando metade de uma técnica e viram lenda ou problema.
- **Para o jogador:** caminho do qi e da esquiva; segredos de longevidade como moeda política.

### 4.4 Vale das Cem Ervas [PROPOSTO]
- **Arquétipo:** medicina justa (e veneno, quando necessário e negável).
- **Sede:** vale úmido sobre a cidade de Yakcho (§8), no Vale das Cem Ervas.
- **Técnica-assinatura [PROPOSTO]:** *Agulhas do Rio Calmo* — acupuntura marcial, diagnóstico pelo pulso em combate, antídotos preparados na hora; o mesmo conhecimento, invertido, é veneno — e todo mundo sabe.
- **Posto na Aliança:** indispensável; ninguém insulta quem vai costurar o seu herdeiro depois do duelo.
- **Tensão:** guerra fria com o clã do veneno Dok pelo monopólio de ervas raras; médicos de campanha requisitados pelo Império em toda convocação, voltando (ou não) com histórias que a seita preferia não ouvir.
- **Para o jogador:** caminho do curandeiro que luta; acesso a elixires, dívidas de gratidão de gente poderosa.

### 4.5 Clã dos Mendigos [terceira força do Murim — decisão do autor; detalhe PROPOSTO]
- **Arquétipo:** mendigos, informação, rede de olhos em todo o continente. Não é só mais uma seita ortodoxa: é a **terceira força** do Murim, ao lado das seitas ortodoxas e do Clã Demoníaco, com o Império acima dos três. Espalhado por todo o continente, dentro do Império, das seitas e dos clãs; diz-se aliado de todos, mas está sempre atrás da própria vantagem. Entrar no Clã Demoníaco é o mais difícil para eles — e um infiltrado dos Mendigos lá dentro, fingindo ser integrante do clã demoníaco, é semente de história do mundo vivo.
- **Sede:** nenhuma e todas — barcaças, pontes, mercados e a margem do Rio de Sangue; o "salão principal" é onde o chefe estiver [PROPOSTO]. Chefe fichado em §9 (`npc.oh-bong-cheol`).
- **Técnica-assinatura [PROPOSTO]:** *Cajado dos Três Rios* — luta de cajado e de rua, mais truque que forma; a verdadeira técnica da seita é saber: quem chegou à cidade, quem pagou quem, quem está mentindo.
- **Posto no Murim:** terceira força; baixo na mesa formal, altíssimo na prática; o líder da Aliança e a corte imperial jantam com o chefe dos mendigos mais do que admitem.
- **Tensão:** o Império quer a rede de informantes registrada e taxada; a seita vende informação a todos, inclusive, em segredo, a quem o Império não aprovaria. Mendigo que enriquece é expulso — ou vira Sapa.
- **Para o jogador:** começo pobre e livre; informação como arma, favores como moeda.

### 4.6 Palácio da Neve Silenciosa [PROPOSTO]
- **Arquétipo:** gelo, frieza emocional, técnica de qi frio.
- **Sede:** vale alto e gelado no norte do Cinturão do Dao, neve oito meses por ano [PROPOSTO].
- **Técnica-assinatura [PROPOSTO]:** *Palma do Lago Congelado* — qi frio que entorpece meridianos, passos sem pegada na neve; o treinamento exige cortar laços afetivos, e a seita leva isso a sério a ponto de escândalo.
- **Posto na Aliança:** respeitado e temido; discípulos são guarda-costas caríssimos e péssimos convidados de banquete.
- **Tensão:** discípulos que se apaixonam e fogem (história que se repete a cada geração e vira canção); o Imperador quer uma unidade de qi frio para a fronteira norte e a seita quer ser deixada em paz no gelo.
- **Para o jogador:** poder alto, custo emocional alto; romance proibido como motor de história gerado pelo estado, não por roteiro.

### 4.7 Seita da Lança do Amanhecer [PROPOSTO]
- **Arquétipo:** lança de formação, disciplina quase militar, fronteira sul.
- **Sede:** quartel-templo nos arredores de Namgang (§8), margem do Rio de Sangue.
- **Técnica-assinatura [PROPOSTO]:** *Lança que Segura a Margem* — formações de lança contra cargas de feras, estocadas em conjunto; individualmente bons, em grupo aterrorizantes.
- **Posto na Aliança:** médio no prestígio, máximo na utilidade; são quem a Aliança chama quando a mata avança.
- **Tensão:** desprezo mútuo com o clã arqueiro Yoon (lança contra arco, formação contra emboscada); discípulos morrem mais que os de qualquer outra seita justa e a reposição vira debate amargo sobre "para que serve a Aliança".
- **Para o jogador:** guerra de fronteira desde cedo; camaradagem de unidade.

### 4.8 Escola do Arco e do Vento [PROPOSTO]
- **Arquétipo:** arco longo, montaria leve, batedores.
- **Sede:** planalto ventoso entre a planície central e a costa [PROPOSTO].
- **Técnica-assinatura [PROPOSTO]:** *Flecha que Ouve o Vento* — tiro com qi guiando a flecha em curva curta, leitura de terreno e clima; mestres acertam o que não veem, ouvindo.
- **Posto na Aliança:** médio; indispensáveis como batedores e mensageiros em guerra, ignorados em tempo de paz.
- **Tensão:** o Império quer arqueiros para a frota de exploração; a escola quer terras de pasto que a burocracia vendeu para plantio. Jovens mestres da escola são os mais recrutados (e os mais propensos a desertar para companhias mercenárias).
- **Para o jogador:** mobilidade, reconhecimento, missões de mensageiro que viram emboscada.

### 4.9 Seita da Música da Lua Partida [PROPOSTO]
- **Arquétipo:** som, ilusão, elegância — a seita que os outros fingem não temer.
- **Sede:** pavilhões sobre lago na planície central, a uma tarde da capital [PROPOSTO].
- **Técnica-assinatura [PROPOSTO]:** *Cordas que Cortam a Névoa* — qi projetado por instrumento de cordas, desorientação, cortes invisíveis a curta distância; também mestres de etiqueta, poesia e escuta de segredos em banquete.
- **Posto na Aliança:** alto na corte, suspeito no江湖; metade do Conselho acha que são espiões do Imperador, a outra metade deve favores a eles.
- **Tensão:** proximidade com a corte contra pureza marcial; discípulos enviados como "músicos" a banquetes de clãs voltam sabendo demais.
- **Para o jogador:** caminho social e de infiltração; reputação de elegância como escudo.

---

## 5. Clãs marciais [PROPOSTO] — 5 clãs

Clã é família, negócio e escola marcial ao mesmo tempo: técnica passa por sangue e casamento, não por exame de discípulo. Jovens mestres de clã são a moeda de prestígio do Murim — e o casamento político é o contrato que move fronteiras internas sem uma flecha.

### 5.1 Clã Lee da Espada Partida [PROPOSTO]
- **Especialidade:** espada de família, duelo e honra. Sede em terras próprias na planície central [PROPOSTO].
- **Jovem mestre em destaque:** fichado em §9 (`npc.lee-ji-ho`), nome no Registro de Jovens Mestres e alvo de propostas de casamento de três facções.
- **Casamento político:** o clã negocia o casamento do herdeiro como tratado: com seita de espada (prestígio), com clã comerciante (dinheiro) ou com nobreza menor (título). Cada opção enfurece as outras duas.
- **Tensão:** rivalidade eterna com a Seita da Espada Celeste Serena; uma espada ancestral partida em duas (o nome do clã) cuja outra metade sumiu há gerações — relíquia, vergonha e semente de busca permanente.

### 5.2 Clã Dok do Veneno Velado [PROPOSTO]
- **Especialidade:** venenos, antídotos e o silêncio sobre os dois. Sede discreta no Vale das Cem Ervas, vizinha e inimiga do Vale das Cem Ervas (seita) [PROPOSTO]. Matriarca fichada em §9 (`npc.dok-mi-ran`).
- **Jovens mestres:** treinados para nunca mostrar a técnica em público; o prestígio deles é sussurrado, o que na Aliança vale menos e no mercado negro vale mais.
- **Casamento político:** ninguém casa com o clã Dok por amor em público; casam por antídoto, por medo ou por contrato de não-envenenamento entre famílias.
- **Tensão:** oficialmente justo e membro da Aliança; oficiosamente, todo envenenamento sem autor no Murim é atribuído a eles — às vezes com razão. O Imperador mantém um provador oficial de comida e um canal privado com a matriarca.

### 5.3 Clã Cheol dos Ferreiros de Guerra [PROPOSTO]
- **Especialidade:** ferro, armas e armaduras; donos das melhores forjas do Sertão Cinzento, em volta da cidade de Cheolmae (§8).
- **Jovens mestres:** lutam com martelo e tenaz e herdam forja antes de herdar técnica; o prestígio deles mede-se pela lâmina que assinam.
- **Casamento político:** casamentos com clãs comerciantes (distribuição) e com seitas (clientela cativa); dote frequentemente pago em ferro de qualidade militar.
- **Tensão:** o Império quer ferro barato e prioritário para as fronteiras e para a futura frota; o clã quer preço de mercado e clientes do Sapa que pagam à vista. Greve de forja em véspera de guerra é a arma política mais temida do Murim depois do veneno.

### 5.4 Clã Geum dos Comerciantes Marciais [PROPOSTO]
- **Especialidade:** caravanas armadas, escoltas, câmbio, crédito e informação de preço. Sede na cidade comercial de Geumhwa (§8) e no porto de Haepo (§8).
- **Jovens mestres:** metade guerreiros, metade contadores; o Registro de Jovens Mestres os subestima até o dia em que um deles compra a dívida da seita rival.
- **Casamento político:** o clã casa para abrir rota: com família de porto, com clã ferreiro, com oficial imperial. Cada casamento é uma estrada nova.
- **Tensão:** a Aliança despreza "mercadores com espada" e depende deles para tudo; o Imperador taxa, o clã sonega com elegância, e os dois fingem que é um jogo entre cavalheiros.

### 5.5 Clã Yoon dos Arqueiros da Margem [PROPOSTO]
- **Especialidade:** arco de mata, rastreio e emboscada na fronteira sul. Sede em aldeias-fortaleza ao longo do Rio de Sangue [PROPOSTO]. Herdeira e comandante fichada em §9 (`npc.yoon-hae-rin`).
- **Jovens mestres:** criados na mata, desconfortáveis em banquete; o prestígio deles vem de feitos de fronteira que a capital só ouve meses depois.
- **Casamento político:** o clã resiste a casamentos arranjados pela capital — cada proposta imperial é lida como tentativa de domesticar a fronteira.
- **Tensão:** rivalidade com a Seita da Lança do Amanhecer; acusação recorrente de negociar com feras no mercado de trégua além do permitido. Verdade parcial: eles negociam, e é por isso que as aldeias deles sobrevivem.

**Regras gerais dos clãs na simulação [PROPOSTO]:** herança disputada gera facções internas; casamento gera aliança com prazo e cláusulas (e escândalo se quebrado); jovem mestre morto em duelo gera dívida de sangue que a Aliança arbitra ou que vira guerra de clãs; técnica de família vazada por genro/nora é o crime interno mais grave depois de traição em guerra.

---

## 6. Sapa — a facção não ortodoxa [PROPOSTO]

Sapa não é uma organização: é o nome que o江湖 justo dá a todo mundo que vive de técnica marcial fora da ortodoxia — sem seita reconhecida, sem clã respeitável, sem juramento que a Aliança aceite. Dentro do Sapa há ordem, hierarquia e até honra; só não é a honra que a Aliança reconhece.

### 6.1 Assassinos — o Véu Sem Nome [PROPOSTO]
- Rede de assassinos por contrato, sem sede conhecida; contratos chegam por intermediários em cidades como Yeomhwa (§8) e somem do mesmo jeito.
- Regras próprias: não matam crianças, não matam em templo, não aceitam contrato contra quem já pagou proteção — regras que valem até o preço ser alto demais, e todo cliente sabe disso.
- O Império nega qualquer relação e, em segredo, é o cliente que melhor paga e pior admite. A Aliança mantém recompensa permanente por membros identificados.

### 6.2 Mercenários — as Companhias Livres [PROPOSTO]
- Companhias de escolta, guarda de caravana e guerra por contrato; recrutam desertores de seita, jovens mestres sem herança e veteranos de fronteira.
- Em paz, escoltam mercadoria do clã Geum e protegem cassinos; em guerra, a convocação imperial as "voluntaria" por preço dobrado — e elas cobram o triplo de quem estiver perdendo.
- Reputação é o ativo: companhia que quebra contrato morre de fome; companhia que morre pelo contrato vira lenda e cobra mais caro na próxima geração.

### 6.3 Cassinos e casas de prazer — a Casa das Nove Moedas [PROPOSTO]
- Rede de cassinos, casas de chá e penhores de manual marcial, concentrada em Yeomhwa (§8) com filiais discretas em portos e cidades de fronteira. Chefe fichado em §9 (`npc.hwa-geum-sang`).
- O cassino é banco, tribunal e correio do Sapa: dívidas são registradas, contratos são testemunhados, notícias são vendidas com o vinho.
- Dívida de jogo de jovem mestre é instrumento político: quem compra a dívida compra o jovem mestre, a família dele e, às vezes, o voto da seita dele no Conselho.

### 6.4 Mercado negro de manuais e elixires [PROPOSTO]
- **Manuais:** cópias roubadas, técnicas de seita extinta, páginas faltando, falsificações perfeitas com um meridiano errado que aleija quem treina. O mercado negro é onde um discípulo expulso compra uma segunda chance e onde um espião planta uma técnica armadilha.
- **Elixires:** versões adulteradas dos elixires de seita, pílulas de avanço rápido que cobram o preço depois (meridiano queimado, dependência, envelhecimento precoce). Em ano de guerra, o preço do elixir verdadeiro triplica e o falso inunda as cidades de fronteira.
- **Outras mercadorias:** ferro do Abismo, peles e presas das Terras Feras, sal contrabandeado, mapas de trilha, nomes de informantes, perdões imperiais falsificados.
- **Fiscalização:** a burocracia faz batidas periódicas para mostrar serviço; a Guarda Imperial faz batidas de verdade quando o mercado vende algo que ameaça o Estado (manual de técnica proibida, veneno de clã Dok sem autor, mapa da frota de exploração).

### 6.5 O lugar do Sapa no equilíbrio [PROPOSTO]

O Imperador tolera o Sapa porque ele absorve quem o sistema justo expulsa — e porque um Sapa organizado e taxado em segredo é melhor que mil renegados soltos. A Aliança o condena em público e o usa em segredo (informação, trabalho sujo, mercenários). O Culto recruta nele. Para o jogador, o Sapa é o caminho de quem foi expulso, fugiu ou nasceu fora: liberdade, dinheiro rápido e nenhuma rede de proteção quando a dívida vence.

---

## 7. O Culto Demoníaco (humano) [PROPOSTO no detalhe; existência, liderança e tributo são cânone]

O Culto Demoníaco é a facção mais temida e mais mal compreendida do Murim. É **humano**: seus membros são humanos, suas técnicas são técnicas humanas levadas ao extremo, e o "demoníaco" do nome é doutrina, estética e fama — não natureza. O Culto fica **mais perto do Abismo Carmesim, junto às muralhas da fronteira norte**: são chamados de demônios, mas na real são quem vive mais perto das muralhas e **quem mais defende o reino** contra os demônios de verdade. As seitas justas do interior vivem seguras atrás da muralha que o Culto segura — e mesmo assim o acusam de servir ao Abismo. **Todos acusam o Clã Demoníaco de tentar derrubar a autoridade do Império**: é dessa acusação que nascem a rixa e o preconceito contra ele. Como o Culto não se vê como vassalo e cumpre o tratado como aliado entre iguais, cada gesto de independência vira, na boca dos ortodoxos e da corte, prova de ambição de tomar o poder. Verdade ou não, a acusação é útil demais para todo mundo — ortodoxo usa para apertar o Culto, Império usa como coleira, Mendigos vendem o rumor dos dois lados. E há o fato que alimenta tudo: **o Clã Demoníaco é o único que tem o Demônio Celestial, que é como se fosse um imperador** — título, corte, hierarquia e sucessão próprios, um segundo trono dentro do reino humano. Nenhuma seita ortodoxa tem um "imperador" seu; o Clã dos Mendigos tem chefe, não trono. É isso que mais aumenta as intrigas: protocolo de audiência, quem se curva para quem, casamento e sucessão vigiados pela corte, e a pergunta proibida de quem o Murim seguiria se o Imperador caísse. E **o Imperador atura porque sabe do verdadeiro poder do Clã Demoníaco**: ele conhece a força real que segura as muralhas, o tamanho do exército que o Culto pode levantar e o preço de uma guerra civil com o Abismo do outro lado da Ponte de Ossos. Tolerar o segundo trono é mais barato que tentar derrubá-lo — e o picareta sempre escolhe o caminho que mantém ele no poder. Mas tolerância pública não é passividade: o Imperador pode sempre **contratar assassinos loucos o suficiente para tentar enfraquecer o Clã Demoníaco** — gente descartável, sem ligação provavel com a corte —, **fazer vista grossa para massacres** quando o massacre enfraquece quem ele quer enfraquecer, e alimentar atrito entre ortodoxos, Culto e Mendigos com rumor, favor e omissão. O objetivo de fundo é um só: **que todos os lados se enfraqueçam e a família imperial cresça** — Guarda Imperial mais forte, especialistas próprios, casamentos que absorvem clãs, manuais e elixires acumulados na corte. Ele não precisa vencer as três forças numa guerra; basta deixar que elas se gastem umas contra as outras enquanto a casa imperial vira, geração após geração, a força que sobra de pé. Os demônios reais do Abismo Carmesim, o Culto **odeia** com sinceridade teológica; e é exatamente por isso que a acusação o enfurece a ponto de violência pública.

### 7.1 Doutrina [PROPOSTO]

- **Coração da doutrina:** o mundo é uma hierarquia de força; a piedade dos justos é hipocrisia de quem já está no topo; o Culto oferece ao fraco, ao órfão e ao expulso um caminho rápido de poder em troca de lealdade absoluta. "Demônio" é o nome que os justos deram a quem recusou ajoelhar — o Culto adotou o insulto como título.
- **Técnicas:** qi de natureza violenta e corrosiva, métodos de avanço rápido com custo corporal, artes de medo e presença. Não é magia demoníaca; é cultivo humano otimizado sem freio moral — e por isso produz mestres jovens e cadáveres jovens na mesma proporção.
- **Recrutamento:** órfãos de guerra, discípulos expulsos, aldeões de fronteira abandonados pela Aliança, Sapa ambicioso. O Culto é, para muita gente, a única porta aberta — e ele sabe cultivar gratidão como técnica.
- **Relação com demônios reais:** ódio doutrinário e competição prática. O Culto quer ser a maior potência "demoníaca" do mundo e vê o Abismo como usurpador do nome e ameaça à humanidade que ele pretende liderar. Prisioneiros demoníacos são tratados com crueldade demonstrativa; batedores do Culto são os melhores da fronteira norte porque conhecem o inimigo e o odeiam sem distração.

### 7.2 Hierarquia completa [PROPOSTO]

| Posto [PROPOSTO] | Quem | Função |
|---|---|---|
| Demônio Celestial | `npc.yu-cheon-hyeok` (§9) | Líder supremo; palavra final em doutrina, guerra e sucessão. Cultivo de Mestre Supremo beirando Lenda Viva. |
| Vice-líder (a Sombra do Trono) | `npc.ma-yeon-hwa` (§9) | Administra o Culto no dia a dia, comanda a rede de espiões internos e externos, é a sucessora presumida e a pessoa mais temida dentro do próprio Culto. |
| Conselho de Anciãos Demoníacos | 7 anciãos [PROPOSTO], mestres velhos de linhagens internas | Guardam técnicas proibidas, julgam traição, podem vetar o Demônio Celestial apenas em conjunto e apenas uma vez por geração — regra que nunca foi testada. |
| Quatro Lordes Demoníacos | Comandantes regionais [PROPOSTO]: Lorde da Fronteira Norte, Lorde do Sertão, Lorde das Sombras (espionagem), Lorde do Sangue (execuções e disciplina) | Governam território, guarnições e recrutamento; cada um mantém guarda pessoal e ambição própria. |
| Protetores e Enviados | Mestres de confiança itinerantes [PROPOSTO] | Inspeção, missões externas, negociação com Sapa e, em segredo, com agentes imperiais. |
| Mestres de Salão | Chefes de salões de treinamento e guarnições [PROPOSTO] | Formam discípulos, comandam unidades em guerra. |
| Discípulos internos | Núcleo juramentado [PROPOSTO] | Acesso a técnicas centrais; juramento de sangue; desertar é sentença de morte executada pelo Lorde do Sangue. |
| Discípulos externos | Recrutas e aliados territoriais [PROPOSTO] | A maioria numérica; podem sair (com custo), servem de infantaria, trabalhadores e olhos nas aldeias. |

### 7.3 Sede e território [PROPOSTO]

- **Sede:** a Montanha do Trono Negro, no Sertão Cinzento ocidental, fortaleza-templo escavada na rocha, com salões de treinamento, prisão própria e um cemitério de mestres que é também biblioteca de técnicas (as lápides são os manuais, e só quem sabe ler a ordem dos nomes lê a técnica inteira).
- **Território reconhecido:** o acordo com o Imperador reconhece o domínio do Culto sobre um conjunto de vales e aldeias do Sertão — gente que paga imposto ao Culto, manda filhos para o recrutamento e é protegida por ele com eficiência brutal. Viajantes justos atravessam esse território com salvo-conduto e pressa.
- **Presença fora do território:** células discretas em cidades grandes (geralmente atrás de negócio de Sapa), informantes, e o boato permanente — metade verdade, metade paranoia útil ao Culto.

### 7.4 O tratado de aliança com o Imperador [decisão do autor; detalhe PROPOSTO]

O Demônio Celestial **não se vê como vassalo do Império — nem ele, nem os do Culto**. O que existe é um **tratado de aliança** feito há muito tempo entre o antigo Demônio Celestial e o Imperador: aliança entre iguais, em que o Culto segura as muralhas da fronteira norte e defende o reino contra o Abismo. O Império lê o mesmo tratado como tributo e vassalagem: guarnições permanentes na fronteira norte, batedores para a Ponte de Ossos, prisioneiros demoníacos entregues vivos e cota dobrada em convocação de guerra. Em troca, na leitura imperial: existência tolerada, território reconhecido e a garantia de que a Aliança não lançará cruzada contra o Culto com bênção imperial. Na leitura do Culto, nada disso é favor — é o tratado.

- O tratado é o escândalo fundador do Império: os justos chamam de pacto com o demônio; o Imperador chama de "contrato de fronteira com contribuinte difícil"; o Culto chama de aliança entre iguais e cumpre cada cláusula com precisão vingativa, para que ninguém possa dizer que o Culto quebrou a palavra primeiro. As duas leituras do mesmo papel são a tensão permanente: o dia em que um dos lados exigir que o outro aceite a sua leitura, o tratado quebra.
- **Cláusulas que geram história [PROPOSTO]:** o Culto não recruta em cidade justa sem registro; a Aliança não prega cruzada; discípulo do Culto acusado de crime em cidade imperial é julgado por tribunal misto (que nunca satisfaz ninguém); o Demônio Celestial comparece à corte uma vez por ciclo para renovar o juramento em público — cerimônia que lota a capital e que todos fingem ser rotina.

### 7.5 Tensões permanentes [PROPOSTO]

- Com a Aliança: ódio histórico contido pelo acordo; duelos de jovens mestres na fronteira dos territórios; cada envenenamento ou massacre sem autor vira acusação cruzada.
- Com o Abismo Carmesim: guerra de fronteira e guerra de nome. Yeo Hwa-ran despreza o Culto como "humanos fantasiados"; o Demônio Celestial considera o Rei dos Demônios a única rival digna do título que ele carrega.
- Internas: sucessão (vice-líder forte demais para ser confortável), lordes regionais com base própria, discípulos externos que querem os direitos dos internos, e a pergunta que ninguém faz em voz alta — quando o Imperador morrer, o acordo morre junto?

---

## 8. Cidades e lugares [PROPOSTO] — exatamente 10 cidades

IDs permanentes no formato `city.<slug>`, minúsculas, sem acento. A lista cobre os tipos pedidos: capital imperial, cidade de fronteira norte, cidade de fronteira sul, cidade-seita e porto — mais cidade comercial, mineira, médica, do Sapa e celeiro do interior.

### 8.1 Haneulgyeong, a Capital [PROPOSTO]
- **ID:** `city.haneulgyeong`
- **Tipo:** capital imperial.
- **Governo:** corte do Imperador Seo Mun-gyeol; ministérios, censores e a Guarda Imperial.
- **Economia:** tributo de todo o continente, manufatura de luxo, mercado de manuais licenciados, banquetes como indústria.
- **Defesas:** muralhas duplas, Guarda Imperial, registro de entrada de lutadores acima de Segunda Classe.
- **Facções presentes:** burocracia imperial, Aliança (representação), Seita da Música da Lua Partida (pavilhões próximos), mendigos-informantes, espiões de todo mundo.
- **Problema atual [PROPOSTO]:** sucessão imperial sussurrada; cada facção posiciona herdeiros, casamentos e dívidas para o dia em que o picareta cair.
- **Função narrativa:** o teto do mundo — onde convocações são assinadas, onde um discípulo descobre que técnica não é a única forma de poder.

### 8.2 Bukmun, a Porta do Norte [PROPOSTO]
- **ID:** `city.bukmun`
- **Tipo:** cidade-fortaleza de fronteira norte, cabeceira humana da Ponte de Ossos.
- **Governo:** comandante militar imperial com conselho de guarnições; em guerra, lei marcial.
- **Economia:** suprimento de guerra, troca de prisioneiros, contrabando com o Abismo que todo mundo nega e todo mundo usa.
- **Defesas:** muralha voltada à Ponte, torres de sinal, guarnições rotativas de seitas e do Culto Demoníaco.
- **Facções presentes:** Guarda Imperial, Culto (guarnição de tributo), Templo do Punho de Bronze, mercenários, refugiados.
- **Problema atual [PROPOSTO]:** névoa do Estreito do Véu mais densa que o normal e batedores demoníacos testando a Ponte à noite; o preço do grão já subiu.
- **Função narrativa:** a guerra como rotina; onde o jogador convocado descobre o que a fronteira custa.

### 8.3 Namgang, o Porto do Rio de Sangue [PROPOSTO]
- **ID:** `city.namgang`
- **Tipo:** cidade de fronteira sul, porto fluvial.
- **Governo:** prefeito imperial fraco, poder real dividido entre Seita da Lança do Amanhecer, clã Yoon e companhias mercenárias.
- **Economia:** comércio fluvial, mercado de trégua com as Terras Feras, peles, ervas da mata, escoltas.
- **Defesas:** paliçada e torres, patrulhas de lança e arco; a mata é a verdadeira muralha — e o verdadeiro perigo.
- **Facções presentes:** Seita da Lança do Amanhecer, clã Yoon, mendigos do rio, Sapa fluvial, aldeões de lealdade negociável.
- **Problema atual [PROPOSTO]:** mercado de trégua quebrado no último ciclo por um jovem mestre bêbado; as feras cobram reparação e as aldeias cobram proteção.
- **Função narrativa:** fronteira porosa, onde humano e fera negociam, comerciam e se matam conforme a lua.

### 8.4 Seonggeom, a Cidade da Espada [PROPOSTO]
- **ID:** `city.seonggeom`
- **Tipo:** cidade-seita.
- **Governo:** administração da Seita da Espada Celeste Serena com prefeito nominal aprovado pela seita.
- **Economia:** discípulos, peregrinos marciais, ferreiros de lâmina fina, hospedarias para candidatos a exame de entrada.
- **Defesas:** a montanha, a seita e a reputação; atacar Seonggeom é declarar guerra ao江湖 justo inteiro.
- **Facções presentes:** Seita da Espada Celeste Serena, Aliança (sede frequente), clã Lee (presença provocadora), mendigos-informantes.
- **Problema atual [PROPOSTO]:** exame de discípulos deste ciclo com candidatos demais e vagas de menos; famílias poderosas pressionando por exceção.
- **Função narrativa:** o começo clássico de manhwa — exame de entrada, rival de linhagem, mestre severo, primeira técnica.

### 8.5 Haepo, o Porto das Três Marés [PROPOSTO]
- **ID:** `city.haepo`
- **Tipo:** porto marítimo.
- **Governo:** almirantado imperial e conselho de clãs comerciantes, em disputa permanente por taxas.
- **Economia:** comércio marítimo, salinas, estaleiros, notícias e mercadorias dos outros continentes.
- **Defesas:** marinha imperial, corrente de porto, milícia de clã Geum.
- **Facções presentes:** clã Geum, Escola do Arco e do Vento (batedores navais), Sapa portuário, estrangeiros vigiados.
- **Problema atual [PROPOSTO]:** verba imperial para docas de guerra disfarçada de doca comercial; todo mundo no porto sabe o que isso significa e ninguém diz em voz alta.
- **Função narrativa:** janela para o mundo grande; onde a exploração futura ganha forma de madeira, vela e ferro.

### 8.6 Geumhwa, a Cidade do Ouro [PROPOSTO]
- **ID:** `city.geumhwa`
- **Tipo:** cidade comercial do interior.
- **Governo:** conselho de clãs comerciantes com juiz imperial de enfeite bem pago.
- **Economia:** caravanas, câmbio, crédito, leilões de manual e elixir (legais, com imposto e carimbo).
- **Defesas:** muralha modesta, escoltas privadas excelentes, dívida como arma defensiva.
- **Facções presentes:** clã Geum, Companhias Livres, Casa das Nove Moedas (filial discreta), mendigos-informantes.
- **Problema atual [PROPOSTO]:** uma casa de crédito emprestou a três seitas ao mesmo tempo contando com o tributo atrasar; se o Imperador cobrar em dia, a casa quebra e leva meio江湖 junto.
- **Função narrativa:** onde reputação vira preço e preço vira poder; leilões, dívidas e escoltas.

### 8.7 Cheolmae, a Cidade das Forjas [PROPOSTO]
- **ID:** `city.cheolmae`
- **Tipo:** cidade mineira e ferreira.
- **Governo:** clã Cheol na prática, coletor imperial na teoria.
- **Economia:** ferro, armas, armaduras, carvão; encomendas de fronteira e do mercado negro na mesma forja, em turnos diferentes.
- **Defesas:** milícia de ferreiros, desfiladeiro de acesso, estoque de armas que é a própria defesa.
- **Facções presentes:** clã Cheol, Sapa comprador, agentes imperiais de compra, Culto (cliente que paga em serviço de fronteira).
- **Problema atual [PROPOSTO]:** veio de minério novo e rico disputado entre clã, Império e uma aldeia que estava lá antes de todos.
- **Função narrativa:** a base material da guerra; quem controla Cheolmae controla o preço de lutar.

### 8.8 Yakcho, a Cidade das Ervas [PROPOSTO]
- **ID:** `city.yakcho`
- **Tipo:** cidade médica.
- **Governo:** administração compartilhada e tensa entre a seita Vale das Cem Ervas e o clã Dok, com árbitro da Aliança residente.
- **Economia:** ervas, elixires, tratamento de feridos de fronteira, antídotos caríssimos.
- **Defesas:** poucas muralhas, muitos favores: ninguém ataca a cidade que costura os herdeiros de todo mundo.
- **Facções presentes:** Vale das Cem Ervas, clã Dok, peregrinos doentes, compradores de elixir de todas as facções.
- **Problema atual [PROPOSTO]:** erva rara de avanço de cultivo floresceu fora de época e em quantidade pequena; seita, clã, Império e mercado negro querem a colheita inteira.
- **Função narrativa:** cura, veneno e a linha fina entre os dois; onde um ferido chega e um devedor sai.

### 8.9 Yeomhwa, a Cidade das Nove Moedas [PROPOSTO]
- **ID:** `city.yeomhwa`
- **Tipo:** cidade do Sapa, no Sertão Cinzento.
- **Governo:** Casa das Nove Moedas e conselho de companhias; o prefeito imperial existe, mora em outra cidade e recebe o salário.
- **Economia:** cassinos, mercado negro de manuais e elixires, penhores, contratos de assassinato e de escolta.
- **Defesas:** nenhuma muralha; a defesa é ser útil demais para ser destruída e perigosa demais para ser ocupada.
- **Facções presentes:** Sapa em todas as formas, Culto (célula aberta o bastante), mendigos-informantes, agentes imperiais disfarçados de jogadores.
- **Problema atual [PROPOSTO]:** um manual de técnica proibida apareceu no mercado com preço de guerra; Aliança, Culto e Império mandaram compradores — e assassinos — na mesma semana.
- **Função narrativa:** o submundo com endereço; liberdade, dívida e segunda chance à venda.

### 8.10 Deulnyeok, o Celeiro do Império [PROPOSTO]
- **ID:** `city.deulnyeok`
- **Tipo:** cidade agrícola do interior, cruzamento de estradas.
- **Governo:** coletor imperial e conselho de aldeias; a seita mais próxima fica a dois dias.
- **Economia:** grão, gado, recrutamento de soldados e de discípulos pobres com talento.
- **Defesas:** milícia aldeã, celeiros fortificados, estrada imperial patrulhada.
- **Facções presentes:** burocracia imperial, mendigos-informantes, recrutadores de seita e de companhia mercenária, Culto recrutando órfãos em ano de fome.
- **Problema atual [PROPOSTO]:** colheita boa demais e celeiro de menos; o Império quer requisitar o excedente para estoque estratégico e as aldeias querem vender caro para a fronteira.
- **Função narrativa:** o Murim comum, de onde o protagonista pobre vem e para onde a guerra cobra em grão e filhos.

---

## 9. Especialistas e NPCs principais [PROPOSTO] — exatamente 12

IDs permanentes no formato `npc.<slug>`. Reino de cultivo aproximado na escala proposta (§Princípios). "Pressão" é o que a simulação empurra sobre o NPC mesmo sem o jogador; "agenda" é o que ele faz com isso.

### 9.1 Imperador Seo Mun-gyeol
- **ID:** `npc.seo-mun-gyeol`
- **Papel/facção:** Imperador de Cheongun, governante supremo do Murim (cânone).
- **Cultivo [PROPOSTO]:** Mestre Supremo (não confirmado em combate há décadas — a dúvida é intencional).
- **Agenda [PROPOSTO]:** consolidar o Império, encher celeiros e cofres, preparar a exploração dos outros continentes sem anunciar data, amarrar a sucessão sem revelar o escolhido.
- **Pressão [PROPOSTO]:** idade, duas fronteiras caras, seitas que testam limites, rivais supremos nos outros continentes fazendo o mesmo cálculo.
- **Relação com Imperador/guerra:** é o Imperador; a guerra é, para ele, instrumento e custo — convoca quando compensa, negocia trégua quando compensa mais, e nunca confunde honra com estratégia.

### 9.2 Han Seok-jun, Líder da Aliança Murim [PROPOSTO]
- **ID:** `npc.han-seok-jun`
- **Papel/facção:** líder da Aliança Murim; origem na Seita da Espada Celeste Serena.
- **Cultivo [PROPOSTO]:** Mestre Supremo.
- **Agenda [PROPOSTO]:** manter as seitas unidas o bastante para negociar com o Imperador e separadas o bastante para não assustá-lo; preparar um sucessor que o江湖 aceite.
- **Pressão [PROPOSTO]:** acusado de ser domesticado pela corte; jovens mestres impacientes; Culto testando o acordo a cada ciclo.
- **Relação com Imperador/guerra:** interlocutor e escudo do江湖 justo; em guerra, distribui cotas e cobra presença — e sabe que cada cota cumprida fortalece o Imperador que ele tenta conter.

### 9.3 Yu Cheon-hyeok, o Demônio Celestial

Nome aprovado pelo autor em 2026-12-16, podendo mudar depois — o Demônio Celestial tem nome dele, não é só título.
- **ID:** `npc.yu-cheon-hyeok`
- **Papel/facção:** líder supremo do Culto Demoníaco humano.
- **Cultivo [PROPOSTO]:** Mestre Supremo, no limiar de Lenda Viva.
- **Agenda [PROPOSTO]:** transformar tolerância em legitimidade e legitimidade em primazia; preparar o Culto para o dia em que o acordo com o Império cair; provar, contra o Abismo, quem merece o nome de demônio.
- **Pressão [PROPOSTO]:** sucessão interna, lordes com base própria, Aliança esperando um pretexto, corpo pagando o preço das técnicas de avanço rápido.
- **Relação com Imperador/guerra:** não se vê como vassalo; cumpre o tratado de aliança do antigo Demônio Celestial com precisão vingativa, como aliado entre iguais; na guerra do norte, é o aliado mais eficaz e menos confiável do Império.

### 9.4 Ma Yeon-hwa, Vice-líder do Culto [PROPOSTO]
- **ID:** `npc.ma-yeon-hwa`
- **Papel/facção:** vice-líder (Sombra do Trono) do Culto Demoníaco; comanda espionagem interna e externa.
- **Cultivo [PROPOSTO]:** Transcendente.
- **Agenda [PROPOSTO]:** saber tudo antes de todos; garantir a própria sucessão sem parecer ambiciosa; manter lordes regionais leais ou substituíveis.
- **Pressão [PROPOSTO]:** ser forte demais para ser confortável e necessária demais para ser removida; rede de espiões que o Império tenta comprar.
- **Relação com Imperador/guerra:** canal secreto com agentes imperiais quando convém aos dois lados; em guerra, é quem decide quais informações chegam à fronteira — e quais não.

### 9.5 Jin Mu-yeong, Comandante da Guarda Imperial [PROPOSTO]
- **ID:** `npc.jin-mu-yeong`
- **Papel/facção:** comandante da Guarda Imperial; origem em clã menor, formado dentro da própria Guarda.
- **Cultivo [PROPOSTO]:** Transcendente.
- **Agenda [PROPOSTO]:** transformar discípulos cedidos pelas facções em corpo leal ao Imperador acima da origem; preparar a Guarda para ser o núcleo de uma futura força de exploração.
- **Pressão [PROPOSTO]:** seitas que querem os filhos de volta; corte que quer a Guarda como enfeite; o fato de conhecer cada facção por dentro, pelos discípulos que ela cedeu.
- **Relação com Imperador/guerra:** lealdade pessoal e institucional ao Imperador; em convocação, é o rosto que entrega a ordem e cobra o cumprimento.

### 9.6 Kang Do-hyun, Comandante de Bukmun [PROPOSTO]
- **ID:** `npc.kang-do-hyun`
- **Papel/facção:** comandante militar da fronteira norte e da cidade de Bukmun (`city.bukmun`).
- **Cultivo [PROPOSTO]:** Pico.
- **Agenda [PROPOSTO]:** manter a Ponte de Ossos, manter as guarnições de seitas e Culto sem se matarem entre si, e conseguir grão antes do inverno.
- **Pressão [PROPOSTO]:** névoa e batedores do Abismo, tributo atrasado virando guarnição vazia, refugiados, contrabando que alimenta a cidade e corrompe a guarnição.
- **Relação com Imperador/guerra:** soldado do Imperador e refém da política da capital; pede reforço em relatórios que a corte lê como exagero — até o ano em que não é.

### 9.7 Yoon Hae-rin, Herdeira do Clã Yoon [PROPOSTO]
- **ID:** `npc.yoon-hae-rin`
- **Papel/facção:** herdeira e comandante de campo do clã Yoon dos Arqueiros da Margem, fronteira sul.
- **Cultivo [PROPOSTO]:** Primeira Classe, subindo rápido.
- **Agenda [PROPOSTO]:** manter as aldeias da margem vivas negociando e lutando conforme o dia; provar que o clã não precisa de casamento arranjado pela capital para ser respeitado.
- **Pressão [PROPOSTO]:** mercado de trégua quebrado, propostas de casamento político, acusação de negociar demais com as feras.
- **Relação com Imperador/guerra:** lealdade condicional e prática — defende a fronteira porque é a casa dela, não porque a capital mandou; em convocação para longe da margem, o clã negocia duro.

### 9.8 Ryu Cheong-un, Patriarca da Espada Celeste Serena [PROPOSTO]
- **ID:** `npc.ryu-cheong-un`
- **Papel/facção:** patriarca da Seita da Espada Celeste Serena, em Seonggeom (`city.seonggeom`).
- **Cultivo [PROPOSTO]:** Transcendente.
- **Agenda [PROPOSTO]:** manter a seita no topo simbólico do江湖, formar um sucessor sem rachar as linhagens internas, recuperar prestígio perdido para a corte.
- **Pressão [PROPOSTO]:** exame de discípulos superlotado, rivalidade com o clã Lee, discípulos da Guarda Imperial voltando "imperiais demais".
- **Relação com Imperador/guerra:** respeito formal e desconfiança profunda; cumpre cota de fronteira com os melhores, para que ninguém possa dizer que a primeira seita se esconde.

### 9.9 Oh Bong-cheol, Chefe dos Mendigos do Rio [PROPOSTO]
- **ID:** `npc.oh-bong-cheol`
- **Papel/facção:** chefe da Seita dos Mendigos do Rio; rede de informação do continente.
- **Cultivo [PROPOSTO]:** Pico (subestimado por todos, o que é parte da técnica).
- **Agenda [PROPOSTO]:** manter a rede livre de registro imperial, vender informação a todos sem pertencer a ninguém, proteger os mendigos comuns que são os olhos da rede.
- **Pressão [PROPOSTO]:** Império querendo taxar e registrar; Sapa querendo comprar a rede; Culto e Aliança querendo exclusividade.
- **Relação com Imperador/guerra:** janta com o líder da Aliança e vende boato verificado à corte pelo preço justo; em guerra, a rede dele sabe da batalha antes do correio imperial — e cobra por isso.

### 9.10 Dok Mi-ran, Matriarca do Clã Dok [PROPOSTO]
- **ID:** `npc.dok-mi-ran`
- **Papel/facção:** matriarca do clã Dok do Veneno Velado, em Yakcho (`city.yakcho`).
- **Cultivo [PROPOSTO]:** Transcendente.
- **Agenda [PROPOSTO]:** manter o monopólio prático de venenos e antídotos raros, proteger o clã da culpa automática por todo envenenamento, decidir qual herdeiro sobrevive à própria educação.
- **Pressão [PROPOSTO]:** guerra fria com a seita médica, clientes do Sapa, canal privado com o Imperador que pode virar coleira.
- **Relação com Imperador/guerra:** fornecedora secreta e provadora oficial extraoficial da corte; em guerra, veneno de clã Dok em flecha de fronteira é negado por todos e usado por todos.

### 9.11 Hwa Geum-sang, Dono da Casa das Nove Moedas [PROPOSTO]
- **ID:** `npc.hwa-geum-sang`
- **Papel/facção:** chefe da Casa das Nove Moedas, poder de fato em Yeomhwa (`city.yeomhwa`) e voz maior do Sapa organizado.
- **Cultivo [PROPOSTO]:** Primeira Classe — o poder dele é dívida, não punho.
- **Agenda [PROPOSTO]:** manter Yeomhwa útil demais para ser destruída; comprar dívidas de jovens mestres e de seitas; saber o preço de tudo, inclusive de lealdade.
- **Pressão [PROPOSTO]:** batidas imperiais de verdade quando o mercado negro passa do limite; assassinos e mercenários que ele arbitra mas não controla; Culto e Aliança disputando a cidade.
- **Relação com Imperador/guerra:** paga "taxa" sem recibo e recebe tolerância sem documento; em guerra, financia mercenário dos dois lados da fronteira interna e cobra dos dois.

### 9.12 Lee Ji-ho, Jovem Mestre do Clã Lee [PROPOSTO]
- **ID:** `npc.lee-ji-ho`
- **Papel/facção:** herdeiro e jovem mestre do clã Lee da Espada Partida; nome alto no Registro de Jovens Mestres.
- **Cultivo [PROPOSTO]:** Primeira Classe, com reputação de Pico em duelo regulado.
- **Agenda [PROPOSTO]:** provar que a espada do clã supera a da seita rival, escapar de virar apenas peça de casamento político, encontrar a metade perdida da espada ancestral.
- **Pressão [PROPOSTO]:** três propostas de casamento com consequências de tratado, rivalidade herdada, expectativa de um clã inteiro sobre um duelo de cada vez.
- **Relação com Imperador/guerra:** a corte quer casá-lo com nobreza menor e chamá-lo para a Guarda Imperial; em convocação, é o tipo de jovem mestre que volta herói ou não volta — e o clã sabe disso.

---

## 10. Economia e tributo [PROPOSTO]

### 10.1 O que circula e quem controla

| Bem [PROPOSTO] | Quem produz/controla | Quem precisa | O que acontece quando falta |
|---|---|---|---|
| Grão | Planície central, Deulnyeok (`city.deulnyeok`) | Fronteiras, capital, exércitos | Preço sobe na fronteira primeiro; guarnição com fome deserta ou saqueia aldeia aliada |
| Sal | Salinas da costa, monopólio imperial | Todo mundo | Contrabando financia o Sapa; aldeia sem sal adoece e culpa o coletor |
| Ferro e armas | Clã Cheol, Cheolmae (`city.cheolmae`) | Fronteiras, seitas, mercenários, futura frota | Encomenda imperial prioritária esvazia o mercado; lâmina comum vira item de luxo |
| Elixires | Vale das Cem Ervas, clã Dok (antídotos), mercado negro (falsos) | Quem quer avançar de classe ou sobreviver a ferimento | Avanço de cultivo trava; elixir falso aleija uma geração de discípulos impacientes |
| Manuais | Seitas e clãs (originais), mercado negro (cópias) | Discípulos, expulsos, espiões | Técnica vazada muda equilíbrio entre facções por uma geração |
| Ervas raras | Vale das Cem Ervas, Floresta de Fronteira | Médicos, envenenadores, alquimistas de elixir | Colheita disputada vira conflito aberto entre seita, clã e Império |
| Informação | Mendigos do Rio, Casa das Nove Moedas, espiões | Todos | Quem sabe primeiro compra barato, foge a tempo ou mata o mensageiro |
| Dívida | Clã Geum, Casa das Nove Moedas | Seitas em ano ruim, jovens mestres em ano bom | Dívida vencida compra voto no Conselho, casamento ou silêncio |

### 10.2 O que as seitas pagam, na prática [PROPOSTO]

Tributo de seita não é uma sacola de moedas: é **serviço** (guarnição de fronteira por rodízio, médicos e elixires em campanha), **gente** (discípulos cedidos à Guarda Imperial por anos), **produto** (elixir, lâmina, escolta) e **imposto sobre terra** (a parte que a burocracia consegue medir e a que mais gera atrito, porque medir terra de seita exige entrar na montanha com régua e escolta). Seita rica paga em dinheiro e mantém os discípulos em casa — o que compra conforto e custa reputação. Seita pobre paga em gente — o que custa sangue e compra prestígio de fronteira. A simulação trata tributo como escolha com consequência, não como taxa fixa.

### 10.3 Como a guerra de fronteira afeta preços [PROPOSTO]

- **Primeiro sinal:** grão e ferro sobem na cidade de fronteira afetada; escolta dobra de preço na rota correspondente; elixir de ferimento some das prateleiras de Yakcho.
- **Segundo sinal:** clã Geum compra estoque no interior, mendigos vendem a notícia da guerra antes do decreto, jovens mestres recebem propostas de companhia mercenária com bônus de assinatura.
- **Terceiro sinal:** convocação formal; tributo extraordinário; casamento político adiado ou apressado conforme a família queira herdeiro em casa ou longe da frente.
- **Pós-guerra:** viúvas e órfãos (recrutamento do Culto e dos monges sobe), armas capturadas inundam o mercado negro, preço do ferro cai, preço de antídoto e de prótese de ferreiro sobe. Território tomado vira terra nova para distribuir — e nova disputa entre quem sangrou por ela e quem tem papel assinado pelo Imperador.

### 10.4 Dinheiro, crédito e reputação [PROPOSTO]

Moeda imperial circula nas cidades; no江湖, **reputação é moeda paralela**: carta de recomendação da Aliança, nome no Registro de Jovens Mestres e dívida de gratidão de mestre valem hospedagem, técnica e escolta onde moeda não vale nada. A simulação mantém os dois saldos separados — jogador rico e desonrado compra equipamento e não compra mestre; jogador pobre e honrado recebe técnica e não recebe jantar.

---

## 11. Conflitos internos e sementes de aventura [PROPOSTO]

Nada abaixo é roteiro: são **estados do mundo** que geram acontecimentos quando o jogador está no lugar, na facção ou na estrada certa. Se o jogador nunca cruzar com uma semente, ela continua evoluindo sem ele e pode se resolver (ou explodir) fora da vista dele, chegando depois como notícia, refugiado ou preço.

### 11.1 Conflitos estruturais (sempre ativos)

1. **Sucessão imperial não declarada.** Filhos, sobrinhos, facções da corte e cada grande poder do江湖 posicionando-se. Gera: propostas de casamento, compra de dívida, assassinato negável, jovem mestre cortejado por três lados.
2. **Aliança × Culto sob o acordo.** Ódio contido por contrato. Gera: duelo de fronteira interna, acusação cruzada por crime sem autor, tribunal misto, cruzada pregada por monge jovem contra ordem dos anciãos.
3. **Burocracia ×江湖.** Registro de discípulos, cópia de manual, imposto sobre terra de seita. Gera: auditor com escolta, manual falso entregue ao arquivo imperial, discípulo escondido do censo.
4. **Seita × clã na mesma arte.** Espada (seita Serena × clã Lee), veneno/medicina (Vale × Dok), arco (Escola × Yoon), lança × arco na margem sul. Gera: torneio, roubo de técnica, casamento para selar ou para provocar.
5. **Sapa × ordem tolerada.** Mercado negro passando do limite, dívida de jovem mestre vencendo, assassino aceitando contrato proibido. Gera: batida da Guarda, recompensa da Aliança, proteção comprada.
6. **Fronteiras vivas.** Norte (Ponte de Ossos, névoa, batedores do Abismo) e sul (mata avançando, mercado de trégua frágil). Gera: convocação, escolta de grão, troca de prisioneiros, aldeia mudando de lado.
7. **O relógio da exploração.** Mapas comprados, docas construídas, estoque estratégico crescendo. Gera: espião estrangeiro, cartógrafo desaparecido, voluntário recrutado, boato que muda preço de madeira e ferro.

### 11.2 Sementes concretas ligadas às fichas deste documento [PROPOSTO]

- **O exame de Seonggeom** (`city.seonggeom`): vagas de menos, famílias pressionando. Um candidato pobre e talentoso — talvez o jogador — contra herdeiro mediano com carta de recomendação comprada.
- **A colheita de Yakcho** (`city.yakcho`): erva rara fora de época. Seita, clã Dok, Império e mercado negro na mesma cidade, com árbitro da Aliança fingindo controle.
- **O manual proibido de Yeomhwa** (`city.yeomhwa`): compradores e assassinos de três facções na mesma semana; a Casa das Nove Moedas leiloando e arbitrando ao mesmo tempo.
- **O mercado de trégua quebrado** (`city.namgang`): reparação exigida pelas feras, jovem mestre culpado protegido pela família, clã Yoon negociando o que a capital proíbe.
- **A névoa de Bukmun** (`city.bukmun`): batedores testando a Ponte, grão caro, guarnição do Culto e da Aliança dividindo muralha e desconfiança.
- **O casamento de Lee Ji-ho** (`npc.lee-ji-ho`): três propostas, três tratados disfarçados; o jovem mestre querendo a espada perdida mais que qualquer noiva ou título.
- **A dívida das três seitas** (`city.geumhwa`): casa de crédito apostando em tributo atrasado; se o Imperador cobrar em dia, o江湖 inteiro sente.
- **O excedente de Deulnyeok** (`city.deulnyeok`): celeiro cheio, Império requisitando para estoque de exploração que oficialmente não existe.
- **A rede dos mendigos** (`npc.oh-bong-cheol`): registro imperial oferecido como "proteção"; a rede decidindo se some, se vende ou se morde.
- **A renovação do juramento do Culto** (`npc.yu-cheon-hyeok`): cerimônia na capital, multidão, provocação planejada por alguém que quer o acordo morto.

### 11.3 Como as sementes viram sessão sem virar roteiro [PROPOSTO]

A simulação mantém, para cada conflito, estado simples e legível: quem quer o quê, quem está ganhando, qual é o próximo passo de cada lado e o que muda se ninguém interferir. O jogador entra onde estiver — como discípulo convocado, escolta contratada, candidato a exame, devedor, testemunha ou problema. Se ele resolver, o estado muda e o mundo registra; se ele ignorar, o estado avança e o mundo cobra depois em preço, reputação ou fronteira. Personagem aposentado ou abandonado continua dentro desses estados como NPC, com agenda e pressão próprias.

---

## 12. Resumo de contagens e IDs [PROPOSTO]

- **Cidades:** exatamente **10** — `city.haneulgyeong` (capital imperial), `city.bukmun` (fronteira norte), `city.namgang` (fronteira sul), `city.seonggeom` (cidade-seita), `city.haepo` (porto), `city.geumhwa` (comercial), `city.cheolmae` (mineira/ferreira), `city.yakcho` (médica), `city.yeomhwa` (Sapa), `city.deulnyeok` (celeiro do interior).
- **NPCs principais:** exatamente **12** — `npc.seo-mun-gyeol`, `npc.han-seok-jun`, `npc.yu-cheon-hyeok`, `npc.ma-yeon-hwa`, `npc.jin-mu-yeong`, `npc.kang-do-hyun`, `npc.yoon-hae-rin`, `npc.ryu-cheong-un`, `npc.oh-bong-cheol`, `npc.dok-mi-ran`, `npc.hwa-geum-sang`, `npc.lee-ji-ho`.
- **Seitas justas:** **9** — Espada Celeste Serena, Templo do Punho de Bronze, Pavilhão do Dao Vazio, Vale das Cem Ervas, Mendigos do Rio, Palácio da Neve Silenciosa, Lança do Amanhecer, Escola do Arco e do Vento, Música da Lua Partida.
- **Clãs marciais:** **5** — Lee (espada), Dok (veneno), Cheol (ferreiros), Geum (comerciantes marciais), Yoon (arqueiros da margem).
- **Sapa:** 4 frentes — assassinos (Véu Sem Nome), mercenários (Companhias Livres), cassinos (Casa das Nove Moedas), mercado negro de manuais/elixires.
- **Culto Demoníaco:** hierarquia em 8 postos aprovada pelo autor, do Demônio Celestial aos discípulos externos, com tributo e acordo imperial. Princípio do autor: **no Culto valoriza-se a força** — posto e respeito seguem força demonstrada, não só nascimento ou antiguidade.
- **Escala de cultivo [PROPOSTO]:** Discípulo, Terceira Classe, Segunda Classe, Primeira Classe, Pico, Transcendente, Mestre Supremo, Lenda Viva.

> Tudo neste documento além da folha de cânone compartilhada é **[PROPOSTO]** e aguarda aprovação do usuário antes de virar cânone do segundo mundo ou qualquer implementação.

## 13. Absorção da pesquisa Murim (2026-12-16) [PROPOSTO]

Mecanismos do gênero absorvidos como detalhe proposto (auditoria em `09-auditoria-absorcao-murim.md`, biblioteca em `pesquisa-murim/`). Nomes originais de Samcheon ficam; clássico é referência, não substituição.

### 13.1 Corte imperial como mapa de facções [PROPOSTO]

- **Harém como mapa de facções (A):** cada consorte representa uma casa — aristocracia, generalato, clã marcial — e o filho-príncipe herda a facção da mãe. Sucessão vira rede viva, não vilão fixo. Os aristocratas aliados que protegem o Estrategista podem ser justamente casas do harém: derrubar ele é mexer no mapa inteiro.
- **Polícias secretas rivais (A, modelo Jinyiwei × Dongchang):** um aparelho de informação do Imperador e outro ligado ao Estrategista, vigiando-se mutuamente. Explica mecanicamente por que o Imperador sabe de vazamentos mas não tem prova utilizável: cada aparelho contamina a prova do outro.
- **Enquadramento por prova forjada (A/B):** acusação de conluio ou arte proibida como arma para dissolver seita, desgraçar general ou apertar o Clã Demoníaco sem batalha. Ferramenta do Imperador analista e do Estrategista; gerador de julgamento, fuga e vingança sem roteiro forçado.
- **Guarda imperial como infiltração mútua (B):** discípulos de seitas e do Clã servindo/treinando junto à guarda por indicação de consorte ou tratado — canal orgânico de espionagem dos dois lados e de evento para o jogador. Não confundir com o Esquadrão das Sombras, leal por contrato de sangue (decisão do autor).

### 13.2 Ortodoxos: Aliança como camada sob o Império [PROPOSTO]

- **Aliança ortodoxa sem líder** (correção do autor, 2026-12-16): **não tem líder**. É um **conselho de todos os líderes das seitas** — as top seitas, as nove aprovadas, e descendo a hierarquia. É **aliança parcial: não impede lutas entre membros, não impede nada na prática**; cada um vê o próprio interesse e o da sua seita. Murim é bagunça, e a Aliança é a bagunça sentada à mesma mesa. O Império cobra tributo e convocação **por fora**, sem mandar na Aliança. Menções anteriores a "líder da Aliança" neste documento ficam substituídas por esta correção e serão ajustadas na próxima passada de consistência do elenco.
- **Hierarquia com mobilidade (A/D):** top seitas, clãs-família e escolas/famílias menores disputando subir de nível por torneio, serviço de guerra, casamento e discipulado. Quem sobe, quem cai e quem é rebaixado vira relógio de simulação.
- **Cinco clãs como vagas contestáveis (A/B):** os 5 clãs originais ocupam vagas que outros clãs podem contestar; cada um âncora regional de um recurso, com técnica-monopólio de custo embutido, patrimônio nomeado (família-empresa) e contingente próprio que gera dívida de guerra cobrável depois.
- **Casamento como tratado (A):** casamento entre clãs/seitas muda o mapa de alianças; aprovação ou veto imperial de casamento entre grandes clãs transforma a harmonia ortodoxos×Império em controle imperial.
- **Associação secreta no bloco justo (B):** executivos de facções movendo peças fora do conselho — um jogo na corte (Estrategista), outro no Murim, sem duplicar.
- **Finanças visíveis (D):** cada seita/clã com renda e despesa nomeadas (terra, imóvel urbano, doação, remédio, escolta, discípulo rico; risco de representante roubar a própria seita). Guerra, seca ou escândalo viram crise de caixa, não só de honra; seita menor falida pode ser comprada, virar vassala, vender manual ou aceitar convocação para pagar a cota.

### 13.3 Clã Demoníaco: Estado-fortaleza da muralha [PROPOSTO]

- **Hierarquia funcional:** Demônio Celestial (segundo imperador) → guardiões (guarda e juízes de sucessão) → anciãos/clãs internos como partidos → comandantes de unidades nomeadas → discípulos/soldados → academia de recrutas da muralha. Números exatos são de Samcheon, não cópia de obra.
- **Sucessão como relógio:** candidatos com facção (clã materno, ancião padrinho, unidade leal), guardião que reconhece, conselheiro que encena legitimidade, academia como palco. Crise de sucessão sem a muralha cair — porque se cair, todos morrem — é a tensão própria de Samcheon.
- **Mérito × sangue:** doutrina de mérito atrai plebeu, órfão e rejeitado para a muralha; clãs internos tentam fechar o topo. Jogador sem origem sobe mais rápido no Culto que numa seita ortodoxa, pagando em disciplina, risco e preconceito fora.
- **Ritual e insígnia:** chama/altar/token/escritura como legitimidade física do fundador humano — nunca culto a demônio real. Cerimônia de renovação do tratado na capital como evento público explosivo: quem se curva para quem.
- **Técnica proibida com custo controlado:** método rápido de muralha por patente e cofre; desertor com manual é caçado; ortodoxo chama de demoníaco o que na muralha é só o que funciona contra demônio real.
- **Intendência da muralha como alavanca:** quem alimenta a fronteira norte pode apertar o Clã sem batalha — e o Clã sabe disso, por isso guarda celeiro, pedágio de passagem e livro-caixa próprio que conta o mesmo comboio de tributo de forma diferente do livro imperial.

### 13.4 Mendigos, Sapa e margem [PROPOSTO]

- **Mendigos como rede, não seita:** ramos por cidade, insígnia, informação como moeda, tabu contra acumular ouro. Sustenta a terceira força: nem Aliança nem Clã controlam as ruas.
- **Rival menor de submundo (modelo Hao, A):** casa de jogo/prazer/identidade falsa/mercado negro que vende para quem paga, vigiada e desprezada pelos Mendigos. Impede monopólio de informação e dá mercado aos segredos do Estrategista — sem criar segunda rede onisciente do mesmo tamanho.
- **Floresta Verde e piratas adaptados:** fortalezas de montanha e donos de rio cobrando pedágio previsível em rota de suprimento da muralha; em guerra continental, cortar grão da muralha é traição à humanidade, escoltar grão vira heroísmo improvável. Negociação permanente, porque acabar com eles para a rota.
- **Famílias sem espada grande:** financeira (crédito e dívida), mercantil (grão, ferro, sal, erva; contrabando em bloqueio), médica (neutralidade negociada), veneno/mecanismo (antídoto e medo). Nenhuma vira força sozinha.
- **Palácios de borda com freio:** nada de reino do gelo soberano no norte da muralha nem soberania nova competindo com as três forças e os três continentes. Cultura de borda, se houver, vive sob a sombra da muralha ou como aliado menor — decisão do autor em `08`.

## 14. Facção sombria e facção branca (direção do autor, 2026-12-16)

Direção do autor, nas palavras dele: **"Facção sombria, facção branca"** — o clássico preto/branco dos manhwa, demoníaco contra ortodoxo, como eixo de organização das forças do Murim, por cima das três forças já decididas e sem sobrescrever nenhuma:

- **Facção branca:** o lado ortodoxo/justo — as top seitas, os clãs-família e as escolas menores, em contrato confortável com o Império.
- **Facção sombria:** o lado demoníaco — o Clã Demoníaco/Culto junto às muralhas, chamado de demônio pelo resto do reino enquanto é quem mais defende a fronteira. É esse eixo que dá nome ao preconceito: branco é "justo" por definição, sombrio é "ameaça" por definição, e a acusação de querer derrubar o Império cola no lado sombrio sem precisar de prova.
- O eixo branco/sombrio é **rótulo político e fama**, não verdade moral: seita branca pode ser corrupta e ambiciosa, e o lado sombrio pode ser quem segura a muralha. O motor registra a cor que o mundo atribui; o caráter real é fato de cada facção.
- **Onde cai cada um** (decisão do autor, 2026-12-16, aprovando a recomendação do item 48):
  - **Clã dos Mendigos: cinza.** Terceira força espalhada por tudo, aliado de todos e atrás da própria vantagem — nem branco nem sombrio, e é justamente o cinza que deixa ele entrar nos dois lados e vender informação para os dois.
  - **Sapa: sombria, mas margem.** Cai no lado sombrio pela fama e pelo método — assassinos, mercenários, mercado negro — sem virar quarta força: continua margem que lucra com o atrito entre branco e sombrio.
  - **Império: fora do eixo, com cor própria, acima dos dois.** Não é branco nem sombrio; é a autoridade acima do Jianghu, que arbitra, cobra tributo, convoca e joga branco contra sombrio enquanto a família imperial cresce.

### Jianghu, o mundo marcial

**Jianghu** (江湖, "rios e lagos"; em coreano *gangho* — o autor ouve e fala "giangu", e avisou que o termo vai aparecer muito no material de referência) entra no vocabulário de Samcheon como conceito central: é a sociedade marcial fora da corte — seitas, clãs, Culto, Mendigos, Sapa, errantes, pousadas e estradas — com regras próprias não escritas, onde disputa se resolve por força, reputação, favor e vingança, não por magistrado imperial. Murim é a sociedade; Jianghu é o mundo onde ela vive. Em Samcheon, o Jianghu existe sob um Império de verdade, que cobra tributo e convoca — a tensão clássica "a Corte não entra no Jianghu; o Jianghu não se rebela contra a Corte" vale aqui como ficção que os dois lados fingem respeitar, não como ausência de Império. Termo registrado também no glossário da pesquisa (`pesquisa-murim/10`).

E regra de mundo do autor: **quanto mais pra dentro do Jianghu, mais perigoso**. A borda é pousada, escola menor, escolta e bandido comum, onde um discípulo fraquinho sobrevive; pra dentro, cada camada cobra mais — clãs, top seitas, Aliança, Culto, Nove Espadas — e o erro que na borda custa uma surra, no centro custa a linhagem inteira. É o mapa de perigo do continente humano: profundidade no Jianghu, não só distância da muralha.

**Sucessão do Demônio Celestial por desafio** (decisão do autor, 2026-12-16): hoje um pode ser o Demônio Celestial, mas outro pode desafiar ele e matar ele. O trono do Culto não é herança garantida nem cargo vitalício — é de quem sustenta a força de ocupá-lo, coerente com o princípio de que no Culto valoriza-se a força. Nuance do autor: se conseguir matar, pode tentar — **mas ele tem todo o Culto do lado dele; apenas invejosos tentam isso**. O direito de desafio pela força existe, mas a lealdade do Culto ao Demônio Celestial atual torna a tentativa rara e malvista, coisa de invejoso, não caminho normal de sucessão nem ritual frequente. Quem desafia não enfrenta só um homem, enfrenta o Culto inteiro olhando.

**Sucessão normal do Culto** (decisão do autor, 2026-12-16): o Demônio Celestial é **como um deus para o Culto**. Sempre tem **vários herdeiros**, e os herdeiros sempre competem pelo trono numa **guerra sangrenta**; **o mais forte entre eles vira o novo Demônio Celestial**. É a sucessão pela força em forma de instituição: não é um herdeiro escolhido em paz, é uma geração inteira de candidatos se matando até sobrar o mais forte — e o Culto inteiro assiste, aposta, protege o seu favorito e aceita o vencedor como o novo deus. É nessa guerra que o herdeiro mostra **o verdadeiro poder e a verdadeira ambição**, sem máscara: quem escondia técnica, aliança ou crueldade tem que pôr tudo na mesa para viver.

**Modelo de clã** (exemplo do autor, 2026-12-16): igual ao **Clã Tang** — especialista em veneno, muito forte no Murim, mas **clã fechado**: só os homens executam a técnica, poucos especialistas, mas **todos excepcionais**. É o contraste estrutural com a seita: seita é grande e aberta a discípulos de fora, clã é família fechada por sangue e regra interna, com especialidade única guardada a sete chaves. Poucos, mas cada um vale por muitos.

**Estrutura do lado demoníaco** (decisão do autor, 2026-12-16): o **Culto Demoníaco é um só, é o chefe, como um império da área dele**. Abaixo dele existem **várias seitas demoníacas inferiores, todas subordinadas ao Culto**, com escala hierárquica igual à das seitas justas — mas com o Culto no **topo absoluto**, sem conselho de iguais nem aliança parcial. É o espelho invertido do lado branco: lá, conselho sem líder e bagunça; aqui, um deus no trono, Estado-fortaleza e obediência descendo a escada. Amarra com o Demônio Celestial como segundo imperador: ele não lidera uma facção, ele reina sobre um império dentro do reino.

**Correção de forças** (decisão do autor, 2026-12-16, substituindo o desenho de margem independente): as **quatro forças** do reino humano são **Império, justos/ortodoxos, Culto Demoníaco e Clã dos Mendigos**. Pirata, bandido e tudo que for fora do comum, fora do Culto e fora dos justos, **entra para o Clã dos Mendigos, faz tudo parte dele**. Não existe margem solta como força separada: Sapa, Floresta Verde, piratas e submundo são **braço e rede dos Mendigos** — cada um por si no dia a dia, cuidando do próprio lucro, mas dentro da força cinza. É por isso que os Mendigos sabem de tudo: a margem inteira reporta, paga ou deve favor para eles.
