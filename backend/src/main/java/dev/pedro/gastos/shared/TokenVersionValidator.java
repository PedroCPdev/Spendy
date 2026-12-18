package dev.pedro.gastos.shared;

import dev.pedro.gastos.users.UserRepository;
import java.util.UUID;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Aceita o token só se o claim "ver" bater com a versão atual do usuário no banco. "Sair" incrementa a versão, então
 * tokens antigos, sem "ver" ou de usuário apagado respondem 401.
 */
class TokenVersionValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2TokenValidatorResult REVOKED =
            OAuth2TokenValidatorResult.failure(new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "Token revogado", null));

    private final UserRepository users;

    TokenVersionValidator(UserRepository users) {
        this.users = users;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        if (!(jwt.getClaims().get("ver") instanceof Number version)) {
            return REVOKED;
        }
        UUID id;
        try {
            id = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException e) {
            return REVOKED;
        }
        return users.findTokenVersion(id)
                .filter(current -> current == version.intValue())
                .map(current -> OAuth2TokenValidatorResult.success())
                .orElse(REVOKED);
    }
}
