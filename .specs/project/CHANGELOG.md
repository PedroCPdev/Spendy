# Changelog

## v0.6.0 · 2026-12-19 · guardado-caixinhas

Várias caixinhas no guardado, cada uma com nome, valor inicial, investimento e saldo próprios. Aporte e resgate escolhem a caixinha. O cartão soma todas e a projeção de 12 meses empilha uma cor por caixinha. Migração V7 converte a reserva atual na primeira caixinha.

## v0.5.0 · 2026-12-19 · guardado

Aba e menu "Guardado": valor inicial, investimento de renda fixa com taxa estimada para 2027, aportes e resgates com data. O aporte sai do saldo do mês. Cartão com o saldo do mês e seção com 12 meses em lista e gráfico de barras. Migrações V5 e V6.

## v0.4.0 · 2026-12-19 · recorrentes

"Repetir todo mês" em gastos e entradas. As ocorrências aparecem nos meses seguintes e entram no resumo. Selo "Recorrente" na lista, edição deste mês em diante e exclusão de só um mês ou deste em diante. Migração V4.

## v0.3.4 · 2026-12-18 · quick 006-endurecer-seguranca

Cadastro fechado sem `ALLOWED_EMAILS`, limite de 5 cadastros por IP por hora, "Sair" invalida o token em todos os aparelhos, CSP só com a API do Spendy e Postgres local preso a `127.0.0.1`. Todos precisam entrar de novo após o deploy.

## v0.3.3 · 2026-12-18 · quick 005-calendario

Calendário do mês acima dos lançamentos, no estilo do GitHub: cada dia fica mais azul conforme o gasto, e o mouse ou toque mostra quantos lançamentos houve, o gasto e a data.

## v0.3.2 · 2026-12-18 · quick 003-ajustes-visuais

Nome Spendy no título, na aba e no login. Botão "Novo" sem o "+". Categorias em ordem alfabética. Lançamentos agrupados por dia, com o dia por extenso como subtítulo.

## v0.3.1 · 2026-12-18 · quick 002-celular

Uso no celular: nada passa da largura da tela de 320px, "+ Novo" abre os formulários numa folha no rodapé, caixas com altura que respeita as barras do navegador, e campos (inclusive a data) com 16px e 42px de altura. O desktop não muda.

## v0.3.0 · 2026-12-18 · edicao

Editar lançamento, editar e excluir categoria própria (os lançamentos vão para "Outros") e criar categoria numa caixa sem trocar de aba. Detalhes em `.specs/features/edicao/RELEASE-NOTES.md`.

## v0.2.0 · 2026-12-17 · categorias

Criar categoria de gasto ou entrada com nome e cor (12 cores prontas ou qualquer outra). A cor aparece na lista e no gráfico do painel. Lançamentos antigos mantêm a categoria após a migração V2.

## v0.1.0 · 2026-12-17 · controle-gastos

Login, salário mensal, gastos por categoria, entradas extras, painel do mês, menu lateral com dropdown "Novo" e keepalive da API. Detalhes em `.specs/features/controle-gastos/RELEASE-NOTES.md`.
