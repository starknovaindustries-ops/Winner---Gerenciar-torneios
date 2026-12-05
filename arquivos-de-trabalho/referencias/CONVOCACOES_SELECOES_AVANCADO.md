# Convocações de seleções — arquitetura avançada WINNER

**Versão:** 0.1 — fundação de domínio e persistência  
**Branch:** `feature/advanced-national-team-callups-v1`  
**Escopo:** seleções masculinas e femininas, categorias de base e principal, amistosos e torneios.  
**Interface:** não incluída nesta etapa; a interface será definida pelo responsável pelo mapeamento visual do WINNER.

## 1. Objetivo

Construir um sistema de gestão de seleções inspirado em simuladores de gestão de futebol, sem reduzir convocação a uma simples lista. O módulo precisa administrar elegibilidade, observação, pré-lista, convocação final, respostas dos atletas, dispensas, substituições, comissão técnica, calendário internacional e histórico estatístico.

A recomendação automática é uma ferramenta da comissão técnica. A decisão final permanece manual e auditável.

## 2. Estrutura de dados Room — versão 9

A migração incremental `8 → 9` adiciona `birthDateEpochMillis` em `players` e as tabelas:

- `national_teams`: identidade da seleção, país, categoria masculina/feminina, confederação, escudo, treinador e associação.
- `player_nationalities`: múltiplas nacionalidades por atleta, base jurídica, estado de elegibilidade e eventual troca de associação.
- `national_team_campaigns`: campanha de convocação, categoria, competição/temporada, janela, prazo, limite do elenco e estado.
- `national_team_callups`: participação do jogador na pré-lista ou lista final, situação, número e função.
- `national_team_callup_events`: trilha imutável de alterações, decisões, motivos e autor.
- `player_availability`: lesões, suspensões e indisponibilidades com intervalo de validade.
- `national_team_staff`: treinador e comissão técnica por função e período.
- `national_team_fixtures`: amistosos e partidas de torneios.
- `national_team_appearances`: titularidade, minutos, gols, assistências, cartões e nota.

Não há conversão automática do texto legado `Player.nationality` para elegibilidade oficial. Os códigos de país e a documentação de elegibilidade precisam ser normalizados e confirmados para evitar convocar atleta inelegível por inferência de texto.

## 3. Elegibilidade internacional

Cada vínculo atleta-país tem:
- Código de país de três letras.
- Base de elegibilidade: nascimento, ascendência, residência ou naturalização.
- Estado: `PENDING`, `CONFIRMED`, `INELIGIBLE`.
- Troca esportiva: `NOT_REQUIRED`, `PENDING`, `APPROVED`, `DENIED`.
- Data de aquisição e nota de origem.

O motor só recomenda atleta com elegibilidade `CONFIRMED` e troca `NOT_REQUIRED` ou `APPROVED`. Casos jurídicos complexos devem ser registrados/confirmados pelo jogo; o motor não tenta interpretar regras FIFA incompletas.

## 4. Fluxo de convocação

1. Observação e lista longa.
2. Pré-lista.
3. Convocação oficial.
4. Aceite ou recusa do atleta.
5. Controle de lesão, suspensão e disponibilidade.
6. Substituição de convocado por atleta elegível da lista de reservas, com evento histórico e atualização transacional.
6. Dispensa e substituição, com histórico.
7. Lista final e bloqueio da campanha.
8. Registro de presença e estatísticas por partida.
9. Histórico por atleta e seleção.

Estados iniciais de atleta: `SHORTLISTED`, `PRE_SELECTED`, `CALLED_UP`, `ACCEPTED`, `DECLINED`, `INJURED`, `SUSPENDED`, `RELEASED`, `REPLACED`, `REMOVED`.

## 5. Recomendação automática

`NationalTeamSelectionEngine` considera:
- Elegibilidade confirmada para o país selecionado e compatibilidade de categoria masculina/feminina.
- Troca esportiva aprovada, quando necessária.
- Indisponibilidade ativa.
- Data de nascimento e idade na data de referência para categorias com limite.
- OVR mínimo configurável.
- Limite total do elenco, limite de goleiros e banco de reservas configurável.
- Quantidade mínima por grupo posicional.

A ordenação atual é determinística por OVR, nome e ID. Isso é uma primeira base técnica; potencial, forma, minutos recentes, entrosamento tático, pé dominante, características e desempenho serão adicionados quando existirem dados confiáveis no modelo do jogador. O sistema informa vagas posicionais não preenchidas em vez de inventar atletas.

## 6. Comissão técnica e calendário

A persistência já prevê cargos e vigência da comissão técnica, além de partidas com adversário, mando, estádio, tipo e resultado. Próximas integrações:
- Calendário global do WINNER para evitar conflitos com clubes.
- Janelas internacionais e descanso obrigatório.
- Convocações de base sincronizadas com categorias Sub-23, Sub-20 e Sub-17.
- Amistosos, eliminatórias e fases finais.
- Histórico de partidas e estatísticas acumuladas.

## 7. Serviços e limites atuais

Implementados nesta fundação:
- Entidades e DAO Room.
- Migração de banco 8→9.
- Motor de recomendação por elegibilidade, idade, posição e OVR.
- Máquina de estados da convocação.
- Repositório transacional para criar campanha, gerar pré-lista, registrar eventos e confirmar lista final.

Ainda não implementados:
- Regras FIFA completas e automatizadas para mudança de associação.
- Scout com observações e relatórios.
- Forma e desempenho recente, potencial, moral e fadiga.
- Substituição automática por lesão/recusa; a substituição manual a partir da lista de reservas já tem serviço transacional.
- Sincronização efetiva com o motor de calendário e sistema de competições.
- Estatísticas de carreira internacional calculadas a partir das aparições.
- Interface e importação de seleções/jogadores.

## 8. Critérios de qualidade

- Toda alteração de convocação gera evento histórico.
- Uma campanha não pode conter o mesmo atleta duas vezes.
- Lista final respeita tamanho máximo e limite de goleiros.
- Elegibilidade pendente nunca é tratada como confirmada.
- Idade de base é calculada na data de referência da competição.
- Operações de lista e seus eventos são transacionais.
- A migração preserva todos os dados anteriores do jogador e das competições.
