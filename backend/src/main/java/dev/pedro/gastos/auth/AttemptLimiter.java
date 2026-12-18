package dev.pedro.gastos.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Conta tentativas por IP numa janela fixa. Ao atingir o limite, novas tentativas desse IP respondem 429 até a janela
 * acabar. Fica em memória: a API roda numa instância só no Render, e reiniciar zera os contadores.
 */
public class AttemptLimiter {

    private static final int MAX_TRACKED_IPS = 10_000;

    private record Window(Instant start, int attempts) {}

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final int maxAttempts;
    private final Duration window;
    private final String message;
    private final Clock clock;

    AttemptLimiter(int maxAttempts, Duration window, String message, Clock clock) {
        this.maxAttempts = maxAttempts;
        this.window = window;
        this.message = message;
        this.clock = clock;
    }

    public void check(String ip) {
        var current = windows.get(ip);
        if (current == null || expired(current)) {
            return;
        }
        if (current.attempts() >= maxAttempts) {
            var end = current.start().plus(window);
            var seconds = Math.max(1, Duration.between(clock.instant(), end).toSeconds());
            throw new TooManyAttemptsException(message, seconds);
        }
    }

    public void record(String ip) {
        if (windows.size() >= MAX_TRACKED_IPS) {
            windows.values().removeIf(this::expired);
        }
        windows.compute(
                ip,
                (key, current) -> current == null || expired(current)
                        ? new Window(clock.instant(), 1)
                        : new Window(current.start(), current.attempts() + 1));
    }

    public void reset(String ip) {
        windows.remove(ip);
    }

    private boolean expired(Window current) {
        return !clock.instant().isBefore(current.start().plus(window));
    }
}
