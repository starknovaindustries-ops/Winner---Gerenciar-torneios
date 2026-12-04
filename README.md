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


## Aplicativo Android — primeira implementação

O repositório agora contém o início do aplicativo Android em Kotlin + Jetpack Compose.

### Funcionalidades implementadas
- Aplicativo Android com tema escuro WINNER.
- Banco local Room/SQLite.
- Cadastro de clubes e seleções.
- Listagem de equipes cadastradas.
- Exclusão de equipes.
- Dados persistidos localmente no dispositivo.

### Abrir e executar
1. Abra o repositório no Android Studio.
2. Aguarde a sincronização do Gradle.
3. Selecione o módulo `app`.
4. Execute em um emulador ou dispositivo Android.

Pacote: `com.starknova.winner`  
Versão inicial: `0.1.0`

> Esta é uma primeira base funcional do aplicativo. A compilação ainda precisa ser validada no Android Studio/CI antes de considerar a versão executável confirmada.


## Implementação funcional em andamento

A base Android já inclui telas e persistência local para:
- Cadastro e listagem de clubes e seleções.
- Cadastro de jogadores.
- Registro de transferências definitivas e empréstimos, mantendo os vínculos históricos.
- Cadastro de competições do tipo liga ou copa.
- Criação de temporadas e inscrição de equipes.
- Criação manual de partidas por rodada e lançamento de placares.
- Cálculo automático da classificação por pontos, saldo de gols e gols marcados, respeitando a pontuação configurada na competição.

### Banco de dados
O Room foi atualizado para a versão 2, com migration da estrutura inicial para as novas tabelas. A migration preserva a tabela de equipes já existente.

### Validação
Foi adicionado um workflow do GitHub Actions para executar `gradle :app:assembleDebug` em pushes e pull requests. O resultado da compilação deverá ser conferido na aba **Actions** do GitHub; até a conclusão desse workflow, a compilação não deve ser considerada validada.


## Liga nacional padrão — calendário e temporadas

- Cada temporada de liga pode ser vinculada a uma divisão da federação.
- Para o formato padrão de 10 clubes, o gerador cria 18 rodadas em turno e returno, com 5 partidas por rodada (90 partidas).
- Ao finalizar as partidas da fase regular, o sistema classifica os quatro primeiros para as semifinais: 1º x 4º e 2º x 3º. Os vencedores disputam a final.
- Se uma semifinal terminar empatada, a equipe melhor classificada na fase regular avança como critério de desempate inicial.
- Ao encerrar uma temporada, o sistema cria as seis temporadas seguintes e aplica quatro acessos e quatro rebaixamentos entre divisões adjacentes, mantendo dez clubes em cada divisão.
- A movimentação só é aplicada quando as seis divisões têm temporada correspondente, dez participantes e todas as 90 partidas regulares finalizadas.
- O APK de depuração é publicado como artefato do GitHub Actions com o nome `winner-debug-apk`.
