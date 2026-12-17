# Gastos

**Cliente:** projeto pessoal (Pedro) · **Contrato:** n/a
**Uso de IA:** permitido · **Confidencialidade:** dados financeiros pessoais, nunca commitar `.env`

**Visão:** página web clara e objetiva para controlar gastos por categoria, entradas e salário do mês.
**Para:** uma pessoa controlando as próprias finanças, com login individual.
**Resolve:** saber quanto entrou, quanto saiu, em quais categorias e quanto sobra no mês.

## Objetivos

- Registrar um gasto em menos de 10 segundos (menu lateral ou botão dropdown).
- Ver no painel do mês: salário, total de entradas, total gasto, saldo e gasto por categoria.

## Tech Stack

**Núcleo:**

- Front-end: React 19 + Vite 8 + TypeScript 7, hospedado na Vercel (plano gratuito)
- API: Java 21 + Spring Boot 4.2, hospedada no Render (plano gratuito, Docker)
- Banco de dados: PostgreSQL no Neon (plano gratuito)

**Dependências principais:** TanStack Query, React Hook Form + Zod, Tailwind CSS 4, Spring Security (JWT HS256), Flyway.

## Escopo

**A v1 inclui:**

- Cadastro e login com e-mail e senha
- Salário mensal configurável
- Lançamento de gastos (com categoria) e entradas extras
- Painel mensal com totais, saldo e gasto por categoria
- Ping agendado no GitHub Actions para manter a API acordada

**Explicitamente fora de escopo:**

- Categorias personalizadas, orçamentos por categoria, gráficos históricos
- Importação de extrato bancário, multi-moeda
- Recuperação de senha por e-mail

## Restrições

- Recursos: só planos gratuitos (Vercel, Render, Neon, GitHub Actions).
- Técnicas: a Vercel não executa Java, então a API roda no Render.
