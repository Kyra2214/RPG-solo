# Roadmap: RPG Solo → motor determinístico + mini LLM local

Data de criação: 2026-11-26. Base: auditoria arquitetural (leitura estática do zip `RPG-solo-main`).
Status: **execução autônoma em andamento (Prompt Mestre 3.0). Testes e compilação só na validação final.**
Progresso geral: 42 de 42 submódulos implementados em código (≈99%: restam pendências registradas, ver `PENDENCIAS_VALIDACAO_FINAL_MOTOR_LOCAL.md`); divisão em módulos no §8; ver §7 e `docs/RESUME_SESSION.md`.

Legenda: [C] confirmado no código · [P] pendente de investigação · [E] estimativa a medir em aparelho.

## 1. Decisões já tomadas

| # | Decisão | Escolha |
|---|---------|---------|
| D1 | Provedores de API (OpenRouter, Groq, Anthropic) | **Mantidos como opção premium, desligada por padrão.** Nenhum deles é exigido para jogar. |
| D2 | Modelo local padrão | **Qwen2.5-1.5B-Instruct, Q4_K_M** (1,54B de parâmetros totais, um pouco acima do teto de 1,5B). Llama 3.2 1B fica como alternativa a comparar na bateria de testes da Fase 5. |
| D3 | Runtime de inferência | llama.cpp via JNI, em novo módulo `:llm-local`. |
| D4 | Princípio | **O motor decide, a LLM escreve.** A LLM nunca rola dados, não recebe a ficha numérica completa e só devolve prosa e intenções de baixo risco de uma lista fechada. |
| D5 | Ordem de degradação por jogada | (1) narrador externo, se o jogador o ativou e há rede e cota; (2) LLM local; (3) `TemplateNarrator` determinístico. Nunca há turno perdido. |

## 2. Problemas a resolver (da auditoria)

| ID | Problema | Onde [C] |
|----|----------|----------|
| A1 | Chave de API obrigatória para abrir o jogo | `AppModel.applySettings` (`require(apiKey.isNotBlank())`, ~l.2286); `setupStatus().providerReady` (~l.2342) |
| A2 | Endpoint só aceita `https://` | `ai/.../ProviderConfig.kt` l.16; `AppModel` ~l.2356 |
| A3 | Sonda de modelos gratuitos gasta cota (`FREE_CHAIN_SIZE = Int.MAX_VALUE`) | `AppModel` l.76 e ~l.2469 |
| A4 | Busca automática na abertura e após falha geral | `AppModel.startup()` ~l.3867; `onAllFailed` ~l.2299; ~l.2428 |
| A5 | Sem narrador quando todas as APIs falham (turno falha e faz rollback) | `FallbackProvider`, `GameLoop` |
| A6 | 2 chamadas de IA por jogada (`IntentClassifier` + narração) | `ai/` |
| A7 | Prosa narrada não persistida; retomada depende de IA | `GameLoop.narrations`, `PlayController.lines` |
| A8 | Prompt fixo ≈ 4,5 mil tokens, inviável para 1,5B | `MasterPrompt`, `ProposalSchema` |
| A9 | `instantiateCity` sem chamador (ponte Mythralis → campanha desligada) | `AppModel` |
| A10 | NPCs da cena escolhidos por papel e ordem alfabética, não por relevância | `InstanciacaoCena` |

## 3. Arquitetura-alvo (resumo)

```
UI (Compose)
 └─ PlayController ── GameLoop ── TurnRunner ──(valida e aplica)── CampaignSession (engine)
                         │
                   NarratorPort (novo, interface em :ai)
       ┌─────────────────┼──────────────────────┐
 LocalNarrator (novo)   ApiNarrator (existente)   TemplateNarrator (novo, sem LLM)
   │
 SceneContextBuilder ── LocalLlmProvider : AiProvider ── :llm-local (JNI, llama.cpp)
   │
 WorldEngine (:world)      CampaignMemory (:engine + :data)
```

