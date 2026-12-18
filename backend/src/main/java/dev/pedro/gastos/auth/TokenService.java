package dev.pedro.gastos.auth;

import dev.pedro.gastos.shared.AppProperties;
import dev.pedro.gastos.users.User;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final AppProperties props;

    public TokenService(JwtEncoder encoder, AppProperties props) {
        this.encoder = encoder;
        this.props = props;
    }

    public String issue(User user) {
        var now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer("gastos")
                .issuedAt(now)
                .expiresAt(now.plus(props.jwtTtl()))
                .subject(user.getId().toString())
                .claim("name", user.getName())
                .claim("ver", user.getTokenVersion())
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
