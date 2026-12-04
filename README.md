# WINNER — Gerenciar Torneios

Aplicativo Android para criação, organização e acompanhamento de competições de futebol.

## Visão do produto

O WINNER administra o ecossistema de competições de futebol, desde organizações esportivas até clubes, seleções, jogadores, ligas, copas, partidas e temporadas.

O aplicativo terá dois modos de gerenciamento:

- **Manual:** o organizador controla participantes, partidas, resultados, datas, horários e ajustes.
- **Automático:** o aplicativo gera confrontos, calendário e classificações de acordo com as regras configuradas.

## Módulos principais

- Confederações e federações.
- Ligas e copas.
- Clubes e seleções.
- Jogadores e elencos.
- Configurações e regulamentos.
- Calendário: datas, horários, rodadas e remarcações.
- Partidas, resultados e classificações.
- Temporadas e histórico de campeões.

## Plataforma e tecnologias

- Android nativo.
- Kotlin.
- Jetpack Compose e Material 3.
- Room Database sobre SQLite como banco principal.
- Kotlin Serialization/JSON para importação, exportação e configurações flexíveis.
- ViewModel e StateFlow para estado da interface.

**Decisão de persistência:** os dados relacionais ficam no Room/SQLite. JSON não será o banco principal; será usado para intercâmbio de dados e configurações que precisem de estrutura flexível.

## Organização do repositório

```
.
├── app/                 # Aplicativo Android
├── docs/                # Documentação e arquitetura
├── .github/             # Templates e automações do GitHub
├── README.md
├── CONTRIBUTING.md
└── .gitignore
```

## Estado atual

Projeto em fase de fundação e definição do modelo de dados. A primeira entrega será a estrutura Android, o banco local e os cadastros fundamentais.

Consulte:
- [Roadmap](docs/ROADMAP.md)
- [Arquitetura](docs/ARCHITECTURE.md)
- [Modelo de dados](docs/DATA_MODEL.md)

## Idioma

Documentação inicial em português (Brasil).
