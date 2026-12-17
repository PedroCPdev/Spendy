package dev.pedro.gastos.auth;

import dev.pedro.gastos.auth.dto.AuthResponse;
import dev.pedro.gastos.auth.dto.LoginRequest;
import dev.pedro.gastos.auth.dto.RegisterRequest;
import dev.pedro.gastos.users.User;
import dev.pedro.gastos.users.UserRepository;
import dev.pedro.gastos.users.UserResponse;
import java.util.Locale;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        var email = normalize(request.email());
        if (users.existsByEmail(email)) {
            throw new EmailInUseException();
        }
        var user = users.save(new User(request.name().trim(), email, passwordEncoder.encode(request.password())));
        return respond(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // Mesma mensagem para e-mail inexistente e senha errada: não revela quais e-mails existem.
        var user = users.findByEmail(normalize(request.email()))
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("E-mail ou senha inválidos"));
        return respond(user);
    }

    private AuthResponse respond(User user) {
        return new AuthResponse(tokens.issue(user), UserResponse.from(user));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
