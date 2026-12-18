# 003 · Ajustes visuais

Pedido do usuário em 18/12/2026. Só front.

| ID | Requisito | Teste | Status |
| --- | --- | --- | --- |
| AJU-01 | O nome do app é "Spendy" no título da aba, no topo do menu lateral e na tela de login. | `ajustes.test.tsx › AJU-01` (2) + aba do navegador "Spendy · controle do mês" | Verificado |
| AJU-02 | O botão do menu se chama "Novo ▾", sem o "+". | `ajustes.test.tsx › AJU-02` | Verificado |
| AJU-03 | Categorias aparecem em ordem alfabética (pt-BR, sem diferenciar maiúsculas e acentos) no campo Categoria e em "Minhas categorias". A ordem do gráfico por categoria segue pelo valor. | `ajustes.test.tsx › AJU-03` | Verificado |
| AJU-04 | Os lançamentos ficam agrupados por dia, com o dia por extenso como subtítulo ("Quinta-feira, 17 de dezembro"). A data sai de cada linha. | `ajustes.test.tsx › AJU-04` + navegador com 4 lançamentos em 3 dias | Verificado |