Preservado sem mudar contrato: `engine`, `rules`, `world` (molde Mythralis imutável), `GameLoop`/`TurnRunner`/`ProposalParser`, `AiProvider`, `cancellableIo`, log de eventos + snapshots + migrações Room.

## 4. Fases

Regra geral: cada fase termina compilando, com testes existentes verdes e novos testes adicionados. Uma fase por branch/PR. Nada de "grande explosão".

### Fase 0: Linha de base
**Objetivo:** saber exatamente o que está verde antes de mexer.
- Rodar build, KtLint e a suíte completa no commit-base; registrar resultado em `docs/BASELINE_2026-11-26.md`.
- Gerar/validar o esquema Room 13 (`13.json`), pendente segundo o README [P].
- Congelar a lista de testes que já falham, se houver.
**Pronto quando:** baseline documentado e reproduzível.

### Fase 1: Independência de API (resolve A1, A2, A3, A4)
- `ProviderKind.LOCAL` (e `TEMPLATE`) em `ProviderFactory.kt`; `applySettings` deixa de exigir `apiKey` para eles.
- `providerReady` passa a significar "existe narrador utilizável".
- Remover a busca automática de modelos de `startup()` e de `onAllFailed`; a sonda só roda por toque do jogador, com `maxProbes` pequeno e passando pelo `RateLimitedProvider`.
- Providers externos continuam existindo, mas o app inicia com narrador local/template por padrão.
- Manter `https://` obrigatório para provedores externos (produção). Aceitar `http://127.0.0.1` apenas em build debug, para llama-server em desenvolvimento (A2).
- Testes: abrir app sem chave; sem rede; nenhuma chamada HTTP na inicialização (transporte falso que falha se chamado).
**Pronto quando:** app abre, cria campanha e joga um turno com a API desativada e `INTERNET` indisponível.

### Fase 2: `NarratorPort` + `TemplateNarrator` (resolve A5)
- Interface `NarratorPort` em `:ai`; `ApiNarrator` encapsula o caminho atual.
- `TemplateNarrator`: frases-modelo preenchidas com nomes, lugar e resultado do teste; devolve propostas vazias.
- `NarratorRouter` aplica a ordem de degradação D5 por jogada.
- Falha de um narrador não derruba mais o turno: passa ao próximo.
**Pronto quando:** derrubar a API no meio do jogo não para a campanha.

### Fase 3: Protocolo Narrador-Lite (resolve A6, A8)
- `MasterPromptLite` (system ≈ 250–300 tokens) e esquema de saída enxuto: `{ "narracao": "...", "intencoes": [...] }`.
- Lista fechada de intenções: `note_memory`, `record_fact`, `new_place`, `new_npc`, `offer_quest`, `relation_hint`, `make_promise`, `keep_promise`.
- Fora da lista (só o motor decide): `damage`, `heal`, `spend_resource`, `add_item`, `consume_item`, `gain_xp`, `revive`, `add_condition`, `issue_wanted`, `transfer_relic`, `advance_legend`, `change_fame`, `create_clock`.
- `LocalProposalAdapter` converte para o JSON que o `ProposalParser` já entende, mantendo `CanonGuard` e a validação em lote atômico com rollback.
- `IntentClassifier` por regras (`LocalActions`, `CheckMenu`); chamada de LLM só se ambíguo. Alvo: **1 chamada por jogada**.
- Testes: `ScriptedProvider` que devolve saídas fixas do Narrador-Lite; reaproveitar os 255 testes do módulo `ai` onde aplicável.
**Pronto quando:** uma jogada completa roda ponta a ponta com provedor scriptado, com propostas inválidas recusadas pelo motor.

