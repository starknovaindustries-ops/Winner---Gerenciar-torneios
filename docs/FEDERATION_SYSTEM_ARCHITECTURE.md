# WINNER — Arquitetura do Sistema de Federações

Status: arquitetura aprovada para o modo BOTH (estrutura real + estrutura personalizada).
Escopo: organizações mundiais, continentais, nacionais e regionais; governança; filiação; competições; regulamentos; calendário administrativo; licenciamento; disciplina; rankings e histórico.

## 1. Objetivo e princípios

O módulo Organizations será a fonte central de autoridade esportiva do WINNER. Ele deve representar quem governa, reconhece, organiza, licencia e disciplina o futebol em cada território ou universo.

Princípios:
- BOTH: oferecer estruturas de referência inspiradas no futebol real e permitir universos totalmente personalizados.
- Hierarquia flexível: não presumir que todos os países tenham a mesma quantidade de níveis ou o mesmo desenho administrativo.
- Separar organização, filiação, competição e regulamento. Uma federação não é uma liga, e uma liga não é uma divisão.
- Histórico imutável: mudanças de nome, liderança, vínculo ou regra não apagam fatos passados.
- Offline-first: Room/SQLite é a fonte de verdade; JSON é usado para importação, exportação e pacotes de estrutura.
- Integridade: alterações administrativas críticas devem ocorrer em transações e gerar auditoria.
- Compatibilidade: ampliar o esquema existente por migrations, preservando federações, divisões, clubes, seleções, competições e temporadas existentes.

## 2. Modos de universo

Cada universo de jogo/arquivo possui um modo:
- REAL: inicia com uma estrutura de referência baseada em organizações reais. Pode receber correções e personalizações autorizadas.
- CUSTOM: começa vazio ou com modelos genéricos; o usuário cria nomes, níveis, regras e vínculos.
- BOTH: disponibiliza os dois catálogos. O usuário escolhe importar a estrutura real, criar uma personalizada ou misturar organizações reais e fictícias no mesmo universo, desde que as regras de integridade sejam respeitadas.

A classificação REAL/CUSTOM é metadado de origem, não uma trava. Uma organização importada pode ser personalizada no universo, mantendo sua origem e histórico de alterações.

## 3. Hierarquia organizacional

Modelo visual de referência:

FIFA (mundial)
└── Confederações continentais (ex.: CONMEBOL, UEFA, CAF, AFC, CONCACAF, OFC)
    └── Federações nacionais (ex.: CBF, AFA, DFB, FA)
        └── Federações estaduais/regionais ou associações territoriais
            └── Ligas/associações locais, quando existirem

A hierarquia é configurável. Nem toda organização precisa ter pai; podem existir organizações independentes, órgãos especiais e estruturas com mais de um vínculo. O sistema não deve codificar nomes ou quantidade fixa de confederações, países, estados ou divisões.

Tipos de organização (enum extensível):
- WORLD_GOVERNING_BODY
- CONTINENTAL_CONFEDERATION
- NATIONAL_ASSOCIATION
- REGIONAL_ASSOCIATION
- STATE_ASSOCIATION
- LOCAL_ASSOCIATION
- LEAGUE_OPERATOR
- CUP_OPERATOR
- REFEREE_BODY
- DISCIPLINARY_BODY
- OTHER

Relações entre organizações (tabela própria):
- SUBORDINATE_TO: hierarquia administrativa.
- MEMBER_OF: filiação institucional.
- RECOGNIZED_BY: reconhecimento.
- DELEGATED_AUTHORITY_TO: delegação de competência.
- COOPERATES_WITH: cooperação sem subordinação.

Não inferir que MEMBER_OF e SUBORDINATE_TO são a mesma coisa. Uma organização pode ter uma relação hierárquica e outras relações institucionais paralelas.

## 4. Modelo de domínio e persistência

Entidades recomendadas para Room/SQLite:

### Universe
- id, name, mode (REAL/CUSTOM/BOTH), createdAt, active.
- Todas as organizações, competições e regras pertencem a um universo.

### SportsOrganization
- id, universeId, name, shortName, acronym, organizationType.
- countryCode ISO-3166-1 alpha-2 opcional; regionCode opcional.
- logoUri, bannerUri, foundedAt, dissolvedAt.
- originType (REAL_REFERENCE/CUSTOM/IMPORTED), externalReference opcional.
- status (ACTIVE/SUSPENDED/DISSOLVED), description.
- Não guardar a árvore inteira em JSON; usar relações normalizadas.

