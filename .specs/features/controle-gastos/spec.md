# Especificação de Controle de Gastos

## Declaração do Problema

O usuário não sabe quanto gasta por categoria nem quanto sobra do salário no mês. Precisa de uma página clara para lançar gastos e entradas e ver os totais na hora.

## Objetivos

- [ ] Lançar um gasto com valor, categoria e data em menos de 10 segundos.
- [ ] Ver no painel do mês: salário, total de entradas, total gasto, saldo e gasto por categoria.

## Fora de Escopo

| Feature | Motivo |
| --- | --- |
| Editar lançamento | M2; hoje exclui e lança de novo |
| Categorias personalizadas | Lista fixa cobre o MVP |
| Recuperação de senha | Exige serviço de e-mail |
| Gráficos históricos | M2 |

---

## Histórias de Usuário

### P1: Conta e login ⭐ MVP

**História de Usuário**: Como usuário, quero criar conta e entrar com e-mail e senha para que só eu veja meus dados.

**Critérios de Aceitação**:

1. AUTH-01: QUANDO o usuário cadastra nome, e-mail novo e senha com 8+ caracteres ENTÃO o sistema DEVE criar a conta e devolver um token.
2. AUTH-02: QUANDO o e-mail já existe ENTÃO o sistema DEVE responder 409 com mensagem "E-mail já cadastrado".
3. AUTH-03: QUANDO o login tem e-mail ou senha errados ENTÃO o sistema DEVE responder 401 sem dizer qual dos dois errou.
4. AUTH-04: QUANDO uma rota `/api/**` (exceto auth e ping) é chamada sem token válido ENTÃO o sistema DEVE responder 401.
5. AUTH-05: QUANDO o usuário A lista ou exclui lançamentos ENTÃO o sistema DEVE operar só nos lançamentos de A (exclusão de lançamento alheio responde 404).
6. AUTH-06: QUANDO o usuário não está logado ENTÃO o front DEVE mostrar a tela de login; ao sair, DEVE apagar o token.

**Teste Independente**: cadastrar, sair, entrar de novo e ver o painel.

---

### P1: Salário mensal ⭐ MVP

**História de Usuário**: Como usuário, quero definir meu salário mensal para que ele conte como entrada de todo mês.

**Critérios de Aceitação**:

1. SAL-01: QUANDO o usuário salva um salário ≥ 0 ENTÃO o sistema DEVE guardá-lo e usá-lo no resumo de qualquer mês.
2. SAL-02: QUANDO o salário é negativo ou vazio ENTÃO o sistema DEVE responder 400 e o front DEVE mostrar o erro no campo.

---

### P1: Lançar gastos e entradas ⭐ MVP

**História de Usuário**: Como usuário, quero lançar gastos com categoria e entradas extras pelo menu lateral ou pelo botão "Novo" para registrar tudo rápido.

**Critérios de Aceitação**:

1. TRX-01: QUANDO o usuário envia um gasto com descrição, valor > 0, categoria de gasto e data ENTÃO o sistema DEVE salvá-lo e o painel DEVE atualizar sem recarregar a página.
2. TRX-02: QUANDO o usuário envia uma entrada extra com descrição, valor > 0, categoria de entrada e data ENTÃO o sistema DEVE salvá-la.
3. TRX-03: QUANDO o valor é ≤ 0, a descrição está vazia ou a categoria não pertence ao tipo ENTÃO o sistema DEVE responder 400 com `ProblemDetail` e o front DEVE mostrar o erro.
4. TRX-04: QUANDO o usuário escolhe um mês ENTÃO o sistema DEVE listar os lançamentos daquele mês, do mais recente ao mais antigo.
5. TRX-05: QUANDO o usuário exclui um lançamento ENTÃO o sistema DEVE removê-lo e o painel DEVE atualizar.
6. TRX-06: QUANDO o mês não tem lançamentos ENTÃO a lista DEVE mostrar "Nenhum lançamento neste mês".
7. TRX-07: QUANDO o usuário abre o botão "Novo" ENTÃO o dropdown DEVE oferecer "Gasto", "Entrada" e "Salário", e cada opção DEVE abrir o formulário correspondente no menu lateral.

> Atualizado em 2026-12-17 pela feature `categorias`: as categorias abaixo são as padrão; o usuário pode criar outras com cor. O lançamento usa `categoryId`, e o dropdown "Novo" também oferece "Categoria".

**Categorias de gasto:** Comida, Transporte, Lazer, Educação, Saúde, Moradia, Contas, Compras, Outros.
**Categorias de entrada:** Freelance, Investimentos, Presente, Reembolso, Outros.

---

### P1: Painel do mês ⭐ MVP

**História de Usuário**: Como usuário, quero ver os totais do mês para saber quanto sobra.

**Critérios de Aceitação**:

1. SUM-01: QUANDO o usuário abre o painel de um mês ENTÃO o sistema DEVE mostrar salário, total de entradas (salário + entradas extras), total gasto e saldo (entradas − gastos).
2. SUM-02: QUANDO há gastos ENTÃO o painel DEVE mostrar o total por categoria, com a porcentagem do total gasto, ordenado do maior para o menor.
3. SUM-03: QUANDO o saldo é negativo ENTÃO o painel DEVE destacar o saldo em vermelho.
4. SUM-04: QUANDO a API falha ENTÃO o painel DEVE mostrar mensagem de erro com botão "Tentar de novo".

