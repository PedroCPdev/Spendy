package dev.pedro.gastos.summary;

import dev.pedro.gastos.transactions.Category;
import java.math.BigDecimal;
import java.util.List;

public record MonthlySummary(
        String month,
        BigDecimal salary,
        BigDecimal extraIncome,
        BigDecimal totalIncome,
        BigDecimal totalExpenses,
        BigDecimal balance,
        List<CategoryShare> byCategory) {

    public record CategoryShare(Category category, String label, BigDecimal total, BigDecimal percent) {}
}
