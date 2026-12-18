package dev.pedro.gastos.categories;

import dev.pedro.gastos.transactions.TransactionType;
import java.util.UUID;

public record CategoryResponse(UUID id, TransactionType type, String name, String color, boolean custom) {

    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getType(), c.getName(), c.getColor(), c.isCustom());
    }
}
