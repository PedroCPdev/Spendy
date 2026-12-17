package dev.pedro.gastos.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.pedro.gastos.auth.dto.LoginRequest;
import dev.pedro.gastos.auth.dto.RegisterRequest;
import dev.pedro.gastos.users.User;
import dev.pedro.gastos.users.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private final UserRepository users = Mockito.mock(UserRepository.class);
    private final PasswordEncoder encoder = Mockito.mock(PasswordEncoder.class);
    private final TokenService tokens = Mockito.mock(TokenService.class);
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, encoder, tokens);
        when(tokens.issue(any())).thenReturn("token");
        when(encoder.encode("senha1234")).thenReturn("hash");
    }

    @Test
    @DisplayName("AUTH-01: cadastra com e-mail normalizado e devolve token")
    void auth01_cadastraComEmailNormalizado() {
        when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = service.register(new RegisterRequest(" Pedro ", " Pedro@Mail.com ", "senha1234"));

        assertThat(response.token()).isEqualTo("token");
        assertThat(response.user().email()).isEqualTo("pedro@mail.com");
        assertThat(response.user().name()).isEqualTo("Pedro");
    }

    @Test
    @DisplayName("AUTH-02: rejeita e-mail já cadastrado")
    void auth02_rejeitaEmailDuplicado() {
        when(users.existsByEmail("pedro@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegisterRequest("Pedro", "pedro@mail.com", "senha1234")))
                .isInstanceOf(EmailInUseException.class);
        verify(users, never()).save(any());
    }

    @Test
    @DisplayName("AUTH-03: senha errada e e-mail inexistente dão o mesmo erro")
    void auth03_mesmaMensagemParaSenhaEEmailErrados() {
        var user = new User("Pedro", "pedro@mail.com", "hash");
        when(users.findByEmail("pedro@mail.com")).thenReturn(Optional.of(user));
        when(encoder.matches("errada", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new LoginRequest("pedro@mail.com", "errada")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("E-mail ou senha inválidos");
        assertThatThrownBy(() -> service.login(new LoginRequest("ninguem@mail.com", "senha1234")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("E-mail ou senha inválidos");
    }

    @Test
    @DisplayName("AUTH-03: login com senha certa devolve token")
    void auth03_loginComSenhaCerta() {
        var user = new User("Pedro", "pedro@mail.com", "hash");
        when(users.findByEmail("pedro@mail.com")).thenReturn(Optional.of(user));
        when(encoder.matches("senha1234", "hash")).thenReturn(true);

        assertThat(service.login(new LoginRequest("PEDRO@mail.com", "senha1234"))
                        .token())
                .isEqualTo("token");
    }
}
