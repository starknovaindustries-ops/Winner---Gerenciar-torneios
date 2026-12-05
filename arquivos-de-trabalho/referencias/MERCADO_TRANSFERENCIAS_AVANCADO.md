# WINNER — Mercado de Transferências Avançado
**Documento vivo de arquitetura e requisitos**  
**Versão:** 0.3 — persistência Room iniciada  
**Status:** Em desenvolvimento — modelos de domínio, persistência Room, migração 7→8 e repositório transacional adicionados na branch de trabalho; validação CI em andamento.

## 1. Objetivo

Construir um mercado de transferências profundo, inspirado na complexidade de gerenciamento do Football Manager, integrado ao WINNER e capaz de funcionar offline.

O sistema deve simular o ciclo completo de movimentação de jogadores: interesse, observação, proposta, negociação entre clubes, negociação contratual com o jogador/agente, aprovação, registro e histórico.

O motor deve ser independente da interface Jetpack Compose. A interface apenas consulta dados e solicita ações aos serviços.

## 2. Princípios obrigatórios

1. **Fonte única de vínculo atual:** a inscrição ativa do jogador (PlayerRegistration) deve ser a referência para determinar seu clube atual. Evitar manter o mesmo vínculo em dois lugares sem sincronização transacional.
2. **Histórico imutável:** uma transferência concluída gera um registro histórico; não apagar nem reescrever movimentações antigas.
3. **Transações atômicas:** concluir uma transferência deve atualizar inscrição, histórico, contrato e finanças em uma única transação Room.
4. **Idempotência:** confirmar duas vezes a mesma operação não pode duplicar transferência, pagamento ou inscrição.
5. **Regras configuráveis:** janelas, limites, elegibilidade e condições devem variar por competição, federação e temporada.
6. **Offline-first:** negociações e movimentações básicas devem funcionar localmente.
7. **Sem interface presumida:** não alterar telas ou fluxos visuais até aprovação do mapa de interface pelo responsável pelo projeto.
8. **Compatibilidade:** ampliar o banco existente com migrações; não substituir o banco Room pelo arquivo de referência winner.db.

## 3. Tipos de movimentação

- Transferência definitiva com valor fixo.
- Transferência parcelada.
- Transferência com bônus e variáveis.
- Empréstimo simples.
- Empréstimo com taxa.
- Empréstimo com opção de compra.
- Empréstimo com obrigação de compra condicionada.
- Troca de jogadores (com ou sem compensação financeira).
- Jogador livre / fim de contrato.
- Pré-contrato, quando permitido pelas regras configuradas.
- Retorno de empréstimo.
- Promoção de jogador da base ao elenco principal.
- Rescisão contratual e liberação.
- Transferência com percentual de venda futura / cláusula de mais-valia.

Cada modalidade deve ter validações e eventos financeiros próprios.

## 4. Fluxo de negociação

1. Clube identifica jogador e registra interesse.
2. Clube pode observar o jogador e criar relatório de avaliação.
3. Clube comprador envia proposta ao clube vendedor (quando aplicável).
4. Clube vendedor aceita, recusa ou apresenta contraproposta.
5. Após acordo entre clubes, abre-se negociação contratual com o jogador/agente.
6. Jogador pode aceitar, recusar ou solicitar alterações.
7. Verificações finais: orçamento, folha salarial, janela, elegibilidade, limite de elenco e documentação.
8. A transferência é confirmada atomicamente.
9. A inscrição no novo clube passa a ser ativa na data definida.
10. Histórico, contrato, finanças e notificações são atualizados.

Estados possíveis da negociação: DRAFT, SUBMITTED, UNDER_REVIEW, COUNTER_OFFERED, CLUBS_AGREED, CONTRACT_NEGOTIATION, PENDING_APPROVAL, COMPLETED, REJECTED, WITHDRAWN, EXPIRED, CANCELLED.

A máquina de estados deve impedir transições inválidas. Uma proposta concluída não pode voltar a estado de rascunho.

## 5. Módulos de domínio propostos

