package dev.pedro.gastos.transactions;

import dev.pedro.gastos.categories.Category;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    private UUID id;

    @Column(name = "user_id")
    private UUID userId;

    @Enumerated(EnumType.STRING)
    private TransactionType type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    private String description;

    private BigDecimal amount;

    @Column(name = "occurred_on")
    private LocalDate occurredOn;

    @Column(name = "created_at")
    private Instant createdAt;

    /** Série de que esta linha é ocorrência; nulo em lançamento comum. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recurrence_id")
    private Recurrence recurrence;

    /** Mês da série que esta ocorrência representa (dia 1). */
    @Column(name = "recurrence_month")
    private LocalDate recurrenceMonth;

    protected Transaction() {}

    public Transaction(
            UUID userId,
            TransactionType type,
            Category category,
            String description,
            BigDecimal amount,
            LocalDate occurredOn) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.type = type;
        this.category = category;
        this.description = description;
        this.amount = amount;
        this.occurredOn = occurredOn;
        this.createdAt = Instant.now();
    }

    public void update(Category category, String description, BigDecimal amount, LocalDate occurredOn) {
        this.category = category;
        this.description = description;
        this.amount = amount;
        this.occurredOn = occurredOn;
    }

    void attach(Recurrence recurrence, YearMonth month) {
        this.recurrence = recurrence;
        this.recurrenceMonth = month.atDay(1);
    }

    void detach() {
        this.recurrence = null;
        this.recurrenceMonth = null;
    }

    public boolean isRecurring() {
        return recurrence != null;
    }

    public Recurrence getRecurrence() {
        return recurrence;
    }

    public YearMonth getRecurrenceMonth() {
        return recurrenceMonth == null ? null : YearMonth.from(recurrenceMonth);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public TransactionType getType() {
        return type;
    }

    public Category getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getOccurredOn() {
        return occurredOn;
    }
}
