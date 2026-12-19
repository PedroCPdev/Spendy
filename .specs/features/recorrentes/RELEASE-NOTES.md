# Release Notes · Lançamentos recorrentes (v0.4.0, 2026-12-19)

## O que foi entregue

- Caixa "Repetir todo mês" nos formulários de gasto e de entrada. O lançamento aparece de novo nos meses seguintes, no mesmo dia; dia 31 cai no último dia dos meses curtos.
- Selo "Recorrente" ao lado da categoria na lista "Lançamentos".
- Editar com a caixa marcada muda este mês e os próximos. Desmarcar para a repetição e tira os meses seguintes já gerados.
- Excluir um recorrente abre uma caixa: "Só este mês" ou "Este e os próximos".
- Resumo, gráfico e calendário do mês somam as ocorrências.
- API: `recurring` no corpo e na resposta de `/api/transactions`; `DELETE /api/transactions/{id}?scope=ONE|FOLLOWING`. Migração V4 com a tabela `recurrences`.

## Decisões no caminho

- AD-010: ocorrências são linhas reais geradas quando o mês é consultado, até 24 meses à frente.
- Encerrar apaga a série. As ocorrências que ficam viram lançamentos comuns e perdem o selo, inclusive as dos meses passados.
- Ocorrência recorrente não muda de mês na edição (400 no campo data).

## Estado da entrega

- `node scripts/verify.mjs full`: OK. Testes de config, 72 do front, 53 unitários e 46 de integração da API (14 em `RecurrenceIT`). Log em `evidencias/verify-full.txt`.
- Conferido no navegador contra a API local: selo no escuro, janeiro gerado e somado, 31 → 28 de fevereiro, caixa de exclusão.
- Matriz: 17 de 17 requisitos Verificados.
- `verify build` (build de produção do Vite) não rodou.
