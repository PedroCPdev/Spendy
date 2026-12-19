package dev.pedro.gastos.savings;

import java.math.BigDecimal;
import java.util.List;

public record SavingsResponse(
        BigDecimal amount,
        SavingsOption option,
        BigDecimal customRate,
        BigDecimal annualRate,
        String startMonth,
        List<MovementResponse> movements) {

    static SavingsResponse from(Savings s, List<SavingsMovement> movements) {
        return new SavingsResponse(
                s.getAmount(),
                s.getOption(),
                s.getCustomRate(),
                s.annualRate(),
                s.getStartMonth().toString(),
                movements.stream().map(MovementResponse::from).toList());
    }
}
