# Especificação de Categorias Personalizadas

## Declaração do Problema

As 14 categorias fixas não cobrem todos os gastos do usuário (ex.: "Pet", "Academia"). As cores também são fixas no front, então a categoria nova precisa de uma cor escolhida pelo usuário.

## Objetivos

- [ ] Criar uma categoria com nome, tipo (gasto ou entrada) e cor em menos de 15 segundos.
- [ ] Usar a categoria nova no lançamento e vê-la com a sua cor no painel.

## Fora de Escopo

| Feature | Motivo |
| --- | --- |
| Editar ou excluir categoria | Próxima iteração; exige decidir o que fazer com os lançamentos dela |
| Trocar a cor das categorias padrão | As padrão são compartilhadas entre usuários |

---

## Histórias de Usuário

### P1: Criar categoria com cor ⭐ MVP

**História de Usuário**: Como usuário, quero criar uma categoria com a cor que eu escolher para organizar gastos que as padrão não cobrem.

**Critérios de Aceitação**:

1. CAT-01: QUANDO o usuário envia nome, tipo e cor `#rrggbb` ENTÃO o sistema DEVE salvar a categoria e ela DEVE aparecer na seleção de categorias daquele tipo.
2. CAT-02: QUANDO já existe categoria visível ao usuário com o mesmo nome e tipo (sem diferenciar maiúsculas, incluindo as padrão) ENTÃO o sistema DEVE responder 400 com "Já existe uma categoria com esse nome" no campo nome.
3. CAT-03: QUANDO o nome está vazio ou passa de 40 caracteres, ou a cor não segue `#rrggbb`, ENTÃO o sistema DEVE responder 400 e o front DEVE mostrar o erro no campo.
4. CAT-04: QUANDO o usuário B lista categorias ou lança usando o id de uma categoria do usuário A ENTÃO o sistema NÃO DEVE mostrar a categoria e DEVE responder 400 no lançamento.
5. CAT-05: QUANDO o painel mostra lançamentos e gastos por categoria ENTÃO cada categoria DEVE aparecer com a sua cor, padrão ou personalizada.
6. CAT-06: QUANDO o usuário lista categorias ENTÃO o sistema DEVE devolver as padrão primeiro e depois as dele, marcando quais são personalizadas.
7. CAT-07: QUANDO a migração roda num banco com lançamentos antigos ENTÃO cada lançamento DEVE manter a sua categoria.
8. CAT-08: QUANDO o usuário abre o dropdown "Novo" ENTÃO DEVE existir a opção "Categoria", que abre o formulário de categoria no menu lateral.

**Teste Independente**: criar "Pet" laranja, lançar um gasto em "Pet" e ver a barra laranja em "Gastos por categoria".

---

## Rastreabilidade de Requisitos

| ID | História | Tarefa | Implementação | Teste | Evidência | Status |
| --- | --- | --- | --- | --- | --- | --- |
| CAT-01 | P1: Criar categoria | inline | categories/CategoryService.java, CategoryForm.tsx | CategoryServiceTest › cat01_*, ApiIT › cat01_*, categories.test › CAT-01 | evidencias/verify-build.txt | Verificado |
| CAT-02 | P1: Criar categoria | inline | CategoryService.java, V2 índice único | CategoryServiceTest › cat02_* (2), ApiIT › cat02_*, categories.test › CAT-02 | evidencias/verify-build.txt | Verificado |
| CAT-03 | P1: Criar categoria | inline | CreateCategoryRequest.java, CategoryForm.tsx | ApiIT › cat03_*, categories.test › CAT-03 | evidencias/verify-build.txt | Verificado |
| CAT-04 | P1: Criar categoria | inline | CategoryRepository.findVisible*, CategoryService.visible | CategoryServiceTest › cat04_*, TransactionServiceTest › cat04_*, ApiIT › cat04_* | evidencias/verify-build.txt | Verificado |
| CAT-05 | P1: Criar categoria | inline | TransactionRepository.totalsByCategory, CategoryBreakdown.tsx, TransactionList.tsx | SummaryServiceTest › sum02_*, ApiIT › cat05_*, categories.test › CAT-05 | evidencias/verify-build.txt | Verificado |
| CAT-06 | P1: Criar categoria | inline | CategoryRepository.findVisible, TransactionForm.tsx | ApiIT › cat06_*, categories.test › CAT-06 | evidencias/verify-build.txt | Verificado |
| CAT-07 | P1: Criar categoria | inline | db/migration/V2__categorias.sql | MigrationIT › cat07_* | evidencias/verify-build.txt | Verificado |
| CAT-08 | P1: Criar categoria | inline | NewMenu.tsx, SidePanel.tsx, TransactionForm.tsx | categories.test › CAT-08, forms.test › TRX-07 | evidencias/verify-build.txt | Verificado |

**Cobertura:** 8 de 8 Verificados com dupla evidência.

## Design (inline)

- Tabela `categories (id, user_id nulo para as padrão, type, name, color)`. As 14 padrão entram com ids fixos `…0101` a `…0109` (gasto) e `…0201` a `…0205` (entrada).
- `transactions.category` (texto do enum) vira `category_id` (FK). A migração V2 converte os lançamentos existentes.
- API nova: `GET /api/categories`, `POST /api/categories`. Lançamento passa a receber `categoryId`; respostas trazem `categoryName` e `categoryColor`.
- Front: aba "Categoria" no menu lateral e opção no dropdown "Novo"; cores vêm da API (estilo inline), com 12 cores prontas e seletor livre.
- Afeta a spec de `controle-gastos`: TRX-01..03 passam a usar `categoryId`; TRX-07 ganha a opção "Categoria".
