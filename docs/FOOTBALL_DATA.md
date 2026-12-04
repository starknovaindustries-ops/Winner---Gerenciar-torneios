# Base de dados de futebol do WINNER

O WINNER usa como referência estrutural o projeto público [dcaribou/transfermarkt-datasets](https://github.com/dcaribou/transfermarkt-datasets), que organiza dados de competições, clubes, jogadores, partidas, transferências, avaliações de mercado e seleções nacionais.

## Uso no WINNER

- **Jogadores:** nome, posição, nacionalidade, overall interno e valor de mercado.
- **Clubes e seleções:** entidades locais cadastradas no próprio WINNER.
- **Elencos:** vínculos de jogadores a clubes/seleções por meio de registros com histórico.
- **Transferências:** clube de origem, destino, tipo, data e taxa em euros.
- **Partidas:** resultados reais inseridos manualmente ou resultados simulados pelo motor offline.
- **Força de equipe:** média do overall dos jogadores com vínculo ativo; sem elenco ativo, a equipe usa força neutra 60.

## Limites e atualização

O repositório de referência informa que a coleta está pausada e que o snapshot publicado está atualizado até 6 de julho de 2026. Portanto, os dados não devem ser apresentados como transferências ou avaliações atuais em tempo real.

O WINNER não depende de conexão com esse projeto para funcionar. A base local do usuário é a fonte operacional; importadores de arquivos externos podem ser adicionados separadamente, com pré-visualização e confirmação antes de inserir dados.

## Licença e atribuição

O repositório declara licença **CC0 1.0 Universal**. Consulte o arquivo LICENSE do projeto de origem e mantenha esta atribuição ao redistribuir conjuntos de dados derivados.

Fonte: https://github.com/dcaribou/transfermarkt-datasets
