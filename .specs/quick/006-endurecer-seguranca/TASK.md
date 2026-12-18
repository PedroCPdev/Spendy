# 006 · Endurecer a segurança

Origem: auditoria de 2026-12-18. Nenhuma falha de isolamento entre usuários; seis pontos de risco baixo ou médio.

| ID | Requisito | Teste | Status |
| --- | --- | --- | --- |
| SEC-02 | `ALLOWED_EMAILS` vazio fecha o cadastro. `*` libera qualquer e-mail (usado no dev local e nos testes). | `AuthServiceTest › sec02_*` (3) | Verificado |
| SEC-04 | "Sair" chama `POST /api/me/logout`, que incrementa `users.token_version`. Todo JWT leva o claim `ver`; token com versão antiga, sem `ver` ou de usuário apagado responde 401. | `ApiIT › sec04_sairRevogaTokens`, `AuthPage.test › SEC-04` | Verificado |
| SEC-05 | Cada IP faz no máximo 5 tentativas de cadastro por hora; a sexta responde 429 com `Retry-After`. | `AttemptLimiterTest › sec05_janelaDeUmaHora`, `ApiIT › sec05_limiteDeCadastro` | Verificado |
| SEC-03 | A CSP libera em `connect-src` só `https://spendy-api-u38i.onrender.com` (endereço real da API); o deploy-web falha se a CSP não liberar a `API_URL`. | `scripts/vercel-headers.test.mjs` | Verificado |
| OPS-02 | O Postgres local do `compose.yaml` escuta só em `127.0.0.1:5433`. | none (config local) | Feito |

Cenários: sucesso (login após sair, e-mail liberado), sem sucesso (lista vazia, sexto cadastro), falha (token revogado ou sem `ver`).

Fora do escopo: token no `localStorage` continua (ver AD-009).

Evidência: `evidencias/verify-build.txt`.
