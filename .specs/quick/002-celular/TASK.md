# 002 · Uso no celular

Telas abaixo de 640px (`sm`) e abaixo de 1024px (`lg`) para o painel lateral. Nenhuma classe sem prefixo muda o que aparece a partir de `lg`.

| ID | Requisito | Teste | Status |
| --- | --- | --- | --- |
| MOB-01 | Abaixo de `lg`, "+ Novo" abre o painel como folha presa ao rodapé, com no máximo 90% da altura e fundo escuro. Tocar no fundo, "Fechar" ou Esc fecha. A partir de `lg`, o painel segue como coluna lateral de 320px. | `mobile.test.tsx › MOB-01` (3) | Verificado |
| MOB-02 | Campos de formulário usam 16px abaixo de `sm`, para o iOS não ampliar a página ao focar, e 14px a partir de `sm`. | `mobile.test.tsx › MOB-02` | Verificado |
| MOB-03 | Em 320px e 375px nada passa da largura da tela: cartões, barras por categoria, lista de lançamentos, menu "+ Novo" e caixas. Abaixo de `sm`, a data do lançamento vai para a linha da categoria e os botões ✎ e ✕ têm 36px de toque. | `mobile.test.tsx › MOB-03` + navegador em 320 e 375px (`scrollWidth` igual à largura) | Verificado |
| MOB-04 | Caixas usam `90dvh` e respeitam a área segura do rodapé do iPhone. | navegador em 320px: caixa de edição com 412px de altura em tela de 640px | Verificado |
| MOB-05 | Abaixo de `sm`, o campo de data tem a mesma altura (42px) dos outros campos e texto à esquerda, também no Safari do iPhone. | navegador em 375px: data 162x42, igual ao campo Valor; em 1280px o campo segue nativo com 38px. Safari real não testado. | Verificado no Chromium |
