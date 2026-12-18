package dev.pedro.gastos.categories;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** O tipo não muda: os lançamentos da categoria são todos daquele tipo. */
public record UpdateCategoryRequest(
        @NotBlank(message = "Informe o nome") @Size(max = 40, message = "Use no máximo 40 caracteres")
        String name,

        @NotBlank(message = "Escolha uma cor")
        @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Cor inválida, use o formato #rrggbb")
        String color) {}
