# Especificação de Lançamentos Recorrentes

## Declaração do Problema

Contas fixas (aluguel, internet, assinaturas) e entradas fixas (mesada, aluguel recebido) se repetem todo mês. Hoje o usuário precisa lançar cada uma de novo, mês a mês.

## Objetivos

- [ ] Marcar um gasto ou uma entrada como recorrente em 1 clique no formulário.
- [ ] Ver a ocorrência no mês seguinte sem lançar nada, somada no resumo.
- [ ] Parar a repetição desmarcando a caixa.

## Fora de Escopo

| Feature | Motivo |
| --- | --- |
| Frequências além de mensal (semanal, anual) | O usuário pediu "mês seguinte" |
| Data de término marcada com antecedência | Encerrar é desmarcar; cobre o pedido |
| Tela de séries separada da lista | A série é editada pelas próprias ocorrências |

---

## Histórias de Usuário

### P1: Lançamento que se repete todo mês ⭐ MVP

**História de Usuário**: Como usuário, quero marcar um gasto ou uma entrada como recorrente para que ele apareça sozinho nos próximos meses.

**Critérios de Aceitação**:

1. REC-01: QUANDO o usuário cria um lançamento (gasto ou entrada) com `recurring: true` ENTÃO o sistema DEVE salvar o lançamento e responder `recurring: true`.
2. REC-02: QUANDO o usuário consulta um mês posterior ao do lançamento recorrente (lista ou resumo) ENTÃO o sistema DEVE mostrar uma ocorrência por mês com o mesmo tipo, categoria, descrição e valor, marcada `recurring: true`.
3. REC-03: QUANDO o dia do lançamento não existe no mês (ex.: 31 em fevereiro) ENTÃO a ocorrência DEVE cair no último dia do mês, e nos meses longos DEVE voltar ao dia original.
4. REC-04: QUANDO o usuário consulta o resumo de um mês com ocorrências ENTÃO total de entradas, total gasto, saldo e gastos por categoria DEVEM incluir as ocorrências.
5. REC-05: QUANDO lista e resumo do mesmo mês chegam ao mesmo tempo ENTÃO o sistema NÃO DEVE criar ocorrência duplicada.
6. REC-16: QUANDO o mês consultado passa de 24 meses após o mês atual ENTÃO o sistema NÃO DEVE gerar ocorrências para ele.

**Teste Independente**: lançar "Aluguel" recorrente em dezembro, avançar para janeiro e ver "Aluguel" na lista e no total gasto.

---

### P1: Editar, encerrar e excluir ⭐ MVP

**História de Usuário**: Como usuário, quero mudar o valor de uma conta fixa a partir de um mês, parar a repetição ou pular um mês.

**Critérios de Aceitação**:

1. REC-06: QUANDO o usuário edita uma ocorrência mantendo `recurring: true` ENTÃO a mudança DEVE valer para ela e para as ocorrências dos meses seguintes (já geradas ou futuras); as anteriores NÃO DEVEM mudar.
2. REC-07: QUANDO o usuário edita uma ocorrência com `recurring: false` ENTÃO a série DEVE ser encerrada: as ocorrências dos meses seguintes DEVEM sumir, nenhum mês novo DEVE ganhar ocorrência e as que ficaram DEVEM virar lançamentos comuns (`recurring: false`).
3. REC-08: QUANDO o usuário edita um lançamento comum com `recurring: true` ENTÃO uma série DEVE começar no mês dele.
4. REC-09: QUANDO o usuário exclui uma ocorrência sem escopo (ou `scope=ONE`) ENTÃO só ela DEVE sumir, aquele mês NÃO DEVE ganhar outra e a série DEVE continuar nos meses seguintes.
5. REC-10: QUANDO o usuário exclui com `scope=FOLLOWING` ENTÃO ela e as ocorrências seguintes DEVEM sumir e a série DEVE ser encerrada como em REC-07.
6. REC-11: QUANDO o usuário B edita ou exclui (qualquer escopo) uma ocorrência do usuário A ENTÃO o sistema DEVE responder 404, e consultar meses NÃO DEVE gerar ocorrências de séries de outro usuário.
7. REC-15: QUANDO o usuário muda a data de uma ocorrência recorrente para outro mês ENTÃO o sistema DEVE responder 400 no campo `date` ("Para mudar o mês, desmarque Repetir todo mês").
8. REC-17: QUANDO o usuário exclui uma categoria usada por uma série ENTÃO a série DEVE passar para "Outros" do mesmo tipo, igual aos lançamentos (AD-007).

**Teste Independente**: editar o aluguel de fevereiro para R$ 1.500 e ver janeiro com o valor antigo e março com o novo.

---

### P1: Ver e controlar no painel ⭐ MVP

