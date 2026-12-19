# Release Notes · Dinheiro guardado (v0.5.0, 2026-12-19)

## O que foi entregue

- Aba "Guardado" no menu lateral e opção "Guardado" no botão "Novo": valor guardado, aporte mensal opcional e investimento.
- Investimentos com taxa bruta estimada para 2027: Caixinha Nubank 13,30%, Caixinha Turbo Nubank 15,30%, Tesouro Selic 13,50%, CDB 110% do CDI 14,63%, LCI/LCA 90% do CDI 11,97%, Poupança 8,20% e "Outro" com taxa digitada.
- Cartão "Guardado" no painel com o saldo projetado do mês exibido.
- Seção "Guardado" abaixo dos cartões: 12 meses com rendimento e saldo, e gráfico de barras com um mês por barra.
- API: `GET/PUT /api/savings` e `GET /api/savings/options`. Migração V5.

## Decisões no caminho

- AD-011: taxas fixas no enum da API, projeção calculada no front.
- O guardado não entra no saldo do mês nem no total de entradas.
- Uma reserva por usuário. Salvar reinicia a projeção no mês atual.

## Estado da entrega

- `node scripts/verify.mjs full`: OK. 83 testes do front, 57 unitários e 51 de integração da API (5 em `SavingsIT`). Log em `evidencias/verify-full.log`.
- Conferido no navegador com API local, no desktop e em 375px.
