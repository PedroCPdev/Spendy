package dev.pedro.gastos.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.pedro.gastos.auth.dto.LoginRequest;
import dev.pedro.gastos.auth.dto.RegisterRequest;
import dev.pedro.gastos.shared.AppProperties;
import dev.pedro.gastos.shared.FieldValidationException;
import dev.pedro.gastos.users.User;
import dev.pedro.gastos.users.UserRepository;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private final UserRepository users = Mockito.mock(UserRepository.class);
    private final PasswordEncoder encoder = Mockito.mock(PasswordEncoder.class);
    private final TokenService tokens = Mockito.mock(TokenService.class);
    private AuthService service;

    private static AppProperties props(String allowedEmails) {
        return new AppProperties("x".repeat(32), Duration.ofDays(7), "http://localhost:5173", allowedEmails, 5, 5);
    }

    @BeforeEach
    void setUp() {
        when(encoder.encode("senha-ficticia-para-tempo-constante")).thenReturn("hash-ficticio");
        when(encoder.encode("senha1234")).thenReturn("hash");
        when(tokens.issue(any())).thenReturn("token");
        service = new AuthService(users, encoder, tokens, props("*"));
    }

    @Test
    @DisplayName("AUTH-01: cadastra com e-mail normalizado e devolve token")
    void auth01_cadastraComEmailNormalizado() {
        when(users.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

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
        verify(users, never()).saveAndFlush(any());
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
    @DisplayName("AUTH-02: cadastro simultâneo que bate na constraint unique vira e-mail em uso")
    void auth02_corridaNoCadastroViraEmailEmUso() {
        when(users.saveAndFlush(any(User.class))).thenThrow(new DataIntegrityViolationException("unique"));

        assertThatThrownBy(() -> service.register(new RegisterRequest("Pedro", "pedro@mail.com", "senha1234")))
                .isInstanceOf(EmailInUseException.class);
    }

    @Test
    @DisplayName("AUTH-03: e-mail inexistente também roda o bcrypt")
    void auth03_emailInexistenteRodaBcrypt() {
        when(users.findByEmail("ninguem@mail.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("ninguem@mail.com", "senha1234")))
                .isInstanceOf(BadCredentialsException.class);
        verify(encoder).matches("senha1234", "hash-ficticio");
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

    @Test
    @DisplayName("SEC-02: com ALLOWED_EMAILS definido, recusa e-mail fora da lista")
    void sec02_recusaEmailForaDaLista() {
        service = new AuthService(users, encoder, tokens, props("pedro@mail.com, ana@mail.com"));

        assertThatThrownBy(() -> service.register(new RegisterRequest("Bia", "bia@mail.com", "senha1234")))
                .isInstanceOf(FieldValidationException.class)
                .hasMessage("Cadastro não liberado para este e-mail")
                .extracting("field")
                .isEqualTo("email");
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("SEC-02: ALLOWED_EMAILS vazio fecha o cadastro")
    void sec02_listaVaziaFechaCadastro() {
        service = new AuthService(users, encoder, tokens, props(""));

        assertThatThrownBy(() -> service.register(new RegisterRequest("Bia", "bia@mail.com", "senha1234")))
                .isInstanceOf(FieldValidationException.class)
                .hasMessage("Cadastro não liberado para este e-mail");
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("SEC-02: e-mail da lista cadastra, sem diferenciar maiúsculas")
    void sec02_aceitaEmailDaLista() {
        service = new AuthService(users, encoder, tokens, props("Pedro@Mail.com"));
        when(users.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = service.register(new RegisterRequest("Pedro", " pedro@mail.COM ", "senha1234"));

        assertThat(response.user().email()).isEqualTo("pedro@mail.com");
    }
}
