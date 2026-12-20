# Spendy

[![verify](https://github.com/PedroCPdev/Spendy/actions/workflows/verify.yml/badge.svg)](https://github.com/PedroCPdev/Spendy/actions/workflows/verify.yml)

Controle de gastos do mês. Você informa o salário e lança gastos e entradas extras. O painel mostra quanto entrou, quanto saiu e quanto sobrou. Um gráfico de rosca mostra o peso de cada categoria, e um calendário mostra em quais dias você gastou mais.

![Painel do Spendy com salário, totais, gráfico de rosca por categoria, calendário de gastos e lançamentos agrupados por dia](docs/painel.jpg)

## Funcionalidades

| Área | O que faz |
| --- | --- |
| Conta | Cadastro e login com e-mail e senha. Cada usuário só vê os próprios dados. |
| Salário | Valor fixo do mês, somado às entradas extras no total de entradas. |
| Painel | Cartões de salário, total de entradas (com o valor das extras), total gasto, saldo e guardado. Setas ao lado do mês trocam o mês exibido. |
| Gastos por categoria | Gráfico de rosca com o total no centro. Passar o mouse numa fatia mostra categoria, valor e porcentagem. Ao lado, uma barra por categoria com cor, valor e porcentagem, da maior para a menor. |
| Calendário de gastos | Mês em semanas completas de domingo a sábado. Cada dia fica mais azul quanto mais você gastou, com legenda de "Menos" a "Mais". Passar o mouse ou tocar num dia mostra quantos lançamentos ele teve. |
| Lançamentos | Gasto ou entrada com descrição, valor, data e categoria. Lista do mês do mais recente ao mais antigo, agrupada por dia com o dia da semana como subtítulo. Cada item tem botão de editar (abre uma caixa sobre o painel) e de excluir. |
| Recorrentes | A caixa "Repetir todo mês" faz o gasto ou a entrada aparecer de novo nos meses seguintes, no mesmo dia (dia 31 cai no último dia dos meses curtos). A lista marca esses lançamentos com o selo "Recorrente". Editar com a caixa marcada muda este mês e os próximos; desmarcar para a repetição. Ao excluir, você escolhe "Só este mês" ou "Este e os próximos". |
| Guardado | Uma ou mais caixinhas, cada uma com nome opcional, quanto já tinha guardado e onde rende: Caixinha Nubank, Caixinha Turbo Nubank, Tesouro Selic, CDB 110% do CDI, LCI/LCA 90% do CDI, Poupança ou outra taxa digitada. Taxas brutas estimadas para 2027 (Focus de 14/12/2026). A aba lista as caixinhas com o saldo do mês, edita e exclui (com confirmação, porque apaga os movimentos dela). Aportes e resgates escolhem a caixinha e têm valor e data: o aporte sai do saldo do mês e o resgate volta para ele. O cartão "Guardado" mostra o total de todas as caixinhas no fim do mês exibido e quanto entrou no mês; abaixo dos cartões, 12 meses do total com movimentado, rendimento e saldo em lista e em barras empilhadas, uma cor por caixinha. |
| Categorias | 9 de gasto e 5 de entrada prontas. Você cria outras com nome e cor (12 cores prontas ou qualquer outra), e edita ou exclui as suas. Listas em ordem alfabética. Ao excluir, os lançamentos dela passam para "Outros". |
| Atalhos | Formulários no menu lateral (abas Gasto, Entrada, Salário, Guardado e Categoria) e no botão "Novo". "+ Nova categoria" e "Novo › Categoria" abrem uma caixa, sem perder o lançamento que está sendo digitado. |
| Visual | Tema xadrez apagado: fundo creme, botões ameixa, gastos em framboesa, entradas em verde sálvia e cantos arredondados. Categorias prontas e cores sugeridas de categoria e caixinha nos mesmos tons apagados. |
| Modo escuro | Botão de lua/sol no topo do painel e na tela de login, com fundo marrom ameixa escuro. A escolha fica salva no aparelho. Sem escolha, segue o tema do sistema. |
| Celular | Telas a partir de 320px sem rolagem lateral. No celular, "Novo" abre os formulários numa folha que sobe do rodapé, e as caixas ocupam a largura da tela. |
| Segurança | Senhas com BCrypt e token JWT de 7 dias. "Sair" invalida o token em todos os aparelhos. Limite de 5 senhas erradas por minuto e 5 cadastros por hora por IP. Cadastro só para e-mails liberados (fechado se a lista estiver vazia). Content-Security-Policy no front liberando só a API. |

## Stack

| Parte | Tecnologias |
| --- | --- |
| Front (`frontend/`) | React 19, Vite 8, TypeScript, TanStack Query, React Hook Form, Zod, Tailwind CSS 4 |
| API (`backend/`) | Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, Flyway |
| Banco | PostgreSQL 17 |
| Testes | Vitest, Testing Library, MSW, JUnit 5, Mockito, Testcontainers |

## Testes

Um único comando define se o projeto passou. O CI do GitHub roda o mesmo comando em todo push.

```bash
node scripts/verify.mjs quick   # tipos, formatação, lint e testes unitários
node scripts/verify.mjs full    # + testes de integração da API com Postgres real (Docker)
node scripts/verify.mjs build   # + build de produção do front
```

Cada teste começa com o ID do requisito que cobre, como `CAT-02: nome repetido mostra o erro da API no campo`. Os requisitos ficam em `.specs/`.

## Estrutura

```text
backend/    API Spring Boot, um pacote por área (auth, users, transactions, categories, summary)
frontend/   SPA React, uma pasta por área em src/features (auth, finance)
scripts/    verify.mjs, scripts de desenvolvimento e testes dos arquivos de configuração
.specs/     requisitos, decisões e evidências de teste de cada entrega
docs/       imagens do README e guia de publicação
```

## Histórico

| Data | Mudança |
| --- | --- |
| 20/12/2026 | Tema xadrez apagado: cores de pouca saturação (creme, ameixa, framboesa, sálvia, azul acinzentado), cantos mais arredondados e cores sugeridas novas. A migração V8 troca as cores fortes das categorias prontas e das sugeridas antigas; cores escolhidas livremente ficam como estão. |
| 19/12/2026 | Várias caixinhas no guardado: guardar em mais de um lugar ao mesmo tempo, cada caixinha com saldo próprio, aporte e resgate na caixinha escolhida, total no cartão e barras empilhadas por caixinha na projeção. A reserva que já existia vira a primeira caixinha. |
| 19/12/2026 | Dinheiro guardado: aba e menu "Guardado", aportes e resgates que saem e voltam para o saldo do mês, escolha do investimento de renda fixa, cartão com o saldo do mês e projeção de 12 meses em lista e gráfico de barras. |
| 19/12/2026 | Lançamentos recorrentes: "Repetir todo mês" no formulário, selo "Recorrente" na lista e exclusão de só um mês ou deste em diante. |
| 18/12/2026 | Modo escuro com botão de lua/sol no painel e no login, salvo no aparelho e seguindo o sistema por padrão. |
| 18/12/2026 | Segurança: "Sair" revoga o token, cadastro fechado sem `ALLOWED_EMAILS`, limite de cadastros por IP e CSP só com a API. |
| 18/12/2026 | README com captura nova do painel, descrição atualizada e sem a seção de rodar localmente. |
| 18/12/2026 | Calendário de gastos do mês acima dos lançamentos: dia mais azul conforme o gasto, com quantidade de lançamentos ao passar o mouse. |
| 18/12/2026 | Gráfico de rosca nos gastos por categoria e botões com animação de clique e cursor de mãozinha. |
| 18/12/2026 | Nome Spendy no título e na aba, botão "Novo" sem o +, categorias em ordem alfabética e lançamentos agrupados por dia. |
| 18/12/2026 | Campo de data do tamanho dos outros campos no celular. |
| 18/12/2026 | Uso no celular: nada passa da largura da tela, formulários numa folha no rodapé e campos que não ampliam a página no iPhone. |
| 18/12/2026 | Editar lançamentos, editar e excluir categorias, e criar categoria numa caixa sem trocar de aba. |
| 18/12/2026 | CI/CD: o front e a API só são publicados depois que o `verify` passa. Guia em `docs/deploy.md`. |
| 18/12/2026 | Limite de tentativas no login, cadastro só para e-mails liberados e cabeçalhos de segurança no front. |
| 18/12/2026 | Banco local com dados guardados entre reinícios e acesso pelo celular na mesma rede. |
| 17/12/2026 | Categorias personalizadas com cor. As cores aparecem no painel e na lista. |
| 17/12/2026 | Primeira versão: conta, salário, gastos e entradas por categoria, painel do mês. |
