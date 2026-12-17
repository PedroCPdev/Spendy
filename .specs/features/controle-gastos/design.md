# Design de Controle de Gastos

**Especificação**: `.specs/features/controle-gastos/spec.md`
**Status**: Aprovado (decisões de stack confirmadas pelo usuário em 2026-12-17)

---

## Visão Geral da Arquitetura

```mermaid
graph LR
    U[Navegador] -->|HTTPS| V[Vercel: React SPA]
    V -->|fetch + Bearer JWT| R[Render: Spring Boot API]
    R -->|JDBC SSL| N[(Neon Postgres)]
    G[GitHub Actions cron 10 min] -->|GET /api/ping| R
    G -->|GET /| V
```

## Componentes da API (`backend/`, pacote `dev.pedro.gastos`)

| Pacote | Classes | Propósito |
| --- | --- | --- |
| `auth` | `AuthController`, `AuthService`, `TokenService`, `dto/*` | Cadastro, login, emissão de JWT HS256 |
| `users` | `User`, `UserRepository`, `MeController`, `UserService` | Perfil e salário (`GET /api/me`, `PUT /api/me/salary`) |
| `transactions` | `Transaction`, `TransactionType`, `Category`, `TransactionRepository`, `TransactionService`, `TransactionController` | CRUD dos lançamentos do usuário |
| `summary` | `SummaryService`, `SummaryController`, `MonthlySummary` | Totais do mês e por categoria |
| `shared` | `SecurityConfig`, `JwtConfig`, `AppProperties`, `ApiExceptionHandler`, `PingController`, `CurrentUser` | Segurança, CORS, erros `ProblemDetail`, ping |

### Endpoints

| Método | Rota | Auth | Corpo / query | Resposta |
| --- | --- | --- | --- | --- |
| POST | `/api/auth/register` | não | `{name,email,password}` | 201 `{token,user}` |
| POST | `/api/auth/login` | não | `{email,password}` | 200 `{token,user}` |
| GET | `/api/me` | sim | — | `{id,name,email,salary}` |
| PUT | `/api/me/salary` | sim | `{salary}` | `{...user}` |
| GET | `/api/transactions` | sim | `month=YYYY-MM` | `Transaction[]` |
| POST | `/api/transactions` | sim | `{type,category,description,amount,date}` | 201 `Transaction` |
| DELETE | `/api/transactions/{id}` | sim | — | 204 |
| GET | `/api/summary` | sim | `month=YYYY-MM` | `MonthlySummary` |
| GET | `/api/ping` | não | — | `{status:"ok"}` |

## Modelos de Dados (Flyway `V1__schema.sql`)

```sql
users(id uuid pk, name varchar(100), email varchar(255) unique, password_hash varchar(100),
      salary numeric(12,2) not null default 0, created_at timestamptz)
transactions(id uuid pk, user_id uuid fk → users on delete cascade, type varchar(10) check (INCOME|EXPENSE),
      category varchar(30), description varchar(120), amount numeric(12,2) check > 0,
      occurred_on date, created_at timestamptz)
index transactions(user_id, occurred_on)
```

```ts
type MonthlySummary = {
  month: string; salary: number; extraIncome: number; totalIncome: number;
  totalExpenses: number; balance: number;
  byCategory: { category: string; total: number; percent: number }[]
}
```

O `Category` é um enum Java com o tipo dono (`EXPENSE` ou `INCOME`) e o rótulo em português. O service rejeita categoria de tipo diferente.

## Componentes do Front (`frontend/src`)

| Caminho | Propósito |
| --- | --- |
| `lib/http.ts` | `fetch` com base `VITE_API_URL`, Bearer token, erro tipado `ApiError`, 401 limpa sessão |
| `lib/money.ts` | Formatação BRL e mês |
| `features/auth/*` | `AuthProvider` (token no `localStorage`), `LoginPage`, `RegisterPage` |
| `features/finance/api.ts` | Schemas Zod e hooks TanStack Query (`useSummary`, `useTransactions`, `useCreateTransaction`, `useDeleteTransaction`, `useMe`, `useUpdateSalary`) |
| `features/finance/categories.ts` | Categorias, rótulos e cores |
| `features/finance/Dashboard.tsx` | Layout: cabeçalho com seletor de mês e dropdown "Novo", menu lateral, cards, categorias, lista |
| `features/finance/SidePanel.tsx` | Abas Gasto / Entrada / Salário com os formulários |
| `features/finance/TransactionForm.tsx`, `SalaryForm.tsx` | Formulários RHF + Zod |
| `features/finance/NewMenu.tsx` | Botão dropdown "Novo" |
| `features/finance/SummaryCards.tsx`, `CategoryBreakdown.tsx`, `TransactionList.tsx` | Visualização |

## Estratégia de Tratamento de Erros

| Cenário | Tratamento | Usuário vê |
| --- | --- | --- |
| Validação | `MethodArgumentNotValidException` → 400 `ProblemDetail` com `errors` por campo | Mensagem no formulário |
| E-mail duplicado | `EmailInUseException` → 409 | "E-mail já cadastrado" |
| Credencial errada | `BadCredentialsException` → 401 | "E-mail ou senha inválidos" |
| Lançamento alheio ou inexistente | `NotFoundException` → 404 | Item some após recarregar |
| Token inválido ou expirado | 401 do resource server | Volta ao login |
| API dormindo (cold start Render ~50 s) | Query com retry 2 vezes | Indicador "Carregando..." |

## Decisões Técnicas

| Decisão | Escolha | Justificativa |
| --- | --- | --- |
| JWT | `NimbusJwtEncoder`/`Decoder` com segredo HS256 | Já vem no starter do resource server, sem lib extra |
| Dinheiro | `BigDecimal` na API, `numeric(12,2)` no banco, número no JSON | Sem erro de ponto flutuante na soma |
| Mês | `YearMonth` (`YYYY-MM`) | Filtro simples por intervalo de datas |
| Ping | Controller sem banco | Não acorda o Neon (AD-002) |
| Deploy da API | `Dockerfile` multi-stage + `render.yaml` | Render não tem runtime Java nativo |
| SPA na Vercel | `vercel.json` com rewrite para `index.html` | Rotas do React Router funcionam no refresh |
