# WINNER — Especificação do Modo Carreira

## Objetivo
Adicionar um Modo Carreira de gestão de futebol, inspirado em simuladores de gestão esportiva, sem substituir nem misturar com o modo existente **Gerenciar Torneios**.

## Separação dos modos
- **Gerenciar Torneios:** continua sendo o ambiente independente para cadastrar e administrar federações, competições, clubes, seleções, jogadores, regras e calendários.
- **Modo Carreira:** ambiente independente no qual o usuário assume uma equipe existente (clube ou seleção), conduz sua carreira e participa das competições disponíveis no universo do jogo.
- O conteúdo-base do Modo Carreira (clubes, seleções, competições, temporadas e dados associados) será fornecido por implementação/carga de dados do projeto. Não exigir que o usuário monte esse universo manualmente em um editor.
- Não alterar o desenho das telas nesta etapa. A interface será implementada somente após o usuário enviar seus desenhos e referências do Canvas.

## Inícios de carreira
1. **Carreira normal:** escolher clube ou seleção existentes, assumir elenco registrado, comissão técnica e calendário competitivo.
2. **Carreira personalizada:** escolher clube ou seleção e configurar treinador/gestor, elenco inicial, orçamento, objetivos e condições iniciais.

## Papéis do usuário
A carreira permite selecionar:
- Treinador/manager: escalação, formação, tática, preparação, treino, substituições e desenvolvimento.
- Presidente/diretor: finanças, contratos, transferências, infraestrutura e objetivos institucionais.
- Controle total: responsabilidades esportivas e administrativas.

## Partidas e simulação
- Motor de partida único para simulação textual minuto a minuto ou simulação instantânea.
- A apresentação escolhida não altera o resultado calculado pelo motor.
- Eventos possíveis: gols, assistências, chances, cartões, substituições, lesões, estatísticas, intervalo e acréscimos.
- Intervenção manual, automática pelo treinador ou híbrida durante a partida.
- Não incluir campo ou visualização de partida em 2D/3D.

## Inteligência de treinadores
Atributos: filosofia, conhecimento tático, liderança, motivação, desenvolvimento de atletas, experiência, adaptação e reputação.
Também considerar personalidade, formações preferidas, estilo tático, histórico profissional, decisões e evolução da carreira.

## Desenvolvimento de jogadores
- Evolução dinâmica por idade, treino, minutos, desempenho, potencial, treinador, instalações e comissão.
- Potencial variável; atletas podem superar expectativas ou não atingir projeções.
- Personalidade, profissionalismo, moral, condição física, fadiga, lesões, recuperação e preparação individual.
- Trajetória individual persistente por várias temporadas.

## Emprego e reputação profissional
- Diretoria avalia resultados, posição, títulos, eliminações, objetivos, finanças, evolução do elenco e relações internas.
- Satisfação, cobranças, ultimatos, revisão do cargo e demissão com motivos e histórico.
- Ofertas de trabalho conforme reputação, experiência e desempenho.

## Mercado de transferências
- Propostas, contrapropostas, transferências definitivas, empréstimos com/sem opção, trocas, cláusulas, bônus e percentuais de venda futura.
- Contratos com duração, salários, luvas, bônus, cláusula de rescisão, papel no elenco, renovação e rescisão.
- Clubes controlados pela simulação negociam, recrutam, renovam e recusam ofertas conforme avaliação e capacidade financeira.
- Negociação direta ou delegada a diretor esportivo com atributos e preferências próprios.

## Scouting
- Busca direta por nome, nacionalidade, idade, posição, clube, valor, salário, atributos e overall.
- Rede internacional de olheiros com conhecimento regional, experiência, capacidade de avaliação e especialização.
- Relatórios com estimativas incertas de potencial, pontos fortes/fracos, personalidade e adaptação.
- Outros clubes também observam e disputam atletas.

## Categorias de base
- Categorias U15, U17, U20 e profissional.
- Formação técnica/física, treinadores especializados, avaliação, promoção e contratos de base.
- Testes, captação nacional e internacional, competições de base, empréstimos e integração ao profissional.
- Orçamento e instalações próprias, com desenvolvimento ao longo de temporadas.

