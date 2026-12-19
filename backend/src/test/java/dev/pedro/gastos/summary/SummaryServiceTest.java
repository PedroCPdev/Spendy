package dev.pedro.gastos.summary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import dev.pedro.gastos.savings.SavingsService;
import dev.pedro.gastos.transactions.RecurrenceService;
import dev.pedro.gastos.transactions.TransactionRepository;
import dev.pedro.gastos.transactions.TransactionRepository.CategoryTotal;
import dev.pedro.gastos.transactions.TransactionType;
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
    private final RecurrenceService recurrences = Mockito.mock(RecurrenceService.class);
    private final SavingsService savings = Mockito.mock(SavingsService.class);
    private final SummaryService service = new SummaryService(users, repository, recurrences, savings);
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        var user = new User("Pedro", "pedro@mail.com", "hash");
        user.setSalary(new BigDecimal("3000.00"));
        when(users.get(userId)).thenReturn(user);
        when(savings.savedIn(eq(userId), any())).thenReturn(BigDecimal.ZERO);
    }

    private void totals(CategoryTotal... totals) {
        when(repository.totalsByCategory(eq(userId), any(), any())).thenReturn(List.of(totals));
    }

    private static CategoryTotal total(TransactionType type, String name, String color, String value) {
        var id = UUID.randomUUID();
        return new CategoryTotal() {
            public UUID getCategoryId() {
                return id;
            }

            public String getName() {
                return name;
            }

            public String getColor() {
                return color;
            }

            public TransactionType getType() {
                return type;
            }

            public BigDecimal getTotal() {
                return new BigDecimal(value);
            }
        };
    }

    @Test
    @DisplayName("SUM-01: soma salário e entradas extras e calcula o saldo")
    void sum01_calculaTotaisESaldo() {
        totals(
                total(TransactionType.INCOME, "Freelance", "#10b981", "500.00"),
                total(TransactionType.EXPENSE, "Comida", "#f97316", "800.00"));

        var summary = service.monthly(userId, YearMonth.of(2026, 12));

        assertThat(summary.month()).isEqualTo("2026-12");
        assertThat(summary.extraIncome()).isEqualByComparingTo("500.00");
        assertThat(summary.totalIncome()).isEqualByComparingTo("3500.00");
        assertThat(summary.totalExpenses()).isEqualByComparingTo("800.00");
        assertThat(summary.balance()).isEqualByComparingTo("2700.00");
    }

    @Test
    @DisplayName("SUM-02: categorias de gasto ordenadas do maior para o menor com porcentagem e cor")
    void sum02_ordenaCategoriasComPorcentagem() {
        totals(
                total(TransactionType.EXPENSE, "Lazer", "#d946ef", "100.00"),
                total(TransactionType.EXPENSE, "Pet", "#ff8800", "300.00"),
                total(TransactionType.INCOME, "Presente", "#84cc16", "50"));

        var byCategory = service.monthly(userId, YearMonth.of(2026, 12)).byCategory();

        assertThat(byCategory).extracting(MonthlySummary.CategoryShare::name).containsExactly("Pet", "Lazer");
        assertThat(byCategory.get(0).percent()).isEqualByComparingTo("75.0");
        assertThat(byCategory.get(0).color()).isEqualTo("#ff8800");
    }

    @Test
    @DisplayName("REC-04: gera as ocorrências recorrentes do mês antes de somar")
    void rec04_geraAntesDeSomar() {
        totals();
        var order = Mockito.inOrder(recurrences, repository);

        service.monthly(userId, YearMonth.of(2027, 1));

        order.verify(recurrences).materialize(userId, YearMonth.of(2027, 1));
        order.verify(repository).totalsByCategory(eq(userId), any(), any());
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

    @Test
    @DisplayName("GUA-13: aportes menos resgates do mês saem do saldo")
    void gua13_guardadoSaiDoSaldo() {
        totals(total(TransactionType.EXPENSE, "Comida", "#f97316", "400.00"));
        when(savings.savedIn(userId, YearMonth.of(2026, 12))).thenReturn(new BigDecimal("500.00"));

        var summary = service.monthly(userId, YearMonth.of(2026, 12));

        assertThat(summary.saved()).isEqualByComparingTo("500");
        assertThat(summary.balance()).isEqualByComparingTo("2100");
    }
}
