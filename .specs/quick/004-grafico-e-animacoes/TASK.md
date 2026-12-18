# 004 · Gráfico por categoria e animações

Pedido do usuário em 18/12/2026. Só front.

| ID | Requisito | Teste | Status |
| --- | --- | --- | --- |
| GRA-01 | "Gastos por categoria" mostra uma rosca com uma fatia por categoria, na cor dela, do tamanho do valor, com o total do mês no centro. A rosca fica ao lado das barras a partir de `sm` e acima delas no celular. Sem gastos, não aparece. | `graficos.test.tsx › GRA-01` (2) + navegador em 1280px e 375px | Verificado |
| GRA-02 | Todo botão habilitado afunda para 96% ao ser pressionado (70ms) e volta em 180ms. Com "reduzir movimento" do sistema, nada anima. | `graficos.test.tsx › GRA-02` + regra lida no navegador | Verificado |
| GRA-03 | Botões principais (índigo) têm sombra que cresce no hover e some no clique. Menu "Novo", caixas e folha do celular entram com animação curta. | `graficos.test.tsx › GRA-03` + navegador | Verificado |
| GRA-04 | Mouse ou toque numa fatia da rosca: a fatia engrossa, as outras ficam apagadas e o centro mostra a categoria (com a cor), o valor e a porcentagem. Com mouse, ao sair volta o total; no toque, a fatia fica marcada até tocar fora da rosca. | `graficos.test.tsx › GRA-04` (2) + navegador em 1024px (mouse) e 320px (toque) | Verificado |
| GRA-05 | O cursor vira mãozinha sobre tudo que responde a clique: botões, abas, itens do menu, campo Categoria, cores e opções de tipo. Botão desabilitado mostra o cursor de bloqueio. | `graficos.test.tsx › GRA-05` + navegador (Novo, aba e select com `pointer`, campo de texto com `text`) | Verificado |
