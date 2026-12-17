# Tarefas de Controle de Gastos

**Design**: `.specs/features/controle-gastos/design.md`
**Status**: Em Andamento

## Plano de Execução

```
Fase 1 (API):   T1 → T2 → T3 → T4 → T5
Fase 2 (Front): T6 → T7 → T8 → T9
Fase 3 (Ops):   T5, T9 → T10
```

## Detalhamento

| Tarefa | O quê | Onde | Depende de | Requisitos | Tests | Gate | Commit |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | Schema Flyway, entidades, config, ping, erros | `backend/.../shared`, `db/migration` | — | OPS-01 | integration | full | `feat(api): schema, ping e tratamento de erros` |
| T2 | Cadastro, login, JWT, segurança | `backend/.../auth`, `shared/SecurityConfig` | T1 | AUTH-01..04 | unit + integration | full | `feat(api): cadastro e login com jwt` |
| T3 | Perfil e salário | `backend/.../users` | T2 | SAL-01, SAL-02 | integration | full | `feat(api): salario mensal` |
| T4 | Lançamentos do usuário | `backend/.../transactions` | T2 | TRX-01..05, AUTH-05 | unit + integration | full | `feat(api): lancamentos de gastos e entradas` |
| T5 | Resumo do mês | `backend/.../summary` | T4 | SUM-01, SUM-02 | unit + integration | full | `feat(api): resumo mensal por categoria` |
| T6 | HTTP client, sessão, login/cadastro | `frontend/src/lib`, `features/auth` | — | AUTH-06 | unit (MSW) | quick | `feat(web): login e cadastro` |
| T7 | API de finanças + formulários | `features/finance/api.ts`, forms | T6 | TRX-01..03, SAL-02 | unit (MSW) | quick | `feat(web): formularios de lancamento e salario` |
| T8 | Painel: cards, categorias, lista | `features/finance/*` | T7 | SUM-01..04, TRX-04..06 | unit (MSW) | quick | `feat(web): painel do mes` |
| T9 | Layout com menu lateral e dropdown "Novo" | `Dashboard.tsx`, `NewMenu.tsx` | T8 | TRX-07 | unit (MSW) | quick | `feat(web): menu lateral e dropdown novo` |
| T10 | CI, keepalive, Dockerfile, render.yaml, vercel.json | `.github/workflows`, raiz | T5, T9 | OPS-02 | none (config) | build | `ci: verify, keepalive e configs de deploy` |

Cada tarefa com comportamento cobre sucesso, sem sucesso e falha nos testes.

## Validação de Co-localização de Testes

| Tarefa | Camada | Matriz exige | Tarefa diz | Status |
| --- | --- | --- | --- | --- |
| T1–T5 | API (service, controller) | unit + integration | unit + integration | ✅ |
| T6–T9 | Front (componentes) | unit (Vitest + MSW) | unit (MSW) | ✅ |
| T10 | Config de CI/deploy | none | none | ✅ |
