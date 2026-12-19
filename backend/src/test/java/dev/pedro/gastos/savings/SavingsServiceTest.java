package dev.pedro.gastos.savings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.pedro.gastos.shared.FieldValidationException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SavingsServiceTest {

    private final SavingsRepository repository = Mockito.mock(SavingsRepository.class);
    /** 1h de 1º de janeiro em UTC ainda é 31 de dezembro em Brasília. */
    private final Clock clock = Clock.fixed(Instant.parse("2027-01-01T01:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    private final SavingsService service = new SavingsService(repository, clock);
    private final UUID userId = UUID.randomUUID();

    @Test
    @DisplayName("GUA-01: salva valor, aporte e investimento com o mês atual de Brasília")
    void gua01_salvaComMesAtual() {
        when(repository.save(any(Savings.class))).thenAnswer(inv -> inv.getArgument(0));

        var saved = service.update(
                userId, new SavingsRequest(new BigDecimal("1000.00"), new BigDecimal("200"), "NUBANK_TURBO", null));

        assertThat(saved.getAmount()).isEqualByComparingTo("1000");
        assertThat(saved.getMonthlyDeposit()).isEqualByComparingTo("200");
        assertThat(saved.getOption()).isEqualTo(SavingsOption.NUBANK_TURBO);
        assertThat(saved.annualRate()).isEqualByComparingTo("15.30");
        assertThat(saved.getStartMonth()).isEqualTo(YearMonth.of(2026, 12));
    }

    @Test
    @DisplayName("GUA-01: em Outro a taxa é a digitada; fora de Outro a digitada é descartada")
    void gua01_taxaDigitada() {
        when(repository.save(any(Savings.class))).thenAnswer(inv -> inv.getArgument(0));

        var custom = service.update(userId, new SavingsRequest(BigDecimal.TEN, null, "CUSTOM", new BigDecimal("9.5")));
        assertThat(custom.annualRate()).isEqualByComparingTo("9.5");
        assertThat(custom.getMonthlyDeposit()).isEqualByComparingTo("0");

        var fixed = service.update(userId, new SavingsRequest(BigDecimal.TEN, null, "POUPANCA", new BigDecimal("9.5")));
        assertThat(fixed.getCustomRate()).isNull();
        assertThat(fixed.annualRate()).isEqualByComparingTo("8.20");
    }

    @Test
    @DisplayName("GUA-02: investimento desconhecido ou Outro sem taxa viram erro no campo")
    void gua02_validaInvestimento() {
        assertThatThrownBy(() -> service.update(userId, new SavingsRequest(BigDecimal.ONE, null, "BITCOIN", null)))
                .isInstanceOf(FieldValidationException.class)
                .extracting("field")
                .isEqualTo("option");
        assertThatThrownBy(() -> service.update(userId, new SavingsRequest(BigDecimal.ONE, null, "CUSTOM", null)))
                .isInstanceOf(FieldValidationException.class)
                .extracting("field")
                .isEqualTo("customRate");
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("GUA-03: quem nunca salvou recebe zero na Caixinha Nubank a partir do mês atual")
    void gua03_padrao() {
        when(repository.findById(userId)).thenReturn(Optional.empty());

        var empty = service.get(userId);

        assertThat(empty.getAmount()).isEqualByComparingTo("0");
        assertThat(empty.getOption()).isEqualTo(SavingsOption.NUBANK_CAIXINHA);
        assertThat(empty.annualRate()).isEqualByComparingTo("13.30");
        assertThat(empty.getStartMonth()).isEqualTo(YearMonth.of(2026, 12));
    }
}
