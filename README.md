# Gastos

Controle de gastos do mês: salário, entradas extras, gastos por categoria e saldo.

- `frontend/`: React + Vite + TypeScript, publicado na **Vercel**.
- `backend/`: Spring Boot 4 (Java 21), publicado no **Render** via Docker.
- Banco: **Neon** (PostgreSQL), migrations Flyway em `backend/src/main/resources/db/migration`.

## Rodar local

Requisitos: Node 22+, Java 21+, Docker.

```bash
# API com Postgres em container (Testcontainers), porta 8080
cd backend && ./mvnw spring-boot:test-run

# Front, porta 5173
cd frontend && npm install && npm run dev
```

## Verificar

```bash
node scripts/verify.mjs quick   # tipos, lint, testes unitários
node scripts/verify.mjs full    # + testes de integração da API (precisa de Docker)
node scripts/verify.mjs build   # + build de produção do front
```

## Publicar (tudo no plano gratuito)

1. **Neon:** crie um projeto e copie host, banco, usuário e senha. Monte `DATABASE_URL` como `jdbc:postgresql://<host>/<banco>?sslmode=require`.
2. **Render:** New → Blueprint → este repositório (lê `render.yaml`). Preencha `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `FRONTEND_URL` e `ALLOWED_EMAILS` (seu e-mail; sem ele qualquer pessoa pode se cadastrar). O `JWT_SECRET` é gerado sozinho.
3. **Vercel:** importe o repositório com *Root Directory* = `frontend`. Defina `VITE_API_URL` com a URL do Render.
4. **Keepalive:** no GitHub, em Settings → Secrets and variables → Actions → Variables, crie `API_URL` (Render) e `FRONTEND_URL` (Vercel). O workflow `keepalive` chama `/api/ping` a cada 10 minutos.

O `/api/ping` não consulta o banco. Assim o Render fica acordado e o Neon continua suspendendo quando ninguém usa, sem gastar a cota de compute.
