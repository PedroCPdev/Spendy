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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SavingsServiceTest {

    private final SavingsBoxRepository boxes = Mockito.mock(SavingsBoxRepository.class);
    private final SavingsMovementRepository movements = Mockito.mock(SavingsMovementRepository.class);
    /** 1h de 1º de janeiro em UTC ainda é 31 de dezembro em Brasília. */
    private final Clock clock = Clock.fixed(Instant.parse("2027-01-01T01:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    private final SavingsService service = new SavingsService(boxes, movements, clock);
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void saveReturnsArgument() {
        when(boxes.save(any(SavingsBox.class))).thenAnswer(inv -> inv.getArgument(0));
        when(movements.save(any(SavingsMovement.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private SavingsBox existing(YearMonth start) {
        var box = new SavingsBox(userId, start);
        box.update(null, BigDecimal.ONE, SavingsOption.NUBANK_CAIXINHA, null);
        when(boxes.findByIdAndUserId(box.getId(), userId)).thenReturn(Optional.of(box));
        return box;
    }

    @Test
    @DisplayName("GUA-01 e GUA-14: caixinha nova usa o mês atual de Brasília como início")
    void gua14_criaComMesAtual() {
        var box = service.create(userId, new BoxRequest("  Turbo  ", new BigDecimal("5000.00"), "NUBANK_TURBO", null));

        assertThat(box.getUserId()).isEqualTo(userId);
        assertThat(box.getName()).isEqualTo("Turbo");
        assertThat(box.getAmount()).isEqualByComparingTo("5000");
        assertThat(box.annualRate()).isEqualByComparingTo("15.30");
        assertThat(box.getStartMonth()).isEqualTo(YearMonth.of(2026, 12));
    }

    @Test
    @DisplayName("GUA-15: editar muda nome, valor e investimento e mantém o mês de início")
    void gua15_editaMantemInicio() {
        var box = existing(YearMonth.of(2026, 10));

        var saved = service.update(userId, box.getId(), new BoxRequest(" ", BigDecimal.TEN, "POUPANCA", null));

        assertThat(saved.getStartMonth()).isEqualTo(YearMonth.of(2026, 10));
        assertThat(saved.getName()).isNull();
        assertThat(saved.getAmount()).isEqualByComparingTo("10");
        assertThat(saved.annualRate()).isEqualByComparingTo("8.20");
    }

    @Test
    @DisplayName("GUA-01: em Outro a taxa é a digitada; fora de Outro a digitada é descartada")
    void gua01_taxaDigitada() {
        var custom = service.create(userId, new BoxRequest(null, BigDecimal.TEN, "CUSTOM", new BigDecimal("9.5")));
        assertThat(custom.annualRate()).isEqualByComparingTo("9.5");

        var fixed = service.create(userId, new BoxRequest(null, BigDecimal.TEN, "POUPANCA", new BigDecimal("9.5")));
        assertThat(fixed.getCustomRate()).isNull();
    }

    @Test
    @DisplayName("GUA-02: investimento desconhecido ou Outro sem taxa viram erro no campo")
    void gua02_validaInvestimento() {
        assertThatThrownBy(() -> service.create(userId, new BoxRequest(null, BigDecimal.ONE, "BITCOIN", null)))
                .isInstanceOf(FieldValidationException.class)
                .extracting("field")
                .isEqualTo("option");
        assertThatThrownBy(() -> service.create(userId, new BoxRequest(null, BigDecimal.ONE, "CUSTOM", null)))
                .isInstanceOf(FieldValidationException.class)
                .extracting("field")
                .isEqualTo("customRate");
        verify(boxes, never()).save(any());
    }

    @Test
    @DisplayName("GUA-11 e GUA-18: aporte é salvo na caixinha com o dono, o tipo, o valor e a data")
    void gua18_aporteNaCaixinha() {
        var box = existing(YearMonth.of(2026, 12));

        var saved = service.addMovement(
                userId,
                box.getId(),
                new MovementRequest(MovementType.DEPOSIT, new BigDecimal("500"), LocalDate.of(2026, 12, 19)));

        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getBoxId()).isEqualTo(box.getId());
        assertThat(saved.getType()).isEqualTo(MovementType.DEPOSIT);
        assertThat(saved.getAmount()).isEqualByComparingTo("500");
        assertThat(saved.getDate()).isEqualTo(LocalDate.of(2026, 12, 19));
    }

    @Test
    @DisplayName("GUA-17: excluir a caixinha apaga os movimentos dela")
    void gua17_excluiComMovimentos() {
        var box = existing(YearMonth.of(2026, 12));

        service.delete(userId, box.getId());

        verify(movements).deleteByBoxId(box.getId());
        verify(boxes).delete(box);
    }

    @Test
    @DisplayName("GUA-04 e GUA-19: caixinha ou movimento de outro usuário responde 404")
    void gua19_outroUsuario() {
        var id = UUID.randomUUID();
        when(boxes.findByIdAndUserId(id, userId)).thenReturn(Optional.empty());
        when(movements.findByIdAndUserId(id, userId)).thenReturn(Optional.empty());
        var request = new BoxRequest(null, BigDecimal.ONE, "POUPANCA", null);
        var movement = new MovementRequest(MovementType.DEPOSIT, BigDecimal.ONE, LocalDate.of(2026, 12, 1));

        assertThatThrownBy(() -> service.update(userId, id, request)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.delete(userId, id)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.addMovement(userId, id, movement)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.deleteMovement(userId, id)).isInstanceOf(NotFoundException.class);
        verify(boxes, never()).delete(any());
        verify(movements, never()).save(any());
        verify(movements, never()).delete(any());
    }
}
