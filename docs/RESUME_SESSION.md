# RESUME_SESSION: motor local + mini LLM

Última atualização: 2026-11-27 (PF-07.1.2 concluído em código; publicação individual deste submódulo, sem ZIP). O ZIP original não continha `.git`; o projeto está atualmente versionado em `Kyra2214/RPG-solo`.

## Perfil do personagem (plano `PLANO_PERFIL_DO_PERSONAGEM.md`)
- PF-00 a PF-02 concluídos, PF-03 parcial, PF-04, PF-05 e PF-06 concluídos (26/11/2026, CHECKPOINT_050; nada compilado nem executado). PF-07.1.1 e PF-07.1.2 concluídos em código; testes e validação foram adiados para o encerramento do roadmap. Próximo: PF-07.2.1. Arquivos do PF-06: `app/.../ui/CharacterCreationCatalog.kt` (`originLabel`), `AppModel.kt` (`selectedCatalogBonuses` usa o rótulo), teste `app/src/test/.../CoberturaEscoposTest.kt`. Arquivos do PF-05: `ai/.../PerfilOpcoes.kt` (novo), `OpeningScene.kt` (`SceneOptions.forScene(perfil)`), `PerfilNarrador.kt` (`botaoDaCena`), `GameLoop.kt` (ação da cena e escopos no menu), `PlayController.kt` (`engineOptions`), teste `PerfilOpcoesTest`. Arquivos do PF-04: `ai/.../PerfilNarrador.kt` (novo), `Master.kt` (`ContextInput.perfil`), `GameLoop.kt` (`PlayInput.perfil`, formatação por narrador), `OpeningScene.kt` (`rewritePrompt(draft, perfil)`), `PlayController.kt` (`perfil = ...` em `openScene`, `submit`, `rollPending`), teste `PerfilNarradorTest`. Pendências do PF-03 no `PLANO_PERFIL_DO_PERSONAGEM.md`. Arquivos do PF-02: `rules/.../perfil-editorial.json`, `tools/gerar_perfil_editorial.py`, `app/.../ui/PerfilEditorial.kt`, `PerfilDoCatalogo.kt`, `PerfilPersonagem.kt` (`cenarios`, `botoes`), testes `PerfilEditorialTest`, `PerfilDoCatalogoTest`, `PerfilPersonagemTest`. Antes: Arquivos do PF-01: `ai/.../PerfilPersonagem.kt`, `app/.../ui/PerfilDoCatalogo.kt`, `PlayController.kt` (`perfil`, `perfilAtual()`), `AppModel.kt` (`perfilPersonagem()`), testes `PerfilPersonagemTest` e `PerfilDoCatalogoTest`. Pendência: CI verde e conferência em aparelho. Decisão do autor aberta: quem escreve a tabela do PF-02 (proposta: primeiro lote por mim, revisão do autor).

## Perfil do personagem — execução ativa
- Escopo atual: roadmap único `PLANO_RPG_SOLO.md` + anexo `PLANO_PERFIL_DO_PERSONAGEM.md`; PF-07.1.2 está pronto em código e deve ser commitado/pushado como submódulo independente antes de iniciar PF-07.2.1.
- PF-07.1.1: `NpcStructuredIdentity` e `NpcKnowledgeReference` opcionais no `NpcDossier`; valores ausentes permanecem vazios/privados. O motor só aceita referência a fato e local existentes e recusa valores malformados/duplicados. Eventos antigos dependem dos defaults do `Codec`; sem migração Room. Testes em `engine/src/test/.../NpcTest.kt` (escritos, não executados).
- PF-07.1.2: modelos/eventos e mapas event-sourced de mercados, vendedores, ofertas e serviços; mercado exige local existente, vendedor exige NPC e mercado existentes, oferta exige item presente em `EngineConfig` do pacote e estoque conhecido não negativo; serviço exige exatamente uma receita ou ação existente/suportada do pacote. `RulePackage.engineConfig()` injeta referências sem acoplar `engine` a `rules`; defaults vazios preservam estados/configurações antigas. Testes em `engine/src/test/.../TradeTest.kt` e `rules/src/test/.../TradePackageTest.kt` escritos, não executados.
- Ainda não implementado (próximos submódulos): preço, compra/venda, cobrança e baixa de estoque (PF-07.2.1); operação mecânica de serviços (PF-07.2.2); interações sociais (PF-07.3) e rumores (PF-07.4). Nenhum NPC, vendedor, oferta, estoque ou local é criado automaticamente.
- Pendências finais: executar os testes do engine/rules e a suíte completa, confirmar serialização/replay/exportação com dados antigos e validar IDs editoriais de origem/papel/profissão quando consumidos. **Por instrução do proprietário, nenhum teste, build, lint ou validação deve ser executado antes do encerramento integral do roadmap.** A auditoria geral de 75,2% permanece apenas como linha-base de 14/11/2026; não foi recalculada.
- PF-07: 2/8 submódulos em código. Próximo, após confirmar o push deste submódulo: PF-07.2.1.

## Estado
- Concluído em código: Fases 1 e 2 (Fase 2 em CHECKPOINT_009); Fase 3 em andamento (3.1.1 em CHECKPOINT_010; 3.1.2 em CHECKPOINT_011; 3.2.1 em CHECKPOINT_012; 3.2.2 em CHECKPOINT_013; 3.3.1 em CHECKPOINT_014; 3.3.2 em CHECKPOINT_015; 3.4.1 em CHECKPOINT_016; 3.4.2 em CHECKPOINT_017). Fase 3 concluída em código. Fase 4 em andamento (4.1.1 em CHECKPOINT_018; 4.1.2 em CHECKPOINT_019; 4.2.1 em CHECKPOINT_020; 4.2.2 em CHECKPOINT_021; 4.3.1 em CHECKPOINT_022; 4.3.2 em CHECKPOINT_023; 4.4.1 em CHECKPOINT_024; 4.4.2 em CHECKPOINT_025). Fase 4 concluída em código; Fase 5 em andamento (5.1.1 em CHECKPOINT_026; 5.1.2 parcial em CHECKPOINT_027; 5.2.1 em CHECKPOINT_028; 5.2.2 em CHECKPOINT_029; 5.3.1 em CHECKPOINT_030; 5.3.2 em CHECKPOINT_031; 5.4.1 em CHECKPOINT_032; 5.4.2 em CHECKPOINT_033). Fase 5 concluída em código, exceto a 5.1.2 (parcial). Fase 6 em andamento (6.1.1 em CHECKPOINT_034; 6.1.2 em CHECKPOINT_035; 6.2.1 em CHECKPOINT_036, parcial quanto à contagem exata, ver bloqueio 5.1.2; 6.2.2 em CHECKPOINT_037; 6.3.1 em CHECKPOINT_038; 6.3.2 em CHECKPOINT_039). Fase 6 concluída em código; 5.1.2 fechada em código em CHECKPOINT_040 (GitHub ficou acessível). Fase 0 transferida para a validação final.
- Percentual geral: ≈99% (42 de 42 submódulos; divisão em §8 de `ROADMAP_MOTOR_LOCAL_LLM.md`).
- Submódulo atual: nenhum aberto. **Submódulo atual: 5.1.2 parcialmente implementado (pendente: llama.cpp e JNI, ver bloqueio abaixo). 5.2.1, 5.2.2, 5.3.1, 5.3.2, 5.4.1 e 5.4.2 concluídos em código. 6.1.1, 6.1.2, 6.2.1, 6.2.2, 6.3.1 e 6.3.2 concluídos em código. Todos os submódulos estão implementados em código; **Submódulo atual: nenhum**. Próximo: validação final (precisa de Android SDK/NDK e Gradle) e pendências (`PENDENCIAS_VALIDACAO_FINAL_MOTOR_LOCAL.md`)**.
- Último ZIP: `RPG-solo-CHECKPOINT_050.zip` (anterior: `RPG-solo-CHECKPOINT_049.zip`).

