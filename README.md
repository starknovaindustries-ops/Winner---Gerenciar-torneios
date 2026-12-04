# WINNER — Gerenciar Torneios

Aplicativo Android para criação, organização e acompanhamento de competições de futebol.

## Visão do produto

O WINNER permitirá administrar torneios de futebol com dois modos de operação:

- **Manual:** o organizador controla participantes, partidas, resultados e ajustes.
- **Automático:** o aplicativo gera confrontos, calendários, classificações e fases eliminatórias conforme as regras configuradas.

## Escopo inicial

- Cadastro de clubes e seleções.
- Criação e configuração de torneios.
- Formatos de competição: pontos corridos, grupos e mata-mata.
- Geração de rodadas e confrontos.
- Registro manual de placares.
- Classificação e critérios de desempate.
- Chaves eliminatórias e histórico de campeões.
- Persistência local dos dados.

## Plataforma e tecnologias propostas

- Android
- Kotlin
- Jetpack Compose para interface
- Room para persistência local
- Material 3 para componentes visuais

As tecnologias poderão ser ajustadas durante a implementação, conforme os testes no ambiente Android disponível.

## Organização do repositório

```
.
├── app/                 # Aplicativo Android
├── docs/                # Documentação do projeto
├── .github/             # Templates e automações do GitHub
├── README.md
├── CONTRIBUTING.md
└── .gitignore
```

## Estado atual

Projeto em fase de estruturação. A primeira entrega será a base do aplicativo e o fluxo de criação de torneios.

Consulte [ROADMAP.md](docs/ROADMAP.md) e [ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Idioma

Documentação inicial em português (Brasil).