### OrganizationRelationship
- id, universeId, fromOrganizationId, toOrganizationId, relationshipType.
- validFrom, validUntil, status, notes.
- Impedir autorrelacionamento e ciclos em SUBORDINATE_TO.
- Permitir múltiplas relações válidas sem duplicar o mesmo vínculo ativo.

### OrganizationMembership
- id, organizationId, memberOrganizationId, membershipType.
- joinedAt, leftAt, status, membershipNumber.
- Histórico de entrada, suspensão, saída e readmissão.

### OrganizationOffice / OrganizationMandate
- cargo, pessoa/entidade titular, início e fim do mandato, situação.
- Suportar presidente, vice-presidente, secretário-geral, tesoureiro, conselho e comissões.
- Eleições e mandatos são históricos; nunca sobrescrever o mandato anterior.

### OrganizationCommittee
- comitê, competência, regulamento e período de validade.
- Exemplos: arbitragem, disciplina, ética, competições, registro de atletas.

### OrganizationRuleSet / OrganizationRuleVersion
- conjunto de regras e versões com effectiveFrom/effectiveUntil, status, authoringOrganizationId.
- regras publicadas não são editadas retroativamente; cria-se nova versão.
- guardar payload tipado/JSON versionado para regras variáveis, mantendo campos críticos relacionais.

### CompetitionAuthority
- competitionId, organizationId, authorityRole (OWNER/ORGANIZER/SANCTIONING_BODY/LICENSING_BODY).
- Permite copas organizadas por uma entidade e reconhecidas por outra.

### ClubAffiliation
- teamId, organizationId, affiliationType, joinedAt, leftAt, status, registrationCode.
- Um clube pode ter filiação histórica e, quando permitido, mais de uma associação relevante.
- A filiação não substitui a inscrição do clube em uma temporada.

### OrganizationLicense
- organizationId ou teamId, licenseType, seasonId opcional, status, issuedAt, expiresAt, conditions.
- Licenças administrativas e licenças de clubes devem ser distinguíveis.

### RegistrationWindow
- organizationId, scope (CLUB/PLAYER/COMPETITION), opensAt, closesAt, seasonId opcional, exceptionsPolicy.
- Regras de inscrição devem ser avaliadas pela autoridade competente.

### DisciplinaryCase / DisciplinaryDecision
- entidade investigada, órgão responsável, motivo, processo, decisão, sanção, datas, status e recurso.
- Sanções devem poder afetar clubes, jogadores, dirigentes e organizações.
- Uma decisão precisa apontar a regra/versão aplicada.

### OrganizationRanking / RankingSnapshot
- organização responsável, escopo, período, método/versão e posições.
- Snapshots preservam o ranking histórico; recalcular não apaga versões anteriores.

### OrganizationAuditEvent
- ator, ação, entidade, valores anteriores/novos, timestamp, motivo e origem.
- Usar para alterações de estrutura, filiação, regras, liderança, licença e sanção.

### Federation (compatibilidade)
A tabela atual federations deve ser tratada como legado/ponte durante a migração. Cada registro existente será associado a um SportsOrganization correspondente. federationId em Competition e LeagueDivision será migrado para organizationId quando seguro; IDs antigos serão mantidos até que todas as referências e migrations estejam verificadas. Não remover tabelas ou colunas antigas na primeira migration.

## 5. Relação com os módulos existentes

- Competitions: Competition mantém formato e identidade esportiva. CompetitionAuthority define quem administra, organiza, reconhece e licencia.
- LeagueDivision: passa a pertencer a uma organização/estrutura de liga e a uma competição, não diretamente a uma federação genérica para sempre. Preservar federationId na transição.
- Teams: Team continua representando clube ou seleção. ClubAffiliation conecta clubes às entidades administrativas; seleção nacional pode apontar para a associação nacional responsável.
- Players: inscrição de atleta e transferência permanecem separadas da elegibilidade e do registro federativo. Criar PlayerFederationRegistration se for necessário controlar registro federativo sem confundir com contrato de clube.
- Calendar: janelas de inscrição, eleições, sorteios, assembleias, prazos disciplinares e partidas podem gerar eventos administrativos; usar tipos de evento próprios.
- National teams: a associação nacional administra a seleção; a confederação organiza torneios continentais; FIFA ou outra entidade pode ser autoridade de competição.
- Rules: cada competição/temporada recebe uma cópia/versionamento das regras aplicáveis. Mudança futura não altera temporadas encerradas.

## 6. Regras de negócio essenciais

