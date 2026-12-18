# Publicação (plano gratuito)

1. **Neon:** crie um projeto e copie host, banco, usuário e senha. Monte `DATABASE_URL` como `jdbc:postgresql://<host>/<banco>?sslmode=require`.
2. **Render:** New → Blueprint → este repositório (lê `render.yaml`). Preencha `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `FRONTEND_URL` e `ALLOWED_EMAILS` (seu e-mail; sem ele qualquer pessoa pode se cadastrar). O `JWT_SECRET` é gerado sozinho.
3. **Vercel:** importe o repositório com *Root Directory* = `frontend`. Defina `VITE_API_URL` com a URL do Render.
4. **Keepalive:** no GitHub, em Settings → Secrets and variables → Actions → Variables, crie `API_URL` (Render) e `FRONTEND_URL` (Vercel). O workflow `keepalive` chama `/api/ping` a cada 10 minutos.

O `/api/ping` não consulta o banco. Assim o Render fica acordado e o Neon continua suspendendo quando ninguém usa, sem gastar a cota de compute.
