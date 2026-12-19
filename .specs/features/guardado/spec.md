# Especificação de Dinheiro Guardado

## Declaração do Problema

O usuário guarda dinheiro em caixinhas e títulos de renda fixa. Hoje o Spendy só registra gasto, entrada e salário, então não mostra quanto o dinheiro guardado vai render mês a mês.

## Objetivos

- [ ] Informar o valor guardado, um aporte mensal opcional e o investimento em uma aba "Guardado".
- [ ] Ver no resumo quanto haverá guardado no mês escolhido.
- [ ] Ver a projeção de 12 meses em lista e em gráfico de barras.

## Fora de Escopo

| Feature | Motivo |
| --- | --- |
| Várias caixinhas ao mesmo tempo | O pedido fala de "a caixinha"; uma reserva cobre |
| Imposto de renda e IOF | Projeção bruta; o aviso na tela diz isso |
| Guardado entrar no saldo do mês | O usuário pediu um campo separado da entrada |
| Taxas atualizadas automaticamente | Sem API gratuita estável; tabela fixa no código, revisada à mão |

---

## Histórias de Usuário

### P1: Registrar o dinheiro guardado ⭐ MVP

**Critérios de Aceitação**:

1. GUA-01: QUANDO o usuário salva valor, aporte mensal e investimento ENTÃO o sistema DEVE guardar os dados e responder com a taxa anual do investimento e o mês de início (mês atual, fuso de Brasília).
2. GUA-02: QUANDO o valor ou o aporte é negativo ou tem mais de 2 casas, o investimento não existe, ou o investimento é "Outro" sem taxa entre 0,01 e 100 ENTÃO o sistema DEVE responder 400 com o erro no campo.
3. GUA-03: QUANDO o usuário nunca salvou ENTÃO o sistema DEVE responder valor 0, aporte 0, investimento "Caixinha Nubank" e mês de início igual ao mês atual.
4. GUA-04: QUANDO o usuário B consulta o guardado ENTÃO o sistema NÃO DEVE devolver os dados do usuário A.
5. GUA-05: QUANDO o front pede os investimentos ENTÃO o sistema DEVE listar as opções fixas com nome, descrição e taxa anual projetada para 2027.

### P1: Ver quanto vai render ⭐ MVP

1. GUA-06: QUANDO o usuário abre "Novo" ou o menu lateral ENTÃO DEVE existir a opção "Guardado", com os campos valor guardado, aporte mensal e investimento (cada opção mostra a taxa ao ano); "Outro" mostra o campo de taxa.
2. GUA-07: QUANDO o resumo do mês carrega ENTÃO DEVE existir o cartão "Guardado" com o saldo projetado para o mês escolhido; meses antes do início mostram o valor guardado.
3. GUA-08: O saldo projetado DEVE seguir: taxa mensal = (1 + taxa anual)^(1/12) − 1; no mês de início o saldo é o valor guardado; em cada mês seguinte, saldo = saldo anterior × (1 + taxa mensal) + aporte.
4. GUA-09: QUANDO há valor ou aporte ENTÃO abaixo dos cartões DEVE aparecer a seção "Guardado" com 12 meses a partir do mês escolhido (ou do início, se for depois): mês, rendimento do mês e saldo, e um gráfico de barras com uma barra por mês, altura proporcional ao saldo.
5. GUA-10: QUANDO valor e aporte são zero ENTÃO a seção DEVE mostrar "Informe quanto você tem guardado" e NÃO DEVE desenhar o gráfico.

---

## Matriz de Rastreabilidade

| ID | Teste | Status |
| --- | --- | --- |
| GUA-01 | `SavingsServiceTest`, `SavingsIT.gua01_*` | Passou (verify full, 19/12/2026) |
| GUA-02 | `SavingsServiceTest`, `SavingsIT.gua02_*` | Passou (verify full, 19/12/2026) |
| GUA-03 | `SavingsIT.gua03_*` | Passou (verify full, 19/12/2026) |
| GUA-04 | `SavingsIT.gua04_*` | Passou (verify full, 19/12/2026) |
| GUA-05 | `SavingsIT.gua05_*` | Passou (verify full, 19/12/2026) |
| GUA-06 | `guardado.test.tsx` | Passou (verify full, 19/12/2026) |
| GUA-07 | `guardado.test.tsx` | Passou (verify full, 19/12/2026) |
| GUA-08 | `projection.test.ts` | Passou (verify full, 19/12/2026) |
| GUA-09 | `guardado.test.tsx` | Passou (verify full, 19/12/2026) |
| GUA-10 | `guardado.test.tsx` | Passou (verify full, 19/12/2026) |
