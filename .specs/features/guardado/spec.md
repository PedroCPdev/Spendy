# Especificação de Dinheiro Guardado

## Declaração do Problema

O usuário guarda dinheiro em caixinhas e títulos de renda fixa. Hoje o Spendy só registra gasto, entrada e salário, então não mostra quanto tem guardado nem quanto vai render mês a mês.

## Objetivos

- [ ] Informar quanto já tinha guardado e onde rende.
- [ ] Registrar aportes e resgates do mês ("este mês coloquei R$ 500 na caixinha").
- [ ] Ver no resumo quanto há guardado no mês e a projeção de 12 meses em lista e barras.
- [ ] Guardar em mais de um lugar ao mesmo tempo (ex.: R$ 5 mil na Caixinha Turbo e R$ 10 mil na Caixinha Nubank), com saldo separado e total somado.

## Fora de Escopo

| Feature | Motivo |
| --- | --- |
| Transferir entre caixinhas | Um resgate numa e um aporte na outra fazem o mesmo |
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

### P1: Várias caixinhas ⭐ MVP

Substitui a reserva única. GUA-01, GUA-02 e GUA-04 passam a valer por caixinha. GUA-03 fica substituído por GUA-16.

1. GUA-14: QUANDO o usuário cria uma caixinha com nome opcional (até 60 caracteres), valor inicial e investimento ENTÃO o sistema DEVE responder 201 com id, nome, taxa anual e mês de início igual ao mês atual (Brasília).
2. GUA-15: QUANDO o usuário edita uma caixinha ENTÃO nome, valor inicial, investimento e taxa DEVEM mudar e o mês de início NÃO DEVE mudar. Nome com mais de 60 caracteres DEVE responder 400 no campo `name`; nome em branco vira nulo.
3. GUA-16: QUANDO o front lista o guardado ENTÃO o sistema DEVE devolver as caixinhas na ordem de criação, cada uma com seus movimentos do mais recente ao mais antigo. Sem caixinha, a lista é vazia.
4. GUA-17: QUANDO o usuário exclui uma caixinha ENTÃO ela e os movimentos dela DEVEM sumir da lista e do `saved` do resumo.
5. GUA-18: QUANDO o usuário registra aporte ou resgate ENTÃO DEVE escolher a caixinha; `saved` no resumo DEVE ser o líquido do mês somando todas as caixinhas.
6. GUA-19: QUANDO o usuário B lista, edita, exclui ou movimenta uma caixinha do usuário A ENTÃO o sistema NÃO DEVE devolver os dados de A e DEVE responder 404.
7. GUA-20: QUANDO a migração V7 roda ENTÃO a reserva de cada usuário DEVE virar a primeira caixinha (mesmo valor, investimento, taxa e mês de início) e os movimentos existentes DEVEM apontar para ela. Usuário com movimentos e sem reserva DEVE ganhar uma Caixinha Nubank com valor 0 e início no mês do primeiro movimento.
8. GUA-21: QUANDO o usuário abre a aba "Guardado" ENTÃO DEVE ver cada caixinha com nome (ou o investimento, se sem nome), taxa e saldo no fim do mês atual, com ✎ para editar e ✕ para excluir. "Adicionar caixinha" abre o formulário. Excluir pede confirmação avisando que os movimentos dela também são apagados.
9. GUA-22: QUANDO há caixinhas ENTÃO o formulário de aporte/resgate DEVE ter o campo "Caixinha" e a lista de movimentos DEVE mostrar o nome da caixinha de cada um. Sem caixinha, o formulário dá lugar a "Adicione uma caixinha para registrar aportes".
10. GUA-23: QUANDO o resumo carrega ENTÃO o cartão "Guardado" DEVE mostrar a soma dos saldos de todas as caixinhas no fim do mês escolhido.
11. GUA-24: QUANDO há saldo ENTÃO a seção "Guardado" DEVE mostrar 12 meses do total (a partir do mês escolhido, ou do primeiro mês de qualquer caixinha, se for depois) em lista e barras. Cada barra DEVE ser empilhada com uma cor por caixinha, e a legenda DEVE mostrar o saldo de cada caixinha no mês destacado.

---

## Matriz de Rastreabilidade

| ID | Teste | Status |
| --- | --- | --- |
| GUA-01 | `SavingsServiceTest`, `SavingsIT.gua01_*` | Passou (verify full, 19/12/2026) |
| GUA-02 | `SavingsServiceTest`, `SavingsIT.gua02_*` | Passou (verify full, 19/12/2026) |
| GUA-03 | Substituído por GUA-16 | — |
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
| GUA-14 | `SavingsServiceTest`, `SavingsIT.gua14_*` | Passou (verify full, 19/12/2026) |
| GUA-15 | `SavingsServiceTest`, `SavingsIT.gua15_*` | Passou (verify full, 19/12/2026) |
| GUA-16 | `SavingsIT.gua16_*` | Passou (verify full, 19/12/2026) |
| GUA-17 | `SavingsIT.gua17_*` | Passou (verify full, 19/12/2026) |
| GUA-18 | `SavingsServiceTest`, `SavingsIT.gua18_*` | Passou (verify full, 19/12/2026) |
| GUA-19 | `SavingsServiceTest`, `SavingsIT.gua19_*` | Passou (verify full, 19/12/2026) |
| GUA-20 | `MigrationIT.gua20_*` | Passou (verify full, 19/12/2026) |
| GUA-21 | `guardado.test.tsx` | Passou (verify full, 19/12/2026) |
| GUA-22 | `guardado.test.tsx` | Passou (verify full, 19/12/2026) |
| GUA-23 | `projection.test.ts`, `guardado.test.tsx` | Passou (verify full, 19/12/2026) |
| GUA-24 | `projection.test.ts`, `guardado.test.tsx` | Passou (verify full, 19/12/2026) |
