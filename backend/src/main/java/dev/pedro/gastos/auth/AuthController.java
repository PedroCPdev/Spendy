package dev.pedro.gastos.auth;

import dev.pedro.gastos.auth.dto.AuthResponse;
import dev.pedro.gastos.auth.dto.LoginRequest;
import dev.pedro.gastos.auth.dto.RegisterRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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
    private final LoginRateLimiter limiter;

    AuthController(AuthService service, LoginRateLimiter limiter) {
        this.service = service;
        this.limiter = limiter;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return service.register(request);
    }

    @PostMapping("/login")
    AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        var ip = ClientIp.of(http);
        limiter.check(ip);
        try {
            var response = service.login(request);
            limiter.reset(ip);
            return response;
        } catch (BadCredentialsException e) {
            limiter.recordFailure(ip);
            throw e;
        }
    }
}
