# Estado

**Última Atualização:** 2026-12-19
**Trabalho Atual:** nenhum

---

## Decisões Recentes (Últimos 60 dias)

### AD-012: Caixinhas em tabela própria, movimentos ligados à caixinha (2026-12-19)

**Decisão:** `savings_boxes` guarda várias caixinhas por usuário, cada uma com nome opcional, valor inicial, investimento ou taxa e mês de início. `savings_movements.box_id` aponta para a caixinha com `on delete cascade`; `user_id` fica no movimento para o `saved` do resumo somar sem join. A projeção continua no front e soma as caixinhas mês a mês.
**Razão:** o usuário guarda em mais de um lugar ao mesmo tempo (ex.: R$ 5 mil na Caixinha Turbo e R$ 10 mil na Caixinha Nubank).
**Trade-off:** `GET/PUT /api/savings` saem; o front antigo quebra no guardado até a Vercel publicar o novo. Excluir caixinha apaga os movimentos dela, e a tela confirma antes.
**Impacto:** migração V7 converte a reserva de cada usuário na primeira caixinha, aponta os movimentos para ela e apaga `savings`. Quem tinha movimento sem reserva ganha uma Caixinha Nubank com valor 0. Na seção, barras empilhadas por caixinha com legenda.

### AD-011: Taxas do guardado fixas na API, projeção no front (2026-12-19)

**Decisão:** enum `SavingsOption` guarda nome e taxa anual bruta de cada investimento; `GET /api/savings/options` entrega a lista. O front calcula a projeção mês a mês (`features/savings/projection.ts`).
**Razão:** não há API gratuita estável com as taxas das caixinhas; trocar o mês não precisa de ida ao servidor.
**Trade-off:** taxas envelhecem e precisam de revisão à mão (base: Focus de 14/12/2026, CDI médio 13,30% em 2027). Projeção sem IR. O mês de início é o do primeiro salvamento.
**Impacto:** migrações V5 (`savings`, coluna `investment`) e V6 (`savings_movements`). Aporte menos resgate do mês vai em `saved` no resumo e sai do saldo; o futuro da projeção só tem rendimento.

### AD-010: Recorrentes viram linhas reais geradas sob demanda (2026-12-19)

**Decisão:** série em `recurrences`; ao consultar um mês (lista ou resumo), a API cria as ocorrências que faltam em `transactions`, até 24 meses à frente. `generated_through` marca o último mês gerado; `SELECT ... FOR UPDATE` evita duplicar com lista e resumo simultâneos.
**Razão:** resumo, gráfico e calendário já somam `transactions` sem mudança. Editar ou excluir um mês é uma linha comum. O Render free dorme, então job agendado não é confiável.
**Trade-off:** consultar mês tem escrita (as transações deixaram de ser `readOnly`). Encerrar apaga a série e tira o selo também dos meses passados. Ocorrência recorrente não muda de mês.
**Impacto:** migração V4. `DELETE /api/transactions/{id}?scope=ONE|FOLLOWING`. Excluir categoria move também as séries (AD-007).

### AD-001: API Java no Render, front na Vercel (2026-12-17)

**Decisão:** React + Vite na Vercel; Spring Boot em container Docker no Render (free).
**Razão:** o usuário quis Java; a Vercel só executa Node, Python, Go e Ruby.
**Trade-off:** dois deploys em vez de um; o Render free dorme após 15 min sem tráfego.
**Impacto:** CORS configurado por `FRONTEND_URL`; keepalive agendado no GitHub Actions.

### AD-002: Postgres Neon (2026-12-17)

**Decisão:** PostgreSQL no Neon, migrations com Flyway.
**Razão:** relacional facilita somas por categoria; plano gratuito.
**Trade-off:** o Neon free suspende o compute após 5 min ocioso (cold start de ~1 s).
**Impacto:** o ping usa `/api/ping`, que não toca o banco, para não gastar horas de compute do Neon. Pool Hikari com `minimum-idle: 0` para liberar conexões.

### AD-003: Login com JWT próprio (2026-12-17)

**Decisão:** cadastro e login por e-mail/senha (BCrypt), token JWT HS256 assinado pela API, validado pelo resource server do Spring Security.
**Razão:** sem dependência de provedor externo, cabe no plano gratuito.
**Trade-off:** token guardado no `localStorage`, exposto a XSS; sem refresh token (expira em 7 dias).
**Impacto:** variável `JWT_SECRET` obrigatória com no mínimo 32 bytes.

### AD-004: oxlint no lugar de ESLint (2026-12-17)

**Decisão:** manter o oxlint que o template do Vite 8 já traz.
**Razão:** o scaffold oficial passou a usar oxlint; trocar só adiciona dependências.
**Impacto:** diverge da skill `stack-react-vite` (registrar no nova-stack).

### AD-005: Categorias viram tabela com cor (2026-12-17)

**Decisão:** tabela `categories` com as 14 padrão (sem dono, ids fixos) e as do usuário; `transactions.category_id` substitui o texto do enum.
**Razão:** o usuário quis criar categorias e escolher a cor.
**Trade-off:** editar e excluir categoria ficaram para depois; as padrão não mudam de cor.
**Impacto:** a cor vem da API; a migração V2 converte lançamentos antigos (coberto por `MigrationIT`).

### AD-006: Proteções antes do deploy público (2026-12-18)

**Decisão:** limite de 5 senhas erradas por IP por minuto (em memória), cadastro restrito por `ALLOWED_EMAILS` e CSP estrita na Vercel.
**Razão:** login sem limite aceitava força bruta; cadastro aberto deixava estranhos usarem a API; token no localStorage fica exposto a XSS.
**Trade-off:** o contador zera quando a API reinicia. O IP vem do último valor do X-Forwarded-For; se o Render tiver mais de um proxy, usuários diferentes podem dividir o mesmo contador.
**Impacto:** `ALLOWED_EMAILS` precisa ser configurado no Render. A CSP libera só `https://*.onrender.com` para a API.