1. Uma organização não pode ser subordinada a si mesma, direta ou indiretamente.
2. Relações SUBORDINATE_TO ativas não podem formar ciclos.
3. Filiação possui datas e status; não apagar registros históricos.
4. Uma competição pode ter várias autoridades com papéis diferentes, mas somente uma autoridade principal por papel quando a regra do universo exigir.
5. Regulamento aplicado a uma temporada deve ser congelado/versionado ao iniciar a competição.
6. Abertura/fechamento de inscrições deve considerar fuso horário e exceções explícitas.
7. Suspensões e sanções precisam ter escopo, prazo, órgão emissor e regra fundamentadora.
8. Exclusão física de organização com histórico associado deve ser bloqueada; usar arquivamento/dissolução.
9. Mudança de nome ou logo não deve reescrever snapshots históricos de documentos/competições encerradas.
10. Importação de estruturas reais deve ser idempotente e detectar duplicatas por externalReference, país, tipo e sigla.

## 7. Serviços de domínio

- OrganizationHierarchyService: validar árvore, ancestralidade e relações.
- OrganizationMembershipService: filiação, suspensão, saída e readmissão.
- FederationStructureTemplateService: importar estruturas padrão reais ou modelos personalizados.
- OrganizationGovernanceService: eleições, cargos e mandatos.
- OrganizationRulesService: publicar e versionar regulamentos.
- CompetitionAuthorityService: atribuir autoridade, organização e reconhecimento.
- RegistrationWindowService: validar períodos e exceções de inscrição.
- OrganizationLicensingService: emitir, renovar, suspender e revogar licenças.
- DisciplinaryService: processos, decisões, sanções e recursos.
- RankingService: gerar snapshots e histórico.
- OrganizationAuditService: trilha de auditoria.

Serviços devem ser Kotlin puro no domínio sempre que possível; DAOs e Room ficam na camada de dados. ViewModels apenas coordenam casos de uso e expõem StateFlow. A interface existente não deve ser redesenhada como parte desta arquitetura.

## 8. Estrutura de pacotes sugerida

app/src/main/java/com/starknova/winner/
- data/organization/entity
- data/organization/dao
- data/organization/repository
- domain/organization/model
- domain/organization/service
- domain/organization/usecase
- feature/organizations
- feature/federations
- feature/governance
- feature/affiliations
- feature/licensing
- feature/discipline
- feature/organization_rules

Manter compatibilidade com os pacotes atuais durante a refatoração; não mover arquivos em massa no mesmo passo das migrations.

## 9. Índices, integridade e desempenho

- Índices em universeId, organizationType, countryCode, status.
- Índices compostos em fromOrganizationId/toOrganizationId/relationshipType/status.
- Índices em organizationId/memberOrganizationId/status para filiações.
- Índices em effectiveFrom/effectiveUntil para versões de regras e mandatos.
- Foreign keys com políticas explícitas; preferir RESTRICT para dados históricos.
- Operações de transferência de filiação, dissolução, mudança de hierarquia e publicação de regra devem ser transacionais.
- Consultas de árvore devem usar CTE recursiva do SQLite ou resolver a hierarquia no repositório com cache invalidável; nunca manter uma segunda árvore divergente.

## 10. Importação, exportação e dados padrão

Pacotes JSON versionados devem conter:
- schemaVersion, universe metadata, organizations, relationships, memberships, rule sets, competition authorities e referências de logos.
- IDs externos estáveis para deduplicação.
- Validação completa antes de gravar.
- Importação em transação; relatório de conflitos e opção explícita de mesclar ou ignorar.
- Exportação sem caminhos privados locais; logos podem ser incluídos no pacote ou referenciados por URI pública autorizada.

Dados iniciais:
- FIFA e confederações continentais como estrutura de referência.
- Federações nacionais e regionais podem ser importadas por pacotes separados.
- Não embutir uma lista supostamente completa e imutável no código. Permitir atualização de pacotes sem sobrescrever personalizações do usuário.
- Marcar dados de referência com fonte e data de atualização.

## 11. Migração do banco atual

A implementação deve ser incremental:
1. Criar testes de snapshot do schema atual e dos dados de federações/divisões/competições.
2. Adicionar Universe e SportsOrganization sem remover Federation.
3. Criar uma organização correspondente para cada Federation existente e tabela de mapeamento FederationLegacyMap.
4. Adicionar relações e vínculos novos; preencher referências com migração transacional.
5. Adaptar repositórios para ler o novo modelo e escrever nos dois modelos temporariamente, se necessário.
6. Migrar Competition e LeagueDivision para organizationId em etapa separada, validando contagens e integridade.
7. Somente após testes e verificação de referências, marcar campos antigos como deprecated. Não remover dados antigos sem uma migration posterior dedicada.

Nunca usar fallbackToDestructiveMigration em versões de produção.

## 12. Plano de implementação