### Fase 4: Mundo e memória de campanha (resolve A7, A9, A10)
- Ligar `instantiateCity` ao fluxo de viagem (`moveToPlace`).
- `SceneQuery`: pacote de cena ≈ 350 tokens; NPCs por pontuação de relevância (papel × lugar, relação com o jogador, eventos ativos) em vez de ordem alfabética.
- Lugares dinâmicos (taverna, hospedaria, loja) criados como `Place` da campanha, sem alterar o molde.
- **Diário de cenas** persistido (nova tabela Room, migração 13→14 com backup prévio e teste de migração).
- Índices por NPC/lugar/promessa e `ResumeBriefing` montado sem IA; `ChapterSummarizer` ganha caminho extrativo local.
**Pronto quando:** fechar e reabrir o app retoma a campanha com contexto, sem nenhuma chamada de IA.

### Fase 5: Módulo `:llm-local` (llama.cpp / JNI)
- Novo módulo Android com NDK/CMake; llama.cpp com versão e hash fixados.
- `LocalLlmProvider : AiProvider`: `complete`/`stream`, thread própria, cancelável (mesmo contrato do `cancellableIo`), carregar/descarregar sob demanda, reaproveitamento do prefixo fixo no KV cache.
- Decodificação com gramática JSON (GBNF) [P: confirmar suporte na versão fixada].
- Download/importação do GGUF (Qwen2.5-1.5B Q4_K_M) com verificação de SHA-256 e armazenamento fora do APK; tela de gerenciamento do modelo.
- Bateria comparativa Qwen2.5-1.5B × Llama 3.2 1B: taxa de JSON válido, aderência à lista de intenções, respeito ao cânone, qualidade em PT-BR, latência e memória em aparelhos de referência [E].
**Pronto quando:** turno real com o modelo no aparelho, em modo avião, dentro dos limites de tempo e memória definidos na bateria.

### Fase 6: Endurecimento e premium opcional
- Narrador externo como opção premium na UI, desligada por padrão, com aviso de uso de rede e cota.
- Limites reais de requisições externas; nenhuma chamada automática.
- Testes E2E em emulador e aparelho; orçamento de tokens revisado (mundo/memória) com tokenizer real, não ≈4 caracteres/token.
- Atualizar README, CHANGELOG e docs.

## 5. Riscos

| Risco | Mitigação |
|-------|-----------|
| 1,5B gera JSON ruim ou ignora cânone | Gramática JSON, lista fechada de intenções, validação pelo motor, `TemplateNarrator` como rede de segurança |
| Qwen2.5-1.5B (1,54B) acima do teto literal | Decisão consciente (D2); comparar com Llama 3.2 1B na Fase 5 |
| Latência/memória em aparelhos modestos [E] | Q4_K_M, carregar sob demanda, saída ≤ ≈260 tokens, medir em aparelhos de referência |
| `AppModel.kt` (3,9 mil linhas) concentra a orquestração | Novas peças entram por interfaces pequenas (`NarratorPort`), não por mais código no `AppModel` |
| Migração de banco | Backup antes de migrar (`backupBeforeMigration`), teste de migração, esquema 13 gerado e versionado |
| NDK/CMake e tamanho do APK/modelo | Modelo baixado fora do APK; ABIs limitadas ao necessário |
| Suíte não confirmada verde | Fase 0 |

## 6. Fora de escopo (por ora)

- Reescrever `engine`, `rules` ou o simulador `world`.
- Fine-tuning do modelo.
- Voz, imagens ou multijogador.

## 7. Registro de progresso

Percentual por submódulo concluído (ver §8): **42 de 42 submódulos em código, ≈99%** (5.1.2 em CHECKPOINT_040; pendentes: hash/tamanho/URL oficiais do Qwen em `ModelCatalog` e toda a validação).

