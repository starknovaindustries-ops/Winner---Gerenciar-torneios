# WINNER — Fluxos funcionais do Sistema de Federações

Status: especificação funcional para o modo BOTH.
Relacionamento: complementa `docs/FEDERATION_SYSTEM_ARCHITECTURE.md`.
Regra de escopo: este documento define comportamento e transições de dados; não define telas nem altera a interface mapeada pelo usuário.

## 1. Separação obrigatória dos conceitos

O sistema não pode tratar estes conceitos como se fossem a mesma coisa:

1. **Organização esportiva:** entidade que governa, reconhece, administra ou organiza atividades.
2. **Hierarquia institucional:** relação administrativa entre organizações (ex.: uma associação regional vinculada a uma nacional).
3. **Filiação:** vínculo de uma organização ou clube com outra organização, com validade e histórico.
4. **Competição:** torneio ou liga com identidade e formato próprios.
5. **Autoridade da competição:** organização que organiza, administra, reconhece ou licencia aquela competição.
6. **Inscrição na temporada:** participação de um clube/seleção em uma edição específica da competição.
7. **Divisão:** nível esportivo de uma liga, não um nível da hierarquia federativa.

Uma alteração em um desses vínculos não pode alterar automaticamente os demais. Exemplo: transferir um clube de associação regional não o inscreve nem o remove automaticamente de uma competição, a menos que uma regra explícita determine isso.

## 2. Fluxo de criação do universo BOTH

1. Usuário cria ou abre um universo.
2. O universo recebe modo BOTH.
3. O sistema disponibiliza dois catálogos separados: estruturas de referência (REAL) e estruturas personalizadas (CUSTOM).
4. O usuário pode importar uma estrutura de referência, criar uma estrutura própria ou combinar as duas.
5. Cada organização recebe origem REAL_REFERENCE, CUSTOM ou IMPORTED.
6. A personalização de uma organização importada cria um registro de alteração/auditoria; não apaga sua referência de origem.
7. O sistema valida duplicidade e vínculos antes de confirmar a operação.
8. A operação é salva em transação; se qualquer validação falhar, nada é parcialmente gravado.

**Resultado:** um único universo pode conter organizações reais e fictícias sem misturar suas identidades nem exigir que todas sigam o mesmo desenho.

## 3. Fluxo de importação de estrutura real

1. Selecionar pacote de estrutura e sua versão.
2. Validar schemaVersion, país, siglas, referências externas, tipos e relações.
3. Montar prévia lógica do que será criado, atualizado, ignorado ou apontado como conflito.
4. Deduplicar primeiro por externalReference; na ausência dela, usar combinação de país, tipo e sigla como alerta, nunca como equivalência automática definitiva.
5. Preservar organizações já personalizadas pelo usuário.
6. Aplicar a importação em transação.
7. Registrar pacote, versão, origem, data e resultado no log de auditoria.
8. Reimportar o mesmo pacote não pode duplicar registros.

Conflitos não resolvidos exigem escolha explícita de mesclar, manter ambos ou ignorar. Não substituir silenciosamente dados locais.

## 4. Fluxo de criação de organização personalizada

1. Criar organização com nome, tipo, universo e origem CUSTOM.
2. Definir país/região quando aplicável; esses campos são metadados, não determinam automaticamente a hierarquia.
3. Opcionalmente selecionar organização relacionada.
4. Escolher o tipo de relação: SUBORDINATE_TO, MEMBER_OF, RECOGNIZED_BY, DELEGATED_AUTHORITY_TO ou COOPERATES_WITH.
5. Validar autorrelacionamento, duplicidade e ciclos para relações hierárquicas.
6. Definir data inicial e, quando aplicável, data final.
7. Confirmar a operação e registrar auditoria.

A criação de uma organização não cria automaticamente ligações com FIFA, confederação, federação nacional ou qualquer outra entidade.

## 5. Fluxo de alteração da hierarquia institucional

1. Selecionar organização e relação que será alterada.
2. Encerrar a relação anterior com data final; não apagar o histórico.
3. Propor nova relação com tipo e período de validade.
4. Validar ciclos apenas no grafo SUBORDINATE_TO; relações de cooperação ou reconhecimento não são tratadas como subordinação.
5. Verificar se a mudança afeta competências delegadas ou autoridades de competições ativas.
6. Se afetar uma competição em andamento, exigir decisão explícita sobre manter a autoridade anterior até o fim ou transferir a autoridade a partir de uma data.
7. Confirmar tudo em transação e registrar auditoria.

