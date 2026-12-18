# 005 · Calendário de gastos do mês

Pedido do usuário em 18/12/2026. Só front: usa os lançamentos que a lista já carrega.

| ID | Requisito | Teste | Status |
| --- | --- | --- | --- |
| CAL-01 | Acima dos lançamentos, um calendário do mês no estilo do GitHub: os 7 dias da semana no topo (Dom a Sáb) e uma linha por semana completa; os dias do mês anterior e do seguinte aparecem apagados. Os quadrados ocupam a largura do cartão e mostram o número do dia. | `calendario.test.tsx › CAL-01` + navegador em 1600px e 320px | Verificado |
| CAL-02 | O quadrado fica mais azul conforme o gasto do dia: cinza sem gasto e 4 tons de azul relativos ao dia de maior gasto do mês. Entradas não pintam. Legenda "Menos … Mais". | `calendario.test.tsx › CAL-02` | Verificado |
| CAL-03 | Mouse ou toque num dia mostra uma dica com quantos lançamentos (gastos e entradas) houve, o gasto e a data. Com mouse, some ao sair; no toque, até tocar fora. | `calendario.test.tsx › CAL-03` (2) + navegador (mouse no dia 17) | Verificado |
