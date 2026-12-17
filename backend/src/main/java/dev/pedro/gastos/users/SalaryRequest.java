package dev.pedro.gastos.users;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record SalaryRequest(
        @NotNull(message = "Informe o salário")
        @DecimalMin(value = "0.00", message = "O salário não pode ser negativo")
        @Digits(integer = 10, fraction = 2, message = "Use no máximo 2 casas decimais")
        BigDecimal salary) {}
