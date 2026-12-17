package dev.pedro.gastos.transactions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        TransactionType type,
        Category category,
        String categoryLabel,
        String description,
        BigDecimal amount,
        LocalDate date) {

    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(
                t.getId(),
                t.getType(),
                t.getCategory(),
                t.getCategory().label(),
                t.getDescription(),
                t.getAmount(),
                t.getOccurredOn());
    }
}