## Finanças e infraestrutura
- Receitas: bilheteria, patrocínio, direitos de transmissão, premiações, vendas, produtos e associados.
- Despesas: salários, transferências, comissão, estádio, base, viagens, impostos e administração.
- Investidores, acionistas, empréstimos, juros, dívidas, fluxo de caixa, infraestrutura e risco de insolvência.
- Regras econômicas e sustentabilidade financeira configuráveis conforme competição/país.
- Estádio: capacidade, público, manutenção, reformas, expansão e preço de ingressos.
- Centro de treinamento, campos, academia, análise, departamento médico/fisioterapia e instalações administrativas.
- Infraestrutura evolui de acordo com recursos e decisões.

## Torcida e reputação — avançado
- Base de torcedores e associados, alcance local/nacional/internacional, popularidade, presença e receita de dias de jogo.
- Confiança na equipe, treinador e diretoria; apoio, vaias, protestos e expectativas.
- Cultura, tradição, ídolos, rivalidades e clássicos.
- Reputação independente para clube, treinador, jogadores, competições e seleções.
- Reações persistentes a resultados, títulos, contratações, vendas de ídolos e decisões institucionais.

## Imprensa e mídia — avançado
- Notícias, entrevistas, coletivas, rumores e cobertura de transferências.
- Jornalistas com personalidade, credibilidade, preferências e histórico.
- Vazamentos, crises, declarações, repercussão pública e impacto na reputação/pressão.
- A mídia acompanha a evolução do mundo e a carreira ao longo das temporadas.

## Regras de implementação
- Priorizar modo offline e persistência local.
- Separar domínio/simulação, persistência e apresentação.
- Não misturar dados de carreira com cadastros de torneio sem vínculos explícitos e seguros.
- Preservar IDs e dados existentes; qualquer alteração no Room exige migration incremental e testes.
- Não alterar UI antes de receber os desenhos do usuário.
- Implementar por etapas pequenas, testáveis, sem anunciar APK/build como concluído antes de executar e verificar os testes e a compilação.

## Primeira sequência técnica proposta
1. Mapear o modelo atual de equipes, jogadores, registros, contratos, competições, temporadas e partidas.
2. Definir entidades próprias da carreira: save/campanha, perfil do gestor, vínculo de emprego, estado da temporada e mundo simulado.
3. Criar fundação de domínio e persistência sem alterar telas.
4. Construir testes unitários dos ciclos principais antes da integração visual.
5. Aguardar os desenhos do Canvas para desenhar navegação e componentes.

## Direção visual do Modo Carreira — referência enviada pelo usuário
A interface deve seguir a organização de um painel de gestão esportiva moderno, inspirada na referência visual enviada em 08/12/2026, sem copiar literalmente marcas, logotipos ou elementos proprietários.

### Linguagem visual
- Tema escuro, com base azul-marinho/preto e acentos roxos.
- Navegação principal superior para áreas da carreira.
- Layout de dashboard com painéis e cartões de informação distribuídos em colunas.
- Hierarquia clara, densidade informativa e leitura rápida, mantendo identidade visual própria do WINNER.

### Painéis e informações
- Mensagens e notificações: comunicados, relatórios de olheiros, atualizações do elenco, preparação de jogos e notícias.
- Notícias principais e acontecimentos do universo do futebol.
- Próximos jogos e compromissos.
- Resumo do clube/equipe: forma recente e desempenho.
- Competições e resultados recentes.
- Classificação da competição atual.
- Calendário da temporada com jogos e eventos.

### Comportamento dinâmico
Os painéis devem refletir os dados reais do save ativo e atualizar conforme o tempo avança e os eventos são processados: resultados, contratações, lesões, suspensões, notícias, classificação, calendário, moral, finanças e decisões da diretoria. Evitar conteúdo estático ou números decorativos sem vínculo com o estado da carreira.

### Responsividade e interação
- Adaptar a disposição dos painéis a telas menores sem perder acesso às funções.
- Cartões e itens relevantes devem abrir suas respectivas áreas de detalhe.
- Notificações devem levar ao evento ou registro correspondente.
- O calendário, próximos jogos e classificação devem compartilhar a mesma fonte de dados do save.

A imagem enviada pelo usuário é a referência visual total e suficiente para iniciar a implementação da interface. Não há desenhos adicionais do Canvas pendentes. Reproduzir a estrutura, a hierarquia dos painéis, a densidade informativa e o comportamento dinâmico da referência, preservando identidade própria do WINNER e sem copiar marcas/logotipos proprietários. Não bloquear o desenvolvimento visual aguardando novos desenhos.
