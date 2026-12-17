package dev.pedro.gastos.shared;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Configuração lida de variáveis de ambiente: JWT_SECRET e FRONTEND_URL. */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotBlank @Size(min = 32, message = "JWT_SECRET precisa de pelo menos 32 caracteres")
        String jwtSecret,

        @NotNull Duration jwtTtl,
        @NotBlank String frontendUrl) {

    /** FRONTEND_URL aceita várias origens separadas por vírgula (produção e previews da Vercel). */
    public List<String> allowedOrigins() {
        return Arrays.stream(frontendUrl.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
