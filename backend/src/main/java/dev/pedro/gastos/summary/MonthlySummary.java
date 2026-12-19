package dev.pedro.gastos.summary;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record MonthlySummary(
        String month,
        BigDecimal salary,
        BigDecimal extraIncome,
        BigDecimal totalIncome,
        BigDecimal totalExpenses,
        BigDecimal balance,
        /** Aportes menos resgates do guardado no mês; já descontado de balance. */
        BigDecimal saved,
        List<CategoryShare> byCategory) {

    public record CategoryShare(UUID categoryId, String name, String color, BigDecimal total, BigDecimal percent) {}
}
