package dev.pedro.gastos.savings;

import java.math.BigDecimal;

public record SavingsResponse(
        BigDecimal amount,
        BigDecimal monthlyDeposit,
        SavingsOption option,
        BigDecimal customRate,
        BigDecimal annualRate,
        String startMonth) {

    static SavingsResponse from(Savings s) {
        return new SavingsResponse(
                s.getAmount(),
                s.getMonthlyDeposit(),
                s.getOption(),
                s.getCustomRate(),
                s.annualRate(),
                s.getStartMonth().toString());
    }
}
