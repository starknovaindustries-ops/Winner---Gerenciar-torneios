# FIFL — Federações e competições brasileiras

## Hierarquia de afiliados

- **FIFL** — Federação Internacional Futebol League.
  - **FFSA** — Federação Futebol Sul-americana.
    - **FFB 🇧🇷** — Federação Futebol Brasileiro.
      - **FFN 🇧🇷** — Federação Futebol Nordeste.
      - **FFS 🇧🇷** — Federação Futebol Sudeste.

A FFN e a FFS são filiadas diretamente à FFB. A FFB é filiada à FFSA, e a FFSA é filiada à FIFL.

## Competições iniciais

| Competição | Federação responsável | Categoria |
|---|---|---|
| Supercopa dos Campeões | FFB | SUPERCOPA |
| Liga Nordeste | FFN | LIGA |
| Copa do Nordeste | FFN | COPA |
| Liga Norte | FFN | LIGA |
| Copa Norte | FFN | COPA |
| Liga Sudeste | FFS | LIGA |
| Copa Sudeste | FFS | COPA |
| Liga Sul | FFS | LIGA |
| Copa Sul | FFS | COPA |

## Supercopa dos Campeões

A Supercopa pertence à FFB e recebe exatamente duas vagas:

- **Copas:** 1 campeão de uma competição cadastrada como COPA.
- **Ligas:** 1 campeão de uma competição cadastrada como LIGA.

O organizador registra o campeão a partir de uma temporada e de uma equipe inscrita nela. O serviço valida a competição, a temporada e a inscrição da equipe. Cada categoria possui uma única vaga; registrar outro campeão para a mesma categoria substitui o ocupante anterior.

## Banco de dados e compatibilidade

- Room passa da versão 7 para a versão 8.
- A migration 7 → 8 adiciona os campos de código, federação superior e nível organizacional; adiciona a categoria da competição; e cria a tabela de classificação da Supercopa.
- O seed localiza federações pelo código e gera IDs automaticamente. O registro legado e os IDs existentes não são renumerados.
- Instalações novas recebem a mesma estrutura por meio do callback inicial do Room.

## Testes

O CI executa os testes unitários e de integração Room com Robolectric antes de gerar o APK debug.
