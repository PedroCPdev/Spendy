# Release Notes · Várias caixinhas (v0.6.0, 2026-12-19)

## O que foi entregue

- Guardar em mais de um lugar ao mesmo tempo: cada caixinha tem nome opcional, quanto já tinha guardado, investimento (ou taxa digitada) e mês de início.
- Aba "Guardado" lista as caixinhas com taxa e saldo no fim do mês atual. "+ Adicionar caixinha" abre o formulário; ✎ edita e ✕ exclui depois de confirmar que os movimentos dela também somem.
- Aporte e resgate têm o campo "Caixinha". A lista de movimentos mostra a caixinha de cada um.
- Cartão "Guardado" soma todas as caixinhas. A seção abaixo dos cartões mostra 12 meses do total em lista e em barras empilhadas, uma cor por caixinha, com legenda do saldo de cada uma no mês tocado.
- API: `GET/POST /api/savings/boxes`, `PUT/DELETE /api/savings/boxes/{id}`, `POST /api/savings/boxes/{id}/movements`. `GET/PUT /api/savings` saíram. `saved` no resumo soma todas as caixinhas.
- Migração V7: a reserva de cada usuário vira a primeira caixinha, os movimentos passam a apontar para ela e a tabela `savings` sai.

## Decisões no caminho

- AD-012: caixinhas em tabela própria e movimentos ligados à caixinha; projeção ainda no front.
- Barras empilhadas em vez de uma linha por caixinha na tabela: com 2 caixinhas a tabela teria 24 linhas, e em 375px as 4 colunas já ocupam a largura.
- Mês de início fixo na criação da caixinha; editar não muda.

## Estado da entrega

- `node scripts/verify.mjs full`: OK. 95 testes do front, 61 unitários e 57 de integração da API (10 em `SavingsIT`, 2 em `MigrationIT`). Log em `evidencias/verify-full-caixinhas.log`.
- A primeira rodada falhou em 4 testes do front fora do guardado: o primeiro `findByText` de cada arquivo passou de 1 s com a máquina carregada. Sozinho, o front passou 95 de 95, e as duas rodadas seguintes do `verify full` passaram.
- Conferido no navegador com `node scripts/dev-api.mjs` e o Vite, no desktop e em 375px. A V7 converteu a reserva local (R$ 2.000 na Turbo mais aporte de R$ 500) na caixinha Turbo. Com Turbo R$ 5.000 e Caixinha Nubank R$ 10.000, o cartão mostrou R$ 15.000,00. O aporte de R$ 300 na Nubank baixou o saldo do mês de R$ 3.053,05 para R$ 2.753,05.

---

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
