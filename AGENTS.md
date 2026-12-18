# Gastos

> Instruções para agentes de IA. Mantenha curto: tudo aqui é lido em todo turno.

**Cliente:** pessoal · **Visão:** controle de gastos por categoria, entradas e salário do mês (`.specs/project/PROJECT.md`).

## Stack

- `frontend/`: React 19 + Vite 8 + TypeScript 7 + TanStack Query + React Hook Form + Zod + Tailwind 4. Deploy na Vercel.
- `backend/`: Java 21 + Spring Boot 4.2 + Spring Security (JWT HS256) + JPA + Flyway + PostgreSQL (Neon). Deploy no Render via Docker.
- **Skills de stack:** `pedro-harness:stack-react-vite` e `pedro-harness:stack-java-spring`. Carregue antes de projetar ou implementar.

## Comandos

| Para | Comando |
| --- | --- |
| Instalar front | `cd frontend && npm install` |
| Rodar front | `cd frontend && npm run dev` (usa `VITE_API_URL`, padrão `http://localhost:8080`) |
| Rodar API com banco local persistente | `node scripts/dev-api.mjs` (Postgres do `backend/compose.yaml`, porta 5433, volume `spendy-pgdata`) |
| Abrir no celular (mesma rede) | `node scripts/dev-web-lan.mjs` (mostra o endereço; o Vite repassa `/api` para a API local) |
| **Verificar (gate)** | `node scripts/verify.mjs quick \| full \| build` |

O `verify` é a única definição de "passou". `full` e `build` precisam do Docker (Testcontainers).

## Convenções

- **Front:** uma pasta por feature em `frontend/src/features/`; componentes PascalCase; respostas da API validadas com Zod em `api.ts`.
- **API:** um pacote por feature em `dev.pedro.gastos`; DTOs como `record`; entidade JPA não sai pela API.
- **Erros:** API devolve `ProblemDetail` (`shared/ApiExceptionHandler.java`); front lança `ApiError` (`lib/http.ts`).
- **Commits:** Conventional Commits em português, um commit por tarefa.

## Testes

**Frameworks:** front: Vitest + Testing Library + MSW · API: JUnit 5 + Mockito (unit) e Testcontainers Postgres (`*IT.java`).
**Nome dos testes:** começam com o ID do requisito (`TRX-03: rejeita valor zero`). Em Java, o ID também no nome do método.

### Matriz de cobertura

| Camada | Tipo de teste exigido | Localização |
| --- | --- | --- |
| API service | unit | `backend/src/test/**/*Test.java` |
| API controller + banco | integration | `backend/src/test/**/*IT.java` |
| Front componentes e hooks | unit (MSW) | `frontend/src/**/*.test.tsx` |
| Workflow de keepalive | unit (node:test sobre o YAML) | `scripts/keepalive.test.mjs` |
| Cabeçalhos da Vercel | unit (node:test sobre o JSON) | `scripts/vercel-headers.test.mjs` |
| Demais configs de CI/deploy | none | — |

### Paralelismo

| Tipo | Seguro em paralelo? | Por quê |
| --- | --- | --- |
| Front unit | Sim | MSW por teste, sem estado global |
| API integration | Não | Container Postgres compartilhado |

## Regras do projeto

- Requisitos, design e tarefas vivem em `.specs/`; siga a skill `pedro-harness:spec-driven`.
- **README:** toda entrega que muda o que o usuário vê ou como roda o projeto atualiza o `README.md` no mesmo commit: tabela de Funcionalidades, comandos afetados e uma linha nova no topo do Histórico. O README não trata de publicação; isso fica em `docs/deploy.md`.
- Nunca leia nem escreva `.env`; os nomes das variáveis estão em `backend/.env.example` e `frontend/.env.example`.
- Só planos gratuitos: Vercel, Render, Neon, GitHub Actions.
