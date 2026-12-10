# Recebimento — WINNER-etapa1.zip

Esta pasta é a área de preparação para receber o arquivo `WINNER-etapa1.zip`.

## Procedimento de integração

1. Receber o ZIP original e conferir se o arquivo abre sem erros.
2. Listar o conteúdo completo do arquivo antes de extrair.
3. Identificar se o ZIP contém uma pasta raiz extra (por exemplo, `WINNER-etapa1/`) ou se já contém os diretórios do projeto.
4. Extrair para uma área temporária, sem sobrescrever o repositório.
5. Comparar a estrutura extraída com a estrutura atual do repositório.
6. Preservar arquivos de configuração e histórico existentes; investigar conflitos antes de substituir.
7. Integrar os arquivos do projeto nos caminhos corretos da raiz do repositório. Não manter uma cópia acidental do aplicativo aninhada em `imports/WINNER-etapa1/`.
8. Conferir especialmente Gradle, módulo `app/`, código Kotlin, recursos, banco Room/migrações, testes, documentação e arquivos de configuração.
9. Executar compilação e testes disponíveis.
10. Registrar um relatório dos arquivos adicionados, substituídos, conflitos e resultados de validação.

## Regras de segurança

- Não apagar nem sobrescrever a `main` durante a preparação.
- Trabalhar inicialmente na branch `import/winner-etapa1`.
- Não descartar arquivos do ZIP sem registrar o motivo.
- Não presumir que arquivos com o mesmo nome são iguais; comparar conteúdo.
- Não incluir credenciais, chaves privadas, arquivos `.env` com segredos ou dados pessoais no commit.
- Não versionar o próprio ZIP se o objetivo for integrar o conteúdo extraído. O ZIP original pode ser mantido fora do Git.
- Não declarar compilação ou testes aprovados sem executar e registrar o resultado.

## Estado

- Branch de preparação: `import/winner-etapa1`
- Arquivo aguardado: `WINNER-etapa1.zip`
- Extração: aguardando o ZIP.
- Integração na `main`: não realizada.