## Arquivos modificados no último submódulo (5.1.2, retomado)
- `llm-local/src/main/cpp/llm_bridge.cpp` (v2), `CMakeLists.txt` (só a biblioteca; OpenMP desligado), `llm-local/src/main/kotlin/dev/rpgsolo/llm/NativeBridge.kt` (v2, `PieceSink`), `NativeLlamaEngine.kt`, `StopFilter.kt` (novos), `llm-local/src/test/.../NativeLlamaEngineTest.kt` (novo; escrito, não executado)
- `llm-local/third_party/LLAMA_CPP_PIN.txt` (tag b9999, commit `47c786924ad1ab7e91da2cdc72fcdb563780c2bd`, tree_sha256 `3087866515…7045b`), `tools/obter_llama_cpp.sh` (novo), `.gitignore`, `app/proguard-rules.pro`, `app/.../AppModel.kt`
- Suposições: n_ctx fixo 4096; threads = metade dos núcleos (2 a 6); CPU apenas; `GGML_OPENMP` desligado; o prefixo do KV cache é reaproveitado automaticamente na ponte (`reusablePrefix` não é necessário no nativo); o contrato foi escrito contra o `llama.h` da tag fixada e conferido só por uma checagem de sintaxe (g++ -fsyntax-only, com cabeçalhos do JDK e stubs do Android), feita fora do plano por engano da etapa code-first; o código nativo não foi compilado com o NDK nem executado.
- Pendências: rodar `tools/obter_llama_cpp.sh` antes do build para o app incluir o motor (sem a pasta compila só a ponte e a tela diz que o motor não está incluído); hash, tamanho e URL oficiais do Qwen em `ModelCatalog` continuam `null` (HuggingFace fora da lista de acesso da sessão); medições da bateria; E2E com modelo real.

## Arquivos do submódulo anterior (6.3.2)
- `README.md` (link do roadmap e das pendências), `docs/PENDENCIAS_VALIDACAO_FINAL_MOTOR_LOCAL.md` (novo), `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`. Sem código.

## Arquivos do submódulo anterior (6.3.1)
- `app/src/androidTest/java/dev/rpgsolo/e2e/ExternalNarratorConsentE2eTest.kt` e `LocalNarratorOfflineE2eTest.kt` (novos; escritos, não executados), `app/src/androidTest/java/dev/rpgsolo/ui/AiTestSupport.kt` (`confirmExternalNarratorNotice`), `FakeAiConfigTest.kt` e `FakeAiPlayTest.kt` (confirmam o aviso de rede após "Salvar e usar", que desde a 6.1.1 não liga o externo sozinho)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`
- Pendências para a validação final: compilar e executar esses E2E no emulador; o texto exato de rótulos (`Cancelar` pode coincidir com o botão do instalador de modelo, `onFirst`) e a estabilidade entre testes (o estado de provedor persiste no emulador; os testes partem do narrador local) não foram verificados. **Não coberto:** jogada completa offline com o narrador local, porque `newCampaignFlow()` exige papéis de IA (`roles`) e a interpretação de campanha usa o papel barato; sem motor local (5.1.2) não há como escrevê-la sem inventar comportamento. Registrado como pendência da validação final.

## Arquivos do submódulo anterior (6.2.2)
- `ai/.../Master.kt` (`ContextInput.lite`; `ContextAssembler` usa o sistema e o contador do modo lite), `GameLoop.kt` (`PlayInput.budgetTokens: Int?`, `EXTERNAL_CONTEXT_TOKENS`, `GameLoop.defaultBudget`, `lite` = narrador ativo é LOCAL), `MasterPromptLite.kt` (`CONTEXT_TOKENS`)
- `ai/src/test/.../ContextBudgetLiteTest.kt` (novo; escrito, não executado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`
- Suposições: 1500 e 2000 são propostas ajustáveis; o modo lite vale quando o narrador ativo no início da jogada é o local (se o externo cair e o local assumir, o pedido já montado é o do externo e só o prompt de sistema é trocado); seções "sempre" (ficha, menu, cena, contexto privado) nunca são cortadas, também no lite; `SceneQuery` (≈4 caracteres/token) e `ContextoMestre.ORCAMENTO_TOKENS` (600) ficam como estão.

## Arquivos do submódulo anterior (6.2.1)
- `ai/.../AiProvider.kt` (`TokenCounter`, `TokenEstimator.localCounter`, `estimateLocal`), `ai/.../MasterPromptLite.kt` (`estimatedTokens` usa `estimateLocal`)
- `llm-local/.../TokenCalibration.kt` (novo: `TokenCalibration`, `TokenizingEngine`), `OnDemandEngine.kt` (`calibration`, `countTokens`, `tokenizer`), `LocalLlm.kt` (registra e remove o contador)
- `llm-local/src/test/.../TokenCountingTest.kt` (novo; escrito, não executado)
- `README.md` (sem mudança), `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`
- Pendente (liga à 5.1.2): implementar `TokenizingEngine` no motor JNI com a tokenização do llama.cpp da versão fixada; sem isso só há calibração. Os orçamentos de `Master.kt` e `SceneQuery.kt` ainda usam ≈4 caracteres/token: é a 6.2.2.

## Arquivos do submódulo anterior (6.1.2)
- `ai/src/main/kotlin/dev/rpgsolo/ai/ExternalRequestBudget.kt` (novo: `ExternalRequestBudget`, `ExternalBudgetProvider`), `AiProvider.kt` (`AiError.QuotaReached`), `ProviderFactory.kt` (parâmetro `budget` em `build`, `buildFreeFallback`, `buildRoles`; `buildFreeFallback` deixa de marcar `external = false`)
- `ai/src/test/kotlin/dev/rpgsolo/ai/ExternalRequestBudgetTest.kt` (novo; escrito, não executado)
- `app/.../ui/SecureSettings.kt` (`BudgetState`, `loadBudget`, `saveBudget`; `clear` preserva o teto), `AppModel.kt` (`externalBudget`, `externalBudgetStatus`, `setExternalDailyLimit`, `budget` nas duas montagens de provedor), `ConfigScreen.kt` (cartão do limite diário), `res/values/strings.xml` (`config_external_budget_*`)
- `README.md`, `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`
- Suposições: padrão 150/dia é proposta (o app não conhece a cota real do provedor); dia no fuso do aparelho; Buscar modelos e Testar conexão (toque do jogador) não entram na contagem; consulta ao modelo local não conta.

## Arquivos do submódulo anterior (6.1.1)
- `ai/src/main/kotlin/dev/rpgsolo/ai/ExternalNarratorDisclosure.kt` (novo: `ExternalNarratorDisclosure.of/hostOf`, `ExternalNarratorConsent.mayActivate`), `ai/src/test/kotlin/dev/rpgsolo/ai/ExternalNarratorDisclosureTest.kt` (novo; escrito, não executado)
- `app/.../ui/SecureSettings.kt` (`StoredProviderSettings.externalConsentAt`; chave `external_consent_at`; quem já usava o externo antes fica com consentimento legado = 1), `AppModel.kt` (`applySettings(..., acknowledgedNetworkNotice)` guarda a configuração mas só ativa com consentimento; `externalNarratorActive`, `externalNarratorDisclosure`, `activateExternalNarrator`; `useLocalNarrator` zera o consentimento; `startup` só reaplica o externo com consentimento), `ConfigScreen.kt` (diálogo de aviso de rede e cota, botão "Ativar narrador externo…", `saveNow`), `res/values/strings.xml` (`config_external_*`)
- `README.md`, `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`
- Suposições: o aviso reaparece a cada nova ativação (voltar ao local retira o consentimento); salvar a chave, buscar modelos gratuitos e testar a conexão não ligam o externo; o aviso não cita números de cota do provedor (não há fonte local confiável); a cota por requisição (limites reais) é a 6.1.2.

