# 003 · Resumo

- Ordem alfabética feita no `select` do `useCategories`, com `Intl.Collator('pt-BR')`. Vale para o cache também depois de criar uma categoria.
- Agrupamento em `TransactionList`: junta lançamentos seguidos da mesma data, mantendo a ordem da API (mais recente primeiro). Cada grupo tem `role="group"` com o dia como nome.
- `shortDate` saiu de `lib/money.ts`; entrou `dayLabel`.
- Navegador local: aba "Spendy · controle do mês", botão "Novo ▾", 9 categorias de gasto de Comida a Transporte, grupos de 18, 17 (2 lançamentos) e 15 de dezembro.
