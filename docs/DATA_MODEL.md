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
Vínculo do jogador com o clube ou seleção, com datas de validade e informações de elenco. O histórico de vínculos deve ser preservado.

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