## Arquivos do submódulo anterior (5.4.2)
- `llm-local/src/main/kotlin/dev/rpgsolo/llm/bench/` (novos): `BenchModel.kt` (`BenchModel`, `BenchModels`), `BenchScenario.kt` (`BenchCategory`, `BenchOutcome`, `BenchCanon`, `BenchCanonGuard`, `BenchScenario`), `BenchScenarios.kt` (`STANDARD`, 20 cenários, `VERSION = 1`), `BenchScoring.kt` (`RunScore`, `PtBrScore`, `BenchScoring.score`), `BenchRunner.kt` (`BenchRunner`, `BenchEngineProvider`, `MemoryProbe`, `ProcMemoryProbe`, `BenchEnvironment`, `BenchRun`, `BenchModelInfo`, `BenchResults`), `BenchSummary.kt` (`BenchLimits`, `ModelSummary`, `BenchSummaries`), `BenchReport.kt` (`markdown`, `toJson`, `fromJson`)
- `llm-local/src/main/kotlin/dev/rpgsolo/llm/PromptTemplate.kt` (`Llama32Template`), `llm-local/build.gradle.kts` (`implementation(libs.kotlinx.serialization.json)`)
- `llm-local/src/test/kotlin/dev/rpgsolo/llm/bench/`: `BenchTestSupport.kt`, `BenchScoringTest.kt`, `BenchRunnerTest.kt`, `BenchReportTest.kt` (novos; escritos, não executados)
- `docs/relatorios/BATERIA_LLM_LOCAL.md` (novo: protocolo, limites, suposições; **sem nenhum resultado medido**), `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`, `README.md`