### AD-007: Excluir categoria move os lançamentos para "Outros" (2026-12-18)

**Decisão:** `DELETE /api/categories/{id}` move os lançamentos para a padrão "Outros" do mesmo tipo (`…0109` gasto, `…0205` entrada) e apaga a categoria, na mesma transação.
**Razão:** bloquear a exclusão obrigaria o usuário a reclassificar lançamentos um a um; apagar os lançamentos perderia dinheiro registrado.
**Trade-off:** a categoria original de cada lançamento se perde. A caixa de confirmação avisa antes.
**Impacto:** depende dos ids fixos da migração V2. O tipo de categoria e de lançamento não muda na edição.

### AD-008: API publicada pelo deploy hook do Render (2026-12-18)

**Decisão:** job `deploy-api` no GitHub Actions faz POST no deploy hook do Render depois do `verify`, em push na main. `autoDeployTrigger: "off"` no `render.yaml`.
**Razão:** com `rootDir: backend`, o auto-deploy do Render pulou o push de `d831d57` + `4f30914`, provavelmente porque o último commit só mexia no front.
**Trade-off:** todo push verde na main republica a API, mesmo sem mudança no backend (cold start de alguns minutos no plano free). O hook publica o último commit da main, que pode ser mais novo que o testado se dois pushes chegarem juntos.
**Impacto:** segredo `RENDER_DEPLOY_HOOK_URL` obrigatório no GitHub; sem ele o job pula o deploy.

### AD-009: Tokens revogáveis e cadastro fechado por padrão (2026-12-18)

**Decisão:** `users.token_version` vai no claim `ver` do JWT e é conferido no banco a cada requisição; "Sair" incrementa a versão. `ALLOWED_EMAILS` vazio fecha o cadastro (`*` abre). Cadastro limitado a 5 tentativas por IP por hora.
**Razão:** auditoria de segurança: token vazado valia 7 dias sem como cancelar, e esquecer `ALLOWED_EMAILS` abria o cadastro para qualquer pessoa.
**Trade-off:** uma consulta leve ao banco por requisição autenticada. Sair num aparelho desconecta todos. O token continua no `localStorage`: trocar por cookie HttpOnly exigiria a Vercel repassar `/api` ao Render na mesma origem, e o cold start do Render no plano free passa do tempo limite do proxy.
**Impacto:** após o deploy todo usuário entra de novo (tokens antigos não têm `ver`). Supera a parte "vazio libera todos" do AD-006.

---

## Bloqueios Ativos

Nenhum.

---

## Lições Aprendidas

### L-002: Endereço da API do Render vem com sufixo

**Contexto:** a quick 006 fixou a CSP em `https://spendy-api.onrender.com`, o exemplo do `docs/deploy.md`.
**Problema:** o Render publicou a API em `https://spendy-api-u38i.onrender.com`; a CSP bloqueou toda chamada e o login mostrou "Sem conexão".
**Solução:** CSP com o endereço real e checagem no job `deploy-web` contra a variável `API_URL` do GitHub.
**Previne:** publicar CSP que não libera a API (confira `gh variable list` antes de fixar URLs).

### L-001: `mvnw.cmd` não é achado pelo cmd.exe do verify

**Contexto:** `verify.mjs` roda comandos com `shell: true` no Windows.
**Problema:** com `NoDefaultCurrentDirectoryInExePath`, o cmd.exe não procura executáveis na pasta atual.
**Solução:** `.\\mvnw.cmd` com caminho explícito.
**Previne:** gate falhando só no Windows (registrar na `stack-java-spring`).

### L-002: caminho longo no git do Windows

**Contexto:** a pasta do projeto tem caminho profundo.
**Problema:** `git add` falhou com "Filename too long" em arquivos Java.
**Solução:** `git config core.longpaths true` e `.gitattributes` com `eol=lf`.
**Previne:** commit parcial do backend.

---

## Tarefas Rápidas Concluídas

| #   | Descrição | Data | Commit | Status |
| --- | --------- | ---- | ------ | ------ |
| 001 | Segurança antes do deploy público | 2026-12-18 | b9f9bf8 | Concluída |
| 002 | Uso no celular (folha do + Novo, nada passa da tela, campo de data) | 2026-12-18 | 68316e9, 05c231a | Concluída |
| 003 | Ajustes visuais (nome Spendy, botão Novo, categorias em ordem, lançamentos por dia) | 2026-12-18 | — | Concluída |
| 005 | Calendário de gastos do mês acima dos lançamentos | 2026-12-18 | — | Concluída |
| 006 | Endurecer a segurança (cadastro fechado, revogação de token, limite no cadastro, CSP) | 2026-12-18 | — | Concluída |

---

### L-003: `spring-boot:test-run` usa banco descartável (2026-12-17)

**Problema:** cada reinício da API local criava um Postgres novo do Testcontainers. A conta e o salário cadastrados ficaram num container parado.
**Correção:** API local passa a usar `scripts/dev-api.mjs`, com o Postgres do `backend/compose.yaml` em volume nomeado. Os dados antigos foram copiados com pg_dump.

## Ideias Adiadas

- [ ] Playwright e2e do fluxo login → lançar gasto, contra a API real — Capturada durante: controle-gastos
- [ ] IT do cadastro simultâneo contra o Postgres real (auditor r2, consider) — Capturada durante: controle-gastos

---

## Pendências

- [ ] Confirmar se conexões ociosas impedem a suspensão do Neon (incerto; mitigado com `minimum-idle: 0`)
