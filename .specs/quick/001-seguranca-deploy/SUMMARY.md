# 001 · Resumo

- Login: `LoginRateLimiter` em memória, 5 falhas por IP por minuto, resposta 429 com `Retry-After`.
- Cadastro: `ALLOWED_EMAILS` (vírgula) no Render; o front já mostra o erro no campo e-mail.
- Front: cabeçalhos em `frontend/vercel.json`. O build servido com a CSP renderizou o login, carregou o CSS e aceitou as cores por `style` sem violação no console.
- Limite conhecido: contador zera ao reiniciar a API. Ver AD-006 no STATE.
