# ConectaSolar: frontend

Interface do ConectaSolar, app de monitoramento de usinas solares. O dono da usina acompanha a geração, confere as faturas da concessionária e pede serviços à empresa instaladora.

Os dados vêm da API em [`../conectasolar-api`](../conectasolar-api). Veja o [README da raiz](../README.md) para subir a aplicação completa.

**Stack:** React, TypeScript, TanStack Start, TanStack Query, Tailwind CSS, Recharts e Electron (versão desktop).

## Telas

- **Entrar e criar conta:** login e cadastro com e-mail e senha, recuperação de senha por link e aviso de conta bloqueada.
- **Cadastrar usina:** dados da usina e dos inversores. O histórico de geração aparece na hora.
- **Geração:** curva por hora no dia, totais por semana, mês e ano, e período personalizado. Mostra potência instantânea, economia, CO₂ evitado e performance ratio. Na visão Ano, compara a geração com o consumo das faturas.
- **Faturas:** cadastro, registro de pagamento e demonstrativo em PDF, com a geração da usina no mês.
- **Relatórios:** geração e consumo do ano, mês a mês, com opção de salvar em PDF.
- **Serviços:** pedidos de limpeza, vistoria e manutenção à instaladora, com proposta, aprovação, renegociação e os PDFs da proposta e do contrato.
- **Ajustes:** nome de exibição, foto e tema (guardados no navegador), e exclusão da conta com todos os dados.

## Como rodar

Com a API já rodando em http://localhost:8081:

```sh
npm install
npm run dev
```

Depois, abra http://localhost:8080.

Em desenvolvimento, o Vite repassa as chamadas de `/api` para a API em http://localhost:8081, então o site e a API ficam na mesma origem. Para apontar para uma API em outro endereço, copie `.env.example` para `.env` e ajuste `VITE_API_URL`.

## Scripts

| Comando | O que faz |
|---|---|
| `npm run dev` | Servidor de desenvolvimento em http://localhost:8080 |
| `npm run build` | Gera a versão de produção em `dist/` |
| `npm run lint` | Confere o código com ESLint e Prettier |
| `npm run electron:build:win` | Gera o app desktop para Windows |

## Estrutura

```
src/
  routes/       uma tela por arquivo (roteamento por arquivos do TanStack Start)
  components/   componentes reutilizáveis (gráfico, cartões, menu)
  lib/          acesso à API, sessão, tipos e formatação
electron/       janela do app desktop
```
