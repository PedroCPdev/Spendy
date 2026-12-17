package dev.pedro.gastos.summary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import dev.pedro.gastos.transactions.Category;
import dev.pedro.gastos.transactions.TransactionRepository;
import dev.pedro.gastos.transactions.TransactionRepository.CategoryTotal;
import dev.pedro.gastos.users.User;
import dev.pedro.gastos.users.UserService;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SummaryServiceTest {

    private final UserService users = Mockito.mock(UserService.class);
    private final TransactionRepository repository = Mockito.mock(TransactionRepository.class);
    private final SummaryService service = new SummaryService(users, repository);
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        var user = new User("Pedro", "pedro@mail.com", "hash");
        user.setSalary(new BigDecimal("3000.00"));
        when(users.get(userId)).thenReturn(user);
    }

    private void totals(CategoryTotal... totals) {
        when(repository.totalsByCategory(eq(userId), any(), any())).thenReturn(List.of(totals));
    }

    private static CategoryTotal total(Category category, String value) {
        return new CategoryTotal() {
            public Category getCategory() {
                return category;
            }

            public BigDecimal getTotal() {
                return new BigDecimal(value);
            }
        };
    }

    @Test
    @DisplayName("SUM-01: soma salário e entradas extras e calcula o saldo")
    void sum01_calculaTotaisESaldo() {
        totals(total(Category.FREELANCE, "500.00"), total(Category.COMIDA, "800.00"));

        var summary = service.monthly(userId, YearMonth.of(2026, 12));

        assertThat(summary.month()).isEqualTo("2026-12");
        assertThat(summary.extraIncome()).isEqualByComparingTo("500.00");
        assertThat(summary.totalIncome()).isEqualByComparingTo("3500.00");
        assertThat(summary.totalExpenses()).isEqualByComparingTo("800.00");
        assertThat(summary.balance()).isEqualByComparingTo("2700.00");
    }

    @Test
    @DisplayName("SUM-02: categorias de gasto ordenadas do maior para o menor com porcentagem")
    void sum02_ordenaCategoriasComPorcentagem() {
        totals(total(Category.LAZER, "100.00"), total(Category.MORADIA, "300.00"), total(Category.PRESENTE, "50"));

        var byCategory = service.monthly(userId, YearMonth.of(2026, 12)).byCategory();

        assertThat(byCategory)
                .extracting(MonthlySummary.CategoryShare::category)
                .containsExactly(Category.MORADIA, Category.LAZER);
        assertThat(byCategory.get(0).percent()).isEqualByComparingTo("75.0");
        assertThat(byCategory.get(0).label()).isEqualTo("Moradia");
    }

    @Test
    @DisplayName("SUM-01: mês sem lançamentos tem só o salário")
    void sum01_mesVazio() {
        totals();

        var summary = service.monthly(userId, YearMonth.of(2026, 12));

        assertThat(summary.totalExpenses()).isEqualByComparingTo("0");
        assertThat(summary.balance()).isEqualByComparingTo("3000.00");
        assertThat(summary.byCategory()).isEmpty();
    }
}
