# Pendências para a validação final: motor local + mini LLM

Consolidado na 6.3.2 (CHECKPOINT_039) a partir de `ROADMAP_MOTOR_LOCAL_LLM.md`, `RESUME_SESSION.md` e `CHANGELOG.md`. Nada abaixo foi executado: toda a implementação das Fases 1 a 6 foi escrita sem compilar nem rodar testes (Prompt Mestre 3.0, etapa code-first).

## Estado da 5.1.2 (fechada em código no CHECKPOINT_040)
- Ponte JNI v2, `NativeLlamaEngine`, pin do llama.cpp (tag b9999) e script de obtenção estão escritos. O llama.cpp (≈240 MB) não vai no ZIP: rodar `tools/obter_llama_cpp.sh` antes do build; sem ele o app compila só a ponte e segue nas frases-modelo.
- Nunca compilado com o NDK nem executado. Riscos conhecidos: opções do CMake do llama.cpp em Android (OpenMP desligado por suposição), ABI x86_64 do emulador, consumo de memória com `n_ctx` 4096.
- Ainda pendente: SHA-256, tamanho e URL oficiais do Qwen2.5-1.5B (`ModelCatalog`, 5.3.1); sem eles o download é recusado e só a importação de GGUF funciona.

## Como rodar no CI
1. Subir o projeto num repositório GitHub (o workflow `.github/workflows/android-ci.yml` já está preparado) e disparar o Android CI (push ou "Run workflow").
2. Ordem do job principal: ktlint → `:world:test` → autoria → suíte completa → obter llama.cpp → NDK/CMake → APK com motor → conferência das `.so`. O job E2E roda em paralelo.
3. Enviar ao Claude os logs/relatórios dos passos que falharem (artefato `rpgsolo-jvm-test-reports` e o log do passo) para correção.
4. Primeira falha provável: o build nativo (opções do CMake do llama.cpp em Android, NDK r27c): é a parte nunca compilada.

## Verificações a executar
1. Fase 0: build, KtLint e suíte completa na base; gerar/validar `13.json` do Room (§ Fase 0 do roadmap).
2. Compilar tudo e executar os testes escritos nas Fases 1 a 6 (todos marcados "escrito, não executado" no `CHANGELOG.md`).
3. E2E no emulador: `ExternalNarratorConsentE2eTest`, `LocalNarratorOfflineE2eTest` e os dois testes de IA falsa ajustados ao aviso de rede. Conferir rótulos (`Cancelar` pode coincidir com o botão do instalador de modelo) e a independência entre testes (o provedor salvo persiste no emulador).
4. Critérios de roadmap que dependem de execução: "joga um turno offline" (Fases 2 e 5), "derrubar a API no meio do jogo não para a campanha" (Fase 2), "jogada completa com provedor scriptado" (Fase 3), "turno real com o modelo no aparelho, em modo avião" (Fase 5).
5. Bateria Qwen2.5-1.5B × Llama 3.2 1B (`docs/relatorios/BATERIA_LLM_LOCAL.md`): nenhuma medição existe; os limites são propostas.
6. Confirmar em rede real o cache de prompt Anthropic e o comportamento do teto diário de requisições (6.1.2).

## Cobertura E2E ainda não escrita
- Jogada completa offline com o narrador local: `newCampaignFlow()` exige papéis de IA e a interpretação usa o papel barato; depende de decisão de projeto (interpretação local de campanha) e da 5.1.2.
