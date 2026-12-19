package dev.pedro.gastos.savings;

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
@Table(name = "savings_movements")
public class SavingsMovement {

    @Id
    private UUID id;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "box_id")
    private UUID boxId;

    @Enumerated(EnumType.STRING)
    private MovementType type;

    private BigDecimal amount;

    @Column(name = "occurred_on")
    private LocalDate date;

    @Column(name = "created_at")
    private Instant createdAt;

    protected SavingsMovement() {}

    public SavingsMovement(UUID userId, UUID boxId, MovementType type, BigDecimal amount, LocalDate date) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.boxId = boxId;
        this.type = type;
        this.amount = amount;
        this.date = date;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getBoxId() {
        return boxId;
    }

    public MovementType getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getDate() {
        return date;
    }
}
