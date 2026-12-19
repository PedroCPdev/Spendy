package dev.pedro.gastos.transactions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.pedro.gastos.categories.Category;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class RecurrenceServiceTest {

    private final RecurrenceRepository recurrences = Mockito.mock(RecurrenceRepository.class);
    private final TransactionRepository transactions = Mockito.mock(TransactionRepository.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-19T12:00:00Z"), ZoneId.of("America/Sao_Paulo"));
    private final RecurrenceService service = new RecurrenceService(recurrences, transactions, clock);
    private final UUID userId = UUID.randomUUID();
    private final Category contas = new Category(null, TransactionType.EXPENSE, "Contas", "#64748b");
    private final List<Transaction> saved = new ArrayList<>();

    @BeforeEach
    void setUp() {
        when(transactions.save(any(Transaction.class))).thenAnswer(inv -> {
            saved.add(inv.getArgument(0));
            return inv.getArgument(0);
        });
        when(recurrences.save(any(Recurrence.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Transaction tx(String amount, LocalDate date) {
        return new Transaction(userId, TransactionType.EXPENSE, contas, "Aluguel", new BigDecimal(amount), date);
    }

    private Recurrence series(LocalDate firstDate) {
        var first = tx("1000.00", firstDate);
        service.start(first);
        return first.getRecurrence();
    }

    @Test
    @DisplayName("REC-01: lançamento recorrente vira a primeira ocorrência da série no mês dele")
    void rec01_comecaNoMesDoLancamento() {
        var first = tx("1000.00", LocalDate.of(2026, 12, 5));

        service.start(first);

        assertThat(first.isRecurring()).isTrue();
        assertThat(first.getRecurrenceMonth()).isEqualTo(YearMonth.of(2026, 12));
        assertThat(first.getRecurrence().getGeneratedThrough()).isEqualTo(YearMonth.of(2026, 12));
        assertThat(first.getRecurrence().getUserId()).isEqualTo(userId);
    }

    @Test
    @DisplayName("REC-02: consultar março gera janeiro, fevereiro e março com os mesmos dados")
    void rec02_geraMesesQueFaltam() {
        var r = series(LocalDate.of(2026, 12, 5));
        when(recurrences.lockPending(userId, LocalDate.of(2027, 3, 1))).thenReturn(List.of(r));

        service.materialize(userId, YearMonth.of(2027, 3));

        assertThat(saved)
                .extracting(Transaction::getOccurredOn)
                .containsExactly(LocalDate.of(2027, 1, 5), LocalDate.of(2027, 2, 5), LocalDate.of(2027, 3, 5));
        assertThat(saved).allSatisfy(t -> {
            assertThat(t.getDescription()).isEqualTo("Aluguel");
            assertThat(t.getAmount()).isEqualByComparingTo("1000.00");
            assertThat(t.getCategory()).isSameAs(contas);
            assertThat(t.getType()).isEqualTo(TransactionType.EXPENSE);
            assertThat(t.getUserId()).isEqualTo(userId);
            assertThat(t.getRecurrence()).isSameAs(r);
        });
        assertThat(r.getGeneratedThrough()).isEqualTo(YearMonth.of(2027, 3));
    }

    @Test
    @DisplayName("REC-03: dia 31 cai no último dia de fevereiro e volta ao 31 em março")
    void rec03_diaQueNaoExiste() {
        var r = series(LocalDate.of(2027, 1, 31));
        when(recurrences.lockPending(userId, LocalDate.of(2027, 4, 1))).thenReturn(List.of(r));

        service.materialize(userId, YearMonth.of(2027, 4));

        assertThat(saved)
                .extracting(Transaction::getOccurredOn)
                .containsExactly(LocalDate.of(2027, 2, 28), LocalDate.of(2027, 3, 31), LocalDate.of(2027, 4, 30));
    }

    @Test
    @DisplayName("REC-16: não gera além de 24 meses depois do mês atual")
    void rec16_limiteDe24Meses() {
        when(recurrences.lockPending(eq(userId), any())).thenReturn(List.of());

        service.materialize(userId, YearMonth.of(9999, 12));

        verify(recurrences).lockPending(userId, LocalDate.of(2028, 12, 1));
    }

    @Test
    @DisplayName("REC-05: série já gerada até o mês não ganha nova ocorrência")
    void rec05_serieEmDiaNaoGera() {
        series(LocalDate.of(2026, 12, 5));
        when(recurrences.lockPending(userId, LocalDate.of(2026, 12, 1))).thenReturn(List.of());

        service.materialize(userId, YearMonth.of(2026, 12));

        verify(transactions, never()).save(any());
    }

    @Test
    @DisplayName("REC-06: edição vale para o modelo e para as ocorrências seguintes já geradas")
    void rec06_aplicaNasSeguintes() {
        var r = series(LocalDate.of(2026, 12, 5));
        var feb = r.occurrence(YearMonth.of(2027, 2));
        var mar = r.occurrence(YearMonth.of(2027, 3));
        var jan = r.occurrence(YearMonth.of(2027, 1));
        when(transactions.findByRecurrenceAndRecurrenceMonthAfter(r, LocalDate.of(2027, 2, 1)))
                .thenReturn(List.of(mar));

        feb.update(contas, "Aluguel novo", new BigDecimal("1500.00"), LocalDate.of(2027, 2, 10));
        service.applyFrom(feb);

        assertThat(mar.getAmount()).isEqualByComparingTo("1500.00");
        assertThat(mar.getDescription()).isEqualTo("Aluguel novo");
        assertThat(mar.getOccurredOn()).isEqualTo(LocalDate.of(2027, 3, 10));
        assertThat(jan.getAmount()).isEqualByComparingTo("1000.00");
        assertThat(r.getDayOfMonth()).isEqualTo(10);
        assertThat(r.occurrence(YearMonth.of(2027, 4)).getAmount()).isEqualByComparingTo("1500.00");
    }

    @Test
    @DisplayName("REC-07: encerrar apaga as seguintes, solta esta e as anteriores e apaga a série")
    void rec07_encerra() {
        var r = series(LocalDate.of(2026, 12, 5));
        var jan = r.occurrence(YearMonth.of(2027, 1));
        var feb = r.occurrence(YearMonth.of(2027, 2));
        var mar = r.occurrence(YearMonth.of(2027, 3));
        when(transactions.findByRecurrence(r)).thenReturn(List.of(jan, feb, mar));

        service.endAt(feb);

        verify(transactions).delete(mar);
        verify(transactions, never()).delete(feb);
        assertThat(jan.isRecurring()).isFalse();
        assertThat(feb.isRecurring()).isFalse();
        verify(recurrences).delete(r);
    }
}
