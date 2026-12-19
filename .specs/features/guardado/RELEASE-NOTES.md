# Release Notes · Dinheiro guardado (v0.5.0, 2026-12-19)

## O que foi entregue

- Aba "Guardado" no menu lateral e opção "Guardado" no botão "Novo": aporte ou resgate com valor e data, lista de movimentos com excluir, e configuração com "já tinha guardado" e investimento.
- O aporte sai do saldo do mês ("Sobra depois de guardar R$ 500,00"); o resgate volta para ele.
- Investimentos com taxa bruta estimada para 2027: Caixinha Nubank 13,30%, Caixinha Turbo Nubank 15,30%, Tesouro Selic 13,50%, CDB 110% do CDI 14,63%, LCI/LCA 90% do CDI 11,97%, Poupança 8,20% e "Outro" com taxa digitada.
- Cartão "Guardado" com o saldo no fim do mês exibido e o líquido do mês ("+R$ 500,00 neste mês").
- Seção "Guardado" abaixo dos cartões: 12 meses com movimentado, rendimento e saldo, e gráfico de barras com um mês por barra.
- API: `GET/PUT /api/savings`, `POST/DELETE /api/savings/movements`, `GET /api/savings/options` e `saved` no resumo. Migrações V5 e V6.

## Decisões no caminho

- AD-011: taxas fixas no enum da API, projeção calculada no front.
- O guardado não entra no saldo do mês nem no total de entradas.
- Uma reserva por usuário. O mês de início é o do primeiro salvamento.
- Primeira versão tinha aporte mensal planejado; o usuário trocou por aportes e resgates registrados, com o futuro só rendendo.

## Estado da entrega

- `node scripts/verify.mjs full`: OK. 88 testes do front, 61 unitários e 54 de integração da API (8 em `SavingsIT`). Log em `evidencias/verify-full.log`.
- Conferido no navegador com API local, no desktop e em 375px.
