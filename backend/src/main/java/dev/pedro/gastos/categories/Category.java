package dev.pedro.gastos.categories;

import dev.pedro.gastos.transactions.TransactionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Categoria de lançamento. Sem dono (userId nulo) = categoria padrão, visível a todos. */
@Entity
@Table(name = "categories")
public class Category {

    @Id
    private UUID id;

    @Column(name = "user_id")
    private UUID userId;

    @Enumerated(EnumType.STRING)
    private TransactionType type;

    private String name;

    private String color;

    @Column(name = "created_at")
    private Instant createdAt;

    protected Category() {}

    public Category(UUID userId, TransactionType type, String name, String color) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.type = type;
        this.name = name;
        this.color = color;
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

    public String getName() {
        return name;
    }

    public String getColor() {
        return color;
    }

    public void rename(String name, String color) {
        this.name = name;
        this.color = color;
    }

    public boolean isCustom() {
        return userId != null;
    }
}
