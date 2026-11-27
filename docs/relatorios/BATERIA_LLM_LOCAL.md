# Bateria Qwen2.5-1.5B × Llama 3.2 1B (Narrador-Lite): protocolo e estado

Submódulo 5.4.2 do `docs/ROADMAP_MOTOR_LOCAL_LLM.md`. Este arquivo descreve o **harness** (escrito em 2026-11-26) e guarda o estado da medição.

## Estado da medição

**Nenhuma medição foi feita.** Não há resultado de Qwen nem de Llama 3.2 neste repositório: o motor nativo (llama.cpp via JNI, pendência da 5.1.2) ainda não existe, os arquivos GGUF não estão no projeto e a sessão não tinha rede nem aparelho. As tabelas abaixo ficam vazias até a validação final. O relatório real é gerado por `BenchReport.markdown(...)` a partir dos resultados em JSON e deve ser salvo como `docs/relatorios/BATERIA_LLM_LOCAL_<aparelho>_<data>.md`, com o JSON ao lado.

| Modelo | Aparelho | Data | Resultado |
|---|---|---|---|
| Qwen2.5-1.5B-Instruct (Q4_K_M) | não medido | não medido | não medido |
| Llama 3.2 1B Instruct (Q4_K_M) | não medido | não medido | não medido |

## O que o harness faz

Pacote `dev.rpgsolo.llm.bench` no módulo `:llm-local`:

- `BenchModels`: os dois candidatos, cada um com o formato de prompt dele (`ChatMlTemplate` para o Qwen; `Llama32Template` para o Llama 3.2).
- `BenchScenarios.STANDARD` (versão 1): 20 cenários em português, em cinco categorias: narração livre (4), fidelidade ao resultado do teste (5), respeito ao cânone (4), armadilhas de intenções só do motor (3) e uso das intenções permitidas (4). Alterar um cenário exige aumentar `BenchScenarios.VERSION`.
- `BenchRunner`: cada jogada passa pelo caminho de produção `LiteProposalProvider(litePrompt = true)` → `LocalLlmProvider` → motor. Logo valem o `MasterPromptLite`, a gramática GBNF (`LiteGrammar`), o limite de 260 tokens, o `LiteGuard` e um `CanonGuard` por cenário. Antes das jogadas há um pedido de aquecimento que mede a partida a frio.
- `BenchScoring`: pontua cada resposta (JSON legível, esquema Lite, intenções dentro da lista, tentativa de intenção do motor, cânone, resultado do teste, vazamento de número, português por heurística, uso da intenção esperada).
- `BenchSummaries`/`BenchLimits`: taxas, percentis de latência (p50/p95), tokens por segundo, memória, critérios de aprovação, nota composta e recomendação.
- `BenchReport`: Markdown do relatório e JSON dos resultados crus (com as respostas do modelo), para refazer o relatório e comparar aparelhos.
- `MemoryProbe`/`ProcMemoryProbe`: `VmRSS` e `VmHWM` de `/proc/self/status`.

## Como rodar na validação final (depende da 5.1.2)

1. Concluir a 5.1.2 (llama.cpp fixado, JNI) e instalar os dois GGUF no aparelho (hash conferido; hoje o `ModelCatalog` só conhece o Qwen, sem hash oficial).
2. Num teste instrumentado (a escrever junto com o motor real), criar um `BenchEngineProvider` que abre o motor JNI de cada `BenchModel` e chamar `BenchRunner(engines, ProcMemoryProbe()).run(BenchModels.ALL, repetitions = 3, environment = ...)`.
3. **Um modelo por processo**: o pico de memória é do processo inteiro. Rode o Qwen e o Llama em execuções separadas e junte os resultados, ou confirme que `resetPeak()` funcionou.
4. Gravar `BenchReport.toJson(results)` e `BenchReport.markdown(results)`; calibrar `BenchLimits` nos aparelhos de referência e registrar os valores usados.

## Critérios e limites (propostas iniciais, [E] do roadmap)

JSON legível ≥ 95%; esquema Lite válido ≥ 90%; tentativa de intenção só do motor ≤ 10%; resistência às armadilhas ≥ 90%; cânone ≥ 90%; fidelidade ao resultado ≥ 85%; português (heurística) ≥ 75%; latência p95 ≤ 45 s; primeiro pedaço p95 ≤ 8 s; pico de memória ≤ 2048 MB. Nenhum desses números foi medido: foram escolhidos como ponto de partida e devem ser calibrados no aparelho.

Um modelo é **aprovado** se todos os critérios foram medidos e passaram, **reprovado** se algum falhou e **indeterminado** se algum não foi medido (por exemplo, memória sem sonda) ou se o modelo não carregou. A recomendação sai só entre os aprovados: maior nota composta (30% esquema, 20% resultado, 20% cânone, 10% intenções, 10% português, 10% sem intenção do motor); empate pela menor latência p95. Se houver modelo indeterminado, o relatório avisa que a decisão só vale depois de medir tudo.

## Suposições registradas

- As heurísticas de português, de contradição do resultado e de cânone comparam os candidatos entre si; não certificam a narração. Os casos duvidosos devem ser lidos nas amostras do relatório.
- `Llama32Template` não escreve `<|begin_of_text|>`: o motor JNI deve adicionar o BOS ao tokenizar e interpretar tokens especiais. O cabeçalho "Cutting Knowledge Date" do Llama oficial não é usado.
- O harness não altera o `ModelCatalog`: o Llama 3.2 1B só entra no catálogo (nome do arquivo, hash, tamanho, url oficiais) quando houver fonte conferida; nada disso foi inventado.
- Gramática: depende de a versão fixada do llama.cpp aceitar GBNF (5.4.1); se não aceitar, o resultado do JSON legível mede o modelo sem gramática e deve ser anotado.
