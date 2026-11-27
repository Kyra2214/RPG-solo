# PF-00 — Auditoria de consumo do perfil do personagem (26/11/2026)

Leitura estática do código e dos dados (nada compilado nem executado). Base do plano `docs/PLANO_PERFIL_DO_PERSONAGEM.md`.

## 1. O que existe nos dados

| Fonte | Conteúdo | Observação |
|---|---|---|
| `personagem-catalogo.json` | 50 raças, 50 sub-raças, 50 classes, 104 profissões, 20 híbridos, 100 conceitos de Classe de Malditos (`curses` está vazio) | `tags` são só genéricas (`raca`, `classe`, `profissao`, `original`...): **não dizem nada sobre ofício ou cenário**. `traits` e `competencies` são texto descritivo. |
| `mechanicalEffects` do catálogo | 16 escopos distintos (oficios 48, conhecimento 41, sobrevivencia 33, persuasao 27, atletismo 18, percepcao 14, pilotagem 14, furtividade 14, lideranca 13, ocultismo 12, cuidados 11, intimidacao 7, sistemas 7, montaria 5, olhar-atento 4, pontaria 3) | O plano dizia 17; o JSON tem 16. Escopos de combate (`ataque`, `dano`) vêm do pacote, não do catálogo. |
| `taxonomia-criacao.json` | `categoria` e `subgrupo` para as 50 classes (6 categorias), 104 profissões (10 categorias, 23 subgrupos) e 50 raças | **Fonte estruturada que dispensa inferir por palavra.** Ex.: `ferreiro` = "Produção e ofícios" / "Metal, minas e armas". |
| `tracos.txt` (pacote) | perícias, vantagens, poderes e desvantagens; seções `# --- Nome ---` agrupam as de cada classe/profissão (74 seções); a descrição começa com o nome do grupo ("Ferreiro: ...") | Não há campo de grupo: o vínculo só existe no comentário de seção e no prefixo. Ex. do ferreiro: `martelo-certeiro`, `arma-afiada`, `armadura-sob-medida`, `cheiro-de-forja`, `orgulho-da-obra`. |
| `CharacterChoices` (app) | raça, sub-raça, híbrido, classe(s), profissão, afinidade, idade, sexo, origem (`originKind`, `originKingdomId`, `originCity`), mestiço livre | Fica no módulo `app`, com `org.json`; o módulo `ai` não o enxerga. |

## 2. Quem consome cada coisa hoje

| Sistema | Raça/sub-raça/híbrido | Classe | Profissão | Vantagens (ficha) | Origem (reino/cidade) | Idade/sexo |
|---|---|---|---|---|---|---|
| Bônus de teste (`catalogBonuses`, `CombatBonuses`, `CombatActions`) | ✅ só `mechanicalEffects` | ✅ | ✅ | ✅ efeitos de `tracos.txt` | — | — |
| Equipamento (`wearerClassIds`, peso e tipo de arma) | — | ✅ | — | — | — | — |
| Árvore de habilidades (`skillTreeClassOrder`) | ✅ | ✅ | ✅ | — | — | — |
| Narrador: `characterChoicesForAi` → `PlayerSheet` | ✅ lore como texto | ✅ | ✅ | ✅ lista por tipo | só uma linha de texto (`CriacaoDados`) | idade/sexo no dossiê |
| Abertura da campanha (`OpeningScene`) | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Opções de ação (`SceneOptions`) | ❌ | ❌ | ❌ | ❌ | — | — |
| Escolha de NPC, atitude, preço, missão, rumor | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Instanciação de cena/mundo (`InstanciacaoCampanha`) | ❌ | ❌ | ❌ | ❌ | ❌ | — |
| Memória longa (legado, memorial, lendas) | ❌ | ❌ | ❌ | ❌ | ❌ | idade (`LegacyActions`) |

Leitura: o perfil pesa só em **mecânica de teste/equipamento** e em **texto para o narrador**. Nada do que é *escolha de conteúdo* (cena, NPC, missão, loja) usa o perfil. O modelo local (Lite) recebe o mesmo contexto textual do perfil que a API, sem teto próprio.

## 3. Achados que mudam o plano

1. **Tabela editorial menor do que o previsto.** Com a taxonomia, o cenário e o gancho se definem por **subgrupo** (23 de profissão) e **categoria** (6 de classe, 10 de profissão), não por 274 entradas. Exceções por id só onde fizer falta (ex.: `ferreiro`). A cobertura de 100% passa a ser verificável contra a taxonomia.
2. **Vantagens de ofício têm vínculo só em comentário.** PF-02 deve gerar uma tabela explícita `grupo → ids de vantagem/desvantagem` a partir das seções de `tracos.txt` (derivação estrutural, revisável) e validá-la por teste, em vez de ler o prefixo da descrição em tempo de jogo.
3. **Origem (reino e cidade) já é escolha do jogador** e não é usada. É o melhor sinal para o **lugar inicial** (PF-03): mais confiável do que o ofício para decidir onde a história começa.
4. **O `PerfilPersonagem` não pode morar no `app`.** O catálogo e `CharacterChoices` estão no `app`; o `ai` precisa de dados puros. Decisão: tipos e interface (`PerfilFonte`) no `ai`; o `AppModel` monta o perfil a partir de `characterChoices`, do catálogo e da ficha, no mesmo padrão de `openingNpcIds`.
5. **Classe de Malditos (100 conceitos)** e **afinidade elemental** também fazem parte do perfil e não estavam no plano; entram no PF-01 como `marcas` (só rótulos).
6. **Híbrido e mestiço livre** excluem raça/sub-raça na ficha; o resolvedor deve tratar `mixedRaceIds` e `hybridRaceIds` como origens múltiplas.

## 4. Pendências de decisão

As do §5 do plano continuam abertas; a 1 (quem escreve a tabela) ficou menor pelo achado 1.
