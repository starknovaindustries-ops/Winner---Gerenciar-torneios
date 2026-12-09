# WINNER — Sorteio da FIFA Club World Cup 2029

## Formato do torneio

A FIFA Club World Cup 2029 terá, nesta especificação do WINNER:

- 48 clubes participantes.
- 6 confederações continentais com 8 vagas cada: CONMEBOL, UEFA, CONCACAF, CAF, AFC e OCE.
- 12 grupos: A, B, C, D, E, F, G, H, I, J, K e L.
- 4 clubes por grupo.
- 4 potes com 12 clubes cada.
- Um clube de cada pote em cada grupo.
- Fase de grupos em turno único: 3 partidas por clube.
- Os dois primeiros de cada grupo e os 8 melhores terceiros colocados avançam às oitavas de final (32 clubes).
- Mata-mata: oitavas, quartas, semifinais e final.

## Formação dos potes

Os 48 clubes classificados serão ordenados pelo ranking de clubes do WINNER, calculado antes do sorteio, considerando critérios configuráveis como desempenho continental/nacional recente, títulos e força competitiva. O ranking e seus pesos deverão ser exibidos ao usuário e não podem ser alterados silenciosamente.

- Pote 1: posições 1–12 do ranking.
- Pote 2: posições 13–24.
- Pote 3: posições 25–36.
- Pote 4: posições 37–48.

A composição dos potes é recalculada para cada edição, usando os clubes efetivamente classificados.

## Procedimento do sorteio

1. Sortear os 12 clubes do Pote 1, alocando um em cada grupo A–L.
2. Repetir para os potes 2, 3 e 4, nessa ordem.
3. Cada grupo recebe exatamente um clube de cada pote.
4. O sorteio deve ser aleatório, auditável e reproduzível a partir de uma semente registrada.
5. A interface deve mostrar os potes, as bolas sorteadas, os grupos em formação e o resultado final.

## Restrições por confederação

- Cada confederação tem 8 clubes classificados.
- Evitar dois clubes da mesma confederação no mesmo grupo.
- Como há 12 grupos e apenas 8 clubes por confederação, cada confederação pode ocupar no máximo 8 grupos, sem necessidade de exceção por quantidade de vagas.
- O sorteio deve validar as restrições antes de confirmar cada alocação. Se uma combinação tornar o sorteio impossível, deve refazer a tentativa ou explicar o conflito; nunca ignorar as regras silenciosamente.

Essas regras de distribuição são regras do WINNER inspiradas em princípios de sorteios internacionais; não são apresentadas como regulamento oficial da FIFA para 2029.

## Exemplo ilustrativo de resultado

Os nomes abaixo são fictícios e servem apenas para demonstrar a distribuição. Não representam clubes classificados nem potes oficiais.

| Grupo | Pote 1 | Pote 2 | Pote 3 | Pote 4 |
|---|---|---|---|---|
| A | Clube 01 | Clube 13 | Clube 25 | Clube 37 |
| B | Clube 02 | Clube 14 | Clube 26 | Clube 38 |
| C | Clube 03 | Clube 15 | Clube 27 | Clube 39 |
| D | Clube 04 | Clube 16 | Clube 28 | Clube 40 |
| E | Clube 05 | Clube 17 | Clube 29 | Clube 41 |
| F | Clube 06 | Clube 18 | Clube 30 | Clube 42 |
| G | Clube 07 | Clube 19 | Clube 31 | Clube 43 |
| H | Clube 08 | Clube 20 | Clube 32 | Clube 44 |
| I | Clube 09 | Clube 21 | Clube 33 | Clube 45 |
| J | Clube 10 | Clube 22 | Clube 34 | Clube 46 |
| K | Clube 11 | Clube 23 | Clube 35 | Clube 47 |
| L | Clube 12 | Clube 24 | Clube 36 | Clube 48 |

## Integração com as classificatórias continentais

- Cada uma das seis confederações entrega exatamente 8 clubes classificados.
- Total de participantes no Mundial: 48.
- A regra de 8 clubes por liga nacional pertence à entrada das classificatórias continentais.
- A fase principal continental terá 8 grupos, com um campeão classificado por grupo.
- Os clubes entram no sorteio da FIFA Club World Cup após conquistarem a vaga continental.

## Referência e distinção

Este formato de 48 clubes, 12 grupos e avanço dos 8 melhores terceiros é a especificação do WINNER. Não representa regulamento oficial da FIFA para 2029.
