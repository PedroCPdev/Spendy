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

/** Guardado de ponta a ponta contra Postgres real. */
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

    @Test
    @DisplayName("GUA-01: guardado salvo volta com taxa, mês de início e sem movimentos")
    void gua01_salvaELe() throws Exception {
        var token = register();
        mvc.perform(auth(json(put("/api/savings"), """
                        {"amount":2000.50,"option":"TESOURO_SELIC"}"""), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.annualRate").value(13.50));
        mvc.perform(auth(get("/api/savings"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(2000.50))
                .andExpect(jsonPath("$.option").value("TESOURO_SELIC"))
                .andExpect(jsonPath("$.startMonth").value(thisMonth()))
                .andExpect(jsonPath("$.movements", hasSize(0)));
        mvc.perform(auth(json(put("/api/savings"), """
                        {"amount":100,"option":"CUSTOM","customRate":12.5}"""), token))
                .andExpect(jsonPath("$.annualRate").value(12.5));
    }

    @Test
    @DisplayName("GUA-02: valores inválidos respondem 400 com o erro no campo")
    void gua02_validacoes() throws Exception {
        var token = register();
        mvc.perform(auth(json(put("/api/savings"), """
                        {"amount":-1,"option":"NUBANK_CAIXINHA"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").value("O valor não pode ser negativo"));
        mvc.perform(auth(json(post("/api/savings/movements"), """
                        {"type":"DEPOSIT","amount":0,"date":"2026-12-19"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").value("O valor deve ser maior que zero"));
        mvc.perform(auth(json(post("/api/savings/movements"), """
                        {"type":"DEPOSIT","amount":10}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.date").value("Informe a data"));
        mvc.perform(auth(json(put("/api/savings"), """
                        {"amount":10,"option":"BITCOIN"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.option").value("Investimento desconhecido"));
        mvc.perform(auth(json(put("/api/savings"), """
                        {"amount":10,"option":"CUSTOM"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customRate").value("Informe a taxa ao ano"));
        mvc.perform(auth(json(put("/api/savings"), """
                        {"amount":10,"option":"CUSTOM","customRate":150}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customRate").value("A taxa deve ser de até 100% ao ano"));
    }

    @Test
    @DisplayName("GUA-03: quem nunca salvou recebe zero na Caixinha Nubank")
    void gua03_padrao() throws Exception {
        mvc.perform(auth(get("/api/savings"), register()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(0))
                .andExpect(jsonPath("$.option").value("NUBANK_CAIXINHA"))
                .andExpect(jsonPath("$.annualRate").value(13.30))
                .andExpect(jsonPath("$.startMonth").value(thisMonth()));
    }

    @Test
    @DisplayName("GUA-04: cada usuário vê só o próprio guardado")
    void gua04_isolamento() throws Exception {
        var a = register();
        var b = register();
        mvc.perform(auth(json(put("/api/savings"), """
                        {"amount":9999,"option":"POUPANCA"}"""), a)).andExpect(status().isOk());
        mvc.perform(auth(get("/api/savings"), b))
                .andExpect(jsonPath("$.amount").value(0))
                .andExpect(jsonPath("$.option").value("NUBANK_CAIXINHA"));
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

    private String addMovement(String token, String type, String amount, String date) throws Exception {
        var body = mvc.perform(auth(json(post("/api/savings/movements"), """
                        {"type":"%s","amount":%s,"date":"%s"}""".formatted(type, amount, date)), token))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    @DisplayName("GUA-11: aportes e resgates voltam do mais recente ao mais antigo")
    void gua11_listaMovimentos() throws Exception {
        var token = register();
        addMovement(token, "DEPOSIT", "500", "2026-11-10");
        addMovement(token, "WITHDRAWAL", "120.50", "2026-12-02");
        mvc.perform(auth(get("/api/savings"), token))
                .andExpect(jsonPath("$.movements", hasSize(2)))
                .andExpect(jsonPath("$.movements[0].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$.movements[0].amount").value(120.50))
                .andExpect(jsonPath("$.movements[1].date").value("2026-11-10"));
    }

    @Test
    @DisplayName("GUA-12: movimento excluído some; o de outro usuário responde 404")
    void gua12_exclui() throws Exception {
        var token = register();
        var id = addMovement(token, "DEPOSIT", "500", "2026-12-10");
        mvc.perform(auth(delete("/api/savings/movements/" + id), register())).andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/savings/movements/" + id), token)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/savings"), token)).andExpect(jsonPath("$.movements", hasSize(0)));
    }

    @Test
    @DisplayName("GUA-13: resumo traz o guardado do mês e desconta do saldo")
    void gua13_resumo() throws Exception {
        var token = register();
        mvc.perform(auth(json(put("/api/me/salary"), "{\"salary\":3000}"), token))
                .andExpect(status().isOk());
        addMovement(token, "DEPOSIT", "500", "2026-12-10");
        addMovement(token, "WITHDRAWAL", "100", "2026-12-20");
        addMovement(token, "DEPOSIT", "999", "2027-01-05");
        mvc.perform(auth(get("/api/summary").param("month", "2026-12"), token))
                .andExpect(jsonPath("$.saved").value(400))
                .andExpect(jsonPath("$.balance").value(2600));
    }
}