Fase A — Fundação:
- Universe, SportsOrganization, OrganizationRelationship.
- Hierarquia e templates REAL/CUSTOM.
- Migração de Federation legado e testes de integridade.

Fase B — Administração:
- Membership, ClubAffiliation, cargos, mandatos e auditoria.
- Gestão de filiação e estrutura regional.

Fase C — Competições e regras:
- CompetitionAuthority, OrganizationRuleSet/Version.
- Vínculo entre federações, ligas, copas e temporadas.
- Congelamento de regras por temporada.

Fase D — Operação federativa:
- Janelas de inscrição, licenças, disciplina e recursos.
- Integração com calendário e notificações internas.

Fase E — Universo avançado:
- Rankings históricos, pacotes de importação/exportação, múltiplos universos e ferramentas de edição avançada.

## 13. Critérios de aceite

- Criar uma estrutura REAL padrão e navegar do nível mundial ao regional.
- Criar uma estrutura CUSTOM sem organizações predefinidas.
- Misturar organizações reais e personalizadas no modo BOTH.
- Validar e impedir ciclos hierárquicos.
- Permitir múltiplos vínculos institucionais sem duplicação de relação ativa.
- Filiação, mandato, regra e sanção preservam histórico.
- Competição pode ter organizador e entidade sancionadora distintos.
- Migração preserva todas as federações, divisões e competições já existentes.
- Importação repetida do mesmo pacote não duplica organizações.
- Todos os testes de domínio, DAO, migration e integração passam.
- Nenhuma mudança visual é incluída sem solicitação explícita.

## 14. Decisões ainda configuráveis por universo

- Permitir ou não filiações múltiplas de clubes.
- Exigir licença para disputar cada nível de competição.
- Quem pode criar competições e publicar regulamentos.
- Sistema de promoção/rebaixamento e acesso entre divisões.
- Regras de registro de atletas e janelas de transferências.
- Órgãos de recurso e instâncias disciplinares.
- Se rankings afetam sorteios, reputação ou vagas continentais.

Essas opções são políticas do universo e não constantes globais do aplicativo.


## Room persistence — schema version 12

The federation foundation is persisted independently from the legacy `federations` table:

- `federation_universes`: universe identity and mode (`REAL`, `CUSTOM`, `BOTH`).
- `sports_organizations`: user-created or imported international, continental, national, regional and competition organizations.
- `organization_relationships`: typed, time-bounded links between organizations.
- `legacy_federation_map`: stable one-to-one mapping from each legacy federation ID to its new organization ID.

### Migration 11 → 12 guarantees

- Creates the initial `WINNER Universe` in `BOTH` mode.
- Copies every existing federation to an organization, preserving the legacy numeric ID as the new organization ID.
- Creates one mapping row per legacy federation.
- Does not update, rename, delete or rebuild `federations`, `league_divisions`, `competitions`, `seasons` or their references.
- Leaves the new relationship table empty; no hierarchy is guessed during migration.
- The original logo and default flags remain intact on the legacy row.

The migration is registered after 10 → 11 and is covered by instrumented tests for ID/data preservation and transaction rollback.

### Independent international organizations

There is no hard-coded FIFA singleton or one-world-body restriction. The domain permits multiple independent `WORLD_BODY` organizations in the same `BOTH` universe. Names such as FIFA, FIFB and FIFAL are examples that can be created as separate records; they are not seeded automatically and do not receive an implied hierarchy. Any subordination, membership, recognition or cooperation must be explicitly configured.


## Room persistence — schema version 13

The next additive migration, 12 → 13, connects international competitions to the organization system without rewriting existing competition records.

- `international_competitions.adminOrganizationId`: nullable organization ID responsible for administering the competition. Existing competitions remain unassigned until explicitly configured.
- `organization_memberships`: time-bounded membership records for organizations, clubs, national teams and country references. Membership is independent from competition entry.
- `authority_delegations`: time-bounded authority grants from one organization to another, optionally scoped to one international competition and a typed authority scope.

### Authority rules implemented in the data layer

- A competition can be assigned an active organization as its administrator.
- Replacing an existing administrator requires an active `COMPETITION_ADMINISTRATION` delegation from the current administrator to the receiving organization.
- Only the current administrator can create a competition-specific delegation.
- Grantor and receiver must belong to the same universe and cannot be the same organization.
- Membership registration validates referenced organization, club or national team records.
- Ending membership preserves the row and records its end timestamp.
- FIFA, FIFB, FIFAL and other world bodies remain independent organization records. Continental confederations and national associations use the existing organization types; no fixed list is embedded in the database.

Migration 12 → 13 is additive: existing competition IDs, names, confederation codes, entries, matches and results are preserved. No UI changes are part of this implementation.
