# Especificação de Dinheiro Guardado

## Declaração do Problema

O usuário guarda dinheiro em caixinhas e títulos de renda fixa. Hoje o Spendy só registra gasto, entrada e salário, então não mostra quanto tem guardado nem quanto vai render mês a mês.

## Objetivos

- [ ] Informar quanto já tinha guardado e onde rende.
- [ ] Registrar aportes e resgates do mês ("este mês coloquei R$ 500 na caixinha").
- [ ] Ver no resumo quanto há guardado no mês e a projeção de 12 meses em lista e barras.

## Fora de Escopo

| Feature | Motivo |
| --- | --- |
| Várias caixinhas ao mesmo tempo | O pedido fala de "a caixinha"; uma reserva cobre |
| Imposto de renda e IOF | Projeção bruta; o aviso na tela diz isso |
| Aporte planejado nos meses futuros | O usuário escolheu só rendimento no futuro |
| Bloquear resgate maior que o saldo | O saldo depende da projeção, calculada no front |
| Taxas atualizadas automaticamente | Sem API gratuita estável; tabela fixa no código |

---

## Histórias de Usuário

### P1: Configurar o guardado ⭐ MVP

1. GUA-01: QUANDO o usuário salva "já tinha guardado" e o investimento ENTÃO o sistema DEVE guardar os dados e responder com a taxa anual e o mês de início. O mês de início é o mês atual (Brasília) no primeiro salvamento e NÃO DEVE mudar nos seguintes.
2. GUA-02: QUANDO o valor é negativo ou tem mais de 2 casas, o investimento não existe, ou o investimento é "Outro" sem taxa entre 0,01 e 100 ENTÃO o sistema DEVE responder 400 com o erro no campo.
3. GUA-03: QUANDO o usuário nunca salvou ENTÃO o sistema DEVE responder valor 0, investimento "Caixinha Nubank", mês de início igual ao mês atual e nenhum movimento.
4. GUA-04: QUANDO o usuário B consulta o guardado ou exclui um movimento do usuário A ENTÃO o sistema NÃO DEVE devolver os dados de A e DEVE responder 404 na exclusão.
5. GUA-05: QUANDO o front pede os investimentos ENTÃO o sistema DEVE listar as opções fixas com nome, descrição e taxa anual projetada para 2027.

### P1: Aportes e resgates ⭐ MVP

1. GUA-11: QUANDO o usuário registra um aporte ou resgate com valor maior que zero e data ENTÃO o sistema DEVE salvar e devolvê-lo na lista de movimentos do guardado, do mais recente ao mais antigo.
2. GUA-12: QUANDO o usuário exclui um movimento ENTÃO ele DEVE sumir da lista e dos cálculos.
3. GUA-13: QUANDO o mês tem movimentos ENTÃO o resumo DEVE trazer `saved` (aportes menos resgates do mês) e o saldo DEVE ser entradas − gastos − `saved`.

### P1: Ver quanto vai render ⭐ MVP

1. GUA-06: QUANDO o usuário abre "Novo › Guardado" ou a aba "Guardado" ENTÃO DEVE ver o formulário de aporte/resgate (tipo, valor, data), a lista de movimentos com excluir e a configuração (já tinha guardado, investimento com a taxa ao ano; "Outro" mostra o campo de taxa).
2. GUA-07: QUANDO o resumo do mês carrega ENTÃO DEVE existir o cartão "Guardado" com o saldo no fim do mês escolhido e, se houve movimento, o líquido do mês ("+R$ 500,00 neste mês").
3. GUA-08: Saldo no fim de cada mês, a partir do primeiro mês com valor (início ou movimento): saldo anterior × (1 + taxa mensal) + valor inicial (só no mês de início) + aportes − resgates do mês. Taxa mensal = (1 + taxa anual)^(1/12) − 1. Antes do primeiro mês o saldo é 0.
4. GUA-09: QUANDO há saldo ENTÃO abaixo dos cartões DEVE aparecer a seção "Guardado" com 12 meses a partir do mês escolhido (ou do primeiro mês, se for depois): mês, movimentado, rendimento e saldo, e um gráfico com uma barra por mês proporcional ao saldo.
5. GUA-10: QUANDO não há valor nem movimento ENTÃO a seção DEVE mostrar "Informe quanto você tem guardado" e NÃO DEVE desenhar o gráfico.

---

## Matriz de Rastreabilidade

| ID | Teste | Status |
| --- | --- | --- |
| GUA-01 | `SavingsServiceTest`, `SavingsIT.gua01_*` | Passou (verify full, 19/12/2026) |
| GUA-02 | `SavingsServiceTest`, `SavingsIT.gua02_*` | Passou (verify full, 19/12/2026) |
| GUA-03 | `SavingsServiceTest`, `SavingsIT.gua03_*` | Passou (verify full, 19/12/2026) |
| GUA-04 | `SavingsIT.gua04_*` | Passou (verify full, 19/12/2026) |
| GUA-05 | `SavingsIT.gua05_*` | Passou (verify full, 19/12/2026) |
| GUA-06 | `guardado.test.tsx` | Passou (verify full, 19/12/2026) |
| GUA-07 | `guardado.test.tsx` | Passou (verify full, 19/12/2026) |
| GUA-08 | `projection.test.ts` | Passou (verify full, 19/12/2026) |
| GUA-09 | `guardado.test.tsx` | Passou (verify full, 19/12/2026) |
| GUA-10 | `guardado.test.tsx` | Passou (verify full, 19/12/2026) |
| GUA-11 | `SavingsServiceTest`, `SavingsIT.gua11_*` | Passou (verify full, 19/12/2026) |
| GUA-12 | `SavingsIT.gua12_*` | Passou (verify full, 19/12/2026) |
| GUA-13 | `SummaryServiceTest`, `SavingsIT.gua13_*`, `guardado.test.tsx` | Passou (verify full, 19/12/2026) |