| Módulo | Responsabilidade |
|---|---|
| TransferMarketEngine | Orquestrar operações e ciclo de vida |
| TransferWindowManager | Janelas e períodos de inscrição |
| TransferInterestManager | Interesse, alvos e listas |
| PlayerScoutingService | Observação e relatórios |
| TransferOfferManager | Propostas, respostas e contrapropostas |
| NegotiationEngine | Regras e transições de negociação |
| ContractNegotiationEngine | Salário, duração, bônus e cláusulas |
| PlayerContractManager | Contratos vigentes e vencimentos |
| LoanManager | Empréstimos, condições e retornos |
| TransferBudgetManager | Orçamento, parcelas e folha salarial |
| AgentSystem | Representantes, comissões e exigências |
| RegistrationService | Inscrição e elegibilidade do jogador |
| TransferHistoryManager | Histórico auditável |
| TransferAI | Decisões autônomas de clubes e jogadores |

## 6. Entidades e persistência — proposta inicial

Reutilizar as entidades existentes sempre que possível: Player, Team, PlayerRegistration e PlayerTransfer.

Entidades candidatas a adicionar (nomes provisórios):

- PlayerContract: contrato vigente ou histórico, clube, datas, salário, moeda, status e versão.
- TransferOffer: proposta formal entre clubes, tipo, valor, moeda, datas e estado.
- TransferOfferInstallment: parcelas de uma proposta.
- TransferBonus: bônus condicionais e eventos que os ativam.
- TransferNegotiation: negociação e participantes.
- NegotiationMessage: histórico de ofertas e respostas.
- PlayerAgent: agente/representante e relação com jogador.
- AgentMandate: mandato, validade e comissão acordada.
- LoanAgreement: clube de origem/destino, período, taxa, salário pago por cada clube, opção/obrigação de compra e condições.
- FutureSaleClause: percentual ou valor devido em venda futura.
- TransferWindow: período de inscrição por competição/federação/temporada.
- ClubTransferBudget: orçamento disponível e limites.
- TransferFinancialEvent: pagamentos, recebimentos, parcelas, bônus e comissões.
- ScoutingReport: avaliação observacional e data.
- TransferInterest: interesse de clubes em jogadores.
- TransferAuditLog: trilha de auditoria de mudanças relevantes.

Não criar todas as tabelas de uma vez. Confirmar primeiro os campos e relacionamentos com o esquema Room atual e as regras do projeto.

## 7. Contratos

O contrato deve suportar:

- Data de início e término.
- Salário por período e moeda.
- Bônus por partida, gol, assistência, título, promoção e metas configuráveis.
- Luvas / bônus de assinatura.
- Comissão de agente.
- Cláusula de rescisão.
- Opção de extensão.
- Papel prometido no elenco (se habilitado).
- Situação: proposto, ativo, expirado, rescindido ou substituído.

O histórico contratual deve ser preservado. Mudança salarial ou renovação gera nova versão ou novo registro, sem sobrescrever o contrato histórico.

## 8. Inteligência artificial do mercado

A IA deve tomar decisões com base em atributos e contexto, sem resultados aleatórios sem explicação.

### Clube comprador
Considerar necessidade por posição, qualidade do elenco, idade, potencial, orçamento, salário, reputação, estilo de jogo, profundidade do elenco e alternativas disponíveis.

### Clube vendedor
Considerar importância do jogador, duração do contrato, interesse do jogador, profundidade do elenco, valor estimado, situação financeira e momento da temporada.

### Jogador
Considerar salário, papel prometido, tempo de jogo, reputação do clube, nível da liga, competição continental, localização, adaptação, idade e objetivos de carreira.

### Agente
Considerar comissão, salário pretendido, duração, papel, reputação e oportunidades de mercado.

A decisão deve produzir motivos rastreáveis (ex.: proposta abaixo da avaliação, salário insuficiente, jogador não deseja sair, clube não tem reposição).

## 9. Avaliação e preço do jogador

Separar conceitos diferentes:

- **OVR:** capacidade atual calculada/importada do jogador.
- **Potencial:** projeção de desenvolvimento, se o jogo utilizar esse atributo.
- **Valor de mercado:** estimativa econômica.
- **Preço pedido:** valor definido pelo clube vendedor.
- **Valor da proposta:** valor efetivamente oferecido.
- **Salário:** remuneração contratual.

O valor de mercado não deve ser tratado como preço obrigatório. A estimativa pode considerar idade, qualidade, potencial, contrato restante, reputação, liga, desempenho, posição, demanda e situação financeira dos clubes.

