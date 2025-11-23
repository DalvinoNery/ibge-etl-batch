# springbatch-tse-candidatos

Projeto que baixa o CSV de candidatos do TSE, cria a tabela dinamicamente e persiste os dados.

## Como usar

1. Ajuste as configurações de banco em `src/main/resources/application.yml`.
2. (Opcional) atualize `app.tse.candidatos-url` caso o CSV esteja em outro caminho.
3. Build:

```bash
mvn -DskipTests package
```

4. Rodar:

```bash
java -jar target/springbatch-tse-candidatos-0.0.1-SNAPSHOT.jar
```

Ao iniciar, o job será executado: o arquivo será baixado, a tabela criada (se não existir) e os registros persistidos.

## Observações
- Para CSVs grandes, ajuste o `chunk` e a memória/timeout.
- O código usa colunas do CSV como `TEXT` no banco. Se quiser tipos específicos (numeric, date) será necessária inferência adicional.