| Fase | Status | Observações |
|------|--------|-------------|
| 0 Linha de base | ⏭ transferida para a validação final | Exige build/testes, proibidos até o fim da implementação |
| 1 Independência de API | ✅ concluída em código (CHECKPOINT_002) | Módulos 1.1 a 1.3 (6 submódulos). Fica para a validação final: critério "joga um turno offline" (depende das Fases 2 e 5) |
| 2 NarratorPort + TemplateNarrator | ✅ concluída em código (CHECKPOINT_009) | Módulos 2.1 a 2.3. Fica para a validação final: critério "derrubar a API no meio do jogo não para a campanha" |
| 3 Narrador-Lite | ✅ concluída em código (CHECKPOINT_017) | Módulos 3.1 a 3.4 (8 submódulos). Fica para a validação final: executar os testes novos e o critério "jogada completa com provedor scriptado" |
| 4 Mundo e memória | ✅ concluída em código (CHECKPOINT_025); histórico: (4.1.1 em CHECKPOINT_018; 4.1.2 em CHECKPOINT_019; 4.2.1 em CHECKPOINT_020; 4.2.2 em CHECKPOINT_021; 4.3.1 em CHECKPOINT_022; 4.3.2 em CHECKPOINT_023; 4.4.1 em CHECKPOINT_024; 4.4.2 em CHECKPOINT_025) | Módulos 4.1 a 4.4 |
| 5 `:llm-local` | ✅ concluída em código (5.1.2 fechada em CHECKPOINT_040: `llm_bridge.cpp` v2 com `nativeLoad/Free/CountTokens/Generate` contra o `llama.h` da tag b9999 — KV cache com prefixo comum reaproveitado, gramática GBNF, temperatura/gulosa, UTF-8 em fronteira; `NativeBridge` v2, `NativeLlamaEngine` (`UnloadableEngine` + `TokenizingEngine`), `StopFilter`, `NativeLlamaEngineTest`; `LLAMA_CPP_PIN.txt` preenchido (tag b9999, commit 47c78692…, tree_sha256), `tools/obter_llama_cpp.sh`; `AppModel` passa `NativeLlamaEngine.openerIfAvailable()`; o llama.cpp não vai no ZIP) — histórico: (5.1.1 em CHECKPOINT_026; 5.1.2 parcial em CHECKPOINT_027; 5.2.1 em CHECKPOINT_028; 5.2.2 em CHECKPOINT_029; 5.3.1 em CHECKPOINT_030; 5.3.2 em CHECKPOINT_031; 5.4.1 em CHECKPOINT_032; 5.4.2 em CHECKPOINT_033) | Módulos 5.1 a 5.4. Fase 5 concluída em código, exceto a 5.1.2 (parcial) |
| 6 Endurecimento e premium | ✅ concluída em código (6.3.2 em CHECKPOINT_039); histórico:  (6.1.1 em CHECKPOINT_034; 6.1.2 em CHECKPOINT_035; 6.2.1 em CHECKPOINT_036; 6.2.2 em CHECKPOINT_037; 6.3.1 em CHECKPOINT_038) | Módulos 6.1 a 6.3. 6.1.1: narrador externo desligado por padrão; só liga depois de aviso de rede e cota confirmado (`ExternalNarratorDisclosure.kt`, `ExternalNarratorConsent`, `StoredProviderSettings.externalConsentAt`, `AppModel.activateExternalNarrator`, diálogo em `ConfigScreen`); teste `ExternalNarratorDisclosureTest` (escrito, não executado). 6.1.2: teto diário de requisições externas (padrão 150, escolhas 50 a 600, limite 10 a 2000), contado a cada tentativa de rede e persistido: `ExternalRequestBudget.kt` (`ExternalRequestBudget`, `ExternalBudgetProvider`), `AiError.QuotaReached`, `ProviderFactory` (`budget`), `AppModel.externalBudgetStatus/setExternalDailyLimit`, cartão na aba Config; auditoria: só botões (Buscar modelos, Testar conexão) e jogadas chamam a rede, sem chamada automática; corrigido `external = false` herdado do modo gratuito; teste `ExternalRequestBudgetTest` (escrito, não executado). 6.2.1: contagem de tokens do modelo local: `TokenCounter` e `TokenEstimator.localCounter/estimateLocal` (`:ai`), `TokenCalibration` (razão caracteres/token aprendida de `GenResult.promptTokens`), `TokenizingEngine` (contagem exata pelo vocabulário), `OnDemandEngine.countTokens` (nunca carrega o modelo só para contar), registro em `LocalLlm`; `MasterPromptLite.estimatedTokens` já usa o contador local; teste `TokenCountingTest` (escrito, não executado). **Parcial**: a contagem exata depende da tokenização do llama.cpp na ponte JNI (5.1.2); até lá vale a calibração e, antes da primeira geração, ≈4 caracteres/token. 6.2.2: orçamento de contexto revisto: `ContextInput.lite` (sistema do `MasterPromptLite` e contador local), `MasterPromptLite.CONTEXT_TOKENS` = 1500, `EXTERNAL_CONTEXT_TOKENS` = 2000, `PlayInput.budgetTokens` passa a `Int?` (null = padrão do narrador da vez, `GameLoop.defaultBudget`); **correção**: o padrão antigo (2000 no total) era menor que o prompt de sistema (≈4,5 mil), então nenhuma seção opcional (cenas recentes, resumos, fontes, mundo) cabia; teste `ContextBudgetLiteTest` (escrito, não executado). 6.3.1: testes E2E escritos (`app/src/androidTest/.../e2e/ExternalNarratorConsentE2eTest.kt`: externo desligado por padrão, aviso de rede com Cancelar e confirmação, volta ao local, limite diário trocável, nenhuma chamada de rede no fluxo; `LocalNarratorOfflineE2eTest.kt`: app navega e mostra a seção do modelo local com transporte proibido; `confirmExternalNarratorNotice` em `AiTestSupport.kt`; `FakeAiConfigTest` e `FakeAiPlayTest` ajustados ao aviso da 6.1.1), não executados. 6.3.2: README, CHANGELOG e docs atualizados; novo `docs/PENDENCIAS_VALIDACAO_FINAL_MOTOR_LOCAL.md`. Nenhum submódulo executável resta; falta só a 5.1.2 (bloqueada) |

