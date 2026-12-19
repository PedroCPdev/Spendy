package dev.pedro.gastos.savings;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record MovementResponse(UUID id, MovementType type, BigDecimal amount, LocalDate date) {

    static MovementResponse from(SavingsMovement m) {
        return new MovementResponse(m.getId(), m.getType(), m.getAmount(), m.getDate());
    }
}
