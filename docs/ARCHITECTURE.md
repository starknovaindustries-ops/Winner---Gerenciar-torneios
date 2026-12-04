# Arquitetura inicial

## Plataforma
Aplicativo Android nativo.

## Stack proposta
- Kotlin: linguagem principal.
- Jetpack Compose: interface declarativa.
- Material 3: componentes e tema.
- Room: banco de dados local.
- ViewModel e StateFlow: estado da interface.

A stack é uma proposta inicial e poderá ser revista antes da implementação.

## Organização sugerida do código

```
app/src/main/java/
└── com/starknova/winner/
    ├── data/
    │   ├── local/
    │   ├── dao/
    │   └── repository/
    ├── domain/
    │   ├── model/
    │   └── usecase/
    ├── feature/
    │   ├── home/
    │   ├── teams/
    │   ├── tournaments/
    │   ├── matches/
    │   └── standings/
    ├── navigation/
    └── ui/theme/
```

## Domínios principais
- Equipe: clube ou seleção participante.
- Torneio: competição e suas configurações.
- Inscrição: vínculo entre equipe e torneio.
- Partida: confronto, data, placar e status.
- Grupo: conjunto de equipes em uma fase de grupos.
- Classificação: posição calculada a partir dos resultados.
- Fase: etapa do torneio, como grupos ou mata-mata.

## Regras importantes
- O modo manual permite ao organizador editar partidas e resultados.
- O modo automático gera confrontos e atualiza classificações com base nas regras do torneio.
- Cálculos de pontos, saldo de gols e desempates devem ficar na camada de domínio, não na interface.
- Persistência local deve permitir uso sem conexão com a internet.