## Arquivos do submódulo anterior (5.4.1)
- `ai/src/main/kotlin/dev/rpgsolo/ai/Gbnf.kt` (novo: leitor e verificador GBNF, `parse`, `problems`, `matches`), `LiteGrammar.kt` (novo: `JsonGrammar.ANY_OBJECT`, `LiteGrammar.build/GBNF`), `AiProvider.kt` (`AiRequest.grammar`, último parâmetro), `LiteGuard.kt` (`LiteProposalProvider.adapt` define `grammar = LiteGrammar.GBNF`)
- `llm-local/src/main/kotlin/dev/rpgsolo/llm/LlamaEngine.kt` (`GenParams.grammar`, entre `jsonMode` e `stop`), `LocalLlmProvider.kt` (`grammar = request.grammar ?: ANY_OBJECT se jsonMode`)
- `ai/src/test/kotlin/dev/rpgsolo/ai/GbnfTest.kt`, `LiteGrammarTest.kt` (novos), `llm-local/src/test/kotlin/dev/rpgsolo/llm/LocalLlmProviderTest.kt` (3 testes novos); escritos, não executados
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (5.3.2)
- `llm-local/src/main/kotlin/dev/rpgsolo/llm/ModelManager.kt` (novo: `ModelStatus`, `ModelCardState`, `ModelText`, `ModelManager`), `ModelInstaller.kt` (`ByteSource` vira `fun interface`)
- `llm-local/src/test/kotlin/dev/rpgsolo/llm/ModelManagerTest.kt` (novo; escrito, não executado)
- `app/build.gradle.kts` (`implementation(project(":llm-local"))`), `app/.../ui/ModeloLocalSection.kt` (novo), `ConfigScreen.kt` (insere a seção), `AppModel.kt` (`modelManager`, `modelScope`, `localModelCards`, `importLocalModel`, `downloadLocalModel`, `removeLocalModel`, `cancelLocalModelInstall`, `trimLocalModel`; `onCleared` cancela e desregistra), `MainActivity.kt` (`onTrimMemory`), `res/values/strings.xml` (textos `model_local_*`)
- `README.md`, `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (5.3.1)
- `llm-local/src/main/kotlin/dev/rpgsolo/llm/ModelStore.kt`, `ModelInstaller.kt`, `ModelCatalog.kt` (novos)
- `llm-local/src/test/kotlin/dev/rpgsolo/llm/ModelInstallerTest.kt` (novo; escrito, não executado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (5.2.2)
- `llm-local/src/main/kotlin/dev/rpgsolo/llm/OnDemandEngine.kt` (novo), `LocalLlm.kt` (novo: `register`, `unregister`, `trimMemory`, `unloadIfIdle`, `isLoaded`), `LlamaEngine.kt` (`GenParams.reusablePrefix`, `UnloadableEngine`), `PromptTemplate.kt` (reescrito: `renderMessage`, `generationPrompt`, `renderPrefix`; `ChatMlTemplate` igual na saída), `LocalLlmProvider.kt` (passa o prefixo)
- `llm-local/src/test/kotlin/dev/rpgsolo/llm/OnDemandTest.kt` (novo; escrito, não executado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (5.2.1)
- `llm-local/src/main/kotlin/dev/rpgsolo/llm/LlamaEngine.kt` (novo: `GenParams`, `GenResult`, `LlamaException`, `LlamaEngine`), `PromptTemplate.kt` (novo: `PromptTemplate`, `ChatMlTemplate`), `LocalLlmProvider.kt` (novo)
- `llm-local/build.gradle.kts` (`implementation(project(":ai"))`), `ai/src/main/kotlin/dev/rpgsolo/ai/Http.kt` (`CancelToken.attach` passa a público)
- `llm-local/src/test/kotlin/dev/rpgsolo/llm/LocalLlmProviderTest.kt` (novo; escrito, não executado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Bloqueios técnicos (5.1.2)
- Requisito: llama.cpp com versão e hash fixados e ponte JNI mínima. Motivo: sem rede e sem NDK na sessão; o commit e o hash reais não podem ser inventados e a API C do llama.cpp muda entre versões, então as chamadas JNI não foram escritas de memória. Feito: `llm-local/third_party/LLAMA_CPP_PIN.txt` (tag, commit e tree_sha256 `PENDENTE`), `tools/verificar_llama_cpp.sh` (verifica/gera o SHA-256 da árvore e o commit), `CMakeLists.txt` condicional (sem `third_party/llama.cpp` compila só a ponte; com a pasta e pin PENDENTE falha de propósito; com pin preenchido liga `llama` e define `RPGSOLO_HAS_LLAMA=1`). Falta: obter o llama.cpp (submódulo ou cópia), escolher a etiqueta, preencher o pin, rodar o script, escrever em `llm_bridge.cpp` as chamadas de carregar modelo, tokenizar, amostrar e liberar contra a API da versão fixada, e confirmar o suporte a gramática GBNF (5.4.1). Resolução transferida para a validação final.

## Arquivos modificados no submódulo 5.1.1
- `llm-local/build.gradle.kts`, `llm-local/src/main/cpp/CMakeLists.txt`, `llm-local/src/main/cpp/llm_bridge.cpp` (novos)
- `llm-local/src/main/kotlin/dev/rpgsolo/llm/NativeBridge.kt` (novo: `LlmAbis`, `NativeStatus`, `NativeBridge`), `llm-local/src/test/kotlin/dev/rpgsolo/llm/LlmAbisTest.kt` (novo; escrito, não executado)
- `settings.gradle.kts` (`:llm-local`), `.gitignore` (`.cxx/`), `README.md`, `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (4.4.2)
- `ai/src/main/kotlin/dev/rpgsolo/ai/ExtractiveText.kt` (novo: `collapse`, `lead`)
- `ai/src/main/kotlin/dev/rpgsolo/ai/ResumeBriefing.kt` (novo `buildLocal`; `build` intacto)
- `ai/src/main/kotlin/dev/rpgsolo/ai/ChapterSummarizer.kt` (provedor opcional, `closeExtractive`, `closeWithFallback`, `Result.Closed.extractive`, novo `ExtractiveChapterSummary`)
- `app/src/main/java/dev/rpgsolo/ui/AppModel.kt` (`diaryScenes`, `chapterDiaryNarrations`, `localResumeBriefing`; `closeChapter` usa `closeWithFallback`)
- `ai/src/test/kotlin/dev/rpgsolo/ai/ResumeLocalTest.kt` (novo; escrito, não executado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (4.4.1)
- `ai/src/main/kotlin/dev/rpgsolo/ai/CampaignIndex.kt` (novo: `PromiseMark`, `PromiseTrace`, `CampaignIndex`; nenhum chamador de produção ainda)
- `ai/src/test/kotlin/dev/rpgsolo/ai/CampaignIndexTest.kt` (novo; escrito, não executado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (4.3.2)
- `ai/src/main/kotlin/dev/rpgsolo/ai/SceneJournal.kt` (novo: `SceneEntry`, `SceneJournal`)
- `ai/src/main/kotlin/dev/rpgsolo/ai/PlayController.kt` (parâmetro `journal`; grava na abertura, na jogada e no `rollPending`; troca a prosa em `regenerate`/`spendLuck`; remove em `truncateLastTurn` de jogada do ciclo)
- `data/src/main/kotlin/dev/rpgsolo/data/RpgDatabase.kt` (`RoomEventStore.scenes/lastScenes/appendScene/replaceLastScene/removeLastScene`), `Dao.kt` (`apagarOrdem`)
- `app/src/main/java/dev/rpgsolo/ui/DiarioCenasRoom.kt` (novo), `AppModel.kt` (`journal = DiarioCenasRoom(store, session.campaignId)`)
- `ai/src/test/kotlin/dev/rpgsolo/ai/SceneJournalTest.kt` (novo), `data/src/androidTest/.../RpgDatabaseMigrationTest.kt` (2 testes novos); escritos, não executados
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (4.3.1)
- `data/src/main/kotlin/dev/rpgsolo/data/Entities.kt` (novo `DiarioCenaRow`, tabela `diario_cenas`)
- `data/src/main/kotlin/dev/rpgsolo/data/Dao.kt` (novo `DiarioCenaDao`: `listar`, `ultimas`, `ultimaOrdem`, `salvar`, `apagarApos`, `apagar`)
- `data/src/main/kotlin/dev/rpgsolo/data/RpgDatabase.kt` (`VERSION = 14`, entidade registrada, `diarioCenas()`, `Migration(13, 14)`)
- `README.md` (versão do Room), `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (4.2.2)
- `ai/src/main/kotlin/dev/rpgsolo/ai/NpcRelevance.kt` (novo: `ScoredNpc`, `NpcSignals`, `NpcRelevance`, `ContextText`; nenhum chamador de produção ainda)
- `ai/src/test/kotlin/dev/rpgsolo/ai/NpcRelevanceTest.kt` (novo; escrito, não executado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (4.2.1)
- `ai/src/main/kotlin/dev/rpgsolo/ai/SceneQuery.kt` (novo: `ScenePackage`, `SceneQuery`; nenhum chamador de produção ainda)
- `ai/src/test/kotlin/dev/rpgsolo/ai/SceneQueryTest.kt` (novo; escrito, não executado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (4.1.2)
- `app/src/main/java/dev/rpgsolo/ui/LugaresDinamicos.kt` (novo: `TipoLugar`, `LugaresDinamicos`)
- `app/src/main/java/dev/rpgsolo/ui/AppModel.kt` (`ensureVenue(kind)`; nenhum chamador de UI ainda)
- `app/src/test/java/dev/rpgsolo/ui/LugaresDinamicosTest.kt` (novo; escrito, não executado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (4.1.1)
- `app/src/main/java/dev/rpgsolo/ui/AppModel.kt` (`moveToPlace` instancia a cidade do mundo antes de viajar; novo `isWorldCity`)
- `world/src/main/kotlin/dev/rpgsolo/world/InstanciacaoCena.kt` (novo `ehCidade`)
- `world/src/test/kotlin/dev/rpgsolo/world/ViagemCidadeTest.kt` (novo; escrito, não executado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (3.4.2)
- `ai/src/test/kotlin/dev/rpgsolo/ai/LiteInvalidProposalsTest.kt` (novo; escrito, não executado; nenhum código de produção alterado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (3.4.1)
- `ai/src/main/kotlin/dev/rpgsolo/ai/LiteGuard.kt` (`LiteProposalProvider` ganha `litePrompt` e `adapt`; `LITE_MAX_OUTPUT_TOKENS = 260`)
- `ai/src/test/kotlin/dev/rpgsolo/ai/LiteEndToEndTest.kt` (novo; escrito, não executado; usa o `ScriptedProvider` de `TestSupport.kt`, que já existia)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (3.3.2)
- `ai/src/main/kotlin/dev/rpgsolo/ai/HybridIntentClassifier.kt` (novo: regras primeiro, `IntentClassifier` de IA só no ambíguo, `Stats`)
- `app/src/main/java/dev/rpgsolo/ui/AppModel.kt` (`checkFor(provider, useLlm)` usa o híbrido; `classifierStats()`; import)
- `ai/src/test/kotlin/dev/rpgsolo/ai/HybridIntentClassifierTest.kt` (novo; escrito, não executado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (3.3.1)
- `ai/src/main/kotlin/dev/rpgsolo/ai/RuleIntentClassifier.kt` (novo: `RuleVerdict`, `RuleIntentClassifier`; nenhum chamador de produção ainda)
- `ai/.../LocalActions.kt` (`normalize` passa a `internal`), `ai/.../CheckMenu.kt` (novo `options(stats, skills)`)
- `ai/src/test/kotlin/dev/rpgsolo/ai/RuleIntentClassifierTest.kt` (novo; escrito, não executado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`

## Arquivos do submódulo anterior (3.2.2)
- `ai/src/main/kotlin/dev/rpgsolo/ai/LiteGuard.kt` (novo: `LiteRefusal`, `LitePolicy`, `LiteVerdict`, `LiteGuard`, `LiteProposalProvider`; nenhum chamador de produção ainda)
- `ai/src/test/kotlin/dev/rpgsolo/ai/LiteGuardTest.kt` (novo; escrito, não executado)
- `docs/ROADMAP_MOTOR_LOCAL_LLM.md`, `docs/RESUME_SESSION.md`, `CHANGELOG.md`


## Pendências de validação (final)
- 5.4.2: rodar `BenchScoringTest`, `BenchRunnerTest` e `BenchReportTest` e conferir ktlint do pacote `bench`. Conferir principalmente as regexes de cenário (`BenchScenarios`: `\\b` com letras acentuadas, lookbehind de `res-percepcao-falha`, `(?i:...)` de `can-rei`) e `ProcMemoryProbe.resetPeak` no Android. **Executar a bateria no aparelho** (depende da 5.1.2): um teste instrumentado que abra o motor JNI de cada modelo, rode `BenchRunner(engines, ProcMemoryProbe()).run(...)`, um modelo por processo, e salve JSON e Markdown em `docs/relatorios/`; calibrar `BenchLimits`; conferir o BOS do Llama 3.2 no JNI; registrar o Llama 3.2 1B no `ModelCatalog` só com nome de arquivo, hash e url conferidos.
- 5.4.1: rodar `GbnfTest`, `LiteGrammarTest` e os 3 testes novos do `LocalLlmProviderTest`; conferir ktlint de `Gbnf.kt` e `LiteGrammar.kt`. A suposição de que o subconjunto GBNF usado (literais, classes com `\x`, `\\` e `\"`, grupos, `* + ?`, regras com hífen e número, sem `{m,n}`) é aceito pela versão do llama.cpp que a 5.1.2 fixar precisa ser confirmada ao fixá-la (o aceite do `Gbnf.kt` não prova o do llama.cpp). Integração nativa pendente: o `llm_bridge.cpp` deve receber `GenParams.grammar` e aplicá-lo na amostragem com a API da versão fixada (regra inicial `root`); nada foi escrito de memória. Conferir em aparelho que o Qwen2.5-1.5B emite JSON válido sob a gramática dentro de `LITE_MAX_OUTPUT_TOKENS = 260` (uma saída truncada por `maxTokens` não fecha o JSON e o `LiteGuard` a recusa como antes) e que a gramática não degrada a qualidade em PT-BR (medição da 5.4.2). Limitação conhecida: a gramática exige todos os campos de cada intenção, na ordem de `LiteIntent.fields`, e `text` não vazio.
- 5.3.2: compilar `:app` com a nova dependência `:llm-local` (o `assembleDebug` do app passa a executar o CMake/NDK do módulo; o CI precisa de NDK e CMake 3.22.1) e rodar `ModelManagerTest`. Conferir `fun interface ByteSource` (o `ModelInstallerTest` usa uma classe, deve seguir compilando). Em aparelho: abrir Config → "Modelo do narrador local", importar um GGUF pelo seletor (cartão passa a "Instalado, não verificado"), cancelar no meio, substituir, remover (diálogo de confirmação) e trocar de aba durante a importação (o `modelScope` do `AppModel` deve concluir). Conferir `onTrimMemory` ao ir para segundo plano. Pendências de conteúdo: preencher `sha256`, `sizeBytes` e `url` oficiais no `ModelCatalog` (sem eles não há botão de download, só importação). `AppModel` passa `openEngine = null` ao `ModelManager`: trocar pela fábrica do motor JNI quando a 5.1.2 existir; só então o modelo instalado vira provedor local registrado (`syncRegistration`). Verificar ktlint (`ModeloLocalSection.kt`, `ModelManager.kt`).
- 5.3.1: rodar `ModelInstallerTest` (JVM, `TemporaryFolder`). Preencher no `ModelCatalog` o `sha256`, o `sizeBytes` e a `url` oficiais do Qwen2.5-1.5B-Instruct Q4_K_M (conferir no repositório oficial do modelo; nada foi inventado) e só então o download passa a funcionar; até lá só há importação de arquivo (modelo "não verificado"). Testar `HttpByteSource` em rede real (resposta 206 e 200). Interface do seletor de arquivos e do download é da 5.3.2. Nada chama `ModelInstaller` ainda.
- 5.2.2: rodar `OnDemandTest` e `LocalLlmProviderTest` (o `ChatMlTemplate` foi reescrito; a saída deve ser idêntica). Integração pendente: o `AppModel` precisa chamar `LocalLlm.register(modelPath, open)` quando houver modelo instalado (5.3) e `LocalLlm.trimMemory()` em `onTrimMemory`/segundo plano; `open` depende do motor JNI (5.1.2). Medir em aparelho o tempo de carga e o ganho real do prefixo no KV cache (hoje só o contrato `reusablePrefix` existe). O `:app` ainda não depende de `:llm-local`.
- 5.2.1: compilar `:llm-local` com a dependência em `:ai` e rodar `LocalLlmProviderTest` (inclui cancelamento no meio, sensível a temporização: `pausaMs = 2` por token). Conferir que `CancelToken.attach` público não quebrou o `:ai`. Não existe ainda um `LlamaEngine` real: depende da 5.1.2 (JNI). O formato ChatML e os `stop` valem para o Qwen2.5-Instruct; o Llama 3.2 1B (alternativa da bateria 5.4) exige outro `PromptTemplate`.
- 5.1.1: com NDK e CMake 3.22.1 instalados, compilar `:llm-local` (`assembleDebug`) e conferir que gera `librpgsolo_llm.so` só para `arm64-v8a` e `x86_64`; rodar `LlmAbisTest`; em aparelho/emulador, conferir que `NativeBridge.status()` devolve `Ready(1, false)`. Conferir ktlint do módulo novo. O CI (`android-ci.yml`) roda `./gradlew test` e passará a configurar `:llm-local`; se o runner não tiver CMake 3.22.1, instalar pelo SDK Manager ou ajustar `cmake.version`.
- 4.4.2: compilar e rodar `ResumeLocalTest` e `ChapterSummarizerTest` (o construtor agora aceita provedor nulo). Conferir no `AppModel`: `session.events`, `session.campaignId`, `store.scenes`, `chapters.current()?.startMark`. Critério da Fase 4 "fechar e reabrir o app retoma a campanha com contexto, sem nenhuma chamada de IA": verificar em aparelho (abrir campanha com diário, primeira jogada leva o briefing local; fechar capítulo em modo avião gera resumo extrativo). O `SceneQuery`/`NpcRelevance` seguem sem chamador de produção (ligação ao narrador local é da 5.2).
- 4.4.1: compilar `CampaignIndex` e rodar `CampaignIndexTest`: conferir `PromiseMade(id, npcId, text)`, `PromiseKept(id)`, `FactRecorded(key, value)`, `Promise(id, npcId, text, kept)` e o construtor de `GameState(promises = ...)`. Integração pendente (4.4.2): o `AppModel` deve ler `store.scenes(campaignId)` (convertendo `DiarioCenaRow` em `SceneEntry`) e o log de eventos, chamar `CampaignIndex.promiseMarks` + `CampaignIndex.build` ao abrir a campanha e entregar o índice ao `ResumeBriefing`.
- 4.3.2: compilar e rodar `SceneJournalTest` e, em aparelho/emulador, os dois testes novos de `RpgDatabaseMigrationTest` (o da migração 13→14 precisa do `13.json`). Conferir em jogo: cena gravada na abertura, em cada jogada e no `rollPending`; refazer e gastar sorte trocam só a prosa da última cena; desfazer remove a última cena; ação local (viaLoop falso) não grava nem remove. Conferir `PlayController` com `journal` no `PlayControllerTest` (nenhum teste dele cobre o diário ainda) e `session.state.day`. Nada lê o diário ainda (leitura é da 4.4).
- Room 14 (4.3.1): compilar `:data` (KSP gera `13.json` e `14.json` em `data/schemas`; commitar ambos, e conferir que o SQL da `Migration(13, 14)` bate com o esquema gerado de `diario_cenas`, inclusive o índice `index_diario_cenas_campanhaId`). Rodar `RpgDatabaseMigrationTest` (exige `14.json`; `starts` da cadeia agora vai até 13→14). O backup `rpgsolo.db.antes-v14.bak` sai de `backupBeforeMigration` sem mudança de código.
- Executar `NpcRelevanceTest` (4.2.2): conferir `ChangeRelation(from, to, delta, reason)` e a chave `relationKey` (`"de\u0000para"`), e os pesos na bateria da 5.4. Integração pendente: o `AppModel` deve montar `NpcSignals` (NPCs do local pela `CenaInstanciavel`, papéis do mundo, eventos ativos) e chamar `NpcRelevance.top(...)` → `SceneQuery.build(npcIds = ...)`; hoje o `npcIdsForScene` do `AppModel` segue só com combate + citados.
- Executar `SceneQueryTest` (4.2.1): conferir `CombatState.current`, `state.memories`, chave de relação `"npc\u0000jogador"`, `ContextAssembler.healthWord/relationWord` (internos do módulo `ai`) e o teto de 350 tokens (≈4 caracteres/token; medir com tokenizer real na 6.2). Ligar o `SceneQuery` ao `ContextAssembler`/narrador local ainda não foi feito.
- Executar `LugaresDinamicosTest` (4.1.2): conferir que `DiscoverPlace` num estado vazio define o local atual, `InMemoryEventStore`/`CampaignRecord(id, name, seed, config)`/`EngineConfig()` com padrões, `session.eventCount`, e a viagem `MoveToPlace` para o estabelecimento. Ligar `ensureVenue` à UI/narrador (quem decide quando surge uma taverna) ainda não foi feito.
- Executar `ViagemCidadeTest` (4.1.1) e compilar o `AppModel` (`moveToPlace` com retorno de bloco, `isWorldCity`). Conferir em campanha com mundo: viajar para cidade ainda fora da campanha cria local, passagem, NPCs, facções e rumores e move o herói; viajar para local comum segue igual; `instantiateCity` não duplica nada ao repetir.
- Executar `LiteInvalidProposalsTest` (3.4.2) e conferir: `AddPlace(Place(...))`, `Entity(alive = false)`, `state.relations`/`state.promises`/`state.facts`, `Entity.xp`, rollback até a rolagem e 2 chamadas só quando o motor recusa (1 correção, `maxCorrections = 1`). Rodar os 255 testes do módulo `ai` para confirmar que as Fases 2 e 3 não os quebraram.
- Executar `LiteEndToEndTest` (3.4.1): fatos em `state.facts`, `NarratorRouter(ApiNarrator(...), TemplateNarrator())`, `damage` do Lite recusado sem mexer no PV do orc, e `ContextAssembler` mantendo o texto da ação na última mensagem. Conferir `ScriptedProvider.requests.size == 1` (1 chamada por jogada).
- Executar `HybridIntentClassifierTest` (3.3.2) e compilar o `AppModel` (import `HybridIntentClassifier`, `checkFor(provider, useLlm)`, `AiError.NoInternet` no teste). Conferir que `PlayControllerTest`/`IntentAndLocalTest` seguem verdes (o `IntentClassifier` de IA não mudou). Na bateria da 5.4, ler `classifierStats()` para medir a fração resolvida por regras e confirmar 1 chamada por jogada no modo local.
- Executar `RuleIntentClassifierTest` (3.3.1): conferir os casos de léxico/margem (`MARGIN = 2`) e o acesso do enum aninhado `Concept` ao companion (`NEGATIONS`); `Char? in Set<Char>` em `QUOTES`. Na bateria da Fase 5.4, medir a taxa de veredito `Ambiguous` com frases reais de jogadores e ajustar o léxico.
- Executar `LiteGuardTest` (3.2.2): veredictos, política `IGNORE`, cânone e integração com `TurnRunner` (confirmar que `RecordFact` sem entidade é aceito pelo motor e que `session.engine.eventCount` existe com esse nome).
- Fase 0: build, KtLint, suíte completa, esquema Room 13 (`13.json`), registrar em `docs/BASELINE_2026-11-26.md`.
- Compilar: `BuildConfig` (import `dev.rpgsolo.BuildConfig`), `StoredProviderSettings.useExternal`, `when (kind)` exaustivos, retorno antecipado em `applySettings`.
- Testes novos a escrever na validação: `SecureSettings` com `useExternal` (instrumentado), startup sem chamadas HTTP.
- Abrir o app sem chave e sem rede; zero chamadas HTTP na inicialização; botão "Usar narrador local" preserva a chave.
- Critério da Fase 1 "joga um turno offline": só fecha com as Fases 2 e 5.

- Teste de contrato do `NarratorPort` (narrador falso devolvendo `TurnOutcome`), a escrever junto dos testes da Fase 2.

- Teste do `ApiNarrator`: escolha premium × padrão e repasse dos parâmetros ao `TurnRunner` (provedor scriptado).

- Executar `NarratorRouterTest` (2.3.1) e `TemplateNarratorTest` (2.2.2) (2.2.2): determinismo, propostas vazias, NPC morto fora da frase, nome de reserva.

- Suposição 2.3.1: falha de um narrador após streaming parcial deixa o trecho já emitido na interface; o próximo narrador reemite o texto cumulativo (a 2.3.2 deve substituir, não anexar).

- Teste do banco de frases: toda categoria tem frase elegível só com `jogador`; seleção determinística pela semente; marcadores sempre preenchidos.

- Executar `GameLoopNarratorTest` (2.3.2). Compilar: `ApiNarrator(kind = ...)`, `AiRoles.external`, imports novos no `AppModel`. Conferir que `GameLoopTest`/`PlayControllerTest` seguem verdes (caminho sem `narrator` = `ApiNarrator` sobre o runner, igual ao anterior).
- Critério da Fase 2 "derrubar a API no meio do jogo não para a campanha": verificar em aparelho/emulador (API cai → TemplateNarrator narra, indicador mostra o motivo).

- Executar `MasterPromptLiteTest` (3.1.1). Na bateria da Fase 5.4, medir o tamanho real com tokenizer (a estimativa é ≈ 4 caracteres/token).
- Executar `LocalProposalAdapterTest` (3.2.1) e `LiteIntentsTest` e `MasterPromptLiteTest` (3.1.2): prompt completo estimado em ≈258 tokens (faixa 250–300).

## Suposições
- 5.3.1: o modelo vai para `<pasta dos modelos>/<fileName>` (o app passa `filesDir/modelos`, fora do APK), com um `.properties` de registro (arquivo, tamanho, SHA-256, verificado) gravado depois do arquivo; troca atômica `.part` → final. O registro só vale se o arquivo existe com o mesmo tamanho. Download só por `https://`, só com hash oficial no `ModelSpec`, retomando o `.part` por `Range` (se o servidor responder 200, recomeça); falha de rede mantém o `.part`. Importação sem hash oficial grava o hash calculado e marca `verified = false`; com hash oficial divergente apaga e recusa. Confere o cabeçalho `GGUF` antes de aceitar. Cancelar na importação apaga o `.part`; cancelar o download devolve `CANCELLED` e mantém o `.part` para retomar.
- 5.2.2: o prefixo reaproveitável é só o bloco de mensagens de sistema que abre a conversa (o `MasterPromptLite`); o motor decide se o KV cache bate (mesmo texto) e, se não, avalia tudo. `OnDemandEngine` mantém o modelo carregado até `unload`/`unloadIfIdle` (padrão 120 s, chamado pelo app) e trava a descarga enquanto há geração. `LocalLlm.register` não registra sem modelo instalado, mantendo o `LocalProviderSlot` falhando com mensagem clara e o roteador no `TemplateNarrator`. O registro usa um provedor único (singleton do processo).
- 5.2.1: o `LocalLlmProvider` depende de uma interface `LlamaEngine` (não do JNI), para existir e ser testado sem llama.cpp. Uma thread única e daemon (`rpgsolo-llm`) serializa as gerações; o `onChunk` é chamado nessa thread, com pedaços incrementais (como os provedores de API; a tela já acumula). Cancelamento: o `CancelToken` da thread de quem chama liga `stop` e a geração para entre tokens; a chamada lança `CancellationException` (não é `AiError`, não repete). `LlamaException` e erros inesperados viram `AiError.BadResponse`, para o `NarratorRouter` cair no próximo narrador. `jsonMode` só é repassado (a gramática é da 5.4.1). Não há descarga do modelo nem KV cache aqui (5.2.2).
- 5.1.1: `:llm-local` não depende de `:ai` nem de `:app` e o `:app` ainda não depende dele (nenhuma compilação nativa entra no `:app:assembleDebug` até a 5.2.2, que registra o provedor). ABIs: `arm64-v8a` (aparelho) e `x86_64` (emulador do CI); sem 32 bits. Versão do NDK não fixada (usa a padrão do AGP 8.7.3); CMake 3.22.1 (a do SDK Manager) e STL `c++_shared`. A ponte é instância de `object` Kotlin, por isso os símbolos JNI recebem `jobject`. `NativeBridge.status()` nunca lança: falha de carga vira `Unavailable` e a camada de cima cai no próximo narrador (D5). O ambiente desta sessão não tem rede nem NDK, então nada foi compilado.
- 4.4.2: o briefing local só substitui o antigo quando há cenas no diário; campanha sem diário (antiga) usa `ResumeBriefing.build`. Qualquer exceção ao montar cai no briefing antigo. Mostra as 4 últimas cenas (ação + primeira frase da narração), até 4 contatos (NPCs vivos das últimas cenas, com último lugar e dia) e até 4 promessas abertas de NPCs vivos; nunca usa `Place.secret`. O dia aparece como "dia N" (dado narrativo). O resumo extrativo usa primeira, uma do meio e a última narração, mortes, promessas (texto + NPC) e nomes de itens ganhos/perdidos sem quantidades, em até 700 caracteres. Sem provedor ou com falha da IA, `closeChapter` fecha pelo extrativo (antes devolvia erro e deixava o capítulo aberto). Se a tela não tem narrações (app recém-aberto), o extrativo usa as do diário posteriores ao início do capítulo.
- 4.4.1: o índice é montado em memória a cada abertura da campanha (não é tabela Room): o diário e o log já são a fonte, e um índice persistido duplicaria dados e exigiria outra migração. Posição de cena = índice na lista do diário. Promessa liga à cena pela primeira cena cuja `eventIndex` alcança o evento (`PromiseMade`/`PromiseKept`, contados a partir de 1, como `SceneEntry.eventIndex`); promessa feita por ação local, sem cena que a cubra, fica sem `madeScene`. NPC repetido na mesma cena conta uma vez. Cena sem lugar não entra no índice de lugares. O índice não filtra NPC morto nem lugar desconhecido (isso é decisão de quem o consulta, a 4.4.2).
- 4.3.2: uma cena por jogada narrada pelo ciclo (abertura, `submit`, `rollPending`); `regenerate` e `spendLuck` trocam a prosa da última cena em vez de criar outra; desfazer (e falha que desfaz) remove a última cena só se a jogada era do ciclo. A ação da abertura é gravada como "(abertura da campanha)". O diário roda dentro do turno exclusivo e qualquer exceção dele é engolida (nunca derruba nem desfaz a jogada). A remoção é por "última cena", não por índice de evento, porque um turno pode não gerar evento. Campanha sem id não grava. Ações locais não entram no diário (não têm prosa).
- 4.3.1: uma linha por jogada narrada, chave (`campanhaId`, `ordem`), com `eventoIndice` (eventos do motor ao fim da jogada) para o desfazer apagar cenas posteriores (`apagarApos`). `npcIds` é texto com ids separados por `;`. FK com `ON DELETE CASCADE` na campanha, como `linha_tempo`. A gravação a cada turno e o teste da migração 13→14 são da 4.3.2; nenhum código grava no diário ainda. Os esquemas 13 e 14 não foram escritos à mão (evita `identityHash` falso); saem do build.
- 4.2.2: o motor não guarda onde cada NPC está; por isso a localização, os papéis e os eventos ativos entram como `NpcSignals` montados por quem conhece o mundo (o `ai` não depende de `:world`). Pesos em `NpcRelevance` (combate 100, citado 80, no local 40, papel de topo +10 / destaque +6 só no local, promessa 25 por unidade até 2, relação forte 15 / marcada 5, evento ativo 20, memória 3); sem nota positiva ninguém entra (não preenche vaga com palpite). Empate por id. A relação considerada é a do NPC em relação ao jogador.
- 4.2.1: o pacote só usa palavras (saúde e relação em palavras), omite segredo de local e saídas desconhecidas, filtra fatos com prefixo interno (`mundo.`, `rumores.`, `sim.`), mostra até 5 NPCs vivos na ordem recebida (a pontuação é da 4.2.2), 3 promessas, 3 memórias (a última de cada NPC), 3 fatos e 1 cena anterior. O local sempre entra (descrição encolhe se o orçamento for muito baixo); as demais seções tentam inteiras e depois com menos itens; o que não cabe vai para `omitted`. A relação mostrada é a do NPC em relação ao jogador. O `ContextAssembler` ainda não usa o pacote (ligação ao narrador local fica para a Fase 5.2).
- 4.1.2: id determinístico `<origem>.dyn.<tipo>` (origem truncada para caber em 80), nome `"<Tipo> de <local de origem>"`, descrição fixa por tipo (sem IA), um estabelecimento de cada tipo por local de origem. Estando dentro de um estabelecimento, o novo pedido parte do local de origem. Lote atômico (AddPlace + ConnectPlaces + DiscoverPlace); o limite de 200 locais e de 20 passagens por local vem do motor. Ninguém chama `ensureVenue` ainda: o gatilho (ação do jogador ou intenção `new_place` do Lite) fica para a integração com a UI/Fase 5.2.
- 4.1.1: a instanciação e a viagem são duas execuções do motor (não um lote só). Se a instanciação passar e o motor recusar a viagem, a cidade fica instanciada (conhecida e ligada ao local atual) e a recusa é devolvida. Só ids que são cidades do molde do mundo da campanha disparam `instantiateCity`; viajar para a cidade onde o herói já está não instancia. Com isso qualquer cidade do mundo pode ser alvo de `moveToPlace` se a interface oferecer o id (a lista `placesView` só mostra locais já conhecidos; a escolha de cidades ainda desconhecidas é da interface/narrativa).
- 3.4.2: a recusa do motor a uma proposta do Lite (promessa inexistente, relação com entidade inexistente, promessa de NPC morto, local repetido) segue o `TurnRunner` existente: 1 correção ao modelo (2ª chamada) e, se persistir, a jogada falha e o `GameLoop` desfaz tudo, inclusive a rolagem. É a única exceção ao alvo de 1 chamada por jogada; a bateria da 5.4 deve contar a frequência. "Reaproveitar os testes do `ai`" foi cumprido reaproveitando `ScriptedProvider`, o desenho do `GameLoopTest` e os cenários do `TurnRunnerTest`, sem duplicar a suíte.
- 3.4.1: o `ScriptedProvider` já existia em `ai/src/test/.../TestSupport.kt`; não foi duplicado. A jogada ponta a ponta usa o `GameLoop` real com `LiteProposalProvider(litePrompt = true)`. Só a mensagem de sistema é trocada pelo prompt Lite; a mensagem de usuário continua a do `ContextAssembler` (o orçamento de contexto do modelo pequeno e o `SceneContextBuilder` são da Fase 4). A mensagem de correção do `TurnRunner` ("JSON no formato pedido") não foi alterada: o Lite não gera nova tentativa (esquema inválido = `BadResponse`, lote recusado = só narração).
- 3.3.2: no modo local (`AiRoles.external = false`) o classificador não chama LLM: ambíguo vira "sem teste" (antes o provedor local classificava com uma segunda chamada). No modo externo o modelo barato (`r.cheap`) só é chamado em ambiguidade e recebe apenas as opções candidatas. Falha do modelo = aviso (`classifierWarning`) e ação sem teste, como antes. Os testes oferecidos continuam sendo os da criação do controlador (comportamento anterior do `checkFor`).
- 3.3.1: o classificador por regras só escolhe entre as opções do pacote e nunca inventa teste; sem pista = `Ambiguous` (nunca palpite). Cálculo: conceito de risco +3 (nome/id da opção) ou +1 (atributo usado), nome do teste citado +4; decide com vantagem ≥ 2 (`MARGIN`). Verbo negado ("não ataco") é descartado; conversa/movimento sem verbo de risco = `NoCheck`. Léxico em português fixo no código (outro idioma exigiria outro léxico). Pacotes com ids/nomes fora dos radicais conhecidos caem em `Ambiguous` (a 3.3.2 decide pelo LLM). Nenhum chamador de produção: o `AppModel.checkFor` segue com o `IntentClassifier` de IA até a 3.3.2.
- 3.2.2: política de recusa (padrão, configurável em `LitePolicy`): intenção só do motor recusa o lote de intenções inteiro e o turno segue só com a narração (`LiteVerdict.NarrationOnly`); `LiteRefusal.IGNORE` descarta apenas aquela intenção. Tipo desconhecido, malformado ou acima do limite é sempre só ignorado. Ajuste editorial possível: trocar o padrão para `IGNORE` se a bateria da Fase 5.4 mostrar muitos lotes perdidos.
- 3.2.2: `record_fact` contra o cânone e `new_npc` com id de NPC morto recusam o lote inteiro (igual ao `TurnRunner`), com a narração preservada; o `TurnRunner` repete a checagem (inofensivo).
- 3.2.2: o lote atômico e o rollback não foram duplicados: `LiteProposalProvider` entrega ao `TurnRunner` o JSON do `ProposalParser`. Resposta fora do esquema Lite vira `AiError.BadResponse` (sem segunda chamada ao modelo; o `NarratorRouter` cai no próximo narrador). Streaming progressivo da narração do Lite fica para a 3.4 (hoje a resposta convertida chega de uma vez). A mensagem de correção do `TurnRunner` após recusa do motor cita "formato pedido": revisar o texto para o Lite na 3.4.
- 3.2.2: `LiteProposalProvider` e `LiteContext.npcBaseStats` ainda não são montados em produção (ligação ao `AppModel` junto do `LocalNarrator`, 3.4/5.2).
- 3.2.1: `LiteContext.npcBaseStats` (atributos-base de NPC comum do pacote) ainda não é alimentado por ninguém; quem monta o narrador local (3.4.1/ligação ao `AppModel`) deve preenchê-lo a partir do pacote ativo. Vazio = `new_npc` pulado com motivo explícito. Pendência de integração, não de código do adaptador.
- 3.2.1: com pedido (`request_npc`/`request_quest`) e propostas comuns na mesma resposta, as propostas têm prioridade e o pedido vai para `skipped` (o parser exige pedido sozinho). Entre dois pedidos vale o primeiro. A 3.2.2 pode revisar essa política.
- 3.2.1: intenções fora da lista não viram comando; ficam em `skipped` com o motivo. A política final (recusar o lote todo ou só ignorar) é da 3.2.2.
- 3.2.1: `relation_hint` assume `ChangeRelation(fromId = NPC, toId = jogador)` (quanto o NPC gosta do jogador), com `delta` limitado a -2..2.
- 3.2.1: `make_promise.id` e `keep_promise.id` passam como o modelo enviou (sem slug), igual ao `ProposalParser`.
- 3.1.2: o esquema usa as chaves `narracao`, `intencoes` e `tipo` (português, como o roadmap); os campos de cada intenção ficam em inglês, iguais aos do `ProposalParser`. `LiteIntent.target` registra o destino de cada intenção para o adaptador da 3.2.1: `note_memory`→`record_memory`, `new_place`→`add_place`, `new_npc`→`request_npc`, `offer_quest`→`request_quest`, `relation_hint`→`change_relation` (o adaptador fixa `fromId`/`toId` do jogador e limita `delta` a -2..2).
- 3.1.2: `new_npc` e `offer_quest` viram pedidos (`request_npc`, `request_quest`), que o parser exige enviados sozinhos; o adaptador (3.2) deve respeitar isso.
- 3.1.1: regras do Lite = 5 regras (resultado do motor, imersão, canon/promessas, nada mecânico, uma cena por resposta); o limite de 250–300 tokens vale para o prompt completo (regras ≤ 200 + esquema).
- 2.3.2: o streaming já é cumulativo e a tela o substitui (`streamingText = partial`), então a reemissão do próximo narrador (suposição 2.3.1) não duplica texto.
- 2.3.2: enquanto o `LocalNarrator` não existe, o provedor local registrado entra como `ApiNarrator(kind = LOCAL)`; sem modelo instalado, o roteador cai no `TemplateNarrator` (antes a jogada falhava).
- 2.3.2: no modo externo a ordem é API → TemplateNarrator (sem LOCAL); o motivo da queda aparece no indicador. Textos do indicador ficam no `AppModel` (não em `strings.xml`).
- Narrador local = ausência de configuração externa salva **ou** `useExternal = false`.
- Limites de sonda 6/12 escolhidos pelos padrões de `ModelProbe`.
- `BuildConfig` do módulo app, não do `:ai`, decide o loopback (o `:ai` só recebe a flag).
- 5.4.2: o harness reaproveita o caminho de produção (`LiteProposalProvider(litePrompt = true)` → `LocalLlmProvider`), então medir o harness é medir o jogo. Os limites de `BenchLimits` são propostas, não medidas. Português, resultado e cânone são heurísticas por regex e palavras; servem para comparar candidatos, não para certificar texto. Memória: o pico (`VmHWM`) é do processo inteiro; rodar um modelo por processo. O `ModelCatalog` não foi alterado (Llama 3.2 1B sem fonte conferida). Cenários mudam só com aumento de `BenchScenarios.VERSION`.


## Retomada do perfil do personagem — PF-07 · 2026-11-27

- Decisão do autor: seguir a integração completa PF-07, com quatro módulos sequenciais: **PF-07.1 modelo de dados compatível → PF-07.2 integração econômica → PF-07.3 interações sociais → PF-07.4 rumores fundamentados**. Decomposição, critérios de aceite, validação e restrições estão em `docs/PLANO_PERFIL_DO_PERSONAGEM.md` §4.1.
- Restrições: não inventar NPCs, vendedores, estoques, estabelecimentos, serviços, nem dados do mundo; manter compatibilidade com campanhas antigas; separar efeitos mecânicos de sugestões narrativas; testar ofertas/preços/serviços inválidos; registrar pendências.
- Ainda é uma atualização do plano, não há implementação PF-07 no código. Próximo submódulo: **PF-07.1.1 — identidade estruturada e opcional de NPC, sem inferência por texto**, seguido de PF-07.1.2 — modelo de comércio ligado a referências existentes.
- Política de entrega: concluir e validar um módulo antes de iniciar o seguinte; criar um commit e fazer push para `main` ao término de cada módulo. A validação Gradle anterior não executou por ausência do Android SDK no ambiente.
