# Spendy

[![verify](https://github.com/PedroCPdev/Spendy/actions/workflows/verify.yml/badge.svg)](https://github.com/PedroCPdev/Spendy/actions/workflows/verify.yml)

Controle de gastos do mês. Você informa o salário, lança gastos e entradas extras, e o painel mostra quanto entrou, quanto saiu, o saldo e o peso de cada categoria.

![Painel do Spendy com salário, totais, gastos por categoria e lista de lançamentos](docs/painel.jpg)

## Funcionalidades

| Área | O que faz |
| --- | --- |
| Conta | Cadastro e login com e-mail e senha. Cada usuário só vê os próprios dados. |
| Salário | Valor fixo do mês, somado às entradas extras no total de entradas. |
| Lançamentos | Gasto ou entrada com descrição, valor, data e categoria. Lista do mês do mais recente ao mais antigo, agrupada por dia com o dia como subtítulo, com edição numa caixa sobre o painel e exclusão. Acima da lista, um calendário do mês no estilo do GitHub: cada dia fica mais azul conforme o gasto e, ao passar o mouse ou tocar, mostra quantos lançamentos houve. |
| Categorias | 9 de gasto e 5 de entrada prontas. Você cria outras com nome e cor (12 cores prontas ou qualquer outra), e edita ou exclui as suas. Listas em ordem alfabética. Ao excluir, os lançamentos dela passam para "Outros". |
| Painel | Cartões de salário, total de entradas, total gasto e saldo. Gráfico de rosca (mouse sobre a fatia mostra categoria, valor e porcentagem) e barras de gasto por categoria com valor, porcentagem e cor. Navegação entre meses. |
| Atalhos | Formulários no menu lateral (abas Gasto, Entrada, Salário e Categoria) e no botão "Novo". "+ Nova categoria" e "Novo › Categoria" abrem uma caixa, sem perder o lançamento que está sendo digitado. |
| Celular | Telas a partir de 320px sem rolagem lateral. No celular, "Novo" abre os formulários numa folha que sobe do rodapé, e as caixas ocupam a largura da tela. |
| Segurança | Senhas com BCrypt, token JWT de 7 dias, limite de 5 senhas erradas por minuto por IP, cadastro restrito a e-mails liberados e Content-Security-Policy no front. |

## Stack

| Parte | Tecnologias |
| --- | --- |
| Front (`frontend/`) | React 19, Vite 8, TypeScript, TanStack Query, React Hook Form, Zod, Tailwind CSS 4 |
| API (`backend/`) | Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, Flyway |
| Banco | PostgreSQL 17 |
| Testes | Vitest, Testing Library, MSW, JUnit 5, Mockito, Testcontainers |

## Rodar na sua máquina

Requisitos: Node 22+, Java 21+ e Docker Desktop aberto.

```bash
# 1. Dependências do front
cd frontend && npm install && cd ..

# 2. API na porta 8080, com Postgres em container (porta 5433, dados guardados entre reinícios)
node scripts/dev-api.mjs

# 3. Front na porta 5173 (outro terminal)
cd frontend && npm run dev
```

Abra http://localhost:5173 e crie uma conta.

Para abrir no celular, com o celular no mesmo Wi-Fi, troque o passo 3 por `node scripts/dev-web-lan.mjs`. O script mostra o endereço a digitar no celular.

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
