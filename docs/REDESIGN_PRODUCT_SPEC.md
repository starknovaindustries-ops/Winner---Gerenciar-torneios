# WINNER — Redesign de produto e experiência

Status: planejamento aprovado para implementação  
Branch inicial: `feature/winner-redesign-foundation`  
Base preservada: Room/SQLite, entidades e regras de domínio existentes

## Objetivo

Transformar o WINNER em um gerenciador de futebol para Android com profundidade de simulação, navegação consistente e identidade visual própria. Não é uma simples troca de tema: a experiência, a arquitetura de apresentação e os fluxos serão reconstruídos sem descartar os dados e serviços de domínio já existentes.

## Direção visual

- Identidade: produto esportivo premium, escuro, alto contraste e acentos em verde-pitch/âmbar usados com moderação.
- Hierarquia: títulos claros, números esportivos em destaque, cartões compactos, tabelas legíveis e estados vazios úteis.
- Conteúdo real: escudos, bandeiras, competição, rodada, placar, forma recente e status; não usar imagens decorativas como substituto de dados.
- Movimento: transições curtas e feedback de ações; respeitar desempenho em aparelhos Android de entrada.
- Layout adaptável: rolagem correta, áreas de toque confortáveis e sem conteúdo cortado em telas pequenas.

## Navegação principal

1. **Início** — resumo da carreira/sessão: próximo compromisso, últimas notícias do universo do jogo, alertas, atalhos e visão da temporada.
2. **Competições** — federações, ligas, copas, temporadas, regulamentos, inscrições, calendário, classificação, mata-mata e campeões.
3. **Clubes** — diretório, perfil do clube, elenco, comissão, finanças, estádio, histórico e competições.
4. **Jogadores** — busca/filtros, perfil, atributos por posição, contrato, valor, estatísticas, carreira e histórico.
5. **Mercado** — busca, propostas, negociações, empréstimos, contratos, movimentações e histórico.
6. **Mais** — federações e organizações, seleções, calendário global, estatísticas, configurações e ferramentas de dados.

A navegação deve usar rotas/telas reais. Não deixar ícones sem ação: cada controle precisa navegar, executar uma ação ou ficar claramente desabilitado com explicação.

## Padrões de tela

### Início
- Cabeçalho com temporada/competição ativa e identidade do clube ou universo.
- Cartão de próximo jogo com escudos, adversário, data, competição e ação para abrir partida.
- Resultados recentes e classificação resumida.
- Feed de notícias geradas por eventos reais do banco/domínio.
- Atalhos contextuais para elenco, calendário, competições e mercado.

### Perfil de clube
- Cabeçalho com escudo, nome, país, reputação e divisão.
- Abas: Visão geral, Elenco, Calendário, Competições, História e Finanças.
- Elenco com posição, idade, nacionalidade, OVR, condição e valor.

### Perfil de jogador
- Identificação, posição, idade, nacionalidade, clube e valor.
- Atributos técnicos/físicos em visualização legível, OVR importado separado do calculado.
- Contrato, estatísticas da temporada, carreira e transferências.
- Evitar inventar dados: campos indisponíveis aparecem como não informados.

### Competição
- Cabeçalho com logo, federação, formato e temporada.
- Abas: Visão geral, Classificação/Fase, Jogos, Clubes e Regras.
- Regulamentos e critérios de desempate visíveis.
- Sorteio, geração de calendário e resultados devem chamar os serviços de domínio existentes e validar pré-condições.

## Arquitetura de apresentação

- Separar UI de domínio e persistência; Composables não devem conter regras de campeonato ou transferências.
- Introduzir ViewModels e estados de tela imutáveis (loading, content, empty, error).
- Repositórios concentram acesso a DAOs e combinam dados relacionados.
- Navegação tipada/centralizada; deep links internos quando úteis.
- Componentes reutilizáveis: WinnerScaffold, WinnerTopBar, CompetitionCard, ClubBadge, TeamRow, PlayerRow, MatchCard, StandingsTable, StatTile, EmptyState e ErrorState.
- Usar Material 3 como base, com tokens próprios de cor, tipografia, espaçamento, formas e elevação.
- Preservar acessibilidade: descrições de ícones, contraste, tamanhos de toque e escalabilidade de fonte.

## Dados e segurança

- Preservar Room/SQLite e IDs existentes.
- Toda mudança de schema exige migration explícita e teste de migração.
- Não apagar nem recriar banco para atualizar interface.
- Novos dados importados precisam de validação, deduplicação e relatório de erros.
- Não exibir estatísticas, notícias ou valores financeiros fictícios como se fossem dados reais.
- Seeds devem ser idempotentes e não duplicar federações/competições.

## Plano de implementação

### Fase 0 — Fundação (esta branch)
- Inventariar telas, rotas, entidades, DAOs, serviços e testes existentes.
- Documentar fluxos e lacunas sem alterar o schema desnecessariamente.
- Definir tokens visuais, componentes base e navegação.
- Adicionar testes de apresentação/estado onde a infraestrutura permitir.

### Fase 1 — Casca visual e navegação
- Substituir a tela única por scaffold e navegação persistente.
- Criar Início, Competições, Clubes, Jogadores e Mais.
- Estados loading/empty/error e ações funcionais.
- Garantir funcionamento em telas pequenas.

### Fase 2 — Fluxos essenciais
- Perfis completos de clube, jogador e competição.
- Elenco e inscrições em competições.
- Calendário, partidas, resultados, classificação e histórico.
- Integrar serviços existentes através de ViewModels/repositórios.

### Fase 3 — Profundidade de gerenciamento
- Mercado com propostas, contratos, empréstimos e histórico.
- Finanças e gestão de clube.
- Seleções, convocações e calendário internacional.
- Notícias e eventos gerados a partir de ações verificáveis do universo.

### Fase 4 — Qualidade e distribuição
- Testes unitários, Room, migrations, navegação e UI.
- Verificação de acessibilidade, desempenho e rotação/process death.
- CI executa testes antes do APK.
- Gerar APK de debug para teste no aparelho; só declarar versão validada após testes e inspeção real.

## Critérios de aceite

- Nenhum botão decorativo ou sem ação.
- Nenhuma tela principal reduzida a um formulário longo.
- Navegação coerente, voltar previsível e estado preservado ao alternar abas.
- Banco existente abre sem perda de dados.
- Todos os números exibidos vêm de dados persistidos ou são identificados claramente como indisponíveis.
- Build e testes passam antes de distribuir APK.
- A interface deve parecer um aplicativo de gerenciamento esportivo completo, não uma página estática ou protótipo.

## Limites do escopo

O redesign não autoriza apagar funcionalidades, substituir dados existentes por exemplos, alterar regras de competições sem especificação ou declarar recursos concluídos apenas porque há uma tela para eles. Cada sistema será implementado e testado de ponta a ponta.
