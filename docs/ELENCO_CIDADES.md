# Elenco nomeado por cidade

Decisão de Alexandre (2026-12-15): 13 NPCs nomeados numa cidade é pouco. Cidade tem salão
de missões, taverna, biblioteca, ferreiro, curandeiro, guardas, crianças, senhoras, senhores
e muito mais gente para usar nas cenas.

## Arquivos

- `rules/src/main/resources/mundos/mythralis/elenco-<cidade>.txt` — elenco da cidade
  (modelo: `elenco-elarion.txt`, 91 NPCs nomeados em 13 estabelecimentos).
- `rules/src/main/resources/mundos/mythralis/elenco-molde-cidade.txt` — molde para
  ramificar: quais papéis toda cidade tem, mínimo por tamanho (pequena/média/grande/capital)
  e o que varia por reino.
- Parser: `CityCastParser` (`StoryBank.kt`). Auditor: `StoryCastAudit` (`StoryMonitors.kt`).

## Formato

```
estabelecimento|id|nome|lugar_gatilho|descricao|origem
npc|id|nome|papel|estabelecimento|lugar_gatilho|povo|idade|vivo|classe|nivel|reputacao|personalidade|rotina|relacoes|arco|gancho|origem
parceria|npc_a|npc_b|tipo|descricao|condicao_relacao
```

`relacoes` é `tipo:id;tipo:id` apontando para NPCs do próprio elenco (família, rivalidade,
dívida, chefia, amizade, mentoria...). `rotina` é simples, por período do dia. `arco` diz
como o recorrente envelhece e muda de papel ao longo das faixas 1→99. Origem: `canonico`
(já existia nos dados, não contradizer), `canonico-vinculado` (canônico ligado a
facção/cena da cidade sem cidade declarada), `novo-existente`, `novo`.

## Salão de missões

Estabelecimento central em toda cidade, onde fica o senhor das missões do sistema padrão
(caça/refino/aprimoramento e material com endereço passam por lá). É lugar social e de
cena-gatilho — caçadores esperando contrato, mensageiros, veteranos contando história,
novatos procurando grupo. **Não é quadro nem lista de missões para clicar**: as missões
continuam surgindo por cena e conversa dentro do mundo; o salão é um dos palcos principais
disso.

## Outros aventureiros

NPCs do elenco com classe, raça, nível e reputação próprios, que frequentam o salão e a
cidade. Cenas de parceria (fazer secundária junto, dividir recompensa), rivalidade
(disputar o mesmo contrato/caça), resgate mútuo, grupo temporário, traição ou lealdade
conforme a relação construída — declaradas nas linhas `parceria|` e nas relações. Eles
também progridem e podem virar lenda/NPC importante com o tempo, igual personagem antigo.

## Ligação com as 99

Nas secundárias da cidade (`secundarias-<cidade>.txt`), o campo `arquetipo` guarda o id do
NPC do elenco que apresenta a cena — nada de "caçadora do entorno" genérica. O auditor
reprova cena apresentada por quem não é NPC nomeado do elenco. Recorrente aparece em
várias faixas e envelhece pelo campo `arco`.

## Anti-repetição entre cidades

Nome completo, apelido e personalidade não repetem entre cidades.
`StoryCastAudit.auditDuplicates` confere nome normalizado e personalidade entre elencos:
mesma função com gente diferente passa; mesma pessoa com nome trocado reprova. Na
ramificação das outras 45 cidades, rodar o auditor contra todos os elencos já escritos
antes de aceitar a cidade nova.
