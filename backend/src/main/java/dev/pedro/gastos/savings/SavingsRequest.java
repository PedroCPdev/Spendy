package dev.pedro.gastos.savings;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** "option" chega como texto: um enum inválido no JSON viraria erro de leitura sem o campo. */
public record SavingsRequest(
        @NotNull(message = "Informe o valor guardado")
        @DecimalMin(value = "0.00", message = "O valor não pode ser negativo")
        @Digits(integer = 10, fraction = 2, message = "Use no máximo 2 casas decimais")
        BigDecimal amount,

        @DecimalMin(value = "0.00", message = "O aporte não pode ser negativo")
        @Digits(integer = 10, fraction = 2, message = "Use no máximo 2 casas decimais")
        BigDecimal monthlyDeposit,

        @NotBlank(message = "Escolha o investimento") String option,

        @DecimalMin(value = "0.01", message = "A taxa deve ser maior que zero")
        @DecimalMax(value = "100.00", message = "A taxa deve ser de até 100% ao ano")
        @Digits(integer = 3, fraction = 2, message = "Use no máximo 2 casas decimais")
        BigDecimal customRate) {}
