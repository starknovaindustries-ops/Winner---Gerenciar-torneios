# Fases de competição e catálogo (Room 9 → 10)

## Modelo
Cada competição tem uma lista ordenada de **fases** (`competition_stages`):

| type | O que faz | Campos usados |
|---|---|---|
| `GROUPS` | Sorteio por potes + todos contra todos em cada grupo | `groupCount`, `teamsPerGroup` (informativo), `advance`, `homeAway` |
| `LEAGUE` | Pontos corridos | `homeAway` (turno e returno), `advance` (0 = todos seguem) |
| `KNOCKOUT` | Chave eliminatória; aceita qualquer número de equipes (byes para os melhores cabeças de chave) | `homeAway` (ida e volta), `singleFinal` (final em jogo único) |

`matches` ganhou: `stageId`, `groupName`, `leg`, `tieNumber`, `homePenalties`, `awayPenalties`.
Rodadas do mata-mata usam `stage = "KO_<equipes na rodada>"` (`KO_16`, `KO_8`, `KO_4`, `KO_2`).
Jogos de grupo usam `stage = "GROUP"`; ligas novas usam `"REGULAR"`. Bye = partida com status `BYE_PASSE` (mandante = visitante).

## Como avançar uma temporada
`CompetitionStageService.advance(database, seasonId)` dá um passo por chamada:
gera a próxima fase, ou a próxima rodada do mata-mata, quando tudo antes está `FINALIZADA`.
Se faltar resultado (ou houver empate no agregado sem pênaltis), devolve uma mensagem dizendo o que falta.
Ao terminar devolve `finished = true` e o `championId`.

- Participantes iniciais = inscrições da temporada, da mais antiga para a mais recente (ordem = cabeça de chave).
- Prorrogação: lance o placar já com os gols dela. Pênaltis: `recordResultWithPenalties` na última partida do confronto.
- Grupos → mata-mata: com 2 classificados e nº de grupos potência de 2, cruza 1ºA x 2ºB / 1ºB x 2ºA; nos demais casos usa cabeças de chave (1ºs, depois 2ºs).
- Não implementado ainda: critério de gols fora, confronto direto como desempate, fase suíça (nova Champions).

## Catálogo
`CompetitionCatalogSeed` cadastra as competições de `Competições_Clubes_1v.txt`, com fases padrão editáveis.
Categorias novas: `CONTINENTAL` e `SUPERCOPA_CLUBES` (não alteram a vaga da Supercopa dos Campeões, que continua só com `LIGA`/`COPA`).
Federações novas: CONMEBOL, UEFA, CONCACAF, AFC, CAF, OFC (sob FIFL), AFA (sob CONMEBOL) e FFF (sob UEFA).
