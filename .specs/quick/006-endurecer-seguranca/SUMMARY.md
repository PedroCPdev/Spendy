# 006 · Resumo

- Cadastro fechado por padrão: `ALLOWED_EMAILS` vazio recusa todo e-mail; `*` abre. `scripts/dev-api.mjs` e `TestGastosApplication` usam `*`.
- "Sair" revoga os tokens: migração `V3__token_version.sql`, claim `ver` no JWT e `TokenVersionValidator` no decoder (que também passou a exigir emissor `gastos`). Sair num aparelho desconecta todos.
- `LoginRateLimiter` virou `AttemptLimiter` com janela configurável; cadastro limitado a 5 tentativas por IP por hora (`app.signup-attempts-per-hour`).
- CSP com `connect-src` só para `https://spendy-api-u38i.onrender.com` (corrigido após o deploy: o primeiro valor não era o endereço real e bloqueou o login); Postgres local em `127.0.0.1`.
- Depois do deploy, todo usuário precisa entrar de novo: tokens antigos não têm `ver`.
