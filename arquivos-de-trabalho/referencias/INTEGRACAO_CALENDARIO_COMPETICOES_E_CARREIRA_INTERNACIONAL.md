# Integração de seleções: calendário global, competições internacionais e carreira

**Versão:** 0.1 — arquitetura e critérios de integração  
**Branch:** `feature/national-team-calendar-international-stats`  
**Dependência:** PR #1 (mercado de transferências) → PR #2 (convocações)  
**Interface:** fora do escopo. A interface permanece sob mapeamento do responsável pelo WINNER.

## 1. Objetivo

A implementação inicial do índice está no PR #3; a interface permanece intencionalmente fora desta entrega.

Conectar o módulo de seleções ao restante do WINNER sem criar um calendário paralelo, sem duplicar partidas e sem misturar estatísticas de clubes com estatísticas internacionais.

A integração será feita em três camadas:
1. Calendário global como visão única de eventos do futebol.
2. Competições internacionais com participantes, fases, partidas e classificação de seleções.
3. Carreira internacional do jogador calculada a partir das aparições registradas em partidas oficiais e amistosos.

## 2. Calendário global

O índice inicial contempla jogos com data definida; partidas sem kickoff permanecem fora da agenda até receberem horário.

### 2.1 Fonte dos eventos

As tabelas atuais continuam sendo as fontes operacionais:
- `matches`: partidas de clubes, ligas e copas já existentes.
- `national_team_fixtures`: partidas de seleções e amistosos.
- `seasons` e `competitions`: contexto competitivo.
- `national_team_campaigns`: janela e campanha de convocação.

Será adicionada uma tabela de índice `calendar_events` para unificar consultas e ordenação cronológica. Cada evento terá:
- `sourceType` e `sourceId` como chave lógica única da origem.
- `eventType`, título, início, fim, fuso/offset, local e estado.
- Referências opcionais a competição, temporada, clube/seleção e campanha.
- Índices por início, tipo, competição e origem.

A tabela não será uma segunda fonte de resultado. Placar, escalação e estado esportivo continuam na partida de origem; o calendário espelha apenas os campos necessários para consulta e agenda. Toda criação, alteração, reagendamento ou cancelamento deverá atualizar a origem e o índice na mesma transação Room.

### 2.2 Conflitos entre clube e seleção

Um serviço de conflitos deverá verificar:
- Partidas de clubes no período de uma partida da seleção.
- Atletas convocados que ainda constam no elenco registrado do clube na data do jogo.
- Sobreposição entre janela de convocação, viagem/descanso configuráveis e partida do clube.
- Duplicidade de evento e reagendamento.

Os conflitos serão classificados como bloqueio ou aviso. A regra não apagará nem alterará partidas automaticamente. O usuário poderá resolver o conflito por decisão de calendário, respeitando o estado da competição.

### 2.3 Regras técnicas

- Datas armazenadas em epoch millis UTC; apresentação local é responsabilidade da camada de calendário.
- Intervalos tratados como [início, fim), evitando conflito falso em eventos consecutivos.
- Eventos sem horário confirmado podem ser armazenados como dia/horário pendente, sem inventar kickoff.
- Índice reconstruível a partir das tabelas de origem.
- Migração Room incremental 9 → 10; preservar todos os eventos e partidas existentes.

## 3. Competições internacionais de seleções

### 3.1 Participantes

A estrutura atual `competition_entries` é exclusiva de clubes (`teamId`) e não deve receber IDs de seleções. Será criada uma tabela independente `national_competition_entries` com:
- `seasonId`, `nationalTeamId`, grupo, cabeça de chave e status de inscrição.
- Índice único por temporada e seleção.
- Integridade validada pelo serviço de competição.

Isso permite reutilizar `competitions` e `seasons` para torneios de seleções sem misturar clubes e países.

### 3.2 Partidas e fases

A fundação atual `national_team_fixtures` será estendida com os campos necessários para competição:
- Seleção adversária referenciada quando conhecida.
- Temporada internacional, fase, grupo e rodada.
- Referência ao evento global de calendário.
- Estado, placar e mando preservados.

O serviço de competição deverá gerar e validar:
- Fase de grupos e classificação por pontos, saldo e gols pró, com critérios configuráveis.
- Eliminatórias, prorrogação e disputa de pênaltis como campos/estados próprios, sem reduzir empate de 90 minutos a vencedor.
- Ida e volta quando o formato exigir.
- Regras de inscrição, limites de elenco e elegibilidade por campanha.
- Avanço de fase e chaveamento determinísticos.

A partida internacional será registrada uma única vez. Os registros de campanha/seleção servirão para associar a partida ao contexto de cada equipe, sem criar dois jogos duplicados.

### 3.3 Formatos previstos

- Eliminatórias por pontos corridos.
- Fase de grupos + mata-mata.
- Mata-mata direto.
- Liga de seleções.
- Amistosos fora de competição.

A primeira entrega deve suportar grupos e mata-mata, mantendo os formatos como enumerações controladas e não como texto livre.

## 4. Estatísticas da carreira internacional

As estatísticas serão derivadas de `national_team_appearances` e dos jogos relacionados. O registro de aparição será a fonte dos números individuais; placar da partida será a fonte do resultado coletivo.

