# Release Notes · Edição em caixa (v0.3.0, 2026-12-18)

## O que foi entregue

- Botão ✎ em cada lançamento abre uma caixa com descrição, valor, data e categoria preenchidos. Salvar atualiza a lista e os totais do mês.
- Na aba Categoria, cada categoria própria tem ✎ (nome e cor) e ✕ (excluir). A exclusão pede confirmação e avisa que os lançamentos vão para "Outros".
- "+ Nova categoria" no formulário de gasto ou entrada abre uma caixa com o tipo já definido. Ao criar, a categoria nova fica selecionada e o que foi digitado continua no formulário.
- "+ Novo › Categoria" abre a mesma caixa, sem trocar a aba do menu lateral.
- Caixas fecham com Esc, "Cancelar", "✕" ou clique fora. Uma caixa aberta dentro de outra fecha sozinha no Esc.
- API: `PUT /api/transactions/{id}`, `PUT /api/categories/{id}` e `DELETE /api/categories/{id}`. Categoria padrão ou de outro usuário responde 404.

## O que foi removido

- "+ Nova categoria" e "+ Novo › Categoria" não trocam mais para a aba Categoria (CAT-08 substituído por CAT-13 e CAT-14).
- `CreateTransactionRequest` virou `TransactionRequest`, usado no POST e no PUT.

## Decisões no caminho

- AD-007: excluir categoria move os lançamentos para "Outros" do mesmo tipo. O tipo (gasto ou entrada) não muda na edição de categoria nem de lançamento.

## Estado da entrega

- `node scripts/verify.mjs build`: OK. 6 testes de config, 40 do front, 32 unitários e 30 de integração da API. Log em `evidencias/verify-build.txt`.
- Matriz: 10 de 10 requisitos Verificados (unitário ou componente + integração).
- Não conferido no navegador: a API local em execução era de outra sessão, com o código anterior.
