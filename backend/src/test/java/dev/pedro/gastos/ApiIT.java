package dev.pedro.gastos;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Fluxo HTTP completo contra Postgres real (Testcontainers). Cada teste cria o próprio usuário. */
@SpringBootTest(properties = {"app.jwt-secret=segredo-de-teste-com-mais-de-32-bytes!!", "app.allowed-emails=*"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ApiIT {

    @Autowired
    MockMvc mvc;

    /** Ids fixos das categorias padrão criadas pela migração V2. */
    static final Map<String, String> CAT = Map.of(
            "COMIDA", "00000000-0000-0000-0000-000000000101",
            "TRANSPORTE", "00000000-0000-0000-0000-000000000102",
            "LAZER", "00000000-0000-0000-0000-000000000103",
            "SAUDE", "00000000-0000-0000-0000-000000000105",
            "CONTAS", "00000000-0000-0000-0000-000000000107",
            "FREELANCE", "00000000-0000-0000-0000-000000000201");

    private String register() throws Exception {
        var email = "u" + UUID.randomUUID() + "@mail.com";
        var body = mvc.perform(signup("""
                        {"name":"Pedro","email":"%s","password":"senha1234"}""".formatted(email)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    /** Cada cadastro sai de um IP diferente: o limite por IP do cadastro não interfere nos outros testes. */
    private static MockHttpServletRequestBuilder signup(String body) {
        var ip = "10.%d.%d.%d"
                .formatted(
                        ThreadLocalRandom.current().nextInt(256),
                        ThreadLocalRandom.current().nextInt(256),
                        ThreadLocalRandom.current().nextInt(256));
        return json(post("/api/auth/register"), body).header("X-Forwarded-For", ip);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder req, String body) {
        return req.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder req, String token) {
        return req.header("Authorization", "Bearer " + token);
    }

    private String createTx(String token, String type, String category, String amount, String date) throws Exception {
        var body = mvc.perform(auth(
                        json(post("/api/transactions"), """
                        {"type":"%s","categoryId":"%s","description":"Teste","amount":%s,"date":"%s"}""".formatted(
                                        type, CAT.getOrDefault(category, category), amount, date)),
                        token))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    @DisplayName("OPS-01: ping responde 200 sem token")
    void ops01_pingSemToken() throws Exception {
        mvc.perform(get("/api/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    @DisplayName("AUTH-01: cadastro devolve token que abre /api/me")
    void auth01_cadastroDevolveToken() throws Exception {
        var token = register();
        mvc.perform(auth(get("/api/me"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Pedro"))
                .andExpect(jsonPath("$.salary").value(0));
    }

    @Test
    @DisplayName("AUTH-01: cadastro com senha curta responde 400 com erro no campo")
    void auth01_senhaCurta() throws Exception {
        mvc.perform(signup("""
                        {"name":"Pedro","email":"curta@mail.com","password":"123"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    @DisplayName("AUTH-02: e-mail duplicado responde 409")
    void auth02_emailDuplicado() throws Exception {
        var body = """
                {"name":"Pedro","email":"dup-%s@mail.com","password":"senha1234"}""".formatted(UUID.randomUUID());
        mvc.perform(signup(body)).andExpect(status().isCreated());
        mvc.perform(signup(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("E-mail já cadastrado"));
    }

    @Test
    @DisplayName("AUTH-03: login com senha errada responde 401")
    void auth03_loginSenhaErrada() throws Exception {
        var email = "login-" + UUID.randomUUID() + "@mail.com";
        mvc.perform(signup("""
                        {"name":"Pedro","email":"%s","password":"senha1234"}""".formatted(email))).andExpect(status().isCreated());
        mvc.perform(json(post("/api/auth/login"), """
                        {"email":"%s","password":"senha1234"}""".formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString());
        mvc.perform(json(post("/api/auth/login"), """
                        {"email":"%s","password":"errada123"}""".formatted(email)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
    }

    @Test
    @DisplayName("AUTH-04: rota protegida sem token ou com token inválido responde 401")
    void auth04_semToken() throws Exception {
        mvc.perform(get("/api/transactions").param("month", "2026-12")).andExpect(status().isUnauthorized());
        mvc.perform(auth(get("/api/summary").param("month", "2026-12"), "abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("SAL-01: salário salvo aparece no perfil e no resumo")
    void sal01_salvaSalario() throws Exception {
        var token = register();
        mvc.perform(auth(json(put("/api/me/salary"), "{\"salary\":4500.50}"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salary").value(4500.50));
        mvc.perform(auth(get("/api/summary").param("month", "2027-03"), token))
                .andExpect(jsonPath("$.salary").value(4500.50))
                .andExpect(jsonPath("$.totalIncome").value(4500.50));
    }

    @Test
    @DisplayName("SAL-02: salário negativo responde 400")
    void sal02_salarioNegativo() throws Exception {
        var token = register();
        mvc.perform(auth(json(put("/api/me/salary"), "{\"salary\":-1}"), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.salary").value("O salário não pode ser negativo"));
        mvc.perform(auth(json(put("/api/me/salary"), "{\"salary\":null}"), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.salary").value("Informe o salário"));
    }

    @Test
    @DisplayName("TRX-01: gasto criado aparece na lista do mês")
    void trx01_gastoNaLista() throws Exception {
        var token = register();
        createTx(token, "EXPENSE", "COMIDA", "35.90", "2026-12-05");
        mvc.perform(auth(get("/api/transactions").param("month", "2026-12"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].categoryId").value(CAT.get("COMIDA")))
                .andExpect(jsonPath("$[0].categoryName").value("Comida"))
                .andExpect(jsonPath("$[0].categoryColor").value("#f97316"))
                .andExpect(jsonPath("$[0].amount").value(35.90));
    }

    @Test
    @DisplayName("TRX-02: entrada extra é salva")
    void trx02_entradaExtra() throws Exception {
        var token = register();
        createTx(token, "INCOME", "FREELANCE", "800", "2026-12-01");
        mvc.perform(auth(get("/api/transactions").param("month", "2026-12"), token))
                .andExpect(jsonPath("$[0].type").value("INCOME"));
    }

    @Test
    @DisplayName("TRX-03: valor zero, descrição vazia e categoria trocada respondem 400")
    void trx03_validacoes() throws Exception {
        var token = register();
        mvc.perform(auth(json(post("/api/transactions"), """
                        {"type":"EXPENSE","categoryId":"00000000-0000-0000-0000-000000000101","description":"","amount":0,"date":"2026-12-01"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").value("O valor precisa ser maior que zero"))
                .andExpect(jsonPath("$.errors.description").exists());
        mvc.perform(auth(json(post("/api/transactions"), """
                        {"type":"EXPENSE","categoryId":"00000000-0000-0000-0000-000000000201","description":"x","amount":1,"date":"2026-12-01"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.categoryId").exists());
        mvc.perform(auth(get("/api/transactions").param("month", "dezembro"), token))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TRX-04: lista só o mês pedido, do mais recente ao mais antigo")
    void trx04_ordemEFiltroDoMes() throws Exception {
        var token = register();
        createTx(token, "EXPENSE", "LAZER", "10", "2026-12-02");
        createTx(token, "EXPENSE", "LAZER", "20", "2026-12-20");
        createTx(token, "EXPENSE", "LAZER", "30", "2026-11-30");
        mvc.perform(auth(get("/api/transactions").param("month", "2026-12"), token))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].date").value("2026-12-20"))
                .andExpect(jsonPath("$[1].date").value("2026-12-02"));
        mvc.perform(auth(get("/api/transactions").param("month", "2027-01"), token))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("TRX-05: excluir remove o lançamento")
    void trx05_exclui() throws Exception {
        var token = register();
        var id = createTx(token, "EXPENSE", "CONTAS", "99", "2026-12-10");
        mvc.perform(auth(delete("/api/transactions/" + id), token)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/transactions").param("month", "2026-12"), token))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("AUTH-05: um usuário não vê nem exclui lançamentos de outro")
    void auth05_isolamentoEntreUsuarios() throws Exception {
        var ana = register();
        var bia = register();
        var id = createTx(ana, "EXPENSE", "SAUDE", "50", "2026-12-10");
        mvc.perform(auth(get("/api/transactions").param("month", "2026-12"), bia))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(auth(delete("/api/transactions/" + id), bia)).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/transactions").param("month", "2026-12"), ana))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("SUM-01: resumo soma salário, entradas e gastos do mês")
    void sum01_resumo() throws Exception {
        var token = register();
        mvc.perform(auth(json(put("/api/me/salary"), "{\"salary\":3000}"), token));
        createTx(token, "INCOME", "FREELANCE", "500", "2026-12-03");
        createTx(token, "EXPENSE", "COMIDA", "300", "2026-12-04");
        createTx(token, "EXPENSE", "TRANSPORTE", "100", "2026-12-05");
        mvc.perform(auth(get("/api/summary").param("month", "2026-12"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(3500))
                .andExpect(jsonPath("$.totalExpenses").value(400))
                .andExpect(jsonPath("$.balance").value(3100))
                .andExpect(jsonPath("$.byCategory", hasSize(2)))
                .andExpect(jsonPath("$.byCategory[0].name").value("Comida"))
                .andExpect(jsonPath("$.byCategory[0].percent").value(75.0));
    }

    private String createCategory(String token, String type, String name, String color) throws Exception {
        var body = mvc.perform(auth(json(post("/api/categories"), """
                        {"type":"%s","name":"%s","color":"%s"}""".formatted(type, name, color)), token))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    @DisplayName("CAT-01: categoria criada aparece na lista e aceita lançamentos")
    void cat01_criaEUsaCategoria() throws Exception {
        var token = register();
        var pet = createCategory(token, "EXPENSE", "Pet", "#FF8800");
        mvc.perform(auth(get("/api/categories"), token))
                .andExpect(jsonPath("$[?(@.id == '%s')].color".formatted(pet)).value("#ff8800"))
                .andExpect(jsonPath("$[?(@.id == '%s')].custom".formatted(pet)).value(true));
        createTx(token, "EXPENSE", pet, "80", "2026-12-07");
        mvc.perform(auth(get("/api/transactions").param("month", "2026-12"), token))
                .andExpect(jsonPath("$[0].categoryName").value("Pet"));
    }

    @Test
    @DisplayName("CAT-02: nome repetido, inclusive de categoria padrão, responde 400")
    void cat02_nomeRepetido() throws Exception {
        var token = register();
        mvc.perform(auth(json(post("/api/categories"), """
                        {"type":"EXPENSE","name":"comida","color":"#000000"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("Já existe uma categoria com esse nome"));
        createCategory(token, "EXPENSE", "Pet", "#000000");
        mvc.perform(auth(json(post("/api/categories"), """
                        {"type":"EXPENSE","name":"PET","color":"#111111"}"""), token)).andExpect(status().isBadRequest());
        // Mesmo nome em outro tipo é permitido.
        createCategory(token, "INCOME", "Pet", "#222222");
    }

    @Test
    @DisplayName("CAT-03: nome vazio, nome longo e cor inválida respondem 400")
    void cat03_validacoes() throws Exception {
        var token = register();
        mvc.perform(auth(json(post("/api/categories"), """
                        {"type":"EXPENSE","name":"","color":"vermelho"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.color").value("Cor inválida, use o formato #rrggbb"));
        mvc.perform(auth(json(post("/api/categories"), """
                        {"type":"EXPENSE","name":"%s","color":"#000000"}""".formatted("x".repeat(41))), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("Use no máximo 40 caracteres"));
    }

    @Test
    @DisplayName("CAT-04: categoria de outro usuário não aparece nem pode ser usada")
    void cat04_isolamento() throws Exception {
        var ana = register();
        var bia = register();
        var pet = createCategory(ana, "EXPENSE", "Pet", "#ff8800");
        mvc.perform(auth(get("/api/categories"), bia))
                .andExpect(jsonPath("$[?(@.id == '%s')]".formatted(pet), hasSize(0)));
        mvc.perform(auth(json(post("/api/transactions"), """
                        {"type":"EXPENSE","categoryId":"%s","description":"x","amount":1,"date":"2026-12-01"}""".formatted(pet)), bia))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.categoryId").value("Categoria inválida"));
    }

    @Test
    @DisplayName("CAT-05: resumo traz a cor de cada categoria")
    void cat05_corNoResumo() throws Exception {
        var token = register();
        var pet = createCategory(token, "EXPENSE", "Pet", "#ff8800");
        createTx(token, "EXPENSE", pet, "300", "2026-12-04");
        createTx(token, "EXPENSE", "COMIDA", "100", "2026-12-05");
        mvc.perform(auth(get("/api/summary").param("month", "2026-12"), token))
                .andExpect(jsonPath("$.byCategory[0].name").value("Pet"))
                .andExpect(jsonPath("$.byCategory[0].color").value("#ff8800"))
                .andExpect(jsonPath("$.byCategory[1].color").value("#f97316"));
    }

    @Test
    @DisplayName("CAT-06: lista traz as 14 padrão primeiro e depois as do usuário")
    void cat06_ordemDaLista() throws Exception {
        var token = register();
        createCategory(token, "EXPENSE", "Academia", "#123456");
        mvc.perform(auth(get("/api/categories"), token))
                .andExpect(jsonPath("$", hasSize(15)))
                .andExpect(jsonPath("$[0].custom").value(false))
                .andExpect(jsonPath("$[13].custom").value(false))
                .andExpect(jsonPath("$[14].name").value("Academia"))
                .andExpect(jsonPath("$[14].custom").value(true));
    }

    @Test
    @DisplayName("CAT-09: editar categoria muda nome e cor na lista, nos lançamentos e no resumo")
    void cat09_editaCategoria() throws Exception {
        var token = register();
        var pet = createCategory(token, "EXPENSE", "Pet", "#ff8800");
        createTx(token, "EXPENSE", pet, "80", "2026-12-07");
        mvc.perform(auth(json(put("/api/categories/" + pet), """
                        {"name":"Cachorro","color":"#00AA00"}"""), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cachorro"))
                .andExpect(jsonPath("$.color").value("#00aa00"))
                .andExpect(jsonPath("$.type").value("EXPENSE"));
        mvc.perform(auth(get("/api/transactions").param("month", "2026-12"), token))
                .andExpect(jsonPath("$[0].categoryName").value("Cachorro"))
                .andExpect(jsonPath("$[0].categoryColor").value("#00aa00"));
        mvc.perform(auth(get("/api/summary").param("month", "2026-12"), token))
                .andExpect(jsonPath("$.byCategory[0].name").value("Cachorro"));
    }

    @Test
    @DisplayName("CAT-10: renomear para nome existente responde 400; manter o próprio nome é permitido")
    void cat10_nomeRepetidoAoEditar() throws Exception {
        var token = register();
        var pet = createCategory(token, "EXPENSE", "Pet", "#ff8800");
        mvc.perform(auth(json(put("/api/categories/" + pet), """
                        {"name":"COMIDA","color":"#ff8800"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("Já existe uma categoria com esse nome"));
        mvc.perform(auth(json(put("/api/categories/" + pet), """
                        {"name":"pet","color":"#123456"}"""), token)).andExpect(status().isOk());
        mvc.perform(auth(json(put("/api/categories/" + pet), """
                        {"name":"","color":"azul"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.color").exists());
    }

    @Test
    @DisplayName("CAT-11: excluir categoria move os lançamentos para Outros e some da lista")
    void cat11_excluiCategoria() throws Exception {
        var token = register();
        var pet = createCategory(token, "EXPENSE", "Pet", "#ff8800");
        createTx(token, "EXPENSE", pet, "80", "2026-12-07");
        mvc.perform(auth(delete("/api/categories/" + pet), token)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/categories"), token))
                .andExpect(jsonPath("$[?(@.id == '%s')]".formatted(pet), hasSize(0)));
        mvc.perform(auth(get("/api/transactions").param("month", "2026-12"), token))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].categoryId").value("00000000-0000-0000-0000-000000000109"))
                .andExpect(jsonPath("$[0].categoryName").value("Outros"));
    }

    @Test
    @DisplayName("CAT-12: categoria padrão ou de outro usuário responde 404 ao editar ou excluir")
    void cat12_naoAlteraAlheiaNemPadrao() throws Exception {
        var ana = register();
        var bia = register();
        var pet = createCategory(ana, "EXPENSE", "Pet", "#ff8800");
        var body = """
                {"name":"Roubada","color":"#000000"}""";
        mvc.perform(auth(json(put("/api/categories/" + pet), body), bia)).andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/categories/" + pet), bia)).andExpect(status().isNotFound());
        mvc.perform(auth(json(put("/api/categories/" + CAT.get("COMIDA")), body), ana))
                .andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/categories/" + CAT.get("COMIDA")), ana)).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/categories"), ana))
                .andExpect(jsonPath("$[?(@.id == '%s')].name".formatted(pet)).value("Pet"));
    }

    private static String txBody(String type, String category, String description, String amount, String date) {
        return """
                {"type":"%s","categoryId":"%s","description":"%s","amount":%s,"date":"%s"}""".formatted(type, CAT.getOrDefault(category, category), description, amount, date);
    }

    @Test
    @DisplayName("TRX-08: editar lançamento atualiza a lista e o resumo")
    void trx08_editaLancamento() throws Exception {
        var token = register();
        var id = createTx(token, "EXPENSE", "COMIDA", "100", "2026-12-10");
        mvc.perform(auth(
                        json(
                                put("/api/transactions/" + id),
                                txBody("EXPENSE", "LAZER", "Cinema", "45.5", "2026-12-12")),
                        token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Cinema"))
                .andExpect(jsonPath("$.amount").value(45.5))
                .andExpect(jsonPath("$.date").value("2026-12-12"))
                .andExpect(jsonPath("$.categoryName").value("Lazer"));
        mvc.perform(auth(get("/api/summary").param("month", "2026-12"), token))
                .andExpect(jsonPath("$.totalExpenses").value(45.5))
                .andExpect(jsonPath("$.byCategory[0].name").value("Lazer"));
    }

    @Test
    @DisplayName("TRX-09: edição inválida responde 400 com erro no campo")
    void trx09_edicaoInvalida() throws Exception {
        var token = register();
        var id = createTx(token, "EXPENSE", "COMIDA", "100", "2026-12-10");
        mvc.perform(auth(
                        json(put("/api/transactions/" + id), txBody("EXPENSE", "COMIDA", "", "0", "2026-12-10")),
                        token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists())
                .andExpect(jsonPath("$.errors.description").exists());
        mvc.perform(auth(
                        json(put("/api/transactions/" + id), txBody("EXPENSE", "FREELANCE", "X", "1", "2026-12-10")),
                        token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.categoryId").exists());
    }

    @Test
    @DisplayName("TRX-10: editar lançamento de outro usuário responde 404")
    void trx10_naoEditaAlheio() throws Exception {
        var ana = register();
        var bia = register();
        var id = createTx(ana, "EXPENSE", "COMIDA", "100", "2026-12-10");
        mvc.perform(auth(
                        json(put("/api/transactions/" + id), txBody("EXPENSE", "COMIDA", "X", "1", "2026-12-10")), bia))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("SEC-01: sexta senha errada do mesmo IP em 1 minuto responde 429")
    void sec01_limiteDeTentativas() throws Exception {
        var email = "limite-" + UUID.randomUUID() + "@mail.com";
        mvc.perform(signup("""
                        {"name":"Ana","email":"%s","password":"senha1234"}""".formatted(email))).andExpect(status().isCreated());
        var wrong = """
                {"email":"%s","password":"errada123"}""".formatted(email);
        for (int i = 0; i < 5; i++) {
            mvc.perform(json(post("/api/auth/login"), wrong).header("X-Forwarded-For", "9.9.9.9, 203.0.113.7"))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(json(post("/api/auth/login"), wrong).header("X-Forwarded-For", "203.0.113.7"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.detail").value("Muitas tentativas de login. Tente de novo em 1 minuto."));
        // Trocar o primeiro valor do cabeçalho não escapa do limite.
        mvc.perform(json(post("/api/auth/login"), wrong).header("X-Forwarded-For", "1.2.3.4, 203.0.113.7"))
                .andExpect(status().isTooManyRequests());
        // Outro IP segue normal.
        mvc.perform(json(post("/api/auth/login"), """
                        {"email":"%s","password":"senha1234"}""".formatted(email)).header("X-Forwarded-For", "203.0.113.8"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("SEC-05: sexto cadastro do mesmo IP em 1 hora responde 429")
    void sec05_limiteDeCadastro() throws Exception {
        var ip = "198.51.100." + ThreadLocalRandom.current().nextInt(1, 255);
        for (int i = 0; i < 5; i++) {
            mvc.perform(json(post("/api/auth/register"), """
                            {"name":"Ana","email":"lote-%s@mail.com","password":"senha1234"}""".formatted(UUID.randomUUID()))
                            .header("X-Forwarded-For", ip))
                    .andExpect(status().isCreated());
        }
        mvc.perform(json(post("/api/auth/register"), """
                        {"name":"Ana","email":"lote-%s@mail.com","password":"senha1234"}""".formatted(UUID.randomUUID()))
                        .header("X-Forwarded-For", ip))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.detail").value("Muitas tentativas de cadastro. Tente de novo em 1 hora."));
    }

    @Test
    @DisplayName("SEC-04: sair invalida todos os tokens já emitidos do usuário")
    void sec04_sairRevogaTokens() throws Exception {
        var email = "sair-" + UUID.randomUUID() + "@mail.com";
        var body = mvc.perform(signup("""
                        {"name":"Ana","email":"%s","password":"senha1234"}""".formatted(email)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String first = JsonPath.read(body, "$.token");
        String second = JsonPath.read(
                mvc.perform(json(post("/api/auth/login"), """
                                {"email":"%s","password":"senha1234"}""".formatted(email)))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.token");

        mvc.perform(auth(post("/api/me/logout"), first)).andExpect(status().isNoContent());

        mvc.perform(auth(get("/api/me"), first)).andExpect(status().isUnauthorized());
        mvc.perform(auth(get("/api/me"), second)).andExpect(status().isUnauthorized());
        // Login novo depois de sair volta a funcionar.
        String third = JsonPath.read(
                mvc.perform(json(post("/api/auth/login"), """
                                {"email":"%s","password":"senha1234"}""".formatted(email)))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.token");
        mvc.perform(auth(get("/api/me"), third)).andExpect(status().isOk());
    }
}