A fórmula e os pesos ainda precisam ser definidos e testados; não presumir que OVR equivale a valor de mercado.

## 10. Regras, janelas e elegibilidade

As regras devem ser configuráveis por país, federação, competição e temporada.

Validar, quando habilitados:
- Janela de inscrição aberta ou exceção configurada.
- Idade mínima e máxima.
- Limite de jogadores inscritos.
- Limite de estrangeiros ou jogadores formados localmente.
- Regras de inscrição em competições específicas.
- Impedimento de atuar por dois clubes na mesma competição/temporada, conforme regra configurada.
- Situação contratual e autorização de transferência.
- Empréstimos: duração, quantidade e restrições.
- Regras especiais para base e jogadores livres.

Não codificar regras de uma liga como regra universal.

## 11. Economia e integridade financeira

Registrar separadamente:
- Valor fixo.
- Parcelas e vencimentos.
- Bônus condicionais.
- Taxa de empréstimo.
- Salário pago pelo clube de origem/destino.
- Comissão de agente.
- Percentual de venda futura.
- Luvas.
- Multas e rescisões.

O sistema deve distinguir orçamento de transferências, caixa disponível e folha salarial. Um compromisso futuro não deve ser contabilizado como pagamento já realizado.

## 12. Integração com outros sistemas WINNER

- PlayerRegistration: vínculo atual e elegibilidade.
- PlayerTransfer: histórico de movimentações, adaptando ou migrando com cuidado.
- PlayerRatingService: OVR e atributos, sem misturar OVR com preço.
- CompetitionEngine: inscrições e prazos de cada competição.
- CalendarEngine: janelas e datas de movimentação.
- MatchSimulationService: minutos, desempenho e eventos podem influenciar interesse e avaliação no futuro.
- Team: elenco, orçamento e necessidades do clube.

## 13. Segurança de dados e consistência

- Usar chaves estrangeiras e índices adequados.
- Definir restrição para apenas uma inscrição ativa por jogador, respeitando o modelo de dados.
- Usar transações Room para conclusão de transferências.
- Guardar identificador único da operação para impedir duplicidade.
- Validar saldo e compromissos antes de confirmar.
- Manter trilha de auditoria para cancelamentos e correções administrativas.
- Criar migrações incrementais e testes de banco.

## 14. Plano de implementação sugerido

| Fase | Entrega |
|---|---|
| 0 | Auditoria das entidades atuais e decisões de domínio |
| 1 | Contratos e vínculo atual do jogador |
| 2 | Janelas, elegibilidade e regras |
| 3 | Propostas, contrapropostas e máquina de estados |
| 4 | Conclusão de transferências e histórico |
| 5 | Empréstimos e cláusulas |
| 6 | Orçamentos, parcelas e finanças |
| 7 | Agentes e negociação contratual |
| 8 | IA de clubes e jogadores |
| 9 | Mercado internacional, regras por país e competições |
| 10 | Testes de integração, migrações e balanceamento |

## 15. Testes de aceitação essenciais

1. Uma transferência concluída altera o clube atual e cria histórico uma única vez.
2. Duplo toque/repetição de confirmação não duplica a operação.
3. Uma proposta recusada não altera inscrição nem finanças.
4. Empréstimo cria vínculo temporário e retorno restaura o clube de origem conforme o acordo.
5. Parcelas futuras não são descontadas integralmente do caixa como se já tivessem sido pagas.
6. Jogador sem contrato pode assinar como agente livre, se as regras permitirem.
7. Transferência fora da janela é bloqueada ou aceita apenas por exceção configurada.
8. A inscrição em competição verifica elegibilidade e prazo.
9. Falha no meio da confirmação reverte todas as alterações da transação.
10. Histórico de contratos e transferências permanece consultável após temporadas.

## 16. Decisões ainda pendentes

- O mercado será totalmente simulável por IA ou terá também modo manual/administrador?
- O jogo terá calendário contínuo com janelas por país ou temporadas isoladas?
- Agentes serão personagens individuais com personalidade e carteira de jogadores?
- Haverá orçamento e economia completos desde a primeira versão ou implantação gradual?
- Como serão definidas moedas, conversão e inflação?
- Quais regras reais de inscrição serão cadastradas primeiro?

## 17. Limites desta versão do documento

