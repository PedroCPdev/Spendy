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
