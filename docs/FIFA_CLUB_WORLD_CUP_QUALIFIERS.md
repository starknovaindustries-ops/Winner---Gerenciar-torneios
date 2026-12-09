# WINNER — FIFA Club World Cup Qualifiers

## Regra geral aprovada

A competição classificatória de cada confederação será disputada no ano anterior à FIFA Club World Cup.

- **Qualifiers:** dezembro do ano anterior ao Mundial.
- **FIFA Club World Cup:** junho–julho do ano seguinte.
- **Vagas para o Mundial:** 8 clubes por confederação.
- **Confederações participantes:** CONMEBOL, UEFA, CONCACAF, CAF, AFC e OCE.
- **Total de classificados para o Mundial:** 48 clubes (6 × 8).
- **Vagas por liga nacional na fase classificatória:** 8 clubes de cada liga nacional participante.
- **Classificação ao Mundial:** cada grupo classificatório continental terá um campeão classificado, até completar as 8 vagas da respectiva confederação.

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

A regra de 8 clubes por liga nacional será aplicada separadamente às classificatórias de UEFA, CONCACAF, CAF, AFC e OCE, assim como à CONMEBOL.

Cada confederação deve entregar **exatamente 8 classificados** ao Mundial. O formato-base é de 8 grupos continentais, e cada campeão conquista uma das 8 vagas.

- Se a confederação tiver 80 participantes (10 ligas × 8 clubes), os 80 clubes são distribuídos em 8 grupos de 10.
- Se houver mais de 80 participantes, o sistema deverá criar uma fase preliminar para reduzir o campo a 80 clubes antes da fase de grupos.
- Se houver menos de 80 participantes, os clubes serão distribuídos de forma equilibrada nos 8 grupos, sem inventar participantes; cada grupo ainda deverá ter um campeão.
- A distribuição e o calendário das fases preliminares deverão ser gerados de acordo com o total real de inscritos.

## Cálculo e validação automáticos

- Participantes iniciais = número de ligas nacionais cadastradas na confederação × 8.
- Vagas para o Mundial = sempre 8 por confederação.
- Grupos da fase principal = 8 (A–H).
- Classificados = primeiro colocado de cada grupo.
- Total geral de classificados = 48 clubes.

O sistema deve validar que nenhuma confederação entregue mais ou menos de 8 clubes à fase final do Mundial.

## Regras de integridade

- Não misturar clubes de confederações diferentes na mesma classificatória continental.
- Não alterar os nomes originais das competições já cadastradas no catálogo.
- Não confundir a classificatória continental com a fase final da FIFA Club World Cup.
- Manter o ano da classificatória sempre um ano antes do Mundial correspondente.
- Preservar 8 vagas por liga nacional na entrada da classificatória e 8 vagas por confederação na fase final do Mundial.
