package dev.pedro.gastos.transactions;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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

    @Enumerated(EnumType.STRING)
    private Category category;

    private String description;

    private BigDecimal amount;

    @Column(name = "occurred_on")
    private LocalDate occurredOn;

    @Column(name = "created_at")
    private Instant createdAt;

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