A troca de organização superior não deve mover clubes, jogadores, inscrições ou competições automaticamente.

## 6. Fluxo de filiação de clube

1. Selecionar clube e organização que receberá a filiação.
2. Validar se a organização aceita clubes e se o clube atende aos critérios configurados.
3. Verificar filiação ativa incompatível no mesmo escopo e período.
4. Permitir múltiplas filiações somente quando a política do universo ou a regra da organização permitir.
5. Criar registro com tipo, número/código, data inicial e status.
6. Em transferência de filiação, encerrar o vínculo anterior e criar o novo; não sobrescrever o histórico.
7. Validar se licenças ou registros exigidos permanecem válidos.
8. Registrar a operação em auditoria.

Filiação federativa não é contrato de jogador, transferência de atleta ou inscrição em campeonato.

## 7. Fluxo de criação e autoridade de competição

1. Criar a competição como entidade independente da organização.
2. Definir tipo (liga/copa), formato e regras.
3. Associar uma ou mais organizações à competição por papéis explícitos:
   - OWNER: titular da competição;
   - ORGANIZER: responsável pela operação;
   - SANCTIONING_BODY: entidade que reconhece/sanciona;
   - LICENSING_BODY: entidade que verifica licenças.
4. Validar permissões e conflitos de autoridade.
5. Definir vigência dos papéis.
6. Salvar a competição e as autoridades em uma transação.

A mesma organização pode acumular papéis. Organizador e entidade sancionadora podem ser diferentes. Não presumir que a federação nacional organiza toda competição disputada no país.

## 8. Fluxo de temporada, divisão e inscrição de clubes

1. Criar temporada vinculada à competição.
2. Definir divisões esportivas da temporada (quando a competição for estruturada em níveis).
3. Configurar regras, critérios de elegibilidade, licenças exigidas e datas de inscrição.
4. Congelar uma versão das regras aplicáveis à temporada.
5. Selecionar clubes/seleções para inscrição.
6. Validar filiação, licença, elegibilidade e janela de inscrição conforme as autoridades competentes.
7. Criar inscrição de temporada (CompetitionEntry) com status próprio: pendente, aprovada, rejeitada, suspensa ou retirada.
8. Só depois da aprovação a equipe pode entrar no sorteio/geração de calendário.
9. Mudanças posteriores em regras ou filiação não reescrevem automaticamente inscrições já aprovadas; revalidar apenas por ação/regra explícita.

**Importante:** divisão é nível esportivo; federação/associação é nível institucional. Não criar promoção ou rebaixamento de uma organização quando o que mudou foi a divisão de um clube.

## 9. Fluxo de promoção e rebaixamento entre divisões

1. Encerrar a temporada e confirmar resultados.
2. Calcular posições e vagas de acesso/rebaixamento conforme o regulamento congelado.
3. Gerar propostas de movimentação por clube.
4. Aplicar critérios adicionais previstos (licença, elegibilidade, sanções, desistência ou vagas especiais).
5. Resolver vagas não preenchidas por regra explícita, sem escolher clubes arbitrariamente.
6. Confirmar a composição da temporada seguinte.
7. Registrar o histórico da movimentação e preservar a temporada encerrada.

Promoção/rebaixamento altera a divisão esportiva do clube na competição; não altera sua filiação federativa.

## 10. Fluxo de regulamento e mudança de regra

1. Organização competente cria um conjunto de regras.
2. Publica uma versão com autor, data de vigência e escopo.
3. Competição/temporada seleciona a versão aplicável.
4. Ao iniciar a temporada, a versão é congelada como referência.
5. Alteração posterior cria nova versão.
6. A nova versão só vale para temporadas/competições dentro de sua vigência; mudanças retroativas exigem exceção formal auditada.
7. Resultados históricos continuam associados à regra que estava vigente.

## 11. Fluxo de suspensão, sanção e recurso

1. Registrar processo com entidade investigada, órgão competente e fundamento normativo.
2. Validar competência do órgão julgador.
3. Registrar decisão com escopo, início, fim, sanção e regra/versionamento aplicado.
4. Aplicar efeitos somente ao escopo definido (clube, jogador, dirigente, organização, competição ou temporada).
5. Permitir recurso e registrar instância, prazo, decisão e efeito suspensivo quando previsto.
6. Encerrar a sanção sem apagar o processo.
7. Recalcular elegibilidade ou classificação somente quando o regulamento determinar.