**Critérios de Aceitação**:

1. REC-12: QUANDO a lista "Lançamentos" mostra um lançamento recorrente ENTÃO DEVE aparecer o selo "Recorrente" ao lado da categoria.
2. REC-13: QUANDO o usuário abre o formulário de gasto ou entrada ENTÃO DEVE existir a caixa "Repetir todo mês", enviada como `recurring`, e na edição ela DEVE vir marcada se o lançamento é recorrente.
3. REC-14: QUANDO o usuário clica em excluir num lançamento recorrente ENTÃO uma caixa DEVE oferecer "Só este mês" (`scope=ONE`) e "Este e os próximos" (`scope=FOLLOWING`); lançamento comum continua excluindo direto.

---

## Rastreabilidade de Requisitos

| ID | História | Tarefa | Implementação | Teste | Evidência | Status |
| --- | --- | --- | --- | --- | --- | --- |
| REC-01 | Repetir | T2 | RecurrenceService.start, TransactionService.create | RecurrenceServiceTest › rec01_*, TransactionServiceTest › rec01_* (2), RecurrenceIT › rec01_* | evidencias/verify-full.txt | Verificado |
| REC-02 | Repetir | T2 | RecurrenceService.materialize, TransactionService.list | RecurrenceServiceTest › rec02_*, TransactionServiceTest › rec02_*, RecurrenceIT › rec02_* | evidencias/verify-full.txt | Verificado |
| REC-03 | Repetir | T2 | Recurrence.dateIn | RecurrenceServiceTest › rec03_*, RecurrenceIT › rec03_* | evidencias/verify-full.txt | Verificado |
| REC-04 | Repetir | T2 | SummaryService.monthly | SummaryServiceTest › rec04_*, RecurrenceIT › rec04_* | evidencias/verify-full.txt | Verificado |
| REC-05 | Repetir | T2 | RecurrenceRepository.lockPending, V4 índice único | RecurrenceServiceTest › rec05_*, RecurrenceIT › rec05_* | evidencias/verify-full.txt | Verificado |
| REC-16 | Repetir | T2 | RecurrenceService.MONTHS_AHEAD, ClockConfig | RecurrenceServiceTest › rec16_*, RecurrenceIT › rec16_* | evidencias/verify-full.txt | Verificado |
| REC-06 | Editar | T2 | RecurrenceService.applyFrom | RecurrenceServiceTest › rec06_*, TransactionServiceTest › rec06_*, RecurrenceIT › rec06_* | evidencias/verify-full.txt | Verificado |
| REC-07 | Editar | T2 | RecurrenceService.endAt | RecurrenceServiceTest › rec07_*, TransactionServiceTest › rec07_*, RecurrenceIT › rec07_* | evidencias/verify-full.txt | Verificado |
| REC-08 | Editar | T2 | TransactionService.update | TransactionServiceTest › rec08_*, RecurrenceIT › rec08_* | evidencias/verify-full.txt | Verificado |
| REC-09 | Editar | T2 | TransactionService.delete, DeleteScope | TransactionServiceTest › rec09_*, RecurrenceIT › rec09_* | evidencias/verify-full.txt | Verificado |
| REC-10 | Editar | T2 | TransactionService.delete, RecurrenceService.endAt | TransactionServiceTest › rec10_*, RecurrenceIT › rec10_* | evidencias/verify-full.txt | Verificado |
| REC-11 | Editar | T2 | TransactionService.owned, lockPending por user_id | TransactionServiceTest › rec11_*, RecurrenceIT › rec11_* | evidencias/verify-full.txt | Verificado |
| REC-15 | Editar | T2 | TransactionService.update | TransactionServiceTest › rec15_*, RecurrenceIT › rec15_* | evidencias/verify-full.txt | Verificado |
| REC-17 | Editar | T2 | CategoryService.delete, RecurrenceRepository.moveCategory | CategoryServiceTest › rec17_*, RecurrenceIT › rec17_* | evidencias/verify-full.txt | Verificado |
| REC-12 | Painel | T4 | TransactionList.tsx | recorrentes.test › REC-12 | evidencias/verify-full.txt | Verificado |
| REC-13 | Painel | T4 | TransactionForm.tsx, api.ts | recorrentes.test › REC-13 (3), editing.test › TRX-08 | evidencias/verify-full.txt | Verificado |
| REC-14 | Painel | T4 | TransactionList.tsx, api.ts useDeleteTransaction | recorrentes.test › REC-14 (3) | evidencias/verify-full.txt | Verificado |

**Cobertura:** 17 de 17 Verificados. API com unitário + integração; front com componente (MSW). Conferido no navegador contra a API local: selo, geração em janeiro, dia 31 → 28 de fevereiro e caixa de exclusão.
