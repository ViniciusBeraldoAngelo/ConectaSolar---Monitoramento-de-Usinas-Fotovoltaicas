# ConectaSolar

App de monitoramento de usinas solares. O dono da usina acompanha a geração de energia e os indicadores do sistema, organiza as faturas da concessionária e pede serviços à empresa instaladora.

Projeto da disciplina Projetos III do curso de Engenharia de Software da UNIGOIÁS. A documentação do trabalho está em [`docs/documentacao-projetos-iii.pdf`](docs/documentacao-projetos-iii.pdf).

## Autores

- Vinicius Beraldo Angelo
- Gabryelle Gomes Lima

As telas começaram como protótipo no Lovable. O backend e a integração com o frontend foram desenvolvidos com apoio do Claude (Anthropic).

O projeto tem duas partes:

| Pasta | O que é | Stack |
|---|---|---|
| [`conectasolar-api`](conectasolar-api) | Backend: API REST com login, usinas, geração, indicadores, faturas e serviços | Java 21, Spring Boot 3.5, Spring Security (JWT), JPA, PostgreSQL, Flyway |
| [`conectasolar-web`](conectasolar-web) | Frontend: login, cadastro, geração, faturas, relatórios e serviços | React, TypeScript, TanStack Start, TanStack Query, Tailwind CSS |

```
navegador  ->  conectasolar-web (localhost:8080)  ->  conectasolar-api (localhost:8081)  ->  PostgreSQL
```

## Como rodar a aplicação completa

### 1. Banco de dados

Com o PostgreSQL instalado, crie o usuário e o banco (por exemplo, no Query Tool do pgAdmin), um comando de cada vez:

```sql
CREATE USER conectasolar WITH PASSWORD 'conectasolar';
CREATE DATABASE conectasolar OWNER conectasolar TEMPLATE template0;
```

As tabelas são criadas sozinhas pela API (Flyway) na primeira execução.

Se preferir Docker, `docker compose up --build` dentro de `conectasolar-api` sobe o banco e a API juntos.

### 2. API

Abra `conectasolar-api` no IntelliJ e rode o goal Maven `spring-boot:run`. Pelo terminal, o equivalente é:

```sh
cd conectasolar-api
mvn spring-boot:run
```

A API sobe em http://localhost:8081. A documentação fica em http://localhost:8081/swagger-ui.html.

Na primeira execução, ela cria a conta de demonstração e preenche um histórico de leituras simuladas.

### 3. Frontend

```sh
cd conectasolar-web
npm install
npm run dev
```

Abra http://localhost:8080. Para criar uma conta, use "Criar conta" na tela de login e cadastre sua usina em seguida. Para ver dados de exemplo, entre com a conta de demonstração:

- **E-mail:** `demo@conectasolar.com`
- **Senha:** `demo1234`

## Testes

```sh
cd conectasolar-api
mvn test
```

## Mais detalhes

- Arquitetura, endpoints e o modelo que simula as leituras: [README da API](conectasolar-api/README.md)
- Telas e scripts do frontend: [README do frontend](conectasolar-web/README.md)
