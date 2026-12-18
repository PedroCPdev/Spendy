package dev.pedro.gastos.auth;

import dev.pedro.gastos.shared.AppProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Conta senhas erradas por IP numa janela de 1 minuto. Ao atingir o limite, novos logins desse IP respondem 429 até a
 * janela acabar. Fica em memória: a API roda numa instância só no Render, e reiniciar zera os contadores.
 */
@Component
public class LoginRateLimiter {

    static final Duration WINDOW = Duration.ofMinutes(1);
    private static final int MAX_TRACKED_IPS = 10_000;

    private record Window(Instant start, int failures) {}

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final int maxFailures;
    private final Clock clock;

    @Autowired
    public LoginRateLimiter(AppProperties props) {
        this(props.loginAttemptsPerMinute(), Clock.systemUTC());
    }

    LoginRateLimiter(int maxFailures, Clock clock) {
        this.maxFailures = maxFailures;
        this.clock = clock;
    }

    public void check(String ip) {
        var window = windows.get(ip);
        if (window == null || expired(window)) {
            return;
        }
        if (window.failures() >= maxFailures) {
            var end = window.start().plus(WINDOW);
            var seconds = Math.max(1, Duration.between(clock.instant(), end).toSeconds());
            throw new TooManyAttemptsException(seconds);
        }
    }

    public void recordFailure(String ip) {
        if (windows.size() >= MAX_TRACKED_IPS) {
            windows.values().removeIf(this::expired);
        }
        windows.compute(
                ip,
                (key, window) -> window == null || expired(window)
                        ? new Window(clock.instant(), 1)
                        : new Window(window.start(), window.failures() + 1));
    }

    public void reset(String ip) {
        windows.remove(ip);
    }

    private boolean expired(Window window) {
        return !clock.instant().isBefore(window.start().plus(WINDOW));
    }
}
