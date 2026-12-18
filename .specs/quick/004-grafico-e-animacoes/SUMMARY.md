# 004 · Resumo

- Rosca em `CategoryDonut.tsx`: SVG com um `circle` por categoria, fatia por `stroke-dasharray` calculada pelo total (não pela porcentagem arredondada). Fatias e barras animam 500ms quando o mês muda.
- Clique: regra em `@layer base` do `index.css`, vale para todos os 17 botões sem mexer em cada um. Keyframes `fade-in`, `pop-in` e `sheet-up` no `@theme`.
- Navegador local: 4 categorias, total R$ 210,00 no centro; em 375px `scrollWidth` 375.
- Celular (320px): rosca de 176px centralizada, toque em Educação mostra R$ 40,00 e 19%; menu, folha e caixa com animação; `scrollWidth` 320.
