# Arquitetura do WINNER

## Plataforma e stack

- Android nativo.
- Kotlin como linguagem principal.
- Jetpack Compose para interface declarativa.
- Material 3 para componentes e tema.
- Room sobre SQLite para persistência relacional local.
- Kotlin Serialization para JSON.
- ViewModel e StateFlow para estado da interface.

## Estratégia de armazenamento

### Room / SQLite — banco principal

Usar para entidades relacionadas e consultadas em conjunto: organizações, competições, equipes, jogadores, temporadas, inscrições, partidas, fases e estádios.

### JSON — intercâmbio e configurações

Usar JSON para importar/exportar competições e backups portáveis, além de armazenar opções flexíveis/versionadas quando não fizer sentido criar colunas para cada preferência. Dados centrais e relacionais não devem ficar apenas em arquivos JSON.

## Módulos funcionais

- Organizations: confederações e federações.
- Competitions: ligas, copas, temporadas e fases.
- Teams: clubes e seleções.
- Players: jogadores e vínculos com elencos.
- Rules: pontuação, desempates, formatos e regulamentos.
- Calendar: datas, horários, rodadas e remarcações.
- Matches: confrontos, escalações e resultados.
- Standings: classificação calculada a partir dos resultados.

## Organização sugerida do código

```
app/src/main/java/com/starknova/winner/
├── data/
│   ├── local/       # Room database, entities e migrations
│   ├── dao/
│   ├── repository/
│   └── serialization/
├── domain/
│   ├── model/
│   ├── rules/
│   └── usecase/
├── feature/
│   ├── home/
│   ├── organizations/
│   ├── competitions/
│   ├── teams/
│   ├── players/
│   ├── rules/
│   ├── calendar/
│   ├── matches/
│   └── standings/
├── navigation/
└── ui/theme/
```

## Princípios

- Priorizar funcionamento offline.
- Separar regras de negócio da interface.
- O modo manual permite edição explícita pelo organizador.
- O modo automático gera confrontos, agenda e classificação respeitando o regulamento.
- Alterações de calendário devem detectar conflitos de horário e equipe.
- Resultados e classificações devem ser consistentes e testáveis.
- Mudanças no esquema Room devem ter migrations; não apagar dados do usuário durante atualizações.
