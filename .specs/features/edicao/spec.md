# Especificação de Edição em Caixa (categorias e lançamentos)

## Declaração do Problema

Um lançamento salvo com erro só pode ser excluído e lançado de novo. Categoria criada não pode ser renomeada, recolorida nem excluída. E o link "+ Nova categoria" no formulário de gasto troca para a aba Categoria, o que apaga o gasto que estava sendo digitado.

## Objetivos

- [x] Corrigir um lançamento sem sair do painel.
- [x] Renomear, recolorir ou excluir uma categoria própria sem sair do painel.
- [x] Criar categoria no meio de um lançamento sem perder o que foi digitado.

## Fora de Escopo

| Feature | Motivo |
| --- | --- |
| Editar ou excluir categoria padrão | As 14 padrão são compartilhadas entre usuários |
| Trocar o tipo (gasto ↔ entrada) de categoria ou de lançamento | Quebraria a regra de que a categoria pertence ao tipo do lançamento |

---

## Histórias de Usuário

### P1: Editar e excluir categoria ⭐ MVP

1. CAT-09: QUANDO o usuário salva novo nome e cor de uma categoria própria numa caixa sobre o painel ENTÃO o sistema DEVE atualizar a categoria e a lista, o gráfico e os lançamentos DEVEM mostrar o novo nome e a nova cor.
2. CAT-10: QUANDO o novo nome já existe entre as categorias visíveis do mesmo tipo (exceto a própria) ENTÃO o sistema DEVE responder 400 com "Já existe uma categoria com esse nome" no campo nome.
3. CAT-11: QUANDO o usuário confirma a exclusão de uma categoria própria ENTÃO o sistema DEVE mover os lançamentos dela para a categoria padrão "Outros" do mesmo tipo e apagar a categoria. A caixa de confirmação DEVE avisar dessa mudança antes.
4. CAT-12: QUANDO o usuário tenta editar ou excluir categoria padrão ou de outro usuário ENTÃO o sistema DEVE responder 404 e nada muda.

### P1: Editar lançamento ⭐ MVP

5. TRX-08: QUANDO o usuário abre "Editar" num lançamento, muda descrição, valor, data ou categoria e salva ENTÃO o sistema DEVE atualizar o lançamento e o painel DEVE recalcular sem recarregar.
6. TRX-09: QUANDO a edição tem valor zero, descrição vazia ou categoria de outro tipo ENTÃO o sistema DEVE responder 400 com o erro no campo, e o front DEVE mostrar o erro dentro da caixa.
7. TRX-10: QUANDO o usuário tenta editar lançamento de outro usuário ENTÃO o sistema DEVE responder 404.

### P1: Criar categoria sem trocar de aba ⭐ MVP

8. CAT-13: QUANDO o usuário clica em "+ Nova categoria" no formulário de gasto ou entrada ENTÃO DEVE abrir uma caixa sobre o painel com o tipo já definido. Ao criar, a caixa fecha, a categoria nova fica selecionada e o que já estava digitado no formulário continua lá.
9. CAT-14: QUANDO o usuário escolhe "Categoria" no dropdown "Novo" ENTÃO DEVE abrir a mesma caixa de criação, sem trocar a aba do menu lateral. (Substitui a parte de CAT-08 sobre o dropdown.)
10. UI-01: QUANDO uma caixa está aberta ENTÃO Esc, o botão "Cancelar" e o clique fora DEVEM fechá-la sem salvar.

---

## Design (inline)

- API: `PUT /api/categories/{id}` com `{name, color}`; `DELETE /api/categories/{id}` (204); `PUT /api/transactions/{id}` com o mesmo corpo do POST. A busca é sempre pelo dono (`findByIdAndUserId`), então padrão e alheia respondem 404.
- Exclusão de categoria: `update transactions set category = Outros where category = :alvo` e depois `delete`, na mesma transação. "Outros" tem id fixo: `…0109` (gasto) e `…0205` (entrada), da migração V2. Sem migração nova.
- `CreateTransactionRequest` vira `TransactionRequest` (POST e PUT).
- Front: componente `Modal` em `components.tsx` (`role="dialog"`, Esc, clique fora). Sem portal: a caixa aninhada (nova categoria dentro de editar lançamento) fica dentro da caixa pai no DOM, e o Esc da interna não fecha a externa.
- `CategoryForm` ganha modo edição (`category`) e callback `onDone`; `TransactionForm` ganha modo edição (`transaction`) e callback `onDone`.

## Tarefas (inline)

1. API categorias: editar e excluir + testes (CAT-09..12).
2. API lançamentos: editar + testes (TRX-08..10).
3. Front: `Modal`, editar/excluir categoria (CAT-09..12, UI-01).
4. Front: editar lançamento (TRX-08..09).
5. Front: criar categoria em caixa (CAT-13, CAT-14).
6. README, STATE, ROADMAP, CHANGELOG, `verify build`.

---

## Rastreabilidade de Requisitos

| ID | História | Tarefa | Implementação | Teste | Evidência | Status |
| --- | --- | --- | --- | --- | --- | --- |
| CAT-09 | Editar categoria | 1, 3 | CategoryService.update, CategoryForm.tsx | CategoryServiceTest › cat09_*, ApiIT › cat09_*, categories.test › CAT-09 | evidencias/verify-build.txt | Verificado |
| CAT-10 | Editar categoria | 1 | CategoryService.update | CategoryServiceTest › cat10_*, ApiIT › cat10_* | evidencias/verify-build.txt | Verificado |
| CAT-11 | Excluir categoria | 1, 3 | CategoryService.delete, TransactionRepository.moveCategory, CategoryForm.tsx | CategoryServiceTest › cat11_*, ApiIT › cat11_*, categories.test › CAT-11 | evidencias/verify-build.txt | Verificado |
| CAT-12 | Excluir categoria | 1 | CategoryRepository.findByIdAndUserId | CategoryServiceTest › cat12_*, ApiIT › cat12_* | evidencias/verify-build.txt | Verificado |
| TRX-08 | Editar lançamento | 2, 4 | TransactionService.update, TransactionList.tsx, TransactionForm.tsx | TransactionServiceTest › trx08_*, ApiIT › trx08_*, forms.test › TRX-08 | evidencias/verify-build.txt | Verificado |
| TRX-09 | Editar lançamento | 2, 4 | TransactionService.update, TransactionForm.tsx | TransactionServiceTest › trx09_*, ApiIT › trx09_*, forms.test › TRX-09 | evidencias/verify-build.txt | Verificado |
| TRX-10 | Editar lançamento | 2 | TransactionService.update | TransactionServiceTest › trx10_*, ApiIT › trx10_* | evidencias/verify-build.txt | Verificado |
| CAT-13 | Criar em caixa | 5 | TransactionForm.tsx, CategoryForm.tsx | categories.test › CAT-13 | evidencias/verify-build.txt | Verificado |
| CAT-14 | Criar em caixa | 5 | NewMenu.tsx, Dashboard.tsx | categories.test › CAT-14 | evidencias/verify-build.txt | Verificado |
| UI-01 | Caixas | 3 | components.tsx › Modal | categories.test › UI-01 | evidencias/verify-build.txt | Verificado |