---

### P2: API sempre acordada

**História de Usuário**: Como usuário, quero que a API responda rápido mesmo depois de horas sem uso.

**Critérios de Aceitação**:

1. OPS-01: QUANDO `/api/ping` é chamado sem token ENTÃO a API DEVE responder 200 sem consultar o banco.
2. OPS-02: QUANDO passam 10 minutos ENTÃO um workflow agendado do GitHub Actions DEVE chamar `/api/ping` da API e a URL da Vercel.

---

## Casos Extremos

- QUANDO o valor tem mais de 2 casas decimais ENTÃO o sistema DEVE responder 400 (coberto por TRX-03).
- QUANDO o token expira ENTÃO o front DEVE voltar para o login (coberto por AUTH-06).
- QUANDO o parâmetro `month` é inválido ENTÃO o sistema DEVE responder 400.

---

## Rastreabilidade de Requisitos

| ID | História | Tarefa | Implementação | Teste | Evidência | Status |
| --- | --- | --- | --- | --- | --- | --- |
| AUTH-01 | P1: Conta e login | T2, T6 | auth/AuthService.java, AuthPage.tsx | AuthServiceTest › auth01_*, ApiIT › auth01_*, AuthPage.test › AUTH-01 | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| AUTH-02 | P1: Conta e login | T2 | auth/AuthService.java | AuthServiceTest › auth02_*, ApiIT › auth02_*, AuthPage.test › AUTH-02 | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| AUTH-03 | P1: Conta e login | T2 | auth/AuthService.java | AuthServiceTest › auth03_*, ApiIT › auth03_*, AuthPage.test › AUTH-03 | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| AUTH-04 | P1: Conta e login | T2 | shared/SecurityConfig.java | ApiIT › auth04_semToken | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| AUTH-05 | P1: Conta e login | T4 | transactions/TransactionService.java | TransactionServiceTest › auth05_*, ApiIT › auth05_* | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| AUTH-06 | P1: Conta e login | T6 | auth/AuthProvider.tsx, lib/http.ts, App.tsx | AuthPage.test › AUTH-06 (4 testes) | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| SAL-01 | P1: Salário | T3, T7 | users/UserService.java, SalaryForm.tsx | ApiIT › sal01_*, forms.test › SAL-01 | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| SAL-02 | P1: Salário | T3, T7 | users/SalaryRequest.java, SalaryForm.tsx | ApiIT › sal02_*, forms.test › SAL-02 | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| TRX-01 | P1: Lançamentos | T4, T7 | TransactionService.java, TransactionForm.tsx | TransactionServiceTest › trx01_*, ApiIT › trx01_*, forms.test › TRX-01 | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| TRX-02 | P1: Lançamentos | T4, T7 | TransactionService.java, TransactionForm.tsx | ApiIT › trx02_*, forms.test › TRX-02 | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| TRX-03 | P1: Lançamentos | T4, T7 | CreateTransactionRequest.java, TransactionForm.tsx | TransactionServiceTest › trx03_*, ApiIT › trx03_*, forms.test › TRX-03 (2) | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| TRX-04 | P1: Lançamentos | T4, T8 | TransactionRepository.java, TransactionList.tsx, Dashboard.tsx | TransactionServiceTest › trx04_*, ApiIT › trx04_*, Dashboard.test › TRX-04 (2) | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| TRX-05 | P1: Lançamentos | T4, T8 | TransactionService.java, TransactionList.tsx | ApiIT › trx05_*, Dashboard.test › TRX-05 (sucesso, 404, 500) | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| TRX-06 | P1: Lançamentos | T8 | TransactionList.tsx, CategoryBreakdown.tsx | Dashboard.test › TRX-06 | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| TRX-07 | P1: Lançamentos | T9 | NewMenu.tsx, SidePanel.tsx | forms.test › TRX-07 | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| SUM-01 | P1: Painel | T5, T8 | summary/SummaryService.java, SummaryCards.tsx | SummaryServiceTest › sum01_* (2), ApiIT › sum01_*, Dashboard.test › SUM-01 | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| SUM-02 | P1: Painel | T5, T8 | SummaryService.java, CategoryBreakdown.tsx | SummaryServiceTest › sum02_*, Dashboard.test › SUM-02 | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| SUM-03 | P1: Painel | T8 | SummaryCards.tsx | Dashboard.test › SUM-03 (vermelho e não vermelho) | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| SUM-04 | P1: Painel | T8 | Dashboard.tsx, queryClient.ts | Dashboard.test › SUM-04 | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| OPS-01 | P2: Keepalive | T1 | shared/PingController.java | ApiIT › ops01_pingSemToken | evidencias/2026-12-17-review-r2-build.txt | Verificado |
| OPS-02 | P2: Keepalive | T10 | .github/workflows/keepalive.yml | scripts/keepalive.test.mjs › OPS-02 (3) | evidencias/2026-12-17-review-r2-build.txt | Verificado |

**Cobertura:** 21 no total, 21 mapeados para tarefas, 21 Verificados com dupla evidência. O run agendado real do keepalive só é observável no GitHub após o push.

---

## Critérios de Sucesso

- [ ] Lançar um gasto pelo dropdown "Novo" em menos de 10 segundos.
- [ ] `node scripts/verify.mjs build` verde com todos os IDs presentes nos nomes dos testes.
