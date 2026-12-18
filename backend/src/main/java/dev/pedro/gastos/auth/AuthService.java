package dev.pedro.gastos.auth;

import dev.pedro.gastos.auth.dto.AuthResponse;
import dev.pedro.gastos.auth.dto.LoginRequest;
import dev.pedro.gastos.auth.dto.RegisterRequest;
import dev.pedro.gastos.shared.AppProperties;
import dev.pedro.gastos.shared.FieldValidationException;
import dev.pedro.gastos.users.User;
import dev.pedro.gastos.users.UserRepository;
import dev.pedro.gastos.users.UserResponse;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    private final AppProperties props;
    // Hash usado quando o e-mail não existe: o bcrypt roda igual e o tempo de resposta não revela o cadastro.
    private final String dummyHash;

    public AuthService(
            UserRepository users, PasswordEncoder passwordEncoder, TokenService tokens, AppProperties props) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.props = props;
        this.dummyHash = passwordEncoder.encode("senha-ficticia-para-tempo-constante");
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        var email = normalize(request.email());
        if (!props.signupAllowed(email)) {
            throw new FieldValidationException("email", "Cadastro não liberado para este e-mail");
        }
        if (users.existsByEmail(email)) {
            throw new EmailInUseException();
        }
        var user = new User(request.name().trim(), email, passwordEncoder.encode(request.password()));
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // Dois cadastros simultâneos com o mesmo e-mail: a constraint unique decide.
            throw new EmailInUseException();
        }
        return respond(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // Mesma mensagem e mesmo custo de bcrypt para e-mail inexistente e senha errada.
        var user = users.findByEmail(normalize(request.email()));
        var hash = user.map(User::getPasswordHash).orElse(dummyHash);
        var matches = passwordEncoder.matches(request.password(), hash);
        if (user.isEmpty() || !matches) {
            throw new BadCredentialsException("E-mail ou senha inválidos");
        }
        return respond(user.get());
    }

    private AuthResponse respond(User user) {
        return new AuthResponse(tokens.issue(user), UserResponse.from(user));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
