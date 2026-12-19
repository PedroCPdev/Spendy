package dev.pedro.gastos;

import static org.hamcrest.Matchers.hasSize;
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
    @DisplayName("GUA-01: guardado salvo volta com taxa e mês de início")
    void gua01_salvaELe() throws Exception {
        var token = register();
        mvc.perform(auth(json(put("/api/savings"), """
                        {"amount":5000.50,"monthlyDeposit":300,"option":"TESOURO_SELIC"}"""), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.annualRate").value(13.50));
        mvc.perform(auth(get("/api/savings"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(5000.50))
                .andExpect(jsonPath("$.monthlyDeposit").value(300))
                .andExpect(jsonPath("$.option").value("TESOURO_SELIC"))
                .andExpect(jsonPath("$.startMonth").value(thisMonth()));
        mvc.perform(auth(json(put("/api/savings"), """
                        {"amount":100,"option":"CUSTOM","customRate":12.5}"""), token))
                .andExpect(jsonPath("$.annualRate").value(12.5))
                .andExpect(jsonPath("$.monthlyDeposit").value(0));
    }

    @Test
    @DisplayName("GUA-02: valores inválidos respondem 400 com o erro no campo")
    void gua02_validacoes() throws Exception {
        var token = register();
        mvc.perform(auth(json(put("/api/savings"), """
                        {"amount":-1,"option":"NUBANK_CAIXINHA"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").value("O valor não pode ser negativo"));
        mvc.perform(auth(json(put("/api/savings"), """
                        {"amount":10,"monthlyDeposit":1.234,"option":"NUBANK_CAIXINHA"}"""), token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.monthlyDeposit").value("Use no máximo 2 casas decimais"));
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
}