## 8. Divisão em módulos e submódulos

Regra de trabalho: cada fase é dividida em módulos e cada módulo em dois submódulos (`N.M.1` e `N.M.2`). Um submódulo por vez, na ordem abaixo, e o ZIP completo do projeto é entregue ao fim de cada submódulo. Compilação e testes só na validação final: os testes de cada submódulo são escritos, não executados.

Total: 5 fases restantes · 18 módulos · 36 submódulos (mais os 6 da Fase 1 já feitos = 42).

### Fase 1: Independência de API (✅ concluída em código)
| Módulo | Submódulo .1 | Submódulo .2 |
|--------|--------------|--------------|
| 1.1 Narrador local sem chave | ✅ `ProviderKind.LOCAL` e `LocalProviderSlot` | ✅ `applySettings` aceita LOCAL sem chave; abertura cai no local |
| 1.2 Fim das chamadas automáticas | ✅ remover busca de modelos na abertura e após falha geral | ✅ sonda limitada (6 modelos / 12 chamadas) |
| 1.3 Escolha do jogador | ✅ `allowLoopbackHttp` só em debug (`BuildConfig`) | ✅ `useExternal` persistido e botão "Usar narrador local" |

### Fase 2: `NarratorPort` + `TemplateNarrator` (A5)
| Módulo | Submódulo .1 | Submódulo .2 |
|--------|--------------|--------------|
| 2.1 Contrato e narrador de API | ✅ `NarratorPort` e tipos de pedido/resposta em `:ai` | ✅ `ApiNarrator` encapsulando o caminho atual, sem mudar comportamento |
| 2.2 TemplateNarrator | ✅ banco de frases-modelo e seleção por resultado do teste, lugar e NPC | ✅ `TemplateNarrator` determinístico (semente do turno), propostas vazias |
| 2.3 NarratorRouter | ✅ `NarratorRouter` com a ordem D5 e política de falha por narrador | ✅ ligação ao `GameLoop`/`PlayController` por interface pequena e indicador do narrador ativo |

