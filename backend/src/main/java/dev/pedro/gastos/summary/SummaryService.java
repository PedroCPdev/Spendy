package dev.pedro.gastos.summary;

import dev.pedro.gastos.summary.MonthlySummary.CategoryShare;
import dev.pedro.gastos.transactions.RecurrenceService;
import dev.pedro.gastos.transactions.TransactionRepository;
import dev.pedro.gastos.transactions.TransactionRepository.CategoryTotal;
import dev.pedro.gastos.transactions.TransactionType;
import dev.pedro.gastos.users.UserService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SummaryService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final UserService users;
    private final TransactionRepository transactions;
    private final RecurrenceService recurrences;

    public SummaryService(UserService users, TransactionRepository transactions, RecurrenceService recurrences) {
        this.users = users;
        this.transactions = transactions;
        this.recurrences = recurrences;
    }

    /** Gera antes as ocorrências recorrentes que faltam no mês, para que entrem nos totais. */
    @Transactional
    public MonthlySummary monthly(UUID userId, YearMonth month) {
        recurrences.materialize(userId, month);
        var salary = users.get(userId).getSalary();
        var totals = transactions.totalsByCategory(userId, month.atDay(1), month.atEndOfMonth());

        var extraIncome = sum(totals, TransactionType.INCOME);
        var expenses = sum(totals, TransactionType.EXPENSE);
        var totalIncome = salary.add(extraIncome);

        var byCategory = totals.stream()
                .filter(t -> t.getType() == TransactionType.EXPENSE)
                .sorted(Comparator.comparing(CategoryTotal::getTotal).reversed())
                .map(t -> new CategoryShare(
                        t.getCategoryId(), t.getName(), t.getColor(), t.getTotal(), percent(t.getTotal(), expenses)))
                .toList();

        return new MonthlySummary(
                month.toString(),
                salary,
                extraIncome,
                totalIncome,
                expenses,
                totalIncome.subtract(expenses),
                byCategory);
    }

    private static BigDecimal sum(List<CategoryTotal> totals, TransactionType type) {
        return totals.stream()
                .filter(t -> t.getType() == type)
                .map(CategoryTotal::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal percent(BigDecimal part, BigDecimal whole) {
        return part.multiply(HUNDRED).divide(whole, 1, RoundingMode.HALF_UP);
    }
}
