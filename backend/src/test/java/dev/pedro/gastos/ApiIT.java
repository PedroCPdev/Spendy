package dev.pedro.gastos;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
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
@SpringBootTest(properties = "app.jwt-secret=segredo-de-teste-com-mais-de-32-bytes!!")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ApiIT {

    @Autowired
    MockMvc mvc;

    private String register() throws Exception {
        var email = "u" + UUID.randomUUID() + "@mail.com";
        var body = mvc.perform(json(post("/api/auth/register"), """
                        {"name":"Pedro","email":"%s","password":"senha1234"}""".formatted(email)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder req, String body) {
        return req.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder req, String token) {
        return req.header("Authorization", "Bearer " + token);
    }

    private String createTx(String token, String type, String category, String amount, String date) throws Exception {
        var body = mvc.perform(
                        auth(json(post("/api/transactions"), """
                        {"type":"%s","category":"%s","description":"Teste","amount":%s,"date":"%s"}""".formatted(type, category, amount, date)), token))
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
        mvc.perform(json(post("/api/auth/register"), """
                        {"name":"Pedro","email":"curta@mail.com","password":"123"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    @DisplayName("AUTH-02: e-mail duplicado responde 409")
    void auth02_emailDuplicado() throws Exception {
        var body = """
                {"name":"Pedro","email":"dup-%s@mail.com","password":"senha1234"}""".formatted(UUID.randomUUID());
        mvc.perform(json(post("/api/auth/register"), body)).andExpect(status().isCreated());
        mvc.perform(json(post("/api/auth/register"), body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("E-mail já cadastrado"));
    }

    @Test
    @DisplayName("AUTH-03: login com senha errada responde 401")
    void auth03_loginSenhaErrada() throws Exception {
        var email = "login-" + UUID.randomUUID() + "@mail.com";
        mvc.perform(json(post("/api/auth/register"), """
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
                .andExpect(jsonPath("$[0].category").value("COMIDA"))
                .andExpect(jsonPath("$[0].categoryLabel").value("Comida"))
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
                        {"type":"EXPENSE","category":"COMIDA","description":"","amount":0,"date":"2026-12-01"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").value("O valor precisa ser maior que zero"))
                .andExpect(jsonPath("$.errors.description").exists());
        mvc.perform(auth(json(post("/api/transactions"), """
                        {"type":"EXPENSE","category":"FREELANCE","description":"x","amount":1,"date":"2026-12-01"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.category").exists());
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
                .andExpect(jsonPath("$.byCategory[0].category").value("COMIDA"))
                .andExpect(jsonPath("$.byCategory[0].percent").value(75.0));
    }
}
