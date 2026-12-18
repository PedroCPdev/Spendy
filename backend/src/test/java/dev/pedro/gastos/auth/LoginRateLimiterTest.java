package dev.pedro.gastos.auth;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LoginRateLimiterTest {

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
    private final LoginRateLimiter limiter = new LoginRateLimiter(5, clock);

    private void fail(String ip, int times) {
        for (int i = 0; i < times; i++) {
            limiter.check(ip);
            limiter.recordFailure(ip);
        }
    }

    @Test
    @DisplayName("SEC-01: bloqueia o IP depois de 5 senhas erradas no mesmo minuto")
    void sec01_bloqueiaAposCincoFalhas() {
        fail("1.1.1.1", 5);

        assertThatThrownBy(() -> limiter.check("1.1.1.1"))
                .isInstanceOf(TooManyAttemptsException.class)
                .extracting("retryAfterSeconds")
                .isEqualTo(60L);
        assertThatCode(() -> limiter.check("2.2.2.2")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("SEC-01: libera o IP quando o minuto acaba")
    void sec01_liberaAposUmMinuto() {
        fail("1.1.1.1", 5);
        clock.now = clock.now.plus(Duration.ofSeconds(60));

        assertThatCode(() -> limiter.check("1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("SEC-01: login certo zera a contagem do IP")
    void sec01_loginCertoZera() {
        fail("1.1.1.1", 4);
        limiter.reset("1.1.1.1");
        fail("1.1.1.1", 4);

        assertThatCode(() -> limiter.check("1.1.1.1")).doesNotThrowAnyException();
    }
}
