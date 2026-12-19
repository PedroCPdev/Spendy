package dev.pedro.gastos.transactions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        TransactionType type,
        UUID categoryId,
        String categoryName,
        String categoryColor,
        String description,
        BigDecimal amount,
        LocalDate date,
        boolean recurring) {

    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(
                t.getId(),
                t.getType(),
                t.getCategory().getId(),
                t.getCategory().getName(),
                t.getCategory().getColor(),
                t.getDescription(),
                t.getAmount(),
                t.getOccurredOn(),
                t.isRecurring());
    }
}
