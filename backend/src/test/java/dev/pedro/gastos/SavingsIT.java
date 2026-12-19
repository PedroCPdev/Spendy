package dev.pedro.gastos;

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

/** Caixinhas do guardado de ponta a ponta contra Postgres real. */
@SpringBootTest(properties = {"app.jwt-secret=segredo-de-teste-com-mais-de-32-bytes!!", "app.allowed-emails=*"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SavingsIT {

    @Autowired
    MockMvc mvc;

    private String register() throws Exception {
        var ip = "10.%d.%d.%d"
                .formatted(
                        ThreadLocalRandom.current().nextInt(256),
                        ThreadLocalRandom.current().nextInt(256),
                        ThreadLocalRandom.current().nextInt(256));
        var body = mvc.perform(json(post("/api/auth/register"), """
                        {"name":"Pedro","email":"u%s@mail.com","password":"senha1234"}""".formatted(UUID.randomUUID()))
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

    private static String thisMonth() {
        return YearMonth.now(ZoneId.of("America/Sao_Paulo")).toString();
    }

    private String createBox(String token, String body) throws Exception {
        var response = mvc.perform(auth(json(post("/api/savings/boxes"), body), token))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private String addMovement(String token, String boxId, String type, String amount, String date) throws Exception {
        var body = mvc.perform(auth(
                        json(post("/api/savings/boxes/%s/movements".formatted(boxId)), """
                        {"type":"%s","amount":%s,"date":"%s"}""".formatted(
                                        type, amount, date)),
                        token))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    @DisplayName("GUA-01 e GUA-14: caixinha criada volta com nome, taxa, mês de início e sem movimentos")
    void gua14_criaELe() throws Exception {
        var token = register();
        mvc.perform(auth(json(post("/api/savings/boxes"), """
                        {"name":"Reserva","amount":2000.50,"option":"TESOURO_SELIC"}"""), token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isString())
                .andExpect(jsonPath("$.name").value("Reserva"))
                .andExpect(jsonPath("$.annualRate").value(13.50))
                .andExpect(jsonPath("$.startMonth").value(thisMonth()));
        mvc.perform(auth(get("/api/savings/boxes"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].amount").value(2000.50))
                .andExpect(jsonPath("$[0].option").value("TESOURO_SELIC"))
                .andExpect(jsonPath("$[0].movements", hasSize(0)));
    }

    @Test
    @DisplayName("GUA-02 e GUA-15: valores inválidos respondem 400 com o erro no campo")
    void gua02_validacoes() throws Exception {
        var token = register();
        mvc.perform(auth(json(post("/api/savings/boxes"), """
                        {"amount":-1,"option":"NUBANK_CAIXINHA"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").value("O valor não pode ser negativo"));
        mvc.perform(auth(json(post("/api/savings/boxes"), """
                        {"name":"%s","amount":1,"option":"NUBANK_CAIXINHA"}""".formatted("x".repeat(61))), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("Use no máximo 60 caracteres"));
        mvc.perform(auth(json(post("/api/savings/boxes"), """
                        {"amount":10,"option":"BITCOIN"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.option").value("Investimento desconhecido"));
        mvc.perform(auth(json(post("/api/savings/boxes"), """
                        {"amount":10,"option":"CUSTOM"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customRate").value("Informe a taxa ao ano"));
        mvc.perform(auth(json(post("/api/savings/boxes"), """
                        {"amount":10,"option":"CUSTOM","customRate":150}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customRate").value("A taxa deve ser de até 100% ao ano"));
        var box = createBox(token, """
                {"amount":10,"option":"POUPANCA"}""");
        mvc.perform(auth(json(post("/api/savings/boxes/%s/movements".formatted(box)), """
                        {"type":"DEPOSIT","amount":0,"date":"2026-12-19"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").value("O valor deve ser maior que zero"));
        mvc.perform(auth(json(post("/api/savings/boxes/%s/movements".formatted(box)), """
                        {"type":"DEPOSIT","amount":10}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.date").value("Informe a data"));
    }

    @Test
    @DisplayName("GUA-15: editar muda os dados e mantém o mês de início")
    void gua15_edita() throws Exception {
        var token = register();
        var box = createBox(token, """
                {"name":"Turbo","amount":5000,"option":"NUBANK_TURBO"}""");
        mvc.perform(auth(json(put("/api/savings/boxes/" + box), """
                        {"name":"","amount":100,"option":"CUSTOM","customRate":12.5}"""), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").doesNotExist())
                .andExpect(jsonPath("$.amount").value(100))
                .andExpect(jsonPath("$.annualRate").value(12.5))
                .andExpect(jsonPath("$.startMonth").value(thisMonth()));
    }

    @Test
    @DisplayName("GUA-16: lista vazia sem caixinha; com duas, na ordem de criação e saldos separados")
    void gua16_lista() throws Exception {
        var token = register();
        mvc.perform(auth(get("/api/savings/boxes"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        var turbo = createBox(token, """
                {"name":"Turbo","amount":5000,"option":"NUBANK_TURBO"}""");
        var caixinha = createBox(token, """
                {"amount":10000,"option":"NUBANK_CAIXINHA"}""");
        addMovement(token, turbo, "DEPOSIT", "300", "2026-12-10");
        mvc.perform(auth(get("/api/savings/boxes"), token))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(turbo))
                .andExpect(jsonPath("$[0].amount").value(5000))
                .andExpect(jsonPath("$[0].movements", hasSize(1)))
                .andExpect(jsonPath("$[0].movements[0].boxId").value(turbo))
                .andExpect(jsonPath("$[1].id").value(caixinha))
                .andExpect(jsonPath("$[1].amount").value(10000))
                .andExpect(jsonPath("$[1].movements", hasSize(0)));
    }

    @Test
    @DisplayName("GUA-05: lista os investimentos com taxa anual")
    void gua05_opcoes() throws Exception {
        mvc.perform(auth(get("/api/savings/options"), register()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[1].id").value("NUBANK_TURBO"))
                .andExpect(jsonPath("$[1].label").value("Caixinha Turbo Nubank"))
                .andExpect(jsonPath("$[1].annualRate").value(15.30))
                .andExpect(jsonPath("$[6].id").value("CUSTOM"))
                .andExpect(jsonPath("$[6].annualRate").doesNotExist());
    }

    @Test
    @DisplayName("GUA-11: aportes e resgates voltam do mais recente ao mais antigo")
    void gua11_listaMovimentos() throws Exception {
        var token = register();
        var box = createBox(token, """
                {"amount":0,"option":"NUBANK_CAIXINHA"}""");
        addMovement(token, box, "DEPOSIT", "500", "2026-11-10");
        addMovement(token, box, "WITHDRAWAL", "120.50", "2026-12-02");
        mvc.perform(auth(get("/api/savings/boxes"), token))
                .andExpect(jsonPath("$[0].movements", hasSize(2)))
                .andExpect(jsonPath("$[0].movements[0].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$[0].movements[0].amount").value(120.50))
                .andExpect(jsonPath("$[0].movements[1].date").value("2026-11-10"));
    }

    @Test
    @DisplayName("GUA-12: movimento excluído some; o de outro usuário responde 404")
    void gua12_exclui() throws Exception {
        var token = register();
        var box = createBox(token, """
                {"amount":0,"option":"NUBANK_CAIXINHA"}""");
        var id = addMovement(token, box, "DEPOSIT", "500", "2026-12-10");
        mvc.perform(auth(delete("/api/savings/movements/" + id), register())).andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/savings/movements/" + id), token)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/savings/boxes"), token)).andExpect(jsonPath("$[0].movements", hasSize(0)));
    }

    @Test
    @DisplayName("GUA-13 e GUA-18: resumo soma o líquido do mês de todas as caixinhas e desconta do saldo")
    void gua18_resumo() throws Exception {
        var token = register();
        mvc.perform(auth(json(put("/api/me/salary"), "{\"salary\":3000}"), token))
                .andExpect(status().isOk());
        var turbo = createBox(token, """
                {"amount":5000,"option":"NUBANK_TURBO"}""");
        var caixinha = createBox(token, """
                {"amount":10000,"option":"NUBANK_CAIXINHA"}""");
        addMovement(token, turbo, "DEPOSIT", "500", "2026-12-10");
        addMovement(token, caixinha, "WITHDRAWAL", "100", "2026-12-20");
        addMovement(token, caixinha, "DEPOSIT", "999", "2027-01-05");
        mvc.perform(auth(get("/api/summary").param("month", "2026-12"), token))
                .andExpect(jsonPath("$.saved").value(400))
                .andExpect(jsonPath("$.balance").value(2600));
    }

    @Test
    @DisplayName("GUA-17: excluir a caixinha apaga os movimentos e tira do resumo")
    void gua17_excluiCaixinha() throws Exception {
        var token = register();
        var turbo = createBox(token, """
                {"amount":5000,"option":"NUBANK_TURBO"}""");
        var caixinha = createBox(token, """
                {"amount":10000,"option":"NUBANK_CAIXINHA"}""");
        var movement = addMovement(token, turbo, "DEPOSIT", "500", "2026-12-10");
        addMovement(token, caixinha, "DEPOSIT", "200", "2026-12-11");
        mvc.perform(auth(delete("/api/savings/boxes/" + turbo), token)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/savings/boxes"), token))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(caixinha));
        mvc.perform(auth(get("/api/summary").param("month", "2026-12"), token))
                .andExpect(jsonPath("$.saved").value(200));
        mvc.perform(auth(delete("/api/savings/movements/" + movement), token)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GUA-04 e GUA-19: cada usuário vê só as próprias caixinhas e mexer nas de outro responde 404")
    void gua19_isolamento() throws Exception {
        var a = register();
        var b = register();
        var box = createBox(a, """
                {"amount":9999,"option":"POUPANCA"}""");
        mvc.perform(auth(get("/api/savings/boxes"), b)).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(auth(json(put("/api/savings/boxes/" + box), """
                        {"amount":1,"option":"POUPANCA"}"""), b)).andExpect(status().isNotFound());
        mvc.perform(auth(json(post("/api/savings/boxes/%s/movements".formatted(box)), """
                        {"type":"DEPOSIT","amount":10,"date":"2026-12-19"}"""), b))
                .andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/savings/boxes/" + box), b)).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/savings/boxes"), a))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].amount").value(9999))
                .andExpect(jsonPath("$[0].movements", hasSize(0)));
    }
}
