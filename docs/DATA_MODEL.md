# Modelo de dados inicial

Este documento descreve o modelo conceitual. Os nomes e campos finais das entidades Room serão definidos durante a implementação.

## Organizações esportivas

### Confederation
Organização continental ou internacional, como FIFA, UEFA ou CONMEBOL.

### Federation
Entidade nacional ou regional vinculada a uma confederação quando aplicável, como CBF ou DFB.

Uma organização pode administrar ou reconhecer competições. A hierarquia deve ser flexível para contemplar estruturas diferentes entre países e continentes.

## Competições

### Competition
Representa uma liga ou copa, com nome, tipo, organizador e regulamento padrão.

### Season
Edição/temporada de uma competição, com período, status e configurações próprias.

### CompetitionEntry
Vínculo entre uma equipe e uma temporada, incluindo situação de inscrição.

### Stage e Group
Etapas e grupos de uma temporada, como fase de grupos e mata-mata.

## Equipes e atletas

### Team
Entidade comum para clubes e seleções, diferenciada por um tipo. Deve conter nome e identificação esportiva; campos específicos podem ser complementados conforme o tipo.

### Player
Cadastro do atleta, com nome esportivo e dados cadastrais necessários.

### TeamPlayer
Vínculo entre jogador e equipe, com datas de início e fim, número da camisa, situação no elenco e função/posição quando aplicável. Um jogador pode ter vários vínculos ao longo da carreira, e o histórico nunca deve ser sobrescrito ou apagado quando ocorrer uma transferência.

O modelo deve permitir:
- Passagens por vários clubes em sequência.
- Transferências definitivas e empréstimos, com clube de origem e destino.
- Retorno ao clube de origem após o fim de um empréstimo.
- Vínculos simultâneos com um clube e uma seleção, sem confundir convocação com transferência.
- Histórico de vínculos encerrados e vínculo atual.

Quando necessário, uma entidade **PlayerTransfer** poderá registrar a movimentação em si, incluindo jogador, equipe de origem, equipe de destino, tipo (definitiva ou empréstimo), datas e status. O vínculo TeamPlayer representa a inscrição/permanência do atleta em cada equipe; PlayerTransfer registra a operação de transferência.

## Regulamento

### CompetitionRules
Configuração versionada por temporada, incluindo:
- Pontos por vitória, empate e derrota.
- Critérios e ordem de desempate.
- Número de turnos.
- Formato da competição.
- Quantidade de classificados.
- Regras de prorrogação e pênaltis.

## Calendário e partidas

### Match
Partida vinculada a uma temporada/fase, com mandante, visitante, data/hora, estádio opcional, status e placar.

### MatchEvent (futuro)
Eventos da partida, como gols e cartões, caso o escopo evolua para súmulas detalhadas.

O calendário deve permitir criação manual e geração automática. O gerador precisa respeitar disponibilidade, intervalos mínimos e conflitos de equipes.

## Classificação

A classificação deve ser calculada a partir dos resultados e das regras da temporada. Evitar tratar a tabela como fonte primária de verdade; resultados e regulamento são os dados de origem.

## Persistência

- Room/SQLite: entidades e relações centrais.
- JSON: importação/exportação, backup portátil e preferências flexíveis versionadas.
- Usar chaves primárias estáveis e integridade referencial.
- Planejar migrations para alterações futuras do banco.
