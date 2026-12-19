# Tarefas: Lançamentos Recorrentes

| # | Tarefa | Requisitos | Testes | Commit |
| --- | --- | --- | --- | --- |
| T1 | Spec, design e tarefas | todos | — | docs |
| T2 | API: migração V4, série, geração sob demanda, edição, exclusão com escopo, categoria, resumo | REC-01..11, 15..17 | `RecurrenceServiceTest`, `TransactionServiceTest`, `SummaryServiceTest`, `CategoryServiceTest`, `RecurrenceIT` | feat(api) |
| T4 | Front: caixa no formulário, selo na lista, exclusão com escopo; README | REC-12..14 | `recorrentes.test.tsx` | feat(front) |
| T5 | `verify full` com log em `evidencias/`, rastreabilidade e STATE | — | — | docs |

T3 (resumo) entrou no commit de T2: o `RecurrenceIT` cobre lista e resumo juntos e ficaria vermelho entre os dois commits.
