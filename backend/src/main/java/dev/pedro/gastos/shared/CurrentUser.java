package dev.pedro.gastos.shared;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/** O "sub" do JWT é o id do usuário. */
public final class CurrentUser {

    private CurrentUser() {}

    public static UUID id(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
