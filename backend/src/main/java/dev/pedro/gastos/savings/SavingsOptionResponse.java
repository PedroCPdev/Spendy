package dev.pedro.gastos.savings;

import java.math.BigDecimal;

public record SavingsOptionResponse(SavingsOption id, String label, String description, BigDecimal annualRate) {

    static SavingsOptionResponse from(SavingsOption o) {
        return new SavingsOptionResponse(o, o.label(), o.description(), o.annualRate());
    }
}
