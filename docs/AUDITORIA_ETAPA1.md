# Etapa 1 — Auditoria do ZIP (10/12/2026)

Base: `Winner---Gerenciar-torneios-main`, sem GitHub.

## O que o ZIP é

- App Android único (`com.starknova.winner`), Kotlin, Jetpack Compose, Room.
- Versão do app `0.1.0`. **Room versão 10**, migrações 1→2 … 9→10. Não há 11→12 neste ZIP.
- Não há Gradle Wrapper (`gradlew`) nem Android SDK neste ambiente. Compilação Debug e testes Robolectric **não foram executados**. Estado da compilação: **não verificado**.

## O que já funciona no código

- Cadastro de clubes, jogadores, vínculos, transferências simples, elencos e tática.
- Federações FIFL / FFSA / FFB / FFN / FFS e seed idempotente.
- Catálogo de competições com fases (`GROUPS`, `LEAGUE`, `KNOCKOUT`) em `CompetitionCatalogSeed`.
- Motor puro `StageEngine`: círculo, sorteio por potes, chave, agregado e pênaltis.
- Classificação por pontos, saldo e gols (`StandingsCalculator`).
- Simulação por OVR médio do elenco (`MatchSimulationService`).
- Liga de 10 com semifinais 1º×4º e 2º×3º (`LeagueCompetitionService`).
- UI Compose em `WinnerHome` (torneios, clubes, jogadores, federações).

## O que não está neste ZIP

- Modo Carreira (entidades de save, diretoria, olheiros, finanças).
- Mercado avançado (propostas, contratos, empréstimos com máquina de estados).
- Convocações e calendário global com conflito clube–seleção.
- Importação do `Jogadores.json` para o Room.
- OVR calculado separado do OVR importado (só existe `overall` e `overallCalculated` na entidade; o cálculo não está ligado à importação).

## Divergências corrigidas nesta etapa

- `FIFA Club World Cup` nascia com **8 grupos**. O documento mestre confirma **12 grupos de 4**. O seed de instalação nova e o catálogo ainda sem partidas passam a gravar `groupCount = 12`. Quem já tiver jogos dessa competição não é alterado.
- Espanha (La Liga 1–4, Copa da Espanha, Supercopa Rey) e a federação RFEF não estavam no seed. Entraram com o mesmo padrão das ligas/copas já cadastradas, sem regulamento extra.
- `ClubWorldCupRules` valida 48 clubes (8 por confederação), 12 grupos de 4, mata-mata de 32 só pela contagem, e a Qualifiers da CONMEBOL (80 clubes, 10 ligas × 8, 8 grupos de 10).

## A DEFINIR (não implementado de propósito)

- Potes, restrições e desempate dos 8 melhores terceiros. `StageEngine.qualifyFromGroups` só classifica N por grupo; 12 não é potência de 2, então também não cruza 1º×2º.
- Ida e volta, mando e datas das Qualifiers.
- Vagas nacionais de UEFA, Concacaf, CAF, AFC e OFC. O seed da Qualifiers continua como mata-mata genérico, porque o formato de 80 clubes é só da CONMEBOL.
- Promoção/rebaixamento numérico de cada liga do catálogo.
