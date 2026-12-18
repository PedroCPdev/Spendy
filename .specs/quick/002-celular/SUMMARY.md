# 002 · Resumo

- Causa do estouro lateral: a grade de "Gastos por categoria" e "Lançamentos" tinha coluna `auto`, que cresce até a descrição mais longa (`truncate` não encolhe sem `min-w-0`). Em 375px a página ficava com 690px. Agora `grid-cols-1` e `main` com `min-w-0`.
- Painel "+ Novo" abaixo de `lg`: antes aparecia no topo da página, empurrando o painel; agora é folha no rodapé.
- Desktop: em 1280px os 103 blocos do painel (sem contar `span`) têm a mesma posição e tamanho antes e depois. Em 1024px o `main` deixou de passar da tela (738px numa área de 704px) por causa do `min-w-0`.
- Teste feito no Chromium do app com emulação de celular. O usuário confirmou no próprio celular depois da correção do campo de data (05c231a).
