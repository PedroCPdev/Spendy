# 001 · Segurança antes do deploy público

| ID | Requisito | Teste | Status |
| --- | --- | --- | --- |
| SEC-01 | Após 5 senhas erradas do mesmo IP em 1 minuto, o login responde 429 com `Retry-After` até o minuto acabar. Login certo zera a contagem. O IP é o último valor do `X-Forwarded-For`. | `LoginRateLimiterTest` (3), `ApiIT › sec01_limiteDeTentativas` | Verificado |
| SEC-02 | Com `ALLOWED_EMAILS` preenchido, cadastro de e-mail fora da lista responde 400 no campo `email`. Comparação sem diferenciar maiúsculas. Vazio libera todos. | `AuthServiceTest › sec02_*` (2) | Verificado |
| SEC-03 | A Vercel envia CSP sem `unsafe-inline`, `X-Frame-Options: DENY`, `nosniff`, `Referrer-Policy` e `Permissions-Policy`. | `scripts/vercel-headers.test.mjs` (3) + build servido com a CSP no navegador, sem violação | Verificado |

Evidência: `evidencias/verify-build.txt`.
