# WINNER — FIFA Club World Cup Qualifiers

## Regra geral aprovada

A competição classificatória de cada confederação será disputada no ano anterior à FIFA Club World Cup.

- **Qualifiers:** dezembro do ano anterior ao Mundial.
- **FIFA Club World Cup:** junho–julho do ano seguinte.
- **Vagas por liga nacional:** 8 clubes de cada liga nacional participante.
- **Distribuição:** os clubes classificados pelas ligas nacionais são reunidos em grupos continentais.
- **Classificação ao Mundial:** o campeão de cada grupo conquista uma vaga na FIFA Club World Cup.

## Modelo CONMEBOL

Para o modelo CONMEBOL definido pelo usuário:

- 10 ligas nacionais participantes.
- 8 clubes classificados por liga nacional.
- Total de 80 clubes.
- 8 grupos, identificados de A a H, com 10 clubes em cada grupo.
- 1 classificado por grupo: 8 vagas para a FIFA Club World Cup.

### Exemplo de calendário

| Competição | Período |
|---|---|
| CONMEBOL-FIFA Club World Cup Qualifiers 2028 | Dezembro de 2028 |
| FIFA Club World Cup 2029 | Junho–julho de 2029 |

## Adaptação para as demais confederações

A mesma regra de **8 clubes por liga nacional** será aplicada separadamente a:

- UEFA-FIFA Club World Cup Qualifiers
- CONCACAF-FIFA Club World Cup Qualifiers
- CAF-FIFA Club World Cup Qualifiers
- AFC-FIFA Club World Cup Qualifiers
- OCE-FIFA Club World Cup Qualifiers

Cada confederação terá sua própria competição classificatória, com clubes provenientes das ligas nacionais vinculadas a ela. Os grupos serão identificados sequencialmente (A, B, C e assim por diante), com até 10 clubes por grupo. O vencedor de cada grupo conquista uma vaga no Mundial.

### Cálculo automático

Para cada confederação:

- Total de participantes = número de ligas nacionais participantes × 8.
- Quantidade de grupos = arredondamento para cima do total de participantes ÷ 10.
- Cada grupo terá até 10 clubes; se a divisão não for exata, o último grupo poderá ter menos de 10.
- Vagas no Mundial = quantidade de grupos, pois cada grupo classifica um campeão.

O sistema deve distribuir os clubes de forma equilibrada entre os grupos, sem ultrapassar 10 clubes por grupo.

## Dados ainda necessários para a geração definitiva

O usuário aprovou a regra de 8 vagas por liga nacional para todas as confederações listadas. Ainda não foi fornecida a relação completa de ligas nacionais participantes de cada confederação. Portanto, o WINNER não deve inventar essa lista nem fixar antecipadamente o número final de grupos ou vagas de cada continente. Esses números serão calculados automaticamente quando as ligas nacionais forem cadastradas.

## Regras de integridade

- Não misturar clubes de confederações diferentes na mesma classificatória continental.
- Não alterar os nomes originais das competições já cadastradas no catálogo.
- Não confundir a classificatória continental com a fase final da FIFA Club World Cup.
- Manter o ano da classificatória sempre um ano antes do Mundial correspondente.
- Preservar a regra aprovada: 8 clubes por liga nacional e 1 classificado por grupo.
