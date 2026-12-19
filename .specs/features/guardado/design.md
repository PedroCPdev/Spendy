# Design: Dinheiro Guardado

## API (pacote `dev.pedro.gastos.savings`)

- Migração V5: tabela `savings` (uma linha por usuário). V6 tira `monthly_deposit` e cria `savings_movements` (`DEPOSIT`/`WITHDRAWAL`, valor, data).
- `SavingsOption` (enum) é a única fonte das taxas: nome, descrição e taxa anual bruta. `CUSTOM` usa `custom_rate`.
- `GET /api/savings/options` lista as opções. `GET /api/savings` devolve configuração e movimentos (GUA-03). `PUT /api/savings` grava a configuração; `start_month` só no primeiro salvamento. `POST /api/savings/movements` e `DELETE /api/savings/movements/{id}`.
- `SummaryService` soma aportes menos resgates do mês em `saved` e desconta do saldo.
- `option` chega como texto e o service valida: um enum no JSON viraria erro de leitura sem campo.

## Front (`features/savings/`)

- `api.ts`: `useSavings`, `useSavingsOptions`, `useUpdateSavings` com Zod.
- `projection.ts`: função pura `project(savings, fromMonth, months)` com valor inicial e movimentos por mês; o cartão e a seção usam a mesma função.
- `SavingsForm` na aba "Guardado" do `SidePanel` e no menu "Novo".
- `SavingsCard` no `SummaryCards` (prop opcional) e `SavingsSection` (lista + barras em SVG, sem biblioteca, igual à rosca).

## Taxas (dezembro de 2026, para 2027)

Focus de 14/12/2026: Selic 13,75% hoje e 13% no fim de 2027. Média usada: Selic 13,40%, CDI 13,30%.

| Opção | Regra | % a.a. |
| --- | --- | --- |
| Caixinha Nubank | 100% do CDI | 13,30 |
| Caixinha Turbo Nubank | 115% do CDI (até R$ 5 mil) | 15,30 |
| Tesouro Selic | Selic + 0,10% | 13,50 |
| CDB 110% do CDI | 110% do CDI | 14,63 |
| LCI/LCA 90% do CDI | 90% do CDI, isenta de IR | 11,97 |
| Poupança | 0,5% ao mês + TR | 8,20 |
| Outro | taxa digitada | — |

## Decisão

AD-011: taxas fixas no enum da API, projeção calculada no front. Trocar uma taxa é um commit; o cálculo não precisa de ida ao servidor ao trocar de mês.

## Várias caixinhas (GUA-14..24)

### API

- Migração V7: tabela `savings_boxes` (`id`, `user_id`, `name` até 60, `amount`, `investment`, `custom_rate`, `start_month`, `created_at`). `savings_movements` ganha `box_id` com `on delete cascade`. A V7 copia cada linha de `savings` para uma caixinha, cria uma Caixinha Nubank para quem tem movimento sem reserva, aponta os movimentos e apaga `savings`. V5 e V6 ficam intactas.
- `user_id` continua em `savings_movements`: o `saved` do resumo soma por usuário sem join.
- Endpoints:

| Método | Caminho | Faz |
| --- | --- | --- |
| GET | `/api/savings/boxes` | Caixinhas na ordem de criação, cada uma com movimentos |
| POST | `/api/savings/boxes` | Cria; `start_month` é o mês atual (201) |
| PUT | `/api/savings/boxes/{id}` | Edita; `start_month` não muda |
| DELETE | `/api/savings/boxes/{id}` | Exclui com os movimentos (204) |
| POST | `/api/savings/boxes/{id}/movements` | Aporte ou resgate na caixinha (201) |
| DELETE | `/api/savings/movements/{id}` | Exclui o movimento (204) |
| GET | `/api/savings/options` | Investimentos |

- `GET/PUT /api/savings` saem. Toda busca de caixinha filtra por `user_id`; a de outro usuário responde 404 (GUA-19).

### Front

- `api.ts`: `useBoxes`, `useCreateBox`, `useUpdateBox`, `useDeleteBox`, `useAddMovement` (com `boxId`), `useDeleteMovement`. Toda mutação invalida `['savings']` e `['summary']`.
- `projection.ts`: `project` continua por caixinha. `projectTotal(boxes, from, 12)` alinha as caixinhas no mesmo primeiro mês e devolve o total e o saldo de cada uma por mês. `totalAt` soma os `balanceAt`.
- `SavingsPanel`: `BoxList` (saldo no fim do mês atual, ✎ e ✕ com `Modal`), "Adicionar caixinha" abre `BoxForm` num `Modal`, `MovementForm` com o select "Caixinha".
- `SavingsSection`: barras empilhadas, uma cor por caixinha (paleta fixa de 6 cores, repete depois), e legenda com o saldo de cada caixinha no mês destacado. A tabela fica com 4 colunas do total.
- Barras empilhadas em vez de uma linha por caixinha na tabela: com 2 caixinhas a tabela teria 24 linhas e, em 375px, as 4 colunas já ocupam a largura. A legenda mostra o detalhe do mês tocado.

AD-012: caixinhas em tabela própria, projeção ainda no front (ver STATE).
