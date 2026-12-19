package dev.pedro.gastos.savings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.pedro.gastos.shared.FieldValidationException;
import dev.pedro.gastos.shared.NotFoundException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SavingsServiceTest {

    private final SavingsRepository repository = Mockito.mock(SavingsRepository.class);
    private final SavingsMovementRepository movements = Mockito.mock(SavingsMovementRepository.class);
    /** 1h de 1º de janeiro em UTC ainda é 31 de dezembro em Brasília. */
    private final Clock clock = Clock.fixed(Instant.parse("2027-01-01T01:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    private final SavingsService service = new SavingsService(repository, movements, clock);
    private final UUID userId = UUID.randomUUID();

    @Test
    @DisplayName("GUA-01: primeiro salvamento usa o mês atual de Brasília como início")
    void gua01_salvaComMesAtual() {
        when(repository.save(any(Savings.class))).thenAnswer(inv -> inv.getArgument(0));

        var saved = service.update(userId, new SavingsRequest(new BigDecimal("2000.00"), "NUBANK_TURBO", null));

        assertThat(saved.getAmount()).isEqualByComparingTo("2000");
        assertThat(saved.getOption()).isEqualTo(SavingsOption.NUBANK_TURBO);
        assertThat(saved.annualRate()).isEqualByComparingTo("15.30");
        assertThat(saved.getStartMonth()).isEqualTo(YearMonth.of(2026, 12));
    }

    @Test
    @DisplayName("GUA-01: salvar de novo em outro mês mantém o mês de início")
    void gua01_inicioNaoMuda() {
        var existing = Savings.empty(userId, YearMonth.of(2026, 10));
        when(repository.findById(userId)).thenReturn(Optional.of(existing));
        when(repository.save(any(Savings.class))).thenAnswer(inv -> inv.getArgument(0));

        var saved = service.update(userId, new SavingsRequest(BigDecimal.TEN, "POUPANCA", null));

        assertThat(saved.getStartMonth()).isEqualTo(YearMonth.of(2026, 10));
        assertThat(saved.annualRate()).isEqualByComparingTo("8.20");
    }

    @Test
    @DisplayName("GUA-01: em Outro a taxa é a digitada; fora de Outro a digitada é descartada")
    void gua01_taxaDigitada() {
        when(repository.save(any(Savings.class))).thenAnswer(inv -> inv.getArgument(0));

        var custom = service.update(userId, new SavingsRequest(BigDecimal.TEN, "CUSTOM", new BigDecimal("9.5")));
        assertThat(custom.annualRate()).isEqualByComparingTo("9.5");

        var fixed = service.update(userId, new SavingsRequest(BigDecimal.TEN, "POUPANCA", new BigDecimal("9.5")));
        assertThat(fixed.getCustomRate()).isNull();
    }

    @Test
    @DisplayName("GUA-02: investimento desconhecido ou Outro sem taxa viram erro no campo")
    void gua02_validaInvestimento() {
        assertThatThrownBy(() -> service.update(userId, new SavingsRequest(BigDecimal.ONE, "BITCOIN", null)))
                .isInstanceOf(FieldValidationException.class)
                .extracting("field")
                .isEqualTo("option");
        assertThatThrownBy(() -> service.update(userId, new SavingsRequest(BigDecimal.ONE, "CUSTOM", null)))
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
        assertThat(empty.getStartMonth()).isEqualTo(YearMonth.of(2026, 12));
    }

    @Test
    @DisplayName("GUA-11: aporte é salvo com o dono, o tipo, o valor e a data")
    void gua11_registraAporte() {
        when(movements.save(any(SavingsMovement.class))).thenAnswer(inv -> inv.getArgument(0));

        var saved = service.addMovement(
                userId, new MovementRequest(MovementType.DEPOSIT, new BigDecimal("500"), LocalDate.of(2026, 12, 19)));

        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getType()).isEqualTo(MovementType.DEPOSIT);
        assertThat(saved.getAmount()).isEqualByComparingTo("500");
        assertThat(saved.getDate()).isEqualTo(LocalDate.of(2026, 12, 19));
    }

    @Test
    @DisplayName("GUA-04: excluir movimento de outro usuário responde 404")
    void gua04_excluirDeOutro() {
        var id = UUID.randomUUID();
        when(movements.findByIdAndUserId(id, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteMovement(userId, id)).isInstanceOf(NotFoundException.class);
        verify(movements, never()).delete(any());
    }
}
