package org.campuslab.bff.config;

import org.campuslab.bff.security.JwtProperties;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

/** Reglas que debe cumplir un token para que el BFF lo acepte. */
class JwtDecoderConfigTest {

    private static final String ISSUER = "https://login.microsoftonline.com/tenant/v2.0";
    private static final String CLIENT_ID = "34af23ca-2be7-4f00-93bb-a6e711c38dba";

    private final OAuth2TokenValidator<Jwt> validator = JwtDecoderConfig.tokenValidator(ISSUER, properties());

    @Test
    void aceptaUnAccessTokenCorrecto() {
        assertThat(accepts(token -> { })).isTrue();
    }

    @Test
    void aceptaElScopeEntreVarios() {
        assertThat(accepts(token -> token.claim("scp", "otro.scope access_as_user"))).isTrue();
    }

    @Test
    void rechazaOtroAudience() {
        assertThat(accepts(token -> token.audience(List.of("otra-aplicacion")))).isFalse();
    }

    @Test
    void rechazaOtroIssuer() {
        assertThat(accepts(token -> token.issuer("https://sts.windows.net/tenant/"))).isFalse();
    }

    @Test
    void rechazaUnTokenVencido() {
        assertThat(accepts(token -> token
                .issuedAt(Instant.now().minusSeconds(7200))
                .expiresAt(Instant.now().minusSeconds(3600)))).isFalse();
    }

    @Test
    void rechazaElIdTokenPorqueNoTraeScope() {
        assertThat(accepts(token -> token.claims(claims -> claims.remove("scp")))).isFalse();
    }

    @Test
    void rechazaUnScopeDistinto() {
        assertThat(accepts(token -> token.claim("scp", "User.Read access_as_user_x"))).isFalse();
    }

    private boolean accepts(Consumer<Jwt.Builder> change) {
        Jwt.Builder builder = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .issuer(ISSUER)
                .audience(List.of(CLIENT_ID))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(600))
                .subject("user-1")
                .claim("scp", "access_as_user");
        change.accept(builder);
        return !validator.validate(builder.build()).hasErrors();
    }

    private static JwtProperties properties() {
        JwtProperties properties = new JwtProperties();
        properties.setAudiences(List.of(CLIENT_ID));
        return properties;
    }
}
