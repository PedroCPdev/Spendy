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

/** Modelo de um lançamento mensal. Cada mês gerado vira uma linha em transactions. */
@Entity
@Table(name = "recurrences")
public class Recurrence {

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

    @Column(name = "day_of_month")
    private int dayOfMonth;

    @Column(name = "generated_through")
    private LocalDate generatedThrough;

    @Column(name = "created_at")
    private Instant createdAt;

    protected Recurrence() {}

    /** A série começa no mês do lançamento, que já conta como gerado. */
    public Recurrence(Transaction first) {
        this.id = UUID.randomUUID();
        this.userId = first.getUserId();
        this.type = first.getType();
        this.generatedThrough = first.getOccurredOn().withDayOfMonth(1);
        this.createdAt = Instant.now();
        copyFrom(first);
    }

    /** Categoria, descrição, valor e dia passam a valer para os próximos meses gerados. */
    public void copyFrom(Transaction t) {
        this.category = t.getCategory();
        this.description = t.getDescription();
        this.amount = t.getAmount();
        this.dayOfMonth = t.getOccurredOn().getDayOfMonth();
    }

    /** Dia 31 em mês curto cai no último dia; nos meses longos volta ao 31. */
    public LocalDate dateIn(YearMonth month) {
        return month.atDay(Math.min(dayOfMonth, month.lengthOfMonth()));
    }

    public Transaction occurrence(YearMonth month) {
        var t = new Transaction(userId, type, category, description, amount, dateIn(month));
        t.attach(this, month);
        return t;
    }

    public YearMonth getGeneratedThrough() {
        return YearMonth.from(generatedThrough);
    }

    public void advanceTo(YearMonth month) {
        this.generatedThrough = month.atDay(1);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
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

    public int getDayOfMonth() {
        return dayOfMonth;
    }
}
