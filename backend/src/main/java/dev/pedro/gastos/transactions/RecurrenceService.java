package dev.pedro.gastos.transactions;

import java.time.Clock;
import java.time.YearMonth;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gera as ocorrências mensais e mantém a série em dia quando uma ocorrência muda.
 * Toda operação parte de um lançamento já buscado pelo dono, ou filtra pelo usuário.
 */
@Service
public class RecurrenceService {

    /** Limite da geração: evita que ?month=9999-12 crie milhares de linhas por série. */
    static final int MONTHS_AHEAD = 24;

    private final RecurrenceRepository recurrences;
    private final TransactionRepository transactions;
    private final Clock clock;

    public RecurrenceService(RecurrenceRepository recurrences, TransactionRepository transactions, Clock clock) {
        this.recurrences = recurrences;
        this.transactions = transactions;
        this.clock = clock;
    }

    /** Cria as ocorrências que faltam até o mês consultado, sem passar de 24 meses à frente do atual. */
    @Transactional
    public void materialize(UUID userId, YearMonth month) {
        var limit = YearMonth.now(clock).plusMonths(MONTHS_AHEAD);
        var target = month.isAfter(limit) ? limit : month;
        for (var recurrence : recurrences.lockPending(userId, target.atDay(1))) {
            var next = recurrence.getGeneratedThrough().plusMonths(1);
            for (var m = next; !m.isAfter(target); m = m.plusMonths(1)) {
                transactions.save(recurrence.occurrence(m));
            }
            recurrence.advanceTo(target);
        }
    }

    /** Lançamento comum vira recorrente: a série começa no mês dele. */
    @Transactional
    public void start(Transaction transaction) {
        var recurrence = recurrences.save(new Recurrence(transaction));
        transaction.attach(recurrence, YearMonth.from(transaction.getOccurredOn()));
    }

    /** A ocorrência editada vira o novo modelo, aplicado também às ocorrências seguintes já geradas. */
    @Transactional
    public void applyFrom(Transaction transaction) {
        var recurrence = transaction.getRecurrence();
        recurrence.copyFrom(transaction);
        for (var later : transactions.findByRecurrenceAndRecurrenceMonthAfter(
                recurrence, transaction.getRecurrenceMonth().atDay(1))) {
            later.update(
                    recurrence.getCategory(),
                    recurrence.getDescription(),
                    recurrence.getAmount(),
                    recurrence.dateIn(later.getRecurrenceMonth()));
        }
    }

    /**
     * Encerra a série na ocorrência dada: as seguintes já geradas somem, esta e as anteriores
     * viram lançamentos comuns e a série é apagada, então nenhum mês novo é gerado.
     */
    @Transactional
    public void endAt(Transaction transaction) {
        var recurrence = transaction.getRecurrence();
        var month = transaction.getRecurrenceMonth();
        for (var occurrence : transactions.findByRecurrence(recurrence)) {
            if (occurrence.getRecurrenceMonth().isAfter(month)) {
                transactions.delete(occurrence);
            } else {
                occurrence.detach();
            }
        }
        recurrences.delete(recurrence);
    }
}
