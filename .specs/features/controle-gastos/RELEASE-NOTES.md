# Release Notes · Controle de Gastos (v0.1.0, 2026-12-17)

## O que foi entregue

- Cadastro e login com e-mail e senha. Cada usuário vê só os próprios lançamentos.
- Salário mensal configurável, contado como entrada em todos os meses.
- Lançamento de gastos com categoria (Comida, Transporte, Lazer, Educação, Saúde, Moradia, Contas, Compras, Outros) e de entradas extras (Freelance, Investimentos, Presente, Reembolso, Outros).
- Painel do mês: salário, total de entradas, total gasto, saldo (vermelho quando negativo), gasto por categoria com porcentagem e lista de lançamentos com exclusão.
- Formulários no menu lateral (abas Gasto, Entrada, Salário) e botão dropdown "+ Novo" que abre o formulário escolhido.
- Navegação entre meses pelas setas ao lado do título.
- Workflow `keepalive` que chama `/api/ping` a cada 10 minutos; o ping não consulta o banco.
- Configs de deploy: `render.yaml` + `backend/Dockerfile` (Render), `frontend/vercel.json` (Vercel).

Commits: `0a1d860`, `7c59d86`, `35eda1c`, `1060070` e o ajuste do `mvnw`.

## O que foi removido

Nada foi removido nesta entrega.

## Decisões no caminho

- AD-001: a API Java roda no Render, porque a Vercel não executa Java. São dois deploys.
- AD-002: Postgres no Neon; o ping evita o banco para não consumir horas de compute.
- AD-003: JWT próprio (HS256, 7 dias) guardado no `localStorage`.
- AD-004: oxlint no lugar do ESLint, como o template do Vite 8 já traz.

## Estado da entrega

- `node scripts/verify.mjs build`: OK. Front 22 testes, API 11 unitários + 15 de integração em Postgres 17, build de produção OK. Log em `evidencias/verify-build.txt`.
- Matriz: 20 de 21 requisitos Verificados com dupla evidência. OPS-02 depende do primeiro run agendado no GitHub após o push.
- Conferido no navegador contra a API local: cadastro, lançamentos, painel e dropdown.
- Revisão do auditor independente: não rodou.

## Ficou de fora

- Teste e2e com Playwright do fluxo completo.
- Editar lançamento existente.
- Confirmar se conexões ociosas impedem a suspensão do Neon.
