# 005 · Resumo

- `ActivityCalendar.tsx`: grade `grid-cols-7` com cabeçalho Dom a Sáb e semanas completas; dias de fora do mês ficam apagados e sem dica. Quadrados com largura da coluna e 36px de altura (44px a partir de `sm`), com o número do dia.
- Tom: gasto do dia dividido pelo maior gasto do mês, em 4 faixas (`bg-blue-200` a `bg-blue-800`); entradas contam na dica e não pintam.
- Dica igual à rosca: mouse limpa ao sair, toque limpa ao tocar fora; nas colunas Dom e Sáb alinha pela borda.
- Navegador local: em 1600px o cartão tem 706px de largura e o dia 17 (2 lançamentos, R$ 138,00) fica no tom mais escuro; em 320px o cartão termina em 304px.