### 4.1 Estatísticas acumuladas

Por jogador:
- Jogos/convocações com participação (caps), titularidades e minutos.
- Gols, assistências, cartões amarelos e vermelhos.
- Nota média apenas quando houver avaliações válidas.
- Participações por seleção, categoria (principal/base), competição, temporada e tipo de partida.
- Títulos e campanhas, calculados a partir das temporadas/competições concluídas.

Não contar uma convocação como partida disputada. Não contar jogador relacionado sem minutos como cap, a menos que a regra de jogo defina explicitamente participação em campo.

### 4.2 Separação de carreira

As consultas devem distinguir:
- Seleção principal masculina/feminina.
- Categorias de base (Sub-23, Sub-20, Sub-17 e outras configuradas).
- Amistosos e partidas competitivas.
- Cada país/seleção representada pelo atleta.

A mudança de associação não apaga o histórico anterior. A carreira deve preservar a seleção e a categoria em que cada aparição ocorreu.

### 4.3 Dados ausentes e integridade

- Minutos, gols e assistências não podem ser inferidos de placar.
- Estatísticas desconhecidas permanecem nulas ou não registradas; zero significa dado confirmado igual a zero.
- Aparições únicas por partida, jogador e seleção.
- Correções de súmula devem manter trilha de auditoria.
- Totais de carreira são consultas/visões derivadas, não contadores editáveis duplicados.

## 5. Migração e compatibilidade

A próxima versão Room será 10, com migração incremental 9 → 10. A migração deverá:
- Criar `calendar_events` e seus índices.
- Criar `national_competition_entries`.
- Adicionar campos de competição/calendário necessários às partidas de seleções.
- Preservar os registros de campanhas, convocações, fixtures e appearances já existentes.
- Popular o calendário com partidas existentes de clubes e seleções, sem alterar placares, datas ou IDs.
- Ser testada a partir de um banco real versão 9 e em cenários de banco vazio.

Não substituir o banco Room por arquivos JSON/SQLite externos. Não usar migração destrutiva.

## 6. Serviços previstos

- `GlobalCalendarRepository`: consultas combinadas e sincronização transacional do índice.
- `CalendarConflictService`: detecção de choque entre jogos de clubes e janelas/partidas internacionais.
- `NationalCompetitionRepository`: inscrição, geração de calendário, classificação e avanço de fases.
- `NationalCareerStatsRepository`: consultas agregadas por jogador, seleção, categoria e competição.
- `NationalMatchReportService`: validação de súmula e atualização de aparições.

Os serviços não terão dependência de UI. A interface consumirá Flows/DTOs posteriormente, após mapeamento visual aprovado.

## 7. Plano de execução e testes

1. Concluir build, testes unitários, migrações e testes instrumentados dos PRs #1 e #2.
2. Implementar migração 9 → 10 e testar preservação dos dados.
3. Implementar índice de calendário e sincronização transacional de partidas existentes.
4. Implementar detecção de conflitos clube-seleção, incluindo casos sem conflito, conflito parcial e reagendamento.
5. Implementar inscrições de seleções em competições, grupos, tabela e mata-mata.
6. Integrar partidas internacionais ao calendário global.
7. Implementar estatísticas individuais e agregadas de carreira.
8. Testar regressão de calendário de clubes e de todas as migrações anteriores.

### Critérios de aceite

- Uma partida de clube e uma partida de seleção aparecem uma única vez no calendário global.
- Reagendar ou cancelar a partida atualiza o calendário na mesma transação.
- Uma falha no meio da sincronização não deixa evento órfão.
- Jogador convocado com jogo de clube sobreposto gera conflito identificável.
- Competição internacional não aceita equipe de clube em inscrição de seleção.
- Classificação e chaveamento são reproduzíveis com os mesmos resultados.
- Estatísticas de carreira batem com a soma das aparições e permanecem separadas por seleção/categoria.
- Migração 9 → 10 preserva todos os dados anteriores.
- Nenhuma alteração visual é incluída nesta etapa.

## Sincronização dos fluxos existentes e teste ponta a ponta

- A criação manual de partidas e o registro de placares encaminham-se por `FootballRepository`.
- O reagendamento, a retirada de data e a exclusão de partidas atualizam/removem o evento no mesmo fluxo transacional.
- A geração automática de jogos regulares, semifinais e final de liga também publica cada partida no índice global.
- Fixtures de seleções devem ser gravados por `NationalTeamFixtureRepository`, que sincroniza criação, edição, cancelamento e resultado.
- `CalendarConflictRepository` monta os participantes a partir de inscrições ativas dos clubes e convocações com estado `CALLED_UP` ou `ACCEPTED`; o motor puro calcula a interseção e a sobreposição temporal.
- O teste instrumentado `FootballInternationalLifecycleIntegrationTest` cobre transferência definitiva, transições reais de convocação, competição e calendário internacional, conflito clube-seleção, resultados, aparição, estatísticas de carreira e reagendamento que remove o conflito.
- Nenhuma composição visual foi alterada; somente as ações existentes de gravação de partida/placar foram redirecionadas para o repositório sincronizado.

A aprovação final depende da conclusão da compilação e dos testes instrumentados no GitHub Actions.
