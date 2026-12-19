# Design: Lançamentos Recorrentes

## Decisões

| Pergunta | Decisão | Por quê |
| --- | --- | --- |
| Cópias reais ou ocorrências virtuais? | Cópias reais, geradas sob demanda quando um mês é consultado (lista ou resumo). | O resumo, o gráfico e o calendário já somam linhas de `transactions`; com cópias reais nada disso muda. Editar ou excluir um mês só é uma linha comum. Job agendado foi descartado: o Render free dorme e não tem cron confiável. |
| Como não regenerar um mês excluído? | A série guarda `generated_through` (último mês gerado). A geração só cria meses depois dele. | Excluir uma ocorrência não precisa de lápide: o mês já ficou para trás do ponteiro. |
| Lista e resumo chegam juntos? | `SELECT ... FOR UPDATE` nas séries pendentes do usuário; a segunda transação espera e o Postgres reavalia o filtro `generated_through < alvo`, devolvendo nada. Índice único `(recurrence_id, recurrence_month)` como rede de segurança. | O painel dispara as duas consultas em paralelo. |
| Editar uma ocorrência | Com a caixa marcada: vale para ela e para as seguintes (geradas ou futuras). Anteriores ficam. | Conta fixa muda de valor "a partir de agora"; o passado já aconteceu. |
| Excluir uma ocorrência | Escolha na caixa: "Só este mês" (padrão da API) ou "Este e os próximos". | Pular um mês e parar a conta são os dois casos comuns. |
| Dia 31 em mês curto | Série guarda `day_of_month`; a ocorrência usa `min(dia, último dia do mês)`. | Fevereiro cai no dia 28/29 e março volta ao 31. |
| Encerrar | Desmarcar ao editar, ou excluir "Este e os próximos". A série é apagada; as ocorrências que ficam perdem o vínculo e viram lançamentos comuns; as seguintes já geradas são apagadas. | Sem estado "encerrada" na tabela. Trade-off: o selo some também das ocorrências passadas. |
| Mudar o mês de uma ocorrência | 400 no campo `date`. | O mês da ocorrência é a chave da série; mover criaria dois lançamentos num mês. |
| Limite | Gera até 24 meses depois do mês atual (fuso `America/Sao_Paulo`). | `?month=9999-12` criaria milhares de linhas por série. |

## Modelo (V4)

```
recurrences (id, user_id → users cascade, type, category_id → categories,
             description, amount, day_of_month 1..31, generated_through date, created_at)
transactions + recurrence_id → recurrences (on delete set null)
             + recurrence_month date
             unique (recurrence_id, recurrence_month)
```

## Componentes

- `transactions/Recurrence` (entidade) e `RecurrenceRepository` com `lockPending(userId, alvo)` (`PESSIMISTIC_WRITE`).
- `transactions/RecurrenceService`: `materialize(userId, mês)`, `start(tx)`, `applyFrom(tx)`, `end(tx)`, `endFrom(tx)`.
- `TransactionService.list` chama `materialize` antes da consulta; `SummaryService.monthly` também. As duas deixam de ser `readOnly`.
- `TransactionService.update` decide: comum → recorrente (`start`), recorrente → recorrente (`applyFrom`), recorrente → comum (`end`).
- `DELETE /api/transactions/{id}?scope=ONE|FOLLOWING`.
- `CategoryService.delete` move também as séries (`RecurrenceRepository.moveCategory`).
- `TransactionRequest.recurring` (`Boolean`, nulo = falso) e `TransactionResponse.recurring`.
- `shared/ClockConfig`: bean `Clock` no fuso de São Paulo.
- Front: `recurring` no schema Zod (padrão `false`), caixa "Repetir todo mês" no `TransactionForm`, selo "Recorrente" e caixa de exclusão com escopo no `TransactionList`.

Isolamento: a série nunca é acessada por id vindo do cliente. Toda operação parte de `findByIdAndUserId` do lançamento, e `lockPending` filtra por `user_id`.
