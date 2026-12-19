# Publicação (plano gratuito)

O Spendy roda em três serviços gratuitos. O GitHub Actions testa cada push na `main` e só então libera a publicação.

| Peça | Serviço | Endereço esperado |
| --- | --- | --- |
| Banco PostgreSQL | Neon, região AWS US East (N. Virginia) | host `ep-...us-east-1.aws.neon.tech` |
| API Spring Boot | Render, região Virginia, Docker | `https://spendy-api.onrender.com` |
| Front React | Vercel | `https://spendy.vercel.app` |

## Como o CI/CD funciona

```text
push na main
   └─ GitHub Actions: job verify (tipos, lint, testes unitários e de integração, build)
        ├─ passou → job deploy-web publica o front na Vercel
        └─ passou → job deploy-api chama o deploy hook do Render, que publica a API
   Se o verify falhar, nada é publicado.
```

- A Vercel não publica sozinha: `frontend/vercel.json` tem `git.deploymentEnabled: false`. Quem publica é o job `deploy-web` do `.github/workflows/verify.yml`.
- O Render não publica sozinho: `render.yaml` tem `autoDeployTrigger: "off"`. Quem publica é o job `deploy-api`, que faz um POST no deploy hook do serviço. As migrações do banco (Flyway) rodam quando a API sobe.
- O auto-deploy do Render foi desligado porque, com `rootDir: backend`, ele pulou um push cujo último commit só mexia no front.
- Enquanto os segredos da Vercel ou o `RENDER_DEPLOY_HOOK_URL` não existirem no GitHub, o job correspondente termina sem publicar e o CI continua verde.

## Ordem dos passos

Siga na ordem. Cada serviço precisa do endereço do anterior.

### 1. Neon (banco)

1. Entre em https://console.neon.tech e crie uma conta com o GitHub.
2. Clique em **New Project**. Nome: `spendy`. Postgres: 17. Região: **AWS US East 1 (N. Virginia)**.
3. Na tela do projeto, clique em **Connect**. Desmarque **Connection pooling** para pegar a conexão direta.
4. A tela mostra uma linha assim: `postgresql://USUARIO:SENHA@HOST/neondb?sslmode=require`. Anote as três partes:
   - `DATABASE_URL` = `jdbc:postgresql://HOST/neondb?sslmode=require`
   - `DATABASE_USERNAME` = `USUARIO` (normalmente `neondb_owner`)
   - `DATABASE_PASSWORD` = `SENHA`

Não precisa criar tabelas. A API cria tudo na primeira vez que sobe.

### 2. Render (API)

1. Entre em https://dashboard.render.com e crie uma conta com o GitHub.
2. Clique em **New** → **Blueprint**. Autorize o Render a ler o repositório `PedroCPdev/Spendy` e selecione-o.
3. O Render lê o `render.yaml` e mostra o serviço `spendy-api`. Preencha as variáveis que ele pede:

   | Variável | Valor |
   | --- | --- |
   | `DATABASE_URL` | a URL `jdbc:postgresql://...` do passo 1 |
   | `DATABASE_USERNAME` | usuário do Neon |
   | `DATABASE_PASSWORD` | senha do Neon |
   | `FRONTEND_URL` | `https://spendy.vercel.app` (ajuste no passo 3 se a Vercel der outro endereço) |
   | `ALLOWED_EMAILS` | seu e-mail (vários separados por vírgula). Vazio fecha o cadastro; `*` libera qualquer e-mail |

   O `JWT_SECRET` é gerado pelo Render. Não preencha.
4. Clique em **Apply**. O primeiro build leva de 5 a 10 minutos.
5. Copie o endereço do serviço no topo da página (ex.: `https://spendy-api.onrender.com`).
6. Abra `https://SEU-ENDERECO/api/ping` no navegador. A resposta certa é `{"status":"ok"}`.
7. Em **Settings** → **Build & Deploy**, confira que **Auto-Deploy** está em **Off**.
8. Na mesma tela, copie o **Deploy Hook**. É uma URL secreta: quem tiver ela publica a API. Ela vai para o GitHub no passo 4.

### 3. Vercel (front)

1. Entre em https://vercel.com e crie uma conta com o GitHub.
2. Clique em **Add New** → **Project** e importe `PedroCPdev/Spendy`.
3. Em **Root Directory**, clique em **Edit** e escolha `frontend`. O framework Vite é detectado sozinho.
4. Em **Environment Variables**, crie `VITE_API_URL` com o endereço da API do passo 2, sem barra no final. Nas publicações pelo CI, o valor vem da variável `API_URL` do GitHub (passo 4), porque a Vercel não entrega variáveis "sensitive" para a CLI.
5. Clique em **Deploy**. Ao terminar, anote o endereço do site (ex.: `https://spendy.vercel.app`).
6. Se o endereço for diferente de `https://spendy.vercel.app`, volte ao Render em **Environment**, corrija `FRONTEND_URL` e salve. A API reinicia sozinha.

