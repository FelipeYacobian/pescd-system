# PESCD System

Este é um fork do repositório do sistema PESCD: [lucasmd30/pescd-system](https://github.com/lucasmd30/pescd-system/), originalmente desenvolvido no contexto da disciplina de Desenvolvimento de Software para Web 1 (2026/1 - prof. André T. Endo).

As contribuições originais de cada participante são listadas em [`CONTRIBUICOES-ORIGINAIS.md`](CONTRIBUICOES-ORIGINAIS.md).

Os requisitos, user stories e regras de negócio estão identificados em [`REQUISITOS.md`](REQUISITOS.md).

## Executando (infraestrutura)

O sistema depende de um PostgreSQL e de um SeaweedFS (armazenamento dos PDFs).
Ambos sobem via Docker Compose:

```bash
docker compose up -d      # sobe postgres (5432) e seaweedfs (9333/8081/8888)
./mvnw spring-boot:run    # sobe a API Spring Boot em http://localhost:8082 (+ Swagger em /swagger-ui.html)
```

### Front-end React

O sistema agora tem um front-end em React (Vite) que consome a REST API,
substituindo as telas Thymeleaf. Veja [`frontend/README.md`](frontend/README.md):

```bash
cd frontend && npm install && npm run dev   # http://localhost:5173
```

## Testes

### Testes de unidade e cobertura (#H, #K)

```bash
./mvnw test                          # JUnit 5 + Mockito; não precisa de banco
# relatório de cobertura: target/site/jacoco/index.html
./mvnw test -Dtest.excludedGroups=   # inclui os testes de integração (precisa do docker compose up -d)
```

### Testes Web / E2E (#I)

Playwright + JavaScript, com o padrão PageObjects, no subprojeto [`e2e/`](e2e/)
(`pages/` = PageObjects, `tests/` = um arquivo por user story). Com a API e o front rodando:

```bash
cd e2e
npm install
npx playwright install chromium
npx playwright test            # ou: npx playwright test --headed / --ui
npx playwright show-report     # relatório HTML
```

### Armazenamento de arquivos no SeaweedFS

Os arquivos PDF (plano de trabalho, documentação e relatório) **não são mais
gravados como binário (`bytea`) no PostgreSQL**. Eles passam a ser enviados ao
[SeaweedFS](https://github.com/seaweedfs/seaweedfs#quick-start); no banco
relacional guardamos apenas o identificador retornado (o _fid_, ex.:
`3,01637037d6`) na coluna `file_fid` das tabelas `work_plans`, `documentations`
e `reports`. O acesso é encapsulado em `SeaweedFsStorageService`
(`/dir/assign` → upload no volume → `/dir/lookup` → leitura).

> **Migração de banco existente:** como o `spring.jpa.hibernate.ddl-auto=update`
> apenas _adiciona_ a coluna `file_fid` e não remove a antiga `file_content`
> (que era `NOT NULL`), um banco já populado antes desta mudança precisa
> descartar a coluna antiga (ou ser recriado). Em bancos de desenvolvimento,
> basta recriar o schema; alternativamente:
>
> ```sql
> ALTER TABLE work_plans     DROP COLUMN file_content;
> ALTER TABLE documentations DROP COLUMN file_content;
> ALTER TABLE reports        DROP COLUMN file_content;
> ```

> **Banco criado antes da Mud2/Mud3 (status `PLANO_REPROVADO` ou
> `RELATORIO_REPROVADO`):** o Hibernate gera restrições `CHECK` com os valores do
> enum nas colunas de status, e o `ddl-auto=update` não as atualiza. A classe
> `config/StatusConstraintMigration` remove automaticamente, ao subir a API, as
> restrições antigas que não conhecem todos os status (aparece no log:
> "Mud3: removida a restrição antiga ..."). Bancos novos não são afetados.