### Fase 3: Protocolo Narrador-Lite (A6, A8)
| Módulo | Submódulo .1 | Submódulo .2 |
|--------|--------------|--------------|
| 3.1 Protocolo | ✅ `MasterPromptLite` (regras ≈ 125 tokens) | ✅ esquema `{narracao, intencoes}` e lista fechada de intenções (permitidas × só do motor): `LiteIntents.kt` |
| 3.2 Adaptador | ✅ `LocalProposalAdapter` (intenções → JSON do `ProposalParser`): `LocalProposalAdapter.kt` | ✅ `CanonGuard` sobre as intenções, política de recusa e `LiteProposalProvider` (lote atômico com rollback do `TurnRunner`): `LiteGuard.kt` |
| 3.3 Classificador por regras | ✅ `RuleIntentClassifier` por regras (`LocalActions`, `CheckMenu.options`): `RuleIntentClassifier.kt` | ✅ chamada de LLM só se ambíguo; alvo de 1 chamada por jogada: `HybridIntentClassifier.kt`, ligado ao `AppModel.checkFor` |
| 3.4 Provedor scriptado | ✅ `ScriptedProvider` e jogada ponta a ponta: `LiteProposalProvider(litePrompt)` e `LiteEndToEndTest` | ✅ reaproveitar testes do `ai` e casos de proposta inválida: `LiteInvalidProposalsTest` |

### Fase 4: Mundo e memória de campanha (A7, A9, A10)
| Módulo | Submódulo .1 | Submódulo .2 |
|--------|--------------|--------------|
| 4.1 Viagem e lugares | ✅ ligar `instantiateCity` a `moveToPlace`: `AppModel.moveToPlace` + `InstanciacaoCena.ehCidade`, teste `ViagemCidadeTest` | ✅ lugares dinâmicos (taverna, hospedaria, loja) como `Place` da campanha: `LugaresDinamicos.kt`, `AppModel.ensureVenue`, teste `LugaresDinamicosTest` |
| 4.2 SceneQuery | ✅ pacote de cena ≈ 350 tokens: `SceneQuery.kt`, teste `SceneQueryTest` | ✅ NPCs por pontuação de relevância (papel × lugar, relação, eventos ativos): `NpcRelevance.kt`, teste `NpcRelevanceTest` |
| 4.3 Diário de cenas | ✅ tabela Room e migração 13→14 com backup prévio: `DiarioCenaRow`, `DiarioCenaDao`, `Migration(13, 14)`, `VERSION = 14` | ✅ gravação a cada turno e teste de migração: `SceneJournal`, `PlayController(journal)`, `DiarioCenasRoom`, `RoomEventStore.appendScene/replaceLastScene/removeLastScene`; testes `SceneJournalTest` e, em `RpgDatabaseMigrationTest`, `migracao13Para14...` e `diarioDeCenas_...` |
| 4.4 Retomada sem IA | ✅ índices por NPC, lugar e promessa a partir do diário e do log: `CampaignIndex.kt`, teste `CampaignIndexTest` | ✅ `ResumeBriefing.buildLocal` sem IA e `ChapterSummarizer` extrativo: `ResumeBriefing.kt`, `ExtractiveText.kt`, `ChapterSummarizer.kt` (`closeExtractive`, `closeWithFallback`), ligados ao `AppModel`; teste `ResumeLocalTest` |