Não aplicar sanção global a todas as competições por padrão.

## 12. Fluxo de dissolução ou desativação de organização

1. Verificar relações, filiações, autoridades de competições, licenças e processos em aberto.
2. Bloquear exclusão física se houver histórico referenciado.
3. Definir sucessora, transferência de competência ou encerramento de atividades quando aplicável.
4. Encerrar relações e mandatos com datas efetivas.
5. Marcar organização como DISSOLVED ou SUSPENDED.
6. Preservar documentos, resultados, inscrições e histórico.
7. Registrar auditoria.

## 13. Fluxo de migração das federações legadas

A migração deve preservar o comportamento atual antes de expandir os fluxos.

1. Criar snapshot do banco e contagens das tabelas `federations`, `league_divisions`, `competitions` e respectivas referências.
2. Criar `Universe` padrão para os dados existentes, sem mudar o significado atual.
3. Criar uma `SportsOrganization` correspondente a cada `Federation` legada.
4. Criar `FederationLegacyMap` com relação 1:1 entre ID antigo e ID novo.
5. Não remover `federations`, `federationId` nem alterar chaves antigas nesta etapa.
6. Validar contagens, IDs, chaves estrangeiras e consultas antigas.
7. Só depois adaptar leitura/escrita por repositório, mantendo compatibilidade durante a transição.
8. Uma etapa futura poderá migrar referências de competição/divisão para autoridades/organizações; não fazer isso junto com a primeira migração.
9. Em caso de falha, a transação deve reverter integralmente.

## 14. Cenários mínimos de teste

- Criar universo BOTH e misturar organização REAL_REFERENCE com CUSTOM.
- Importar duas vezes o mesmo pacote sem duplicar organizações.
- Criar relação hierárquica válida.
- Rejeitar autorrelacionamento e ciclo indireto.
- Aceitar relação COOPERATES_WITH bidirecional sem tratá-la como ciclo hierárquico.
- Encerrar relação antiga e criar nova preservando datas.
- Filiação de clube sem inscrição automática em competição.
- Bloquear filiação incompatível no mesmo período quando a política proibir múltiplas.
- Permitir múltiplas filiações quando explicitamente configuradas.
- Competição com organizador diferente do órgão sancionador.
- Rejeitar inscrição fora da janela ou sem licença quando exigida.
- Promoção/rebaixamento sem alteração de filiação federativa.
- Nova versão de regulamento sem alterar temporada encerrada.
- Sanção limitada ao escopo definido e com recurso rastreável.
- Impedir exclusão física de organização com histórico.
- Migração legada preservando contagens e referências.

## 15. Fora de escopo desta etapa

- Qualquer alteração de interface, navegação, componentes ou telas.
- Remoção de tabelas/colunas legadas.
- Alteração automática de filiação de clubes.
- Geração de calendários de competição nesta implementação.
- Reescrita dos fluxos de transferência de jogadores.
- Publicação ou sincronização de dados reais externos sem pacote validado.

A implementação só começa depois que os fluxos acima forem refletidos nos casos de uso e testes de domínio. A arquitetura não deve ser traduzida diretamente em telas nem em uma migration única.


## 16. Implemented organization-to-competition administration flow

Schema version 13 introduces the first persisted connection between international competitions and the organization system.

1. An international competition keeps its existing identity, format, entries and matches.
2. The competition may receive an `adminOrganizationId` pointing to an active organization in the same WINNER universe.
3. Existing competitions migrate with no administrator assigned; no organization is guessed from the old `confederationCode`.
4. The current administrator may delegate `COMPETITION_ADMINISTRATION` to another organization for a defined period.
5. Replacing the administrator requires an active delegation covering the competition and date of transfer.
6. Memberships are recorded separately for organizations, clubs, national teams and country references.
7. Ending a membership closes the historical record instead of deleting it.
8. Continental confederations and national associations are created as ordinary organizations with their respective organization types; the system does not impose a fixed global hierarchy.

### Migration 12 → 13 acceptance scenarios

- Existing international competition ID, name, confederation code, format and status remain unchanged.
- Existing competitions receive a nullable administrator field and remain unassigned.
- Membership and delegation tables are created with their indexes.
- Membership and delegation rows can be inserted without changing competition entries or match records.
- A simulated migration failure rolls back the new tables and administrator column.
- No UI, screen or navigation file is modified.
