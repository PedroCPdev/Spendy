package dev.pedro.gastos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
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

/** Lançamentos recorrentes pelo HTTP contra Postgres real. Cada teste cria o próprio usuário. */
@SpringBootTest(properties = {"app.jwt-secret=segredo-de-teste-com-mais-de-32-bytes!!", "app.allowed-emails=*"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RecurrenceIT {

    static final String CONTAS = "00000000-0000-0000-0000-000000000107";
    static final String FREELANCE = "00000000-0000-0000-0000-000000000201";

    @Autowired
    MockMvc mvc;

    private String register() throws Exception {
        var ip = "10.%d.%d.%d"
                .formatted(
                        ThreadLocalRandom.current().nextInt(256),
                        ThreadLocalRandom.current().nextInt(256),
                        ThreadLocalRandom.current().nextInt(256));
        var body = mvc.perform(json(post("/api/auth/register"), """
                        {"name":"Pedro","email":"r%s@mail.com","password":"senha1234"}""".formatted(UUID.randomUUID()))
                        .header("X-Forwarded-For", ip))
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

    private static String body(String type, String category, String amount, String date, boolean recurring) {
        return """
                {"type":"%s","categoryId":"%s","description":"Aluguel","amount":%s,"date":"%s","recurring":%s}""".formatted(type, category, amount, date, recurring);
    }

    private String create(String token, String type, String category, String amount, String date, boolean recurring)
            throws Exception {
        var response = mvc.perform(
                        auth(json(post("/api/transactions"), body(type, category, amount, date, recurring)), token))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private String rent(String token, String date) throws Exception {
        return create(token, "EXPENSE", CONTAS, "1000.00", date, true);
    }

    private String list(String token, String month) throws Exception {
        return mvc.perform(auth(get("/api/transactions").param("month", month), token))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    /** Id da única ocorrência do mês. */
    private String onlyId(String token, String month) throws Exception {
        List<String> ids = JsonPath.read(list(token, month), "$[*].id");
        assertThat(ids).hasSize(1);
        return ids.get(0);
    }

    private MockHttpServletRequestBuilder edit(String id, String amount, String date, boolean recurring) {
        return json(put("/api/transactions/" + id), body("EXPENSE", CONTAS, amount, date, recurring));
    }

    @Test
    @DisplayName("REC-01: criar gasto e entrada recorrentes responde recurring true")
    void rec01_criaRecorrente() throws Exception {
        var token = register();
        mvc.perform(auth(
                        json(post("/api/transactions"), body("EXPENSE", CONTAS, "1000.00", "2026-12-05", true)), token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recurring").value(true));
        mvc.perform(auth(
                        json(post("/api/transactions"), body("INCOME", FREELANCE, "300.00", "2026-12-05", true)),
                        token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recurring").value(true));
    }

    @Test
    @DisplayName("REC-02: gasto e entrada recorrentes aparecem nos meses seguintes")
    void rec02_apareceNosMesesSeguintes() throws Exception {
        var token = register();
        rent(token, "2026-12-05");
        create(token, "INCOME", FREELANCE, "300.00", "2026-12-07", true);

        for (var month : List.of("2027-01", "2027-02")) {
            mvc.perform(auth(get("/api/transactions").param("month", month), token))
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[0].date").value(month + "-07"))
                    .andExpect(jsonPath("$[0].type").value("INCOME"))
                    .andExpect(jsonPath("$[0].amount").value(300.0))
                    .andExpect(jsonPath("$[0].recurring").value(true))
                    .andExpect(jsonPath("$[1].date").value(month + "-05"))
                    .andExpect(jsonPath("$[1].description").value("Aluguel"))
                    .andExpect(jsonPath("$[1].categoryId").value(CONTAS))
                    .andExpect(jsonPath("$[1].recurring").value(true));
        }
    }

    @Test
    @DisplayName("REC-03: dia 31 vira 28 em fevereiro e volta a 31 em março")
    void rec03_dia31() throws Exception {
        var token = register();
        rent(token, "2027-01-31");

        mvc.perform(auth(get("/api/transactions").param("month", "2027-02"), token))
                .andExpect(jsonPath("$[0].date").value("2027-02-28"));
        mvc.perform(auth(get("/api/transactions").param("month", "2027-03"), token))
                .andExpect(jsonPath("$[0].date").value("2027-03-31"));
    }

    @Test
    @DisplayName("REC-04: resumo do mês seguinte soma as ocorrências")
    void rec04_resumoSoma() throws Exception {
        var token = register();
        rent(token, "2026-12-05");
        create(token, "INCOME", FREELANCE, "300.00", "2026-12-07", true);

        mvc.perform(auth(get("/api/summary").param("month", "2027-01"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalExpenses").value(1000.0))
                .andExpect(jsonPath("$.extraIncome").value(300.0))
                .andExpect(jsonPath("$.balance").value(-700.0))
                .andExpect(jsonPath("$.byCategory[0].categoryId").value(CONTAS));
    }

    @Test
    @DisplayName("REC-05: lista e resumo ao mesmo tempo não duplicam a ocorrência")
    void rec05_semDuplicar() throws Exception {
        var token = register();
        rent(token, "2026-12-05");

        try (var pool = Executors.newFixedThreadPool(4)) {
            List<Callable<Integer>> calls = List.of(
                    () -> mvc.perform(auth(get("/api/transactions").param("month", "2027-03"), token))
                            .andReturn()
                            .getResponse()
                            .getStatus(),
                    () -> mvc.perform(auth(get("/api/summary").param("month", "2027-03"), token))
                            .andReturn()
                            .getResponse()
                            .getStatus(),
                    () -> mvc.perform(auth(get("/api/transactions").param("month", "2027-03"), token))
                            .andReturn()
                            .getResponse()
                            .getStatus(),
                    () -> mvc.perform(auth(get("/api/summary").param("month", "2027-03"), token))
                            .andReturn()
                            .getResponse()
                            .getStatus());
            for (var result : pool.invokeAll(calls)) {
                assertThat(result.get()).isEqualTo(200);
            }
        }

        for (var month : List.of("2027-01", "2027-02", "2027-03")) {
            mvc.perform(auth(get("/api/transactions").param("month", month), token))
                    .andExpect(jsonPath("$", hasSize(1)));
        }
    }

    @Test
    @DisplayName("REC-16: mês além de 24 meses à frente não ganha ocorrência")
    void rec16_limite() throws Exception {
        var token = register();
        var now = YearMonth.now(ZoneId.of("America/Sao_Paulo"));
        rent(token, now.atDay(5).toString());

        mvc.perform(auth(
                        get("/api/transactions")
                                .param("month", now.plusMonths(30).toString()),
                        token))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(auth(
                        get("/api/transactions")
                                .param("month", now.plusMonths(24).toString()),
                        token))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("REC-06: editar fevereiro muda fevereiro e março, janeiro fica")
    void rec06_editaDaquiPraFrente() throws Exception {
        var token = register();
        rent(token, "2026-12-05");
        list(token, "2027-03");
        var feb = onlyId(token, "2027-02");

        mvc.perform(auth(edit(feb, "1500.00", "2027-02-10", true), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recurring").value(true));

        mvc.perform(auth(get("/api/transactions").param("month", "2027-01"), token))
                .andExpect(jsonPath("$[0].amount").value(1000.0))
                .andExpect(jsonPath("$[0].date").value("2027-01-05"));
        mvc.perform(auth(get("/api/transactions").param("month", "2027-03"), token))
                .andExpect(jsonPath("$[0].amount").value(1500.0))
                .andExpect(jsonPath("$[0].date").value("2027-03-10"));
        mvc.perform(auth(get("/api/transactions").param("month", "2027-04"), token))
                .andExpect(jsonPath("$[0].amount").value(1500.0));
    }

    @Test
    @DisplayName("REC-07: desmarcar em janeiro encerra a série e tira os meses seguintes")
    void rec07_desmarcaEncerra() throws Exception {
        var token = register();
        rent(token, "2026-12-05");
        list(token, "2027-02");
        var jan = onlyId(token, "2027-01");

        mvc.perform(auth(edit(jan, "1000.00", "2027-01-05", false), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recurring").value(false));

        mvc.perform(auth(get("/api/transactions").param("month", "2026-12"), token))
                .andExpect(jsonPath("$[0].recurring").value(false));
        mvc.perform(auth(get("/api/transactions").param("month", "2027-01"), token))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].recurring").value(false));
        for (var month : List.of("2027-02", "2027-03")) {
            mvc.perform(auth(get("/api/transactions").param("month", month), token))
                    .andExpect(jsonPath("$", hasSize(0)));
        }
    }

    @Test
    @DisplayName("REC-08: marcar recorrente num lançamento comum repete no mês seguinte")
    void rec08_marcaComum() throws Exception {
        var token = register();
        var id = create(token, "EXPENSE", CONTAS, "80.00", "2026-12-15", false);
        mvc.perform(auth(get("/api/transactions").param("month", "2027-01"), token))
                .andExpect(jsonPath("$", hasSize(0)));

        mvc.perform(auth(edit(id, "80.00", "2026-12-15", true), token))
                .andExpect(jsonPath("$.recurring").value(true));

        mvc.perform(auth(get("/api/transactions").param("month", "2027-01"), token))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].date").value("2027-01-15"));
    }

    @Test
    @DisplayName("REC-09: excluir só janeiro não o recria e fevereiro continua")
    void rec09_excluiSoEsta() throws Exception {
        var token = register();
        rent(token, "2026-12-05");
        var jan = onlyId(token, "2027-01");

        mvc.perform(auth(delete("/api/transactions/" + jan), token)).andExpect(status().isNoContent());

        mvc.perform(auth(get("/api/transactions").param("month", "2027-01"), token))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(auth(get("/api/transactions").param("month", "2027-02"), token))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("REC-10: excluir janeiro e os próximos encerra a série")
    void rec10_excluiSeguintes() throws Exception {
        var token = register();
        rent(token, "2026-12-05");
        list(token, "2027-02");
        var jan = onlyId(token, "2027-01");

        mvc.perform(auth(delete("/api/transactions/" + jan).param("scope", "FOLLOWING"), token))
                .andExpect(status().isNoContent());

        for (var month : List.of("2027-01", "2027-02", "2027-03")) {
            mvc.perform(auth(get("/api/transactions").param("month", month), token))
                    .andExpect(jsonPath("$", hasSize(0)));
        }
        mvc.perform(auth(get("/api/transactions").param("month", "2026-12"), token))
                .andExpect(jsonPath("$[0].recurring").value(false));
    }

    @Test
    @DisplayName("REC-11: ocorrência e série de outro usuário respondem 404 e não aparecem")
    void rec11_isolamento() throws Exception {
        var owner = register();
        var other = register();
        rent(owner, "2026-12-05");
        var jan = onlyId(owner, "2027-01");

        mvc.perform(auth(edit(jan, "1.00", "2027-01-05", true), other)).andExpect(status().isNotFound());
        mvc.perform(auth(edit(jan, "1.00", "2027-01-05", false), other)).andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/transactions/" + jan), other)).andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/transactions/" + jan).param("scope", "FOLLOWING"), other))
                .andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/transactions").param("month", "2027-02"), other))
                .andExpect(jsonPath("$", hasSize(0)));

        mvc.perform(auth(get("/api/transactions").param("month", "2027-01"), owner))
                .andExpect(jsonPath("$[0].amount").value(1000.0));
        mvc.perform(auth(get("/api/transactions").param("month", "2027-02"), owner))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("REC-15: mover ocorrência recorrente para outro mês responde 400 no campo data")
    void rec15_naoMudaDeMes() throws Exception {
        var token = register();
        rent(token, "2026-12-05");
        var jan = onlyId(token, "2027-01");

        mvc.perform(auth(edit(jan, "1000.00", "2027-02-05", true), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.date").value("Para mudar o mês, desmarque Repetir todo mês"));
    }

    @Test
    @DisplayName("REC-17: excluir a categoria da série manda as próximas ocorrências para Outros")
    void rec17_categoriaExcluida() throws Exception {
        var token = register();
        var category = mvc.perform(auth(json(post("/api/categories"), """
                        {"type":"EXPENSE","name":"Academia","color":"#ff8800"}"""), token))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String categoryId = JsonPath.read(category, "$.id");
        create(token, "EXPENSE", categoryId, "120.00", "2026-12-05", true);

        mvc.perform(auth(delete("/api/categories/" + categoryId), token)).andExpect(status().isNoContent());

        mvc.perform(auth(get("/api/transactions").param("month", "2027-01"), token))
                .andExpect(jsonPath("$[0].categoryName").value("Outros"))
                .andExpect(jsonPath("$[0].recurring").value(true));
    }
}
