# WINNER — Competições internacionais e carreira de seleções

## Estado desta etapa

A fundação Room 10 → 11 separa competições de seleções das competições de clubes. Não reutilizar `CompetitionEntry.teamId` para armazenar IDs de seleções: os domínios têm cadastros e identificadores independentes.

## Modelo persistido

- `InternationalCompetition`: nome, confederação, tipo, gênero, categoria etária, temporada, tamanho dos grupos, classificados, ida/volta e regras de mata-mata.
- `InternationalCompetitionEntry`: inscrição única de uma seleção por competição e grupo.
- `InternationalCompetitionMatch`: mandante, visitante, fase, grupo, rodada, data, placar, pênaltis, chave e perna.
- `NationalTeamAppearance`: fonte oficial das estatísticas individuais de carreira internacional.

## Geração esportiva

1. **Eliminatórias:** pools por confederação com calendário round-robin, turno único ou ida e volta.
2. **Grupos:** mesma geração round-robin, com grupos independentes e bye automático para grupos com número ímpar de seleções.
3. **Mata-mata:** cruzamento do primeiro colocado de um grupo com o segundo do grupo pareado. Esta versão gera a rodada inicial; progressão automática das fases seguintes depende dos resultados e será implementada depois.
4. A geração de uma fase substitui a fase anteriormente gerada na mesma transação, evitando duplicação quando o comando é repetido.

## Estatísticas de carreira

A consulta agrega, por seleção, somente aparições efetivamente registradas:
- jogos, titularidades e minutos;
- gols, assistências e cartões;
- média das avaliações disponíveis.

Uma convocação sem entrada em campo não conta como partida. Os valores são derivados dos registros de aparição; nenhum número é estimado.

## Próximas validações e extensões

- Testar a migração 10 → 11 em banco legado e preservar os dados anteriores.
- Testar grupos, eliminatórias, ida/volta, bye, cruzamentos e repetição da geração.
- Testar agregação por jogador e seleção, incluindo múltiplas seleções/categorias quando elegíveis.
- Avançar automaticamente oitavas/quartas/semifinais/final com base em resultados, prorrogação e pênaltis.
- Implementar desempates configuráveis por competição e regras específicas de confederação.
- Vincular partidas internacionais ao calendário global e ao serviço de conflitos.
- Criar teste integrado ponta a ponta: competição → inscrições → partidas → convocação/aparição → carreira → calendário.

## Limites explícitos

Sem interface nesta etapa. Não há ranking FIFA, regulamentos oficiais completos, sorteio com potes/restrições geográficas, nem progressão automática de todas as rodadas eliminatórias.
