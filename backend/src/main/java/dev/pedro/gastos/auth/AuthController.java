package dev.pedro.gastos.auth;

import dev.pedro.gastos.auth.dto.AuthResponse;
import dev.pedro.gastos.auth.dto.LoginRequest;
import dev.pedro.gastos.auth.dto.RegisterRequest;
import dev.pedro.gastos.shared.AppProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final AuthService service;
    // Login conta só senhas erradas; cadastro conta toda tentativa, para frear criação em massa e sondagem de e-mails.
    private final AttemptLimiter loginLimiter;
    private final AttemptLimiter signupLimiter;

    AuthController(AuthService service, AppProperties props) {
        this.service = service;
        this.loginLimiter = new AttemptLimiter(
                props.loginAttemptsPerMinute(),
                Duration.ofMinutes(1),
                "Muitas tentativas de login. Tente de novo em 1 minuto.",
                Clock.systemUTC());
        this.signupLimiter = new AttemptLimiter(
                props.signupAttemptsPerHour(),
                Duration.ofHours(1),
                "Muitas tentativas de cadastro. Tente de novo em 1 hora.",
                Clock.systemUTC());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    AuthResponse register(@Valid @RequestBody RegisterRequest request, HttpServletRequest http) {
        var ip = ClientIp.of(http);
        signupLimiter.check(ip);
        signupLimiter.record(ip);
        return service.register(request);
    }

    @PostMapping("/login")
    AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        var ip = ClientIp.of(http);
        loginLimiter.check(ip);
        try {
            var response = service.login(request);
            loginLimiter.reset(ip);
            return response;
        } catch (BadCredentialsException e) {
            loginLimiter.record(ip);
            throw e;
        }
    }
}
