# Colocando a demo online (Neon + Render, plano gratuito)

A demo online tem três partes:

| Parte | Onde roda | O que é |
|---|---|---|
| Banco de dados | [Neon](https://neon.com) | PostgreSQL gerenciado |
| API | [Render](https://render.com) | `conectasolar-api`, construída pelo `Dockerfile` |
| Site | Render | `conectasolar-web`, publicado como site estático |

O arquivo [`render.yaml`](../render.yaml) já descreve a API e o site. O Render lê esse arquivo e cria os dois serviços sozinho. Você só cola algumas configurações.

> **Como o plano gratuito se comporta:** a API "dorme" depois de 15 minutos sem uso e leva cerca de 1 minuto para acordar. A tela de login já espera esse tempo e avisa o visitante. O site em si abre na hora.

## 1. Banco de dados no Neon

1. Crie a conta em [neon.com](https://neon.com). Dá para entrar com o GitHub.
2. Crie um projeto chamado `conectasolar`. Na região, escolha **AWS US East (N. Virginia)**, que fica perto da API no Render.
3. No painel do projeto, clique em **Connect**. Desligue a opção **Connection pooling** e copie os dados de conexão. Eles aparecem num endereço assim:

   ```
   postgresql://USUARIO:SENHA@HOST/neondb?sslmode=require
   ```

4. Separe os três valores que a API vai usar:

   | Variável | Valor | Exemplo |
   |---|---|---|
   | `DB_URL` | `jdbc:postgresql://` + HOST + `/neondb?sslmode=require` | `jdbc:postgresql://ep-cool-sun-123456.us-east-1.aws.neon.tech/neondb?sslmode=require` |
   | `DB_USER` | USUARIO | `neondb_owner` |
   | `DB_PASSWORD` | SENHA | (a senha do Neon) |

   As tabelas são criadas pela própria API (Flyway) quando ela sobe pela primeira vez.

## 2. API e site no Render

1. Crie a conta em [render.com](https://render.com) entrando com o GitHub e autorize o acesso a este repositório.
2. Clique em **New** → **Blueprint** e escolha este repositório (branch `main`).
3. O Render mostra os dois serviços (`conectasolar-api` e `conectasolar-web`) e pede as configurações que faltam:

   | Serviço | Variável | Valor |
   |---|---|---|
   | conectasolar-api | `DB_URL`, `DB_USER`, `DB_PASSWORD` | os três valores do Neon |
   | conectasolar-api | `CORS_ORIGINS` | `https://conectasolar-web.onrender.com` |
   | conectasolar-api | `FRONTEND_URL` | `https://conectasolar-web.onrender.com` |
   | conectasolar-web | `VITE_API_URL` | `https://conectasolar-api.onrender.com` |

   O `JWT_SECRET` é gerado pelo próprio Render.

4. Clique em **Apply**. O primeiro deploy da API leva alguns minutos, porque o Maven baixa as dependências e compila o projeto.

> **Se os endereços forem outros:** o Render usa o nome do serviço no endereço (`https://NOME.onrender.com`), mas acrescenta um sufixo se o nome já estiver em uso. Depois do deploy, confira os endereços no painel. Se mudaram, corrija `CORS_ORIGINS` e `FRONTEND_URL` na API e `VITE_API_URL` no site. Depois disso, mande refazer o deploy do site em **Manual Deploy**, porque o endereço da API entra no site na hora do build.

## 3. Conferindo

1. Abra `https://conectasolar-api.onrender.com/actuator/health`. A resposta deve ser `{"status":"UP"}`.
2. Abra `https://conectasolar-api.onrender.com/swagger-ui.html` para ver a documentação da API.
3. Abra `https://conectasolar-web.onrender.com/login` e clique em **Entrar na demonstração**.

## Como a conta de demonstração se protege

Todo visitante entra na mesma conta (`demo@conectasolar.com`, senha `demo1234`). Por isso:

- ela pode pagar faturas, cadastrar faturas e negociar pedidos de serviço à vontade;
- ela **não** pode ser excluída nem cadastrar outra usina;
- senhas erradas não trancam a conta;
- faturas e pedidos de serviço voltam ao original sempre que a API acorda e todo dia às 4h.

Quem quiser testar tudo, inclusive o cadastro de usina, pode criar a própria conta na tela de login.

## Limites do plano gratuito

- **Render:** a API dorme depois de 15 minutos sem uso e o banco gratuito do próprio Render expira em 30 dias. É por isso que o banco fica no Neon.
- **Neon:** 1 GB de armazenamento por projeto. Cada usina nova gera o histórico de leituras simuladas dos últimos 400 dias (cerca de 20 mil leituras por inversor). Para gerar menos, defina `SIMULACAO_DIAS_HISTORICO` na API.

Os planos gratuitos mudam com o tempo. Antes de criar as contas, confira os limites atuais nas páginas de preços do [Neon](https://neon.com/pricing) e do [Render](https://render.com/pricing).
