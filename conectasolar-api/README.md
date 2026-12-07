# ConectaSolar API

API REST do **ConectaSolar**, app de monitoramento de usinas solares. Ela fornece ao [frontend](https://github.com/ViniciusBeraldoAngelo/solar-flow-report) o login, os dados de geração, os indicadores da usina e as faturas da concessionária.

**Stack:** Java 21, Spring Boot 3.5, Spring Security (JWT), Spring Data JPA, PostgreSQL, Flyway, springdoc-openapi (Swagger), JUnit 5 e Docker.

## O que a API faz

- **Contas:** cadastro e login com senha criptografada (BCrypt) e token JWT.
- **Usinas e inversores:** cada usuário cadastra as suas usinas e só enxerga as próprias.
- **Geração:** curva por hora no dia, totais por dia na semana e no mês, totais por mês no ano, e curva horária média num período personalizado.
- **Indicadores:** produção, variação em relação ao período anterior, potência instantânea, economia em reais, CO₂ evitado e performance ratio.
- **Faturas:** cadastro mensal, registro de pagamento e status calculado pelas datas (paga, pendente ou vencida).
- **Serviços:** o dono da usina pede limpeza, vistoria, manutenção ou ampliação à instaladora e negocia a proposta (aprovar, pedir revisão, recusar ou cancelar). Cada etapa só aceita as ações válidas para ela.
- **Leituras simuladas:** enquanto não há inversores reais conectados, um job grava uma leitura a cada 15 minutos para cada inversor.

## Como as leituras são simuladas

O `ModeloSolar` gera dados com o comportamento de uma usina de verdade:

- A duração do dia varia ao longo do ano, e a irradiância segue uma curva em forma de sino com pico perto do meio-dia solar.
- A nebulosidade é sorteada por dia (maior entre outubro e março, a estação chuvosa) e por intervalo (nuvens passageiras).
- A potência considera as perdas do sistema e o limite de saída do inversor (clipping).

O modelo é determinístico: a mesma usina, no mesmo instante, sempre gera a mesma leitura. Uma usina simulada produz cerca de 1.450 a 1.500 kWh por kWp ao ano, a faixa típica do Centro-Oeste.

Quando a API sobe, o job completa as leituras que faltam desde a última gravada. Na primeira vez, preenche 400 dias de histórico. Quando uma usina nova é cadastrada, o histórico dela é gerado na hora.

## Como a instaladora é simulada

Ainda não existe um painel para a empresa instaladora. Enquanto isso, a `InstaladoraSimulada` faz esse papel: alguns segundos depois de cada pedido, ela envia uma proposta, e a cada revisão pedida o valor cai 8%. Também confirma os serviços aprovados. As regras de etapa ficam na entidade `SolicitacaoServico`:

```
ENVIADA -> PROPOSTA -> APROVADA -> CONFIRMADA
              |  ^
              v  |
          RENEGOCIANDO

Em PROPOSTA o cliente também pode recusar; até a confirmação, pode cancelar.
```

Uma ação fora de hora (por exemplo, aprovar um pedido que ainda não tem proposta) responde 409.

## Arquitetura

```
controller  ->  service  ->  repository  ->  PostgreSQL
   (HTTP)     (regras)     (Spring Data)
```

Os pacotes são organizados por assunto: `auth`, `usuario`, `usina`, `geracao`, `fatura`, `servico` e `simulacao`.

- As leituras são agregadas no banco (soma por hora, dia ou mês). A data e a hora locais de cada leitura ficam gravadas no fuso da usina.
- O histórico inicial é gravado com JDBC em lote, porque são dezenas de milhares de linhas.
- Uma usina de outra pessoa responde 404 em vez de 403, para não revelar que o id existe.
- Os erros seguem o padrão Problem Details (RFC 9457).

## Como rodar

### Com Docker (mais simples)

```bash
docker compose up --build
```

Esse comando sobe o PostgreSQL e a API em http://localhost:8081.

### Sem Docker

Você precisa de Java 21, Maven e um PostgreSQL rodando, com um banco `conectasolar` e um usuário `conectasolar` com senha `conectasolar`. Depois:

```bash
mvn spring-boot:run
```

Para usar outros dados de conexão, defina as variáveis de ambiente listadas em `.env.example`.

### Conta de demonstração

Na primeira execução, a API cria uma conta com usina, inversores e faturas:

- **E-mail:** `demo@conectasolar.com`
- **Senha:** `demo1234`

Para não criar essa conta, defina `DEMO_ATIVA=false`.

## Documentação

Com a API rodando, abra http://localhost:8081/swagger-ui.html.

Para testar as rotas protegidas no Swagger: chame `POST /api/auth/login`, copie o `token` e clique em **Authorize**.

| Método | Rota | O que faz |
|---|---|---|
| POST | `/api/auth/registro` | Cria uma conta e devolve o token |
| POST | `/api/auth/login` | Entra com e-mail e senha (bloqueia a conta por 15 min após 5 erros seguidos) |
| POST | `/api/auth/esqueci-senha` | Envia um link de redefinição de senha, válido por 1 hora |
| POST | `/api/auth/redefinir-senha` | Cria uma senha nova a partir do link |
| GET | `/api/me` | Dados do usuário e das suas usinas |
| DELETE | `/api/me` | Exclui a conta e todos os dados (pede a senha) |
| GET | `/api/usinas` | Lista as usinas do usuário |
| POST | `/api/usinas` | Cadastra uma usina e seus inversores |
| GET | `/api/usinas/{id}` | Detalha uma usina |
| GET | `/api/usinas/{id}/geracao?periodo=dia` | Pontos do gráfico (`dia`, `semana`, `mes`, `ano` ou `periodo` com `de` e `ate`) |
| GET | `/api/usinas/{id}/indicadores?periodo=dia` | Indicadores do período |
| GET | `/api/usinas/{id}/faturas` | Faturas da usina |
| POST | `/api/usinas/{id}/faturas` | Registra a fatura de um mês |
| PATCH | `/api/faturas/{id}/pagamento` | Marca a fatura como paga |
| GET | `/api/usinas/{id}/solicitacoes` | Pedidos de serviço da usina |
| POST | `/api/usinas/{id}/solicitacoes` | Pede um serviço à instaladora |
| POST | `/api/solicitacoes/{id}/aprovar` | Aprova a proposta atual |
| POST | `/api/solicitacoes/{id}/contraproposta` | Pede uma proposta revisada |
| POST | `/api/solicitacoes/{id}/recusar` | Recusa a proposta |
| POST | `/api/solicitacoes/{id}/cancelar` | Desiste do pedido |
| DELETE | `/api/solicitacoes/{id}` | Remove do histórico um pedido encerrado |

## Segurança da conta

- **Bloqueio:** depois de 5 senhas erradas seguidas, a conta fica bloqueada por 15 minutos (resposta `423`). Um login certo zera a contagem.
- **Recuperação de senha:** o link leva um token aleatório; o banco guarda só o hash SHA-256 dele. O link vale 1 hora e serve uma vez só. Redefinir a senha também desbloqueia a conta. Por enquanto o e-mail é simulado: o texto com o link aparece no log da API.
- **Exclusão de conta (LGPD):** `DELETE /api/me` pede a senha e apaga usinas, leituras, faturas, pedidos e a própria conta.

## Testes

```bash
mvn test
```

Os testes de integração sobem a aplicação inteira com um banco H2 em memória e um relógio fixo. Eles cobrem login, bloqueio após tentativas erradas, recuperação de senha, exclusão de conta, validação, acesso a dados de outro usuário, geração, indicadores, simulação sem leituras duplicadas, o ciclo de vida das faturas e a negociação completa de um pedido de serviço. Os testes unitários cobrem o modelo solar, os períodos, o status das faturas e as regras de etapa dos pedidos.

A cada push, o GitHub Actions roda `mvn verify`.

## Próximos passos

- Integrar com as APIs dos fabricantes de inversores para receber leituras reais.
- Painel próprio para a empresa instaladora responder os pedidos.
- Alertas de queda de geração.