### Fase 5: Módulo `:llm-local` (llama.cpp / JNI)
| Módulo | Submódulo .1 | Submódulo .2 |
|--------|--------------|--------------|
| 5.1 Base nativa | ✅ módulo `:llm-local` com NDK/CMake e ABIs limitadas (`arm64-v8a`, `x86_64`): `llm-local/`, `NativeBridge.kt`, `llm_bridge.cpp`, teste `LlmAbisTest` | ✅ (CHECKPOINT_040) llama.cpp com versão e hash fixados e ponte JNI. Histórico da parcial anterior: Feito: `LLAMA_CPP_PIN.txt`, `tools/verificar_llama_cpp.sh`, integração CMake condicional (falha se o pin estiver PENDENTE). Pendente: baixar o llama.cpp, preencher tag/commit/SHA-256 e escrever as chamadas JNI contra a API da versão fixada |
| 5.2 LocalLlmProvider | ✅ `complete`/`stream` em thread própria, cancelável: `LocalLlmProvider.kt`, `LlamaEngine.kt`, `PromptTemplate.kt` (ChatML), teste `LocalLlmProviderTest`; o motor real (JNI) depende da 5.1.2 | ✅ carregar/descarregar sob demanda, prefixo fixo reaproveitável no KV cache, registro no `LocalProviderSlot`: `OnDemandEngine.kt`, `LocalLlm.kt`, `GenParams.reusablePrefix`, `PromptTemplate.renderPrefix`, teste `OnDemandTest`; o reaproveitamento real do KV cache depende do motor JNI (5.1.2) |
| 5.3 Modelo GGUF | ✅ download/importação com SHA-256, fora do APK: `ModelStore.kt`, `ModelInstaller.kt`, `ModelCatalog.kt`, teste `ModelInstallerTest` (hash e tamanho oficiais do Qwen ainda `PENDENTE`) | ✅ tela de gerenciamento do modelo: `ModelManager.kt` (estados do cartão, operação única, cancelamento, remoção, religação do narrador), `ModeloLocalSection.kt` na aba Config, `AppModel` (`localModelCards`, `importLocalModel`, `downloadLocalModel`, `removeLocalModel`, `trimLocalModel`), `MainActivity.onTrimMemory`; teste `ModelManagerTest`. Sem motor JNI (5.1.2) o modelo fica guardado e nada é registrado |
| 5.4 Gramática e bateria | ✅ decodificação com gramática JSON (GBNF): `Gbnf.kt` (leitor e verificador), `LiteGrammar.kt` (`JsonGrammar.ANY_OBJECT`, `LiteGrammar`), `AiRequest.grammar`, `GenParams.grammar`, encaminhamento em `LocalLlmProvider`, `LiteProposalProvider.adapt` pede a gramática Lite; testes `GbnfTest`, `LiteGrammarTest`, `LocalLlmProviderTest`. A aplicação no llama.cpp (JNI) depende da 5.1.2 | ✅ bateria Qwen2.5-1.5B × Llama 3.2 1B: harness e relatório em `dev.rpgsolo.llm.bench` (`BenchRunner`, `BenchScenarios` com 20 cenários, `BenchScoring`, `BenchSummaries`, `BenchReport`, `MemoryProbe`) e `Llama32Template`; protocolo em `docs/relatorios/BATERIA_LLM_LOCAL.md`; testes `BenchScoringTest`, `BenchRunnerTest`, `BenchReportTest`. **Nenhuma medição feita**: depende do motor JNI (5.1.2) e do aparelho, na validação final |

### Fase 6: Endurecimento e premium opcional
| Módulo | Submódulo .1 | Submódulo .2 |
|--------|--------------|--------------|
| 6.1 Premium opcional | ✅ narrador externo na UI, desligado por padrão, com aviso de rede e cota | ✅ limites reais de requisições; nenhuma chamada automática |
| 6.2 Orçamento de tokens | ✅ tokenizer real no `:llm-local` (contrato, calibração, registro e, desde a 5.1.2, `NativeLlamaEngine.countTokens` pelo vocabulário) | ✅ revisão do orçamento de mundo e memória |
| 6.3 Fechamento | ✅ testes E2E (escritos, não executados) | ✅ README, CHANGELOG e docs; pendências finais consolidadas |

### Dependências e ordem
- 2.3 antes de 5.2: o provedor local só entra pelo `NarratorRouter`.
- 3.1 e 3.2 antes de 5.4: a bateria mede o protocolo Narrador-Lite.
- 4.3 depende do esquema Room 13 existir (pendência da Fase 0); se não existir na validação, a migração vira 12→13.
- A Fase 4 não depende da Fase 3 e pode trocar de lugar com ela, se preferir.
- Validação final (Fase 0, build, KtLint, suíte, esquema Room, E2E) fecha o roadmap.
