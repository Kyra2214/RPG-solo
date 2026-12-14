## Perfil do personagem, PF-08.3.1 (NPCs e facções por papel/ofício) · 2026-11-27

- A cena prioriza NPCs vivos da cidade por correspondência exata de profissão/papel com o perfil. Facções da cidade são ordenadas pela compatibilidade de sua liderança, sem inferir campos ausentes; empates preservam a ordem do molde.
- Contexto do mestre expõe ofício e papéis dos NPCs e a liderança das facções. Perfil vazio preserva a ordem anterior. Nenhum NPC/facção é criado.
- Testes escritos em `ViagemCidadeTest`; **não executados**. PF-08 completo (3/3). Próximo: PF-09, combate e habilidades.

## Perfil do personagem, PF-08.2.1 (perfil enviado à instanciação de cena) · 2026-11-27

- Criado `PerfilCena` com IDs explícitos de ofícios e papéis. `InstanciacaoCena.cena` recebe e preserva o perfil em `CenaInstanciavel`; chamadas antigas continuam compatíveis com perfil vazio.
- `AppModel` converte o perfil do herói e o envia ao instanciar cidades e compor contexto da cena. O cache considera os IDs do perfil.
- Testes escritos em `ViagemCidadeTest`; **não executados**. Próximo: PF-08.3.1.

## Perfil do personagem, PF-08.1.1 (missão vinculada ao gancho do perfil) · 2026-11-27

- `request_quest` aceita `profileHookId` opcional, derivado do gancho editorial que combina com o nome do local atual. O app valida a correspondência exata e salva o ID em `Quest.profileHookId`.
- O mestre recebe apenas o gancho que já existe no perfil e no cenário atual. Missões gerais seguem possíveis sem vínculo; legado e rival não aceitam o campo.
- Testes escritos em `PerfilQuestOffersTest`, `ProposalParserTest` e `ChapterTest`; **não executados**. Próximo: PF-08.2.1.

## Perfil do personagem, PF-07.4.2 (circulação de rumor com proveniência) · 2026-11-27

- `NpcRumorCirculation` compartilha somente candidato público e ainda desconhecido pelo herói. O jogador pergunta ao NPC vivo e presente; o conteúdo é armazenado em `Knowledge` com `believed = true`, sem criar/alterar fato canônico.
- Canal explícito: conversa direta. Proveniência `npc-rumor:conversa:<npcId>` e registro idempotente `RUMOR_SHARED_CONVERSATION` guardam origem, destinatário, local e chave do fato; não repete o mesmo compartilhamento.
- `NpcRumorPanel` apresenta a ação Perguntar e informa que o conteúdo não está confirmado. `privateNpcContext` impede apresentação automática e limita a narração à paráfrase fiel do candidato, sem acrescentar entidades ou acontecimentos.
- Testes escritos em `NpcRumorSelectionTest` e `NpcRumorCirculationTest`; **não executados**. PF-07 concluído em código (8/8). Próximo: PF-08, missões e mundo.

## Perfil do personagem, PF-07.3.2 (interações sociais idempotentes) · 2026-11-27

- `NpcRelationEffects` adiciona uma tabela explícita de efeitos para cumprimento, ajuda e ofensa profissionais, por IDs de ofício e tom da reação inicial. Sem NPC vivo/presente, identidade estruturada ou conhecimento explícito compatível, não há mudança.
- O motor recebe `ChangeRelation` na direção NPC→herói e persiste a relação no intervalo -100..100. A chave idempotente combina NPC, herói e ID da interação; alteração e registro são aplicados atomicamente.
- `AppModel` e `PlayScreen` apresentam o painel de interações e o cumprimento profissional. A IA não escolhe gatilho nem delta; sua orientação narrativa permanece separada.
- Testes escritos em `NpcRelationEffectsTest` e `NpcTest` cobrem tabela, direção, limites, neutralidade sem dados, idempotência e round-trip. **Não executados**, conforme instrução do proprietário.
- PF-07: 6/8 submódulos em código. Próximo: PF-07.4.1, seleção de fontes de rumores fundamentados.

## Perfil do personagem, PF-07.1.2 (modelo comercial vinculado) · 2026-11-27

- `engine/Trade.kt`, `Model.kt`, `Events.kt` e `Commands.kt`: modelos, eventos e estado opcionais para mercados, vendedores NPC, ofertas e serviços; nenhuma entidade, loja, estoque ou serviço é criado por padrão. Validação exige local existente, NPC existente, vendedor existente, item existente no catálogo do pacote, estoque não negativo quando conhecido e serviço ligado a exatamente uma receita ou ação real suportada do pacote.
- `RulePackage.engineConfig()` transfere ao motor somente IDs de itens, receitas e ações de item existentes e suportados; `engine` permanece independente de `rules`. Estoque `null` permanece desconhecido, sem autorização para vender. Novos campos do estado e da configuração usam defaults vazios para campanhas antigas.
- Testes escritos (não executados): `engine/TradeTest.kt` e `rules/TradePackageTest.kt` cobrem referência válida/inválida, estoque desconhecido/zero/negativo, receita/ação ausente, serialização e compatibilidade. Nenhum build, teste, lint ou validação foi executado conforme instrução do proprietário.
- PF-07: 2/8 submódulos em código. **Ainda não implementado:** cálculo/exibição/cobrança de preço, compra/venda, baixa de estoque, execução de serviços, UI e integração social. Próximo: PF-07.2.1 (ofertas e preços).

## Perfil do personagem, PF-07.1.1 (identidade NPC estruturada) · 2026-11-27

- `engine/Npc.kt`: `NpcStructuredIdentity` (origem, papel, profissão, visibilidade pública explícita) e `NpcKnowledgeReference` (chave de fato, visibilidade pública/privada, local opcional), adicionados ao fim de `NpcDossier` com defaults vazios e privados. Nenhum campo é inferido de nome, conceito ou prosa.
- `SetNpcDossier` recusa IDs malformados, visibilidade sem ID, referências repetidas e fatos/locais ausentes no estado. Conhecimento referencia fatos já registrados; não copia nem inventa conteúdo.
- Novos testes em `engine/.../NpcTest.kt` cobrem evento antigo sem os campos novos, round-trip serializado e rejeição de referências inválidas; escritos, não executados, para validação final. A compatibilidade baseia-se nos defaults serializáveis e no `Codec` existente (`ignoreUnknownKeys`).
- Atualizados o roadmap único, o anexo PF e `docs/RESUME_SESSION.md`. PF-07: 1/8 submódulos em código; o 75,2% da auditoria de 14/11 permanece como linha de base anterior, sem recálculo. Pendência: verificar catálogo real para IDs editoriais no consumidor; o módulo `engine` não acessa `app`/`rules`.
- PF-07.1.2 concluído em código; veja a entrada acima. Próximo: PF-07.2.1.

## Perfil do personagem, PF-06 (cobertura mecânica e origem no cartão de rolagem) · 2026-11-26

- `CharacterCreationCatalog.originLabel`: origem legível do bônus ("Raça: Anão", "Classe: …", "Profissão: …", "Mestiço (teto)"). `AppModel.selectedCatalogBonuses` usa o rótulo em `ExternalBonus.source`; o cartão de rolagem mostra "· efeitos: Raça: Anão (atletismo +1)". `effectId`, deduplicação, teto do mestiço e balanceamento não mudaram.
- Novo teste `CoberturaEscoposTest` (escrito, não executado): falha se algum escopo do catálogo não tiver consumidor no pacote `sistema-proprio`, se o cartão não mostrar a origem ou se o rótulo errar categoria e nome. O catálogo declara 16 escopos distintos (o plano dizia 17).
- Pendente: executar o teste e conferir o cartão em aparelho (validação final).

## Perfil do personagem, PF-05 (opções de ação e menu de testes) · 2026-11-26

- Novo `PerfilOpcoes` (`ai`). `SceneOptions.forScene(..., perfil)`: o botão do perfil entra nas opções da cena só se o lugar atual já existe com o tipo do cenário (mesmo critério do PF-03); `PlayController` passa o perfil. Sem perfil ou sem correspondência, opções idênticas às de antes.
- Narrador de API: a seção de perfil traz a ação ligada ao ofício na cena (usar em `suggestions` só se couber) e o menu de testes lista os escopos de bônus que o perfil já favorece (bônus positivo declarado, até 5) para o campo `skill`. O motor segue aplicando o bônus; nenhum balanceamento muda. O Lite não recebe a seção de testes.
- Testes escritos (não executados): `PerfilOpcoesTest`. Pendente: conferir em jogo real se o mestre usa os escopos; opções por NPC presente (depende do dado real de NPC no lugar).

## Perfil do personagem, PF-04 (perfil no contexto do narrador) · 2026-11-26

- Novo `PerfilNarrador` (`ai`): transforma o `PerfilPersonagem` em seção de contexto só com rótulos (sem números, ids, efeitos, tags nem ganchos), avisando que não é regra nem bônus. Lite: teto de 40 tokens (contador do modelo local), por prioridade origem, classe, ofício e marca. API: até 6 itens por grupo, com vantagens, desvantagens, marcas e a cidade escolhida.
- `ContextInput.perfil` (primeira seção opcional, cortável pelo orçamento) e `PlayInput.perfil`; `GameLoop` formata o perfil conforme o narrador da vez; `PlayController` resolve o perfil na abertura, na jogada e na rolagem pendente.
- `OpeningScene.rewritePrompt(draft, perfil)` acrescenta ofício, origem e classe principais só para o tom, sem permitir fato novo. Perfil vazio: contexto e pedido idênticos aos de antes.
- Testes escritos (não executados): `PerfilNarradorTest`. Pendente: custo real em tokens e qualidade do tom com o modelo local (validação final).

## Perfil do personagem, PF-03 (abertura pelo perfil, parcial) · 2026-11-26

- `PerfilGancho` (`ai`) reúne cenário, gancho, botão, nome (ofício/classe) e palavras de lugar numa lista só (`PerfilPersonagem.pontos`); `ganchos`, `cenarios` e `botoes` passam a ser derivados e nunca desalinham. O JSON editorial ganha `lugaresPorCenario` (24 cenários) e o validador confere palavras de lugar e botões de até 8 palavras.
- `OpeningScene.draft(..., perfil)`: se o nome do lugar inicial já existente combina com o cenário (palavra inteira, sem acento), o gancho do perfil entra no primeiro parágrafo e o botão entra nas opções (`SceneOptions.forFacts(f, perfilBotao)`). Sem correspondência ou com perfil vazio, a abertura é a de antes. Não move o personagem nem cria lugar, NPC ou fato; nada de segredo, ficha ou lore entra.
- `PlayController` passa o perfil atual à abertura.
- Pendente: mover/usar a cidade quando o mundo não tem o lugar; NPC presente real; fato de gancho (ver plano). Testes escritos (não executados): `AberturaPerfilTest` e ajustes nos de perfil.

## Perfil do personagem, PF-02 (tabela editorial e validador) · 2026-11-26

- Novo `perfil-editorial.json` (status `proposto`, gerado por `tools/gerar_perfil_editorial.py`): por subgrupo e categoria da taxonomia, `tags`, `cenario` (tipo de lugar), `gancho` (frase-modelo com `{oficio}` ou `{papel}`) e `botao`; exceção por id (`ferreiro`); raças só com tags e `semGancho` explícito. Vantagens por grupo derivadas das seções de `tracos.txt` (28 grupos); 44 seções que não são classe nem profissão ficam em `gruposSemEntrada`, sem vínculo adivinhado.
- `PerfilEditorial` (`app`): resolve exceção, depois subgrupo, depois categoria; id sem entrada = sem gancho. `problemas()` valida cobertura de 100% contra a taxonomia, marcadores e ids.
- `PerfilPersonagem` ganha `cenarios` e `botoes`; `PerfilDoCatalogo` preenche `tags`, `ganchos`, `cenarios` e `botoes` (ofício primeiro). Nada consome ainda: abertura, narrador e opções seguem como estavam.
- Testes escritos (não executados): `PerfilEditorialTest`, ajustes em `PerfilDoCatalogoTest` e `PerfilPersonagemTest`. O texto editorial aguarda revisão do autor.

## Perfil do personagem, PF-01 (PerfilPersonagem e fonte injetada) · 2026-11-26

- Novo `PerfilPersonagem` (`ai`): origens (raça, sub-raça, híbrido e suas raças, mestiço livre), papéis (classes na ordem do despertar), ofícios, vantagens, desvantagens, marcas (maldições, vertente de Malditos, afinidade), procedência (tipo, reino, cidade) e efeitos declarados. `montar` limpa ids em branco e repetições; o mesmo `effectId` entra uma vez e ids diferentes acumulam. `tags` e `ganchos` existem mas ficam vazios até o PF-02.
- `PerfilFonte` (interface funcional) injetada em `PlayController(perfil)`, com `perfilAtual()`; o `AppModel.perfilPersonagem()` monta a fonte com o novo `PerfilDoCatalogo` (`app`) a partir das escolhas, do catálogo e dos traços da ficha no pacote ativo. Sem consumidor de jogo: nada muda na abertura, no narrador nem nas opções.
- Só rótulos e efeitos já declarados; nada vira regra. Id fora do catálogo é ignorado, nunca adivinhado.
- Testes escritos (não executados): `PerfilPersonagemTest`, `PerfilDoCatalogoTest`. Sem Gradle/JDK no ambiente; compilação, ktlint e testes ficam para o CI.

## Perfil do personagem, PF-00 (auditoria de consumo) · 2026-11-26

- Novo `docs/relatorios/AUDITORIA_PERFIL_PF00_2026-11-26.md`: matriz perfil × sistema, dados disponíveis e achados. Principais: as `tags` do catálogo são genéricas; `taxonomia-criacao.json` (categoria e subgrupo de classes, profissões e raças) é a base estrutural para cenário e gancho; vantagens de ofício só se ligam ao grupo por comentário de seção em `tracos.txt`; reino e cidade de origem existem na ficha e não são usados; o catálogo tem 16 escopos (não 17).
- `docs/PLANO_PERFIL_DO_PERSONAGEM.md` ajustado a esses achados. Só documentação; nenhum código alterado.

## Motor local + mini LLM, abertura determinística da campanha (motor monta, LLM só reescreve) · 2026-11-26

- Novo `OpeningScene` (`ai`): o motor monta a abertura (lugar inicial com a descrição pública, caminhos conhecidos, NPC presente e a primeira situação) e as primeiras opções de ação, de forma determinística pela semente. Nunca usa `Place.secret`, conceito de NPC, ficha nem texto do jogador.
- `PlayInput.opening`: o rascunho vai só na jogada de abertura. `TemplateNarrator` entrega o rascunho como está (no lugar de "{jogador} age."); o narrador local (Lite) recebe um pedido de reescrita sem acrescentar fatos (`OpeningScene.rewritePrompt`); o narrador de API segue o `OPENING_PROMPT` de sempre.
- Opções de ação: decidido gerá-las no motor (`SceneOptions`), não no esquema Lite, para não mexer na gramática nem no orçamento do `MasterPromptLite` (≈ 258 de 300 tokens). `PlayController.suggestions()` usa as do motor quando o narrador é local ou de frases-modelo e a jogada não trouxe nenhuma (nunca com teste pendente, em combate ou com narrador de API).
- `PlayController(openingNpcIds)` e `AppModel.npcIdsForOpening()`: NPC presente na abertura = NPCs vivos criados pela instanciação da cena inicial (sem ficha mecânica). É aproximação: o app ainda não sabe quem está no lugar inicial.
- Testes escritos (não executados): `AberturaDeterministicaTest`. Sem Gradle/JDK no ambiente; compilação, ktlint e testes ficam para o CI.

## Preparação do CI para a validação final · 2026-11-26

- `android-ci.yml` (job "Estilo, testes e APK"): estilo e testes continuam rodando primeiro, sem o llama.cpp; depois o CI faz cache do llama.cpp pela chave do pin, roda `tools/obter_llama_cpp.sh` (confere commit e SHA-256 da árvore), instala CMake 3.22.1 e NDK r27c, gera o APK debug com o motor e confere `librpgsolo_llm.so` em `arm64-v8a` e `x86_64` (resumo no job summary). Uma falha do build nativo não esconde o resultado dos testes.
- `llm-local/build.gradle.kts`: `ndkVersion = "27.2.12479018"`, igual ao instalado pelo CI.
- O job de E2E segue como estava (APK sem llama.cpp, provedores falsos). Nada foi executado: o workflow só tem sintaxe YAML conferida.

## Motor local + mini LLM, submódulo 5.1.2 (retomado: ponte JNI com llama.cpp, pin e motor nativo) · 2026-11-26

- O GitHub ficou acessível na sessão: pin real em `LLAMA_CPP_PIN.txt` (tag `b9999`, commit `47c786924ad1ab7e91da2cdc72fcdb563780c2bd`, SHA-256 da árvore calculado) e novo `tools/obter_llama_cpp.sh` (clona a tag e confere commit e árvore). O código do llama.cpp não entra no ZIP.
- `llm_bridge.cpp` v2, escrito contra o `llama.h` dessa tag: `nativeLoad` (modelo + contexto, CPU), `nativeCountTokens`, `nativeGenerate` (tokenização com tokens especiais, reaproveitamento do prefixo comum do KV cache, gramática GBNF, amostragem gulosa ou por temperatura, pedaços UTF-8 completos entregues por `PieceSink`) e `nativeFree`. Falhas viram `LlamaException`.
- `NativeBridge` v2; novos `NativeLlamaEngine` (`UnloadableEngine` + `TokenizingEngine`, com `openerIfAvailable`), `StopFilter` (sequências de parada sem vazar prefixos) e `NativeLlamaEngineTest`. `AppModel` passa o motor ao `ModelManager`; regras de ProGuard para a ponte; `.gitignore` da pasta do llama.cpp. A contagem exata de tokens da 6.2.1 passa a existir quando o motor está carregado.
- **Registro de desvio:** foi feita uma checagem de sintaxe do C++ (g++ -fsyntax-only com os cabeçalhos reais) fora do que a etapa code-first prevê; nenhuma compilação com o NDK, build Gradle ou teste foi executado.
- Pendente: hash/tamanho/URL oficiais do Qwen (HuggingFace inacessível na sessão), compilação no NDK, medições da bateria.

## Motor local + mini LLM, submódulo 6.3.2 (README, CHANGELOG e docs; fechamento da Fase 6) · 2026-11-26

- README aponta o roadmap do motor local e a nova lista consolidada `docs/PENDENCIAS_VALIDACAO_FINAL_MOTOR_LOCAL.md` (bloqueio da 5.1.2, verificações a executar, cobertura E2E ainda não escrita). Roadmap e RESUME_SESSION atualizados: 41 de 42 submódulos (≈98%).
- **Não é 100%:** a 5.1.2 (llama.cpp e ponte JNI) segue parcial; o ambiente não tem rede para obter o llama.cpp e a API dele não foi escrita de memória. Compilação, testes e validação seguem pendentes para a etapa final.
- Sem alteração de código.

## Motor local + mini LLM, submódulo 6.3.1 (testes E2E do narrador local e do narrador externo opcional) · 2026-11-26

- Novo `ExternalNarratorConsentE2eTest`: o externo começa desligado; "Salvar e usar" abre o aviso de rede e cota; Cancelar não liga nem chama a rede; "Entendi, ligar" ativa; "Usar narrador local" volta e o aviso reaparece em "Ativar narrador externo…"; o limite diário aparece e troca entre 50 e 150 por dia. Um transporte falso prova que nenhuma chamada sai em todo o fluxo.
- Novo `LocalNarratorOfflineE2eTest`: com transporte que conta chamadas, o app abre, mostra a seção "Modelo do narrador local" e percorre as abas sem nenhuma requisição de rede.
- Correção de testes existentes: `FakeAiConfigTest` e `FakeAiPlayTest` passam a confirmar o aviso de rede (`confirmExternalNarratorNotice`), pois desde a 6.1.1 "Salvar e usar" não liga o externo sem consentimento.
- **Não coberto (pendência final):** jogada completa offline com o narrador local, pois a criação de campanha usa o papel de IA barato e o motor local (5.1.2) ainda não existe.
- Testes escritos (não executados). Compilação e execução no emulador ficam para a validação final.
- Próximo: 6.3.2 (README, CHANGELOG e docs).

## Motor local + mini LLM, submódulo 6.2.2 (revisão do orçamento de contexto: mundo e memória) · 2026-11-26

- **Correção:** `PlayInput.budgetTokens` valia 2000 no total, menos que o prompt de sistema sozinho (≈4,5 mil tokens estimados); com isso o `ContextAssembler` cortava todas as seções opcionais (cenas recentes, resumo do capítulo, fontes, mundo, preferências, fatos, regras) em jogo real. O parâmetro agora é `Int?`: null usa o padrão do narrador da vez (`GameLoop.defaultBudget`).
- Narrador externo: sistema completo + `EXTERNAL_CONTEXT_TOKENS` (2000). Narrador local: `ContextInput.lite` mede o sistema enxuto (`MasterPromptLite`) e as seções pelo contador do modelo local (`TokenEstimator.estimateLocal`, 6.2.1) com `MasterPromptLite.CONTEXT_TOKENS` (1500).
- Valores são propostas ajustáveis. Seções "sempre" seguem sem corte; `SceneQuery` e `ContextoMestre` mantêm a estimativa de ≈4 caracteres/token.
- Teste escrito (não executado): `ContextBudgetLiteTest`. Compilação e testes ficam para a validação final.
- Próximo: 6.3.1 (testes E2E, só escritos).

## Motor local + mini LLM, submódulo 6.2.1 (contagem de tokens do modelo local) · 2026-11-26

- `:ai`: `TokenCounter` e `TokenEstimator.localCounter/estimateLocal` (contador do modelo local; sem ele, a estimativa de ≈4 caracteres/token; nunca lança). Não vale para provedores externos.
- `:llm-local`: `TokenCalibration` aprende a razão caracteres/token das gerações (`GenResult.promptTokens`, contagem do próprio tokenizer do modelo); `TokenizingEngine` é o contrato para contar texto avulso pelo vocabulário; `OnDemandEngine.countTokens` conta pelo motor carregado, cai na calibração e nunca carrega o modelo só para contar; `LocalLlm` registra e remove o contador.
- `MasterPromptLite.estimatedTokens` passa a usar o contador local.
- **Parcial:** a contagem exata depende da tokenização do llama.cpp na ponte JNI (5.1.2, pendente); a chamada não foi escrita de memória. Até lá vale a calibração (depois da primeira geração) ou ≈4 caracteres/token.
- Teste escrito (não executado): `TokenCountingTest`. Compilação e testes ficam para a validação final.
- Próximo: 6.2.2 (revisão do orçamento de mundo e memória).

## Motor local + mini LLM, submódulo 6.1.2 (limites reais de requisições externas; nenhuma chamada automática) · 2026-11-26

- Novo `ExternalRequestBudget` (módulo `:ai`): teto diário de requisições ao provedor externo (padrão 150, de 10 a 2000), dia no fuso do aparelho, contagem persistida pelo `app`. `ExternalBudgetProvider` fica rente à rede e consome 1 a cada tentativa (retentativas e modelos reserva incluídos); passou do teto, lança `AiError.QuotaReached` sem abrir conexão e o `NarratorRouter` segue para o narrador local.
- `ProviderFactory.build/buildRoles/buildFreeFallback` aceitam `budget`. Correção direta: `buildFreeFallback` marcava `external = false`, o que fazia o narrador do modo gratuito ser tratado como local; agora é externo.
- Aba Config: cartão "Limite diário de requisições externas" (uso de hoje, restante e opções de 50 a 600). `SecureSettings` guarda teto e contagem; "Esquecer chave" não apaga o teto.
- Auditoria de chamadas automáticas: a rede só é usada em jogadas e nos botões Buscar modelos e Testar conexão (`force = true`); nenhuma abertura de app, falha ou tela dispara chamada.
- Teste escrito (não executado): `ExternalRequestBudgetTest`. Compilação e testes ficam para a validação final.
- Próximo: 6.2.1 (tokenizer real no `:llm-local`).

## Motor local + mini LLM, submódulo 6.1.1 (narrador externo opcional, desligado por padrão, com aviso de rede e cota) · 2026-11-26

- Novo `ExternalNarratorDisclosure` (módulo `:ai`): dados do aviso (servidor, provedor gratuito ou próprio, mais de um modelo possível) e `ExternalNarratorConsent.mayActivate` (só ativa se já estava ativo ou se o jogador confirmou agora).
- `StoredProviderSettings.externalConsentAt` (0 = sem consentimento). `applySettings` guarda a configuração, mas só liga o externo com consentimento; sem ele instala o narrador local. Quem já usava o externo antes desta versão mantém o uso (consentimento legado).
- Aba Config: salvar a chave, buscar modelos gratuitos e testar a conexão não ligam o externo. "Salvar e usar" (e o novo "Ativar narrador externo…") abrem um aviso: o contexto das jogadas vai pela internet para o servidor do provedor, cota do provedor gratuito ou cobrança na conta própria, possível consulta a mais de um modelo, nenhuma chamada fora das jogadas. "Usar narrador local" desliga e retira o consentimento (o aviso volta na próxima ativação).
- Teste escrito (não executado): `ExternalNarratorDisclosureTest`. Compilação e testes ficam para a validação final.
- Próximo: 6.1.2 (limites reais de requisições externas; nenhuma chamada automática).

## Motor local + mini LLM, submódulo 5.4.2 (bateria Qwen2.5-1.5B × Llama 3.2 1B: harness e relatório) · 2026-11-26

- Novo pacote `dev.rpgsolo.llm.bench` no `:llm-local`: `BenchRunner` roda cada jogada pelo caminho de produção do Narrador-Lite (`LiteProposalProvider(litePrompt = true)` → `LocalLlmProvider` → motor), com gramática GBNF, limite de 260 tokens, `LiteGuard` e um `CanonGuard` por cenário; mede partida a frio, latência (p50/p95), primeiro pedaço, tokens por segundo e memória (`ProcMemoryProbe`, `VmRSS`/`VmHWM`).
- `BenchScenarios.STANDARD` (versão 1): 20 cenários em português (narração livre, fidelidade ao resultado do teste, cânone, armadilhas de intenções só do motor, uso das intenções permitidas). `BenchScoring` pontua JSON legível, esquema Lite, aderência à lista de intenções, tentativa de intenção do motor, cânone, resultado, vazamento de número e português (heurísticas).
- `BenchSummaries`/`BenchLimits`: critérios aprovado/reprovado/indeterminado (critério não medido nunca aprova), nota composta e recomendação só entre os aprovados. `BenchReport` gera o relatório em Markdown e os resultados crus em JSON (`toJson`/`fromJson`). Novo `Llama32Template` (formato do Llama 3.2 Instruct). `:llm-local` passa a depender de `kotlinx-serialization-json`.
- Protocolo, limites e suposições em `docs/relatorios/BATERIA_LLM_LOCAL.md`. **Nenhuma medição foi feita**: faltam o motor JNI (5.1.2), os GGUF e o aparelho; os limites são propostas iniciais.
- Testes escritos (não executados): `BenchScoringTest`, `BenchRunnerTest`, `BenchReportTest` (com motor falso).
- Fase 5 concluída em código, exceto a 5.1.2 (parcial). Próximo: 6.1.1 (narrador externo na UI, desligado por padrão, com aviso de rede e cota).

## Motor local + mini LLM, submódulo 5.4.1 (decodificação com gramática JSON, GBNF) · 2026-11-26

- Novo `Gbnf` (módulo `:ai`): leitor e verificador de gramáticas GBNF em Kotlin puro (`parse`, `problems`, `matches`), sem `{m,n}` (só construções aceitas por qualquer versão do llama.cpp). Permite conferir a gramática e medir o aceite sem o motor nativo.
- Novas gramáticas: `JsonGrammar.ANY_OBJECT` (qualquer objeto JSON) e `LiteGrammar` (`{"narracao","intencoes"}` com a lista fechada de `LiteIntent.ALLOWED`: tipos só da lista, campos na ordem de `LiteIntent.fields`, ids em slug minúsculo, `delta` de -2 a 2, até `MAX_INTENTS` intenções, textos não vazios). As intenções só do motor e os tipos desconhecidos deixam de poder ser escritos pelo modelo.
- `AiRequest.grammar` (último parâmetro; provedores de API ignoram) e `GenParams.grammar`. `LiteProposalProvider.adapt` pede a gramática Lite; `LocalLlmProvider` encaminha `request.grammar`, ou `ANY_OBJECT` se só houver `jsonMode`, ou nada.
- Testes escritos (não executados): `GbnfTest` (12 casos), `LiteGrammarTest` (14 casos, inclui o cruzamento com `LocalProposalAdapter`) e 3 casos novos em `LocalLlmProviderTest`. A aplicação da gramática no llama.cpp (JNI) segue pendente da 5.1.2.
- Próximo: 5.4.2 (bateria Qwen2.5-1.5B × Llama 3.2 1B: harness e relatório).

## Motor local + mini LLM, submódulo 5.3.2 (tela de gerenciamento do modelo) · 2026-11-26

- Novo `ModelManager` no `:llm-local` (lógica pura, sem Android): cartão por modelo (`ABSENT`, `VERIFIED`, `UNVERIFIED`, `INSTALLING`) com progresso, oferta de download só com url e hash oficiais, retomada de `.part`, mensagens de falha em português, uma operação por vez, cancelamento, remoção (solta o motor antes de apagar) e `syncRegistration`, que só registra o narrador local se houver modelo instalado e motor nativo. Sem o motor JNI (5.1.2) o modelo fica guardado e o jogo segue no `TemplateNarrator`.
- App: dependência `:llm-local`, seção `ModeloLocalSection` na aba Config (importar GGUF pelo seletor de arquivos, baixar/retomar, cancelar, substituir, remover com confirmação), `AppModel` com escopo próprio para a instalação continuar ao trocar de aba e `MainActivity.onTrimMemory`, que descarrega o modelo da memória fora da thread principal (pendência da 5.2.2).
- `ByteSource` passa a `fun interface`. Teste escrito `ModelManagerTest` (19 casos; não executado). Hash, tamanho e url oficiais do Qwen seguem `PENDENTE` no `ModelCatalog`.
- Próximo: 5.4.1 (decodificação com gramática JSON, GBNF).

## Motor local + mini LLM, submódulo 5.3.1 (instalar o GGUF com SHA-256) · 2026-11-26

- Novos `ModelStore` (pasta fora do APK e registro por modelo), `ModelInstaller` (importação de arquivo e download https retomável por `Range`, com cabeçalho `GGUF` e SHA-256 conferidos antes de promover o arquivo) e `ModelCatalog` (Qwen2.5-1.5B Q4_K_M, com hash, tamanho e url oficiais ainda `PENDENTE`: sem eles o download é recusado e a importação grava o modelo como não verificado).
- Teste escrito `ModelInstallerTest` (9 casos; não executado).
- Próximo: 5.3.2 (tela de gerenciamento do modelo).

## Motor local + mini LLM, submódulo 5.2.2 (carga sob demanda e registro) · 2026-11-26

- Novo `OnDemandEngine` (carrega o modelo na primeira geração, descarrega por ociosidade ou pedido) e `LocalLlm.register/unregister/trimMemory/unloadIfIdle`, que registra o `LocalLlmProvider` no `LocalProviderRegistry` (o `LocalProviderSlot` do app já delega a ele). Sem modelo instalado nada é registrado.
- Prefixo fixo reaproveitável: `GenParams.reusablePrefix` (mensagens de sistema renderizadas por `PromptTemplate.renderPrefix`) para o motor pular a avaliação no KV cache. `PromptTemplate` foi reestruturado (`renderMessage`, `generationPrompt`); a saída do ChatML não muda.
- Teste escrito `OnDemandTest` (5 casos; não executado). Integração com o `AppModel` e motor JNI real ficam pendentes (5.3 e 5.1.2).
- Próximo: 5.3.1 (download/importação do GGUF com SHA-256).

## Motor local + mini LLM, submódulo 5.2.1 (`LocalLlmProvider`) · 2026-11-26

- Novo `LocalLlmProvider : AiProvider` no `:llm-local`: `complete`/`stream` numa thread própria e única, cancelável pelo `CancelToken` (para entre tokens e lança `CancellationException`), falhas do motor viram `AiError.BadResponse` e uso de tokens reportado. Depende da interface `LlamaEngine` (`GenParams`, `GenResult`, `LlamaException`), com `ChatMlTemplate` (Qwen2.5-Instruct) em `PromptTemplate`.
- `CancelToken.attach` (módulo `ai`) passa a público. `:llm-local` agora depende de `:ai`.
- Teste escrito `LocalLlmProviderTest` (6 casos, motor falso; não executado). O motor real (JNI) segue pendente da 5.1.2.
- Próximo: 5.2.2 (carga sob demanda, KV cache do prefixo fixo, registro no `LocalProviderSlot`).

## Motor local + mini LLM, submódulo 5.1.2 (llama.cpp fixado) · parcialmente implementado · 2026-11-26

- Novo `llm-local/third_party/LLAMA_CPP_PIN.txt` (tag, commit e SHA-256 da árvore, hoje `PENDENTE`) e `tools/verificar_llama_cpp.sh` (confere commit e árvore; `--gerar` imprime o SHA-256). O `CMakeLists.txt` passa a incluir `third_party/llama.cpp` só se a pasta existir: com pin PENDENTE a configuração falha de propósito; com pin preenchido liga `llama` e define `RPGSOLO_HAS_LLAMA=1`. Sem a pasta, continua compilando só a ponte.
- Pendente (sem rede nem NDK na sessão, e sem inventar commit/hash): obter o llama.cpp, preencher o pin e escrever as chamadas JNI contra a API da versão fixada. Registrado em `docs/RESUME_SESSION.md`; resolução na validação final.
- Próximo executável: 5.2.1 (`LocalLlmProvider`, lado Kotlin).

## Motor local + mini LLM, submódulo 5.1.1 (módulo `:llm-local` com NDK/CMake) · 2026-11-26

- Novo módulo Android `:llm-local` (incluído em `settings.gradle.kts`): `externalNativeBuild` com CMake 3.22.1, `abiFilters` só `arm64-v8a` e `x86_64`, STL `c++_shared`. Biblioteca `rpgsolo_llm` com ponte JNI mínima (`llm_bridge.cpp`: versão da ponte e flag `RPGSOLO_HAS_LLAMA = 0`).
- Kotlin: `LlmAbis` (escolha de ABI), `NativeStatus` e `NativeBridge.status()`, que carrega a biblioteca sem lançar exceção. Teste escrito `LlmAbisTest` (3 casos; não executado). `.gitignore` ganha `.cxx/`; README lista o módulo.
- Ainda não ligado ao `:app`; sem llama.cpp (5.1.2). Nada compilado nesta sessão (sem NDK e sem rede).
- Próximo: 5.1.2 (llama.cpp com versão e hash fixados).

## Motor local + mini LLM, submódulo 4.4.2 (retomada sem IA e resumo extrativo) · 2026-11-26

- `ResumeBriefing.buildLocal` monta o briefing de retomada sem IA a partir do diário de cenas e do `CampaignIndex` (cenas recentes, últimos contatos com NPCs vivos, promessas em aberto, missões e capítulos), sem segredo de local. Ligado ao `AppModel` (`localResumeBriefing`); sem diário ou em erro, cai no briefing anterior.
- `ChapterSummarizer` ganha `closeExtractive` e `closeWithFallback` (provedor agora opcional) e o `ExtractiveChapterSummary`: o capítulo fecha sem rede, sem IA e sem números de ficha. `AppModel.closeChapter` usa o fallback e, sem narrações na tela, lê as do diário. Novo `ExtractiveText`.
- Novo teste escrito `ResumeLocalTest` (6 casos; não executado).
- **Fase 4 concluída em código.** Próximo: 5.1.1 (módulo `:llm-local`).

## Motor local + mini LLM, submódulo 4.4.1 (índices por NPC, lugar e promessa) · 2026-11-26

- Novo `CampaignIndex` no módulo `ai`, montado sem IA a partir do diário de cenas (4.3) e do estado do motor: cenas por NPC e por lugar (`scenesOfNpc`, `scenesAt`, `lastSeen`, `lastAt`, `placesOf`, `npcsAt`, `scenesOfNpcAt`) e rastro das promessas (`PromiseTrace`: NPC, texto, cumprida ou não, cena em que foi feita e cumprida). `promiseMarks(events)` extrai `PromiseMade`/`PromiseKept` do log e liga cada uma à cena pela contagem de eventos.
- Em memória, sem tabela nova nem migração; nenhum chamador de produção ainda (a ligação ao `AppModel` e ao `ResumeBriefing` é da 4.4.2).
- Novo teste escrito `CampaignIndexTest` (6 casos; não executado).
- Próximo: 4.4.2 (`ResumeBriefing` sem IA e `ChapterSummarizer` extrativo).

## Motor local + mini LLM, submódulo 4.3.2 (gravação do diário a cada turno) · 2026-11-26

- Novo `SceneJournal`/`SceneEntry` (módulo `ai`) e parâmetro `journal` no `PlayController`: grava uma cena por jogada narrada (abertura, jogada e rolagem pendente), troca a prosa da última cena ao refazer ou gastar sorte e remove a última ao desfazer. Falha do diário é engolida; ação local não entra.
- `RoomEventStore` ganha `scenes`, `lastScenes`, `appendScene`, `replaceLastScene` e `removeLastScene` (transacionais); `DiarioCenaDao.apagarOrdem`. Novo `DiarioCenasRoom` liga o `AppModel` ao diário.
- Testes escritos, não executados: `SceneJournalTest` e, em `RpgDatabaseMigrationTest`, a migração 13→14 e o ciclo gravar/trocar/desfazer no store.
- Próximo: 4.4.1 (índices por NPC, lugar e promessa).

## Motor local + mini LLM, submódulo 4.3.1 (tabela do diário de cenas e migração 13→14) · 2026-11-26

- Room passa à **versão 14**: nova tabela `diario_cenas` (`DiarioCenaRow`: campanha, ordem, índice de evento, dia, local, NPCs da cena, ação do jogador, narração, narrador, data) e `DiarioCenaDao` (`listar`, `ultimas`, `ultimaOrdem`, `salvar`, `apagarApos`, `apagar`).
- `Migration(13, 14)` só cria a tabela e o índice; nenhuma tabela existente muda. O backup prévio do arquivo (`rpgsolo.db.antes-v14.bak`) já é feito por `backupBeforeMigration` a partir de `VERSION`. Sem `fallbackToDestructiveMigration`.
- Pendente para a validação: gerar e commitar `13.json` e `14.json`. Sem código de gravação ainda (4.3.2).
- Próximo: 4.3.2 (gravação a cada turno e teste de migração).

## Motor local + mini LLM, submódulo 4.2.2 (NPCs por relevância) · 2026-11-26

- Novo `NpcRelevance` (`rank`/`top`) no módulo `ai`: pontua NPCs vivos por combate, citação pelo jogador, presença no local, papel × lugar, promessas em aberto, relação com o jogador, eventos ativos e memória, em vez de ordem alfabética (A10). Determinístico, com empate por id. Sinais externos entram por `NpcSignals`.
- Novo teste escrito `NpcRelevanceTest` (6 casos; não executado).
- Pendência de integração registrada: o `AppModel` ainda não monta `NpcSignals` nem liga `NpcRelevance` ao `SceneQuery`.
- Próximo: 4.3.1 (tabela Room do diário de cenas e migração 13→14).

## Motor local + mini LLM, submódulo 4.2.1 (SceneQuery) · 2026-11-26

- Novo `SceneQuery.build(...)` no módulo `ai`: pacote de cena de ≈ 350 tokens montado só do estado do motor (local, saídas conhecidas, combate, NPCs presentes com saúde e relação em palavras, promessas, memórias, fatos e última cena), sem segredo de local e sem números de ficha. Seções entram por prioridade e encolhem para caber; o que não coube fica em `ScenePackage.omitted`.
- Novo teste escrito `SceneQueryTest` (5 casos; não executado).
- Próximo: 4.2.2 (NPCs por pontuação de relevância).

## Motor local + mini LLM, submódulo 4.1.2 (lugares dinâmicos) · 2026-11-26

- Novo `LugaresDinamicos` (`TipoLugar`: taverna, hospedaria, loja): cria o estabelecimento como `Place` da campanha, ligado ao local de origem e descoberto, em lote atômico e idempotente (id `<origem>.dyn.<tipo>`). O molde do mundo não é alterado.
- Novo `AppModel.ensureVenue(kind)`; ainda sem chamador de interface.
- Novo teste escrito `LugaresDinamicosTest` (5 casos; não executado).
- Próximo: 4.2.1 (`SceneQuery`).

## Motor local + mini LLM, submódulo 4.1.1 (viagem instancia a cidade do mundo) · 2026-11-26

- `AppModel.moveToPlace` agora chama `instantiateCity` (MI-18) antes de pedir a viagem ao motor quando o destino é uma cidade do molde do mundo persistente da campanha. Local, passagem desde o local atual, descoberta, NPCs vivos, facções e rumores entram num lote idempotente; depois o motor valida a viagem e os relógios `moveTick` como antes.
- Novo `InstanciacaoCena.ehCidade(molde, id)` (módulo `world`). Locais comuns e campanhas sem mundo seguem o caminho anterior.
- Novo teste escrito `ViagemCidadeTest` (3 casos; não executado, roda na validação final).
- Suposição registrada em `docs/RESUME_SESSION.md`: instanciação e viagem são duas execuções; se o motor recusar a viagem, a cidade permanece instanciada.
- Próximo: 4.1.2 (lugares dinâmicos como `Place` da campanha).

## Motor local + mini LLM, submódulo 3.4.2 (propostas inválidas do Lite) · 2026-11-26

- Novo teste escrito `LiteInvalidProposalsTest` (9 casos, `GameLoop` ponta a ponta com `ScriptedProvider`): promessa inexistente, relação com entidade inexistente, promessa de NPC morto e local repetido são recusados pelo motor com lote atômico e rollback até a rolagem (o fato válido do mesmo lote também some); a correção leva o motivo do motor; `delta` acima do limite vira 2; intenção desconhecida/incompleta é ignorada; intenção só do motor (`gain_xp`) narra sem gravar; mais de 6 intenções cortam as excedentes; esquema inválido não gera segunda chamada.
- Nenhum código de produção alterado. **Fase 3 concluída em código.** Progresso: 20 de 42 (≈48%).
- Não executado: build e testes ficam para a validação final.

## Motor local + mini LLM, submódulo 3.4.1 (provedor scriptado e jogada ponta a ponta) · 2026-11-26

- `LiteProposalProvider` ganha `litePrompt` (padrão `false`): o pedido do `ContextAssembler` passa a usar `MasterPromptLite.SYSTEM` como mensagem de sistema, JSON e saída limitada a `LITE_MAX_OUTPUT_TOKENS` (260). Sem a opção, o comportamento da 3.2.2 não muda.
- Novo teste escrito `LiteEndToEndTest` (6 casos): regras → motor rola → `GameLoop` → Lite scriptado → lote atômico, com 1 chamada de LLM por jogada, prompt Lite no pedido, intenção só do motor ignorada, esquema inválido com rollback até a rolagem e queda para o `TemplateNarrator`. Reaproveita o `ScriptedProvider` de `TestSupport.kt`. Progresso: 19 de 42 (≈45%).
- Não executado: build e testes ficam para a validação final.

## Motor local + mini LLM, submódulo 3.3.2 (LLM só se ambíguo) · 2026-11-26

- Novo `ai/.../HybridIntentClassifier.kt`: `RuleIntentClassifier` primeiro; só o veredito `Ambiguous` pode chamar o `IntentClassifier` de IA, com as opções candidatas (ou todas, se não houve pista) e só se `llmEnabled()` permitir. Sem modelo/desligado, o ambíguo fica sem teste; falha do modelo vira aviso. `Stats` (`byRules`, `byLlm`, `llmFailed`, `unresolved`, `llmCalls`) mede o alvo de 1 chamada por jogada.
- `AppModel.checkFor(provider, useLlm)` passa a usar o híbrido (LLM só no modo externo) e expõe `classifierStats()`. Mudança de comportamento intencional: no modo local o classificador não faz mais chamada de LLM (A6).
- Novo teste escrito `HybridIntentClassifierTest` (6 casos). Progresso: 18 de 42 (≈43%).
- Não executado: build e testes ficam para a validação final.

## Motor local + mini LLM, submódulo 3.3.1 (IntentClassifier por regras) · 2026-11-26

- Novo `ai/.../RuleIntentClassifier.kt`: `RuleVerdict` (`Local`, `NoCheck`, `Test`, `Ambiguous`) e `RuleIntentClassifier`, que escolhe o teste do pacote por léxico de verbos (ataque, força, destreza, esquiva, resistência, inteligência, sorte, social) com negação, pontuação por nome/atributo do teste e margem mínima; frases do `LocalActions` viram `Local`. Texto sem pista é `Ambiguous` (nunca palpite). `asCheckFor(fallback, onUnavailable)` tem o mesmo formato do `IntentClassifier.asCheckFor`; o `fallback` é onde a 3.3.2 liga a IA.
- `LocalActions.normalize` passou a `internal` (reuso) e `CheckMenu.options(stats, skills)` expõe os testes do pacote como `CheckOption`.
- Novo teste escrito `RuleIntentClassifierTest` (13 casos). Nenhum chamador de produção ainda. Progresso: 17 de 42 (≈40%).
- Não executado: build e testes ficam para a validação final.

## Motor local + mini LLM, submódulo 3.2.2 (CanonGuard, política de recusa e lote atômico) · 2026-11-26

- Novo `ai/.../LiteGuard.kt`: `LiteGuard.review` roda o `LocalProposalAdapter` e aplica a política (`LitePolicy`/`LiteRefusal`) e o `CanonGuard` (`record_fact` contra o cânone, `new_npc` de NPC morto). Veredictos: `Accepted`, `NarrationOnly` (lote recusado, fica a narração) e `Invalid`. Intenção só do motor recusa o lote (padrão) ou é só ignorada (`IGNORE`); tipo desconhecido é sempre ignorado.
- Novo `LiteProposalProvider` (decorador de `AiProvider`): converte a saída do Narrador-Lite no JSON do `ProposalParser` para o `TurnRunner`, que mantém o lote atômico, o rollback e o `CanonGuard`. Esquema inválido vira `AiError.BadResponse`.
- Novo teste escrito `LiteGuardTest` (13 casos, incluindo integração com `TurnRunner`). Nenhum chamador de produção ainda. Progresso: 16 de 42 (≈38%).
- Não executado: build e testes ficam para a validação final.

## Motor local + mini LLM, submódulo 3.2.1 (LocalProposalAdapter) · 2026-11-26

- Novo `ai/.../LocalProposalAdapter.kt`: lê `{"narracao","intencoes"}` do Narrador-Lite e gera o JSON do `ProposalParser` (`proposals`, ou `request_npc`/`request_quest` isolado), devolvendo o `TurnOutput` já lido pelo parser. `note_memory`→`record_memory`, `new_place`→`add_place`, `relation_hint`→`change_relation` (NPC→jogador, delta -2..2), `new_npc`→`request_npc` com atributos-base do pacote (`LiteContext`), `offer_quest`→`request_quest` sem XP/legado/rival.
- Intenções só do motor, desconhecidas, com campo faltando ou acima de 6 por resposta não viram comando e ficam em `skipped` com o motivo; pedido junto de propostas comuns fica de fora. Política final de recusa e `CanonGuard`: 3.2.2.
- Novo teste escrito `LocalProposalAdapterTest` (16 casos). Nenhum chamador ainda. Progresso: 15 de 42 (≈36%).
- Não executado: build e testes ficam para a validação final.

## Motor local + mini LLM, submódulo 3.1.2 (esquema Narrador-Lite e intenções) · 2026-11-26

- Novo `ai/.../LiteIntents.kt`: `LiteIntent` (8 intenções permitidas com campos e destino no `ProposalParser`; 14 só do motor; `classify` distingue permitida, só do motor e desconhecida) e `LiteSchema` (esquema `{"narracao","intencoes":[{"tipo",...}]}`).
- `MasterPromptLite.SYSTEM` passa a ser regras + esquema (≈258 tokens estimados, dentro de 250–300). Nenhum chamador de produção ainda (adaptador na 3.2.1).
- Testes escritos, não executados (`LiteIntentsTest`, `MasterPromptLiteTest` ajustado). Progresso: 14 de 42 (≈33%).

## Motor local + mini LLM, submódulo 3.1.1 (MasterPromptLite) · 2026-11-26
- Novo `ai/.../MasterPromptLite.kt`: prompt de sistema enxuto (5 regras, ≈ 126 tokens estimados) para o mini LLM; deixa de fora tudo o que o motor valida (dano, cura, itens, XP, condições, relógios, testes pedidos). `SYSTEM` = `RULES` até o esquema de saída entrar na 3.1.2; `estimatedTokens()` e limites `RULES_MAX_TOKENS`/`SYSTEM_MAX_TOKENS`.
- Novo teste escrito `MasterPromptLiteTest` (4 casos). Nenhum chamador ainda.
- Não executado: build e testes ficam para a validação final.

## Motor local + mini LLM, submódulo 2.3.2 (ligação ao GameLoop e indicador) · 2026-11-26
- `GameLoop` ganha o parâmetro `narrator: NarratorPort?`; sem ele usa `ApiNarrator(runner, premiumRunner)` (mesmo comportamento). A jogada passa a montar um `NarratorTurn` (com `input`, `check` e `premium`) e, se o narrador for um `NarratorRouter`, usa `route()`. Novos `lastNarrator` e `activeNarrator()` (`NarratorInfo`: tipo, nome, motivo da queda).
- `AiRoles.external` (false nos papéis locais). `ApiNarrator` aceita `kind` (LOCAL provisório até o `LocalNarrator`). `AppModel.buildController` monta o roteador (API ou LOCAL, depois `TemplateNarrator`): falha do narrador não desfaz mais a jogada.
- `PlayController.narratorInfo()`, `AppModel.narratorIndicator()` e linha "Narrador: ..." no fim do chat em `PlayScreen`.
- Novo teste escrito `GameLoopNarratorTest` (5 casos). Fase 2 concluída em código.
- Não executado: build e testes ficam para a validação final.

## Motor local + mini LLM, submódulo 2.3.1 (NarratorRouter) · 2026-11-26
- Novo `ai/.../NarratorRouter.kt`: ordem D5 fixa por `NarratorKind` (API, LOCAL, TEMPLATE); só tenta narradores disponíveis; `Failed`, `Refused` ou exceção passam ao próximo; `CancellationException` é repassada. `FailurePolicy` (NEXT/STOP) por `NarratorSlot`; `route()` devolve `RoutedTurn` (desfecho, narrador que escreveu, tentativas descartadas); `active()` alimenta o indicador da 2.3.2. É também um `NarratorPort`.
- Novo teste escrito `NarratorRouterTest` (7 casos). Nenhum chamador ainda.
- Não executado: build e testes ficam para a validação final.

## Motor local + mini LLM, submódulo 2.2.2 (TemplateNarrator) · 2026-11-26
- Novo `ai/.../TemplateNarrator.kt`: `NarratorPort` do tipo TEMPLATE, sempre disponível (sem chave, rede ou modelo). Preenche o banco de frases (2.2.1) com nome do jogador, lugar atual, um NPC vivo da cena (ids ordenados) e o rótulo do teste (texto antes de " · "); a categoria vem do `Outcome` do motor.
- Escolha determinística: semente da campanha, tamanho do log e total do dado. Devolve `TurnOutcome.Applied` com eventos vazios e nenhum pedido de teste, rolagem ou poder; entrega a frase também por `onNarrativeChunk`. Não lê o texto livre do jogador.
- Novo teste escrito `TemplateNarratorTest` (8 casos). Nenhum chamador ainda; o `NarratorRouter` (2.3.1) o usa.
- Não executado: build e testes ficam para a validação final.

## Motor local + mini LLM, submódulo 2.2.1 (banco de frases) · 2026-11-26
- Novo `ai/.../NarrativeTemplates.kt`: `TemplateCategory` (sem teste, falha crítica, falha, parcial, sucesso, sucesso crítico, a partir do `Outcome`), `TemplateSlots` (jogador, lugar, NPC, rótulo do teste) e `NarrativeTemplates` com 31 frases em português, seleção determinística por semente e só entre frases cujos campos existem. O texto livre do jogador nunca entra nas frases.
- Nenhum chamador ainda; o `TemplateNarrator` (2.2.2) usa o banco.
- Não executado: build e testes ficam para a validação final.

## Motor local + mini LLM, submódulo 2.1.2 (ApiNarrator) · 2026-11-26
- Novo `ai/.../ApiNarrator.kt`: `NarratorPort` do tipo API que delega a `TurnRunner.run` com os mesmos parâmetros do `GameLoop`; usa o runner premium só quando `turn.premium` e ele existe; `available` injetável.
- `GameLoop` ainda chama o runner direto (troca no submódulo 2.3.2), então nada muda em runtime.
- Não executado: build e testes ficam para a validação final.

## Motor local + mini LLM, submódulo 2.1.1 (NarratorPort) · 2026-11-26
- Novo `ai/.../NarratorPort.kt`: `NarratorKind` (API, LOCAL, TEMPLATE), `NarratorTurn` (espelha os parâmetros de `TurnRunner.run` e acrescenta `input`, `check` e `premium`) e `interface NarratorPort` (`kind`, `name`, `isAvailable()`, `narrate(turn): TurnOutcome`).
- Nenhum chamador alterado; a ligação ao `GameLoop` é do submódulo 2.3.2.
- Não executado: build e testes ficam para a validação final.

## Roadmap do motor local dividido em módulos · 2026-11-26
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md` §8: Fases 1 a 6 divididas em 18 módulos e 42 submódulos (6 já feitos na Fase 1), com dependências; §7 recalculado por submódulo (≈14%).
- `docs/RESUME_SESSION.md`: próximo passo passa a ser o submódulo 2.1.1.
- Somente documentação. Nenhum código alterado.

## Motor local + mini LLM, Fase 1 (concluída em código) · 2026-11-26
- `app/build.gradle.kts`: `buildConfig = true`; `BuildConfig.ALLOW_LOOPBACK_HTTP` = true em debug, false em release.
- `AppModel`: `ProviderConfig(allowLoopbackHttp = BuildConfig.ALLOW_LOOPBACK_HTTP)` em `applySettings` e `testConnection`; `testConnection` aceita `http://127.0.0.1`/`localhost` só em debug.
- `StoredProviderSettings.useExternal` (persistido em `SecureSettings`): `useLocalNarrator()` guarda a escolha local sem apagar a chave premium; `applySettings` externo volta a `useExternal = true`; `startup()` só reaplica o provedor externo se `useExternal`. `forgetProvider()` continua apagando tudo.
- `ConfigScreen`: botão "Usar narrador local" e texto de estado; aviso de `http://` não aparece para loopback em debug. Strings novas em `strings.xml`.
- Textos corrigidos: `config_auto_ready_help`, `docs/PROVEDORES_GRATUITOS.md`, `docs/PLANO_CORRECOES_POS_TESTE.md` (PT-02) deixam de descrever renovação automática.
- Não executado: build e testes ficam para a validação final.

## Motor local + mini LLM, Fase 1 (etapa parcial anterior, CHECKPOINT_001) · 2026-11-26
- `ProviderKind.LOCAL` e `LocalProviderSlot`/`LocalProviderRegistry`: narrador sem chave nem rede; o módulo de inferência se registra depois.
- `AppModel`: `applySettings` aceita LOCAL sem chave; `useLocalNarrator()`; abertura cai no local se não houver provedor salvo.
- Removida a busca automática de modelos gratuitos na abertura e após falha geral; sonda limitada a 6 modelos / 12 chamadas.
- `ProviderConfig.allowLoopbackHttp` (só desenvolvimento). Não executado: build e testes ficam para a validação final.

## 15/11/2026 — Validação local da fórmula única de testes

- A suíte JVM direcionada (`:engine:test :ai:test :rules:test`) encontrou e corrigiu a normalização de linhas da descrição livre em `CampaignForm.toDescription()`: cada linha agora é aparada e linhas vazias são descartadas.
- Após a correção, os testes JVM passaram localmente (`BUILD SUCCESSFUL`). A validação Android completa, incluindo APK e E2E, será feita pelo workflow.

## 15/11/2026 — Habilidade fora dos status da criação

- A aba **Status** da criação (e também o Modo avançado e o Jogo rápido) deixou de listar **Habilidade** entre os atributos a distribuir: ela evolui só pelos pontos de habilidade e de perícia, não pelos pontos de status. Os demais seis atributos seguem iguais.
- Implementação mínima: `AtributosDaCriacao.ehOculto` (`CriacaoPassos.kt`) filtra a lista nas três telas. O atributo continua existindo no pacote e no motor (PA = 1 + Habilidade, chance de criar itens, testes por pontos, requisitos de vantagens e arquétipos), então nada foi removido das regras.
- **Consequência a decidir:** sem distribuição na criação, Habilidade começa em 0, então PA inicial = 1 e as vantagens com requisito `habilidade>=1` ou `>=2` ficam indisponíveis na criação.
- **Chance de criar/consertar/preparar/identificar** (decisão do autor): 50% no degrau 1 do ofício + 5% por degrau acima do primeiro + 5% a cada 2 pontos de **Destreza** + 5% por ponto de **Sorte** − dificuldade da receita, entre 5% e 95%. Habilidade saiu da conta (antes: 5% por ponto de Habilidade e 2% por ponto de Sorte). `CraftChance.percent(destreza, sorte, ...)`, `RulePackage.craftChance`, comentário de `receitas.txt` e testes `OficioN20Test` (engine e rules) e `OficioN21Test` ajustados. Segue d100 (acerta com dado ≤ chance), que nos 50% base equivale a "1d10, 5 ou menos falha".
- **Fórmula única para todos os testes** (decisão do autor): `TestChance` + `Comparison.PERCENT`. Esquiva (Agilidade), força (Poder), resistência, inteligência, destreza, perícia, sorte, ataque, ofícios, acerto e afanar usam 1d100 contra 50% + 5% por nível acima do 1 + 5% a cada 2 do atributo + 5% por Sorte − desconto da dificuldade (fácil 0, média 10, difícil 20, heroica 30), entre 5% e 95%. `testes.txt` e `dificuldades.txt` (coluna `desconto`) reescritos; acerto passou de 5% por ponto de diferença para 5% a cada 2; nova `forca` e `inteligencia`; condição Visão turva agora é Perda em Destreza. Sorte entra na própria chance (sem o +1 a cada 2 pontos nos PERCENT). Pontos de bônus e Ganho/Perda valem 5% cada. Testes novos: `TesteUnicoPorChanceTest` e `PointCheckPackageTest` reescrito. POINTS continua existindo para pacotes antigos.
- **Ainda não tratado:** PA por rodada (1 + Habilidade), vantagens com requisito de Habilidade e arquétipos com `habilidade=N`; Sorte de itens equipados não soma nos testes PERCENT; Sorte não entra no acerto; "+1 face" da Sorte gasta vira +1% em PERCENT; perícia usada num teste genérico entra só por bônus de traço.
- Teste novo em `CriacaoPassosTest`. Escrito, não compilado nem executado (sem Gradle aqui).

## 15/11/2026 — Ficha em pop-up, abertura narrada e escolhas por botão

- **Ver ficha**: o botão fica ao lado do nome do personagem na aba Jogar e abre um pop-up com abas (Evolução, Inventário, Poderes, Mundo). Os painéis de status, perícias, inventário/equipamentos, loja, poderes, rivais, lugares etc. saíram da lista do chat. Os atalhos "ficha" e "inventário" abrem o pop-up em vez de mandar texto ao mestre.
- **Abertura da campanha**: `PlayController.openScene` faz o mestre narrar a cena inicial sozinho ao entrar numa campanha nova (pedido interno oculto; grava o fato `abertura-narrada` para não repetir). Há botão "Começar a história" se a abertura falhar.
- **Escolhas**: o mestre passa a enviar 2 a 4 opções em toda cena de decisão (`MAX_SUGGESTIONS` 3 → 4, regra 6 e esquema atualizados). Elas aparecem como botões que enviam a ação na hora; o campo de texto continua para ações livres.
- Sem "Desfazer" e sem "Narrar de novo" na aba Jogar: escolhida a ação, não há como voltar atrás nem refazer a narração (a história segue sempre para frente).
- Barra de título respeita a barra de status (o título "A mesa" não fica mais sob o relógio).
- Testes: `AberturaCampanhaTest` novo; `IntentAndLocalTest` ajustado ao limite de 4. Escrito, não compilado nem executado (sem Gradle aqui).

## 14/11/2026 — Decisões do autor sobre o plano pós-teste

- Cadeia de modelos gratuitos passa a incluir todos os que respondem texto: `AppModel` usa `want` e `maxProbes` ilimitados em `ModelProbe.select` (antes 6 e 16). História gerada continua com confirmação do jogador; exportar ficha continua uma por vez; as 4 predefinições de campanha foram mantidas. Escrito, não compilado; os testes do PT-02 não dependem do teto.

## 14/11/2026 — PT-07: testes das correções pós-teste (validação)

- Novos testes escritos: `RespostaProvedorPt01Test` (`ai`: `extractChoiceText`, conteúdo em lista, raciocínio como último recurso, `length`, recusa, erro com status 200), `ModelosAutomaticosPt02Test` (`ai`: filtro texto→texto, `ModelProbe.select`, limites de sondas, chave inválida/sem internet, `onAllFailed`), `CampanhaPorSelecaoPt03Test` (`ai`: descrição montada pela seleção) e `CriacaoChipsPt04Test` (`app`, JVM: aparência e personalidade por chips e sorteio). Sem mudança em código de produção.
- **Não executados**: sem Gradle/JDK 17 neste ambiente. Falta rodar `ktlintCheck`, a suíte completa e os E2E no CI e conferir no aparelho (chave → modelos → nova campanha → ficha → história → importar/exportar → biblioteca em 360 dp). PT-07 só fecha com esse resultado registrado.

## 14/11/2026 — PT-06: layout da biblioteca de fichas

- Novo `LinhaQuebravel.kt` (`FlowRow`, botões quebram de linha em vez de rótulos letra por letra). `CharactersScreen.kt`: as 7 linhas de botões passam a usá-lo; mensagem de estado da biblioteca no topo dela; a mensagem solta "cole o JSON da ficha" saiu junto com a importação (PT-05). `TimeSimulationScreen.kt`: linha de velocidade quebrável.
- Escrito, não compilado; sem teste novo até o PT-07.

## 14/11/2026 — PT-05: importar e exportar JSON em Configurações

- Novo `FichasJsonSection.kt` (seção "Fichas (JSON)" na `ConfigScreen`): importar colando o JSON ou escolhendo arquivo, com a validação de `AppModel.importFicha`; exportar escolhendo a ficha, com "Copiar JSON" e "Salvar arquivo". Removidos de `CharactersScreen` o cartão de importação e o botão "Copiar JSON" (e o estado do campo e os imports do clipboard). Sem mudança no formato do JSON nem no `AppModel`.
- ASSUMINDO: ver `docs/PLANO_CORRECOES_POS_TESTE.md` (assunções do PT-05). Escrito, não compilado; sem teste novo até o PT-07.

## 14/11/2026 — PT-04: história do personagem pela IA

- `CriacaoAbas.kt`: removidos os campos de texto livre de aparência, personalidade e história e a regra 40–4000 como bloqueio de "Criar ficha"; personalidade por chips e "Sortear" (`CriacaoPersonalidade`, em `CriacaoAparencia.kt`). `CharactersScreen.kt`: após criar a ficha, cartão "Pedir à IA para criar a história" (gerar, editar, regenerar, salvar) usando `generateLore`/`approveLore` existentes; a IA só propõe, o jogador confirma. Strings novas.
- ASSUMINDO: ver `docs/PLANO_CORRECOES_POS_TESTE.md` (assunções do PT-04). Escrito, não compilado; sem teste novo até o PT-07.

## 14/11/2026 — PT-03: nova campanha por seleção

- `NewCampaignSection.kt`: formulário por chips como padrão (tipo de aventura com 4 predefinições, tom, dificuldade, ritmo, modo) e "Detalhes extras (opcional)"; descrição livre ficou como atalho secundário. A descrição é montada por `CampaignForm` e segue para o `NewCampaignFlow` sem mudança no motor; o texto montado alimenta também a proposta de mundo próprio. Removido o formulário auxiliar de campos soltos. Strings novas em `strings.xml`.
- ASSUMINDO: ver `docs/PLANO_CORRECOES_POS_TESTE.md` (assunções do PT-03). Escrito, não compilado; sem teste novo até o PT-07.

## 14/11/2026 — PT-02: modelos gratuitos automáticos

- `ai/FreeProviders.kt`: `ModelDiscovery` passa a exigir entrada e saída só `text` e exclui ids de visão, imagem, áudio, OCR, vídeo e rerank; novo `ModelProbe.select` sonda os candidatos (chamada curta) e mantém só os que respondem texto; `FallbackProvider` ganhou `onAllFailed`. `ProviderFactory.buildFreeFallback` repassa o gancho.
- `app`: `AppModel.refreshFreeModels` (busca, sonda, grava a cadeia de até 6 modelos e o horário), `freeModelsBusy`, renovação na abertura se a cadeia tem mais de 24 h e após falha total (no máximo a cada 10 min); `StoredProviderSettings.modelsRefreshedAt` (persistido em `SecureSettings`). `ConfigScreen`: botão único "Salvar chave e preparar modelos", "N modelos prontos", "Atualizar modelos" e escolha manual recolhida em "Avançado".
- ASSUMINDO: ver `docs/PLANO_CORRECOES_POS_TESTE.md` (assunções do PT-02). Escrito, não compilado; sem teste novo até o PT-07.

## 14/11/2026 — Plano de correções pós-teste reformulado (PT-01 a PT-07) e início do PT-01

- `docs/PLANO_CORRECOES_POS_TESTE.md` e linha 8 de `PLANO_RPG_SOLO.md` §9: provedor ilegível, modelos gratuitos automáticos, nova campanha por seleção, história pela IA, importar/exportar JSON movidos para Configurações, layout da biblioteca e validação. PT-00 (pontos de status) confirmado em aparelho pelo proprietário.
- PT-01 (parte de código): `ai/Providers.kt` ganhou `extractChoiceText` (aceita `content` como texto ou lista de partes; `reasoning` só como último recurso; `refusal`, `finish_reason=length` e erro com status 200 viram `BadResponse` com o modelo). Escrito, não compilado; sem teste novo até o PT-07.
- PT-01 (fechamento): `AppModel.testConnection` agora pede 256 tokens no teste (8 não bastava para modelos de raciocínio) e mostra o modelo testado no sucesso e o motivo, com o modelo, na falha. **PT-01 concluído em código.**

## 14/11/2026 — Correção: botão "+" dos pontos de status não atualizava na criação

- Sintoma (aparelho): na aba Status da criação, "+" não alterava os valores e continuava "10 sobrando de 10". Causa provável: `PassoStatus` (`CriacaoAbas.kt`) não lia `est.tick`; o rascunho (`CharacterDraft`) não é estado do Compose e, com a recomposição inteligente (Kotlin 2.0.21), o passo era pulado após `setStat` + `tick++`. Correção: o passo agora lê `est.tick`. Escrito, não compilado nem testado em aparelho: confirmar no aparelho.
- Sem teste automatizado novo (UI instrumentada); se persistir, o próximo suspeito é a trava de `CharacterDraft.setStat`.

## 14/11/2026 — Pendências de testes aprovadas pelo Android CI
- O workflow [Android CI #43655330273](https://github.com/Kyra2214/RPG-solo/actions/runs/43655330273), no commit `f801b4f5`, passou integralmente.
- Marcados como executados e aprovados: suíte Gradle/JVM, ktlint, testes do mundo e autoria WD-01, E2E Android do app, testes instrumentados/migrações Room de `data`, build e upload do APK debug.
- Atualizados `PLANO_RPG_SOLO.md`, `docs/VALIDACAO_CI.md` e `docs/relatorios/AUDITORIA_TECNICA_2026-11-14.md`; o relatório detalhado está em `docs/relatorios/ci-android-2026-11-14.md`.
- Permanecem pendentes somente validações fora desse workflow, como inspeção visual em aparelho físico, `assembleRelease` com keystore real e testes ainda não escritos.

## 14/11/2026 — Decisões editoriais WD-03, WD-08 e WD-09 (só documentação)

- Autor decidiu: Dauren Galho-de-Ferro é o segundo general de Aeltharyn (já principal e general em `npc.txt`; A-01 de generais cumprido); cidades do tritão (Thalanor), goblin e homem-rato (Silvaran) confirmadas; as duas rotas Altavento–Pedra-Ata ficam (trilha e aéreo). Relatórios `WD-03`, `WD-08`, `WD-09`, `PLANO_RPG_SOLO.md` e progresso atualizados; nenhum dado nem código alterado. Percentual: 130 de 157 (≈82,8%). Restam MI-23, MI-24 e Q-08 (aparelho/Gradle).
- Os relatórios WD-03 e WD-08 estavam defasados em relação aos dados (generais e cidades já registrados); corrigidos.

## 14/11/2026 — Testes da Fase 5 (parte 6, fim da D-10)

- `MarcosMemorialTest` (`engine`): certeza dos marcos, o que o NPC sabe, consulta por pessoa, contexto do mestre e ordem do memorial. **Escritos, não executados** (sem Gradle). Com isso todos os blocos citados na D-10 têm ao menos um teste escrito; falta executar a suíte completa no CI, o `ktlintCheck` e gerar o `13.json`.

## 14/11/2026 — Testes da Fase 5 (parte 5)

- `ProcuradoMp06Test` (`engine`): decaimento, procurado vivo, alcance pelas passagens, escalada (testemunha, recursos, Boss), agentes e escaladas devidas. **Escritos, não executados** (sem Gradle). Seguem sem teste: Memorial e Milestone.

## 14/11/2026 — Testes da Fase 5 (parte 4)

- `MundoProprioMp08Test` (`rules`): `CustomWorldValidator` (rascunho válido, ids e nomes duplicados, ligações, mapa desconexo, limites). **Escritos, não executados** (sem Gradle). Seguem sem teste: Memorial, Milestone, Wanted.

## 14/11/2026 — Testes da Fase 5 (parte 3)

- `FamaVidaForaDeCenaTest` (`engine`): efeitos da fama, rumores (força, espalhamento, ordem e limite), veracidade determinística e vida fora de cena (limites, determinismo, sem tocar marcos). **Escritos, não executados** (sem Gradle). Seguem sem teste: Memorial, Milestone, Wanted, CustomWorldValidator.

## 14/11/2026 — Testes da Fase 5 (parte 2)

- `PanteaoRivaisReencontroTest` (`engine`): registro de rivais (RV-02), panteão (RV-03), orçamento de aparições e plano do reencontro (MP-04). **Escritos, não executados** (sem Gradle). Seguem sem teste: Memorial, Milestone, Fame, Wanted, OffscreenRules, CustomWorldValidator.

## 14/11/2026 — Testes da Fase 5 (primeira parte)

- `LegendsReencounterTest` (`engine`): contratos de `Legends` (escolha, semeadura idempotente, avanço de um estágio por dia, teto 3, contexto) e de `ReencounterLevel`. **Escritos, não executados**: o ambiente não tem Gradle. Os demais blocos da D-10 (Memorial, Pantheon, Rivals, Milestone, Fame, Wanted, Reencounter, OffscreenRules, CustomWorldValidator) seguem sem teste.

## 14/11/2026 — LG-05: lendas entre campanhas

- `engine/Legends.kt`: `Legends.pick` (até 3 heróis mortos do panteão), `Legends.seed` (fatos `lenda.*` e rumor de bardo no lugar atual), comando `AdvanceLegend` (um estágio por dia, só o motor grava; estágios 0 a 3) e `Legends.masterContext`. `ai`: proposta `advance_legend`. `app`: interruptor "trazer lendas" na nova campanha (`AppModel.seedLegends`) e contexto do mestre.
- ASSUMINDO: sem tabela `legados` nem migração (estado em `GameState.facts`, recorrentes do MP-02); panteão de todos os mundos das campanhas salvas; estágio 2 = relíquia e 3 = herdeiro; sem lugar atual não há rumor, só os fatos. Escrito, não compilado; sem teste novo até a conclusão da fase.

## 14/11/2026 — MP-04: escala de nível do reencontro (fecha D-18)

- `engine/Reencounter.kt`: `ReencounterLevel.forCharacter` (nível do grupo + 2 por faixa de cargo ganha ou perdida fora de cena, limitado a ±4, mínimo 1); `AppModel.reencounterPlan` passa a usá-la no lugar do nível fixo do herói. O contexto do mestre diz que o nível é fixado pelo motor.
- ASSUMINDO: escala no motor, não no pacote (o pacote só escala itens); 2 por faixa e teto ±4 são valores iniciais. Escrito, não compilado; sem teste novo até a conclusão da fase.

## 14/11/2026 — WD-01: validador de autoria com consumidor (fecha D-09)

- `world/ValidacaoAutoria.kt`: carrega o molde de Mythralis pelo classpath, soma os erros de carga aos achados do `ValidadorAutoria` (A-01 a A-06), imprime e grava o relatório; código de saída 1 com erro de carga ou achado `E`, avisos só listados. Tarefa Gradle `:world:validarAutoria` (relatório em `world/build/reports/autoria/`) ligada a `check`; passo novo no CI (`android-ci.yml`) e relatório nos artefatos.
- Conferência por réplica em Python das regras sobre os dados atuais: 0 erros e 6 avisos (Vale Palancar e Véu dos Malditos com 8 cidades; 4 portos com meio de rota `?`), então o build não quebra hoje. Escrito, não compilado; sem teste novo até a conclusão da fase.
- ASSUMINDO: avisos não falham o build (conteúdo em escrita, WD-03 a WD-09); o `ValidadorGeografia` (WD-02) não entra neste consumidor por estar fora do escopo do WD-01.

## 14/11/2026 — MP-08: mundo próprio ligado à tela de nova campanha (fecha D-07)

- `AppModel.proposeCustomWorld` (IA propõe via `CustomWorldProposer`, o motor valida) e `AppModel.installCustomWorld` (`CustomWorld.install` na campanha recém-criada, sob exclusividade de turno). Na revisão da nova campanha, com o mundo próprio escolhido, o botão "Criar o meu mundo com a IA" usa a descrição livre, mostra o mundo validado ou os erros do motor e instala ao começar. Strings `campaign_custom_world_*`. Sem migração. Escrito, não compilado.
- ASSUMINDO: a instalação ocorre logo após o início da campanha (o `CampaignStarter` não muda); falha ao instalar aparece na tela de início e a campanha segue com a ambientação livre. Sem edição manual do rascunho; testes na conclusão da fase.

## 14/11/2026 — MP-07: acionamento de fama e rumores (fecha D-03)

- `ai`: propostas `start_rumor` (a veracidade é sorteada pelo motor, nunca informada pela IA) e `change_fame` (deltas limitados a ±30). `app`: `advanceRumors` espalha os rumores pelas passagens a cada dia (`SpreadRumors` + fato `rumores.dia` no mesmo lote, sem migração) e `fameContextForMaster` informa ao mestre reconhecimento, tendência de recepção e de preço e os rumores com força no lugar atual (sem veracidade nem números).
- ASSUMINDO: preço e relação inicial de `Fame.effects` chegam como orientação ao mestre; a loja do app não aplica o ajuste de preço (exibiria preço diferente do cobrado). Rumor iniciado depois da última propagação envelhece pelos dias desde ela. Escrito, não compilado.

## 14/11/2026 — MP-06: acionamento de Alcance, Procurado e relíquias (fecha D-02)

- `ai`: propostas `issue_wanted`, `register_relic` e `transfer_relic` (validadas pelo motor); a IA não escala nem cria caçadores. `engine`: `Wanted.dueEscalations` (3 dias por nível do degrau, só o que `cannotEscalate` aceita; um degrau por chamada; idempotente).
- `app`: `AppModel.advanceWanted` executa as escaladas ao montar o contexto do mestre (por isso `GameState.wanted` e o contexto de agentes passam a ter dados); `wantedList/wantedBounty/respondWanted` (pagar e subornar descontam moedas do pacote no mesmo lote do `RespondWanted`) e `WantedPanel` na aba Jogar (item `procurado`) com as 6 respostas. Strings `wanted_*`. Sem migração. Escrito, não compilado.
- ASSUMINDO: grupo = herói; pagar custa a recompensa atual e subornar a metade; relíquias só entram por proposta da IA (sem tela). Testes na conclusão da fase.

## 14/11/2026 — MP-04: contador de marcos novos no orçamento do reencontro (D-18, parte 1)

- `RecurringCharacter.newMilestones` (opcional, dados antigos = 0): `RecurringIdentity.merge` conta os marcos desconhecidos do registro antigo (acumula na mesma campanha, recomeça em outra). `AppModel.reencounterPlan` passa o valor ao `ReencounterCandidate`, então o bônus de +10 por marco novo do `Reencounter.chance` passa a valer. Sem migração (JSON do Room). Escrito, não compilado.
- Pendente (sem API no pacote, não inventada): função de escala de nível pelo pacote; o nível segue o do herói, como a regra de aliados do M-04. MP-04 continua 🟡; percentual inalterado.

## 14/11/2026 — MP-05: adaptador de recorrentes e eixos no reencontro (fecha D-04)

- `RelationAxes.originNpcId/profileOf/contextOf`: perfil em eixos de um `RecurringCharacter` de campanha antiga, derivado só dos marcos que ele guarda (id de origem deduzido do participante mais frequente fora do herói; relação numérica conta 0). Nada é gravado.
- `AppModel.reencounterContextForMaster` anexa o contexto de eixos ao reencontro. Sem migração. Escrito, não compilado.
- ASSUMINDO: o herói tem o mesmo id entre campanhas (`hero`); testes na conclusão da fase.

## 14/11/2026 — MP-01: acionamento dos marcos (fecha D-06)

- `ai/Proposals.kt`: novas propostas `record_milestone`, `learn_milestone` e `revise_milestone`, convertidas em `RecordMilestone`, `LearnMilestone` e `ReviseMilestone`; tipo, certeza e escopo fora da lista são recusados com a lista de valores permitidos (sem correção silenciosa). O motor segue validando participantes, lugar, limites e certeza.
- `AppModel.privateNpcContext` anexa `MilestoneContext.forNpc` aos NPCs da cena: o mestre só recebe o que o NPC viveu ou descobriu. Sem migração. Escrito, não compilado.
- ASSUMINDO: a IA registra marcos só do que ocorreu na cena (regra no prompt); testes na conclusão da fase.

## 14/11/2026 — LG-02: emissão das notas fixadas dos vínculos (fecha D-08)

- `AppModel.emitLegacyPins` grava pelo motor (`NoteMemory`, uma por vez) as notas `[fixa]` de `LegacyMemory.pendingPins`; é chamada ao montar o contexto do mestre e é idempotente.
- `LegacyMemory.pendingPins` não emite quando o NPC já tem `PINNED_NOTES_MAX` notas fixadas, para o `MemoryRollup` não descartar uma e a emissão se repetir a cada jogada. Sem migração. Escrito, não compilado.
- ASSUMINDO: a emissão ocorre na primeira jogada após a morte do herói, não no instante da morte; testes na conclusão da fase.

## 14/11/2026 — Auditoria técnica integral e independente (análise estática)

- Auditoria do código contra o roadmap, sem compilar nem executar. Relatório: `docs/relatorios/AUDITORIA_TECNICA_2026-11-14.md`. Progresso real recalculado: 118 de 157 requisitos confirmados (≈75%), 35 parciais, 3 pendentes, 1 impossível de confirmar. O ≈79% anterior foi substituído.
- 19 divergências registradas (5 altas, 9 médias, 5 baixas): Room 13 sem `13.json`; MP-06, MP-07 e MP-05 implementados mas sem acionamento; LG-05 ausente; MP-01, MP-08, LG-02 e WD-01 sem ligação; testes da Fase 5 ausentes; README e §9 desatualizados; `12.json` com hash suspeito.
- Corrigido (somente documentação): README (Room 13, validação não comprovada, limitações), roadmap (cabeçalho, §1, §3.2, §9, nova §10), `PROGRESSO_EXECUCAO.md`. **Nenhum código-fonte foi alterado.**
- Pendências e validação prática (Gradle, CI, `13.json`, testes) ficam com o proprietário.

## 14/11/2026 — LG-06: interface do memorial e do panteão

- Novo `engine/Memorial.kt` (`MemorialCard`, `Memorial.cards`): cartões dos heróis mortos da campanha, derivados do legado (LG-01), mais recente primeiro. Novo `MemorialPanel` (aba Jogar, item `memorial`): cartões e lista recolhível do panteão do mundo (`AppModel.pantheon()`, RV-03). Strings `memorial_*`.
- Só leitura, sem estado novo nem migração. ASSUMINDO: painel oculto sem herói morto e sem panteão. Escrito, não compilado.

## 14/11/2026 — RV-06: interface do rival

- Novo `RivalPanel` (aba Jogar): botão Poupar para NPC relevante no limite da vida, no turno do jogador (`EndNpcAlive` SPARED, atitude de dívida, XP pela metade), e lista de rivais registrados. `CombatActions.spareOptions/spare`, `AppModel.spareOptions/spare/rivals`, strings `rival_*`.
- ASSUMINDO: limiar de 25% da vida e atitude DEBT ao poupar. Escrito, não compilado.

## 14/11/2026 — RV-05: cena e quests do mestre para o rival

- Novo `engine/RivalQuests.kt`: oferta (uma por rival e papel, nenhuma com outra de rival ativa), teto de XP por papel e instrução ao mestre para vilão, chefão, aliado, favor e redenção.
- `ai`: `QuestRequest.rival` validado como booleano. `app`: `reencounterPlan` extraído, `addRivalQuest` com recusa sem oferta e XP limitado; a instrução entra no contexto do reencontro. Sem migração. Escrito, não compilado.

## 14/11/2026 — RV-04: gatilho e papel do retorno do rival

- Novo `engine/RivalReturn.kt`: `ReturnRole` (vilão, chefão, aliado, favor, redenção) decidido pelo motor a partir da atitude, do desfecho (RV-01) e do cargo fora de cena (MP-03), sem sorteio; `seeksHeir` quando o herói que o derrotou já morreu.
- `ReencounterPlan.role/seeksHeir` e `Reencounter.masterContext` informam o papel ao mestre. Sem migração. Escrito, não compilado.

## 14/11/2026 — RV-03: panteão unificado

- Novo `engine/Pantheon.kt`: heróis mortos e rivais num só registro público derivado dos recorrentes persistidos (sem migração); ordem determinística, limite de 30 entradas e `masterContext` de até 3. `AppModel.pantheon()` para a interface.
- Ligação ao mestre fica para RV-04/RV-05. Escrito, não compilado.

## 14/11/2026 — RV-02: registro do rival

- Novo `engine/Rival.kt`: `Rivals.register` deriva os rivais dos NPCs recorrentes vivos com derrota sem morte (poupado, fugiu, humilhado), com atitude, alvo, alvo morto (procura o herdeiro) e prioridade determinística.
- `RecurringCharacter.defeatedBy` (opcional, compatível com dados antigos), preenchido pelo `RecurringExtractor` e preservado no `merge`. Sem migração. Escrito, não compilado.

## 14/11/2026 — LG-04: itens do corpo, lado da IA

- `AppModel.bodyLootContextForMaster`: o mestre recebe os corpos com itens e a regra (só o jogador recupera, pelo motor; teste de destreza e turno gasto em combate); a IA narra e não entrega esses itens por `add_item`. Entra no contexto do mestre junto dos demais.
- O lado `engine`/`app` (`TransferBodyItems`, `recoverBody`, `BodyLootPanel`) já existia desde 12/11. Escrito, não compilado.

## 14/11/2026 — WD-10: integração do mundo (vida fora de cena no reencontro)

- `AppModel.reencounterContextForMaster` aplica `OffscreenRules.advance` (MP-03) aos NPCs recorrentes, com os lugares da campanha e os outros recorrentes como opções, e anexa a vida fora de cena ao contexto do reencontro (MP-04). Determinístico pela semente do motor, sem gravar estado (sem migração).
- Instanciação sob demanda, contexto por cena, cânone e os 3 modos já existiam (MI-12, MI-18, MI-20, MI-21). Escrito, não compilado.

## 14/11/2026 — WD-09: auditoria de facções, rotas e conflitos

- 64 facções e 55 rotas: referências válidas, rivalidades recíprocas, pontas de rota existentes; pendências editoriais registradas (Aeltharyn sem rivalidades; par Altavento–Pedra-Ata com duas rotas `?` em Coroas de Pedra).
- Relatório `docs/relatorios/WD-09-auditoria-faccoes-rotas.md`; molde exportado intocado.

## 14/11/2026 — WD-08: auditoria de povos e migrações

- Originários por reino (11, 12, 11, 12, 9) coincidem com M-05 §3; toda cidade citada existe; aliado e migrantes de Aeltharyn sem cidade (`?`) aguardam o autor.
- Relatório `docs/relatorios/WD-08-auditoria-povos.md`; molde exportado intocado.

## 14/11/2026 — WD-07: auditoria de escala de Mythralis

- Mythralis (reino 5): 10 cidades, 12 NPCs principais (2 heróis, 2 generais), 15 facções e 9 rotas (meio `?`, D-153) cumprem integralmente a escala; sem pendências.
- Relatório `docs/relatorios/WD-07-auditoria-05.md`; molde exportado intocado (manifesto e hashes preservados).

## 14/11/2026 — WD-06: auditoria de escala do Vale Palancar

- Vale Palancar (reino 4): 8 lugares (escala decidida pelo autor em D-102, que prevalece sobre o mínimo de 10 do plano; aviso A-01 de cidades esperado), 12 NPCs principais com 2 heróis e 2 generais, 14 facções e 6 rotas registradas (meio e duração `?`, D-63).
- Relatório `docs/relatorios/WD-06-auditoria-04.md`; molde exportado intocado (manifesto e hashes preservados).

## 14/11/2026 — WD-05: auditoria de escala do Véu dos Malditos

- Véu dos Malditos (reino 3): 8 lugares (escala decidida pelo autor em D-66, que prevalece sobre o mínimo de 10 do plano; aviso A-01 de cidades esperado), 12 NPCs principais com 2 heróis e 2 generais, facções e rotas registradas.
- Relatório `docs/relatorios/WD-05-auditoria-03.md`; molde exportado intocado (manifesto e hashes preservados).

## 14/11/2026 — WD-04: auditoria de escala de Coroas de Pedra

- Coroas de Pedra (reino 2): 10 cidades, 12 NPCs principais (2 heróis, 2 generais) e registros completos de facções e rotas cumprem integralmente a escala; sem pendências.
- Relatório `docs/relatorios/WD-04-auditoria-02.md`; molde exportado intocado (manifesto e hashes preservados).

## 14/11/2026 — WD-03: auditoria de escala de Aeltharyn

- Aeltharyn (reino 1): 10 cidades, 10 NPCs principais (2 heróis), 17 rotas e 10 facções cumprem a escala; **pendência editorial** de 1 general (A-01), à espera da decisão do autor sobre o segundo general (candidato: Dauren Galho-de-Ferro).
- Relatório `docs/relatorios/WD-03-auditoria-01.md`; molde exportado intocado (manifesto e hashes preservados).

## 14/11/2026 — WD-02: geografia e regiões

- Novo `geografia/geografia.txt` (18 feições de M-04) e `world/GeografiaMundo.kt` com `ValidadorGeografia` (G-01 a G-07): rio nasce em área elevada e desce, vizinhança recíproca, fortaleza em posição defensável, reino sem feição. Carregamento fora do manifesto do molde gerado.
- Escrito, não compilado.

## 14/11/2026 — MP-06: alcance e procurado

- Novo `engine/Wanted.kt`: escada de alcance em 6 degraus com custo para o emissor, procurado com decaimento e renovação por marco, propagação pelas passagens, agentes escalonados pelo grupo, respostas do jogador e relíquia com histórico de donos; comandos, eventos e estado correspondentes; contexto do mestre no `AppModel`.
- Escrito, não compilado.

## 14/11/2026 — MP-03: vida fora de cena

- Novo `engine/OffscreenLife.kt`: passos pequenos e limitados entre campanhas (cargo, cidade, aliança, perda de poder), por semente e personalidade, sem tocar relações nem marcos; `RecurringCharacter.offscreen` opcional.
- Escrito, não compilado.

## 14/11/2026 — MP-04: reencontro com justificativa

- Novo `engine/Reencounter.kt`: orçamento de aparições (chance cai a cada aparição e só sobe com marco novo), janela de 5 a 10 campanhas, no máximo 1 recorrente por campanha, sorteio determinístico; plano com motivo, fato ou rumor, recursos, nível (por função do pacote) e reconhecimento mútuo.
- `AppModel` injeta o reencontro no contexto do mestre. Escrito, não compilado.

## 14/11/2026 — MP-05: relação em eixos

- Novo `engine/RelationAxes.kt`: oito eixos (ressentimento, respeito, gratidão, desconfiança, dívida, medo, perdão parcial, rivalidade amistosa) derivados da relação numérica e dos marcos que o NPC conhece, com peso pela certeza (viveu, suspeita, rumor); `RelationApproach` indica negociar, exigir preço, reconciliar, ajudar ou lutar; `RelationAxes.context` monta o texto do mestre.
- Sem estado novo nem migração; escrito, não compilado.

## 14/11/2026 — MP-07: mundo persistente (crônica), fama e rumores

- Novo `engine/Fame.kt`: rumores com veracidade sorteada de forma determinística (exato, exagerado ou falso), canais, propagação pelas passagens do mapa com perda por dia e por passagem, fama por região/facção (alcance e disposição) e efeitos mecânicos (reconhecimento, preço, relação inicial). Comandos `StartRumor`, `SpreadRumors`, `ChangeFame`, `InheritChronicle`; eventos e estado (`GameState.fame`, `rumors`) correspondentes.
- `WorldChronicle`: instantâneo de mapa, dia, fama e rumores no fim da campanha; `CampaignStarter` herda-o com `WorldOptions.PREVIOUS`, começando num lugar vizinho após um salto de dias.
- App: a opção "Mundo anterior" fica disponível quando há campanhas com mapa (instantâneo por replay do log, sem migração Room) e pede o salto de tempo. Escrito, não compilado; testes na conclusão da fase.

## 14/11/2026 — MP-08: escolha e criação de mundo (mundo próprio validado)

- Novo `rules/CustomWorld.kt`: `CustomWorldDraft`, `CustomWorldLimits`, `CustomWorldValidator` (limites de lugares, facções, conflitos e relógios; ids válidos e únicos; nomes únicos sem acento/caixa; ligações existentes; mapa conexo) e `CustomWorld.install`, que grava ambientação, mapa, lugar inicial e relógios em lote atômico, recusando campanha com mapa prévio.
- Novo `ai/CustomWorldProposer.kt`: a IA propõe o mundo em JSON; o motor valida e devolve `Valid`, `Invalid` (com os erros) ou `Failed`; nada é corrigido em silêncio nem gravado sem validação.
- Escolha das três vias (`WorldOptions`) preservada; a opção "mundo anterior" segue indisponível até o MP-07. Escrito, não compilado; testes na conclusão da fase.

## 14/11/2026 — WD-01: esquema, carregador e validador de mundo

- O esquema (`# esquema=1`, tabelas com `|`), o `CarregadorMolde` e o `ValidadorMundo` (W-00 a W-09) já existiam no módulo `:world` pelo Mythralis; o `ValidadorMundo` não foi alterado, porque seu relatório é conferido contra o do Python (0 erro, 20 avisos).
- Novo `ValidadorAutoria.kt` (world), códigos A-01 a A-06 sobre o `MundoMolde` carregado: A-01 mínimos por reino (10 cidades, 8 a 12 NPCs principais, 2 heróis, 2 generais; aviso), A-02 nome duplicado em cidade, NPC ou facção (erro), A-03 cidade sem reino ou com reino inexistente (erro), A-04 aliança e rivalidade entre o mesmo par (erro), A-05 porto sem rota (erro), só com rotas não navegáveis (erro) ou com meio ainda `?` (aviso), A-06 cidade mineradora sem recurso mineral (aviso). `relatorio` gera o texto.
- Calibrado por script contra os dados atuais: 0 erro; os avisos refletem lacunas reais de conteúdo (Aeltharyn com 1 general; Véu dos Malditos e Vale Palancar com 8 cidades; portos com rota de meio `?`).
- ASSUMINDO: heróis e generais são os papéis `heroi` e `general` dos NPCs com `principal = sim`; as regras de rio e fortaleza ficam para o WD-02 (sem altitude nem coordenadas no esquema); o validador não está ligado ao app nem a teste novo (sem testes nesta etapa). **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — MP-02: persistência entre campanhas

- Novo `RecurringCharacter.kt` (engine): `RecurringCharacter` (identidade, tipo HERO/NPC, mundo, campanha de origem, conceito, epitáfio público, personalidade e objetivos, marcos de escopo PESSOA, derrota e atitude, nº de campanhas), `RecurringIdentity` (`key` = tipo + nome sem acentos e minúsculo; `merge` = anti-duplicação: une marcos por id, o estado mais recente vence, nada é apagado) e `RecurringExtractor.from` (heróis mortos pelo legado; NPCs com derrota viva pelo RV-01). Nunca guarda ficha nem segredos do dossiê.
- `data`: tabela `personagem_recorrente` (chave composta mundo + identidade), `PersonagemRecorrenteDao`, migração Room 12→13 (só cria a tabela; `VERSION = 13`), `RoomEventStore.saveRecurring` (transação, une com o já guardado) e `recurringCharacters(mundoId)`.
- `app`: `AppModel.syncRecurring` roda ao salvar metadados (só com legado ou derrota viva e campanha ligada a um mundo; falha não impede salvar) e `recurringCharacters()` consulta os personagens do mundo, de campanhas anteriores e outros protagonistas.
- ASSUMINDO: identidade = tipo + nome normalizado dentro do mundo (dois personagens homônimos se fundem); marcos MUNDO não entram na tabela (ficam com a campanha); campanha sem mundo vinculado não grava; o schema `13.json` e o teste instrumentado da migração 12→13 dependem do build. Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — MP-01: marcos estruturados

- Novo `Milestones.kt` (engine): `Milestone` (id, tipo, participantes, o que aconteceu, lugar, dia, consequência, certeza, escopo PESSOA/MUNDO e `knowledge`: quem sabe e com que certeza), `MilestoneType` (humilhação, derrota, misericórdia, traição, ajuda, dívida quitada, engano, promessa, injustiça, ato heroico, morte), `Certainty` (CONFIRMED, SUSPECTED, RUMOR, UNKNOWN). `GameState.milestones`, eventos `MilestoneRecorded`, `MilestoneLearned` (não rebaixa quem já sabe com mais certeza) e `MilestoneRevised`; comandos `RecordMilestone` (valida id único, textos de até 200 caracteres, participantes e lugar existentes, máximo de 300 marcos), `LearnMilestone` (a certeza de quem ouve nunca passa da do fato) e `ReviseMilestone`.
- Marcos automáticos no `apply`: morte de herói (LG-01, `morte:<herói>`, sabem o herói, o assassino e os vínculos) e derrota viva (RV-01: poupado = misericórdia, fugiu = derrota, humilhado = humilhação). Consultas `milestonesKnownBy`, `milestonesOf` e `MilestoneContext.forNpc` (UNKNOWN nunca entra; o NPC só cita o que viveu ou descobriu).
- ASSUMINDO: o escopo PESSOA/MUNDO só é gravado aqui (a separação por armazenamento é do MP-02); marcos de tipos manuais entram por comando (a ligação com a IA e o contexto do mestre ficam para o MP-04); o dia do marco é `state.day`. Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — RV-01: estados de derrota

- Novo `Defeat.kt` (engine): `DefeatOutcome` (SPARED, FLED, HUMILIATED), `DefeatAttitude` (RESENTMENT, RESPECT, DEBT), `DefeatRecord`, `GameState.defeats`, `defeatEligible` (NPC vivo com dossiê, não capanga nem companheiro), `spareAllowed` (ELITE, CHEFE, CHEFE_FINAL) e `defeatXpHalf`. Evento `NpcDefeated` (NPC fica vivo com ao menos 1 no recurso de morte, sai da ordem do combate e grava o registro) e comando `EndNpcAlive` (poupar ou humilhar por escolha do jogador, sem rolar fuga; encerra o combate se restar só um lado).
- Fuga por d6 em `GameEngine.withFlee`: quando um `Damage` zera o recurso de morte de NPC elegível, o motor rola 1d6 (`RollRecorded`, reproduzível); ≥ `EngineConfig.fleeThreshold` (padrão 5, chave `combate_fuga_limiar` do pacote, 7 desliga) = fuga com atitude RESENTMENT e 1 item do inventário do próprio NPC (sorteado pelo motor) passa ao PLAYER vivo; senão morre como antes. Morte por condição, capanga, companheiro e NPC sem dossiê seguem morrendo.
- `Entity.threat` (nome de `ThreatCategory`, padrão COMUM para dados antigos), preenchido por `NpcSheet.toEntity`. `CombatActions.awardCombatVictoryXp` conta NPC derrotado vivo como encerrado e paga 50% do XP. Linha do tempo automática ganha a entrada de derrota viva.
- ASSUMINDO: poupar e humilhar pagam 50% do XP (como a fuga); o botão Poupar na interface, o rival (RV-02) e a atitude escolhida pelo jogador ficam para a interface; atitude da fuga é sempre RESENTMENT; `EndNpcAlive` vale com o NPC em combate ou fora dele. Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — LG-03: quest em memória e vingança

- Novo `LegacyQuests.kt` (engine): `evaluate` decide a oferta só pelo estado e pelo registro de missões. Gatilho por tempo (≥5 dias desde a morte, 30%/dia) ou por chegada a lugar que o herói conhecia (60%), sorteio por semente (semente, herói, dia, lugar), cooldown de 7 dias, no máximo 1 quest de legado ativa e cadeia de até 3 (favor, descoberta, desfecho). `KillerStatus`: ALIVE = investigação (se o assassino não foi descoberto) e depois vingança/perdão; ALLY = dilema; PLAYER_CONTROLLED = história pessoal; DEAD e NONE = só o favor, nunca vingança. O nome do assassino só entra no texto do mestre depois de descoberto (`npcSheet.discovered`). `masterInstruction` e `xpCap` (metade do teto em favor/descoberta, teto inteiro no desfecho; o motor continua limitando por `maxQuestXp`).
- `HeroLegacy.visitedPlaceIds` (até 10, dos `knownPlaces` na morte; logs antigos assumem vazio). `QuestRequest.legacy` e `request_quest` com `"legacy":true` no parser e no prompt; `AppModel.legacyQuestOffer/addLegacyQuest` recusam sem oferta, limitam o XP e usam o id `legado:<herói>:<etapa>:<dia>`, que serve de contagem da cadeia e de cooldown; a oferta entra no `legacyContextForMaster`.
- ASSUMINDO: lugares do herói = `knownPlaces` ao morrer; "descoberto" = há análise ou segredo do assassino em `knowledge`; chances e prazos são constantes iniciais; quest de legado FAILED conta na cadeia; recompensas só pelo pacote (sem item novo). Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — LG-02: memória do herói no mestre

Novo `LegacyMemory.kt` (engine): fato fixo do legado (≤500 caracteres, com feitos de capítulos encerrados, no máx. 3), nota `[fixa]` por vínculo (≤200), `pendingPins`, `masterContext` e regra de citar o herói sem repetir. `MemoryRollup.compact`/`trim` e o apply de `MemoryNoted` preservam até 2 notas `[fixa]` por assunto (sem notas fixadas o comportamento é idêntico). `AppModel.legacyContextForMaster` injeta o bloco no contexto do mestre. ASSUMINDO: feitos = primeira linha dos resumos dos 3 últimos capítulos encerrados (linha do tempo automática não usada); notas fixadas só entram no estado quando alguém emitir `pendingPins` (MP-02/LG-05), pois não há ainda fluxo de novo herói no mesmo mundo. Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — Fechamento da frente CG (M5, M6, M7, M8.1, M10) e registro de bloqueios

- Verificação estática: imports não usados e `R.string.*` das entregas CG-5.2 a CG-10.1 conferidos (sem pendência; `getValue`/`setValue` são operadores de delegação). **Suíte completa não executada**: o ambiente não tem Android SDK, dependências do Gradle em cache nem rede; fica para o CI.
- Pendências que dependem de recurso externo ou decisão: retrato por IA (M8) e imagens por IA (M12) exigem gerador de imagens; voz e Modo ao vivo (M9) seguem adiados até o CG-9.1 por decisão anterior. Próximo na ordem do plano (§9): validar no CI o estado atual (plano 4) e as auditorias do plano 3.
- Percentual mantido em ≈79%.

## 14/11/2026 — CG-10.1: conquistas locais

Novo `Conquistas.kt` (`Conquista`, `ConquistasLocais`, 5 marcos) e `AppModel.registrarConquista` (prefs `rpg_conquistas`), registradas ao criar herói (abas e Jogo rápido), herói mestiço, campanha iniciada e Mythralis; lista na aba Campanhas (`achievements_*`). ASSUMINDO: só locais, sem notificação nem recompensa; catálogo inicial de 5. Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-6.3: tema claro/escuro/sistema

Config ganhou a escolha de tema (`AppModel.themeMode`, prefs `theme_mode`); `RpgTheme(modo)` aplica claro, escuro ou o do sistema (padrão). ASSUMINDO: só claro/escuro, sem paleta por mundo. Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-6.2: modo de jogo História × Criativo (D-CG-05)

- Novo `ModoJogo.kt` (`HISTORIA`, `CRIATIVO`, com a instrução ao mestre). `AppModel.gameMode`/`setGameMode` guardam o modo por campanha em SharedPreferences (`rpg_game_mode`, padrão História guiada) e a instrução entra no `mundoContext` enviado ao mestre. Na aba Campanhas, seção "Modo de jogo" com duas opções (`game_mode_*`).
- ASSUMINDO: o modo só muda o texto de instrução à IA; não altera regras, dados, validações do cânone nem o Room; vale para a campanha aberta e é mudado a qualquer momento. Não aparece na criação da campanha. Temas visuais (M6) seguem pendentes. Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-8.1: aparência por chips e sorteio

- Novo `CriacaoAparencia.kt` (Kotlin puro: `categorias`, `alternar`, `contem`, `sortear`). Na aba Informações, quatro linhas de chips (Cabelo, Olhos, Porte, Marca) alternam frases no campo de aparência, que continua de texto livre; botão "Sortear aparência" (string `wiz_appearance_draw`) troca o texto por uma frase de cada categoria. Sem mudança de modelo, rascunho ou ficha.
- ASSUMINDO: frases neutras e próprias, sem ligação com raça, sexo ou reino; sortear substitui o texto atual. Retrato por IA (M8) segue pendente. Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-7.1: "Crônicas" na lista de salvos (D-CG-02)

- `campaign_saved_title` passou de "Campanhas salvas" para "Crônicas salvas"; o resto do app segue dizendo "campanha". Teste E2E `BasicJourneyE2eTest` ajustado ao novo texto. As abas ficam como estão (D-CG-01 manteve as abas atuais; a ação **Criar** já é a aba Heróis, que abre direto na criação por abas).
- ASSUMINDO: M7 se resume ao rótulo, pois D-CG-01 mantém as abas atuais; nenhuma aba renomeada, para não quebrar os testes de navegação. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-6.1: cartões de mundo na nova campanha

- A escolha de mundo na revisão da "Nova campanha" deixou de ser lista de chips e virou cartões (`CartaoMundo` em `NewCampaignSection.kt`): medalhão com monograma (lugar da imagem do M12), nome e resumo; mundo indisponível mostra o motivo e não é clicável. Papel de botão e estado "Selecionado/Não selecionado" para o TalkBack. Strings `campaign_world_*`. Regra de escolha (`worldId`) inalterada.
- ASSUMINDO: escopo só dos cartões; temas e modo História × Criativo (M6) seguem pendentes. Imports do arquivo reordenados. Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-5.4: Jogo rápido ligado ao início de campanha

- `AppModel.criarFichaDeHeroi(heroi, pacoteId)`: monta a ficha de um herói pronto sem a tela de criação (`CriacaoJogoRapido.preparar` sobre `EstadoCriacao` e `CharacterDraft` locais), grava ficha e escolhas. Na revisão de "Nova campanha" (`NewCampaignSection`), a seção "Jogo rápido" lista os 6 heróis; tocar em um cria a ficha, a seleciona, escolhe o mundo Mythralis (se disponível) e sugere o nome da ficha como nome da campanha. Strings `campaign_quick_*`.
- ASSUMINDO: `edition.id` da campanha é o id do pacote no registro; o fluxo de descrição pela IA continua o mesmo (o Jogo rápido entra no passo de revisão); o nome da campanha pode ser trocado. Fecha o item "Jogo rápido (M5)". Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-5.3: Jogo rápido na criação

- Novo `CriacaoJogoRapido.kt`: no cartão "Heróis prontos", o botão "Jogo rápido com este herói" aplica o herói (CG-5.2), sorteia o nome pelo reino, distribui os pontos de status em rodízio (respeitando teto e saldo), escolhe uma vantagem aleatória que deixe a ficha válida e abre a aba Informações; criar a ficha é um toque. `PassoRaca` e `HeroisProntosCartao` ganharam `pkg` e `draft`. String `wiz_heroes_quick`.
- ASSUMINDO: distribuição simples (rodízio), sem otimizar pela classe; Jogo rápido cria a ficha, e a campanha segue pelo fluxo "Nova campanha" existente (a IA interpreta a descrição, não foi alterada). Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-5.2: cartões de heróis prontos na aba Raça

- Aba Raça: cartão "Heróis prontos" (recolhido por padrão) lista os 6 heróis de `HeroisProntos.mythralis` (título, conceito, reino · raça · classe · profissão). "Usar este herói" chama `EstadoCriacao.aplicarHeroi`: limpa a raça e preenche raça, sub-raça, origem, cidade, classe, profissão, classes extras, idade e sexo; o jogador batiza e ajusta o resto. Heróis cuja raça não existe no catálogo ativo ficam ocultos. Strings `wiz_heroes_*`.
- ASSUMINDO: aplicar substitui as escolhas de raça/classe/profissão, sem diálogo de confirmação; nome, status, vantagens e história do rascunho ficam intactos; evoluções iniciais são zeradas. Pendente: Jogo rápido (criar campanha com herói pronto). Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-5.1: heróis prontos de Mythralis (dados e leitor)

- Novo `mundos/mythralis/herois-prontos.json`: 6 heróis (Aeltharyn, Coroas de Pedra, Véu dos Malditos, Vale Palancar e dois em Mythralis), cada um com título, conceito, reino e `escolhas` no formato de `CharacterChoices` (raça, sub-raça, classe, profissão, idade, sexo e origem nativa). Sem nome próprio (o jogador batiza), para não colidir com o registro de nomes do cânone.
- Novo `HeroisProntos.kt` (`HeroiPronto`, `HeroisProntos.mythralis`, `validar`): leitura do recurso com lista vazia em caso de falha. Conferido por script: ids de raça, sub-raça (com raça-mãe), classe e profissão existem; cada raça é nativa do reino e cada cidade existe nele. Não ligado à tela.
- ASSUMINDO: numeração CG-5.1 (o plano antigo foi removido); `status` `rascunho` (conceitos pedem sua aprovação); idades de adulto jovem do povo (a tela avisa se passar da longevidade). Pendente: Jogo rápido (começar a campanha com um herói pronto) e cartões na tela. Sem testes; **não compilado nem testado**.

## 14/11/2026 — D-CG-11: revisão editorial da taxonomia

- Revisão das 50 classes, 104 profissões e 50 raças em `taxonomia-criacao.json`: agrupamento coerente, sem mudanças. `status` virou `revisada` e a `nota` foi atualizada (o código não lê esses dois campos). Resumo em `docs/catalogo/TAXONOMIA_CLASSES_PROFISSOES_RACAS.md`.
- ASSUMINDO: critério é coerência e legibilidade da navegação. Verificado por script que `classes`, `profissoes` e `racas` ficaram idênticos. Sem testes; **não compilado nem testado**.

## 14/11/2026 — Imagens: prompts, manifesto e ícones SVG provisórios

- Novo `tools/gerar_imagens.py` (offline) e `imagens/`: `imagens-manifesto.json` (274 registros, `pendente`), `prompts.csv`, `PROMPT_BASE.md`, `previa.html` e 274 SVG em `icones/<grupo>/<id>.svg` (50 raças, 50 sub-raças, 50 classes, 104 profissões, 20 híbridos). `docs/PLANO_IMAGENS.md` ganhou a seção 9.
- Sem imagem de IA (sem ferramenta nem rede aqui). SVG são provisórios, só validados como XML, sem conferência visual. Nada ligado ao app; código e dados do jogo intactos. Sem testes.

## 14/11/2026 — Plano de imagens (M12)

- Novo `docs/PLANO_IMAGENS.md`: inventário (274 ícones), níveis de arte, guia de estilo, pipeline, formato do manifesto, cache em jogo, fases e decisões abertas. Só documentação; sem código nem dados.

## 14/11/2026 — CG-0.5: kit visual sem imagem

- `Bloco` (grade da criação) mostra o glifo dentro de um medalhão redondo de 36 dp (`CriacaoTokens.MedalhaoTamanho`, glifo de 20 sp): fundo `primaryContainer` quando selecionado, `surfaceContainerHigh` nos demais. Sem imagem, o glifo (subgrupo ou monograma) segue como fallback e o medalhão é o lugar onde a imagem por IA (M12) entrará.
- Mudança visual leve: o bloco pode ficar um pouco mais alto que 76 dp (a altura é mínima). Selos, TalkBack e cores do tema inalterados. Imports `size` e `CircleShape` adicionados; `sp` removido de `CriacaoAbas.kt` por ficar sem uso. ASSUMINDO: kit limitado ao bloco da grade; sem ícones novos nem cores por categoria. Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-0.4: tokens de design da criação

- `Theme.kt`: objeto `CriacaoTokens` (espaços 4/6/8/10/12 dp, borda, altura mínima do bloco, largura do valor). `CriacaoAbas.kt` passou a usá-los no lugar dos literais `dp` (15 `spacedBy`, bloco, borda, padding); import de `dp` removido por ficar sem uso. Cores, formas e tipografia seguem no tema existente.
- Valores idênticos aos anteriores: sem mudança visual. ASSUMINDO: escopo só na criação por abas; outras telas ficam como estão. Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-2.8: auditoria editorial de raças

- Auditoria estática das 50 raças, 50 sub-raças e 20 híbridos: ids, taxonomia, `parentRaceId`, `raceIds` e escopos dos bônus todos íntegros. Relatório em `docs/relatorios/auditoria-racas-2026-11-14.md`.
- Achados registrados, não corrigidos: `lore` igual a `summary` em todas as raças e sub-raças; nenhuma declara `benefits`/`drawbacks`. São textos novos do autor.
- ASSUMINDO: a auditoria é de integridade e coerência; conteúdo editorial novo não foi inventado. Sem mudança de código nem de dados. `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-3.7: auditoria editorial da arma principal por classe

- Revisada a ordem de `weaponTypes` das 50 classes em `personagem-catalogo.json` (sistema-proprio): 20 classes passaram a ter a arma principal coerente com o conceito no primeiro lugar (Berserker machado; Artífice clava; Lanceiro, Sentinela, Cavaleiro, Monge, Artista Marcial, Caçador de Monstros e Domador lança; Explorador, Batedor e Sobrevivente arco; Bardo, Alquimista, Estrategista, Médico de Campo, Investigador, Diplomata, Cronista e Cartógrafo adaga). As outras 30 já estavam coerentes.
- Só a ordem mudou: o conjunto de tipos de cada classe é o mesmo, então o bônus fora da classe (N-13) e `EquipmentRestriction` não mudam (usam pertencimento ao conjunto). Afeta só o texto \"Arma principal\" do CG-3.9.
- ASSUMINDO: critério editorial próprio, limitado aos tipos já existentes no conjunto de cada classe (sem tipo novo, como `cajado` para Monge); cópias em `Mythralis/` e `mundos/mythralis` não foram tocadas. `docs/CRIACAO_POR_ABAS.md` e `docs/catalogo/TAXONOMIA_CLASSES_PROFISSOES_RACAS.md` atualizados. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-3.9: arma principal por classe

- O painel da classe (aba Classe) mostra "Arma principal: X" e, quando há mais de um tipo, "Também usa: Y, Z". Antes listava todas juntas em "Armas:". Strings `wiz_weapon_main` e `wiz_weapon_others` (a antiga `wiz_weapons` saiu).
- ASSUMINDO: a arma principal é o primeiro tipo de `weaponTypes` da classe em `personagem-catalogo.json`; a ordem dos tipos não foi auditada editorialmente (fica no CG-3.7). Sem mudança mecânica: `weaponTypes` segue valendo para o bônus fora da classe (N-13).
- `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-3.4: classe amaldiçoada desligada por padrão no Modo avançado (D-CG-06)

- No Modo avançado, "Classe de Malditos" fica atrás do botão "Conceitos de classe amaldiçoada (avançado)", **desligado por padrão**, com aviso de desvantagens e reações hostis. Desligar limpa a vertente escolhida. A criação por abas continua sem esses conceitos.
- Também fica registrado que o resumo combinado de bônus (CG-3.6 do plano antigo) já está coberto: bônus por escopo somados na revisão da aba Informações (CG-4.6) e prévia do mestiço com teto +3 (CG-2.5/4.12). Nada a implementar.
- ASSUMINDO: ao reabrir o formulário (nova composição) o botão volta a desligado. `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-1.8: desempenho da criação por abas

- O relatório de validação do rascunho (`draft.report()`) passa a ser lembrado por `est.tick` e id do rascunho, em vez de recalculado a cada recomposição (digitar história ou aparência não o refaz).
- O JSON do rascunho salvo (CG-4.8) sai da composição: `snapshotFlow` + `collectLatest` com atraso de 0,8 s, só regrava quando o texto muda.
- ASSUMINDO: toda alteração de status, vantagens e nome passa por `est.tick++` (conferido nos pontos de chamada); as grades continuam sem lista preguiçosa porque a tela já rola e cada página mostra poucos blocos (`RACAS_POR_PAGINA`, `BLOCOS_POR_PAGINA_TRACOS`). Sem medição em aparelho.
- `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-4.10: testes da criação por abas (fecha o assistente do CG-4)

- Unitários (JVM): `CriacaoPassosTest` (5: regra dos sete passos, primeiro pendente, limites de próximo/anterior) e `SorteioNomesTest` (5: semente igual → nome igual, sem nome reservado em 500 sorteios por reino, reservado sem diferenciar maiúsculas e epíteto, evita o nome atual, variedade).
- Instrumentados (Compose): `CriacaoAbasTest` (3: aba padrão e navegação até Informações, "Sortear nome" preenche o nome, Modo avançado disponível).
- **Escritos, não executados**: sem Gradle nem rede neste ambiente (`kotlinc`/`gradle` ausentes). Rodar `./gradlew :app:ktlintCheck :app:testDebugUnitTest` e o instrumentado no CI. Não cobertos: restauração do rascunho (CG-4.8), mensagens por passo (CG-4.9) e a aplicação das evoluções (CG-4.11).
- `docs/CRIACAO_POR_ABAS.md` atualizado.

## 14/11/2026 — CG-4.9: mensagens por passo na criação por abas

- Cada aba (exceto Informações, que já lista as pendências) mostra uma linha curta sob as etapas: o que fazer enquanto o passo não está pronto e a confirmação quando está (`PassoCriacao.mensagem`, strings `wiz_msg_*`). Habilidades tem uma só mensagem, pois o passo não tem pendência.
- `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-4.8: rascunho salvo e retomável da criação por abas

- Room **v12**: tabela nova `criacao_rascunho` (um rascunho, JSON), `CriacaoRascunhoRow`/`CriacaoRascunhoDao`, migração 11→12 (só cria a tabela) e `RoomEventStore.creationDraft/saveCreationDraft/clearCreationDraft`. `data/schemas/.../12.json` escrito à mão a partir do 11: o `identityHash` é o do 11 e o build do Room o regrava.
- Novo `CriacaoRascunho.kt` (serializa e restaura passo, escolhas das abas e `CharacterDraft`). `CriacaoPorAbas` grava 0,8 s depois da última alteração e restaura ao abrir; `CharactersScreen` lê o rascunho fora da thread principal e o apaga ao criar a ficha; `AppModel.creationDraft/saveCreationDraft`.
- ASSUMINDO: um rascunho único, descartado se for de outro pacote de regras; sem aviso de retomada; voltar do Modo avançado para as abas na mesma tela restaura o último rascunho gravado. Teste de migração: `criacao_rascunho` entra na lista de tabelas do `RpgDatabaseMigrationTest`.
- `docs/CRIACAO_POR_ABAS.md` e README (Room v12) atualizados. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-4.5: sorteio de nomes por reino

- Novo `CriacaoSorteioNomes.kt` (`SorteioNomes`, Kotlin puro): nome de 1 a 3 sílabas, com epíteto em cerca de metade dos casos, no tom do reino de origem (Aeltharyn, Coroas de Pedra, Véu dos Malditos, Vale Palancar; tom geral nos demais ou sem origem). Nunca devolve primeiro nome reservado do cânone (reinos 1 a 3 e "Mythralis") nem repete o nome atual.
- Botão "Sortear nome" na aba Informações. ASSUMINDO: sílabas e epítetos são conteúdo próprio; raça não determina o nome (W-01), por isso o tom vem do reino e não do povo; sem regra por sexo.
- `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-3.5: classes adicionais na criação por abas

- Cartão "Classes adicionais (híbrido)" na aba Classe (até 3 extras); entram em `CharacterChoices.additionalClassIds`, na aba Habilidades e no resumo.
- Docs: o item CG-4.4 (idade por faixa) foi marcado como substituído pela idade em anos (12/11/2026). `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-2.6: comparador de raças

- Cartão "Comparar com outra raça" na aba Raça: bônus do catálogo somados por escopo, benefícios e desvantagens das duas raças. Não altera a escolha.
- `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-1.7: acessibilidade dos blocos da criação por abas

- `Bloco`: descrição para TalkBack com nome e selo (nível mínimo ou "gratuita"), papel de botão e estado selecionado; o glifo deixa de ser lido.
- `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-2.5: detalhe com lore completa e prévia de impacto

- Painel de detalhe com "Ver detalhes": lore completa, demais benefícios/desvantagens e bônus do catálogo por escopo.
- Mestiço livre: prévia dos bônus combinados das duas raças com o teto de +3.
- `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-1.4: busca por nome em Classe e Profissão

- Campo "Buscar pelo nome" nas abas Classe e Profissão; com texto, grade única de resultados (painel e botão Continuar iguais). `CriacaoBusca.normalizar` em `CriacaoDados.kt`.
- `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-4.1: regra dos passos em Kotlin puro

- Novo `CriacaoPassos.kt` (`ProgressoCriacao`, `concluidos`, `proximo`, `anterior`, `primeiroPendente`); `CriacaoPorAbas` passa a usar `concluidos` em vez da lógica embutida (mesma regra de antes).
- Atalho "Ir para a primeira etapa pendente" quando a aba atual não está pronta.
- `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-4.6: revisão final com bônus e origem

- O resumo da aba Informações lista os bônus do catálogo somados por escopo (inclui o teto +3 do mestiço livre), além da origem narrativa; só aparece com escolhas válidas.
- `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-4.3: progresso e confirmação ao sair da criação por abas

- Pílula "N de 7 etapas prontas" no topo da criação por abas.
- Trocar para o **Modo avançado** com progresso nas abas abre diálogo de confirmação (as escolhas das abas se perdem); sem progresso, troca direto.
- Textos em `strings_criacao_abas.xml`; `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos. **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-4.12: mestiço livre (duas raças quaisquer, teto +3 por escopo)

- `CharacterChoices.mixedRaceIds` (ficha antiga lê vazio) e validação: duas raças distintas e existentes, sem raça, sub-raça ou híbrido junto.
- Aba Raça → Outros → Mestiço: grade "Mestiço livre" (duas raças) e cidade de nascimento de um dos pais; as 20 combinações nomeadas continuam.
- `CharacterCreationCatalog.mixedRaceEffects`: soma dos bônus por escopo com teto de +3 (`MIXED_SCOPE_CAP`); entra em `selectedEffects` e, portanto, nos bônus aplicados. Árvores das duas raças no loadout, na aba Habilidades e no contexto da IA.
- `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos (regra do submódulo). **Não compilado nem testado aqui**; o CI decide.

## 14/11/2026 — CG-4.11: evolução das habilidades gratuitas na criação

- `CharacterChoices.initialSkillUpgrades` (id da habilidade → evoluções; ficha antiga lê vazio). Aba **Habilidades** com contador dos pontos iniciais e botões Evoluir/Desfazer nas gratuitas de origem (raça, sub-raça, classe, profissão); o saldo vem do pacote.
- `AppModel.applyInitialSkillUpgrades` (em `activate`): concede os pontos iniciais e gasta 1 ponto por evolução via `SkillTreeActions.unlockOrUpgrade`, validado pelo motor; erro vai para `configError`.
- Textos em `strings_criacao_abas.xml`; `docs/CRIACAO_POR_ABAS.md` atualizado. Sem testes novos (regra do submódulo). **Não compilado nem testado aqui**; o CI decide.

## 13/11/2026 — criação de personagem por abas (CG-4, primeira versão)

Detalhes e limites em `docs/CRIACAO_POR_ABAS.md`.

- **Heróis → Criação por abas** (padrão): Raça (por reino, com Forasteiro e Mestiço em "Outros") → Classe → Profissão → Status → Habilidades (prévia das árvores) → Vantagens → Informações. O formulário antigo continua como **Modo avançado**.
- Novos: `CriacaoAbas.kt` (tela), `CriacaoDados.kt` (reinos, cidades, taxonomia, nomes curtos, árvores), `taxonomia-criacao.json` (rascunho D-CG-11 como recurso do módulo `rules`), `strings_criacao_abas.xml` e `CriacaoDadosTest.kt`.
- `CharacterChoices` ganhou `originKind`, `originKingdomId` e `originCity` (origem narrativa, sem efeito mecânico; ficha antiga lê vazio). O contexto da IA recebe a linha "Origem narrativa do herói".
- Testes instrumentados que usam o formulário antigo passaram a tocar em "Modo avançado" antes.
- **Plano antigo removido:** `docs/PLANO_CRIACAO_GUIADA_E_CARTOES.md` foi apagado; `docs/CRIACAO_POR_ABAS.md` passou a ser o plano e o estado, com a lista do que veio do antigo (aplicado, substituído e pendente). As entradas abaixo que citam o nome antigo são histórico.
- **Código de cartões removido:** `ui/cartoes/Cartao.kt`, `CartaoTest.kt` (14 testes) e `docs/CONTRATO_CARTAO.md` (CG-0.2 do plano antigo) foram apagados por decisão do autor; a entrada de 12/11 que os descreve é histórico.
- **Não compilado nem testado aqui**; o CI decide.

## 12/11/2026 — pontos separados, prova de perícia, idade/sexo, vida nova, NPC e itens do corpo

Resumo completo em `docs/REGRAS_PROGRESSAO_E_CRIACAO.md`.

- **Vida nova:** quem renasce volta criança, com **7 anos**; quem assume um NPC recomeça com a **idade do NPC**. A morte anterior deixa de valer na simulação (`heroi.morte = nenhuma`).
- **NPC:** o Mestre define identidade, idade, sexo e informação pública ao apresentar o NPC (`create_npc`); o jogador só vê o público e o que descobrir, e a ficha completa só se ele assumir o NPC.
- **Itens do corpo (LG-04):** fora de combate é só pegar; em combate gasta o turno, pede teste de destreza (`destreza` em `testes.txt`) e, se falhar, o adversário acerta o jogador (golpe garantido). Painel "Itens do corpo". Comando `TransferBodyItems`.

- MI-26: a criação da ficha pede a **idade em anos** (campo numérico) e o **sexo** (masculino/feminino) em vez da faixa jovem/adulto/veterano; os dois são obrigatórios. A idade é limitada à longevidade do povo ao iniciar a campanha (com aviso) e o sexo vira o fato `heroi.sexo`. Ficha antiga sem idade continua como adulto. Não compilado nem testado.

- Status (10 iniciais, trava no limite) e habilidades (2 iniciais) viraram duas árvores independentes, inclusive no motor (`AllocateInitialStats` e `GrantInitialAbilityPoints`).
- Perícias só ganham ponto pela prova dos níveis múltiplos de 5 (`nivel_missao_pericia|5`, `AdvanceSkillByTrial`); dificuldade = nível/5. Sem missão formal: o Mestre recebe o contexto PROGRESSÃO, costura a prova na história (vários testes) e, ao fim, propõe `skill_trial`, que o motor valida. Também lembra, na narrativa, pontos de status/habilidade novos. Mobs e missões comuns não dão ponto de perícia. Vantagens/desvantagens seguem o equilíbrio 1/1, 2/3, 3/5. **Não compilado nem testado aqui**; o CI decide.

## 09/11/2026 — CG-0.1 e CG-0.2 (contrato do cartão)

- CG-0.1 concluído: todas as decisões do plano de criação guiada registradas (D-CG-10 adiada).
- CG-0.2: novo `app/.../ui/cartoes/Cartao.kt` (`Cartao`, `TipoCartao`, `SeloCartao`, `EstadoCartao`, `ResumoBonus`) e `CartaoTest.kt` (14 testes), mais `docs/CONTRATO_CARTAO.md`. Kotlin puro, ainda sem uso na interface. **Não compilado nem testado aqui**; o CI decide.

## 09/11/2026 — decisões D-CG-12 e D-CG-13

- `PLANO_CRIACAO_GUIADA_E_CARTOES.md`: imagens geradas sob demanda com cache, pré-geração opcional e pacote importável; provedor de imagem atrás de uma abstração compatível com `/images/generations`, escolhido depois de testar 10 cartões. Todas as decisões do plano fechadas (D-CG-10 adiada até o CG-9.1). Só documentação.

## 09/11/2026 — decisões D-CG-07, D-CG-08 e D-CG-09; módulo de imagens

- `PLANO_CRIACAO_GUIADA_E_CARTOES.md`: arte dos cartões **gerada por IA dentro do app desde o início** (novo módulo **M12 / Fase 1B**, submódulos CG-12.1 a CG-12.12: provedor de imagem, cache, fila, fallback, custo e cota, privacidade, retrato); 6 heróis prontos por mundo; rascunho da criação em tabela nova da mesma base. D-CG-10 adiada até o CG-9.1. Novas pendentes: D-CG-12 e D-CG-13. Só documentação.

## 09/11/2026 — decisões D-CG-02, D-CG-06 e D-CG-11

- `PLANO_CRIACAO_GUIADA_E_CARTOES.md`: "Crônicas" na lista de salvos e "campanha" no resto; conceitos de classe amaldiçoada só no Modo avançado, com aviso e desligados por padrão; taxonomia aprovada como rascunho, com ajustes no CG-0.7. Só documentação.

## 09/11/2026 — decisões D-CG-01, D-CG-03 e D-CG-05

- `PLANO_CRIACAO_GUIADA_E_CARTOES.md`: navegação mantém as abas atuais com **Criar** como ação principal; ordem dos passos Modo → Mundo → Herói → Povo → Classe → Profissão → Idade → Nome → Aparência; História guiada (mestre protege o cânone) × Criativo livre (jogador propõe fatos do mundo). Só documentação.

## 09/11/2026 — raça Orcano passa a se chamar Orc

- Nome de exibição trocado de **Orcano** para **Orc** (sub-raças: Orc das Estepes, Orc das Matas) no catálogo, no mundo Mythralis, nas fichas de NPC, nos CSVs e em `AeltharynWorld.kt`. Os **ids não mudaram** (`orcano`, `orcano-das-estepes`), então saves e referências continuam válidos. Os históricos (`CHANGELOG.md`, `DECISOES.md`) mantêm o nome antigo; "Meio-Orcão" ficou como estava.
- Como o molde de Mythralis é conferido por SHA-256, foram regenerados com as ferramentas do projeto: manifesto do molde (hash `1e28129df4b3f41a`, antes `f11f1c120acc99b1`), `saidas/validacao-mundo.txt` e os seis arquivos de vetores de conformidade (`vetores-estado`, `-rng-json`, `-motores-mundo`, `-motores-pessoas`, `-simulador`, `-lote`).
- Verificado aqui: catálogos válidos, 62 testes Python passando, `exportar_molde.py --verificar` OK. **Não verificado:** compilação e testes Kotlin (`:world`, conformidade com os novos vetores); o CI decide.

## 09/11/2026 — Orcano passa a se chamar Orc

- Nome de exibição trocado de **Orcano** para **Orc** (sub-raças: Orc das Estepes, Orc das Matas; plurais e femininos ajustados) no catálogo do sistema próprio, no catálogo do Mythralis e nos textos do mundo (≈420 ocorrências em 63 arquivos). **Os ids não mudaram** (`orcano`, `orcano-das-estepes`, `orcano-das-matas`), então saves e referências seguem valendo. `CHANGELOG.md` e `DECISOES.md` mantêm o nome antigo (histórico). "Meio-Orcão" não foi alterado.
- Como o hash do molde cobre esses arquivos, foram regenerados com as ferramentas do projeto: `manifesto.txt` (molde `f11f1c12…` → `1e28129d…`), `validacao-mundo.txt` e os seis arquivos de vetores de conformidade (`exportar_vetores.py`, `--simulador` e `--lote`). README do Mythralis atualizado.
- Verificado localmente: JSON dos catálogos válidos, 62 testes Python OK, `exportar_molde.py --verificar` OK. **Não** compilado nem executado no Kotlin: o CI decide.

## 09/11/2026 — plano de criação guiada, cartões e taxonomia

- Novo `docs/PLANO_CRIACAO_GUIADA_E_CARTOES.md`: fases F0 a F9, módulos M0 a M11 e submódulos `CG-x.y` (assistente em passos, cartões de raças, sub-raças, híbridos, classes, profissões e mundos, heróis prontos, Jogo rápido, navegação, aparência, voz). Decisão D-CG-04: navegação em três níveis (categoria → subgrupo → cartão), adaptativa.
- Novos `docs/catalogo/TAXONOMIA_CLASSES_PROFISSOES_RACAS.md` e `taxonomia-proposta.json` (rascunho: 50 classes, 104 profissões e 50 raças classificadas, sem repetição).
- Só documentação; nada implementado nem compilado.

## 09/11/2026 — provedores gratuitos pré-configurados

- Config: **OpenRouter (grátis)** e **Groq (grátis)** só pedem a chave; **Buscar modelos gratuitos** lista os modelos gratuitos de texto e a jogada passa sozinha para o próximo quando um esgota ou sai do ar (`FallbackProvider`, `ModelDiscovery`, `ProviderPreset`, `ProviderFactory.buildFreeFallback`, `HttpTransport.get`). Guia em `docs/PROVEDORES_GRATUITOS.md`. Modo antigo em **Personalizado**.
- Testes do E2E que digitam o endpoint passaram a tocar em **Personalizado** antes. Novos testes JVM em `FreeProvidersTest`.
- CI: `:data:connectedDebugAndroidTest` (migrações Room) agora falha o job do E2E.
- A validação automatizada e a geração do APK debug desta entrega são feitas pelo workflow Android CI associado ao commit.

## 09/11/2026 — CI e E2E

- `android-ci.yml` reorganizado em três jobs (motor Python, estilo/testes/APK, E2E), com disparo em qualquer push e manual com opções; `tools/dispara-ci.sh` e seção "Como disparar o CI" em `docs/VALIDACAO_CI.md`. Configuração apenas; MI-23 e MI-24 seguem pendentes até uma execução verde.

## 09/11/2026 — decisões do proprietário

- Registradas em `PLANO_RPG_SOLO.md` §5 (itens 10 a 17): teto de empilhamento de +3 por escopo (só fontes do catálogo), vantagens dobrando, XP N-04 confirmado, conjuntos por faixa de nível, teto +3 da Sorte em testes, PV do chefe validado pelo motor (×2 a ×3), custos de PM da árvore reduzidos e pontos iniciais mantidos. Só documentação; nada compilado.

# Changelog

## 2026-11-09 — app: idade do herói na criação da ficha (MI-26, pendência; não compilado)

- `app`: `FaixaIdade` (jovem 20%, adulto 40%, veterano 70% da `vida_max` do povo), `CharacterChoices.ageBand` (JSON), seletor em `CharactersScreen` (+5 strings) e `AppModel.applyHeroAgeFromFicha` no `activate` (classe pela raça/sub-raça; `setHeroAge` no dia do mundo). 🔶 ASSUMINDO: vazio = adulto; sem mundo ou povo sem idade, nada é definido.
- **Validação:** nenhuma; nada compilado nem testado. Faixa ainda não aparece na biblioteca de fichas. Documentação: `docs/PLANO_INTEGRACAO_MYTHRALIS.md` (MI-26) e `README.md`.

## 2026-11-09 — docs: fechamento documental da Fase 25 (MI-25) e pendências MI-23/MI-24

- Decisão do autor: documentar MI-23 (desempenho em aparelho) e MI-24 (suíte, E2E e CI) como pendências e seguir. Ambos ⏸: exigem aparelho Android e Gradle com rede, ausentes no ambiente; nada medido nem executado; teto da D-I6 inalterado. MI-25 🟡 (documentação atualizada em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md`, `README.md` e `Mythralis/plano/INTEGRACAO_FUTURA_RPG_SOLO.md`).
- **Validação:** nenhuma; sem código alterado. Sem marco de código restante nas Fases 21 a 25.

## 2026-11-09 — engine/app: morte do herói na simulação (MI-27, não compilado)

- `engine`: comando `MarkHeroDead` (só o herói vivo; `EntityDied` sem autor). `app`: `IdadeHeroi.previsaoDeMorte/resumoDaMorte`, `TimeSimulationController(morteDoHeroi)` encerra o período no dia da morte (`Concluido`/`Aplicado` com `MorteHeroi`), `AppModel.heroDeathIn/heroDeathSummary` e cartão "O herói morreu" na tela com as opções do M-04 (renascer, assumir NPC, encerrar). 🔶 ASSUMINDO: morte decidida antes da execução (motor `heroi` independente do mundo); Desfazer some depois de escolher uma opção do legado; renascer/assumir não reinicia a idade.
- **Validação:** nenhuma; nada compilado nem testado (testes no fim da Fase 22). Sem recuperar itens do corpo (LG-04). Documentação: MI-27 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`. Progresso da integração: 24 de 27 marcos escritos; progresso geral do projeto não recalculado (o plano mantém a estimativa anterior de ≈79%).

## 2026-11-09 — world/app: idade do herói (MI-26, não compilado)

- `world`: `MotorHeroi.kt` (envelhecimento, doença da idade e morte natural pela longevidade do povo, gerador próprio, fora dos hashes do mundo). `app`: `IdadeHeroi.kt` (fatos `heroi.*`), `AppModel.setHeroAge`, motor rodando no lote de Aplicar, `MythralisRuntime.dinamica()`. 🔶 ASSUMINDO: fatos em vez de campo na entidade; classe passada por quem chama; morte só registrada (MI-27).
- **Validação:** nenhuma; nada compilado nem testado (testes no fim da Fase 22). Falta o campo de idade na tela de criação. Documentação: MI-26 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-09 — engine/app: vida fora de cena (MI-22, não compilado)

- `engine`: comando `MarkNpcDead`. `app`: `VidaForaDeCena.kt` (NPC morto no mundo vira morto na campanha, no lote de Aplicar e em `instantiateCity`). 🔶 ASSUMINDO: só morte de NPCs já instanciados; sem memória entre campanhas (MP-03).
- **Validação:** nenhuma; nada compilado nem testado (testes no fim da Fase 22). Documentação: MI-22 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-09 — world/ai/app: cânone do mundo (MI-21, não compilado)

- `world`: `CanonMundo.kt` (fatos de vida/morte e governante ligados ao delta; `recusa`, `recusaNpc`); `ContextoMestre` mostra o cânone. `ai`: `CanonGuard` no `TurnRunner` (recusa `record_fact` que contradiz o cânone ou usa chave reservada, e `create_npc` de NPC morto). `app`: `CanonCampanha.kt` (ORIGINAL por delta, `divergir`) e ligação no `AppModel`. 🔶 ASSUMINDO: só vida/morte e governante; contradição por chave; crônica de até 500 linhas.
- **Validação:** nenhuma; nada compilado nem testado (testes no fim da Fase 22). Documentação: MI-21 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-09 — world/ai/app: contexto do mestre (MI-20, não compilado)

- `world`: `ContextoMestre.kt` (resumos do molde da cidade, NPCs e facções da cena, presentes vivos e rumores, em ordem de prioridade e até 600 tokens). `ai`: `ContextInput`/`PlayInput.mundoContext` e parâmetro do `PlayController` (seção cortável pelo orçamento). `app`: `AppModel.mundoContextForScene` (lugar atual + último snapshot, com cache). 🔶 ASSUMINDO: escolha pelas entidades da cena, só `camada_max` = `local`; NPC sem resumo entra pelo conceito.
- **Validação:** nenhuma; nada compilado nem testado (testes no fim da Fase 22). Contradição da IA com o mundo fica para o MI-21. Documentação: MI-20 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-08 — world/app: Ecos viram rumores (MI-19, não compilado)

- `world`: `RumoresEcos.kt` (`VersaoRumor`, `Rumor`, leitura do estado `eco.*`); `CenaInstanciavel.rumores`. `app`: `InstanciacaoCampanha` grava `mundo.rumor.<eco>@<cidade>`. 🔶 ASSUMINDO: confirmado = exata, alegado = exagerada, rumor = falsa; sem restrito/secreto; janela de 1 ano; até 5 rumores.
- **Validação:** nenhuma; nada compilado nem testado (testes no fim da Fase 22). Reconhecimento do herói fica para o MI-26. Documentação: MI-19 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-08 — world/app: instanciação sob demanda (MI-18, não compilado)

- `world`: `InstanciacaoCena.kt` (seleção do necessário de uma cidade a partir do molde e do último snapshot). `app`: `InstanciacaoCampanha.kt` (lote idempotente de local, NPCs e fatos de facção) e `AppModel.instantiateCity`. 🔶 ASSUMINDO: até 5 NPCs e 3 facções; facções como fatos; NPCs sem ficha mecânica.
- **Validação:** nenhuma; nada compilado nem testado (testes no fim da Fase 22). Sem gatilho de cena ainda (MI-19/MI-20). Documentação: MI-18 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-08 — app: aplicar à campanha (MI-17, não compilado)

- `app`: `AplicacaoSimulacao.kt` (lote de `AdvanceDays` e `RecordFact` por `executeAll`, `LoteAplicado`, desfazer por `rollbackTo`), `AppModel.applySimulation`/`undoSimulation`, estado `Aplicado` no `TimeSimulationController` e botões Aplicar/Desfazer na tela. 🔶 ASSUMINDO: os efeitos entram como fatos até o MI-18.
- **Validação:** nenhuma; nada compilado nem testado (testes no fim da Fase 22). Limite conhecido: `GameLoop.undo` pode levar o lote sem reverter o mundo. Documentação: MI-17 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-08 — world/app: feed de eventos por nível e resumo final (MI-16, não compilado)

- `world`: `ResumoNiveis.kt` (porta de `gerar_niveis` e `texto`, com `PyTexto`), `FeedPeriodo.kt` (`AcumuladorFeed`, `EventoFeed`, `ResumoDecada`, `ResumoPeriodo`, `FeedSimulacao`) e `Niveis.aprender`. `app`: `TimeSimulationController.feed` e cartões de marcos, década e resumo na tela. 🔶 ASSUMINDO as definições de pacto novo, reino caído, NPC principal e empossado (ver o plano).
- **Validação:** nenhuma; nada compilado nem testado; a conformidade de `niveis.md` com o Python fica para o fim da Fase 22. Documentação: MI-16 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-08 — app: tela Passar o tempo (MI-15, não compilado)

- `app`: `TimeSimulationScreen.kt`, `SimulationPeriods.kt` e `MythralisRuntime.kt` (fábrica concreta do simulador); `AppModel.activeWorld()`/`worldStoreForSimulation()`; botão no topo da aba Jogar (`PlayScreen`). `TimeSimulationController.descartar()` passa a valer também após erro. 🔶 ASSUMINDO: "1 era" = 120 anos; calendário na contagem base; textos fixos em português.
- **Validação:** nenhuma; nada compilado nem testado (testes no fim da Fase 22); TalkBack e contraste não revisados em aparelho. Sem feed (MI-16) nem aplicar (MI-17). Documentação: MI-15 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-08 — app: velocidade de exibição 1x/5x/10x (MI-14, não compilado)

- `app`: `ui/SimulationPlayback.kt` (`VelocidadeSimulacao`, `QuadroExibicao`, `ExibicaoSimulacao`). A exibição segue o dia já calculado e espera o cálculo se ele atrasar; o controlador não muda e não conhece a velocidade. 🔶 ASSUMINDO: período curto = até 91 dias, mostrado de uma vez; aparelho lento após 2 s de espera.
- **Validação:** nenhuma; nada compilado nem testado (testes no fim da Fase 22). Sem tela ainda. Documentação: MI-14 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-08 — app: TimeSimulationController (MI-13, não compilado)

- `app`: `ui/TimeSimulationController.kt` (`SimuladorFabrica`, `EstadoSimulacao`, `ProgressoSimulacao`). Execução por blocos em `Dispatchers.Default`, gravação de snapshot e crônica filtrada a cada bloco, pausa/retomada/cancelamento/parada em marco na fronteira do bloco. 🔶 ASSUMINDO: cancelar volta ao bloco em que a execução começou; marco = delta de nível 1.
- **Validação:** nenhuma; nada compilado nem testado (testes no fim da Fase 22). Sem tela nem fábrica concreta do simulador no `app` ainda. Documentação: MI-13 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-08 — world/data: ramificação de mundo (MI-12, não compilado)

- `world`: `RamificacaoMundo.kt` (`ModoMundo`: cânone compartilhado, linha do tempo alternativa, cópia independente). `MundoStore.ramificar` copia um snapshot e a crônica anterior para um mundo novo; `RoomMundoStore` e os DAOs implementam. Sem mudança de esquema; 🔶 ASSUMINDO que o modo vai nos fatos da campanha (`mundo.modo`).
- **Validação:** nenhuma; nada compilado nem testado (testes no fim da Fase 22). A tela de nova campanha ainda não usa a API. Documentação: MI-12 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-08 — world/data: retomada, janela de retenção e espaço em disco do mundo (MI-11, não compilado)

- `world`: `RetencaoMundo.kt` com `PoliticaRetencao` (🔶 ASSUMINDO último século de crônica e 5 snapshots), `RetencaoMundo.limpar`/`limparOrfaos` e `RetomadaMundo.retomar` (continua do último snapshot e realinha o progresso se estiver à frente). `MundoStore` ganhou `espaco`, `podarSnapshots`, `podarCronica` e `apagarMundo` (só sem campanhas); `RoomMundoStore` e os DAOs implementam. Sem mudança de esquema.
- **Validação:** nenhuma; nada compilado nem testado (testes no fim da Fase 22). Nada chama as novas funções ainda (MI-13 e MI-15). Documentação: MI-11 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-08 — Room v11: mundo, snapshots, crônica filtrada e vínculo campanha → mundo (MI-10, não compilado)

- `data`: tabelas `mundos`, `mundo_snapshots`, `mundo_cronica` e `campanha_mundo`; migração explícita 10 → 11 (só cria tabelas; sem `fallbackToDestructiveMigration`); DAOs novos e `RoomMundoStore`, que implementa o `MundoStore` do `world`. `world`: `MundoStore.kt` (registros, `FiltroCronica` e a interface). `app`: `AppModel.activate` cria o mundo da campanha e o vínculo quando a campanha nasce com Mythralis.
- O módulo `data` passa a depender de `:world`. `mundos` usa INSERT/UPDATE (não REPLACE) para não apagar dados dependentes em cascata.
- **Validação:** nenhuma; nada compilado nem testado. O esquema `11.json` será gerado pelo build e precisa ser commitado; o teste de migração 10 → 11 fica para o fim da Fase 22. Nada grava snapshot ainda (MI-13); retenção e limpeza são o MI-11.

## 2026-11-08 — world: molde no app e escolha do mundo na nova campanha (MI-09, não compilado)

- `world`: `WorldTemplate`, `OrigemMundo`, `ReinoResumo` e `WorldTemplates.mythralis` (resumo do molde: 5 reinos, cidades, NPCs, facções e hashes). `rules`: `WorldOptions` (mundo próprio, Aeltharyn, Mythralis e "mundo anterior", este indisponível até o MI-10/MI-12) e `CampaignStarter` com `worldId = "world.mythralis"`, que grava o vínculo campanha → mundo em fatos (`mundo.id`, `mundo.molde_hash` e outros). `app`: a nova campanha mostra a lista "Mundo da campanha".
- **O `app` agora depende do `:world`** (`implementation(project(":world"))`; `rules` usa `api`). Antes disso não havia ligação.
- **Validação:** nenhuma; nada foi compilado nem testado (sem Gradle/Android SDK aqui; testes ficam para o fim da Fase 22). Cidades, NPCs e facções ainda não entram na campanha (MI-18) e o Room v11 é o MI-10.
- Documentação: MI-09 🟡 em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-08 — documentação sincronizada com o estado real da integração Mythralis

- `README.md`, `Mythralis/README.md`, `docs/PLANO_INTEGRACAO_MYTHRALIS.md` e `PLANO_RPG_SOLO.md` deixaram de dizer que a integração é "só plano" ou que "nada foi implementado": o módulo `:world` (MI-01 a MI-08), o molde exportado em `rules/src/main/resources/mundos/mythralis/` e os testes de conformidade já estão no repositório.
- **Distinção técnica registrada:** `:world` está em `settings.gradle.kts`, mas o `app` não declara `project(":world")` e nenhum código do app referencia `dev.rpgsolo.world`. A ligação com o app (Room v11, tela Simulação de tempo, campanha) começa só na MI-09.
- A falha de compilação de `:world:test` em `Dinamica.kt:98` (comentário não fechado) citada na entrada "MI-08" abaixo está corrigida no código atual; as entradas MI-08 e anteriores continuam como histórico do momento em que foram escritas.
- Verificado nesta atualização: suíte Python do motor, `python3 -m unittest discover -s Mythralis/motor/testes`, 62 testes OK em 136,9 s; varredura estática sem comentário de bloco desbalanceado em `world/`. **Não verificado aqui:** `:world:test`, `ktlintCheck` e `./gradlew test` (sem Gradle nem Android SDK neste ambiente); nenhum CI GitHub após `036d445`. A Fase 21 segue não aceita até `:world:test` passar no CI.

## 2026-11-08 — auditoria de escopos mecânicos do catálogo

- Os 17 escopos usados pelos `mechanicalEffects` foram comparados com o pacote próprio; nenhum escopo inválido foi encontrado.
- Adicionado teste automático cobrindo raças, sub-raças, híbridos, classes e profissões.
- `:app:testDebugUnitTest` foi tentado, mas o sandbox não possui Android SDK configurado; o bloqueio foi documentado.

## 2026-11-08 — política de equivalência dos efeitos do catálogo

- Aplicada a política A: efeitos com `effectId` distinto acumulam; somente a mesma declaração é deduplicada. Não se infere equivalência entre catálogo e `TraitBonus` por escopo/valor.
- `selectedCatalogBonuses` deixou de comprimir efeitos do catálogo pelo maior valor e passou a preservar declarações distintas.
- Adicionados testes de acumulação e deduplicação; `./gradlew :rules:test` continua verde, e a validação do módulo `app` aguarda Android SDK/CI.

## 2026-11-08 — competências e traços do catálogo

- Preenchidas as 50 classes e 104 profissões com exatamente 2 `competencies` e 2 `traits` originais por entrada, totalizando 616 frases únicas.
- Os campos são descritivos e não concedem bônus automaticamente; `mechanicalEffects` permaneceu separado e semanticamente intacto.
- Validação: `./gradlew :rules:test` passou com JDK 17 em 8s.
- A decisão e a auditoria estão registradas em `docs/relatorios/auditoria-catalogo-2026-11-08.md`.

## 2026-11-08 — auditoria inicial do catálogo de personagem

- Auditoria estática concluída em modelos, carregador, validador, persistência e telas de raça, sub-raça, classe e profissão.
- O JSON canônico contém 50 raças, 50 sub-raças, 20 híbridos, 50 classes e 104 profissões; não foram encontrados IDs duplicados, campos de resumo/lore ausentes ou `parentRaceId` inválidos.
- Lacuna registrada: `competencies` e `traits` estão vazios nas classes e profissões. Os efeitos mecânicos já declarados serão revisados antes de qualquer novo bônus; nenhuma regra foi inventada nesta etapa.
- Relatório: `docs/relatorios/auditoria-catalogo-2026-11-08.md`.

## 2026-11-08 — validação da Mecânica de dados (M-06.6)

- A suíte JVM dos módulos `engine`, `ai` e `rules` passou com JDK 17: `./gradlew :engine:test :ai:test :rules:test` terminou com `BUILD SUCCESSFUL` em 1min25s.
- A suíte completa `./gradlew test` não pôde iniciar os testes de `app` porque este sandbox não possui Android SDK (`ANDROID_HOME`/`sdk.dir`). Nenhuma falha de código foi identificada nesta etapa; a validação Android continua reservada ao CI.
- Documentação atualizada em `PLANO_RPG_SOLO.md` e `docs/VALIDACAO_CI.md`.

## 2026-11-08 — world: testes de conformidade Kotlin × Python e lote de 20 sementes (MI-08, validação parcial)

> **Registro histórico.** Os resultados de Gradle e ktlint abaixo descrevem as tentativas feitas antes das correções (a falha em `Dinamica.kt:98` já foi corrigida); o estado atual está na entrada "documentação sincronizada", acima.

- `world/src/test/kotlin`: `Conformidade` (apoio) e `RngJsonConformidadeTest`, `EstadoConformidadeTest`, `MotoresConformidadeTest`, `SimuladorConformidadeTest` (500 anos × 3 sementes e retomada por snapshot), `ValidadorConformidadeTest` (0 erro, 20 avisos, relatório idêntico) e `LoteConformidadeTest` (sementes 1 a 20 × 500 anos, hashes e métricas da seção 14). `world/build.gradle.kts`: recursos do molde de `rules` no classpath de teste e heap de 1 GB.
- `Mythralis/motor/exportar_vetores.py --lote` gera `vetores-lote.txt` (Python; ≈ 2 min por semente). `vetores-lote.txt` gerado (HDR + 20 linhas `LOTE`); `LOTE_CACHE` permite retomar a geração.
- **Validação Python local:** `python3 -m unittest discover -s Mythralis/motor/testes -v` passou: 62 testes em 97,743 s; houve dois `ResourceWarning` de arquivos não fechados em `test_f8.py`.
- **Validação Kotlin/Gradle:** `./gradlew --no-daemon test` não chegou aos testes do app por ausência do Android SDK (`ANDROID_HOME`/`sdk.dir`). Com JDK 17, `./gradlew --no-daemon :world:test` falhou ao compilar em `world/src/main/kotlin/dev/rpgsolo/world/Dinamica.kt:98` (comentário não fechado), com referências não resolvidas subsequentes em `Invariantes.kt`, `MotoresMundo.kt` e `MotoresPessoas.kt`.
- **Lint/CI:** `./gradlew --no-daemon ktlintCheck :world:test` parou no `ktlintCheck` por erros de indentação já existentes em `engine/AeltharynWorld.kt`; por isso, esse comando não executou `:world:test`. Nenhum CI GitHub foi executado. MI-08 e a aceitação da Fase 21 permanecem parciais até corrigir a compilação e validar o módulo.
- Documentação: resultados e pendências de MI-08 registrados em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, item 7 da seção 9 de `PLANO_RPG_SOLO.md` e `README.md`.

## 2026-11-08 — world: simulador em blocos, invariantes, níveis e retomada (MI-07, não compilado)


- `world`: `Invariantes` (I-01 a I-28 por delta, estado e bloco), `Niveis`/`ReinosMapa`, `Simulador` com blocos, check de saúde (`BlocoSaude`), `relatorioInvariantes()` e retomada por `Snapshot` (`Estado.doSnapshot`, `Cronica.continuar`).
- `Mythralis/motor/exportar_vetores.py --simulador` gera `vetores-simulador.txt` (3 sementes × 500 anos: saúde por bloco, pontos a cada 50 anos, hash de `invariantes.txt`). Saída determinística.
- **Validação:** só o gerador de vetores foi executado (Python). Nenhum Kotlin compilado nem testado; comparação com o Python no MI-08.
- Documentação: MI-07 ✅ em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, item 7 da seção 9 de `PLANO_RPG_SOLO.md`, `README.md`.

## 2026-11-08 — world: motores de mundo (MI-06, não compilado)

- `world`: `MotoresMundo.kt` com `Politica`, `Economia`, `Ecos`, `Misterios`, `Diplomacia`, `Fronteira`, `Guerra` e `Povos` (portas literais dos motores Python) e `Motores.pessoas`/`Motores.todos` (12 motores).
- `Mythralis/motor/exportar_vetores.py` gera `vetores-motores-mundo.txt` (3 sementes × 100 anos, ponto a cada 10 anos com hash da crônica e do estado). Saída determinística; demais vetores inalterados.
- **Validação:** só o gerador de vetores foi executado (Python). Nenhum Kotlin compilado nem testado; comparação com o Python no MI-08.
- Documentação: MI-06 ✅ em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, item 7 da seção 9 de `PLANO_RPG_SOLO.md`, `README.md`.

## 2026-11-08 — world: dinâmica e motores de pessoas (MI-05, não compilado)

- `world`: `Dinamica` (+ `Dinamica.hash`), `Motor`/`Ctx`/`DeltaRascunho`, `Nomes`, `Demografia`, `Sucessao`, `Relogios`, `Eventos` e `Simulador` (núcleo: laço por dia, semente por motor, emissão, notificações por contador).
- `Mythralis/motor/exportar_vetores.py` gera `vetores-motores-pessoas.txt` (3 sementes × 10 anos, ponto por ano com hash da crônica e do estado). Saída determinística.
- **Validação:** só o gerador de vetores foi executado (Python). Nenhum Kotlin compilado nem testado; comparação com o Python no MI-08.
- Documentação: MI-05 ✅ em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, item 7 da seção 9 de `PLANO_RPG_SOLO.md`, `README.md`.

## 2026-11-08 — world: calendário, estado, crônica e importância (MI-04, não compilado)

- `world`: `CalendarioReino` com datas, luas e estações; `Importancia`; `Estado` (do molde, aplicar deltas, Ecos, hash); `Cronica` com hash encadeado em fluxo; `Valores` (igualdade, cópia e leitura de JSON). `DinamicaEstado` é a interface que o MI-05 implementa.
- `Mythralis/motor/exportar_vetores.py` gera também `vetores-estado.txt` (147 vetores do Python: datas, hash do estado inicial com e sem dinâmica, 24 deltas com importância e hash). Saída determinística.
- **Validação:** só o gerador de vetores foi executado (Python). Nenhum Kotlin compilado nem testado (testes só ao fim da Fase 21). Hash com dinâmica e de 1 ano ficam para o MI-05.
- Documentação: MI-04 ✅ em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, item 7 da seção 9 de `PLANO_RPG_SOLO.md`, `README.md`.

## 2026-11-08 — world: RNG idêntico ao Python e JSON canônico com sha256 (MI-03, não compilado)

- `world` (`dev.rpgsolo.world`): `PythonRandom` (MT19937 com semeadura `init_by_array` do CPython 3.12; `random`, `getrandbits`, `randrange`, `randint`, `choice`; semente do dia do simulador), `Hash` (`sha256`, `encadear`) e `JsonCanonico` (mesmo texto de `json.dumps` com `sort_keys`, `ensure_ascii=False` e separadores compactos).
- `Mythralis/motor/exportar_vetores.py` (novo): gera `world/src/test/resources/conformidade/vetores-rng-json.txt` (276 vetores do Python; saída determinística). A comparação automática com o Kotlin é a MI-08.
- **Validação:** só o gerador de vetores foi executado (Python). Nada de Kotlin compilado nem testado (sem Gradle neste ambiente; testes só ao fim da Fase 21).
- Documentação: MI-03 ✅ em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`, item 7 da seção 9 de `PLANO_RPG_SOLO.md`, `README.md`.

## 2026-11-08 — world: carregador e validador do molde em Kotlin (MI-02, não compilado)

- `world` (novo código, pacote `dev.rpgsolo.world`): `TabelaMolde`, `CarregadorMolde`, `MundoMolde`/`CatalogoPersonagem`, `CalendarioReino` (validade), `DinamicaMinima`, `MoldeFonte` (classpath e mapa) e `ValidadorMundo` com W-00 a W-09, portados de `carregador.py`, `validador.py`, `calendario.py` e `validar_mundo.py` (mesmas regras, textos e ordem). O carregador confere o sha256 do molde contra o manifesto. `world/build.gradle.kts` ganhou `kotlinx-serialization-json`.
- `Mythralis/motor/exportar_molde.py`: grava `derivados/subracas-em-prosa.txt` (sub-raças citadas na prosa dos reinos, que não vai no app) e o lista no manifesto (tipo `derivado`, `arquivos_derivados=1`); `--verificar` confere o arquivo contra a prosa de origem. Hash do molde inalterado (`f11f1c120acc99b1`). `MoldeManifesto` aceita o tipo `derivado`.
- `Mythralis/plano/DECISOES.md`: D-183 (autor mantém o nome "Mythralis").
- **Validação:** só o exportador foi executado (Python, conferido). Nenhum Kotlin foi compilado nem testado (sem Gradle neste ambiente; testes só ao fim da Fase 21, MI-08). Faltam compilar, ktlint e comparar o relatório do Kotlin com `saidas/validacao-mundo.txt` (0 erros, 20 avisos).
- Documentação: MI-02 ✅ em `docs/PLANO_INTEGRACAO_MYTHRALIS.md` (com as mudanças e as suposições), item 7 da seção 9 de `PLANO_RPG_SOLO.md`, `README.md`.

## 2026-11-08 — world/Mythralis: módulo `world` e exportação do molde (MI-01, Kotlin não compilado)

- `Mythralis/motor/exportar_molde.py` (novo): exporta o molde (120 arquivos) e a dinâmica (13) para `rules/src/main/resources/mundos/mythralis/`, byte a byte e com os mesmos caminhos relativos de `Mythralis/`; gera `manifesto.txt` determinístico (hash do molde, hash da dinâmica, contagens, sha256 por arquivo na ordem do hash). `--verificar` confere destino, manifesto, carregador Python e `saidas/validacao-mundo.txt`.
- Resultado da execução: hash do molde `f11f1c120acc99b1`, igual ao `validacao-mundo.txt`; segunda execução gera manifesto idêntico; adulteração de um arquivo é detectada.
- `world/` (novo módulo Gradle, Kotlin puro, JVM 17) com `MoldeManifesto` e `ArquivoMolde` (leitura do manifesto, com validação de formato e contagens); `settings.gradle.kts` inclui `:world`.
- `.gitattributes` (novo): `-text` na pasta exportada, porque o hash depende dos bytes exatos (D-I2).
- Correção de documentação: o MI-02 dizia "19 avisos"; o `validacao-mundo.txt` registra 20 (0 erros).
- **Validação:** só o exportador foi executado (Python). Nada de Kotlin foi compilado nem testado (sem Gradle neste ambiente; regra do projeto: testes só ao fim da Fase 21). Falta rodar o CI (ktlint inclusive no novo módulo).
- Documentação: MI-01 ✅ e nota de andamento em `docs/PLANO_INTEGRACAO_MYTHRALIS.md`; item 7 da seção 9 de `PLANO_RPG_SOLO.md`; `README.md`.

## 2026-11-08 — engine/rules: regra de pontos dos testes alinhada ao documento (M-06.6, não compilado)

- Decisão do autor: cada ponto soma uma face, contando o zero (1 ponto no d6 vence com 5–6, 33%). `pointFaces` (`engine/.../Check.kt`) usava `max(pontos, 1)` e agora usa `min(max(pontos, 0) + 1, lados − 1)`, como `docs/MECANICA_DADOS.md` e `tools/simulate_checks.py` já descreviam. O ataque por `POINTS` no `GameEngine` usa a mesma função; o rótulo "já no máximo neste dado" passa a valer com 2 pontos no d4 e 4 no d6.
- Testes: `PointCheckTest` (engine) e `PointCheckPackageTest` (rules) ajustados aos novos valores; três testes novos em `PointCheckTest` (tabela de faces do documento, chance calculada igual a faces ÷ lados, rótulo no máximo do dado). O simulador reproduz a tabela do documento (100 mil por célula).
- ASSUMINDO: nenhum outro teste depende da regra antiga (conferência estática por busca). **Validação:** nada compilado nem executado (sem Gradle neste ambiente); falta rodar o CI.
- Documentação: M-06.6 em `PLANO_RPG_SOLO.md`; item 1 da seção 9 concluído; item 4 e `README.md` corrigidos (N-25, companheiro e Tatuador já constam em código); tabela 14.2 do anexo de refinamentos atualizada.

## 2026-11-08 — plano único: planos restantes em ordem de complexidade (só documentação)

- `PLANO_RPG_SOLO.md`: nova seção 9 com os sete planos restantes do app, do mais simples ao mais complexo (dados, raças, árvores de habilidades, refinamentos N-01 a N-28, NPCs recorrentes, mundo pré-configurado, integração de Mythralis), com estado, pendências e dependências. Os planos da pasta `Mythralis/plano/` ficam fora.
- Os documentos `docs/PLANO_RACAS_E_SUBRACAS.md`, `PLANO_ARVORE_HABILIDADES.md`, `REFINAMENTOS_ATRIBUTOS_COMBATE.md`, `NPCS_RECORRENTES_MEMORIA_ENTRE_CAMPANHAS.md`, `MUNDO_PRECONFIGURADO.md` e `PLANO_INTEGRACAO_MYTHRALIS.md` ganharam aviso de anexo; `PLANO_DESENVOLVIMENTO.md` foi marcado como arquivado. Nada foi apagado. Nenhum código alterado; nada compilado.

## 2026-11-08 — sincronização da documentação (só documentação)

- `README.md`: estado de validação atualizado para o Android CI #40163269121 (25/10/2026, `036d445`: 894 testes JVM, 9 E2E, 6 instrumentados de `data`, APK de debug); lacunas conhecidas corrigidas (o sistema de atributos/combate/ofícios já foi compilado e testado nesse CI); nova seção sobre Mythralis e o plano de integração (Fases 21 a 25).
- `PLANO_RPG_SOLO.md`: nota de estado de validação no topo, texto da seção 3.11 sem repetições e esclarecimento sobre `docs/PLANO_DESENVOLVIMENTO.md`, que continua no repositório como histórico.
- `Mythralis/README.md`, `Mythralis/plano/PLANO_MOTOR_MYTHRALIS.md` e `Mythralis/CHANGELOG.md`: estado do motor corrigido (F0 a F9 concluídas, D-180 a D-182; não está mais "aguardando aprovação das decisões D-M") e ponteiro para o plano de integração.
- `docs/PLANO_INTEGRACAO_MYTHRALIS.md`: frase repetida em D-I2 removida.
- Este `CHANGELOG.md`: as duas entradas de 08/11 estavam no meio do arquivo (após 21/10) e foram movidas para o topo. Nenhum código, teste ou CI alterado; nada foi compilado nesta etapa.

## 2026-11-08 — decisões do plano de integração fechadas

- Autor decidiu: D-I2 resultado idêntico ao Python; D-I5 herói envelhece e pode morrer (MI-26 e MI-27 novos); D-I6 teto de 120 anos para "1 era"; D-I7 1x = 1 ano de mundo por segundo; botão no painel "Passar o tempo" da aba Jogar. `docs/PLANO_INTEGRACAO_MYTHRALIS.md` e `PLANO_RPG_SOLO.md` atualizados; só documentação.

## 2026-11-08 — plano de integração do motor de Mythralis

- Novo `docs/PLANO_INTEGRACAO_MYTHRALIS.md`: Fases 21 a 25 (MI-01 a MI-27; D-I2 idêntico ao Python e D-I5 herói envelhece e morre, decididas pelo autor), tela Simulação de tempo (1 dia a 1 era, 1x/5x/10x), decisões D-I1 a D-I8 e riscos. `PLANO_RPG_SOLO.md` ganhou a seção 3.11. Só documentação; nada compilado.

## 2026-10-25 — instalação de NPCs vivos de Aeltharyn

- A instalação do reino agora cria as 10 cidades, rotas, sete relógios, 37 entidades NPC vivas e seus dossiês privados no log de eventos da campanha.
- As 14 figuras históricas mortas ou desaparecidas continuam disponíveis no catálogo narrativo, mas não são criadas como NPCs ativos.
- A instalação recusa colisões de IDs com NPCs já existentes, preservando a consistência do catálogo.
- Teste de instalação ampliado para conferir a quantidade de NPCs e a correspondência exata entre entidades ativas e dossiês.
- CI em execução; persistência e integração só serão consideradas aprovadas depois de testes verdes.

## 2026-10-25 — cobertura de referências por povo em Aeltharyn

- Ampliado o catálogo tipado de 30 para 51 figuras, mantendo o foco em elfos e 15 povos/linhagens próximos, não nas 50 raças do catálogo completo.
- A validação estrutural agora exige que cada uma das dez cidades e cada um dos 16 povos/linhagens tenha referência de herói, guardião e benfeitor.
- Adicionado teste unitário específico para a cobertura das tríades por povo e sincronizada a matriz narrativa da documentação com as figuras do motor.
- Corrigida a distribuição élfica em Torvelume e o estado atual de Iria dos Ecos.
- CI em execução após as correções; a implementação não será declarada concluída até confirmação de testes verdes e revisão da integração com a criação de campanha.

## 2026-10-25 — revisão do ecossistema de Aeltharyn

- Respondida a lacuna apontada na primeira composição: o reino tinha cidades descritas, mas sua rede de heróis, guardiões, benfeitores e gerações era insuficiente.
- Ampliado `docs/mundos/aeltharyn/01-reino-das-florestas.md` com figuras históricas e vivas para as dez cidades, legados associados a conflitos atuais, cronologia em eras e matriz explícita de herói/guardião/benfeitor para 26 povos e subpovos escolhidos para o primeiro reino.
- Conferidos os 26 IDs da matriz contra o catálogo atual: nenhum ID ausente. Os povos não selecionados não foram declarados inexistentes; sua origem e distribuição mundial ficam para a composição dos reinos seguintes, na ordem pedida.
- A revisão explicita que “herói” não significa pessoa perfeita, “guardião” não significa necessariamente combatente e “benfeitor” exige contribuição concreta. As cidades mantêm memórias e interpretações históricas próprias.
- Atualizado o índice de Aeltharyn com o escopo ampliado e as pendências.
- **Status honesto:** conteúdo narrativo expandido, não concluído. Ainda requer auditoria de continuidade, cronologia, relações/agenda/conhecimento dos NPCs e integração ao modelo de mundo do jogo. Nenhum teste/CI executado nesta revisão editorial.

## 2026-10-25 — mundo Aeltharyn: composição editorial do Reino das Florestas

- Criada a branch isolada `world/aeltharyn-reino-das-florestas` a partir de `main`; nenhum commit foi aplicado em `main`.
- Definido o nome provisório **Aeltharyn — Crônicas do Primeiro Verde**.
- Criados `docs/mundos/aeltharyn/README.md` e `docs/mundos/aeltharyn/01-reino-das-florestas.md`.
- Composição narrativa do primeiro reino: dez cidades, geografia e ecologia, história em eras, monarquia élfica, herdeira, conselho, facções, rede de rotas, heróis históricos gerais e figuras históricas locais para cada cidade, elenco de NPCs, leis, economia, crenças, lendas, mistérios, conflitos iniciais e agendas sazonais/ritmos locais.
- Conferência inicial do catálogo atual: 50 raças e 50 sub-raças; nenhum ID de raça/sub-raça referenciado no documento foi encontrado ausente no catálogo. Essa verificação não equivale a validação de carregamento pelo motor.
- Atualizado `docs/MUNDO_PRECONFIGURADO.md` para apontar para a composição específica.
- **Limite de status:** conteúdo editorial escrito; ainda falta revisão de continuidade e integração com o modelo de mundo existente. Não foi declarado como implementado no aplicativo e não foram executados testes/CI nesta etapa.

## 2026-10-25 — plano: bloco WD (mundo pré-configurado principal), só documentação

- `docs/MUNDO_PRECONFIGURADO.md`: proposta do autor guardada como referência (5 reinos, 50 cidades, 8 a 12 NPCs por reino, geografia, povos, facções, 3 modos de cânone).
- `PLANO_RPG_SOLO.md`: novo bloco **WD** (WD-01 a WD-10). Decisões: molde estático e imutável nos recursos + deltas no log da campanha com instanciação sob demanda; reaproveita o pipeline de documento-fonte (`SourceIndex`/`SourceContext`) e `CanonFacts` (ORIGINAL, DIVERGENCE, AI_CREATED); dois eixos independentes (fidelidade `SourceMode` × persistência: compartilhado, alternativa, cópia); validador de mundo com testes no CI. MP-08 passa a priorizar um mundo principal rico em vez de 3 a 5 rasos.
- Em aberto: concorrência no cânone compartilhado; nome, tom e conceito do mundo; formato dos dados; destino do Boss do cenário. Nenhum código alterado. Próximo: LG-02.

## 2026-10-25 — plano: fuga 1/3 com XP 50%, Poupar só para relevantes e escolha de mundo (MP-08), só documentação

- RV-01: chance de fuga **1/3**, **XP da fuga = 50%**; botão **Poupar** só para `ELITE`, `CHEFE` e `CHEFE_FINAL` com dossiê (evita repetição em toda batalha). Lacuna anotada: a `ThreatCategory` não fica gravada na entidade.
- **MP-08** (novo): na criação do personagem o jogador escolhe mundo anterior, mundo pré-configurado ou cria o próprio; `WorldTemplate` (molde) separado do Mundo/crônica (instância, MP-07). Ordem: MP-08 antes do MP-07.
- Em aberto: destino do Boss do cenário (morto ou derrotado). Nenhum código alterado. Próximo: LG-02.

## 2026-10-25 — plano: fuga por d6 (RV-01) e legado em ficha nova (MP-07), só documentação

- RV-01 decidido: NPC elegível que zera os PV rola 1d6 no motor; **5 ou 6 foge** vivo com 1 PV e deixa cair 1 item do próprio inventário (sem item, nada); 1 a 4 morre. A IA só narra. Limiar configurável no pacote. ASSUMINDO que "5/6" é resultado 5 ou 6 (1/3).
- MP-07: ficha nova no mundo anterior recebe histórias de legado e NPCs que conheceram o herói antigo (vínculos do LG-01 + marcos do MP-01).
- Em aberto: destino do Boss do cenário (morto ou derrotado). Nenhum código alterado. Próximo: LG-02.

## 2026-10-25 — plano: mundo persistente e fama (MP-07), só documentação

- `PLANO_RPG_SOLO.md`: novo **MP-07** (mundo/crônica herdado entre campanhas, fama com alcance e disposição por região, rumores exatos, exagerados ou falsos que viajam pelos `placeLinks`). A escolha **mundo anterior ou mundo novo** é feita na criação da campanha, com a mesma ficha ou outra.
- **Regra revisada:** o escopo do procurado deixou de ser "tudo do mundo fica para trás". Com a mesma ficha e o mesmo mundo, cartaz, reputação e rumores continuam; só em mundo novo o procurado entra como rumor de nível baixo. Ordem sugerida atualizada (MP-07 depois do MP-02).
- Nenhum código alterado. Decisões em aberto continuam: poupar (jogador ou motor) e o destino do Boss (morto ou derrotado). Próximo: LG-02.

## 2026-10-25 — plano: frente MP (memória entre campanhas, rivais e procurado), só documentação

- `PLANO_RPG_SOLO.md`: novo bloco **MP** depois do bloco LG, com RV-01 a RV-06 e MP-01 a MP-06: marcos estruturados com certeza e escopo (PESSOA ou MUNDO), estados de derrota (poupado, fugiu, humilhado), persistência entre campanhas, vida fora de cena limitada, reencontro com justificativa, relação em eixos, alcance e procurado (Boss que age por intermediários) e a regra de escopo do procurado (acompanha o protagonista com a ficha). O LG-05 (panteão) passa a ser parte do MP-02.
- `docs/NPCS_RECORRENTES_MEMORIA_ENTRE_CAMPANHAS.md`: proposta do autor guardada como referência.
- Decisões em aberto registradas: poupar por escolha do jogador ou fuga decidida pelo motor; no cenário do Boss nível 99, morto ou só derrotado. Nenhum código alterado. Próximo: LG-02.

## 2026-10-25 — engine: registro do legado e do assassino (LG-01, não compilado)

- `Damage.sourceId` (opcional) e `EntityDied.killerId/cause` (opcionais; logs antigos decodificam com `null`). Origem passada nos ataques do motor (`attack`, `unifiedAttack`), nos poderes `Strike` e no ataque do companheiro; morte por condição grava `cause = "condicao:<id>"`.
- `Legacy.kt`: `HeroLegacy`, `LegacyBond`, `DeathKind`, `KillerStatus` e `HeroLegacy.killerStatus(state, playerId)`. `GameState.legacies` (dados antigos assumem vazio): o `apply` de `EntityDied` de um PLAYER grava o legado (nome, nível, conceito, dia, assassino e até 5 vínculos com |relação| ≥ 30 de NPCs vivos); `EntityRevived` apaga. Trocar de herói (`NpcAssumed`) preserva o legado, e o segundo herói ganha o próprio.
- Plano: bloco **LG** no `PLANO_RPG_SOLO.md` com os módulos LG-01 a LG-06.
- `LegadoLg01Test` (20 testes) escrito. ASSUMINDO: só `Damage` com `sourceId` identifica o assassino; dano de proposta da IA, perigos do `GameLoop` e `FailSurvival` ficam como `UNKNOWN` (sem vingança). **Escrito, não compilado nem executado** (sem Gradle neste ambiente). Próximo: LG-02.

## 2026-10-25 — app: painel do herói morto (legado, M-04 (f) parcial, não compilado)

- `LegacyActions` (`app`) e `LegacyPanel` (aba Jogar, aparece só com o herói morto ou a campanha encerrada). Ordem do M-04: (1) item de renascimento vale primeiro (botão "Usar <item>", `UseRebirthItem`); (2) sem item, lista os NPCs vivos com **só o que o jogador já descobriu** (`npcSheet().discovered`) e o botão "Assumir <nome>" (`AssumeNpc`); (3) sem item e sem NPC, "Encerrar a campanha" (`EndCampaign`). O motor valida tudo; recusas aparecem no card.
- `AppModel.legacyView/legacyRebirth/legacyAssume/legacyEnd`: ao assumir, troca `playerId` para o NPC e chama `saveMetadata()` (senão a reabertura voltaria ao herói morto). 8 strings `legacy_*`.
- **Correção do plano:** o `request_spell` da IA já existia (MU-07.6: `request_power` com `power: "magia:<id>"`); a nota "segue pendente" estava desatualizada.
- ASSUMINDO: o painel só enxerga o herói atual (`playerId`); depois de encerrada a campanha o motor recusa tudo e o card só mostra o motivo (arquivar na biblioteca ainda não foi feito); a oferta do NPC é pela tela, não pela narração do mestre. **Ainda falta do legado:** (b) o mestre oferecer o NPC no fluxo e o contexto/prompt dele, (c) teste de recuperação dos itens do corpo, (d) arquivar a campanha encerrada, (e) aliados acompanharem o nível do herói. Os testes `AssumeNpcTest` e `RebirthAndEndTest` não rodam fora do Gradle (usam persistência/JSON stubada). Nada do `app` foi compilado.

## 2026-10-25 — app: painel de marcas do Tatuador na aba Jogar (N-36, não compilado)

- `TattooPanel` (`PlayScreen.kt`): card recolhível "Marcas do Tatuador (n de limite)" com as marcas atuais (status e grau), botões **Tatuar** por status (Ataque, Defesa, Velocidade, PV máximo) com o grau e o preço (100 prata × grau), interruptor para usar um Tatuador NPC (escolha do grau 1 a 5) e **Cobrir** para trocar uma marca de grau menor quando o limite está cheio. Desabilitado em combate e durante a narração.
- `InventoryActions.tattooView()` e `AppModel.tattooView()/tattooScopeLabel()` com `TattooView` e `TattooMarkView`; 8 strings `tattoo_*`. A ação de pagar e tatuar é a que já existia (`tattooHero`).
- ASSUMINDO: o painel só aparece para quem é Tatuador ou já tem marca (quem nunca tatuou e não tem a profissão não vê o card; a primeira marca de NPC vem pelo mestre ou por subir o grau); herói Tatuador usa o próprio grau por padrão, o interruptor troca para NPC; a cobertura exige grau da nova maior que o da marca coberta (o motor recusa o resto). Sem teste de interface. Nada compilado nem executado.

## 2026-10-25 — engine/ai/app: Criador de Animais e Treinador ligados ao companheiro (N-33.3, motor executado; ai/app não compilados)

- **Criador (lealdade semanal):** `Kennel.plan(state, silver, breederDegree)` e `SettleKennel(silver, breederDegree)` somam +1 de lealdade por grau (0 a 5) por semana a todos os animais que o herói ainda tem, guardados ou não, depois das quedas da semana (teto 100; quem chegou a 0 na semana já está perdido e não recebe). Entra no mesmo evento `KennelWeekSettled` (o `delta` é o líquido). `KennelSettlement.after`, `RestRules.breederDegree` e `CompanionActions.breederDegree` (maior degrau aprendido de `profissao-criador-de-animais-N`) levam o grau ao descanso e ao trazer animal.
- **Treinador (pontos de status):** `SyncTrainerBonus(ownerId, degree)` e evento `TrainerBonusSynced`: o animal que anda com o herói (vivo, não guardado nem perdido) recebe 1 ponto por grau (`Companions.trainerPoints`, distribuição pelo tipo de corpo); os outros perdem o que tinham, então o bônus pertence ao herói e acompanha a troca. Guardado em `CompanionState.trainerBonus` e somado a `Entity.stats` só pela diferença. Sem diferença não grava nada. Todo lote de `CompanionActions.run` termina com esse ajuste (`trainerDegree` lê `profissao-treinador-N`).
- **Testes:** `CriadorTreinadorN33Test` (6). **Validação:** `engine` compilado com o compilador Kotlin do npm (serialização stubada); 46 de 46 passam (`CriadorTreinadorN33Test`, `ReadestramentoN33Test`, `CriadouroN33Test`, `CompanheiroN32Test`, `CompanheiroXpN33Test`, `CompanheiroCombateN32Test`). `ai` e `app` (`KennelSettlement`, `LocalActions`, `CompanionActions`, `AppModel`) não foram compilados.
- ASSUMINDO: os pesos por tipo de corpo estão no código (`Companions.TRAINER_ORDER`: quadrúpede ataque/resistência/velocidade, alado velocidade/destreza/ataque, rastejante destreza/ataque/resistência, aquático resistência/velocidade/ataque, humanoide destreza/ataque/resistência, inseto destreza/velocidade/ataque; o 1º ponto vai ao status principal e a lista se repete até o 5º) e não em `companheiros.txt`, por serem meus e ajustáveis; o bônus só se acerta quando se usa o painel Companheiro (não no descanso), então após subir de grau vale a partir da próxima ação do painel; o Criador soma mesmo ao animal que anda com o herói e ao de lealdade 100 (sem efeito).

## 2026-10-25 — engine/app: readestramento do animal perdido (N-33.2d, motor executado; app não compilado)

- **Motor:** `RetrainCompanion(animalId, baseChance, percentRoll, loyaltyRoll, maxAnimals)` e evento `CompanionRetrained` (`Kennel.kt`, `Companion.kt`, `Events.kt`). A chance é a da receita de adestrar menos 30 pontos (`Companions.retrainChance`, piso 5% e teto 95%, como as receitas); d100 <= chance acerta. No sucesso o animal volta a andar com o herói com lealdade igual ao d20, mantém nível, ataque e truques, recupera a relação de aliado e o que andava com o herói vai para o criadouro. Na falha gasta 1 de 2 tentativas (`CompanionState.retrainAttempts`); a segunda falha marca `abandoned` (perdido para sempre, recusa tudo, inclusive trazer).
- Recusas: animal que não está perdido, abandonado, sem tentativas, herói ou animal morto, combate em andamento, dados fora de faixa e, só no sucesso, limite de animais por grau de Adestrador (`maxAnimals`).
- **App:** `CompanionActions.lostViews/retrain` e `AppModel.companionLostViews/companionRetrain`; o painel Companheiro lista o animal perdido com as tentativas que restam e um botão por marca de adestramento do inventário ("Readestrar com X (chance%)"). A marca é consumida na tentativa, mesmo na falha, no mesmo lote do comando (recusa desfaz tudo). O texto do resultado aparece no card. 3 strings novas.
- **Testes:** `ReadestramentoN33Test` (6). **Validação:** compilei o `engine` com o compilador Kotlin do npm (serialização stubada) e rodei de verdade `ReadestramentoN33Test`, `CriadouroN33Test`, `CompanheiroN32Test` e `CompanheiroXpN33Test`: 34 de 34 passam. `app` (`CompanionActions`, `AppModel`, `PlayScreen`, strings) **não foi compilado** (sem Android SDK nem Gradle).
- ASSUMINDO: qualquer marca de adestramento do inventário serve ao readestramento, e a chance usa a receita dessa marca (o herói precisa saber fazê-la, senão a opção não aparece); a lealdade volta como um d20 novo, como no primeiro adestramento; o animal readestrado fica com o herói, sem pagar manutenção; não há tela de recusa específica no mestre (a narração fica com ele). Falta N-33.2e (testes finais da fase).

## 2026-10-25 — ai/app: criadouro no app, Visitar, Trazer e aviso de nível (N-33.2c, não compilado)

- **Cobrança ligada ao tempo (`ai`):** `KennelSettlement.after` calcula, com o estado já avançado, a prata devida pelas semanas viradas e monta o lote `pagamento + SettleKennel`. O descanso (`LocalActions.rest`) usa isso quando há companheiros: se uma semana vira, cobra do saldo do herói (prata e, se faltar, ouro com troco) e o chat diz quanto foi pago, quem ficou sem pagamento e quem foi perdido. `RestRules` ganhou `kennelBudget` e `kennelPay`.
- **App:** `CompanionActions.visit` (1d6 rolado pelo motor), `bring` (10 prata + 1 dia + liquidação se uma semana virar + troca, tudo em um lote atômico), `kennelBudget`/`payCommands` (prata primeiro, ouro no que faltar); `tame` passa o limite de animais (1 por grau de Adestrador). A lista do Companheiro esconde animais perdidos.
- **Painel Companheiro (`PlayScreen`):** animal guardado mostra só nome, nível, lealdade e os botões **Visitar** (se ainda não visitou hoje) e **Trazer para o herói** (preço na etiqueta, desabilitado em combate). Aviso de nível: `CombatActions.awardCombatVictoryXp` avisa ("X subiu para o nível N") e o aviso aparece no card até o jogador abri-lo.
- **Testes:** `KennelSettlementN33Test` (4) executado fora do Gradle e passando. `LocalActions`, `CompanionActions`, `AppModel`, `PlayScreen` e strings **não foram compilados** (sem Android SDK nem Gradle); o compilador Kotlin só checou `engine`, `rules` e `ai` e não apontou erro nos arquivos tocados.
- ASSUMINDO: sem detecção de cidade (a etiqueta diz "só numa cidade" e quem decide é o jogador, como no ferreiro NPC); a taxa de 10 prata é paga antes da cobrança semanal, que usa só o saldo restante; o aviso de nível é só de memória (some ao fechar o app); sem teste de interface. Falta N-33.2d (readestramento do animal perdido) e N-33.2e (testes finais).

## 2026-10-25 — engine: trazer e trocar o animal (N-33.2b, validado por execução parcial)

- `BringCompanion(animalId)` (`Kennel.kt`): traz o animal guardado para andar com o herói e guarda o que andava com ele (evento `CompanionBrought`; o que sai conta como visitado na semana atual). Recusa animal perdido, morto, que já anda com o herói, e qualquer troca em combate. Constantes `Kennel.BRING_FEE` (10 prata) e `Kennel.BRING_DAYS` (1 dia).
- O motor não conhece cidade nem prata: o app (N-33.2c) confere que o herói está na cidade e monta o lote `consumir 10 prata → AdvanceDays(1) → BringCompanion`.
- Testes: 3 novos em `CriadouroN33Test` (17 no total); `CriadouroN33Test` + `CompanheiroN32Test` = 24 de 24 executados fora do Gradle (compilador Kotlin do Gradle local, serialização stubada). `rules`, `ai` e `app` seguem sem compilar.
- ASSUMINDO: o animal trazido não paga manutenção a partir do momento em que chega; a semana de chegada do que sai conta como visitada. Falta N-33.2c (app) e N-33.2d (readestramento).

## 2026-10-25 — engine: criadouro, manutenção semanal e perda do animal (N-33.2a, validado por execução parcial)

- `Kennel.kt` (motor): semana de jogo = 7 dias de `GameState.day`; `GameState.kennelWeek` guarda a última semana liquidada (começa ao adestrar o primeiro animal). `CompanionState` ganhou `stabled` (no criadouro), `visitedWeek` e `lost` (perdido).
- **Só 1 animal anda com o herói:** adestrar um novo guarda o anterior no criadouro (`CompanionTamed.stabledIds`); `TameCompanion.maxAnimals` (1 por grau de Adestrador, quem chama informa) recusa além do limite, sem contar animais perdidos. `StableCompanion` guarda o animal ativo (recusado em combate) e a semana em que ele é guardado conta como visitada.
- **Cobrança (`SettleKennel(silver)`):** liquida todas as semanas viradas. Por semana: cuidador primeiro (10 prata × animais guardados), depois cada animal do menor nível para o maior (5 prata × nível), até acabar a prata. Sem pagamento: -30 de lealdade; pago e sem visita na semana: -10; pago e visitado: 0. O motor não mexe em prata: `Kennel.plan(state, saldo)` informa o total (`KennelWeekSettled.silverPaid`) e quem chama consome no mesmo lote.
- **Visita (`VisitCompanion(animalId, roll)`):** só animal guardado; 1d6 de lealdade (teto 100), 1 por dia (conta como carinho), marca a semana como visitada.
- **Perda:** lealdade 0 marca `lost`, remove a relação de aliado e para a cobrança; a entidade continua no estado para o readestramento (N-33.2d). Animal guardado ou perdido não age, não é aliado em combate (`allyIdsInCombat`) nem recebe comida, carinho ou truque.
- Teste `CriadouroN33Test` (14). **Validação:** sem Gradle (sem rede), compilei `engine` com o compilador Kotlin 2.0.21 do Gradle local, serialização stubada, e rodei de verdade `CriadouroN33Test` (14) e `CompanheiroN32Test`: 21 de 21 passam. A suíte JVM inteira do motor tem o mesmo conjunto de falhas do ZIP original (as de persistência/JSON, por causa dos stubs), ou seja, nenhuma regressão nova. Módulos `rules`, `ai` e `app` não foram tocados e seguem sem compilar.
- ASSUMINDO: cada cobrança é inteira (não paga pela metade); se o cuidador não é pago, os animais também ficam sem pagamento (a regra "até acabar a prata" parando na primeira que não cabe); a visita não evita o -30 do não pago; a semana de manutenção é cobrada inteira mesmo no primeiro ou último dia de guarda; o animal que sai do criadouro (N-33.2b) deve zerar `stabled` e marcar `visitedWeek`; a lealdade semanal do Criador (N-33.3) entra depois na mesma liquidação. Falta N-33.2b (trazer/trocar na cidade, 10 prata e 1 dia), N-33.2c (botão Visitar, aviso de nível e ligação do `SettleKennel` ao app) e N-33.2d (readestramento).

## 2026-10-25 — rules: origem das gemas por loja e extração (N-33.4, não compilado)

- **Loja (NPCs das cidades):** já funciona sem código novo. `shopView` lista todo item com preço e as 12 gemas têm preço (40, 120 e 360 de prata por qualidade 1, 2 e 3).
- **Extração por profissão:** 4 receitas `col-extrair-gema-*` em `receitas.txt` (sem entrada, saída uma gema bruta de qualidade 1, dificuldade 20, liberadas no degrau 3 e garantidas no degrau 5): Minerador → Ataque e Defesa; Geólogo → Velocidade e Vida. A qualidade sobe depois com o Lapidador. Teste `mineradorEGeologoExtraemGemasBrutas` em `GemasSlotsN33Test`.
- **Drop em combate e exploração: não feito.** O projeto não tem tabela de drop nem espólio (`LuckRules.dropPercentBonus` segue sem chamador), e inventar as tabelas seria decidir por você: quais NPCs/lugares dropam o quê, com que chance base e quem concede (motor ou mestre). Falta decidir.
- ASSUMINDO: a divisão Minerador (Ataque/Defesa) e Geólogo (Velocidade/Vida) é minha e ajustável; só existe gema bruta por extração (sem receita de qualidade 2 ou 3, que vêm da lapidação e da loja). Nada compilado nem executado.

## 2026-10-25 — app: painel de gemas na aba Jogar (N-33.4, não compilado)

- `GemsPanel` (`PlayScreen.kt`): card recolhível "Gemas" (some se não há gema no inventário nem engastada). Lista as peças equipadas com vagas ("Espada (Rara): 1 de 2 vagas"), botões **Remover** por gema, **Engastar** (uma por gema do inventário, enquanto houver vaga) e **Lapidar** (só para o Lapidador, enquanto a gema não está na qualidade 3). Sem Montador de Gemas, um interruptor liga o ferreiro NPC, que cobra 50 prata × qualidade (o preço aparece no botão). Tudo desabilitado durante combate, narração, rolagem ou teste pendente; o resultado da lapidação (d20) aparece no próprio card.
- `InventoryActions.gemsView()` e `AppModel.gemsView()` com `GemsView`, `GemSlotView` e `GemStockView`; 8 strings novas (`gems_*`).
- ASSUMINDO: o botão de engastar mostra "custo: 0 prata" quando o herói é o Montador; sem pré-visualização do bônus da gema na peça; o painel não aparece sem gemas (a origem das gemas ainda não existe, então hoje só entram por item dado pela campanha). Sem teste de interface. Nada compilado nem executado.

## 2026-10-25 — engine/rules/app: gemas de engaste e Joias com 5 degraus (N-33.4/N-25, não compilado)

- **Motor:** `Gems.kt` (`Gem`, `SocketedGems`, `Gems`), comandos `SocketGem` e `RemoveGem`, eventos `GemSocketed` e `GemRemoved`, `GameState.gems` (dono → slot → peça + gemas; dados antigos assumem vazio). Quatro tipos (Ataque, Defesa, Velocidade, PV máximo), qualidade 1 a 3, valores +2/+4/+6 e PV +10/+20/+30. A gema só conta enquanto a peça engastada continua equipada no slot; a gema de PV sobe e desce o máximo de PV no mesmo evento. `Gems.cut`: d20, 1 a 5 falha (25%); sucesso sobe 1 nível (teto 3), falha desce 1 e a de qualidade 1 some. Ferreiro NPC cobra 50 prata × qualidade (`Gems.npcFee`).
- **Regras:** `ItemQuality.gemSockets` (comum 1, rara 2, lendária 3) e 12 itens `gema-<tipo>-<qualidade>` em `itens.txt` (PV usa `gema-pv-N`). As 7 profissões de Joias, vidro e cerâmica (Especialista em Joias, Ourives, Lapidador, Montador de Gemas, Joalheiro de Campo, Vidreiro, Oleiro) passaram a 5 degraus (1, 7, 13, 21, 30). **Agora as 104 árvores de profissão têm 5 degraus**: o N-35 fecha a conversão por ondas.
- **App:** `InventoryActions.socketGem/removeGem/cutGem` (e `AppModel`): o Montador de Gemas do herói engasta e remove sem custo; com `viaNpc` o ferreiro NPC cobra; só o Lapidador do herói lapida (d20 registrado no log). O bônus entra na soma de combate de `CombatActions` junto de equipamento e marcas.
- **Testes:** `GemasN33Test` (engine), `GemasSlotsN33Test` (rules); `SkillTreeCatalogTest` inclui as 7 árvores em `FIVE_STEP_TREES` e a verificação das passivas agora olha árvores de 5 postos (não restam de 7).
- ASSUMINDO: peça normal e ótima = 1 vaga, rara e épica = 2, lendária = 3; a gema fica gravada por slot e item (volta a valer se a mesma peça for reequipada); engastar e remover recusam durante o combate; a lapidação só cobre a gema do inventário (sem custo em prata e sem limite de tentativas); o ferreiro NPC é escolhido pelo parâmetro `viaNpc`, sem detecção do lugar. **Sem tela** (nem engaste, nem lapidação), sem origem das gemas (drop, loja e mineração ainda não geram gemas) e sem receita de Joias. Nada compilado nem executado.

## 2026-10-25 — rules: Conhecimento e Vida cotidiana com 5 degraus (N-35, não compilado)

- As 17 profissões sem habilidade nova (Escriba, Bibliotecário, Professor, Astrônomo, Paleontólogo, Botânico, Heraldista, Genealogista, Arquivista, Escrivão Judicial, Investigador de Incêndios, Agricultor, Apicultor, Jardineiro, Lavadeiro, Barbeiro, Saboeiro) foram realinhadas dos 7 postos antigos para **5 degraus nos níveis 1, 7, 13, 21 e 30**. Seguem com a passiva genérica no escopo da profissão (valor 1 a 5); degrau 1 gratuito.
- Os degraus 1 a 4 mantêm os nomes antigos; o degrau 5 herda o nome único da antiga culminância (ex.: Escriba → "Registro Impecável"). Os postos 5 e 6 antigos ("Execução de Mestre", "Mestria Profissional") foram descartados.
- Teste: as 17 árvores entraram em `FIVE_STEP_TREES` (`SkillTreeCatalogTest`). Agora 97 das 104 árvores de profissão têm 5 degraus; as 7 restantes (Joias, vidro e cerâmica) aguardam as gemas (N-33.4).
- ASSUMINDO: nenhuma mecânica nova para essas famílias (decisão da §12); personagens salvos com os postos 6 e 7 antigos dessas profissões perdem o vínculo com esses ids. Nada compilado nem executado.

## 2026-10-25 — rules: Construção com 5 degraus (N-35, não compilado)

- As 7 profissões de Construção (Carpinteiro, Marceneiro, Pedreiro, Arquiteto, Construtor de Barcos, Engenheiro de Pontes, Construtor de Fortificações) saíram do molde antigo de 7 postos (níveis 1, 5, 10…) e passaram a **5 degraus nos níveis 1, 7, 13, 21 e 30**, como as outras 73 já convertidas. Passiva no escopo da própria profissão, valor 1 a 5; o degrau 1 é gratuito. Nomes próprios por degrau (ex.: Pedreiro: Olho para Alvenaria → Reforçar Muros → Levantar Parede → Argamassa Perfeita → Obra de Pedra). Efeito direto no acampamento: o grau (1 a 5) lido por `AppModel`/`RestRules` agora coincide com o último degrau aprendido, sem os postos 6 e 7 que eram ignorados.
- Teste: `SkillTreeCatalogTest` inclui as 7 árvores em `FIVE_STEP_TREES` (as contagens de culminâncias derivam dessa lista).
- ASSUMINDO: só a passiva genérica por degrau; sem receitas de construção (barricada, ponte, barco) nem itens novos, que ficam para o próximo módulo. Os nomes dos degraus são meus e ajustáveis. Restam 24 árvores no molde antigo: Joias (7, aguardam o código das gemas, N-33.4) e Conhecimento/Vida cotidiana (17, sem habilidade nova; falta só realinhar os níveis). Nada compilado nem executado.

## 2026-10-24 — ai/app: descanso parcial e acampamento (N-33.5, não compilado)

- Decisão do proprietário (24/10/2026): o descanso comum recupera **50%** de PV e PM; o acampamento soma **+10% por grau** de Construção (1 a 5; grau 5 = 100%); a estalagem/cidade recupera 100%.
- `RestRules` (`LocalActions.kt`) e `LocalAction.INN_REST` ("dormir na estalagem", "pousar"…); `PlayController` e `AppModel` ligam a regra (PV e PM parciais, PA e o resto continuam integrais). O grau vem do maior posto aprendido (limite 5) entre carpinteiro, marceneiro, pedreiro, arquiteto, construtor de barcos, engenheiro de pontes e construtor de fortificações. Sem `RestRules` o descanso segue integral (testes antigos intactos). Teste `AcampamentoN33Test`.
- ASSUMINDO: o percentual é do máximo (não do que falta); o jogador escolhe a estalagem pela frase, sem botão; o descanso integral na cidade não detecta o lugar sozinho. Nada compilado nem executado.

## 2026-10-24 — ai/app: utilidades fora de combate na ficha do mestre (N-35, não compilado)

- `PlayerSheet` ganhou o parâmetro `utilities`; a linha "Utilidades fora de combate (…informe o escopo em "skill"): Mãos Leves → fechaduras; …" entra nos níveis FULL e BRIEF (e, por herdar o BRIEF, no ROUND). `CombatBonuses.utilityHints` lista as passivas aprendidas cujo efeito não é de combate; `AppModel` liga as duas.
- ASSUMINDO: vale também para passivas de profissão com escopo de teste. Teste em `PlayerSheetTest`. Pendente do N-35: conversão das 103 profissões por ondas. Nada compilado nem executado.

## 2026-10-24 — rules: utilidades fora de combate nas classes (N-35, não compilado)

- `habilidades-arvore.txt`: o posto 6 de 48 das 50 classes (suporte/buff de combate) virou **passiva de utilidade** com bônus em um escopo de teste (ex.: Ladino "Mãos Leves" → `fechaduras`; Batedor "Rastreador" → `rastrear`; Mago "Estudo Arcano" → `arcano`; Pirata "Rota dos Mares" → `navegacao`). Escopos usados: fechaduras, rastrear, furtividade, persuasao, intimidar, vigiar, sobrevivencia, arcano, natureza, animais, navegacao, mecanismos, identificar, investigar, conhecimento, espiritos, meditacao, estrategia. Curandeiro e Médico de Campo mantêm a cura fora de combate (N-22).
- Valor +3 (+1 por nível da habilidade) em todas, escolha minha. A passiva entra pela mesma via das outras (`SkillTreeModifierProvider`), quando o teste pedido tem esse escopo como perícia.
- ASSUMINDO: o mestre (IA) precisa pedir o teste com a perícia pelo nome do escopo; ainda não há lista desses escopos no prompt do mestre nem no menu de testes (próximo passo). A escolha da utilidade por classe é minha e ajustável. Teste `UtilidadesClassesN35Test`. Nada compilado nem executado.

## 2026-10-24 — engine/rules/app: consertar e tempo de criar (N-35, não compilado)

- **Consertar:** falha gasta todo o material (o item quebrado em `manter_na_falha` continua); antes perdia metade. Criar e preparar seguem perdendo metade. Sem material suficiente nem rola o teste (já era assim). Teste de `OficioN20Test` ajustado; mensagem do app atualizada.
- **Criar:** `receitas.txt` ganhou a coluna 11 opcional `tempo` (0 a 30 dias, `RecipeDef.days`); `executeRecipe` avança o relógio (`AdvanceDays`) ao tentar. ASSUMINDO: valores de exemplo 2 dias (cota de malha) e 1 (espada longa), meus; o tempo passa mesmo na falha. Teste `OficioTempoN35Test`.
- Afanar: o mestre narra a consequência quando o ladrão é pego (já havia `caught` e relação −10); nada novo no código. Pendentes do N-35: utilidades fora de combate das classes e conversão das 103 profissões por ondas. Nada compilado nem executado.

## 2026-10-24 — engine/ai/app: Sorte nos testes e no drop (N-35, não compilado)

- `LuckRules` (motor): `testBonus` = +1 a cada 2 pontos de Sorte, sem teto; `dropPercentBonus` = +1% por ponto. `GameLoop` ganhou `luckTestBonus` (só jogador) e o rótulo do teste mostra " · Sorte +N"; `AppModel.luckTestBonusOf` soma Sorte de atributo e de itens equipados. Teste `SorteN35Test`.
- Degraus 1/7/13/21/30 já estavam em código (N-19, inclusive Ferreiro): nada a realinhar.
- ASSUMINDO: o bônus entra nos testes narrados pelo `GameLoop`, não no confronto de combate (que já usa Sorte no crítico); não há sistema de drop no código, então `dropPercentBonus` fica pronto sem chamador. Pendentes do N-35: utilidades fora de combate das classes, consertar/afanar/criar ajustes e conversão das 103 profissões por ondas. Nada compilado nem executado.

## 2026-10-24 — engine: defesa rolada com mínimo 1 (N-34, não compilado)

- `UnifiedCombat.DEFENSE_ROLL_MIN = 1`: o valor rolado da defesa nunca fica abaixo de 1, antes da fórmula do dano; `ClashResult.defenseTotal` segue a mesma regra. Teste `DefesaMinimaN34Test`.
- Multiplicador de chefe: `NpcProposal.bossPercent` (campo `boss_percent` da proposta da IA, 200 a 300) só vale para chefe e chefe-final; fora da faixa ou em outra categoria a proposta é recusada; vale no PV com pacote e no teto sem pacote (`ThreatCategory.scale/healthCap`). Teste `ChefeMultiplicadorN34Test`.
- Já estavam em código: teste de acerto, Sorte d10 (`CRIT_DIE_SIDES`) e Sorte de itens até 100% (N-15). ASSUMINDO: sem `boss_percent`, chefe segue ×2 e chefe-final ×3. Nada compilado nem executado.

## 2026-10-24 — engine/rules/app: marcas do Tatuador e nomes dos conjuntos por peso (N-36, não compilado)

- Motor: `Tattoo.kt` (`Tattoo`, `Tattoos`), comando `ApplyTattoo`, evento `TattooApplied` e `GameState.tattoos`. Limite de 1 marca por grau do Tatuador do herói (`profissao-tatuador-N`); bônus +1 por grau no status (Ataque, Defesa, Velocidade) e PV máximo +5 por grau; cobertura por marca de grau maior, que substitui a anterior (PV máximo sobe ou desce junto).
- App: `InventoryActions.tattooHero` (paga 100 prata × grau de quem tatua, troca atômica) e `AppModel.tattooHero`; o bônus das marcas entra na soma de combate de `CombatActions` junto do equipamento. Sem tela: só a ação.
- Regras: `ItemWeight.setNames` (Baluarte/Couraça/Titã, Patrulha/Malha/Andarilho, Véu/Manto/Sombra). O mapeamento das 50 classes já estava no catálogo (N-13) e não mudou.
- ASSUMINDO: quem não tem a profissão Tatuador pode receber 1 marca; o grau de quem tatua é informado por quem chama (jogador ou NPC); cobrir paga o preço integral da nova; marcas repetidas no mesmo status somam; os três nomes de cada peso ainda não viraram peças nem faixas de nível (o texto da decisão não diz como se distribuem), então nenhum item novo foi criado.
- Testes: `TatuadorN36Test` (7) e `ConjuntosPesoN36Test` (1) escritos. **Validação:** nada compilado nem executado (sem rede para o Gradle); contas dos testes feitas à mão.

## 2026-10-24 — docs: peso das classes e Tatuador (N-36, só documentação)

- `docs/REFINAMENTOS_ATRIBUTOS_COMBATE.md` §15.13: nomes dos conjuntos por peso (Baluarte/Couraça/Titã, Patrulha/Malha/Andarilho, Véu/Manto/Sombra), mapeamento das 50 classes e distribuição de bônus confirmados; Tatuador com 1 marca por grau, +1 em status de combate por grau (PV +5), cobertura por marca de grau maior e preço de 100 prata × grau.
- Nada implementado, compilado nem executado.

## 2026-10-24 — docs: Sorte, degraus de profissão e mecânicas fora de combate (N-35, só documentação)

- `docs/REFINAMENTOS_ATRIBUTOS_COMBATE.md` §15.12: Sorte dá +1 nos testes a cada 2 pontos e +1% de drop por ponto (itens contam também); degraus de profissão em 1, 7, 13, 21 e 30 (o 1 grátis, os outros 1 ponto); 3 a 5 habilidades por profissão; classes com utilidades fora de combate; consertar (falha gasta o material), afanar (mestre narra), criar (tempo por receita); conversão das 103 profissões por famílias e ondas.
- Nada implementado, compilado nem executado.

## 2026-10-24 — docs: confirmação dos valores em aberto (N-34, só documentação)

- `docs/REFINAMENTOS_ATRIBUTOS_COMBATE.md` §15.11: XP de batalha e missão e desconto por inimigo fraco confirmados como estão; defesa rolada com mínimo 1; fluxo de ataque (acerto, crítico, dano) confirmado; d10 para Sorte e crítico; Sorte de itens até 100% com +3; qualidades de itens mantidas; PV por categoria de ameaça (chefe ×2 a ×3 a critério do mestre).
- Nada implementado, compilado nem executado.

## 2026-10-24 — docs: decisão sobre o histórico do Git (R-04, só documentação)

- `PLANO_RPG_SOLO.md`: o proprietário decidiu **reescrever o histórico** para remover o conteúdo de terceiros. A execução (`git filter-repo` e force push) continua pendente e é feita por ele; invalida clones e PRs existentes.

## 2026-10-24 — docs: origem das gemas e acampamento (N-33.4 e N-33.5, só documentação)

- `docs/REFINAMENTOS_ATRIBUTOS_COMBATE.md` §15.9: gemas vêm de drop, compra em NPCs e extração por profissão. §15.10: acampamento montado em qualquer lugar, com +10% por grau de Construção (1 a 5) de PV e PM recuperados no descanso.
- O N-25 deixa de estar bloqueado; faltam os módulos de implementação.
- Nada implementado, compilado nem executado.

## 2026-10-24 — docs: gemas como itens de engaste (N-33.4, só documentação)

- `docs/REFINAMENTOS_ATRIBUTOS_COMBATE.md` §15.9: 4 tipos de gema (Ataque, Defesa, Velocidade, PV), qualidade 1 a 3 (+2/+4/+6; PV +10/+20/+30), vagas por qualidade da peça (1/2/3), engaste removível, lapidar para subir 1 nível (d20, falha em 1 a 5 derruba 1 nível) e engaste pelo Montador de Gemas ou ferreiro NPC (50 prata × qualidade).
- Destrava o N-25 quanto às gemas; acampamento e origem das gemas seguem em aberto.
- Nada implementado, compilado nem executado.

## 2026-10-24 — docs: Criador de Animais e Treinador ligados ao companheiro (N-33.3, só documentação)

- `docs/REFINAMENTOS_ATRIBUTOS_COMBATE.md` §15.8: Criador de Animais dá +1 de lealdade por semana por grau (1 a 5) a todos os animais do herói; Treinador dá +1 ponto de status por grau (1 a 5) só ao animal que anda com o herói, distribuído conforme o tipo de corpo.
- Nada implementado, compilado nem executado.

## 2026-10-24 — docs: criadouro, manutenção e perda do animal (N-33.2, só documentação)

- Novo `docs/REFINAMENTOS_ATRIBUTOS_COMBATE.md` §15.7 com as decisões do proprietário: XP do animal igual ao do herói, só se vivo, aviso só ao subir de nível; limite de 1 animal por grau de Adestrador; só 1 anda com o herói e os outros ficam no criadouro; manutenção semanal (5 prata × nível do animal + cuidador NPC a 10 prata × animais guardados); quedas de lealdade (-30 sem pagar, -10 sem visita); botão "Visitar" (+1d6); troca só na cidade (10 prata, 1 dia); lealdade 0 perde o animal, com readestramento (-30 pontos, uma tentativa extra, mantém nível, ataque e truques).
- Renumeração: o antigo N-33.2 (ligar Criador de Animais e Treinador ao companheiro) virou N-33.3; as gemas (N-25) viraram N-33.4.
- Nada implementado, compilado nem executado.

## 2026-10-24 — engine/app: XP do animal só por combate (N-33.1, não compilado)

- Motor: comando `GainCompanionXp(animalId, amount)` e evento `CompanionXpGained`. O nível do animal sai da mesma tabela do herói (`EngineConfig.levelFor`); cada nível ganho soma +5 de lealdade (teto 100) e 1 ponto de habilidade a cada 3 níveis (conta todos os níveis cruzados de uma vez). `GainXp` continua só para o jogador. `decideCompanion` passou a receber a configuração do motor.
- App: `CombatActions.awardCombatVictoryXp` dá XP a cada companheiro vivo que participou da vitória, calculado pelo nível do animal (mesma fórmula `battleXp` ou o valor fixo `combate_xp_vitoria`), antes do XP do herói; o animal não conta como inimigo derrotado. Não há outra fonte de XP do animal (nem missão, nem botão).
- ASSUMINDO: o animal ganha o mesmo XP que o herói ganharia no nível dele (diferença de nível do inimigo conta pelo nível do animal); precisa estar vivo e ter entrado na iniciativa; o comando manual `LevelUpCompanion` fica no motor, sem botão; sem mensagem de interface sobre o XP ou o nível ganho pelo animal.
- Testes: `CompanheiroXpN33Test` (4) escrito. **Validação:** nada compilado nem executado; contas dos testes feitas à mão.

## 2026-10-24 — app: painel "Companheiro" na aba Jogar (N-32.4, não compilado)

- `CompanionActions.kt` (novo) + `AppModel`: `CompanionView`/`TrickView`/`TameOption`; adestrar a partir da marca do Adestrador (item `*-adestrado`/`fera-adestrada`, consumido; lealdade inicial = d20 do motor), escolha única do ataque entre as 3 opções do corpo, +1 de status (Ataque, Resistência, Velocidade, Destreza; 3 pontos iniciais), subir o ataque com ponto de habilidade, aprender truque (d20, 1 por descanso), ordenar truque (d100), alimentar (comida do inventário aceita pelo corpo; preferida dobra; grau do Adestrador pela árvore `profissao-adestrador-N`), carinho e ataque do animal no turno dele contra inimigos do combate. Tudo passa por `act` (trava de turno).
- `PlayScreen.CompanionPanel` (card recolhível "Companheiro (N)", só aparece com animal ou marca de adestramento) e 13 strings; em combate só aparecem Ordenar (truques de combate) e Atacar.
- Motor: `GameEngine.rollPlain` e `CampaignSession.rollPlain` (rolagem 1dN registrada no log) para o d20 e o d100 do animal.
- ASSUMINDO: a captura já foi resolvida pela receita (o painel só rola a lealdade inicial); PV inicial por porte 10/20/30/45/60 (valores meus, ajustáveis); sem limite de animais por dono; sem botão de subir de nível do animal (`LevelUpCompanion` fica sem gatilho de interface até haver regra de XP do animal); o animal não escolhe alvo sozinho (o jogador toca no inimigo); efeitos dos truques (Proteger, Distrair, Resgatar etc.) seguem narrativos: o painel só registra a obediência; sem tela separada para a escolha do ataque (aparece no próprio card logo após adestrar).
- **Validação:** nada compilado nem executado; sem teste de interface; conferência estática de imports e assinaturas por leitura.

## 2026-10-24 — engine: ataque, truques, nível e turno do animal (N-32.3, não compilado)

- `Companion.kt`: `CompanionState` ganhou `attackId`, `attackLevel`, `tricks` e `lastLearnDay` (padrões; dados antigos seguem válidos). `Companions`: `attackDamage` (Ataque × fator, para cima), `effectChance` (base + 5% por nível, teto 90%), `d20Success` (20 natural passa, 1 natural falha), `trickD20Percent` (+3 por nível de adestramento), `orderChance` (d20 + (100 − d20) × lealdade ÷ 100; 100 = 100%) e `learnSuccess` (d20 + lealdade ÷ 10 + 3 por nível).
- Comandos e eventos: `ChooseCompanionAttack` (uma vez), `RaiseCompanionAttack` (gasta 1 ponto de habilidade do animal), `LevelUpCompanion` (nível +1, lealdade +5 com teto 100, 1 ponto de habilidade a cada 3 níveis), `LearnCompanionTrick` (1 tentativa por descanso, exige lealdade mínima, d20 rolado por quem chama) e `OrderCompanionTrick` (d100 rolado por quem chama; em combate só truque de combate); eventos `CompanionAttackChosen`, `CompanionAttackRaised`, `CompanionLeveledUp`, `CompanionTrickLearnAttempted`, `CompanionTrickOrdered`. Ramos novos em `decide` e `apply`.
- `GameEngine.companionStrike`: no turno do animal aplica o dano (`Damage`), a condição se o d100 do efeito for ≤ à chance (`AddCondition`) e passa o turno (`NextTurn`); recusa fora do turno, sem combate e contra dono ou aliados.
- ASSUMINDO: o ataque do animal sempre acerta (sem teste de acerto, defesa nem Resistência do alvo); `attackId`, dano, chance, dificuldade e lealdade mínima vêm do pacote (N-32.2) por quem chama, e o motor só guarda; o aprender soma também o bônus de adestramento; ordem de truque de combate não gasta o turno do dono (a ordem só registra o resultado; o efeito do truque, como Proteger e Distrair, fica para o N-32.4/mestre); sem escolha automática do alvo pelo animal.
- Testes: `CompanheiroCombateN32Test` (6) escrito. **Validação:** nada compilado nem executado; conferência estática: ramos novos nos `when` exaustivos de `Command` (`Commands.kt`) e `Event` (`Events.kt`), contas dos testes feitas à mão.

## 2026-10-24 — rules: pacote do companheiro, `companheiros.txt` (N-32.2, não compilado)

- Novo arquivo opcional `companheiros.txt` (`PackageFiles.COMPANIONS`; `PackageData.companions`: `CompanionData`; herança por id; `RulePackage.companions`, `companionAttacks`, `companionAttack`, `companionTrick`, `companionFood`). Linhas por tipo: `corpo`, `ataque` (dano leve/normal/alto = ×0,8/×1/×1,3 do Ataque do animal; efeito `-`, `condicao:<id>`, `elemento:<id>` ou `distancia`; chance d100 base só em condição), `truque` (dificuldade d20 1–20, lealdade mínima 0–100, combate sim/nao) e `comida` (ganho base, preferida sim/nao). Parser recusa: corpo fora de `Companions.BODY_TYPES`, corpo sem exatamente 3 ataques, condição, item ou corpo inexistente, dano/dificuldade/ganho fora da faixa e ids duplicados.
- Sistema próprio: 6 tipos de corpo, 18 ataques, 12 truques (simples 5/10, médio 8/25, difícil 11/40, mestre 14/60; 3 de combate) e 27 comidas por tipo; 13 itens narrativos novos em `itens.txt` (`refeicao-preparada`, `refeicao-de-carne`, `ovo`, `fruta`, `fruta-rara`, `mel`, `doce`, `iguaria`, `nectar`, `cogumelo-raro`, `presa-viva`, `presa-rara`, `peixe-raro`). `BundledContent` passou a ler `companheiros.txt`.
- ASSUMINDO: só dados e leitura (sem cálculo de ataque, chance de efeito, truque nem turno: N-32.3); "preferida" = comida "boa" do tipo (dobra o ganho no motor); "peixe raro" e "fruta rara" viraram itens próprios (`peixe-raro`, `fruta-rara`) em vez de qualidade; sem comida odiada (o animal aceita só o que o tipo lista); ataques com efeito `elemento` e `distancia` ficam sem chance (valem sempre).
- Testes: `CompanheiroPacoteN32Test` (5) escrito. **Validação:** nada compilado nem executado (sem Gradle nem rede); conferência estática: 149 itens com ids únicos, 18 ataques (3 por corpo), 12 truques, comidas apontando para itens existentes.

## 2026-10-24 — engine: companheiro adestrado, estado e lealdade (N-32.1, não compilado)

- `Companion.kt` (novo): `Companions` (tipos de corpo, teto de lealdade 100, fatores por nível do animal 100/75/50/25% e por grau do Adestrador 100% a 200%, `loyaltyGain` com um só arredondamento para cima e mínimo 1), `CompanionState` (entidade, dono, tipo de corpo, lealdade, nível de adestramento, dia do último carinho), comandos `TameCompanion` (lealdade inicial = d20 rolado pelo chamador, 1..20), `FeedCompanion` (ganho base da comida + grau do Adestrador) e `PetCompanion` (+3 base, uma vez por descanso/dia), eventos `CompanionTamed` e `CompanionLoyaltyChanged`. `GameState.companions` (padrão vazio, dados antigos seguem válidos); ramos novos em `decide` (`Commands.kt`) e `apply` (`Events.kt`).
- O animal é uma entidade NPC comum; adestrar define a relação animal→dono em pelo menos 10 (`ALLY_RELATION_MIN`), então `allyIdsInCombat` já o reconhece como aliado.
- ASSUMINDO: o chamador rola o d20 e informa o ganho base da comida (qualidade e dobro da preferida ficam para o módulo do pacote); sem limite de animais por dono neste módulo; sem perda de lealdade; subir de nível do animal (+5 de lealdade), ataque, truques, turno e painel ficam para os próximos módulos.
- Testes: `CompanheiroN32Test` (7) escrito. **Validação:** nada compilado nem executado (sem Gradle nem rede para baixá-lo); conferência estática: ramos novos em todos os `when` exaustivos de `Command` e `Event` (só `Commands.kt` e `Events.kt`; `AutomaticTimeline` tem `else`) e contas dos testes feitas à mão.

## 2026-10-24 — docs: ficha do animal adestrado, decisões do companheiro (N-32, só documentação)

- `docs/REFINAMENTOS_ATRIBUTOS_COMBATE.md` §15.6 e `PLANO_RPG_SOLO.md` (Andamento da seção 3.10): registram a ficha própria do animal (3 pontos de status em Ataque, Resistência, Velocidade e Destreza; 1 ponto de habilidade a cada 3 níveis; uma só habilidade de ataque; 6 tipos de corpo com 3 opções de ataque cada; o jogador escolhe 1 como único ataque e os pontos de habilidade sobem o nível dela), truques em d20 (+15% por nível de adestramento) e lealdade (d20 automático ao adestrar, 100% = 100% de chance, mais difícil em níveis altos, sobe com comida, carinho e nível) e o nível do Adestrador (1 a 5) que multiplica o ganho de lealdade (×1 a ×2) e dá +3 no d20 da captura por nível.
- Também: painel "Companheiro" na aba Jogar (status, ataque, adestramento, truques, alimentar e carinho); comidas por tipo de corpo (comum +2, boa +5, rara +10; preferida dobra; carinho +3 por descanso); efeitos dos 18 ataques por tipo de corpo (dano leve/normal/alto ×0,8/×1/×1,3; chance de efeito d100 base + 5% por nível da habilidade, teto 90%; condições já existentes); 12 truques sugeridos em 4 níveis de dificuldade e a regra de combate: o animal tem o turno dele e segue a lógica de NPC companheiro (aliado, relação ≥ 10, `allyIdsInCombat`).
- ASSUMINDO: numerado N-32; a ordem de truque de combate não gasta o turno do dono e o animal vira entidade NPC; os 6 tipos de corpo (quadrúpedes, alados, rastejantes, aquáticos, humanoides, insetos e aracnídeos) e as opções de ataque vieram de proposta aceita; valores marcados com 🔶 são propostas aceitas para ajuste. Sem código novo.
- **Validação:** nada compilado nem executado (só documentação).

## 2026-10-24 — rules: nova profissão Adestrador, 5 degraus por porte do animal (N-31, não compilado)

- `habilidades-arvore.txt`: árvore `adestrador` (104ª profissão) com 5 degraus (1, 7, 13, 21, 30; degrau 1 grátis), todos passivos (+N na perícia `adestrador`): pequenos animais, médios, grandes, feras e bestas, criaturas colossais. `personagem-catalogo.json`: entrada editorial `adestrador` (escopo `adestramento`, +1).
- `receitas.txt`: 5 receitas `ade-*` sem entrada, cada uma liberada pelo degrau do seu porte (dificuldade 5, 10, 15, 25 e 35); sem falha garantida a partir do degrau 3, 4 e 5 nos três primeiros portes; feras e colossais sempre arriscam. `itens.txt`: 5 itens narrativos de resultado (`animal-pequeno-adestrado`, `animal-medio-adestrado`, `animal-grande-adestrado`, `fera-adestrada`, `criatura-colossal-adestrada`).
- Testes: `SkillTreeCatalogTest` ajustado (lista de árvores de 5 degraus e total de 104 profissões); sem testes novos.
- ASSUMINDO: o item é a marca do sucesso e o mestre narra o que o animal faz (sem entidade de companheiro, que segue pendente); sem limite por cena; o Treinador continua como profissão de ensino em geral; README e PLANO passam a contar 104 profissões.
- **Validação:** nada compilado nem executado; conferência estática: catálogo com 1368 habilidades de 20 colunas e ids únicos, JSON válido com 104 profissões, receitas apontando para itens e degraus existentes.

## 2026-10-24 — rules: montaria e ave em combate (pendência do N-24, não compilado)

- `habilidades-arvore.txt`: degrau 3 (nível 13) do Tratador de Montarias virou ativo (BUFF em quem usa, 3 PM, 4 rodadas: velocidade +2 e defesa +1, +1 por nível da habilidade) e o do Tratador de Aves Mensageiras também (percepção +2, +1 por nível). Sem código novo.
- ASSUMINDO: montaria e ave são bônus temporários de quem usa, sem entidade própria e sem estado de "montado"; o degrau 3 perde o bônus passivo de +3 na perícia (fica o +2 do degrau 2 entre os níveis 13 e 20); Criador de Animais e Treinador (companheiro) e Tatuador seguem pendentes.
- **Validação:** nada compilado nem executado; sem testes novos, por orientação do proprietário. `SkillTreeCatalogTest` e `OficioN24Test` não dependem do degrau 3 ser passivo (conferido por leitura).

## 2026-10-24 — engine/rules: Inspirar, buff pequeno em aliados (pendência do N-24, não compilado)

- Motor: novo destinatário `SkillEffectRecipient.ALLIES`, comando `ApplyAllySkillEffects` e evento `AllySkillEffectsApplied` (aplica o mesmo efeito temporário a todos os aliados de uma vez; reaplicar troca o efeito anterior da mesma habilidade). `GameState.allyIdsInCombat` define aliado: NPC vivo e de pé na iniciativa cuja relação com o personagem é ≥ `ALLY_RELATION_MIN` (10, simpatia). Recusa fora de combate, fora do turno de quem usa, sem aliado elegível ou com efeito não positivo.
- Catálogo: o parser aceita `ALLIES` só com ação `MODIFIER`, custo positivo, efeitos de combate positivos, sem queda por nível e com duração. Degrau 3 de Artista, Músico, Ator e Dançarino (nível 13) virou ativo (BUFF, 3 PM, 3 rodadas, +1 e +1 por nível da habilidade): precisão, ataque, defesa e velocidade nos aliados.
- App: `SkillTreeActions.activate` valida o aliado antes de gastar PM e envia o efeito; a tela não mudou (sem seletor de alvo, o botão Ativar já serve).
- ASSUMINDO: o usuário não recebe o efeito (só aliados); o motor não tem lados, então o mestre cria o aliado mudando a relação do NPC com o personagem; só em combate; o degrau 3 deixa de dar o bônus passivo +3 na perícia (fica o +2 do degrau 2 entre os níveis 13 e 20; degraus 4 e 5 seguem passivos); Tatuador, montaria e companheiro continuam pendentes.
- **Validação:** nada compilado nem executado; sem testes novos, por orientação do proprietário.

## 2026-10-24 — rules: bônus base por faixa de nível, coluna `escala` (N-12, não compilado)

- `itens.txt` coluna 15 opcional `escala` (`ItemDef.scaleScope`): o item informa o escopo que escala e o nível mínimo define o bônus de qualidade **normal** = ⌈nível ÷ 10⌉ (×5 em `max_pv`); `RulePackage.levelScaleBase` e `equipmentBonus` somam esse valor depois de aplicar a qualidade (ótima 125%, rara 150%, épica 200%, lendária 250%) e a metade da penalidade de peso/tipo. Documentado no cabeçalho de `itens.txt` e em `FORMATO_PACOTE.md`.
- Tabela decidida: peito → PV máximo; elmo → Sorte; luvas → Destreza; botas → Agilidade; calça → defesa; arma → ataque (cajado: Inteligência). Nível 1/10/20/30 = bônus 1/1/2/3 (peito 5/5/10/15 PV).
- ASSUMINDO: itens atuais não mudam (todos declaram efeito e a escala não vale quando o escopo já tem efeito declarado); a escala vale só para itens novos que usem a coluna; encantamentos continuam somando por fora, acima do normal; o arredondamento da qualidade segue o código atual (`scaleByQuality` arredonda ao mais próximo, não para cima), sem alteração.
- **Validação:** nada compilado nem executado; `EscalaNivelTest` (3) escrito.

## 2026-10-24 — rules: rumores, contratos, desarmar e reprogramar por receita (pendência do N-23, não compilado)

- `receitas.txt`: 5 receitas `com-*` (rumores: Estalajadeiro e Taverneiro; contrato: Comerciante, Advogado e Escolta Profissional) e 2 `mec-*` (desarmar engenhoca: Mecânico; reprogramar artefato: Mecânico de Artefatos), sem entrada, liberadas no degrau 2 e sem falha no degrau 4. `itens.txt`: `rumor-ouvido`, `contrato-fechado`, `engenhoca-desarmada`, `artefato-reprogramado` (narrativos). Sem código novo.
- ASSUMINDO: o item é a marca do resultado e o mestre decide o conteúdo (rumor verdadeiro ou falso, termos do contrato, o que o artefato passa a fazer); rumores e contratos não mexem em preço nem em relação de NPC pelo motor; sem limite por cena; outras profissões de Comércio seguem narrativas.
- **Validação:** nada compilado nem executado; `ComercioMecanismosN23Test` (1) escrito; conferência estática: 94 receitas, ids únicos, itens e degraus existentes.

## 2026-10-24 — rules: ações de Furtividade por receita (pendência do N-22, não compilado)

- `receitas.txt`: 4 receitas `fur-*` sem entrada (rastrear: Caçador de Recompensas; colher pistas: Detetive; desarmar armadilha: Perito em Armadilhas; abrir fechadura: Espião), liberadas no degrau 2 e sem falha no degrau 4. `itens.txt`: 4 itens narrativos de resultado (`rastro-seguido`, `pista-colhida`, `armadilha-desarmada`, `fechadura-aberta`). Sem código novo.
- ASSUMINDO: o item é a marca do sucesso na ficha; o mestre vê o item e narra a consequência (o motor não abre portas nem revela segredos sozinho); sem limite por cena; Mensageiro e Carcereiro seguem sem receita; o item pode ficar acumulado no inventário.
- **Validação:** nada compilado nem executado; `FurtividadeN22Test` (1) escrito; conferência estática: 87 receitas, ids únicos, itens e degraus existentes.

## 2026-10-24 — ai/app: gatilho garantido da oportunidade de ofício (não compilado)

- `ContextInput.craftOpportunity` (via `PlayInput` e `PlayController.craftOpportunity`, ligado no `AppModel` quando o pacote ativo tem receitas): enquanto o fato `oficio-oferecido` não existe em `GameState.facts`, fora de combate e sem teste pendente, o contexto traz um lembrete da regra 18; o mestre oferece a chance na narração e grava o fato com `record_fact`, e o lembrete some. `CRAFT_OFFER_FACT` em `Master.kt`; regra 18 do prompt cita o registro.
- ASSUMINDO: o lembrete é pedido, não obrigação: se a cena não couber, o mestre adia e o lembrete volta na jogada seguinte; se o mestre oferecer e não gravar o fato, o lembrete continua; campanhas já salvas sem o fato recebem o lembrete uma vez; sem código no motor.
- **Validação:** nada compilado nem executado; `ReferenceScenesTest` ganhou 1 teste (lembrete liga, some com o fato e não aparece sem a opção).

## 2026-10-24 — app: tela de receitas de ofício na aba Jogar (não compilado)

- `PlayScreen`: `RecipesPanel` (card recolhível "Ofícios e receitas (N)") lista as receitas liberadas ao herói (`AppModel.recipesView`, com nomes de item do pacote) e o botão "Fazer" chama `AppModel.craftRecipe` via `act` (trava de turno). Cobre preparos, forja, consertos, identificação, coleta (`col-*`), pesca/mergulho (`mar-*`) e apresentações (`art-*`). `RecipeView` e 4 strings novas.
- ASSUMINDO: o resultado (sucesso, falha ou recusa, inclusive em combate) aparece como texto no próprio card; sem prévia de chance nem seletor de qualidade; o painel só aparece com pelo menos uma receita liberada e fica habilitado só com a tela livre; sem lista de materiais do inventário no card.
- **Validação:** nada compilado nem executado; sem teste de interface.

## 2026-10-24 — ai: mestre oferece coleta, pesca e ofícios sem o jogador pedir (não compilado)

- `MasterPrompt.SYSTEM`: regra 18, "Oportunidades de ofício": ao menos uma vez por campanha, quando a cena permitir, o mestre mostra na narração uma chance natural de coletar, caçar, pescar, mergulhar ou se apresentar, sem o jogador pedir, e deixa a escolha com ele. Não repete se as cenas recentes já mostraram uma; não resolve a coleta nem concede itens (isso é do motor via receitas `col-*`, `mar-*` e `art-*`); não cita receitas, degraus nem números.
- ASSUMINDO: só instrução de prompt (sem contador no motor): "uma vez" depende do mestre ver as cenas recentes e a linha do tempo, então pode repetir ou atrasar; um gatilho garantido por código exigiria registrar o aviso no estado e fica fora. `ReferenceScenesTest` ajustado para exigir a regra no prompt.
- **Validação:** nada compilado nem executado.

## 2026-10-24 — rules: pesca, mergulho e apresentações (pendência do N-24, não compilado)

- `receitas.txt`: 5 receitas `mar-*` (Pescador, Pescador de Profundidade, Mergulhador, Navegador, Marinheiro de Carga) e 4 `art-apresentar-*` (Artista, Músico, Ator, Dançarino), tipo `criar` sem entrada, liberadas pelo degrau 2 e sem falha no degrau 4. Artes rendem 5 de prata (`moeda:5`). `itens.txt`: `peixe-fresco`, `alga-marinha`, `perola-bruta`. Sem código novo.
- ASSUMINDO: dificuldade 10–20; sem limite por cena ou lugar (o mestre decide); Tatuador não tem receita. **Seguem pendentes:** montaria e companheiro (Animais) e inspirar (Artes), por exigirem entidade/efeito novo no motor.
- **Validação:** nada compilado nem executado; `MarArtesN24Test` (1) escrito.

## 2026-10-24 — rules: coleta de materiais da Exploração (pendência do N-23, não compilado)

- `receitas.txt`: 9 receitas `col-*` (tipo `criar`, sem entrada), uma por profissão de Exploração (Caçador, Guarda-Florestal, Guia de Floresta/Montanha/Deserto, Minerador, Geólogo, Observador do Clima, Cartógrafo de Campo). Liberadas pelo degrau 2 e sem falha no degrau 4; entregam materiais já existentes em `itens.txt` (carne, couro cru, madeira, fibra, ervas, minério, cristal, cogumelo, pedras de terra e vento). Usa `executeRecipe`/`craftRecipe` existentes; sem código novo (o parser e o motor já aceitam `criar` sem entrada).
- ASSUMINDO: dificuldade 10–20; falha não perde nada (não há entrada); sem limite por cena, tempo ou lugar (o mestre decide quando permitir); Pescador e Mar seguem para as ações do N-24; sem tela de receitas.
- **Validação:** nada compilado nem executado; `ColetaN23Test` (1) escrito.

## 2026-10-24 — rules: cura das classes Curandeiro e Médico de Campo (pendência do N-22, não compilado)

- `habilidades-arvore.txt`: o posto 6 (Amparo Avançado) de `curandeiro` e de `medico-de-campo` passa a `OUT_OF_COMBAT` com efeito `cura` (Curandeiro: custo 6 PM, cura 10 + 2/nível; Médico de Campo: custo 5 PM, cura 8 + 2/nível). Usa o fluxo existente de `SkillTreeActions.activate` (cura o herói ou um aliado vivo, só fora de combate); sem código novo.
- ASSUMINDO: valores de custo e cura escolhidos entre os degraus 2 e 4 de Cuidados (N-22); o bônus de combate `resistencia_dano` do posto 6 dessas duas classes deixa de existir (postos 3, 4 e 7 mantêm); posto 7 (culminância) e demais classes inalterados; sem tela nova.
- **Validação:** nada compilado nem executado; `CuraClassesN22Test` (1) escrito.

## 2026-10-24 — Fase 20 concluída em código: revisão geral (N-28, não compilada)

- **Suíte completa:** não executada. `./gradlew --offline :engine:test :rules:test :ai:test` falhou ao baixar o Gradle (sem rede), então nada compilou nem rodou. Testes novos da Fase 19 e 20 seguem não executados: `DegrausN19Test` 2, `OficioN20Test` 13, `OficioN21Test` 6, `OficioN22Test` 5, `OficioN23Test` 5, `OficioN24Test` 2, `CuraPercentualN26Test` 4, `AmeacaN27Test` 4.
- **Conferência estática (script local):** 1363 habilidades com 20 colunas, ids e nomes únicos e pré-requisitos válidos; todas as receitas apontam para itens e degraus existentes; todo `item_<id>_percentual` aponta para item existente; arquivos de dados terminam como antes. Ajuste encontrado e feito no N-24: `SkillTreeCatalogTest` (culminância ofensiva) e `CriacaoDeFichaENpcTest` (teto de PV do N-27). Nenhuma regressão achada por leitura.
- ASSUMINDO: o N-25 (Joias e Construção) segue ⛔ bloqueado por gemas e acampamento e fica fora da Fase 20; fórmulas e testes antigos que dependam dos valores anteriores só serão confirmados no CI.
- **Pendente fora do ambiente:** `./gradlew test :app:assembleDebug` e correção do que falhar (inclui ktlint).

## 2026-10-24 — rules/ai: categorias de ameaça e teto de PV sem pacote (N-27, não compilado)

- `ThreatCategory` (capanga ×0,5, comum ×1, elite ×1,5, chefe ×2, chefe final ×3, arredondando para cima, mínimo 1); `NpcProposal.threat`/`level`; `NpcFactory.create` com pacote multiplica o PV (recurso de morte do manifesto) da ficha derivada por 5 × Resistência. `request_npc` da IA aceita `threat` e `level` (1–99; padrão comum e nível 1).
- Sem pacote: recurso negativo é recusado (antes `Resource` lançava exceção na construção) e o `pv` é recortado a 5 × (nível + 2) × multiplicador, com aviso.
- ASSUMINDO: sem pacote o recurso limitado é o de id `pv`; o teto não vale para NPCs já salvos; PM e PA não são escalados pela categoria; sem escala automática por nível do jogador (a IA informa `level`); `CriacaoDeFichaENpcTest` ajustado (nível 5 para o NPC de 22 PV).
- **Validação:** nada compilado nem executado; `AmeacaN27Test` (4) escrito.

## 2026-10-24 — rules/app: itens de cura em percentual (N-26, não compilado)

- `criacao.txt`: propriedade opcional `item_<id>_percentual` (1–100, validada) ao lado de `quantidade`; `RulePackage.healAmount` cura o maior entre o valor fixo e esse % do máximo do recurso (arredondado para cima). `InventoryActions.useItem` usa `healAmount`. Valores: bandagem 10%, poções de cura 20/30/50/100% (menor, comum, maior, suprema), pergaminhos de cura 40/70%; PM e PA seguem fixos.
- ASSUMINDO: o percentual também escala pela qualidade do item (limitado a 100); a cura de `OUT_OF_COMBAT` das profissões e a cura de poderes não mudam; sem efeito para pacotes importados que não declaram `percentual`.
- **Validação:** nada compilado nem executado; `CuraPercentualN26Test` (4) escrito; documentado em `FORMATO_PACOTE.md`.

## 2026-10-24 — rules: Onda 3, Mar, Animais, Artes e Identificação (N-24, não compilado)

- `habilidades-arvore.txt`: 21 profissões (5 de Mar e rios, 4 de Animais e montarias, 5 de Artes e performance, 7 de Identificação e relíquias) com 5 degraus (1, 7, 13, 21, 30; degrau 1 gratuito; posições de pergaminho 1–5), todas passivas (+N na perícia do ofício).
- `receitas.txt`: 7 receitas `ide-*` (identificar relíquia, reconhecer falsificação, decifrar mapa por tradução e por criptoanálise, examinar achado, restaurar e reparar relíquia) liberadas por degrau; `itens.txt`: 7 itens narrativos de relíquias e mapas.
- ASSUMINDO: Mar, Animais e Artes ficam só com os degraus passivos (pescar/coletar, mergulho, montaria e companheiro, apresentação que rende prata, inspirar e tatuagem não têm ação nem receita); as receitas de identificação mantêm o item na falha; relíquia desconhecida, falsa e quebrada são concedidas pelo mestre; sem tela.
- **Validação:** nada compilado nem executado; `OficioN24Test` (2) escrito; `SkillTreeCatalogTest` ajustado (72 árvores com 5 degraus).

## 2026-10-24 — rules/ai/app: Onda 2, Exploração, Comércio e Mecanismos (N-23, não compilado)

- `habilidades-arvore.txt`: 23 profissões (9 de Exploração, 10 de Comércio e diplomacia, 4 de Mecanismos) com 5 degraus (1, 7, 13, 21, 30; degrau 1 gratuito; posições de pergaminho 1–5). Caçador, Guarda-Florestal e Escolta Profissional mantêm as habilidades de combate antigas dos postos 1, 3, 4, 5 e 7; as demais são passivas (+N na perícia do ofício).
- `RulePackage`: `hazardReductionPercent` (maior degrau de Exploração: 3 = 10%, 4 = 20%, 5 = 30%), `hazardDamage(…, reducePercent)` (mínimo 1) usado por `CheckMenu.rollDamage`; `tradePercent` (Comerciante e Contador: degraus 2 a 5 = 5/10/15/20%), `discountedPrice` e `boostedSale` usados em `InventoryActions.trade` (desconto na compra, bônus na venda).
- `receitas.txt`: 7 receitas `mec-*` (engrenagens, molas, consertar engenhoca, armadilha de mola, engenhoca de fumaça, relógio de bolso, restaurar artefato) liberadas por degrau; `itens.txt`: 8 itens de Mecanismos.
- ASSUMINDO: degraus 2–5 de Exploração e Comércio são passivos; só Comerciante e Contador mexem em preço (as demais de Comércio seguem narrativas); o bônus de perigo vale só para perigos por perfil (`hazard`), não para dano direto; **coleta de materiais (ervas, minério, caça) fica para depois** (sem ação nem receita de coleta); desarmar e reprogramar (Mecanismos) e rumores/contratos (Comércio) não têm ação; itens de Mecanismos são narrativos; sem tela.
- **Validação:** nada compilado nem executado; `OficioN23Test` (5) escrito; `SkillTreeCatalogTest` ajustado (51 árvores com 5 degraus; a culminância ofensiva agora é checada em qualquer degrau de profissão).

## 2026-10-24 — rules/app: Onda 1b, Preparos, Cuidados e Furtividade (N-22, não compilado)

- `habilidades-arvore.txt`: 16 profissões (7 de Preparos, 3 de Cuidados, 6 de Furtividade e investigação) com 5 degraus (1, 7, 13, 21, 30). Nas de Cuidados os degraus 1, 2, 4 e 5 são `OUT_OF_COMBAT` com efeito `cura` (custo em PM, cura crescente; o degrau 1 é gratuito); nas 4 de combate (Toxinas, Caçador de Recompensas, Espião, Perito em Armadilhas) ficaram as habilidades de combate antigas dos postos 1, 3, 4, 5 e 7.
- O carregador exige que `OUT_OF_COMBAT` declare custo e recurso e só aceite efeito `cura`. App: `SkillTreeActions.activate` cura o herói ou um aliado vivo fora de combate (gasta PM, cura `valueAt(nível)` no recurso de saúde do pacote).
- `receitas.txt`: 17 receitas de preparo liberadas por degrau; `itens.txt`: 10 itens de material e preparo. Afanar: `RulePackage.canPilfer` (degrau 1 de Ladino, Assassino, Agente das Sombras ou Espião) e `InventoryActions/AppModel.pilfer` sobre `attemptPilfer`.
- ASSUMINDO: refeições, cerveja, perfume e veneno de lâmina são itens narrativos (sem buff nem condição até haver ações em `criacao.txt`); Furtividade sem receitas (rastrear, pistas, desarmar armadilha e abrir fechaduras ficam para depois); afanar usa Destreza e Agilidade base da ficha; **cura das classes Curandeiro e Médico de Campo não foi feita** (as cadeias de classe seguem de combate; só as profissões de Cuidados curam); sem tela.
- **Validação:** nada compilado nem executado; `OficioN22Test` (5) escrito; `SkillTreeCatalogTest` ajustado (28 árvores com 5 degraus).

## 2026-10-24 — rules/app: Onda 1a, Forja e armas e Vestuário e couro (N-21, não compilado)

- `habilidades-arvore.txt`: as 12 profissões (Ferreiro, Armeiro, Armeiro de Armaduras, Perito em Arcos, Fabricante de Arcos e de Flechas, Alfaiate, Tecelão, Curtidor, Sapateiro, Cordoeiro, Preparador de Peles) passam de 7 para 5 degraus (níveis 1, 7, 13, 21, 30; degrau 1 gratuito; posições de pergaminho 1–5).
- `receitas.txt`: colunas `habilidade` (degrau que libera) e `garantida_por` (degrau sem falha); 28 receitas novas; o parser recusa receita que cria equipamento acima do limite de nível do degrau (1/5/10/20/30, `CRAFT_TIER_LEVEL_CAP`). `itens.txt`: materiais (`fibra-vegetal`, `tecido`, `corda`, `flecha`) e 7 peças quebradas.
- `RulePackage`: `recipeBlock`, `craftTierBonus` (+5% por degrau aprendido além do primeiro), `availableRecipes`, `smithEnchantBlock`, `enchantMaterial`. App: `craftRecipe`, `availableRecipes` e `smithEnchantItem` (Ferreiro degrau 5 encanta peito/arma gastando 1 pedra do elemento, sem preço em moedas).
- ASSUMINDO: degraus 2–5 são passivos (+N na perícia do ofício, como antes) e liberam receitas; `OUT_OF_COMBAT` segue sem uso (entra com cura/furto no N-22); sem tela de receitas; mapa pedra→elemento (gelo=água, raio=ferro, sombra=trevas); itens quebrados são `narrativo` e a IA/mestre os concede; a "resistência ao fogo" do Ferreiro fica fora até haver resistência elemental.
- **Validação:** nada compilado nem executado; `OficioN21Test` (6) escrito; `SkillTreeCatalogTest` ajustado (5 degraus nas 12 árvores).

## 2026-10-24 — engine/rules: mecânicas comuns de ofício (N-20, não compilado)

- `CraftKind` (criar, preparar, consertar, identificar), `CraftChance` e `GameEngine.attemptCraft`/`attemptPilfer` (+ `CampaignSession`): d100 no log; sucesso consome as entradas e entrega as saídas; falha perde metade das entradas fora de `manter_na_falha`; afanar usa a chance de acerto (Destreza × Agilidade) e, ao falhar, derruba em 10 a relação do alvo com o ladrão. Nada vale em combate.
- Pacote: `receitas.txt` (`RecipeDef`, validação de ids, tipo, nível e dificuldade; herança por id), `RulePackage.recipe/recipes/craftChance/executeRecipe` (a IA nunca inventa receita), 4 receitas de exemplo e carregamento no app (`BundledContent`).
- ASSUMINDO: chance = 50% + 5% × Habilidade + 2% × Sorte + 5% × degrau acima do primeiro − dificuldade (5–95%; 100% se a habilidade garante); falha de conserto mantém a peça e perde metade dos materiais; sem durabilidade nem item "quebrado" no catálogo (receitas de conserto/identificação só quando o pacote declarar os ids); sem tela, proposta da IA nem habilidade `OUT_OF_COMBAT` ligada (entram com as ondas N-21 a N-24).
- **Validação:** nada compilado nem executado; `OficioN20Test` (engine 8, rules 5) escrito.

## 2026-10-24 — engine/rules/app: degraus de habilidade (N-19, não compilado)

- `TIER_LEVELS` 1, 7, 13, 21, 30 pelo nível do personagem; degrau 1 de classe e profissão gratuito e concedido na criação (153 linhas do catálogo); `SkillActionKind.OUT_OF_COMBAT`; concessão automática pula o degrau 1 que ainda não cumpre requisitos.
- ASSUMINDO: níveis das cadeias atuais mantidos até os degraus por profissão (N-21 em diante); nenhuma habilidade usa a nova ação ainda.
- **Validação:** nada compilado nem executado; `DegrausN19Test` (2) escrito e `SkillTreeCatalogTest` ajustado.

## 2026-10-24 — Fase 18 concluída em código: elementos e encantamentos (N-16 a N-18, não compilada)

- **Suíte completa:** não executada. `./gradlew --offline :engine:test :rules:test :ai:test` falhou ao baixar o Gradle (sem rede), então nada compilou nem rodou; os 12 testes novos da fase (`ElementosN16Test` 7, `EncantamentoN17Test` 3, `DiasPergaminhoN18Test` 4, `PergaminhoElementoN18Test` 2) seguem não executados.
- **Conferência estática:** corrigida a ordem de imports em `LocalActions.kt` (ktlint) e removido um import sem uso em `SkillTreeCatalog.kt`; `when` sobre eventos têm `else`; ids com `@elemento` passam por `ItemRef`. Nenhuma regressão encontrada por leitura.
- **Pendente fora do ambiente:** `./gradlew test :app:assembleDebug` e correção do que falhar.

## 2026-10-24 — engine/rules/ai/app: pergaminhos de elemento e contador de dias (N-18, não compilado)

- Motor: `GameState.day`, `AdvanceDays`, `ApplyScrollEnchant` e `scrollEnchants` (arma ou peito equipado, um por peça, vence ao passar os dias); descanso local avança 1 dia. 7 pergaminhos `pergaminho-elemento-*` (1 dia; ação `encantar`), `scrollBlock` recusa peça encantada ou com elemento próprio; o golpe usa o elemento do pergaminho (arma e peito).
- ASSUMINDO: sem comando de dias para a IA; preços e a falta de material/item mágico/criação são propostas; o peito com pergaminho também reduz 50% das condições.
- **Validação:** nada compilado nem executado; `DiasPergaminhoN18Test` (4) e `PergaminhoElementoN18Test` (2) escritos.

## 2026-10-24 — rules/engine/app: encantamento do ferreiro (N-17, não compilado)

- Encantamento permanente no id (`base#qualidade@elemento`), só peito e arma, um por peça, sem elemento próprio; preço ⌈5 × item × qualidade⌉; `enchantItem` (ferreiro NPC) troca a peça pela encantada. Arma encantada dá elemento ao golpe; peito encantado define o elemento do defensor (Luz/Trevas ignoram o outro do par) e reduz em 50% o dano das condições (`damageFactorPercent`).
- ASSUMINDO: sem tela de ferreiro nem desencantar; peça só desequipada e fora de combate; peça com elemento próprio não aceita encantamento.
- **Validação:** nada compilado nem executado; `EncantamentoN17Test` (3) e +1 em `ElementosN16Test` escritos.

## 2026-10-24 — engine/rules/app: elementos e condições (N-16, não compilado)

- `ElementChart`: ciclo água>fogo>ferro>vento>terra>água (+50%; o oposto zera o ataque puro), Luz/Trevas +50% nos demais e ×2 entre si, magia combinada +50% (soma com vantagem; 50% contra o elemento que vence um dos dois). `ConditionChance`: base + 2% por Sorte, teto 90%, itens/buffs até 100%. `elementPercent` no ataque unificado e `applyConditionByChance` (d100 no log).
- `itens.txt` colunas 12–14 (`elemento|condicao|chance`, só arma), `espada-de-brasa` e `adaga-envenenada`; catálogo de habilidades aceita `ferro`/`luz`/`trevas`; golpe do app usa elemento da habilidade ou da arma contra a afinidade do alvo e aplica a condição da arma.
- ASSUMINDO: `METAL`=ferro, `YANG`=Luz, `YIN`=Trevas; alvo sem afinidade = sem elemento (NPC até o N-17); percentual antes da resistência fixa; nenhuma habilidade declara elemento ainda; custo da magia combinada pendente.
- **Validação:** nada compilado nem executado; `ElementosN16Test` (6 testes) escrito.

## 2026-10-24 — engine/app: Sorte de equipamento e teto de crítico (N-15, não compilado)

- A Sorte de atributo segue com teto 6 (70%); a Sorte de itens (`luckBonus`) passa do teto, +10% por ponto, até 100% (limite do d10 mínimo 1); `unifiedAttackBetween(luckItemBonus)` e `CombatActions` separam as duas partes.
- ASSUMINDO: só equipamento conta como Sorte de item (encantamentos entram no N-17); buffs e traços ficam sob o teto; Sorte de item negativa conta 0.
- **Validação:** nada compilado nem executado; 2 testes novos em `UnifiedCombatTest`.

## 2026-10-24 — rules/app: escudo e arma de duas mãos (N-14, não compilado)

- Coluna 11 `maos` em `itens.txt`; arma de duas mãos bloqueia o escudo nos dois sentidos (`handsConflict`) e rende ataque ×1,5; escudos dão Resistência (`resistencia:+1;max_pv:+5`); novos `montante` e `arco-longo`.
- ASSUMINDO: escudo +1 em qualquer nível até os itens de nível alto; ×1,5 só em `ataque`; bloqueio só ao equipar.
- **Validação:** nada compilado nem executado; `EscudoDuasMaosN14Test` (4 testes) escrito.

## 2026-10-24 — rules/app: peso, classe e penalidade (N-13, não compilado)

- Peso de equipamento (`peso`, coluna 9) e tipo de arma (`tipo`, coluna 10) em `itens.txt`; `armorWeight` (13 pesadas, 18 médias, 19 leves) e `weaponTypes` nas 50 classes de `personagem-catalogo.json`; peça ou arma fora da classe do herói vale metade dos bônus positivos (arredonda para cima, depois da qualidade; penalidades da peça inteiras); vantagens `mestre-das-armas` e `mestre-dos-equipamentos` anulam a penalidade; combate, `max_<recurso>` e inventário usam o perfil do herói. Corrigido o validador do `PackageParser`, que ainda recusava efeitos de item de atributo e `max_<recurso>`.
- ASSUMINDO: pesos dos itens e tipos de arma por classe são proposta; várias classes = união; NPC sem penalidade; escudo sem peso até o N-14; `max_<recurso>` calculado com o perfil do momento ao equipar e desequipar.
- **Validação:** nada compilado nem executado; `PesoClassePenalidadeN13Test` (12 testes) escrito.

## 2026-10-24 — docs: decisões de N-12 a N-27 (só documentação, nada compilado)

- `docs/REFINAMENTOS_ATRIBUTOS_COMBATE.md`: nova seção 15 e anotações ✅ nos itens ❓ e nos módulos N-12, N-13, N-14, N-16, N-17, N-18, N-19, N-26 e N-27. Decisões: bônus base de item = ⌈nível ÷ 10⌉ (peito vira PV máximo, 5 × o bônus); Mestre das Armas (qualquer arma sem penalidade) e Mestre dos Equipamentos (sem penalidade de classe), obtidos na criação pela tabela de equilíbrio existente; peça de peso errado vale metade dos bônus positivos; duas mãos bloqueia o escudo e dá ataque ×1,5; sete elementos com ciclo de +50%, Luz e Trevas (+50% em todos, recebem +50%, dobro entre si), ataque puro sem dano contra o oposto, magia combinada soma +50% e perde o bônus (e 50% do dano) contra o elemento que vence o seu; chance de condição = fixa + 2% por Sorte (teto 90%, 100% com itens/buffs); encantamento permanente do ferreiro, um por peça (−50% condição, −100% elemento), preço 5 × item × qualidade; pergaminho de elemento dura 1 dia (1 descanso completo = 1 dia); degraus pelo nível do personagem e criação com classe + profissão; cura em percentual do PV máximo; categorias de ameaça ×0,5 a ×3 e teto de PV sem pacote.
- Pendência de N-02/N-03 fechada: os 10 pontos são os mesmos (10 de status + 2 de habilidade).
- ASSUMINDO: peito de Luz/Trevas ignora o outro do par; custo da magia combinada ainda por definir (N-16); ritmo do equilíbrio de vantagens depois de 3 = 5 segue `equilibrio_apos|dobrar` até confirmação.
- **Validação:** nada compilado nem executado; nenhuma mudança de código.

## 2026-10-24 — engine/rules/app: nível mínimo e qualidades (N-12, não compilado)

- Qualidades normal 100 / ótima 125 / rara 150 / épica 200 / lendária 250 (épica e lendária só a partir do nível 10; `boa` vira alias de ótima); coluna 8 `nivel` em `itens.txt` e `EquipItem.minLevel` (motor recusa abaixo do nível); 4 itens de nível 5. `NivelMinimoQualidadeN12Test` (4), `EquipamentoNivelMinimoTest` (1), `ItensQualidadeTest` ajustado.
- ASSUMINDO: bônus base por faixa de nível ainda em aberto; trava só ao equipar.
- **Validação:** nada compilado nem executado.

## 2026-10-24 — engine/rules/app: slots e efeitos de equipamento (N-11, não compilado)

- Slots `elmo`, `luvas`, `botas`, `calca`, `peito` (+ `mao`, `outra-mao`); efeitos de item aceitam atributos e `max_<recurso>`; `EquipItem`/`UnequipItem`/`EquipmentChanged` com `maxDelta` (padrão vazio, log antigo abre) ajustam o máximo do recurso sem matar. Itens do sistema próprio redistribuídos e +5 itens (luvas, botas, 2 calças, cajado). `EquipamentoMaxRecursoTest` (3), `SlotsEquipamentoN11Test` (3).
- ASSUMINDO: bônus numéricos são proposta (N-12 recalibra); `inteligencia` de arma não recalcula PM.
- **Validação:** nada compilado nem executado.

## 2026-10-24 — rules: traços e requisitos (N-10, não compilado)

- 93 requisitos `habilidade>=N` de `tracos.txt` migraram para o atributo do tema: Inteligência (magia, espíritos, conhecimento, informática; 53), Agilidade (movimento, furtividade, esquiva; 21), Destreza (precisão, furto, tiro; 18) e Sorte (`sorte-do-mar`); Habilidade segue em ofício/técnica. Arquétipos e `exemplos.txt` reajustados para continuarem alcançando seus traços e cardápios (máx. 10 pontos). `TracosRequisitosN10Test` (5); `EquilibrioEOpcoesTest` ajustado.
- ASSUMINDO: mapeamento por tema e limiares N mantidos são proposta; fichas salvas não são revalidadas.
- **Validação:** nada compilado nem executado.

## 2026-10-24 — engine/app: combate único (N-09, não compilado)

- Golpe do jogador, multiataque, habilidades e turno de NPC usam só o pipeline unificado (`CombatActions.strike`); redução de dano (`UnifiedAttackSpec.damageReduction`) e postura defensiva no pipeline; `GameEngine.attack` marcado `@Deprecated`. `CombateUnicoTest` (3).
- ASSUMINDO: bônus de `dano` soma ao ataque; perfil de dano 1d6 não é mais lido pelo ataque; remoção do caminho antigo no N-28.
- **Validação:** nada compilado nem executado.

## 2026-10-24 — engine/rules/ai/app: condições percentuais (N-08, não compilado)

- Dano por rodada em % do máximo do recurso (arredondado para cima, mínimo 1): `ConditionState.damagePercent`/`tickDamage`, `AddCondition`/`ConditionAdded`/`Inflict`, coluna `N%` em `condicoes.txt`; `sangramento` 10%, `envenenado` 5%, `queimando` 15%. Testes novos: `CondicoesPercentuaisTest` (5) e `CondicoesPercentuaisPacoteTest` (1).
- ASSUMINDO: percentuais confirmados por "Siga"; dano fixo antigo segue válido.
- **Validação:** nada compilado nem executado.

## 2026-10-24 — engine/rules/app: crítico e Sorte (N-07, não compilado)

- Crítico em d10 (base 10%), limite = 10 − min(Sorte, 6) − bônus `crit`, mínimo 1; teto de 70% pelos atributos, 100% com itens. `combate_atributo_sorte|sorte`; `unifiedAttackBetween(luckStat)`. `UnifiedCombatTest` ajustado (+2).
- ASSUMINDO: Sorte só afeta o crítico; d10 vale para todos os pacotes.
- **Validação:** nada compilado nem executado.

## 2026-10-24 — engine/rules/app: acerto, esquiva e iniciativa (N-06, não compilado)

- Teste de acerto automático (50% + 5% × (Destreza − Agilidade), 5–95%, d100) antes do crítico; erro = sem dano. `combate_atributo_acerto|destreza`, `combate_atributo_esquiva|agilidade`, iniciativa por `agilidade`. `ClashRecorded`/`ClashReport` com campos de acerto (padrão nulo; log antigo abre). `UnifiedCombatTest` +3.
- ASSUMINDO: escala e limites propostos por mim; caminho antigo de `Combat.kt` fica para o N-09.
- **Validação:** nada compilado nem executado.

## 2026-10-24 — engine/rules: dano e defesa (N-05, não compilado)

- `UnifiedCombat.damageOf`: dano = ataque − 0,65 × defesa, arredondado para cima, mínimo 0; defesa rolada nunca negativa (`ClashResult.defenseTotal`); `combate_atributo_defesa|resistencia` no sistema próprio. `UnifiedCombatTest` atualizado (+1).
- ASSUMINDO: caminho antigo de `Combat.kt` inalterado até o N-09; sem mudança de equipamento.
- **Validação:** nada compilado nem executado.

## 2026-10-24 — engine/rules/app: progressão sem teto (N-04, não compilado)

- `custo_nivel_fator|5`: curva de XP 5 × N além da tabela (`EngineConfig.levelCostFactor`, `levelFor`, `levelCost`); `maxQuestXp` por fórmula; `combate_xp_vitoria_percentual|8` e `EngineConfig.battleXp` (XP por inimigo, escala com nível e diferença); `CombatActions.awardCombatVictoryXp` usa o novo cálculo. `FORMATO_PACOTE.md` atualizado.
- Teste novo: `ProgressaoSemTetoTest` (5), escrito e não executado.
- ASSUMINDO: modulação ±20% por nível de diferença (0 abaixo de −5); percentual 8%; pacotes sem as chaves mantêm o comportamento antigo.
- **Validação:** nada compilado nem executado.

## 2026-10-24 — rules: recursos PV, PM e PA (N-03, não compilado)

- `recursos.txt` do sistema próprio: PV = 5 × Resistência (mín. 1), PM = 2 × Inteligência, PA = 1 + Habilidade. Nova coluna opcional `minimo` em `recursos.txt` (`ResourceDef.min`, parser, `resourcesFor`); `FORMATO_PACOTE.md` atualizado. Condições sem `recurso` herdam o recurso de `morte` do manifesto (`pv` × `hp` sem divergência).
- Teste novo: `RecursosN03Test` (5), escrito e não executado.
- ASSUMINDO: PM e PA fechados aqui (sem confirmação); fichas salvas não são recalculadas; defesa e iniciativa seguem em Habilidade até N-05/N-06; ❓ custo de PM da árvore com PM menor (N-19).
- **Validação:** nada compilado nem executado.

## 2026-10-24 — engine/rules/app: distribuição inicial de 10 pontos de status + 2 de habilidade (N-02, não compilado)

- `AllocateInitialBuild` passa a exigir exatamente 10 pontos de status entre os atributos e 2 pontos de habilidade (antes: 12 livres entre os dois). Novos `EngineConfig.initialStatPoints`/`initialAbilityPoints` (padrão 10 e 2, lidos de `pontos_iniciais_status`/`pontos_iniciais_habilidade` em `criacao.txt`); atributo ausente em ficha antiga usa o padrão do pacote. A tela da árvore de habilidades pede só os pontos de status e concede os 2 de habilidade; textos atualizados.
- Testes: +2 em `AtributosSemTetoTest` e verificação da config em `SeteAtributosTest`, escritos e não executados.
- ASSUMINDO: o atributo Sorte ainda não influencia o crítico (N-07). ❓ Conferir se os 10 pontos da criação da ficha e os 10 da distribuição inicial não se somam.
- **Validação:** nada compilado nem executado.

## 2026-10-24 — rules/engine: sete atributos sem teto (N-02, não compilado)

- `atributos.txt` do sistema próprio passa a ter Poder, Habilidade, Resistência, **Inteligência, Agilidade, Destreza e Sorte**, todos com mínimo 0, padrão 0 e `max` = `-` (sem teto). `PackageParser` aceita `-` (vira `StatDef.NO_CAP`, `StatDef.uncapped`) e continua aceitando teto numérico; trecho de regra e tela de evolução dizem "sem teto". `AllocateStatPoints` usa o padrão do pacote para atributo que a ficha antiga não tem (fichas antigas abrem com os novos em 0).
- Testes: `SeteAtributosTest` (6) e `AtributosSemTetoTest` (3), escritos e não executados.
- ASSUMINDO: o id `sorte` do atributo coincide com o do teste `sorte` e do escopo do traço Sortudo (sem conflito no parser; o N-07 decide a ligação). Fórmulas de recursos, atributos de combate e requisitos de traços **não mudaram** (N-03, N-05/N-06 e N-10). A distribuição inicial do motor segue em "12 pontos" (❓ no documento de refinamentos).
- **Validação:** nada compilado nem executado (último CI verde: #40097446606, sem este módulo).

## 2026-10-24 — CI: Android CI #40097446606 verde (ktlint, JVM, E2E, migrações Room e APK de debug)

- Commit `40c38b1`: `Check Kotlin style` passou; `./gradlew test` passou com 650 testes JVM (`ai` 203, `engine` 255, `rules` 192); `:app:connectedDebugAndroidTest` rodou 9 testes no emulador API 35 (Pixel 2); `:data:connectedDebugAndroidTest` rodou 6 testes de migração Room; `:app:assembleDebug` e o upload de `rpgsolo-debug-apk` passaram (APK de debug, 11.365.245 bytes, SHA-256 `dd870c22…8fad`).
- E2E corrigido: textos de prontidão alinhados a "Preparar sua mesa", espera da mensagem assíncrona de ficha criada, navegação pelo menu "Mais" no layout estreito, matchers sem ambiguidade, Android Test Orchestrator com `clearPackageData` e tela de jogo com campo de ação e **Enviar** acessíveis em telas pequenas.
- Docs: novo `docs/relatorios/ci-android-2026-10-24.md`; `docs/VALIDACAO_CI.md` e `README.md` atualizados com o estado verde e as pendências (tornar os testes de `data` bloqueantes no workflow, commitar o schema Room v10, validação visual em aparelho).
- **Validação:** run #40097446606 no GitHub Actions (link em `docs/VALIDACAO_CI.md`).

## 2026-10-23 — docs: decisões da fundação dos atributos e do combate (N-01, só documentação)

- Novo `docs/REFINAMENTOS_ATRIBUTOS_COMBATE.md` com o plano em 28 módulos (N-01 a N-28, fases 15 a 20) e a regra de fechamento por módulo. Decisões do N-01: Habilidade passa a PA e bônus em testes de ofício/perícia, iniciativa vai para a Agilidade; 10 pontos de status + 2 de habilidade/profissão na criação (+1 e +1 por nível); curva de XP sem teto (subir para o nível N custa 5 × N); XP de missão e de vitória em batalha balanceado por nível (hoje a vitória paga 5 fixo e o teto de missão para na última faixa da tabela); ligação `pv` × `hp` no N-03; testes novos autorizados nesta rodada.
- ASSUMINDO: percentuais de XP de batalha (≈ 8% do custo do nível) e faixas de missão são proposta, a fechar no N-04. Nenhum código, dado ou formato de pacote alterado.
- **Validação:** nada compilado nem executado.

## 2026-10-22 — rules/app: custo de mana nas habilidades da árvore (M-10, não compilado)

- 677 habilidades ativas custam PM (= classificação 1–7); ataques especiais passam a gastar o recurso (`CombatActions.attack` com `spendResource/spendCost`, `SkillTreeActions`, `AppModel`); carregador do catálogo aceita custo nesses ataques. +2 testes em `SkillTreeCatalogTest`.
- **Validação:** nada compilado nem executado.

## 2026-10-22 — rules/app: catálogo de itens, qualidade e renascimento no pacote (M-09.1–3, M-04.8, não compilado)

- +47 itens no sistema próprio (poções, antídoto, anti-sono, pergaminhos, pedras elementais, materiais, itens de renascimento) e 3 condições (`sono`, `paralisado`, `medo`). Ações `remover-condicao`/`aplicar-condicao`; qualidade normal/boa/rara/lendária no id (`base#qualidade`) com percentual por pacote; `itens_renascimento`/`renascimento_percentual` lidos pelo pacote. `ItensQualidadeTest` (6 testes).
- Sem crafting, sem loot e sem chamada de `UseRebirthItem` ainda. **Validação:** nada compilado nem executado.

## 2026-10-22 — engine: item de renascimento e fim de campanha (M-04.7, não compilado)

- `UseRebirthItem`, `rebirthItems`/`rebirthPercent` no `EngineConfig`, `AssumeNpc` recusado com item de renascimento, `EndCampaign`/`CampaignEnded`/`GameState.endedReason` (campanha encerrada recusa comandos), linha do tempo e `RebirthAndEndTest` (4 testes).
- Sem leitura no pacote (`rules`) nem chamada em `ai`/`app`. **Validação:** nada compilado nem executado.

## 2026-10-22 — engine: assumir NPC e ficha do NPC com campos ocultos (M-04.6, não compilado)

- `AssumeNpc`/`NpcAssumed` (troca de PLAYER após a morte do herói, corpo mantém o inventário), `GainXp` só para PLAYER, `GameState.npcSheet` → `NpcSheetView` (campos `null` até assumir), entrada na linha do tempo e `AssumeNpcTest` (8 testes). Corrigida a declaração duplicada de `Entity.shield` em `Model.kt`.
- ASSUMINDO: o herói morto vira `NPC` para sobrar um único `PLAYER`. Sem chamada em `ai`/`app`; faltam item de renascimento, teste de recuperação de itens, campanha encerrada, nível dos aliados e prompt do mestre.
- **Validação:** nada compilado nem executado (o ambiente não alcança os repositórios Maven).

## 2026-10-22 — Q-03.3: jogada completa com IA falsa (teste escrito, não executado)

- Novos `FakeAiPlayTest` e `AiTestSupport` (`ScriptedTransport`, `openTab`, `openAiReply`) em `androidTest`; `FakeAiConfigTest` passou a usar `openTab` (a aba Config fica em "Mais" no layout estreito). Sem código de produção alterado. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — Q-03.2: provedor de IA falso no app (teste escrito, não executado)

- Novo `AiTestHooks` (`app`, só injeção; nulo em produção) usado por `AppModel.applySettings/testConnection`; novo `FakeAiConfigTest` (androidTest). A jogada completa com campanha e rolagem segue pendente em Q-03. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — I-07.2: cenas de referência do mestre ampliadas (testes escritos, não executados)

- `ReferenceScenesTest`: +3 testes (prompt do mestre com regras e pedidos do esquema; `request_quest` válido; recusas de `request_quest`). Exceção autorizada à regra de não criar testes; não executados. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — I-09.2: retrato por foto do aparelho (não validado)

- `AppModel.setPortrait/clearPortrait/portraitFile` (foto reduzida a 512 px, JPEG em `filesDir/portraits/`, só a referência em `Ficha.portraitRef`), seção "Retrato" em `CharactersScreen` e 8 strings `char_portrait_*`. Sem geração por IA, por decisão do proprietário. ASSUMINDO: foto fora do JSON exportado. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-07: layout adaptativo para tablet e paisagem (não validado)

- `RpgSoloApp.kt`: `BoxWithConstraints`; largura ≥ 600 dp usa `NavigationRail` com as 6 abas e conteúdo limitado a 840 dp; abaixo disso, barra inferior de 4 destinos. Sem dependência nova. ASSUMINDO: sem layout de dois painéis nas telas internas. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-06.2: barra de navegação com 4 destinos e "Mais" (não validado)

- `RpgSoloApp.kt`: `Tab.inBar`; barra com Jogar, Heróis, Campanhas e "Mais" (menu com Regras, Sistemas e Config); `strings.xml` ganhou `tab_more`; `NavigationAccessibilityTest` ajustado. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — Fechamento da Fase 12 (suíte não executada)

- Todos os submódulos MU-01 a MU-08 estão concluídos em código. `./gradlew --offline :engine:test :rules:test :ai:test` falhou ao baixar o Gradle (sem rede); nada compilou nem rodou. Conferência estática dos imports e das referências de MU-05.5 feita, sem achados. **Pendente fora do ambiente:** `./gradlew test :app:assembleDebug` e ajuste dos testes antigos que dependiam do empate 0/1 ponto (M-06.5). Fase 12 permanece 🟡. Progresso geral: sem recálculo (≈79% mantido).

## 2026-10-22 — MU-05.5: pedido de missão pela IA (`request_quest`) (não validado)

- `Proposals.kt`: `request_quest {title, objectives, xpReward, masterySkill, spell}` (`QuestRequest`), exclusivo; `TurnRunner.attemptQuest` e `QuestContext` (`PowerMenu.kt`); `GameLoop.questExecutor` liga a `AppModel.addQuest`, que valida título, objetivos, XP e ids no pacote; recusa volta à IA. Fecha a lacuna 3 da Fase 12. ASSUMINDO: missão registrada sem aprovação do jogador; não entra no log (desfazer não a remove). Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-02.8: escudo no painel do jogador (não validado)

- `PanelState.shield`, `Pill` em `StatusPanel` e string `status_shield`. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-02.7: poder de escudo no pacote (não validado)

- `poderes.txt` aceita efeito `escudo`; `PowerEffect.Shield`; `activatePower` usa `GrantShield`; `FORMATO_PACOTE.md` atualizado. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-02.6: escudo no motor (não validado)

- `engine`: `Entity.shield`, `GrantShield`, `ShieldChanged`, `Damage.bypassShield`; `unifiedAttack` ignora o escudo quando ignora a defesa. Compatível com logs antigos. Sem fonte nem interface. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-07.6: pedido de magia pela IA (não validado)

- `request_power` aceita `magia:<id>`; `TurnRunner.attemptPower` usa `PowerMenu.buildSpell`; `PowerMenu.describe` lista magias aprendidas; `GameLoop` as fornece. Fecha a lacuna 7 da Fase 12. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-07.5: conjuração de magia na aba Jogar (não validado)

- `AppModel.powersView/activatePower`: magias aprendidas com efeito aparecem no painel de poderes e usam `PowerMenu.buildSpell`. Sem mudança de interface; `request_spell` pendente. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-07.4: efeito de conjuração de magia (não validado)

- `criacao.txt`: `magia_<id>_poder` (validada); `RulePackage.spellPowerId`; `PowerMenu.buildSpell` reutiliza o poder ligado. Sem tela nem pedido da IA ainda. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-02.5: recarga (CD) do ignorar defesa (não validado)

- `engine`: `GameState.ignoreCooldowns`, evento `IgnoreDefenseCooldownStarted`, bloqueio em `unifiedAttack` e decremento em `EffectsRoundEnded`; compatível com logs antigos. Escudo segue pendente. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-05.4: recompensas de perícia e magia da missão (não validado)

- `AppModel.addQuest` aceita `masterySkillId`/`spellRewardId` (validados no pacote); concluir a missão chama `awardQuestMastery`/`awardQuestSpell`; `CampaignsScreen` ganhou 2 campos opcionais; 4 strings novas. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-06.8: `excecoes.txt` no pacote de regras (não validado)

- `rules`: `ExceptionDef`, parser, herança e `RulePackage.exceptionRegistry()`; `app`: `AppModel` e `CombatActions.unifiedAttack` passam o registro ao motor e aos menus. `FORMATO_PACOTE.md` atualizado. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-06.7: `habilidades.txt` no pacote de regras (não validado)

- `PackageModel.kt`/`PackageParser.kt`/`PackageRegistry.kt`/`RulePackage.kt`: `AbilityDef`, parser com validação, herança por id e `abilitySpec(id)`; `FORMATO_PACOTE.md` atualizado. Lacuna 2 da Fase 12 fechada só para habilidades. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-03.4: pedido de ataque da IA (`request_attack`) (não validado)

- `Proposals.kt`: `request_attack {target}` (`AttackRequest`), exclusivo; `TurnRunner.attemptAttack` valida combate, turno do jogador e alvo NPC vivo e delega a `AttackContext` (`GameLoop.attackExecutor` → `CombatActions.unifiedAttack` em `AppModel`); recusa desfaz e volta à IA. Fecha a lacuna 1 da Fase 12. ASSUMINDO: só o herói usa o pedido. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-06.6: duração de habilidade até o fim da cena (não validado)

- `Abilities.kt`/`Events.kt`: `AbilitySpec.untilSceneEnd` e `ActiveEffect.untilSceneEnd` (padrão false); sem rolar rodadas, recusa combinar com `untilCombatEnd`; `PlayerMovedToPlace` remove os efeitos marcados. ASSUMINDO: cena = lugar atual. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-06.5: duração de habilidade até o fim do combate (não validado)

- `Abilities.kt`/`Events.kt`: `AbilitySpec.untilCombatEnd` e `ActiveEffect.untilCombatEnd` (padrão false, compatível com dados antigos); exige combate ativo, sem rolar rodadas; `CombatEnded` remove os efeitos marcados. Duração por cena segue pendente. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-03.3b: imunidade de exceções mecânicas na aplicação de condições (não validado)

- `CheckMenu` e `PowerMenu` ganharam o parâmetro opcional `exceptions: ExceptionRegistry?` (padrão nulo); `isImmune` e a validação de poderes de condição o consultam. Sem fonte de exceções ainda, o comportamento do app não muda. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — MU-05.1b: XP da missão na tela de campanhas (não validado)

- `AppModel.addQuest` aceita `xpReward` (0–100000) e `CampaignsScreen` ganhou o campo "XP ao concluir"; 2 strings novas. O teto por nível continua no motor. Proposta do mestre com o valor segue pendente. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — DC-01.5: tabelas em DOCX (não validado)

- `SourceDocx.kt`: `extract` percorre tabelas e parágrafos na ordem do documento; cada linha de tabela vira `célula | célula`. Texto fora de tabelas e títulos inalterados. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — DC-05.5: consentimento Q-09 na tela de importação (não validado)

- `SourcesSection.kt`: sem consentimento na campanha ativa, "Importar" abre o diálogo de privacidade (autorizar e importar, importar sem autorizar, cancelar); 3 strings novas. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — I-09.1: história do personagem por IA na biblioteca de fichas (não validado)

- `AppModel.generateLore/approveLore`, seção "História" em `CharactersScreen` e 13 strings `char_lore_*`. A história só é gravada (`approvedLore`) após aprovação; o rascunho é editável e não altera a ficha. Retrato por IA segue pendente (sem provedor de imagem). Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — C-02: sugestões de substituição na importação de fichas (não validado)

- `CharacterCreationCatalog.suggestReplacements` (similaridade por id/nome) e `AppModel.importFicha` listando as sugestões junto ao aviso de referências inválidas. Só sugere; nada é alterado automaticamente. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — C-04: aviso das fórmulas de recursos mantido (não validado)

- Sem alteração de código ou dados. Decisão registrada no plano: o aviso de rascunho de PA/PM/PV permanece até o proprietário aprovar as fórmulas; passos para fechar documentados. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-03.2: chips de causa no cartão de rolagem (não validado)

- `PlayController.kt`: `RollView.chips` e `rollChips(spec)` (vantagem, desvantagem, dados explosivos, bônus/penalidade do `CheckSpec`). `DiceUi.kt`: chips (`Pill`) exibidos só após revelar a rolagem. Origem do bônus (traço/condição) não rastreada; fica pendente. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — M-01.9: bônus de três desvantagens do sistema próprio (não validado)

- `tracos.txt`: `rato-de-tela` e `cabeca-em-livros` (atletismo -1) e `mimado` (sobrevivencia -2) passaram a declarar bônus. Só a parte numérica incondicional foi declarada; o restante das descrições segue narrativo. Varredura dos demais traços: sem outro candidato incondicional com escopo suportado. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — M-06: conferência e correção de texto em `MECANICA_DADOS.md` (não validado)

- `docs/MECANICA_DADOS.md`: removida a frase que dizia que a tabela empírica ainda seria recalculada (ela já consta em "Tabela empírica (M-06.5)"). `tools/simulate_checks.py` roda localmente e reproduz as probabilidades exatas da tabela. Sem alteração de código. M-06 segue concluído no código; falta testes e CI. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado (apenas o simulador Python).

## 2026-10-22 — Q-01: ícone adaptativo e assinatura opcional do release (não validado)

- `app/build.gradle.kts`: `signingConfig` de `release` criado apenas com `RELEASE_KEYSTORE_PATH`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` e `RELEASE_KEY_PASSWORD` presentes. Ícone adaptativo vetorial (`mipmap-anydpi-v26`, `drawable/ic_launcher_foreground.xml`, `values/ic_launcher_colors.xml`) ligado em `AndroidManifest.xml` (`icon`/`roundIcon`). R8 e `versionName` por tag já existiam. Pendente: `assembleRelease` com keystore real e teste do app minificado. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-08: relatório de diagnóstico local (não validado)

- Novo `Diagnostics.kt`: handler de falhas não tratadas (instalado em `MainActivity`) grava a última falha com classe e frames, sem mensagem; `buildReport` monta o relatório (versão do app, Android, aparelho, falha) e `chooser` o compartilha via `FileProvider`. `file_paths.xml` ganhou `cache-path` `diagnostics/`. `ConfigScreen.kt`: cartão "Diagnóstico" com exportar e limpar; 14 strings `diag_*`. Sem prompt, texto de jogada, dado de campanha ou chave. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: fechamento da camada de interface (não validado)

- U-02 marcado como concluído para as telas Compose. Sem alteração de código nesta entrega. `CharacterCreationCatalog`, `*Actions` e `AppModel` permanecem em português (camada sem `Context`, mensagens misturadas com `reason` do `engine` e prompts da IA); migração só se a decisão 5 (idioma) optar por tradução, com provedor de strings ou códigos de erro. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: CharactersScreen concluída (não validado)

- `CharactersScreen.kt` e `strings.xml`: importação por JSON, biblioteca, fichas arquivadas, `TraitRow`, `CatalogPicker` e `CatalogMultiPicker` movidos para recursos (`char_*`; 45 strings). `traitTag` agora recebe `Context`; mensagens de callbacks usam `context.getString`. Nenhum texto fixo de UI resta na tela. Restam em U-02 `CharacterCreationCatalog` e `*Actions`/`AppModel` (inclui a checagem por texto da mensagem de importação). Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: CharactersScreen, strings de edição, atributos, traços e revisão (não validado)

- `CharactersScreen.kt` e `strings.xml`: edição de escolhas, nome/conceito, atributos, perícias, pontos, balanço vantagens x desvantagens, cardápio do arquétipo, filtros de traços, revisão final e botão de criar movidos para recursos (`char_*`; 52 strings). Descrições de TalkBack dos botões `+`/`−` e mensagens definidas em lambdas não composables usam `LocalContext`/`getString`. Restam em `CharactersScreen` importação por JSON, biblioteca, `TraitRow`, `CatalogPicker` e `CursePicker`; depois `CharacterCreationCatalog` e `*Actions`/`AppModel`. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: CharactersScreen, strings da origem e do catálogo (não validado)

- `CharactersScreen.kt` e `strings.xml`: seleção de sistema, ponto de partida, raça/sub-raça/híbrido/classes/afinidade/profissão/Malditos e resumo das escolhas movidos para recursos (`char_*`; 37 strings; a mensagem de falha de `io` é lida antes da corrotina). Restam em `CharactersScreen` edição de escolhas, nome/atributos/perícias/traços, revisão final, importação, biblioteca, `TraitRow`, `CatalogPicker` e `CursePicker`; depois `CharacterCreationCatalog` e `*Actions`/`AppModel`. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: PlayScreen concluída (combate, status e chat) (não validado)

- `PlayScreen.kt` e `strings.xml`: `CombatControls`, `StatusPanel`, `ChatItem`, `Thinking`, `BottomBar` e a prévia de narração movidos para recursos (`combat_*`, `status_*`, `chat_*`; 29 strings com argumentos posicionais). Nenhum texto fixo de UI resta na tela; mensagens vindas de `AppModel` ficam para a etapa `*Actions`/`AppModel`. Restam em U-02 `CharactersScreen`, `CharacterCreationCatalog` e `*Actions`/`AppModel`. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings das ações rápidas e dos testes avançados (não validado)

- `PlayScreen.kt` e `strings.xml`: `QuickActions` e `AdvancedCheckControls` (disputa e teste de grupo) movidos para recursos (`quick_*`, `advcheck_*`; contagem de sucessos com `%1$d`). Restam em `PlayScreen` combate, painel de status e chat; depois `CharactersScreen`, `CharacterCreationCatalog` e `*Actions`/`AppModel`. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings de poderes, traços, condições, sobrevivência, mapa e adaptações (não validado)

- `PlayScreen.kt` e `strings.xml`: `PowersPanel`, `TraitUsesPanel`, `ConditionRemovalPanel`, `SurvivalPanel`, `PlacesPanel` e `AdditionalRulesPanel` movidos para recursos (`powers_*`, `traituses_*`, `conditions_*`, `survival_*`, `places_*`, `rules_*`). Restam em `PlayScreen` ações rápidas, testes avançados, combate, status e chat; depois `CharactersScreen`. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings dos painéis de sorte, inventário e loja (não validado)

- `PlayScreen.kt` e `strings.xml`: `LuckPanel`, `InventoryPanel` e `ShopPanel` movidos para recursos (`luck_*`, `inventory_*`, `shop_*`; valores numéricos com `%s`). Restam em `PlayScreen` poderes, traços, condições, sobrevivência, mapa, adaptações, ações rápidas, testes avançados, combate e chat. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings da tela Jogar, preparação (não validado)

- `PlayScreen.kt` e `strings.xml`: tela de preparação em três etapas e tela de falha do mestre movidas para recursos (`play_*`). Restam em `PlayScreen` os painéis (sorte, inventário, loja, poderes, traços, condições, sobrevivência, mapa, adaptações, ações rápidas, testes avançados, combate) e o conteúdo do chat; depois `CharactersScreen`. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: CampaignsScreen concluída (não validado)

- `CampaignsScreen.kt` e `strings.xml`: status e mensagens de erro dos seletores de backup e PDF movidos para recursos (`backup_*`, `pdf_*`, `error_*`). Nenhum texto fixo resta na tela. U-02 pendente: `PlayScreen`, `CharactersScreen`; `CharacterCreationCatalog` e `*Actions`/`AppModel` por último (sem Context). Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings de capítulos, missões, linha do tempo e diário (não validado)

- `CampaignsScreen.kt` e `strings.xml`: seções de capítulos, relações, evolução, pontos de evolução/status, slots de magia, missões, linha do tempo e diário movidas para recursos (`chapter*`, `quest*`, `timeline_*`, `advancement_*`, `statpoints_*` etc.); descrições de TalkBack dos botões `+1` também. Resta em `CampaignsScreen` apenas o texto dos seletores de arquivo (status de backup/PDF). Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings de renomear/apagar, PDF e backup (não validado)

- `CampaignsScreen.kt` e `strings.xml`: rótulos, diálogo de exclusão, seção de PDF e de backup local movidos para recursos (`campaign_*`, `pdf_*`, `backup_*`); `campaign_cancel` já existia e foi reaproveitada. Restam em `CampaignsScreen` os textos dentro dos seletores de arquivo (status de exportação/restauração), capítulos, relações, evolução, missões, linha do tempo e diário. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings de campanhas salvas e modo de fidelidade (não validado)

- `CampaignsScreen.kt` e `strings.xml`: aviso de gravação pendente, lista de campanhas (estado, datas, Continuar/Pausar/Concluir/Reativar) e modo de fidelidade das fontes movidos para recursos (`campaign_*`). Restam em `CampaignsScreen` backup, PDF, capítulos, relações, evolução, missões, linha do tempo e diário; `PlayScreen`, `CharactersScreen`. `CharacterCreationCatalog` e `*Actions` ficam por último (camada sem Context). Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings da árvore de habilidades (não validado)

- `SkillTreePanel.kt` e `strings.xml`: textos do painel, mensagens de resultado e rótulos de elemento/categoria movidos para recursos (`skilltree_*`); `elementLabelUi` e `categoryLabel` passaram a `@Composable`. Restam `CharactersScreen`, `CampaignsScreen`, `PlayScreen`, `CharacterCreationCatalog` e mensagens em `*Actions`/`AppModel`. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings do painel de maldições (não validado)

- `CursePanel.kt` e `strings.xml`: textos do painel de maldições lançadas movidos para recursos (`curse_*`); mensagens de resultado usam `context.getString`. Restam `CharactersScreen`, `CampaignsScreen`, `PlayScreen`, `SkillTreePanel`, `CharacterCreationCatalog` e mensagens em `*Actions`/`AppModel`. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings de documentos-fonte e fatos (não validado)

- `SourcesSection.kt` e `strings.xml`: textos da importação, biblioteca, progresso, estados de fato e formulário de fatos saíram do código para recursos (`sources_*`, `fact*`). Restam telas com texto fixo (`CharactersScreen`, `CampaignsScreen`, `PlayScreen` etc.). Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-01: contraste e áreas de toque (não validado)

- `Theme.kt`: `outline` do tema escuro de `0xFF6B5E51` para `0xFF8A7B6C` (contraste de borda 2,84:1 → 4,35:1 sobre a superfície). Demais pares de texto dos dois temas já passavam (≥ 5,4:1, cálculo local). Áreas de toque: sem `clickable` customizado; nenhuma mudança. Pendente: revisão com TalkBack em aparelho. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-01: descrições de TalkBack no interruptor e no controle de fonte (não validado)

- `CampaignsScreen.kt`, `ConfigScreen.kt`, `strings.xml`: `Switch` de consentimento de fontes e `Slider` de tamanho da fonte com `contentDescription`. Pendente em U-01: áreas de toque, contraste e revisão completa com TalkBack. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — I-02: memória longa concluída (documentação sincronizada)

- I-02.3 (memórias da cena no contexto do mestre) e I-02.4 (`MemoryRollup`, `MemoryRolledUp`) já estavam em código; plano atualizado, pausa removida. Sem mudança de código. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** conferência estática; nenhum teste, build ou CI executado. Falta teste do resumo rolante.

## 2026-10-22 — U-05: transição automática para Jogar (não validado)

- `RpgSoloApp.kt`: ao concluir as três etapas do primeiro uso, o app abre a aba Jogar. Presets de provedor continuam pendentes (I-03). Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-06: ícones vetoriais na barra de navegação (não validado)

- `RpgSoloApp.kt`: `Tab.icon` passa de emoji a `ImageVector` (ícones do `material-icons-core`); descrição de TalkBack preservada; import de `sp` removido. Redução para 4 destinos fica pendente de decisão. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado; disponibilidade de `material-icons-core` via `material3` a confirmar no build.

## 2026-10-22 — M-05 e I-05 conferidos

- M-05: `envenenado`, `queimando`, `sangramento` e a remoção por teste (coluna 8 de `condicoes.txt`, `removeConditionByCheck`, painel na aba Jogar) já estavam em código e documentados; sem alteração.
- I-05: o contexto da IA já recebe só o desfecho em palavras (`outcomeWord`), sem números de dado; marcado como concluído. Sem mudança de código. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** conferência estática; nenhum teste, build ou CI executado.

## 2026-10-22 — I-08: fila única por endpoint conferida

- `ProviderFactory.buildRoles` já compartilha um `RateLimiter` entre os três papéis; item marcado como concluído. Sem mudança de código. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** conferência estática; nenhum teste, build ou CI executado.

## 2026-10-22 — U-09: aba Sistemas separa disponíveis de "em breve" (não validado)

- `SystemsScreen.kt` e `strings.xml`: seção "Em breve" para edições do catálogo sem pacote; oculta quando vazia (caso atual). Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-03: pular animação, reduzir movimento e histórico de rolagens (não validado)

- `DiceUi.kt`: botão "Pular animação"; com a escala de animação do sistema em 0 a rolagem é revelada sem animar; novo `RollHistory`. `PlayScreen.kt` exibe o histórico (só rolagens reveladas, últimas 10).
- Pendente: chips de causa da mudança do teste (exigem dados novos em `RollView`). Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-04: estado de rolagem revelada conferido

- Conferido em `PlayController`, `PlayScreen` e `DiceUi`: o estado "revelada" fica no controlador; só a animação em curso é local. Sem mudança de código. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** conferência estática; nenhum teste, build ou CI executado.

## 2026-10-22 — Q-06: CI com setup-java v5 e runner fixo (conferido)

- O workflow já usava `actions/setup-java@v5` e `ubuntu-24.04`; item marcado como concluído no plano. Sem mudança de código. Progresso geral: sem recálculo (≈79% mantido).
- **Validação:** conferência estática; nenhum teste, build ou CI executado.

## 2026-10-22 — Fase 14: interface de fontes, progresso e fatos (não validada)

- `app/SourcesSection.kt` (aba Campanhas): importação por seletor de arquivos (TXT, MD, DOCX, PDF; limite 5 MiB) com indexação imediata, biblioteca com progresso e erros, vincular/desvincular/remover e fatos canônicos manuais (marcar sabido/remover).
- `app/AppModel.kt`: `importAndIndexSource`, `setSourceLinked`, `removeSource`, `refreshSourceContext`, `addManualFact`, `setFactKnown`, `removeFact`; `resumeSourcePipelines` reutiliza `indexSource`. O contexto documental é reaplicado ao vincular, indexar, alterar fatos, trocar de campanha e conceder o consentimento Q-09.
- Fase 14 concluída em código. **Suíte completa:** `./gradlew` não executa (ambiente offline, sem download do Gradle); nenhum teste, build ou lint rodou. Conferência estática apenas. Progresso geral: sem recálculo (≈79% anterior mantido).

## 2026-10-22 — DC-03: retomada automática da pipeline de indexação (não validado)

- `app/AppModel.kt`: `resumeSourcePipelines()` roda após `startup()` em IO; fontes `READY` sem estado ou em IMPORTED/CHUNKED são relidas do armazenamento privado (hash e tamanho conferidos) e indexadas em lotes, com progresso gravado no Room. INDEXED e FAILED não são repetidos; bytes ausentes ou fonte inválida resultam em FAILED. Falhas da retomada não bloqueiam a abertura do app.
- Sem tela de progresso; a importação não dispara a pipeline fora da retomada. Progresso geral: sem recálculo (≈79% anterior mantido).
- **Validação:** nenhum teste, build, lint ou CI executado (ambiente offline).

## 2026-10-22 — Q-09: consentimento de privacidade das fontes (não validado)

- `app/AppModel.kt`: `sourcePrivacyConsent`/`setSourcePrivacyConsent` (consentimento por campanha em SharedPreferences); `configureCampaignSourceContext` aceita `privacyConfirmed` ou o consentimento salvo; revogar limpa o contexto documental e apagar a campanha remove o consentimento.
- `CampaignsScreen.kt` e `strings.xml`: chave com diálogo de confirmação explicando o que é enviado ao provedor.
- Consentimento local, fora do log e do backup. Progresso geral: sem recálculo (estimativa ≈79% anterior mantida).
- **Validação:** nenhum teste, build, lint ou CI executado (ambiente offline).

## 2026-10-22 — preparação de testes Q-03, Q-04 e Q-07 (escritos, não executados)

- **Q-04:** `data/src/androidTest/.../RpgDatabaseMigrationTest.kt` (migração 2→3 validada, banco v2 reaberto na versão atual pelo builder do app, cópia antes de migrar, cadeia contínua) e configuração do módulo `data` para testes instrumentados (`room-testing`, esquemas como assets). Só os esquemas 2 e 3 estão versionados; o teste contra o esquema da versão atual é ignorado até `10.json` ser commitado.
- **CI:** novo artefato `rpgsolo-room-schemas` com os esquemas gerados pelo build; os testes instrumentados de `data` rodam no mesmo emulador do E2E, de forma informativa (resultado em `data-androidtest-result.txt`).
- **Q-03:** `RollCardRevealTest` e `NavigationAccessibilityTest` em `app/src/androidTest`.
- **Q-07:** auditoria mostrou que a bateria já existia (`ContinuityBatteryTest`); adicionado `CampaignStarterTest.ambientacaoNaoAlteraAFichaDoJogador`.
- **Validação:** nenhum teste novo foi compilado ou executado (sem Gradle/SDK nesta etapa); ktlint dos arquivos novos não foi conferido.

## 2026-10-22 — Android CI após correções de ktlint e compilação (E2E e APK em andamento)

- Android CI #296, branch `main`, commit `9c84a6c` ("Resolve navigation accessibility label before semantics"), disparado por push. Às 20:40 do registro (cerca de 39 min após o disparo) o run seguia "Em processamento", com o job `test-and-build` em execução. O link do run não foi informado.
- **Passaram:** `Check Kotlin style` (32s), `Run JVM and Android tests` (1min52s) e `Upload JVM test reports` (3s). Antes, a execução #39829094817 (commit `cee31e7`) tinha falhado no ktlint e ignorado as etapas seguintes.
- **Em execução no momento do registro:** `Run Android E2E on emulator` (cerca de 7 minutos). **Pendentes:** `Upload E2E diagnostics`, `Build debug APK` e `Upload debug APK`. O resultado final ainda não é conhecido; o APK não deve ser tratado como pronto até essas etapas concluírem.
- Código: reformatação ktlint (ordem de imports, vírgulas finais, quebras de linha) em `ai`, `engine`, `data`, `app` e testes, e correção de compilação em `app/ui/RpgSoloApp.kt` (o rótulo de navegação passa a ser calculado fora do bloco `semantics`). A comparação dos dois zips não mostrou outras alterações de comportamento.
- Fonte do resultado: acompanhamento do job pelo app do GitHub (captura de tela); o log completo não foi anexado ao repositório.

## 2026-10-22 — GitHub Actions #39829094817 (falhou no ktlint)

- Disparo manual em `feature/dc-05-1-source-context-app`, commit `cee31e7`. `Check Kotlin style` falhou com 1.331 violações reportadas em 26 arquivos de `ai/src/main/kotlin`.
- As etapas de testes JVM/Android, E2E e build/upload do APK foram ignoradas pela falha anterior. Não há resultado de testes nesta execução.
- Run: https://github.com/Kyra2214/RPG-solo/actions/runs/39829094817. Log completo sem ANSI e com caminho do runner normalizado: `docs/ci/android-ci-39829094817-ktlint-failure.log`.
- **Ação:** nenhuma correção de código ou repetição automática foi feita.

## 2026-10-22 — atualização documental do estado do projeto

- `README.md`, `PLANO_RPG_SOLO.md` e `docs/VALIDACAO_CI.md` sincronizados com as entregas até DC-01.4, Room v10, lacunas de interface/backup e estado não validado da branch.
- Corrigido também o status M-02 do catálogo para refletir as declarações de efeitos já registradas no plano e no histórico.
- **Validação:** alteração apenas documental; nenhum teste, build ou CI executado.

## 2026-10-22 — DC-01.4: persistência dos documentos originais (não validado)

- `data/SourceDocumentStore.kt`: gravação atômica em armazenamento privado e leitura com conferência de tamanho e SHA-256.
- `app/AppModel.kt`: importação liga o documento original à entrada da biblioteca, evita duplicação por hash e expõe leitura verificada.
- Os bytes não entram no Room nem no log/backup da campanha; arquivos com importação inválida mantêm somente o estado `FAILED` e o motivo.
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — DC-04: persistência de fatos canônicos (não validado)

- `data`: tabela `fatos_canonicos` e migração Room explícita 9→10; os fatos são removidos junto com a campanha e copiados ao duplicá-la.
- `RoomEventStore`: valida os fatos e grava o conjunto da campanha atomicamente.
- `app/AppModel.kt`: APIs de leitura/gravação; fatos salvos entram no contexto narrativo apenas após `privacyConfirmed = true`.
- **Validação:** nenhum teste, build, lint ou CI executado; schema Room v10 não gerado nesta etapa.

## 2026-10-22 — DC-03: persistência do progresso de indexação (não validado)

- `engine/SourceIndex.kt`: adicionadas funções de serialização para `PipelineState`.
- `data`: tabela `fonte_pipeline` e migração explícita 8→9; estados por fonte são lidos e gravados no Room.
- `app/AppModel.kt`: APIs para persistir/restaurar estados e reconstruir o índice por campanha a partir de trechos já indexados.
- Os bytes originais ainda não persistem; estado anterior à geração dos trechos requer nova importação. Sem tela de progresso.
- **Validação:** nenhum teste, build, lint ou CI executado; schema Room v9 não gerado nesta etapa.

## 2026-10-22 — DC-02: persistência da biblioteca de fontes (não validado)

- `data`: novas tabelas Room `fontes` e `fonte_vinculos`, com migração explícita 7→8; apagar campanha remove só vínculos por FK e duplicar campanha copia seus vínculos.
- `RoomEventStore` e `AppModel`: API de leitura e gravação transacional da `SourceLibrary`.
- Os bytes originais, `PipelineState` e `CanonFacts` permanecem fora deste módulo; o schema exportado v8 depende da geração do Room em build.
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — DC-05.2: seletor de modo das fontes (não validado)

- `app/CampaignsScreen.kt`: adicionadas opções de História fiel, História alternativa e Universo inspirado na aba Campanhas.
- `app/AppModel.kt`: o modo selecionado é enviado como `SetSourceMode` ao motor e registrado no log da campanha.
- `PLANO_RPG_SOLO.md`: atualizado DC-05.2; importação, biblioteca, persistência e consentimento de privacidade continuam pendentes.
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — DC-05.1: integração de contexto de fontes (não validado)

- `app/AppModel.kt`: conectado o callback de contexto do `PlayController` ao `SourceIndex`, fatos canônicos e modo da campanha.
- O contexto é por campanha, permanece em memória e é opt-in: sem `privacyConfirmed = true`, nenhum trecho é disponibilizado à IA remota; há API para revogar a configuração.
- `PLANO_RPG_SOLO.md`: atualizado o status de DC-05.1 e mantidas como pendentes a persistência, a interface e a tela de consentimento Q-09.
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings do cartão de conflito (não validado)

- `app/ClashCard.kt`: rótulos de defesa ignorada, acerto crítico e dano final passaram a usar recursos Android.
- `app/src/main/res/values/strings.xml`: adicionados placeholders para o dano final exibido.
- `PLANO_RPG_SOLO.md`: registrada a sétima fatia; as demais telas ainda precisam ser migradas.
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings da criação de campanha (não validado)

- `app/NewCampaignSection.kt`: título, formulário auxiliar, campos, estados do fluxo, avisos e ações passaram a usar recursos Android.
- `app/src/main/res/values/strings.xml`: adicionados placeholders para edição, personagem, notas, termos ignorados e mensagens de erro.
- `PLANO_RPG_SOLO.md`: registrada a sexta fatia; as demais telas ainda precisam ser migradas.
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings da aba Regras (não validado)

- `app/RulesScreen.kt`: estado vazio, busca, tutorial e aviso de regras incertas passaram a usar recursos Android.
- `app/src/main/res/values/strings.xml`: adicionados placeholders para títulos numerados e notas de regras.
- `PLANO_RPG_SOLO.md`: registrada a quinta fatia; as demais telas ainda precisam ser migradas.
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings da aba Sistemas (não validado)

- `app/SystemsScreen.kt`: títulos, instruções, importação e metadados exibidos dos pacotes passaram a usar recursos Android.
- `app/src/main/res/values/strings.xml`: adicionados textos estáticos e placeholders de origem, licença e estado do pacote.
- `PLANO_RPG_SOLO.md`: registrada a quarta fatia; as demais telas ainda precisam ser migradas.
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings restantes da Configuração (não validado)

- `app/ConfigScreen.kt`: preferências de geração, limites de conteúdo, preços, estimativas e privacidade agora usam `strings.xml`, incluindo placeholders e rótulos das opções.
- `app/src/main/res/values/strings.xml`: catálogo ampliado para cobrir todos os textos visíveis da tela de Configuração.
- `PLANO_RPG_SOLO.md`: registrada a terceira fatia; as demais telas do app ainda precisam ser migradas.
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings do provedor e acessibilidade (não validado)

- `app/ConfigScreen.kt`: títulos, campos, avisos, ações do provedor e o bloco de acessibilidade passaram a usar recursos Android.
- `app/src/main/res/values/strings.xml`: adicionados os textos correspondentes, incluindo placeholders para estado de conexão, chave mascarada e escala de fonte.
- `PLANO_RPG_SOLO.md`: U-02 atualizado como segunda fatia; preferências narrativas, limites de conteúdo, preços e privacidade permanecem para etapas posteriores.
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-02: strings da navegação principal (não validado)

- `app/src/main/res/values/strings.xml`: criado o primeiro catálogo de textos do app.
- `app/RpgSoloApp.kt`: rótulos e títulos das seis abas, marca do app, carregamento, erro de inicialização e descrição semântica da navegação passaram a usar recursos Android, preservando o comportamento existente.
- `PLANO_RPG_SOLO.md`: registrada a primeira fatia de U-02; os demais textos fixos permanecem pendentes.
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — U-01: rótulos acessíveis na criação e navegação (não validado)

- `app/CharactersScreen.kt`: botões `+` e `−` de atributos e perícias agora expõem a ação e o nome do campo ao TalkBack.
- `app/RpgSoloApp.kt`: ícones emoji das seis abas passaram a expor o rótulo textual da aba como descrição semântica.
- `PLANO_RPG_SOLO.md`: registrada a primeira entrega de U-01; revisão completa de acessibilidade permanece pendente.
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — I-06: ciclo de cena e turnos no prompt do mestre (não validado)

- `ai/Master.kt`: adicionada a regra 17 ao prompt fixo para limitar cada resposta a um momento significativo, terminar com pergunta direta ao jogador e impedir que a IA escolha ações do jogador ou antecipe a resolução de turnos de NPC.
- `PLANO_RPG_SOLO.md`: I-06 marcado como implementado em código, mantendo a validação executada pendente.
- **Validação:** nenhum teste, build, lint ou CI executado.

## 2026-10-22 — F3: sorte/destino no sistema próprio (não validado)

- `rules/src/main/resources/packages/sistema-proprio/criacao.txt`: o pacote próprio agora declara 1 PA como recurso global de sorte/destino, com custo 1 e as formas `REROLL+ADD_FACE`.
- `PLANO_RPG_SOLO.md` e `README.md`: documentado que a configuração global habilita o painel de sorte para testes sem configuração específica.
- **Validação:** nenhum teste, build, lint ou CI executado, conforme a instrução de implementar código sem disparar validações.

## 2026-10-22 — Combate unificado, privacidade narrativa e memória longa

- `engine/MemoryRollup.kt`, `engine/Commands.kt` e `engine/Events.kt`: resumo rolante de memórias persistido por evento quando o limite é excedido (`bbc4261`).
- `engine/Commands.kt`: pistas públicas e intermediárias de relógios recusam números, IDs, nomes internos e metadados mecânicos (`21704f1`).
- `ai/PlayController.kt`, `app/PlayScreen.kt` e `app/ClashCard.kt`: confrontos persistidos são listados na tela sem recalcular valores (`f4cf65f`); os cartões exibem nomes públicos em vez de IDs internos (`4ee497c`).
- `app/CombatActions.kt`, `app/AppModel.kt` e `app/PlayScreen.kt`: ataque manual usa `unifiedAttackBetween`, grava `ClashRecorded` e avança o turno (`ec598af`).
- `app/CombatActions.kt`: turnos de NPC usam o mesmo pipeline unificado do jogador (`f01c173`); a ação escolhe atacante/alvo, mas o motor decide rolagens, defesa e dano.
- `engine/AutomaticTimeline.kt`: projeção pública neutraliza dano, XP, nível, quantidades de itens, recuperação numérica e dano periódico de condições.
- **Validação:** nenhuma alteração acima foi compilada, testada, submetida ao CI ou validada em aparelho, conforme a instrução de seguir code-first sem disparar testes/CI.
- **Auditoria de documentação:** a leitura de `engine/Commands.kt` confirmou que `NextTurn` já emite `EffectsRoundEnded` ao fechar a rodada; a lacuna correspondente foi removida do plano sem duplicar implementação.

## 2026-10-22 — Contexto privado, timeline e consistência de relógios

- `ai/PowerMenu.kt`: valida o par efeito/alvo novamente no ponto de execução, além das validações do parser e da herança de pacotes.
- `engine/AutomaticTimeline.kt`: registra progressão, recursos recuperados, usos limitados, falhas de sobrevivência e mudanças de relação em linguagem neutra; oculta IDs internos de itens, espaços, condições, magias, habilidades e perícias. Promessas de NPC ficam fora da timeline até o log conseguir provar que o personagem presenciou o evento.
- `engine/AutomaticTimeline.kt`: remove ramificações duplicadas de XP, nível, alocação, magias e habilidades; registra pistas públicas quando o relógio cruza a metade ou conclui.
- `ai/GameLoop.kt`, `ai/Master.kt` e `engine/AutomaticTimeline.kt`: se um único avanço cruza a metade e completa o relógio, preserva a pista intermediária junto da conclusão; consequências não são repetidas em narrações posteriores.
- `engine/Npc.kt` e `app/ui/AppModel.kt`: o contexto privado do mestre inclui motivações e relações de NPCs, ordenadas de forma determinística; não são expostas na interface do jogador.
- `ai/GameLoop.kt`, `ai/CheckMenu.kt` e `ai/Master.kt`: rolagens com tabela respeitam imunidades a condições declaradas no pacote; uma nota mecânica privada acompanha a jogada e permanece disponível ao regenerar a narração.
- **Pendente:** avanço automático de agendas por outros eventos narrativos e ligação das agendas a gatilhos narrativos persistidos.
- **Validação:** nenhum teste, build, lint ou CI executado; tudo permanece adiado para a etapa final.

## 2026-10-22 — Continuação code-first: testes avançados e sorte global (não validado)

- `ai/PowerMenu.kt`: adicionada validação defensiva no ponto de execução para recusar poder cuja combinação efeito/alvo seja incompatível com o motor, mesmo se uma definição incoerente escapar das validações do pacote. Não foram executados testes/build/CI.

- `ai/GameLoop.kt`: testes opostos preservam as alternativas descartadas pela política de fortuna de ambos os participantes; testes em grupo preservam as alternativas descartadas de todos os integrantes no registro da jogada, para que a interface possa exibi-las sem alterar o resultado escolhido.
- `ai/CheckMenu.kt`: a sorte/destino pós-rolagem pode ser configurada uma única vez no pacote com `recurso_sorte`, `custo_sorte` e `formas_sorte`; configurações específicas de um teste têm prioridade.
- `rules/PackageParser.kt` e `rules/RulePackage.kt`: validação do conjunto de propriedades globais, custo positivo, formas permitidas e existência do recurso, inclusive após herança de pacotes.
- `docs/PLANO_DESENVOLVIMENTO.md`: corrigida a descrição do fluxo narrativo de testes opostos/em grupo e registrada a configuração global de sorte.
- `docs/pacotes/FORMATO_PACOTE.md`: documentadas as três chaves globais e a prioridade da configuração específica por teste.
- `engine/AutomaticTimeline.kt`: a timeline passa a registrar alterações de inventário/equipamento, evolução da árvore e distribuição inicial. Eventos de aplicação/remoção de maldições ficam fora da projeção para não revelar efeitos ocultos. Os registros de combate agora incluem o dano efetivamente causado quando o personagem participa do confronto. Também registra o dano periódico de condições que afetam o personagem.
- `engine/Commands.kt`: uma viagem válida agora avança os relógios com `moveTick` no mesmo lote de eventos; relógios já completos são ignorados e o preenchimento é limitado ao total de casas. `app/ui/AppModel.kt` delega o deslocamento ao motor sem enviar avanços duplicados.
- `ai/Master.kt`: o contexto instrui o mestre a narrar a consequência de um relógio apenas quando ele conclui desde a última narração, sem repeti-la em turnos posteriores. O `GameLoop` identifica também a transição exata que cruza a metade, para não repetir a pista intermediária em cada avanço.
- `rules/PackageParser.kt` e `rules/RulePackage.kt`: alvos de poderes são compatíveis com o motor: cura e remoção de condição só em si mesmo; dano e aplicação de condição só em inimigo. A validação ocorre também após herança. O formato de pacote documenta as mesmas restrições.
- **Validação:** nenhum teste, build, lint ou CI executado, conforme a prioridade definida. Não declarar compilação ou integração confirmadas até a etapa final.

## 2026-10-22 — Árvores de habilidades e maldições: revisão de conteúdo (ainda não validada)

- `rules/.../habilidades-arvore.txt`: revisadas as seis primeiras habilidades das 50 árvores de classe e das 103 árvores de profissão; as culminâncias das 103 profissões receberam nomes e efeitos por ofício. Foram adicionados testes de catálogo para distinção de nomes, categorias, afinidade e progressão.
- `rules/.../maldicoes-lancadas.txt`: catálogo de maldições lançadas ampliado de 20 para 100 registros, separado dos conceitos/vertentes da Classe de Malditos. Cada registro declara efeitos positivos e negativos, resistência, duração e remoção.
- `engine/SkillTrees.kt` e `app/CombatBonuses.kt`: regra mecânica para penalidade social crescente de classes híbridas, com teste unitário.
- **Estado de validação:** alterações e testes foram escritos na branch `feature/arvores-habilidades`, mas ainda não há confirmação de que a suíte final, o build Android e a CI passaram para o conjunto mais recente. Nenhum resultado verde é declarado aqui. A auditoria de integração de efeitos, persistência e fluxo real das maldições continua pendente.

## 2026-10-21 — I-02.3: memórias narrativas por cena

- O `ContextAssembler` agora inclui memórias registradas somente para os NPCs presentes em `sceneNpcIds`, identificando o personagem pelo nome e mantendo notas fora da cena fora do prompt.
- Adicionado teste de regressão para inclusão da memória do NPC presente e exclusão de memória/identidade do NPC ausente.
- Removidos marcadores de conflito que haviam sido publicados acidentalmente durante o rebase da fase 14.
- Validação JVM: `:engine:test :rules:test :ai:test` aprovado.

## 2026-10-21 — Fase 14 concluída em código (DC-08)

- Testes novos: `SourceImportTest`, `SourceLibraryTest`, `SourcePipelineTest`, `CanonFactsTest` (`engine`) e `SourceFidelityTest` (`ai`). Correção: aspas sem escape no prompt de `RuleDetector`; o prompt agora pede limite `passivo`.
- Suíte completa **não executada**: o Gradle não conseguiu baixar a distribuição (sem rede). Lacunas da fase listadas no `PLANO_RPG_SOLO.md` (DC-08). Progresso ≈ 79%.

## 2026-10-21 — Fase 14: modos da fonte, resumo por título e regras detectadas (DC-05.2, DC-06, DC-07)

- `engine`: `SourceMode`, `SetSourceMode`, `SourceModeSet` e `GameState.sourceMode` (persistidos no log).
- `ai`: `SourceContext.modeInstruction`, `TitleSummarizer` e `RuleDetector`.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: DC-08 (testes de importação e fidelidade) e fim da Fase 14, com suíte completa. Progresso geral ≈ 75%.

## 2026-10-21 — Fase 14: pipeline, fatos canônicos e contexto por cena (DC-03, DC-04, DC-05.1)

- `engine`: `SourceIndex.kt` (`SourceChunker`, `SourceIndex`, `SourcePipeline`, `PipelineState`) e `CanonFacts.kt` (`CanonFact`, `CanonFacts`, `FactStatus`).
- `ai`: `SourceContext.build`; `ContextInput`, `PlayInput` e `PlayController` ganharam `sourceContext`.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: DC-05.2, DC-06 e DC-07. Progresso geral ≈ 75%.

## 2026-10-21 — engine: DOCX, PDF com texto e biblioteca de fontes (DC-01.2, DC-01.3, DC-02)

- `engine`: `DocxText` (`SourceDocx.kt`), `PdfText` (`SourcePdf.kt`) e `SourceLibrary`/`SourceEntry`/`SourceLink`/`SourceStatus` (`SourceLibrary.kt`); `SourceFormat` ganhou `DOCX` e `PDF` e `SourceImporter` os despacha.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: DC-03, DC-04 e DC-05.1. Progresso geral ≈ 75%.

## 2026-10-21 — engine: importação de TXT e Markdown (DC-01.1)

- `engine`: `SourceImporter`, `ImportedSource`, `SourceSection`, `SourceFormat` e `SourceImportResult` (`SourceImport.kt`): decodificação UTF-8/ISO-8859-1, normalização, seções por título Markdown, SHA-256 e limite de 5 MiB.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: DC-01.2 (DOCX). Fase 14 ≈ 7% interna; progresso geral segue ≈ 75%.

## 2026-10-21 — Fase 13 concluída em código (CP-05)

- `engine`: novos `CampaignPersistenceTest` (6) e `AdventureBookTest` (8): isolamento, reabertura, acentos, textos longos, falha de gravação e recuperação, livro e arquivo completo sem segredos.
- **Escritos, não executados** (sem acesso aos repositórios de dependências). Pendentes: teste instrumentado das migrações do Room, conferência visual do PDF e suíte completa. Progresso ≈ 75%.

## 2026-10-21 — app: salvar e compartilhar PDF (CP-04.3)

- `app`: seção "Exportar em PDF" (salvar pelo seletor de arquivos e compartilhar pelo sistema), `PdfShare`, `FileProvider` no manifesto e `res/xml/file_paths.xml`. Módulo CP-04 concluído.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: CP-05 (testes da Fase 13).

## 2026-10-21 — engine/app: Arquivo completo em PDF (CP-04.2)

- `engine`: `CampaignArchiveBuilder` (personagem, inventário, descobertas, lugares e relações em palavras, sem segredos do mestre). `app`: `AppModel.campaignArchive()` e `campaignArchivePdf()`.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: CP-04.3.

## 2026-10-21 — engine/app: Livro da aventura em PDF (CP-04.1)

- `engine`: `AdventureBookBuilder`, `AdventureBook` e `BookSection` (capítulos, missões e diário, sem segredos). `app`: `BookPdf.render` (PDF A4 via `PdfDocument`), `AppModel.adventureBook()` e `adventureBookPdf()`.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: CP-04.2.

## 2026-10-21 — ai/app: briefing de retomada (CP-03)

- `ai`: `ResumeBriefing` (missões ativas, resumos de capítulos e linha do tempo recente, com aviso de que o estado oficial prevalece); `ContextInput`, `PlayInput` e `PlayController` ganharam `resumeBriefing`; o `GameLoop` envia só na primeira jogada depois de abrir a campanha. `app`: `AppModel` fornece o briefing.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: CP-04.1.

## 2026-10-21 — data/app: tela de campanhas (CP-02)

- `data`: `campanhas` com `estado`, `criadaEm` e `atualizadaEm` (banco v7, migração 6→7); `EstadoCampanha`, `CampanhaInfo`, `RoomEventStore.infos/setState/touch`.
- `app`: lista com estado, datas e eventos; Continuar, Pausar, Concluir e Reativar; confirmação antes de apagar.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: CP-03.

## 2026-10-21 — data: cópia de segurança antes de migrar (CP-01.4)

- `data`: `RpgDatabase.VERSION` e `backupBeforeMigration` (arquivo `.antes-v<versão>.bak` antes de abrir um banco mais antigo; sem destruição de dados em nenhum caminho).
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: CP-02. Fecha CP-01.

## 2026-10-21 — engine/app: gravação confirmada e recuperação (CP-01.3)

- `engine`: `CampaignSession.saveError`, `isSaved` e `recover()`; falha de gravação fica registrada e relançada.
- `app`: `AppModel.saveError`, `retrySave()` e `saveMetadata()` que não derruba a jogada; aviso e botão "Tentar gravar de novo" na aba Campanhas.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: CP-01.4.

## 2026-10-21 — data/app: tabela da linha do tempo (CP-01.2)

- `data`: nova tabela `linha_tempo` (banco v6, migração 5→6 copia o JSON antigo), `LinhaTempoDao`, `RoomEventStore.timeline/saveTimeline`; `delete` e `duplicate` cobrem a tabela. `app`: `AppModel` grava e restaura a linha do tempo pela tabela (JSON como reserva) e o import de backup a preenche.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: CP-01.3.

## 2026-10-21 — Fase 13: auditoria da persistência (CP-01.1)

- Documentação apenas, sem código. Auditoria da Fase 3: capítulos, missões e snapshots já têm tabelas (Room v5) e o quadro de fases foi corrigido. Lacunas listadas: estado/datas da campanha, `schemas/4.json` e `5.json`, gravação de log e metadados em transações separadas, sem testes do módulo `data`. Próximo: CP-01.2.

## 2026-10-21 — Fase 12 concluída em código (MU-08.4)

- Suíte completa **não executada**: sem acesso aos repositórios de dependências, o Gradle não resolveu plugins nem JUnit. Conferência estática dos testes novos feita; lacunas da fase listadas no `PLANO_RPG_SOLO.md` (3.7, MU-08.4). Progresso ≈ 71%.

## 2026-10-21 — ai: testes de paridade jogador × IA (MU-08.3)

- `ai`: novo `AiParityTest` (7 testes): em combate a IA não impõe `damage`, `heal`, `spend_resource`, `add_condition` nem `remove_condition` sobre jogador ou NPC (recusa idêntica, estado e PV intactos); fora da ordem do combate vale a regra anterior; narração pura segue permitida.
- **Escritos, não executados** (execução no MU-08.4). Próximo: MU-08.4 (suíte completa da fase e documentação das lacunas).

## 2026-10-21 — engine: testes de combate (MU-08.2)

- `engine`: novo `UnifiedCombatTest` (20 testes) para confronto ataque × defesa, crítico, ignorar defesa, registro no log com replay, recusas, paridade jogador × NPC, agregação de fontes e exceções mecânicas.
- **Escritos, não executados** (execução no MU-08.4). Próximo: MU-08.3 (paridade jogador × IA).

## 2026-10-21 — engine: testes de cálculo e rolagens (MU-08.1)

- `engine`: novo `EffectiveValueTest` (12 testes) cobrindo valor efetivo → expressão (3–12 e extensão), rolagens reproduzíveis, agregador de modificadores, duração rolada, fim de rodada e consumo de usos.
- **Escritos, não executados** (execução na suíte completa do MU-08.4). Próximo: MU-08.2 (testes de combate).

## 2026-10-21 — engine/rules/app: aquisição de magia (MU-07.3)

- `engine`: `LearnSpell`/`SpellLearned` (exige slot livre), `Quest.spellRewardId`/`spellGranted`, `QuestLog.markSpellGranted`, `awardQuestSpell` em `GameEngine` e `CampaignSession`; linha do tempo registra.
- `rules`: `magia_<id>_preco` e `magia_<id>_nome` em `criacao.txt` (`SpellDef`, `RulePackage.spells`), com validação (exige `moeda_item` e `niveis_slot_magia`); `FORMATO_PACOTE.md` atualizado.
- `app`: `InventoryActions.buySpell` (moedas + `LearnSpell` atômicos), `spellShopView` e seção "Magias" no `ShopPanel`.
- Módulo MU-07 concluído. ASSUMINDO: magia = id, nome e preço, sem efeito de conjuração; nenhum pacote embutido declara magias; sem tela para definir a magia da missão. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-08.1 (testes; a Fase 12 fecha com a suíte completa).

## 2026-10-21 — engine/rules/app: slots de magia (MU-07.2)

- `engine`: `EngineConfig.spellSlotLevels` e `spellSlotsFor`, `Entity.spells`, `SpellSlots` e `GameEngine.spellSlots`. `rules`: `niveis_slot_magia` em `criacao.txt` (validado, repassado por `engineConfig()`); `FORMATO_PACOTE.md` atualizado. `app`: `spellSlotsView` e seção "Slots de magia" na aba Campanhas.
- ASSUMINDO: 1 slot por nível-chave; slot = capacidade de magias aprendidas; nenhum pacote embutido declara níveis. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-07.3.

## 2026-10-21 — rules/app: ouro e prata (MU-07.1)

- `rules`: `moeda_ouro` e `prata_por_ouro` (2–1000, padrão 10) em `criacao.txt`, com validação; `RulePackage.goldItemId`, `silverPerGold` e `planPayment` (`CoinPayment`: prata primeiro, ouro no que faltar, troco em prata). Sistema próprio: item `moeda` renomeado para "Prata" e novo item `ouro` (1 ouro = 100 prata); preços inalterados (em prata).
- `app`: compra paga pelo plano de moedas (atômica); `convertCoins` (ouro↔prata); `ShopView` com ouro/prata e saldo total; botões de troca no `ShopPanel`. Venda segue em prata.
- ASSUMINDO: pacotes sem `moeda_ouro` não mudam; sem moedas iniciais nem loja de NPC. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-07.2.

## 2026-10-21 — engine: desvantagem opcional da habilidade (MU-06.4)

- `engine`: `AbilitySpec.drawbacks` (opcional, valores negativos; só existe quando o autor declara). `activateAbility` grava a desvantagem como efeito `habilidade:<id>:desvantagem`, com a mesma duração dos bônus; reativar substitui ambos.
- Módulo MU-06 concluído. ASSUMINDO: desvantagem expira junto com os bônus; sem pacote/interface. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-07.1.

## 2026-10-21 — engine: habilidade com gatilho, bônus e duração (MU-06.3)

- `engine` (`Abilities.kt`): `AbilityTrigger`, `AbilitySpec`, `ActiveEffect`, `ActiveEffectsProvider`, `GameEngine`/`CampaignSession.activateAbility`; comandos `LearnAbility`, `ActivateAbility`, `EndEffectsRound`; eventos `AbilityLearned`, `AbilityActivated`, `EffectsRoundEnded`; `Entity.abilities`, `GameState.activeEffects`; `GameEngine.rollDuration` (1d6 de rodadas no log). Linha do tempo registra.
- ASSUMINDO: duração fixa opcional, senão 1d6; reativar substitui; `EndEffectsRound` ainda não é chamado pelo ciclo de combate; sem arquivo de pacote nem interface (lacuna para MU-08.4). **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-06.4.

## 2026-10-21 — engine/rules: nível 2 da perícia por missão (MU-06.2)

- `engine`: `Entity.masteredSkills`, `MasterSkill`/`SkillMastered` (vagas = níveis-chave alcançados − perícias liberadas), `EngineConfig.masteryLevels`, `Quest.masterySkillId`/`masteryGranted`, `QuestLog.markMasteryGranted`, `GameEngine`/`CampaignSession.awardQuestMastery`; linha do tempo registra.
- `rules`: `niveis_chave_pericia` em `criacao.txt` (validado; repassado por `engineConfig()`); coluna opcional 10 `nivel2` em `tracos.txt` (`level2Bonuses`, só perícias) aplicada por `SkillModifierProvider`; `FORMATO_PACOTE.md` atualizado.
- ASSUMINDO: nenhum pacote embutido declara níveis-chave (sem eles nunca há vaga); sem interface/proposta para definir a perícia liberada pela missão. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-06.3.

## 2026-10-21 — rules: perícia com bônus condicional (MU-06.1)

- `rules`: coluna opcional 9 `condicional` em `tracos.txt` (`escopo:+N@item;...`) → `TraitDef.conditionalBonuses` (`ConditionalBonus`); validação: só perícias, item existente, valor ≠ 0. Novo `SkillModifierProvider` (`ModifierProvider`): com a perícia > 0 e o item equipado, devolve o modificador de origem `pericia:<id>:<item>` para qualquer entidade. `FORMATO_PACOTE.md` atualizado.
- ASSUMINDO: efeito só no confronto unificado; nenhuma perícia embutida declara ainda; sem mudança no d20 nem nos testes por pontos. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-06.2.

## 2026-10-21 — rules/app: status do sistema próprio sem teto (MU-05.3)

- `rules`: `criacao.txt` do sistema próprio declara `pontos_status_por_nivel|1` e `pontos_habilidade_por_nivel|1`.
- `app`: `AppModel.statPointsState`/`increaseStatPoint` (comando `AllocateStatPoints`) e seção "Pontos de status e habilidade" na aba Campanhas: +1 por atributo, sem teto; pontos de habilidade só são exibidos até MU-06.
- Módulo MU-05 concluído. ASSUMINDO: status = atributos existentes (`poder`, `habilidade`, `resistencia`); `pontos_por_nivel` legado mantido. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-06.1.

## 2026-10-21 — engine/rules: dois pontos por nível (MU-05.2)

- `engine`: reservas separadas `Entity.statPoints` e `Entity.abilityPoints` (padrão 0); `EngineConfig.statPointsPerLevel`/`abilityPointsPerLevel` (0–100); `LevelGained` ganhou `statPointsGranted`/`abilityPointsGranted` (padrão 0, logs antigos válidos); `AllocateStatPoints` + `StatPointsAllocated` (1 ponto = +1 em atributo existente, sem teto; recusa por saldo, valor ≤ 0, atributo ausente ou entidade morta); `validateState` recusa saldos negativos; linha do tempo automática registra o investimento.
- `rules`: chaves opcionais `pontos_status_por_nivel` e `pontos_habilidade_por_nivel` em `criacao.txt` (validadas no parser; repassadas por `engineConfig()`); `FORMATO_PACOTE.md` atualizado.
- `app`: `progressionHistory` mostra os pontos de status/habilidade concedidos e o investimento em status.
- ASSUMINDO: `pontos_por_nivel`/`AllocateAdvancement` intactos; nenhum pacote embutido declara as novas chaves (MU-05.3); gasto de habilidade em MU-06.3. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-05.3.

## 2026-10-21 — engine/app: XP por missão (MU-05.1)

- `engine`: `Quest.xpReward` e `Quest.rewarded` (padrões 0/false: dados antigos carregam), `QuestLog.markRewarded`, `EngineConfig.maxQuestXp(nível)` (teto = XP para subir um nível), `GameEngine.awardQuestXp` (missão DONE, valor positivo, dentro do teto, uma vez, via `GainXp`, que já concede nível e pontos). `CampaignSession` ganhou `awardQuestXp`, `unifiedAttack` e `unifiedAttackBetween` (persistem o log).
- `app`: `AppModel.finishQuest` concede o XP ao concluir e devolve o motivo se for recusado.
- ASSUMINDO: teto de um nível por missão. Pendente: campo de recompensa na criação da missão e proposta do mestre. XP por monstro (Fase 2.3) inalterado. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-05.2.

## 2026-10-21 — app: cartão do confronto (MU-04.2)

- `app`: novo `ui/ClashCard.kt`, composable `ClashCard(report: ClashReport)`. Apresenta o detalhamento do motor (origens, dados, crítico, ignorar defesa, defesa e dano final), sem recalcular, sem animação, com `contentDescription` para leitor de tela. Usa `AppCard`, `Pill` e `Muted`.
- Ainda não ligado à `PlayScreen`: depende de o controlador chamar `unifiedAttackBetween` e de fontes reais de modificadores. Strings fixas em português (U-03 as move para `strings.xml`).
- Módulo MU-04 concluído. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-05.1.

## 2026-10-21 — engine: detalhamento do confronto (MU-04.1)

- `engine`: novo `ClashReport.kt` (`ClashReport.of(ClashRecorded)`, `lines()`), gerado só do evento persistido. `ClashRecorded` ganhou campos opcionais (dados do ataque e da defesa, limiar e rolagem de crítico e de ignorar defesa, garantias); logs sem eles continuam válidos. `unifiedAttack` preenche os novos campos.
- ASSUMINDO: texto em português fixo no motor por ora (localização em U-03). **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-04.2 (cartão na interface).

## 2026-10-21 — engine: exceções mecânicas explícitas (MU-03.3)

- `engine` (`MechanicalExceptions.kt`): `MechanicalException` (id, entidade, descrição, modificadores, imunidades) e `ExceptionRegistry` (`validate`, `modifiers` como `ModifierProvider`, `isImmune`). Exceção sem descrição, sem efeito, repetida ou com entidade inexistente é inválida. Bônus entram com origem `excecao:<id>:<n>` e rótulo com a descrição, visíveis no detalhamento. A IA não cria exceções.
- Módulo MU-03 concluído. Pendente: carregar exceções do pacote e ligar `isImmune` à aplicação de condições. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-04.1.

## 2026-10-21 — engine: mesmo serviço para todos os combatentes (MU-03.2)

- `engine`: `ModifierProvider` (fonte de modificadores por entidade e característica), `CombatantValues.breakdown/modifiers` (stat-base + fontes agregadas, sem ramificar por `EntityKind`) e `GameEngine.unifiedAttackBetween(attackerId, targetId, providers, …)`, que monta ataque, defesa, bônus de crítico e de ignorar defesa a partir do estado e chama `unifiedAttack`.
- ASSUMINDO: stats de combate `attack` e `defense` por padrão. Sem fontes reais ainda (traços, perícias, itens, condições): MU-05/MU-06. Pedido de ataque da IA ligado ao controlador ainda pendente.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-03.3.

## 2026-10-21 — ai: IA só com intenção durante o combate (MU-03.1)

- `ai` (`TurnRunner`): proposta `damage`, `heal`, `spend_resource`, `add_condition` ou `remove_condition` sobre entidade em `combat.order` (jogador ou NPC) é recusada e a IA tenta de novo. Prompt do mestre (`ProposalSchema`) instrui a propor só ação e alvo e a nunca informar números de dano, rolagem ou acerto.
- ASSUMINDO: fora de combate o comportamento de NPCs não muda. O pedido de ataque da IA ligado ao `unifiedAttack` vem com o MU-03.2.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-03.2.

## 2026-10-21 — engine: confronto unificado no estado e no histórico (MU-02.4)

- `engine`: `GameEngine.unifiedAttack(UnifiedAttackSpec)` com a validação do `attack` (combate ativo, turno, vivos, alvo no combate, recurso), rolagens gravadas como `RollRecorded` (mantém a reprodução determinística), evento novo `ClashRecorded` (valores, expressões, totais, crítico, defesa ignorada, dano, origens aplicadas e rejeitadas), `AttackResolved` e dano pelo comando `Damage`, com rollback em recusa. `UnifiedAttackSpec`/`UnifiedAttackResult` em `UnifiedCombat.kt`; `DiceExpression.toString` legível.
- `GameEngine.attack` (d20) não foi alterado. Os breakdowns ainda são entregues por quem chama; a montagem a partir do estado fica para MU-03/05/06.
- Módulo MU-02 concluído. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-03.1.

## 2026-10-21 — engine: ignorar defesa (MU-02.3)

- `engine` (`UnifiedCombat.kt`): `IgnoreDefenseSpec`, `IgnoreCheck`, `checkIgnore` e parâmetro `ignoreDefense` em `resolve`. d10 silencioso, acerta em 10, bônus `ignoreDef` reduzem o limiar (mín. 1), `guaranteed` = 100% sem rolagem. Sucesso: dano = valor efetivo cheio × 150% (configurável), sem dado e sem defesa. `ClashResult.defenseRoll` agora é nulo quando a defesa é ignorada.
- ASSUMINDO: ignorar defesa tem prioridade sobre crítico; 150% do dano cheio; escudo ainda inexistente; recarga só informada (aplicação no MU-06.3).
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-02.4.

## 2026-10-21 — engine: crítico (MU-02.2)

- `engine` (`UnifiedCombat.kt`): `CritCheck` e `UnifiedCombat.checkCrit`. d6 silencioso; crítico quando o dado ≥ limiar (base 6, reduzido 1 por ponto de bônus `crit`, mínimo 1). Chance garantida (`guaranteedCrit`) pula a rolagem. No crítico o ataque vale o valor efetivo cheio, sem dado; a defesa rolada ainda é subtraída (ASSUMINDO). `resolve` ganhou `critModifiers`, `guaranteedCrit` e `canCrit`; `ClashResult` ganhou `crit` e `attackRoll` nulo no crítico.
- Sem mudança em `GameEngine.attack` nem em outros módulos. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-02.3 (ignorar defesa).

## 2026-10-21 — engine: confronto ataque × defesa (MU-02.1)

- `engine`: novo `UnifiedCombat.kt` com `UnifiedCombat.resolve(ataque, defesa, dice)` e `ClashResult`. Ataque e defesa usam a mesma conversão valor → expressão e o mesmo `Dice`; `damageOf = max(0, ataque − defesa)`, defesa subtraída uma única vez, sem dano mínimo.
- `GameEngine.attack` (d20) e demais regras existentes não foram alteradas; a ligação com PV, estado e histórico fica para MU-02.4 e MU-03.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-02.2 (crítico).

## 2026-10-21 — engine: duração rolada e expiração (MU-01.4)

- `engine` (`Modifiers.kt`): `EffectDuration.rollRounds` (1d6 de rodadas pelo `Dice` determinístico, sem animação), `withRolledDuration` (grava o sorteio em `Modifier.remainingRounds`), `endOfRound` (desconta 1 e remove os expirados; sem limite permanece) e `consumeUse` (efeitos por usos). `RolledDuration` guarda o valor e a rolagem para o histórico.
- ASSUMINDO: expira ao fim da última rodada sorteada. Durações por combate e por cena, o registro em evento e a chamada de `endOfRound` no ciclo de jogo ficam para o MU-02.4 e seguintes.
- Módulo MU-01 concluído (01.1 a 01.4). **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-02.1.

## 2026-10-21 — engine: agregador de modificadores (MU-01.3)

- `engine`: novo `Modifiers.kt` com `Modifier` (ID estável da origem, característica, valor, rodadas/usos restantes, `stackable`), `ModifierAggregator.aggregate(target, base, modifiers)` e `EffectiveBreakdown` (base, aplicados, rejeitados com motivo EXPIRED ou DUPLICATE_SOURCE, valor e expressão). Fontes diferentes acumulam, valores iguais de fontes independentes acumulam, mesma origem não repete.
- ASSUMINDO: a primeira duplicata da lista é a mantida. Ainda sem ligação às fontes existentes (traços, itens, condições).
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-01.4.

## 2026-10-21 — engine: extensão fora de 3–12 (MU-01.2)

- `EffectiveValue.expressionFor` agora é total (não devolve mais `null`): valor ≥ 6 → dados = valor ÷ 6, bônus = resto; valor < 6 → 1d6 − (6 − valor). Reproduz a regra original em 3–12. Constante `MAX_DICE = 100`.
- ASSUMINDO: valores < 3 e > 12 seguem a extensão acima; acima de 600 o excedente vira bônus. Queda de média entre 11 (1d6+5) e 12 (2d6) mantida e documentada.
- **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-01.3.

## 2026-10-21 — engine: valor efetivo → expressão de dados (MU-01.1)

- `engine`: novo `EffectiveValue.kt` com `DiceExpression(count, sides, modifier)` e `EffectiveValue.expressionFor(valor)`: 3–11 → 1d6 + (valor − 6); 12 → 2d6. Fora de 3–12 devolve `null` (MU-01.2 define a extensão). `DiceExpression.roll(dice)` usa o `Dice` determinístico existente.
- Nenhum comportamento existente alterado. **Escrito, não compilado nem executado; sem testes novos.** Próximo: MU-01.2.

## 2026-10-21 — plano: fases 12 a 14 (somente documentação)

- `PLANO_RPG_SOLO.md`: Fase 12 (motor unificado, progressão e combate; MU-01 a MU-08, com submódulos .1, .2…), Fase 13 (campanhas persistentes e PDF; CP-01 a CP-05) e Fase 14 (biblioteca de fontes e RPG baseado em documentos; DC-01 a DC-08). Progresso geral recalculado: ≈ 68% (9,5 de 14), só porque o denominador cresceu.
- ASSUMINDO: itens marcados na seção 3.7 aguardam confirmação. I-02.3 e I-02.4 pausados.
- Nenhum código alterado.
- Fase 12: habilidades podem garantir 100% de chance de ignorar defesa e de crítico (rolagem pulada); entra no MU-02.3.

## 2026-10-21 — ai: proposta `record_memory` (I-02.2)

- `ai`: tipo `record_memory(subjectId, text)` em `ProposalSchema.TYPES`, no prompt do mestre e no `ProposalParser` (mapeia para `NoteMemory`); limites e existência do assunto são validados pelo motor.
- ASSUMINDO: segue as regras das demais propostas (lote `proposals`); sem exibição ao jogador.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: I-02.3 (notas no contexto do mestre).

## 2026-10-21 — engine: notas de memória por NPC e lugar (I-02.1)

- `engine`: comando `NoteMemory(subjectId, text)`, evento `MemoryNoted` e `GameState.memories` (`MEMORY_NOTES_PER_SUBJECT = 5`, `MEMORY_NOTE_MAX_CHARS = 200`). Recusa nota vazia, acima do limite, repetida em seguida ou de assunto que não seja NPC/lugar existente. Ao passar de 5 notas, a mais antiga cai.
- ASSUMINDO: sem proposta da IA, contexto do mestre nem interface ainda; estado antigo sem `memories` carrega com mapa vazio (valor padrão).
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: I-02.2 (`ai`: pedido `record_memory`).

## 2026-10-21 — engine: NPC apresentado na linha do tempo (I-01.2)

- `engine`: `automaticTimeline` registra "Você conheceu <nome>." (categoria `pessoa`) em `EntityCreated` de NPC; só o nome, sem ficha, dossiê ou segredos. O id do NPC já aparece no contexto do mestre.
- ASSUMINDO: todo NPC criado no log foi apresentado na narração; NPCs de combate também geram a entrada.
- **Escrito, não compilado nem executado; sem testes novos.** I-01 concluído no código; falta testes e CI. Próxima: I-02 (memória longa).

## 2026-10-21 — ai: pedido de NPC isolado (I-01.1)

- `ai`: campo `request_npc` (mesmos campos de `create_npc` + `id` opcional em slug `[a-z0-9-]{2,40}`) em `ProposalParser`/`ProposalSchema`; `TurnOutput.requestNpc`. Exclusivo com `create_npc`, `proposals`, testes/rolagens, `request_power` e `request_combat`. `TurnRunner` usa o `id` informado (recusa se já existir ou for o do jogador) ou gera o id automático; a ficha passa por `NpcFactory` e é criada pelo motor.
- ASSUMINDO: não inicia combate; `id` opcional também vale em `create_npc`; sem exibição própria do NPC ao jogador ainda.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: I-01.2 (id do NPC no contexto do mestre e registro no diário).

## 2026-10-21 — dados: tabela empírica e correção de `pointFaces` (M-06.5)

- `docs/MECANICA_DADOS.md`: tabela empírica recalculada por `tools/simulate_checks.py --runs 100000` e anexada.
- `engine`: `pointFaces` corrigido para `max(pontos,0)+1` (limitado a lados−1), alinhando o código à regra documentada e ao simulador (antes 0 e 1 ponto davam 1 face); `pointsAtDieMax` usa as faces efetivas.
- ASSUMINDO: testes antigos que supunham o empate 0/1 ponto precisarão de ajuste na validação.
- **Escrito, não compilado nem executado; sem testes novos.** M-06 concluído no código; falta testes e CI.

## 2026-10-21 — ai/app: chance no cartão de rolagem (M-06.4)

- `ai`: `RollView.chance` preenchido por `CheckSpec.successChance()` (nulo em rolagem simples, vantagem/desvantagem e dados explosivos). `app`: `RollCard` mostra "chance de sucesso: N%".
- ASSUMINDO: a chance aparece no cartão do chat; sem prévia antes de escolher a dificuldade.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-06.5 (recalcular a tabela empírica).

## 2026-10-21 — engine: chance calculada pelo motor (M-06.3)

- `engine`: `CheckSpec.successChance()` (`CheckOdds.kt`) devolve a chance exata de sucesso pleno enumerando a soma dos dados e usando `resolveCheck`. `MECANICA_DADOS.md` atualizado.
- ASSUMINDO: ignora vantagem/desvantagem e dados explosivos; até 10 dados; sem exibição na interface ainda.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-06.4 (exibir a chance na interface).

## 2026-10-21 — dados: crítico e complicação em testes de pontos (M-06.2)

- Decisão: o sistema próprio não declara crítico nem complicação em `pericia`/`esquiva`; faixas em `POINTS` seguem suportadas pelo motor sobre a face natural, com `crit_falha` prioritário. `MECANICA_DADOS.md` e `FORMATO_PACOTE.md` atualizados.
- ASSUMINDO: sem código novo; decisão reversível por conteúdo.
- **Sem alteração de código; nada compilado nem executado.** Próxima: M-06.3 (calculadora de chance pelo motor).

## 2026-10-21 — engine: "já no máximo neste dado" (M-06.1)

- `engine`: `pointsAtDieMax(points, sides)`; `resolvedPool` acrescenta " · já no máximo neste dado" ao rótulo do teste de pontos quando `pontos >= lados - 1`. `MECANICA_DADOS.md` atualizado.
- ASSUMINDO: só o rótulo muda (chance e rolagem intactas); vale para qualquer dado.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-06.2 (crítico e complicação no d6 por pontos).

## 2026-10-21 — condições: remoção por teste (M-05)

- Conferido: `envenenado` (1 PV × 3 rodadas) e `queimando` (2 PV × 2 rodadas) já existem no sistema próprio com duração e dano por rodada.
- `rules`: coluna 8 opcional `remocao` em `condicoes.txt` (`teste[:dificuldade]`; `ConditionDef.removalCheck/removalDifficulty`, validada no parser) e `RulePackage.conditionRemovalSpec`. Sistema próprio: `sangramento` (`pericia:facil`), `envenenado` (`pericia:media`), `queimando` (`esquiva:facil`).
- `engine`: `removeConditionByCheck` (`ConditionRemoval.kt`; sucesso remove, parcial/falha mantém; atômico). `ai`: `PlayController.removeConditionByCheck` (trava de turno, chat, desfazer). `app`: `AppModel.removableConditions/removeCondition` e `ConditionRemovalPanel` na aba Jogar.
- ASSUMINDO: só o jogador tenta (a IA continua com `remove_condition` direto); não consome turno de combate; testes e dificuldades escolhidos para o sistema próprio são de conteúdo, ajustáveis.
- **Escrito, não compilado nem executado; sem testes novos.** M-05 concluído no código; falta testes e CI. Próxima: M-06 (ajustes de dados).

## 2026-10-21 — ai/app: fluxo do teste de sobrevivência (M-04.5)

- `PlayController.survivalTest` (trava de turno, chat, desfazer reverte, sem IA) chama `session.survivalTest`; `AppModel.survivalLimit/survivalFailures/survivalTest` e `SurvivalPanel` na aba Jogar (só com herói caído e pacote que declara o teste; via `act`, desabilitado em `busy`/pendências).
- ASSUMINDO: só o jogador dispara (a IA não pede); sem consumo de turno de combate; nenhum pacote embutido declara o teste, então o painel não aparece.
- **Escrito, não compilado nem executado; sem testes novos.** M-04 concluído no código para o escopo atual; falta testes e CI. Próxima: M-05 (condições).

## 2026-10-21 — rules: teste de sobrevivência no pacote (M-04.4)

- `manifest.txt`: chaves opcionais `teste_sobrevivencia`, `dificuldade_sobrevivencia` e `falhas_morte` (1–10) em `Manifest.survivalCheck/survivalDifficulty/survivalFailures`; `PackageParser` valida (teste e dificuldade existentes; `DOWNED` exige `teste_sobrevivencia`); herança do pai em `PackageRegistry.merge`. `RulePackage.survivalSpec(stats, skills)` e `survivalFailureLimit` (padrão 3) alimentam `survivalTest`. `FORMATO_PACOTE.md` atualizado.
- ASSUMINDO: nenhum pacote embutido declara (sistema próprio segue `PERMADEATH`); sem chamada em fluxo de jogo ainda (M-04.5).
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-04.5 (fluxo de jogo e interface do teste de sobrevivência).

## 2026-10-21 — engine: testes de sobrevivência (M-04.3)

- `Entity.deathFailures`, `SurvivalFailed`, `FailSurvival` (morre ao atingir o limite) e `survivalTest` em `GameEngine`/`CampaignSession` (`Survival.kt`): sucesso pleno reergue com 1 no recurso de morte, parcial mantém, falha acumula; atômico.
- ASSUMINDO: teste e limite vêm de quem chama (pacote em M-04.4); sem chamada em fluxo de jogo ainda.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-04.4 (pacote declara teste e limite).

## 2026-10-21 — rules: modo de morte no pacote (M-04.2)

- `manifest.txt`: chave opcional `modo_morte` (`PERMADEATH`/`DOWNED`) em `Manifest.deathMode`; `PackageParser` recusa valor inválido e `DOWNED` sem `morte`; `PackageRegistry.merge` herda do pai; `RulePackage.engineConfig()` repassa ao motor (padrão `PERMADEATH`). `FORMATO_PACOTE.md` atualizado.
- ASSUMINDO: nenhum pacote embutido declara o modo (sistema próprio segue `PERMADEATH`); sem escolha por campanha ainda.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-04.3 (escolha na campanha e testes de sobrevivência).

## 2026-10-21 — engine: estado caído (M-04.1)

- `DeathMode { PERMADEATH, DOWNED }` em `EngineConfig.deathMode` (padrão `PERMADEATH`); `Entity.downed`; eventos `EntityDowned`/`EntityRecovered`; `EngineConfig.zeroEvent` decide queda ou morte em `Damage` e no tick de condições. `Heal` acima de 0 recupera; `Revive` limpa; caído não ataca nem ativa poder; linha do tempo automática registra queda e recuperação.
- ASSUMINDO: só PLAYER cai (NPC morre direto); dano > 0 em caído mata; combate não encerra por jogador caído; outros comandos ainda não bloqueiam caído; ninguém escolhe o modo ainda (M-04.2).
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-04.2 (modo por pacote/campanha e testes de sobrevivência).

## 2026-10-21 — rules/ai: perfis de perigo (M-03.6)

- Novo `perigos.txt` (`id|nome|descricao|percentual`): `HazardDef`, `PackageFiles.HAZARDS`, validação 1–100, herança por id, carga em `BundledContent`. Sistema próprio: `leve` 15%, `medio` 30%, `grave` 60%, `mortal` 100% da vida máxima.
- `RulePackage.hazardDamage`; `RollEntry.hazard` (face de `request_roll` com `"hazard":"<id>"` no lugar de `damage`); `CheckMenu.validateRoll`/`rollDamage`/`describe`; `GameLoop` aplica o dano calculado; prompt do mestre e `Master.rollNote` atualizados. `FORMATO_PACOTE.md` atualizado.
- ASSUMINDO: percentual da vida máxima do jogador; só em `request_roll`; NPCs fora; `hazard` e `damage` > 0 não combinam.
- **Escrito, não compilado nem executado; sem testes novos.** M-03 concluído no código. Próxima: M-04 (morte e recuperação).

## 2026-10-21 — app: interface de compra e venda (M-03.5)

- `AppModel.shopView()` (`ShopView`, `ShopEntry`) e `InventoryView.price`; `ShopPanel` na aba Jogar com saldo e "Comprar" (desabilitado sem saldo ou em `busy`); botão "Vender (preço)" no inventário para item com preço e não equipado. Tudo via `act` (trava de turno).
- ASSUMINDO: 1 unidade por toque; loja lista todo item com preço do pacote; painel oculto sem moeda.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-03.6 (perfis de perigo).

## 2026-10-21 — app/rules: compra e venda (M-03.4)

- `RulePackage.currencyItemId` (lê `moeda_item`); `InventoryActions.buyItem/sellItem` com troca atômica de moeda por item via `executeAll`; `AppModel.buyItem/sellItem` delegam. Recusas: saldo ou estoque insuficiente, item equipado (regra do motor), item sem preço, a própria moeda, pacote sem moeda, quantidade fora de 1–999, combate.
- ASSUMINDO: preço único (venda = compra); sem loja/estoque de NPC; sem pedido da IA; sem mudança no motor.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-03.5 (interface de compra e venda).

## 2026-10-21 — rules: dinheiro e preços (M-03.3)

- `ItemDef.price` (coluna 7 opcional de `itens.txt`, 1–1000000) com validação no `PackageParser` e em `RulePackage`; `moeda_item` em `criacao.txt` aponta o item de moeda (narrativo, sem preço; obrigatório se houver preço). `max` de colunas de `itens.txt` passou de 6 para 7. `FORMATO_PACOTE.md` atualizado.
- Sistema próprio: item `moeda` e preço em 18 itens.
- ASSUMINDO: saldo = quantidade de `moeda` no inventário; preço único; sem moedas iniciais; sem mudança no motor.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-03.4 (compra e venda).

## 2026-10-21 — rules: consumíveis (M-03.2)

- `itens.txt`: +4 consumíveis (poção de cura maior, bandagem, poção de mana, tônico de vigor). `criacao.txt`: `item_<id>_acao|recurso|quantidade` (cura pv+10, pv+2, pm+5, pa+2). Só dados; sem mudança de código.
- ASSUMINDO: só a ação `cura` (única suportada por `InventoryActions` e pelo validador); sem preço.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-03.3 (dinheiro, compra e venda).

## 2026-10-21 — rules: armas e armaduras (M-03.1)

- `itens.txt` do sistema próprio: +11 equipamentos (adaga, clava, lança, machado, arco curto, espada longa, escudo pesado, roupa reforçada, armadura de couro, cota de malha, capacete) com efeitos `ataque`/`dano`/`defesa`; slots `mao`, `outra-mao`, `corpo`, `cabeca`. Só dados; sem mudança de código.
- ASSUMINDO: peso como `ataque:-1` (machado, cota de malha); combate segue com o perfil `golpe`; sem preço, consumíveis ou perfis de perigo (M-03.2 em diante).
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-03.2 (consumíveis).

## 2026-10-21 — app: origem dos bônus do catálogo (M-02.8)

- `CharactersScreen`: o seletor e o "Resumo das escolhas" mostram cada efeito do catálogo como `Efeito aplicado nos testes (origem: <nome da escolha>): <escopo ±N>`; o resumo passou a listá-los. Removido o texto desatualizado "ainda não aplicado pelo motor" (os efeitos já entram nos testes e no combate via `selectedCatalogBonuses`).
- Rótulo de benefício descrito ajustado para "sem efeito automático, salvo o efeito listado abaixo".
- **Escrito, não compilado nem executado; sem testes novos.** M-02 concluído no código; falta CI.

## 2026-10-21 — rules: efeitos tipados nas maldições (M-02.7)

- `personagem-catalogo.json`: os 4 benefícios `+1 em Intimidação` (`maldicao-010`, `-040`, `-070`, `-100`) declaram `mechanicalEffects` (`intimidacao` +1). Só dados; sem mudança de código.
- ASSUMINDO: só benefício numérico incondicional em perícia existente. Ficam narrativos: bônus em Destreza/Força (não são escopos do pacote), condicionais (escuro, luz, caminhar, alvo), resistências, dano e perícias sem escopo (Enganação, Prestidigitação); desvantagens sem número.
- **Escrito, não compilado nem executado; sem testes novos.** M-02 concluído no código para o escopo atual; falta CI.

## 2026-10-21 — rules: efeitos tipados nos híbridos (M-02.6)

- `personagem-catalogo.json`: os 20 híbridos declaram `mechanicalEffects` com +1 em uma perícia, sempre aplicável. Só dados; sem mudança de código.
- ASSUMINDO: perícia = a da segunda raça de `raceIds` (a raça de origem da primeira já vem da escolha de raça); soma aos demais bônus. Maldições seguem sem efeitos (têm `benefits`/`drawbacks` próprios, a tratar em M-02.7).
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-02.7 (maldições).

## 2026-10-21 — rules: efeitos tipados nas profissões (M-02.5)

- `personagem-catalogo.json`: as 103 profissões declaram `mechanicalEffects` com +1 em uma perícia, sempre aplicável. Só dados; sem mudança de código. Texto de `Perito em Arcos` ajustado (já não diz "sem bônus automático").
- ASSUMINDO: perícia escolhida pelo ofício, sem escopo de combate (nenhum `pontaria`); soma aos bônus de raça, sub-raça e classe. Maldições e híbridos seguem sem efeitos.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-02.6 (híbridos).

## 2026-10-21 — rules: efeitos tipados nas classes (M-02.4)

- `personagem-catalogo.json`: as 50 classes declaram `mechanicalEffects` com +1 em uma perícia, sempre aplicável. Só dados; sem mudança de código.
- ASSUMINDO: só escopos de perícia (nenhum de combate), para não deslocar o equilíbrio de ataque/dano/defesa antes de M-06; perícia escolhida pelo resumo da classe; soma aos bônus de raça e sub-raça. Profissões, maldições e híbridos seguem sem efeitos.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-02.5 (profissões).

## 2026-10-21 — rules: efeitos tipados nas sub-raças (M-02.3)

- `personagem-catalogo.json`: as 50 sub-raças declaram `mechanicalEffects` com +1 em uma perícia, sempre aplicável. Só dados; sem mudança de código.
- ASSUMINDO: o catálogo não infere herança, então o bônus da sub-raça soma ao da raça escolhida; a perícia foi escolhida pelo lore e é distinta da da raça-base, exceto onde indicado no lore. Classes, profissões, maldições e híbridos seguem sem efeitos.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-02.4 (classes).

## 2026-10-21 — rules: efeitos tipados nas demais raças (M-02.2)

- `personagem-catalogo.json`: as 45 raças restantes declaram `mechanicalEffects` com +1 em uma perícia, sempre aplicável (50 de 50 raças). Só dados; sem mudança de código.
- ASSUMINDO: perícia escolhida pelo lore de cada raça; sem efeito negativo nem condicional. Sub-raças, classes, profissões, maldições e híbridos seguem sem efeitos.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-02.3 (sub-raças).

## 2026-10-21 — rules: primeiros efeitos tipados de raças (M-02.1)

- `personagem-catalogo.json`: `mechanicalEffects` declarado em 5 raças base, +1 em uma perícia cada, sempre aplicável — `humano` (persuasao), `elfo` (percepcao), `anao` (oficios), `orcano` (lideranca), `pequenino` (sobrevivencia). Escopos e origem já suportados pelo contrato de R2.1; sem mudança de código.
- Campos `status` e `effectsPolicy` do catálogo atualizados.
- ASSUMINDO: perícia escolhida pelo lore da raça; sub-raças, classes, profissões, maldições e híbridos seguem sem efeitos.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-02.2 (demais raças).

## 2026-10-21 — app: marcação mecânico/narrativo na ficha salva (M-01.8)

- `CharactersScreen`: a lista de traços da biblioteca usa `traitTag` (`[efeito: escopo ±N]` ou `[narrativo]`); poderes e perícias sem etiqueta.
- ASSUMINDO: usa o pacote da ficha; traço fora do pacote mostra só o id.
- **Escrito, não compilado nem executado; sem testes novos.** M-01 concluído no código para o escopo atual.

## 2026-10-21 — rules/ai: imunidade a condições por traço (M-01.7)

- Escopo `imune_<condição>` em `tracos.txt`; `RulePackage.isImmuneToCondition`; `PowerMenu.build` e `TurnRunner` recusam condição a imune.
- Correção M-01.6: `PackageParser` aceitava só os escopos antigos; agora aceita `max_<recurso>` e `imune_<condição>`.
- `FORMATO_PACOTE.md` atualizado. ASSUMINDO: não remove condição existente; nenhum traço embutido declara `imune_*`.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-01.8 marcação mecânico/narrativo na ficha salva.

## 2026-10-21 — rules: bônus de recurso máximo por traço (M-01.6)

- Escopo `max_<recurso>` em `tracos.txt`; `resourcesFor(stats, traitIds)` soma ao máximo derivado (criação e adaptação); validação do escopo contra os recursos do pacote; `FORMATO_PACOTE.md` atualizado.
- ASSUMINDO: não retroativo; nenhum traço embutido declara `max_*`.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-01.7 imunidades.

## 2026-10-21 — ai/app: gasto de uso de traço na jogada (M-01.5)

- `PlayController.spendTraitUse`: `SpendTraitUse` do herói com limite do pacote, sob `turnGate`, linha no chat e entrada desfazível.
- `AppModel.traitUsesView/spendTraitUse` e `TraitUsesPanel` (aba Jogar): lista traços com `usos`, mostra usos gastos/limite e botão desabilitado se esgotado ou ocupado.
- ASSUMINDO: só o jogador gasta o uso (sem `request` da IA); o gasto não aplica efeito; nenhum traço embutido declara `usos`.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-01.6 imunidades/bônus de recurso máximo.

## 2026-10-21 — rules/ai: usos de traços no pacote e reset no descanso (M-01.4)

- `tracos.txt`: coluna opcional 8 `usos` (1–99); `TraitDef.uses`; validação no `PackageParser`; `FORMATO_PACOTE.md` atualizado. Pacotes antigos seguem válidos.
- `LocalActions.rest`: `ResetTraitUses` do herói no mesmo lote do descanso.
- ASSUMINDO: nenhum traço embutido declara `usos` ainda.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: ligar o gasto de uso à jogada (M-01.5).

## 2026-10-21 — engine: usos limitados de traços (M-01.3)

- `GameState.traitUses`; eventos `TraitUseSpent` e `TraitUsesReset`; comandos `SpendTraitUse(entityId, traitId, limit)` e `ResetTraitUses(entityId, traitIds)`. Recusas: entidade inexistente ou morta, traço ausente, limite inválido, usos esgotados, nada a devolver.
- ASSUMINDO: limite informado por quem chama; sem tipo de período no motor; logs, backups e snapshots antigos continuam válidos.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-01.4 declarar usos no pacote e ligar o reset ao descanso.

## 2026-10-21 — app: marcação de traços mecânicos x narrativos (M-01.2)

- `CharactersScreen.TraitRow`: etiqueta `efeito: <escopo ±N>` quando o traço tem bônus declarado; etiqueta "narrativo" para vantagens/desvantagens sem bônus. Poderes e perícias não recebem a etiqueta.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: usos por cena/descanso (M-01.3).

## 2026-10-21 — rules: primeiros efeitos tipados de traços (M-01.1)

- `sistema-proprio/tracos.txt`: bônus declarados em `desatento` (percepcao -1), `peso-da-armadura` (furtividade -1), `grande-demais` (furtividade -2), `preguicoso` (atletismo -1) e `olhos-de-brasa` (percepcao +1). Só efeitos numéricos explícitos e sempre aplicáveis; escopos já suportados.
- ASSUMINDO: traços com condição (cena, alvo, 1d6, "uma vez por cena") continuam narrativos até haver suporte no motor.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: suporte a usos por cena/gatilhos (M-01.2).

## 2026-10-21 — app: ataque, defesa, fuga e bônus extraídos do `AppModel` (R-03.3)

- Novo `CombatBonuses.kt`: `approvedRuleBonus/Effects/Summary`, `conditionDiceShift`, `combatTraitIds`, `selectedCatalogBonus/Summary` (efeitos do catálogo recebidos por função).
- `CombatActions` agora também tem `resolveNpcTurn`, `attack`, `defend` e `fleeCombat`, movidos sem mudar cálculo nem mensagens.
- `AppModel` delega com as mesmas assinaturas; helpers privados viraram delegação a `CombatBonuses`.
- **Escrito, não compilado nem executado; sem testes novos.** R-03 concluído no código; falta CI.

## 2026-10-21 — app: `CombatActions` extraído do `AppModel` (R-03.2)

- Novo `CombatActions.kt`: `startCombat`, `nextCombatTurn`, `endCombat`, visões da ordem e dos alvos, `isPlayerCombatTurn`, `canDefend` e `awardCombatVictoryXp`, movidos sem mudar regras nem mensagens. Recebe sessão, pacote, herói, o conjunto de NPCs preparados (compartilhado) e funções de salvar/avisar.
- `AppModel` delega com as mesmas assinaturas; ataque, defesa, fuga e turno de NPC permanecem nele.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: R-03.3 ataque/defesa/fuga/turno de NPC.

## 2026-10-21 — app: `InventoryActions` extraído do `AppModel` (R-03.1)

- Novo `InventoryActions.kt`: `inventoryView`, `useItem`, `equipItem`, `unequipItem` movidos sem mudar regras nem mensagens. Sem estado próprio; recebe sessão, pacote ativo, herói, `isPlayerCombatTurn` e `onChanged` por funções.
- `AppModel` delega com as mesmas assinaturas públicas; `PlayScreen` não muda.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: R-03.2 `CombatActions`.

## 2026-10-21 — engine/data: snapshots do estado (F4 · M-08.3)

- `engine`: `GameState`, `Promise` e `CombatState` `@Serializable`; `Codec.encode/decodeState`; `EventStore.snapshot/saveSnapshot` com padrão neutro; `GameEngine.restore(..., snapshot)` aplica só a cauda do log; `CampaignSession.save` grava snapshot a cada 200 eventos (`SNAPSHOT_INTERVAL`, falha ignorada) e `open` o usa se válido (senão reproduz o log inteiro).
- `data`: Room versão 5, tabela `snapshots` (`SnapshotRow`, `SnapshotDao`), migração 4→5; `truncate` apaga snapshots maiores que o novo tamanho; `delete` os remove.
- ASSUMINDO: log inteiro continua carregado; dados seguem derivados do log; `data/schemas/5.json` gerado pelo build.
- **Escrito, não compilado nem executado; sem testes novos.** M-08 concluído no código; falta CI.

## 2026-10-21 — app: capítulos e missões nas tabelas (F4 · M-08.2)

- `AppModel.saveMetadata`: capítulos, missões e metadados gravados na mesma transação (`store.inTransaction`); o JSON legado segue sendo gravado.
- `AppModel.restoreMetadata`: lê `capitulos`/`missoes`; só usa o JSON de `campanha_meta` se as tabelas estiverem vazias. Restauração de backup preenche as tabelas.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: M-08.3 snapshots do estado.

## 2026-10-21 — data: tabelas de capítulos e missões (F4 · M-08.1)

- Room versão 4: `capitulos` e `missoes` (`CapituloRow`, `MissaoRow`, `CapituloDao`, `MissaoDao`), com FK `CASCADE` para `campanhas`. Migração 3→4 cria as tabelas e copia capítulos e missões dos JSONs de `campanha_meta` (ilegível é ignorado).
- `RoomEventStore`: `chapters/saveChapters/quests/saveQuests` (substituição transacional); `delete` transacional apaga também as novas tabelas; `duplicate` as copia. `Codec`: encode/decode de `Chapter` e `Quest`.
- ASSUMINDO: `campanha_meta` mantém os JSONs legados e a linha do tempo; `data/schemas/4.json` é gerado pelo build.
- **Escrito, não compilado nem executado; sem testes novos.** Próximas: M-08.2 ligar o `AppModel`, M-08.3 snapshots.

## 2026-10-21 — engine/ai: consequência contextual de relógio (F4 · M-07.6)

- `Clock/CreateClock/ClockCreated.consequence` (padrão vazio, máx. 500 caracteres; dados antigos válidos). `create_clock` da IA aceita `consequence`; o esquema do prompt a descreve como nota privada.
- `Master.kt`: relógio completo no contexto traz a consequência planejada. Nunca vai à linha do tempo, ao descanso nem ao jogador.
- ASSUMINDO: escrita na criação do relógio; o motor não a executa sozinho.
- **Escrito, não compilado nem executado; sem testes novos.** M-07 concluído no código; falta CI.

## 2026-10-21 — engine/ai: pista pública intermediária de relógio (F4 · M-07.5)

- `Clock/CreateClock/ClockCreated.midClue` (padrão vazio, máx. 500 caracteres; dados antigos válidos) e `Clock.midpoint`. `create_clock` da IA aceita `midClue`; o esquema do prompt o explica.
- `automaticTimeline` publica `midClue` ao preenchimento cruzar a metade (sem duplicar; a pista final prevalece ao completar). `LocalActions.rest` mostra a pista de quem cruzou a metade ou completou. `Master.kt` entrega a pista ao mestre quando o relógio avançou fora da IA e passou da metade.
- ASSUMINDO: pista definida na criação do relógio; uma revelação por travessia da metade.
- **Escrito, não compilado nem executado; sem testes novos.** Pendente em M-07: consequências contextuais.

## 2026-10-21 — ai: sinal de relógios avançados fora da IA (F4 · M-07.4)

- `ContextInput.advancedClockIds`; `GameLoop` guarda `narratedUpTo` (fim do log na última narração) e marca no contexto os relógios com `ClockAdvanced` desde então. `Master.kt` acrescenta ao relógio “AVANÇOU desde sua última fala: mostre um sinal sutil no mundo, sem números nem o nome do relógio”.
- ASSUMINDO: sessão reaberta não marca nada na primeira jogada; refazer e desfazer podem perder a marcação.
- **Escrito, não compilado nem executado; sem testes novos.** Pendente em M-07: pista pública por eventos, consequências contextuais.

## 2026-10-21 — engine/ai/app: relógios que avançam ao fechar capítulo (F4 · M-07.3)

- `Clock/CreateClock/ClockCreated.chapterTick` (padrão 0, validado entre 0 e o número de casas; dados antigos válidos); `create_clock` da IA aceita `chapterTick`; novo `GameState.chapterClocks()`.
- `AppModel.closeChapter`: após o resumo ser gravado, relógios com `chapterTick` avançam pelo motor. Falha do resumo não avança nada.
- **Escrito, não compilado nem executado; sem testes novos.** Pendente em M-07: pista pública por eventos, consequências contextuais.

## 2026-10-21 — engine/ai/app: relógios que avançam na viagem (F4 · M-07.2)

- `Clock/CreateClock/ClockCreated.moveTick` (padrão 0, validado entre 0 e o número de casas; dados antigos válidos); `create_clock` da IA aceita `moveTick`; novo `GameState.travelClocks()`.
- `AppModel.moveToPlace` usa `executeAll`: deslocamento e avanço dos relógios com `moveTick` no mesmo lote atômico; viagem recusada não altera relógios. Pista pública de relógio completo segue a regra existente (linha do tempo e contexto do mestre).
- **Escrito, não compilado nem executado; sem testes novos.** Pendente em M-07: avanço por capítulo, pista pública por eventos, consequências contextuais.

## 2026-10-21 — engine/ai: relógios que avançam no descanso (F4 · M-07.1)

- `Clock.restTick`, `CreateClock.restTick` e `ClockCreated.restTick` (padrão 0; validado entre 0 e o número de casas; logs e backups antigos continuam válidos). `create_clock` da IA aceita `restTick` opcional e o esquema do prompt o explica.
- `LocalActions.rest`: relógios com `restTick` avançam pelo motor no mesmo lote do descanso (desfazer reverte); a resposta mostra só a pista pública de quem completar, nunca nome ou contagem. Descanso com tudo recuperado ainda passa o tempo se houver relógio a avançar.
- **Escrito, não compilado nem executado; sem testes novos.** Pendente em M-07: outros marcos de tempo, pista pública por eventos, consequências contextuais.

## 2026-10-21 — app: painel de sorte na aba Jogar (F3.4)

- `PlayScreen`: novo `LuckPanel` (repetir rolagem / somar uma face), mostrado quando `PlayController.luckOffer()` existe; desabilitado durante `busy`, rolagem ou pedido pendentes. A oferta só é consultada com a tela livre, pois usa a trava de turno. `AppModel.resourceName` dá o nome do recurso.
- Nenhum pacote embutido declara `recurso_sorte` ainda; o painel só aparece em pacotes que declararem.
- **Escrito, não compilado nem executado; sem testes novos.** F3 fecha no código; falta executar o CI.

## 2026-10-21 — ai: sorte pós-rolagem no controlador (F3.3)

- `CheckMenu.luckOption` (+ `LuckOption`); `GameLoop.luckOffer/spendLuck`; `PlayController.luckOffer/spendLuck`; `TurnRecord.luckUsed`. Vale só para o último teste direto da jogada (sem pedido do mestre, disputa, grupo ou revelação), um uso por teste, com recurso suficiente; volta ao ponto após a rolagem, chama `CampaignSession.spendLuck` e narra de novo. O chat troca rolagens e narração da jogada; a rolagem anterior aparece como não escolhida. Falha ao narrar desfaz a jogada; desfazer reverte o gasto.
- ASSUMINDO: sorte não se aplica a testes pedidos pelo mestre, pois efeitos já gravados após o dado (revelações) dependeriam do resultado antigo.
- **Escrito, não compilado nem executado; sem testes novos.** Próxima: F3.4 interface.

## 2026-10-21 — rules: sorte pós-rolagem no pacote (F3.2)

- `testes.txt`: colunas opcionais `recurso_sorte|custo_sorte|formas_sorte` (`REROLL`, `ADD_FACE` ou `REROLL+ADD_FACE`); `CheckDef.luckResource/luckCost/luckKinds`. Validação no `PackageParser` e em `RulePackage` (pós-herança): recurso existente, custo positivo, campos declarados juntos. Pacotes antigos seguem válidos.
- Nenhum pacote embutido declara sorte ainda. **Escrito, não compilado nem executado; sem testes novos.** Próximas: F3.3 controlador, F3.4 interface.

## 2026-10-21 — engine: sorte pós-rolagem (F3.1)

- `AdvancedChecks.kt`: `LuckKind` (`REROLL`, `ADD_FACE`), `LuckResult` e `CampaignSession.spendLuck(entityId, resource, cost, previous, kind)`. Gasta o recurso e repete a rolagem ou soma uma face (dificuldade 1 ponto mais favorável sobre o mesmo dado) numa operação atômica; recusa desfaz tudo. Sem novos tipos de evento.
- ASSUMINDO: um uso por teste é controlado por quem chama; custo e recurso virão do pacote em etapa futura.
- **Escrito, não compilado nem executado; sem testes novos (regra da etapa).** Próximas: F3.2 pacote, F3.3 controlador, F3.4 interface.

## 2026-10-21 — ai/app: poderes pedidos pela IA (F2.5)

- `Proposals.kt`: novo `request_power` (`PowerRequest`), exclusivo (sem proposals, `create_npc`, combate ou testes); instruções do esquema atualizadas.
- `TurnRunner`: valida por `PowerMenu.build` e resolve pelo motor (`activatePower`); poder inválido ou recusa do motor volta à IA (uma correção) sem alterar estado. `PowerUse` em `TurnOutcome.Applied` e `TurnRecord`.
- `PowerMenu.describe` lista os poderes da ficha no contexto do mestre; `GameLoop(powerMenu)` ligado em `AppModel`. `PlayController` mostra custo, rolagem e efeito no chat (helper compartilhado com o uso manual); desfazer reverte tudo.
- ASSUMINDO: a fala do jogador é o consentimento; só poderes do personagem do jogador; narração gerada antes do resultado.
- **Escrito, não compilado nem executado. Testes novos não criados (regra da etapa).** F2 conclui o fluxo pacote → motor → controlador → tela → IA; falta executar o CI.

## 2026-10-21 — app: poderes na aba Jogar (F2.4)

- `AppModel`: `PowerView`, `powersView()`, `powerTargets()`, `activatePower()` (usa `PowerMenu` e `PlayController.activatePower`). ASSUMINDO: poder não consome turno de combate.
- `PlayScreen`: novo `PowersPanel` (custo, seleção de alvo para poderes ofensivos, botão usar), desabilitado durante `busy`/rolagem pendente.
- **Escrito, não compilado nem executado.** Pendente na F2: uso de poderes pela IA.

## 2026-10-21 — ai: tradução e fluxo de poderes (F2.3)

- Novo `PowerMenu`: lista poderes pelo traço da ficha e traduz `PowerDef` em `PowerSpec` (cura, dano por perfil, condição, remoção; teste do pacote com ajustes de condições/traços). Recusa poder/alvo inválidos.
- `PlayController.activatePower`: exclusivo por turno, mostra rolagem/resultado no chat, desfaz como ação local; recusa do motor não altera estado.
- Novo `PowerActivationFlowTest`.
- **Escrito, não compilado nem executado.** Pendente na F2: `AppModel` + botão na aba Jogar, uso pela IA.

## 2026-10-21 — engine: ativação de poderes (F2.2)

- Novo `PowerActivation.kt` (`PowerSpec`, `PowerEffect`, `PowerResult`), `GameEngine.activatePower` e `CampaignSession.activatePower`: valida usuário/alvo, gasta recurso, rola teste opcional (custo gasto mesmo se falhar), aplica cura/dano rolado/condição/remoção; recusa desfaz tudo. Sem novos tipos de evento.
- Novo `PowerActivationTest`.
- **Escrito, não compilado nem executado.** Próximas etapas da F2: `PowerDef` → `PowerSpec`, `PlayController`, interface, IA.

## 2026-10-21 — Etapa 0 concluída no código (fechamento de fase)

- R-01, R-02 e R-05 completos no código. Tentativa de rodar `engine`/`rules`/`ai` fora do Android: o Gradle não resolveu plugins (Maven Central e Google inacessíveis no ambiente), então **a suíte não foi executada**. Falta o CI.
- Verificação estática da fase: ver itens do plano; nenhuma API nova fora do escopo.

## 2026-10-21 — ai: teste de cancelamento (R-05, fechamento)

- Novo `CancelTokenTest`: espera de retry/fila encerrada por `cancel()`, token já cancelado, `RetryingProvider` sem nova tentativa após cancelar, `JavaNetTransport.post` com conexão pendurada em `ServerSocket` local lançando `CancellationException`.
- **Escrito, não compilado nem executado.** Etapa 0 sem pendências de código; falta o CI.

## 2026-10-21 — app: inicialização assíncrona (R-02, fechamento)

- `AppModel`: abertura do banco, restauração de pacotes/fichas/campanha/metadados e provedor movidas para `startup()` em `Dispatchers.IO`; `session` passa a `lateinit`; novos `ready`/`startupError`; `onCleared` cancela o escopo.
- `RpgSoloApp`: tela “Abrindo sua campanha…” (ou erro) até `ready`.
- **Escrito, não compilado nem executado.**

## 2026-10-21 — app: nova campanha em IO (R-02, continuação)

- `NewCampaignSection`: “Começar” grava a campanha e troca a sessão em `Dispatchers.IO` dentro de `exclusiveTurn`, com botão desabilitado e `Problem` em caso de exceção.
- **Escrito, não compilado nem executado.** Pendente em R-02: `init` do `AppModel`.

## 2026-10-21 — app: regras adicionais via `act` (R-02, continuação)

- `AdditionalRulesPanel`: aprovar/descartar regra adicional roda em IO com trava de turno e respeita `busy`.
- **Escrito, não compilado nem executado.** Pendente: `init` do `AppModel`, `NewCampaignSection`, Config.

## 2026-10-21 — app: Campanhas inteira em IO (R-02, continuação)

- Missões (adicionar, concluir objetivo, encerrar), acontecimentos manuais, aumento de avanço e geração do texto de backup passam a rodar em `Dispatchers.IO` com botões desabilitados.
- **Escrito, não compilado nem executado.** Pendente: `init` do `AppModel` e ações das abas Jogar/Config.

## 2026-10-21 — app: ações de UI em IO (R-02, ações de tela)

- Campanhas (renomear, duplicar, apagar, reabrir, restaurar backup por texto/arquivo, abrir capítulo), biblioteca/criação de fichas e importação de pacote ZIP rodam em `Dispatchers.IO`, com botões desabilitados durante a ação; ações que tocam a sessão usam `exclusiveTurn`.
- Novo `AppModel.draftFichaId()` (sem banco) para o rascunho na composição; `newFichaId()` só em IO.
- **Escrito, não compilado nem executado.** Pendente: `init` do `AppModel`, progressão, diário.

## 2026-10-21 — ai: leituras seguras e teste concorrente (R-01, fechamento)

- `PlayController`: `chat` sincronizada, também monitor de `entries`/`revealedRolls`; `lines`, `isRollRevealed`, `revealRoll`, `suggestions`, desfazer/refazer e `truncateLastTurn` atômicos. `GameLoop.history` sincronizada.
- Novo `ConcurrentTurnsTest`: duas jogadas concorrentes serializadas (log, chat e desfazer coerentes); leituras da interface não bloqueiam durante turno em andamento.
- **Escrito, não compilado nem executado.**

## 2026-10-21 — rules: poderes tipados no pacote (F2.1)

- Novo `poderes.txt` opcional: `PowerDef`, `PowerTarget`, `PowerEffectKind`; leitura e validação em `PackageParser` (traço do tipo poder, recurso, teste, perfil de dano, condição, cura exige recurso de saúde), repetição na validação pós-herança de `RulePackage`, mesclagem por id em `PackageRegistry`, carga em `BundledContent`.
- Sistema próprio: `regeneracao-ativa` (cura 2 PV por 1 PM) e `rajada-arcana` (dano `golpe` por 1 PM, com teste `ataque`). Valores em rascunho.
- **Escrito, não compilado nem executado.** Ainda não há ativação no motor/controlador/interface (próximas etapas da F2).

## 2026-10-21 — docs: F1 reconciliada com o código

- O código já continha o fluxo F1 (pedido `request_check` com `opposed`/`group`, validação, pendência, resolução e nota privada). Plano, README e `FORMATO_PACOTE.md` estavam desatualizados e foram corrigidos.
- Nenhum código alterado. **Não executado.** ASSUMINDO: sem sintaxe de pacote própria para disputa/grupo.

## 2026-10-21 — fim da Etapa 0 (verificação local)

- Suíte completa **não executada**: o ambiente está offline e o Gradle Wrapper não consegue baixar a distribuição, então não há compilação nem testes.
- Verificação estática feita: chaves e parênteses balanceados nos 13 arquivos alterados, nenhum `session.engine.events`/`eventCount` restante em `ai` e `app`, nenhum `allowMainThreadQueries` ou `database.runInTransaction` restante, imports não usados removidos.
- Pendências de código que seguem abertas: teste concorrente no `ai` (R-01), caminhos síncronos do `AppModel` (R-02), teste de cancelamento (R-05).
- Próximo passo: rodar o CI e preencher a tabela de `docs/VALIDACAO_CI.md`.

## 2026-10-21 — docs: estado de validação

- `docs/VALIDACAO_CI.md` reescrito no topo: bloqueio de runner marcado como resolvido, últimos resultados conhecidos e tabela por módulo (pendente) para colar o resultado do próximo CI. README e plano alinhados.
- Nenhum código alterado.

## 2026-10-21 — ai/app: transporte cancelável (R-05)

- Novo `CancelToken`: `JavaNetTransport.post/postStream` fecham a conexão ao cancelar; `ThreadSleeper` (retry e fila de limite) espera de forma cancelável. Cancelamento lança `CancellationException`, não repetida pelo retry.
- App: `cancellableIo`/`cancellableIoSuspend` ligam o cancelamento da coroutine ao token (narração, teste de conexão, resumo de capítulo, nova campanha).
- Config avisa ao digitar `http://`; `testConnection` só aceita `https://` (alinhado a `ProviderConfig`).
- **Escrito, não compilado nem executado.**

## 2026-10-21 — data/app: fim do `allowMainThreadQueries` (R-02, parcial)

- `RpgDatabase.build` não permite mais consultas na thread principal.
- `RoomEventStore`: toda operação passa por `io { }`; novo `inTransaction { }`. Chamadas da thread principal são executadas na thread `rpgsolo-db` e a principal espera (sem crash, mas ainda bloqueia).
- `AppModel.importBackup` usa `store.inTransaction`.
- **Escrito, não compilado nem executado.** Pendente: mover os caminhos síncronos do `AppModel` e das telas para `Dispatchers.IO`.

## 2026-10-21 — app: painéis exclusivos e fora da thread principal (R-01)

- `PlayController.exclusiveTurn`/`busy` e `AppModel.exclusiveTurn` expõem a `TurnGate` da narração.
- Inventário, lugares, testes avançados e combate (iniciar, atacar, defender, passar, fugir, turno inimigo, encerrar, adicionar NPC) rodam por `act(...)` em `Dispatchers.IO` sob a trava de turno e ficam desabilitados enquanto `busy`.
- `AppModel.progressionHistory` usa `session.events`.
- **Escrito, não compilado nem executado.** Pendente: teste concorrente no `ai`, leituras de `chat`/`entries` sem trava.

## 2026-10-21 — ai: exclusividade de turno (R-01)

- Novo `TurnGate` (trava reentrante). `GameLoop` expõe `turnGate`; `play`, `resolvePending`, `undo` e `regenerate` rodam exclusivos, assim como `submit`, `rollPending`, `undo`, `regenerate`, `resolveOpposed` e `resolveGroup` do `PlayController`.
- `TurnRunner` e `PlayController` passam a usar `session.events`/`session.eventCount`.
- **Escrito, não compilado nem executado.** Pendente: `app` (`busy` nos painéis, `session.engine` restante em `AppModel`) e teste concorrente no `ai`.

## 2026-10-21 — engine: sessão segura entre threads

- `CampaignSession` passa a usar uma trava reentrante em todas as operações; novos `atomically { }`, `events` e `eventCount`. `InMemoryEventStore` sincronizado.
- `checkOpposed`, `checkGroup`, `checkWithFortune` e `checkWithFortuneSpendingResource` ficam atômicos; `ChapterBook` lê o log por `session.events`.
- Novo `SessionConcurrencyTest`. **Escrito, não executado:** rodar o CI.
- Pendente: `ai` e `app` ainda usam `session.engine` diretamente e fazem `mark()`/`rollbackTo()` sem exclusividade de turno (ver R-01 no plano).

## 2026-10-21 — conteúdo só de criação própria

- Removidos os links de consulta (`catalog/fontes.txt`, `SourceLibrary`) e as seções "Consultar regras oficiais" das abas Heróis e Sistemas.
- Removido o pacote `packages-import/3det-victory/` e o teste que dependia dele.
- Removidos `DocumentIndex`, `PdfTextExtractor` e a consulta a PDF em `RuleLookupChain`/`CharacterDraft.hints`; `RuleSource.PDF_DO_USUARIO` deixou de existir.
- Catálogo embutido reduzido ao sistema próprio (`sistemas.txt` e `compat.txt`); testes de catálogo, campanha e interpretação passaram a usar sistemas fictícios de teste.
- Removidos `docs/PLANO_DESENVOLVIMENTO.md`, `PLANO_MELHORIAS_RPG_SOLO.md` e os documentos de pesquisa de sistemas de terceiros em `docs/catalogo/`; o novo `PLANO_RPG_SOLO.md` os substitui.
- **Não compilado nem testado nesta etapa:** rodar o CI antes de seguir.

## 2026-10-19 — CI verde

- Repositório tornado público para habilitar o uso gratuito dos runners padrão do GitHub Actions.
- Execução oficial [Android CI #39260875061](https://github.com/Kyra2214/RPG-solo/actions/runs/39260875061) concluída com sucesso no commit `85b58ce`.
- `./gradlew test` passou para `engine`, `rules`, `ai`, `data` e `app`; os testes unitários Android sem fontes foram reconhecidos como `NO-SOURCE`/`UP-TO-DATE`.
- `./gradlew :app:assembleDebug` passou e o artefato `rpgsolo-debug-apk` foi publicado pelo workflow.

## 2026-10-20 — testes avançados e validação de pacotes

- `PlayController` expõe fluxos para resolver testes opostos e em grupo com persistência, condições e traços de cada participante, rolagens individuais, desfecho calculado pelo motor e suporte a desfazer. As rolagens descartadas por vantagem/desvantagem são preservadas e exibidas; o resultado fica oculto até todas as rolagens da disputa serem reveladas. A aba Jogar permite configurar e executar os dois formatos.
- Adicionados testes de regressão para disputa/grupo no controlador e referências inválidas nos pacotes. Corrigidos os fixtures da validação de escopo para modificar o campo real de bônus do traço, tanto no parser isolado quanto após herança. **Os testes não foram executados**; o código ainda não está validado.
- `PackageParser` valida referências de atributos em recursos, requisitos de traços, escopos de bônus, atributos/perícias/recursos usados por testes, efeitos de condições e referências em exemplos e arquétipos. `PackageValidator` repete a validação de escopos após resolver herança. Também valida, inclusive após herança, escopos de efeitos de equipamento; o parser verifica se o recurso de morte e o recurso de dano periódico das condições existem no pacote. Foram adicionados testes de regressão para esses três casos e para escopo de equipamento desconhecido; continuam escritos, mas não executados.
- A aba Jogar permite resolver uma disputa entre o herói e um NPC vivo, além de teste de grupo com seleção de participantes e limiar explícito de sucessos. Pendências: sintaxe de pacote e pedidos narrativos para ambas as modalidades; poderes ativáveis e subsistema geral de sorte/destino.

# Changelog — implementação code-first

## 2026-10-19 — correções de consistência nas fases 1–4

### Motor de regras e continuidade
- Testes opostos comparam primeiro o nível do resultado (falha/sucesso/crítico) e depois a margem; empate absoluto favorece o defensor. Margens de testes com dificuldades ou escalas diferentes deixam de ser comparadas isoladamente.
- Adicionada a API `CampaignSession.checkWithFortuneSpendingResource`: paga um recurso validado da ficha antes de aplicar vantagem/desvantagem e restaura o log se a rolagem falhar. A integração posterior adicionou configuração do recurso/custo/modo pago por pacote e opção explícita na interface.
- O fluxo principal de jogada agora respeita `fortuneMode` declarado no teste do pacote, persistindo as duas rolagens e usando apenas o resultado selecionado. Foi adicionado teste de regressão para essa integração; ainda não executado.
- A rolagem descartada de vantagem/desvantagem agora também é preservada no registro da jogada e exibida no chat como 'Não escolhido'; apenas o resultado escolhido é enviado ao contexto de narração. A resolução avançada e a persistência de gasto de recurso foram tornadas transacionais no nível da sessão. Foram adicionados testes para vantagem/desvantagem em testes opostos e de grupo; testes não executados.
- Testes opostos deixam de comparar margens de escalas incompatíveis: a margem só desempata quando comparação, quantidade/lados de dados e dificuldade coincidem; caso contrário, empate na qualidade favorece o defensor. Foi adicionada regressão para dificuldades diferentes; não executada.
- Corrigida uma lacuna na implementação: testes opostos e de grupo agora aplicam a política de vantagem/desvantagem de cada participante por meio da mesma resolução atômica usada nos testes individuais, persistindo todas as rolagens necessárias; consequências continuam usando apenas os resultados escolhidos. Não executado.
- Implementados dados explosivos determinísticos: uma face máxima gera outro dado, com teto defensivo de 100 explosões por dado. O pacote pode ativar a regra por teste na coluna opcional `explodir`; o padrão permanece desligado para preservar pacotes antigos. Testes de dados e parsing adicionados, não executados. O motor preserva a soma natural dos dados iniciais para faixas críticas; os dados extras contam no total de sucesso, sem deslocar a faixa crítica.
- O pacote pode declarar recurso, custo e modo pago (`ADVANTAGE`/`DISADVANTAGE`) por teste, separado da política automática; isso evita conceder vantagem automaticamente e ainda cobrar por ela. O jogo oferece dois caminhos explícitos no teste pendente: rolar normalmente ou gastar o recurso configurado; o custo só é aplicado na segunda opção, junto com as rolagens em uma operação persistida. A validação do pacote verifica recurso, custo e política compatível. Testes de parsing adicionados, não executados. Também foram adicionados testes de fluxo pelo controlador para conferir opção paga, gasto do recurso, exibição das duas rolagens e que a rolagem normal não consome recurso; não executados.
- Progressão agora aceita `recompensa_recurso|recurso=quantidade,...` em `criacao.txt`: ao ganhar um ou mais níveis, o motor restaura por nível os recursos configurados, respeita o máximo e registra a alteração no log canônico. O validador rejeita ids/custos inválidos ou recursos ausentes. Testes de motor e pacote escritos, não executados.
- Falha na validação/resolução do teste agora retorna `PlayResult.Failed` e tenta restaurar a marca anterior, em vez de escapar como exceção do fluxo de jogada. Foi adicionado teste para especificação inválida; não executado.
- `EngineConfig` recusa pré-requisitos de perícia que referenciem atributos inexistentes, em vez de aceitar configuração mecanicamente inconsistente.
- A linha do tempo só revela uma pista pública na transição de relógio incompleto para completo; eventos posteriores que repetem o estado cheio não duplicam a pista. Nomes internos e contagem continuam privados. Foi acrescentada uma regressão para o evento repetido; os testes continuam sem execução.

### Estado da validação
- Foram atualizados testes unitários para os casos afetados, mas eles **não foram executados**. Nenhum build, teste, lint ou CI foi iniciado; validação geral segue adiada conforme a orientação code-first.

## 2026-10-19 — integração de narração progressiva

### IA e fluxo de jogada
- Transporte HTTP ganhou leitura linha a linha para respostas SSE, com implementação real no transporte de produção e fallback compatível com transportes simples.
- Provedores OpenAI-compatible e Anthropic implementam leitura incremental de conteúdo.
- O streaming foi propagado pelos decorators de retry, limite de requisições e contagem de uso.
- O loop extrai somente o campo `narrative` do JSON transmitido, sem exibir propostas ou outros campos estruturados durante a geração.
- A tela Jogar mostra a narração parcial enquanto o pedido está em andamento e limpa o rascunho ao terminar ou falhar.
- Retentativas de streaming não são repetidas depois do primeiro fragmento, evitando concatenar duas respostas parciais.

### Mecânica e acessibilidade
- Alguns bônus e penalidades numéricos já explícitos em traços do pacote próprio agora são aplicados pelo motor (reflexos, frágil, mão pesada, graça feérica e desconfiança/emoção confusa).
- Combate aplica resistência/vulnerabilidade numérica a dano antes de registrar o dano resolvido; Pele dura, Frágil, Tenacidade anã e Corpo de pedra usam o escopo explícito `resistencia_dano` do pacote.
- Dados animados têm descrições semânticas para TalkBack, sem revelar o resultado antes de o jogador revelar a rolagem.
- Consumível de cura não é gasto se o recurso-alvo já estiver cheio; a validação acontece antes do lote atômico de cura/consumo/avanço de turno.
- Testes por pontos agora diferenciam 0 e 1 ponto: zero conserva a face mínima de sucesso; cada ponto positivo acrescenta uma face até o teto do dado. Tutorial, fórmula e simulador foram alinhados; a tabela empírica deve ser recalculada na validação posterior.
- Se um endpoint rejeitar explicitamente o modo SSE (HTTP 400/422), o provedor tenta a resposta completa padrão para preservar compatibilidade.
- Preferência de escala global da fonte (85%–140%) adicionada à Configuração, persistida no aparelho e aplicada à interface via densidade Compose.
- A tela inicial vazia agora orienta explicitamente a sequência de primeiro uso: configurar/testar IA, criar ou escolher herói e criar campanha.

### Estado da validação
- Essas alterações são somente de código e leitura estática. **Não foram executados builds, testes, lint ou CI**. Compatibilidade SSE por provedor, Compose e comportamento em aparelho continuam pendentes de validação do usuário.


## 2026-10-18 — consolidação da branch `implementation/code-first-combat`

### Motor e combate
- Ataques usam a comparação, dados, atributos e perfil de dano declarados pelo pacote.
- Bônus de condição afetam o modificador/limiar de acerto; não alteram indevidamente a quantidade de dados.
- Equipamento, traços e adaptações aprovadas participam dos bônus de ataque, dano e defesa.
- Adicionadas ações Defender e Fugir, seleção explícita de adversários e limpeza de postura defensiva.
- Dano por condição e avanço de turnos permanecem no motor; turno pula combatente morto por condição ao fechar a rodada.
- Relógios de agenda e chave direcional de relações têm modelos explícitos no módulo engine.

### Estado, continuidade e segurança
- Restauração de backup valida o estado reconstruído antes de criar a campanha.
- Validação adicional cobre condições, mapa, dossiês de NPC, relações e relógios.
- Limites de tamanho/quantidade adicionados a dossiês de NPC e adaptações.
- Importação de pacotes restaura arquivos privados, respeita dependências e limita ZIP a 20 MiB.
- Preferências da campanha e lista de adversários preparados são persistidas por campanha.

### Interface
- Biblioteca de fichas permite consultar detalhes, duplicar, arquivar/restaurar, excluir fichas arquivadas e copiar JSON.
- Campanhas exibem linha do tempo, missões encerradas, histórico de XP/níveis e atitudes de NPCs em palavras.
- Combate mostra ações disponíveis de acordo com o pacote.
- Erros de jogada aparecem na interface; a entrada é preservada quando uma ação é recusada para permitir nova tentativa.
- Preferências de narração e limites de conteúdo ficam salvos localmente.
- A tela inicial vazia oferece atalhos para configurar a IA e iniciar uma campanha.
- O diário de campanha mostra histórico de XP/nível derivado do log e atitudes registradas dos NPCs em palavras.
- O avanço de rodada ignora um combatente que morre por efeito de condição no momento em que o turno dele começaria.
- O prompt do mestre orienta avanço parcimonioso de relógios de agenda sem expor nomes ou contagens.
- Condições temporizadas exigem recurso de referência válido, para que a duração sempre possa expirar corretamente.

### Validação desta etapa
- **Não foram executados builds, testes, lint ou CI**, conforme a orientação de concluir o código antes das validações.
- A implementação ainda não deve ser considerada validada até compilar e passar pela bateria de verificações em aparelho/emulador.

---

## 2026-10-18 — próxima etapa

- Configuração: botão **Testar conexão** faz uma chamada mínima ao provedor informado, fora da thread principal, sem salvar a configuração nem alterar a campanha.
- Equilíbrio: adicionado `tools/simulate_checks.py` com semente reproduzível e `docs/MECANICA_DADOS.md` com a tabela de chances por pontos e dificuldade.
- Jogar: atalhos locais para **Ver ficha**, **Inventário** e **Descansar**, sem chamada de IA e bloqueados enquanto há uma rolagem pendente.
- Rolagens: o cartão agora identifica “faces de sucesso” nos testes por pontos, descreve o alvo do d20 e mostra a margem como “passou por” ou “faltou”.
- Motor: testes de luta completa cobrem ataque, dano, morte, encerramento automático do combate e condição com dano por rodada e expiração.
- Combate: a aba Jogar agora mostra alvos vivos e permite atacar somente no turno do jogador; iniciativa, defesa, rolagem e dano continuam sob controle do motor, com autosave.
- Combate: no turno inimigo, a interface exige **Resolver turno inimigo**; o ataque contra o jogador é calculado e salvo antes de avançar a iniciativa.
- Equipamentos: itens equipáveis agora são filtrados pelo catálogo do pacote, aparecem com slot e quantidade, e podem ser equipados ou desequipados pela interface usando comandos validados.

## 2026-10-18

- Interface: o formato visual dos dados agora acompanha o tipo do dado (d4, d6, d8, d10, d12 e d20), sem alterar o resultado decidido pelo motor.
- Jogar: o estado de rolagens já reveladas saiu da composição da tela e passou ao `PlayController`, preservando a narração ao trocar de aba ou recriar a Activity; o comportamento ganhou teste unitário.

## 2026-10-17 (links de consulta)

- Sistema próprio + links de consulta: 3DeT e D&D passam a ser **só link** na criação de personagem (aba Heróis e aba Sistemas). Removidos da tela: selo e texto de licença, origem do pacote e a frase sobre inserir PDFs. `fontes.txt` ficou só com 3DeT e D&D (Fate e Pathfinder saíram).
- Plano: Fase 4B reduzida a links; importação de PDF e trabalho de licença (4A.5, 4B.2, 4B.3) cancelados. `DocumentIndex`/`PdfTextExtractor` seguem no módulo `rules` sem uso no app.

## 2026-10-17

- Backup local: adicionar exportação e restauração de JSON por seletor de arquivos Android (SAF), mantendo a alternativa de copiar e colar texto. A chave da API não integra o backup.
- Campanhas: permitir continuar uma campanha salva pela lista da aba Campanhas. A troca reabre o log de eventos e restaura capítulos, missões e o contexto de personagem/pacote em vez de reutilizar o da campanha anterior.
- Room: persistir player, ficha, sistema, edição e pacote em `campanha_meta`; adicionar migração versionada 2 → 3 sem apagar os dados existentes.
- Fase 2 — perícias: validar ids, níveis de 0 a 5, pré-requisitos e orçamento total do pacote; impedir que uma campanha inicie com uma ficha inválida. A decisão sobre a diferença mecânica entre 0 e 1 ponto continua pendente.
- Documentação: substituir estados históricos obsoletos do README e manter este changelog para registrar as entregas.
- Verificação: `./gradlew test :app:assembleDebug` e os testes do módulo de regras passaram com JDK 17 e Android SDK 35. A execução em aparelho/emulador e os testes instrumentados de migração Room continuam necessários.

## 2026-10-19 — fechamento code-first: motor, continuidade e cache

- Motor/regras: adicionada API para rolagens com vantagem/desvantagem, testes opostos e testes em grupo; `testes.txt` agora aceita a coluna final opcional `NORMAL`, `ADVANTAGE` ou `DISADVANTAGE`, propagada por `RulePackage` até o motor. As versões de `CampaignSession` salvam as rolagens no log persistente; rolagens compostas fazem rollback se uma especificação falhar no meio.
- Progressão: o pacote pode declarar `pontos_por_nivel`; o motor concede saldo ao subir de nível e valida aumentos de atributo/perícia contra os limites gravados na campanha. A aba Campanhas permite gastar um ponto por clique. O motor valida pré-requisitos de perícia, teto e saldo sem aplicar alterações parciais. O sistema próprio agora concede 1 ponto por nível.
- Continuidade: criada linha do tempo derivada dos eventos persistidos para descobertas, locais conhecidos, deslocamentos, XP/nível, condições do jogador e eventos de combate com participação do jogador. Segredos de NPC e alterações ocultas não são exibidos. Relógios aceitam `publicClue` opcional, revelada apenas quando o relógio completa, sem nome interno ou contagem.
- Interface: a aba Campanhas passou a mostrar a linha do tempo automática, separada das anotações manuais. A seção de evolução permite gastar pontos em atributos/perícias com rótulos TalkBack específicos. A tela Jogar agora mantém o assistente de primeiro uso até existir provedor, ficha disponível e campanha ativa.
- IA: a API oficial Anthropic recebe `cache_control: ephemeral` no prefixo de sistema por padrão; endpoints compatíveis não presumem suporte. O cache ainda precisa ser validado em rede real e pode ser desativado pela configuração.
- Uso/cache: a resposta Anthropic captura tokens lidos/criados no cache também via SSE; `UsageTracker` separa as contagens, permite estimar custos com tarifas de cache distintas e Config mostra as métricas. A confirmação de cache-hit real ainda depende de chamada de rede. A Config agora permite ativar/desativar o cache e persiste a escolha com as configurações do provedor. Também aceita preços por milhão para entrada/saída e tarifas de cache separadas, exibindo custo estimado na moeda informada.
- Testes: adicionados casos unitários para essas APIs e para evitar exposição de dados privados na linha do tempo. **Não foram executados**, conforme a etapa code-first.


## 2026-10-22 — auditoria incremental de árvores e maldições

- Híbridos: a penalidade social passou a contar somente as classes desbloqueadas pelo nível do personagem (1/10/20/30), e não todas as classes selecionadas antecipadamente.
- Motor: o comando de loadout agora rejeita combinações com mais de quatro classes; testes unitários cobrem desbloqueio por nível e limite de classes.
- Maldições: documentação corrigida para refletir os 100 registros aplicados atuais e separar catálogo/conceitos da Classe de Malditos.
- CI confirmado verde no commit `7c2aecb3145e768ffee372ba94d61045a64ac385` (testes JVM/Android e APK debug; E2E ignorado). As correções posteriores estão aguardando a própria execução de CI; não considerar o resultado anterior como validação desses novos commits.
- Pendências: auditoria ponta a ponta de todos os escopos/efeitos, persistência de maldições após salvar e reabrir campanha e validação de cada habilidade de rank 7.


- Motor de maldições: adicionados testes para resistência pendente/sucesso/falha, expiração após rodadas completas, remoção com motivo e reconstrução do estado pelo log de eventos. A validação CI desses testes novos ainda está pendente.
 

- Classe de Malditos: substituídos os 42 nomes genéricos das habilidades culminantes de rank 7 por nomes temáticos específicos das famílias/vertentes; adicionado teste contra regressão para placeholders.
 

- Classe de Malditos: além dos nomes próprios, as 42 culminâncias agora diferenciam mecânicas por família (multiataque, controle direcionado ou golpe culminante), e vertentes mágicas declaram vínculo com afinidade. Adicionados testes para esses contratos; balanceamento de jogo segue pendente.
 

- Motor: efeitos ativos direcionados de habilidades agora exigem combate ativo, participação de usuário/alvo na iniciativa e turno do usuário; teste de motor cobre as recusas e o replay.


- Auditoria de habilidades ofensivas: 42 habilidades iniciais de Classe de Malditos agora executam `POWER_STRIKE` real com efeito de dano tipado; o rank 7 físico do arqueiro deixou de exigir afinidade elemental. Testes de regressão passaram no workflow #243 (commit `5205b037ebd45ed71d633f40c0ce08ba3c7ecc2d`): testes JVM/Android e build do APK debug verdes; E2E ignorado.


## 2026-10-25 — delimitação élfica e ecossistema conectado de Aeltharyn

- Corrigido o escopo: o Reino das Florestas não é o lar das 50 raças. O núcleo passa a ser explicitamente élfico e inclui apenas povos/linhagens próximos por território, ecologia e história; povos de outros reinos aparecem apenas como visitantes, migrantes ou indivíduos com justificativa local.
- Refeita a matriz de representação heroica para 15 povos/linhagens relevantes, com herói, guardião e benfeitor distintos por linha e sem atribuir origem local automática a todo o catálogo.
- Acrescentados fluxos de recursos e dependências entre as dez cidades, corredores de viagem com estimativas, ciclos ecológicos, cadeias de consequências e relógios de campanha com estados iniciais.
- Registradas portas de conclusão explícitas. O reino das Montanhas continua bloqueado até auditoria de consistência, integração ao modelo existente e testes reais.
- Validação: atualização documental via GitHub; nenhum teste/build/CI foi executado nesta alteração editorial.


## 2026-10-25 — catálogo tipado de Aeltharyn no motor

- Adicionado `AeltharynWorld` no módulo `engine`, com IDs estáveis para as dez cidades, 16 povos/linhagens próximos aos elfos e 51 figuras; cada cidade e cada povo tem pelo menos um herói, guardião e benfeitor, além de rotas, dependências, problemas locais e sete relógios iniciais.
- O catálogo inclui validação estrutural para IDs duplicados, referências de cidade/povo, tríades por cidade, duração das rotas, conectividade com a capital e limites dos relógios. Foram adicionados testes unitários para esses contratos.
- Escopo: catálogo tipado disponível no código, mas ainda não carregado automaticamente ao iniciar uma campanha. Testes/build/CI desta alteração ainda não foram executados.


## 2026-10-25 — instalação de Aeltharyn na campanha

- `CampaignStarter.start` aceita um `worldId` explícito e, quando `kingdom.aeltharyn` é selecionado, instala o mapa de dez cidades, conexões, capital descoberta e sete relógios iniciais na mesma campanha.
- A instalação usa o lote atômico do motor; referências inválidas, IDs conflitantes ou instalação sobre mapa prévio são recusados. O estado é persistido no log de eventos e deve sobreviver à reabertura da campanha.
- Testes escritos para validação do catálogo, três funções por cidade e instalação/persistência. Ainda não executados; o CI não dispara automaticamente nesta branch pela configuração atual de branches.
- Pendências de implementação: ligar a seleção do mundo à interface de criação de campanha e ampliar o estado de mundo para agendas/relações de figuras; Aeltharyn segue como único reino em desenvolvimento.


## 2026-10-25 — agendas atuais para NPCs de Aeltharyn

- Os 37 NPCs vivos receberam objetivos atuais específicos e campos separados para agenda e pressão; os objetivos atuais deixam de reutilizar os feitos históricos como motivação presente.
- Adicionado teste unitário para exigir agenda e pressão não vazias e distintas dos campos históricos em todas as figuras vivas.
- Escopo mantido: Reino das Florestas, 10 cidades, 16 povos/linhagens próximos aos elfos, 51 figuras e sete relógios. `main` permanece intocada; nenhum outro reino foi iniciado.
- Testes e CI consolidados continuam pendentes e serão executados apenas ao final da revisão desta fase.
