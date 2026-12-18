package dev.pedro.gastos.auth;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AttemptLimiterTest {

    /** Relógio que o teste avança à mão. */
    private static final class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-18T10:00:00Z");

        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        public Instant instant() {
            return now;
        }
    }

    private final MutableClock clock = new MutableClock();
    private final AttemptLimiter limiter = new AttemptLimiter(5, Duration.ofMinutes(1), "Muitas tentativas", clock);

    private void attempt(AttemptLimiter target, String ip, int times) {
        for (int i = 0; i < times; i++) {
            target.check(ip);
            target.record(ip);
        }
    }

    @Test
    @DisplayName("SEC-01: bloqueia o IP depois de 5 senhas erradas no mesmo minuto")
    void sec01_bloqueiaAposCincoFalhas() {
        attempt(limiter, "1.1.1.1", 5);

        assertThatThrownBy(() -> limiter.check("1.1.1.1"))
                .isInstanceOf(TooManyAttemptsException.class)
                .hasMessage("Muitas tentativas")
                .extracting("retryAfterSeconds")
                .isEqualTo(60L);
        assertThatCode(() -> limiter.check("2.2.2.2")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("SEC-01: libera o IP quando o minuto acaba")
    void sec01_liberaAposUmMinuto() {
        attempt(limiter, "1.1.1.1", 5);
        clock.now = clock.now.plus(Duration.ofSeconds(60));

        assertThatCode(() -> limiter.check("1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("SEC-01: login certo zera a contagem do IP")
    void sec01_loginCertoZera() {
        attempt(limiter, "1.1.1.1", 4);
        limiter.reset("1.1.1.1");
        attempt(limiter, "1.1.1.1", 4);

        assertThatCode(() -> limiter.check("1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("SEC-05: janela de 1 hora segura o IP até a hora acabar")
    void sec05_janelaDeUmaHora() {
        var signup = new AttemptLimiter(5, Duration.ofHours(1), "Muitas tentativas de cadastro", clock);
        attempt(signup, "1.1.1.1", 5);
        clock.now = clock.now.plus(Duration.ofMinutes(59));

        assertThatThrownBy(() -> signup.check("1.1.1.1"))
                .isInstanceOf(TooManyAttemptsException.class)
                .extracting("retryAfterSeconds")
                .isEqualTo(60L);

        clock.now = clock.now.plus(Duration.ofMinutes(1));
        assertThatCode(() -> signup.check("1.1.1.1")).doesNotThrowAnyException();
    }
}
