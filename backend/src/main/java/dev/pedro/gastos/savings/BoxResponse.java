package dev.pedro.gastos.savings;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record BoxResponse(
        UUID id,
        String name,
        BigDecimal amount,
        SavingsOption option,
        BigDecimal customRate,
        BigDecimal annualRate,
        String startMonth,
        List<MovementResponse> movements) {

    static BoxResponse from(SavingsBox b, List<SavingsMovement> movements) {
        return new BoxResponse(
                b.getId(),
                b.getName(),
                b.getAmount(),
                b.getOption(),
                b.getCustomRate(),
                b.annualRate(),
                b.getStartMonth().toString(),
                movements.stream().map(MovementResponse::from).toList());
    }
}
