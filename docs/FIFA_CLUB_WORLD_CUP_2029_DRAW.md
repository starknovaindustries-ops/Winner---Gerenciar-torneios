# WINNER — Sorteio da FIFA Club World Cup 2029

## Formato do torneio

A FIFA Club World Cup 2029 terá, nesta especificação do WINNER:

- 32 clubes participantes.
- 8 grupos: A, B, C, D, E, F, G e H.
- 4 clubes por grupo.
- 4 potes com 8 clubes cada.
- Um clube de cada pote em cada grupo.
- Fase de grupos em turno único: 3 partidas por clube.
- Os dois primeiros de cada grupo avançam às oitavas de final.
- Mata-mata: oitavas, quartas, semifinais e final.

## Formação dos potes

Os 32 clubes classificados serão ordenados pelo ranking de clubes do WINNER, calculado antes do sorteio, considerando critérios configuráveis como desempenho continental/nacional recente, títulos e força competitiva. O ranking e seus pesos deverão ser exibidos ao usuário e não podem ser alterados silenciosamente.

- Pote 1: posições 1–8 do ranking.
- Pote 2: posições 9–16.
- Pote 3: posições 17–24.
- Pote 4: posições 25–32.

A composição dos potes é recalculada para cada edição, usando os clubes efetivamente classificados.

## Procedimento do sorteio

1. Sortear os oito clubes do Pote 1, alocando um em cada grupo A–H.
2. Repetir para os potes 2, 3 e 4, nessa ordem.
3. Cada grupo recebe exatamente um clube de cada pote.
4. O sorteio deve ser aleatório, auditável e reproduzível a partir de uma semente registrada.
5. A interface deve mostrar os potes, as bolas sorteadas, os grupos em formação e o resultado final.

## Restrições por confederação

Como referência de procedimento, aplicar a regra de evitar clubes da mesma confederação no mesmo grupo, sempre que a composição dos 32 classificados permitir. A UEFA poderá ter até dois clubes por grupo. As demais confederações terão no máximo um clube por grupo.

Se as vagas classificadas produzirem uma combinação que torne essas restrições matematicamente impossíveis, o sorteio deve detectar o conflito, explicar a causa e solicitar uma regra de exceção aprovada; não deve ignorar a restrição silenciosamente.

A referência de procedimento é o sorteio final da Copa do Mundo FIFA 2026, que usa potes, grupos e restrições de confederação, com exceção específica para a UEFA. A adaptação para clubes e ranking WINNER é uma regra do jogo, não uma afirmação de que a FIFA adotará exatamente este regulamento em 2029.

## Exemplo ilustrativo de resultado

Os nomes abaixo são fictícios e servem apenas para demonstrar a distribuição. Não representam clubes classificados nem potes oficiais.

| Grupo | Pote 1 | Pote 2 | Pote 3 | Pote 4 |
|---|---|---|---|---|
| A | Clube 01 | Clube 10 | Clube 19 | Clube 28 |
| B | Clube 02 | Clube 11 | Clube 20 | Clube 29 |
| C | Clube 03 | Clube 12 | Clube 21 | Clube 30 |
| D | Clube 04 | Clube 13 | Clube 22 | Clube 31 |
| E | Clube 05 | Clube 14 | Clube 23 | Clube 32 |
| F | Clube 06 | Clube 15 | Clube 24 | Clube 25 |
| G | Clube 07 | Clube 16 | Clube 17 | Clube 26 |
| H | Clube 08 | Clube 09 | Clube 18 | Clube 27 |

## Integração com as classificatórias continentais

- Os clubes entram no sorteio da FIFA Club World Cup após conquistarem a vaga na classificatória continental.
- A regra de 8 clubes por liga nacional e 1 classificado por grupo pertence às classificatórias continentais.
- O Mundial final permanece com 32 participantes nesta especificação.
- Portanto, a quantidade de vagas continentais precisa ser limitada/distribuída de modo que o total final seja exatamente 32.
- O sistema não deve presumir que todos os vencedores de grupos continentais caberão no Mundial: se houver mais de 32, será necessária uma regra de distribuição de vagas ou uma fase adicional de seleção; se houver menos de 32, será necessário definir vagas adicionais.
- A distribuição das 32 vagas entre CONMEBOL, UEFA, CONCACAF, CAF, AFC e OCE permanece pendente de definição pelo usuário antes da implementação do gerador de classificados.

## Referência externa e distinção

A FIFA publicou os procedimentos do sorteio da Copa do Mundo de 2026: quatro potes, grupos de quatro e restrições de confederação, com até duas equipes UEFA por grupo. Fonte: https://www.fifa.com/pt/tournaments/mens/worldcup/canadamexicousa2026/articles/procedimentos-sorteio-final-copa-do-mundo-2026-potes.

Este documento adapta esses princípios ao formato de 32 clubes do WINNER e não representa regulamento oficial da FIFA para 2029.
