package dev.pedro.gastos.shared;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Configuração lida de variáveis de ambiente: JWT_SECRET, FRONTEND_URL e ALLOWED_EMAILS. */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotBlank @Size(min = 32, message = "JWT_SECRET precisa de pelo menos 32 caracteres")
        String jwtSecret,

        @NotNull Duration jwtTtl,
        @NotBlank String frontendUrl,

        /** E-mails liberados para cadastro, separados por vírgula. Vazio fecha o cadastro; "*" libera qualquer um. */
        String allowedEmails,

        /** Senhas erradas aceitas por IP a cada minuto antes de responder 429. */
        @Min(1) int loginAttemptsPerMinute,

        /** Tentativas de cadastro aceitas por IP a cada hora antes de responder 429. */
        @Min(1) int signupAttemptsPerHour) {

    /** FRONTEND_URL aceita várias origens separadas por vírgula (produção e previews da Vercel). */
    public List<String> allowedOrigins() {
        return splitComma(frontendUrl);
    }

    public boolean signupAllowed(String normalizedEmail) {
        var allowed = splitComma(allowedEmails == null ? "" : allowedEmails);
        return allowed.contains("*") || allowed.stream().anyMatch(e -> e.equalsIgnoreCase(normalizedEmail));
    }

    private static List<String> splitComma(String value) {
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