### 4. Ligar o CI/CD no GitHub

1. Na Vercel, abra **Account Settings** → **Tokens** → **Create Token**. Nome: `github-actions-spendy`. Copie o token: ele só aparece uma vez.
2. No projeto da Vercel, abra **Settings** → **General** e copie o **Project ID**.
3. Em **Account Settings** → **General** (ou nas Settings do time, se o projeto estiver num time), copie o **Vercel ID** / **Team ID**. Esse é o `VERCEL_ORG_ID`.
4. No GitHub, abra o repositório → **Settings** → **Secrets and variables** → **Actions**.
5. Na aba **Secrets**, clique em **New repository secret** quatro vezes:

   | Secret | Valor |
   | --- | --- |
   | `VERCEL_TOKEN` | token do item 1 |
   | `VERCEL_PROJECT_ID` | Project ID do item 2 |
   | `VERCEL_ORG_ID` | ID do item 3 |
   | `RENDER_DEPLOY_HOOK_URL` | Deploy Hook do Render (passo 2, item 8) |

6. Na aba **Variables**, crie duas variáveis para o keepalive:

   | Variable | Valor |
   | --- | --- |
   | `API_URL` | endereço da API, ex.: `https://spendy-api.onrender.com` |
   | `FRONTEND_URL` | endereço do site, ex.: `https://spendy.vercel.app` |

### 5. Conferir

1. No GitHub, abra **Actions** → **verify** → a última execução → **Re-run all jobs**.
2. O job `verify` termina em cerca de 2 minutos. Depois o `deploy-web` publica o front e o `deploy-api` pede o deploy da API ao Render (de 5 a 10 minutos até ela subir).
3. Abra o site, crie a conta com o e-mail de `ALLOWED_EMAILS` e lance um gasto.

## Keepalive

O plano gratuito do Render desliga a API depois de 15 minutos sem acesso. Ligar de novo leva cerca de 90 segundos. A API fica acordada das 7h às 22h de Brasília. Fora desse horário ela dorme, e o primeiro acesso espera a partida.

Das 7h às 22h são cerca de 465 horas por mês, dentro das 750 horas gratuitas do Render.

### Pinger principal: cron-job.org

O cron do GitHub Actions atrasa muito: o agendamento de 10 minutos roda a cada 4 ou 5 horas. Por isso quem mantém a API acordada é o [cron-job.org](https://cron-job.org), gratuito.

1. Crie uma conta no cron-job.org e clique em **Create cronjob**.
2. Em **URL**, use `https://SEU-ENDERECO/api/ping`.
3. Em **Execution schedule**, escolha **Custom**. Marque os minutos 0, 5, 10, ..., 55 e as horas de 6 a 21.
4. Em **Advanced**, troque o **Time zone** para `America/Sao_Paulo` e o **Timeout** para 120 segundos.
5. Salve. Na aba **History**, as chamadas devem responder `200`.

A hora 6 entra para que o ping das 6:55 ligue a API antes das 7h. O último ping, às 21:55, a mantém acordada até cerca de 22:10.

### Reserva: workflow `keepalive`

O workflow chama `/api/ping` e o site a cada 10 minutos no mesmo horário. Ele só ajuda quando o GitHub cumpre o agendamento.

O `/api/ping` não consulta o banco. O Neon continua suspendendo quando ninguém usa, sem gastar a cota de compute.

## Problemas comuns

| Sintoma | Causa provável | Correção |
| --- | --- | --- |
| Site abre, mas login dá "erro de conexão" | `VITE_API_URL` errado, ou API dormindo | Confira a variável na Vercel. Abra `/api/ping` e espere até 1 minuto |
| Console mostra erro de CORS | `FRONTEND_URL` no Render diferente do endereço do site | Corrija `FRONTEND_URL` no Render (aceita vários, separados por vírgula) |
| Render não publica depois do push | `verify` falhou ou `RENDER_DEPLOY_HOOK_URL` ausente | Veja o job `deploy-api` na aba Actions do GitHub |
| `deploy-web` mostra "Deploy do front pulado" | Faltam segredos da Vercel no GitHub | Refaça o passo 4 |
| Cadastro diz "Cadastro não liberado" | E-mail fora de `ALLOWED_EMAILS` | Corrija a variável no Render |
