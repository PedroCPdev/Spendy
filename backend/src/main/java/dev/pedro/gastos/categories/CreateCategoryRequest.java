package dev.pedro.gastos.categories;

import dev.pedro.gastos.transactions.TransactionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(
        @NotNull(message = "Informe o tipo") TransactionType type,

        @NotBlank(message = "Informe o nome") @Size(max = 40, message = "Use no máximo 40 caracteres")
        String name,

        @NotBlank(message = "Escolha uma cor")
        @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Cor inválida, use o formato #rrggbb")
        String color) {}