Este documento define visão, módulos e requisitos iniciais. Não afirma que essas entidades ou funcionalidades já estejam implementadas. Antes de alterar o banco, revisar o código Room atual, preservar compatibilidade e aprovar os campos definitivos. A interface permanece fora do escopo até o usuário fornecer e aprovar seu mapa.


## 18. Implementação iniciada — versão 0.2

Branch: `feature/advanced-transfer-market-foundation`.

Arquivos adicionados:
- `domain/transfer/TransferMarketModels.kt`: tipos de movimentação, status, moeda em unidades menores, parcelas, bônus, termos financeiros, proposta e termos contratuais com validações básicas.
- `domain/transfer/TransferNegotiationPolicy.kt`: máquina de estados explícita, com transições permitidas e estados terminais.
- `test/.../TransferNegotiationPolicyTest.kt`: testes unitários da máquina de estados, parcelas, jogador livre e validade contratual.
- Dependência JUnit 4 adicionada para executar os testes locais.

**Limites da entrega:** ainda não há tabelas Room, DAOs, migração, tela ou integração com o fluxo de transferências existente. A próxima etapa é revisar as regras de empréstimo e o modelo de contrato, depois desenhar a persistência sem duplicar o vínculo atual em `PlayerRegistration`. A compilação/testes devem ser confirmados pelo workflow do GitHub antes de considerar esta etapa validada.


### Complemento da implementação 0.2

Também foram adicionados:
- `LoanAgreementTerms.kt`: datas do empréstimo, divisão salarial entre os clubes, taxa e opção/obrigação de compra condicionada.
- `TransferWindowPolicy.kt`: validação determinística da janela usando instantes epoch em milissegundos e intervalo inclusivo.
- `TransferMarketRulesTest.kt`: testes das regras de empréstimo e janela.

O workflow `android-build.yml` foi ampliado para executar `gradle :app:testDebugUnitTest :app:assembleDebug`. O resultado ainda precisa ser observado no GitHub Actions.


## 19. Persistência Room — versão 0.3

Branch: `feature/advanced-transfer-market-foundation`. O esquema Room foi elevado da versão 7 para a 8 com migração incremental.

### Tabelas adicionadas
- `player_contracts`: contratos históricos, clube, vigência, salário, moeda, período, luvas, comissão e cláusula de rescisão.
- `transfer_offers`: proposta atual, jogador, clubes, modalidade, taxa, moeda e estado.
- `transfer_offer_revisions`: snapshots imutáveis numerados de cada proposta/contraproposta, com ator, valor, estado, mensagem e data.
- `loan_agreements`: origem/destino, vigência, taxa, divisão salarial e opção/obrigação de compra.
- `player_transfers.transferOfferId`: ligação opcional e única entre histórico legado e proposta que originou a movimentação. Registros antigos permanecem com valor nulo.

### Consistência e conclusão
`TransferMarketRepository` usa `RoomDatabase.withTransaction` para criar proposta + revisão inicial, registrar contrapropostas e concluir movimentações. A conclusão valida o clube atual contra `PlayerRegistration`, fecha a inscrição anterior, cria a nova inscrição, grava `PlayerTransfer`, persiste contrato/empréstimo quando fornecidos e atualiza o estado da proposta. Repetir a conclusão retorna o histórico existente em vez de duplicá-lo; falhas lançadas dentro da transação revertem o conjunto.

Para taxas em moedas diferentes de EUR, o campo legado `feeEur` recebe zero, pois não há conversão cambial implementada. O valor original e a moeda permanecem na proposta.

### Teste de migração
Foi adicionado teste Android que cria uma base de teste com a estrutura antiga de `player_transfers`, executa o SQL de migração 7→8 e verifica a preservação do registro antigo e a criação das quatro tabelas novas. O workflow também foi configurado para executar testes instrumentados em emulador Android, além dos testes unitários e APK debug.

### Limites desta entrega
- Ainda não há tela/integração de interface.
- Ainda não há processamento de parcelas, eventos financeiros, retorno automático de empréstimo ou conversão cambial.
- Contrato é persistido quando o chamador fornece os termos aceitos; a obrigatoriedade e regras de elegibilidade serão refinadas em serviço de domínio.
- O teste de migração verifica diretamente o script 7→8; a validação completa pelo Room e os testes de transação precisam ser confirmados pelo CI.
