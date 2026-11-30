package org.campuslab.bff.config;

import org.campuslab.bff.security.AudienceValidator;
import org.campuslab.bff.security.JwtProperties;
import org.springframework.boot.autoconfigure.security.oauth2.resource.OAuth2ResourceServerProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.util.List;

/**
 * Decoder de los access tokens de Azure AD. Verifica la firma con las claves públicas
 * del tenant y exige: vigencia, issuer, audience y el scope de la API.
 */
@Configuration
public class JwtDecoderConfig {

    @Bean
    JwtDecoder jwtDecoder(OAuth2ResourceServerProperties resourceServer, JwtProperties jwtProperties) {
        OAuth2ResourceServerProperties.Jwt jwt = resourceServer.getJwt();
        // Con jwk-set-uri las claves se descargan al validar el primer token, no al arrancar
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwt.getJwkSetUri()).build();
        decoder.setJwtValidator(tokenValidator(jwt.getIssuerUri(), jwtProperties));
        return decoder;
    }

    static OAuth2TokenValidator<Jwt> tokenValidator(String issuer, JwtProperties jwtProperties) {
        String requiredScope = jwtProperties.getRequiredScope();
        return new DelegatingOAuth2TokenValidator<>(
                // vigencia (exp / nbf) + issuer
                JwtValidators.createDefaultWithIssuer(issuer),
                new AudienceValidator(jwtProperties.getAudiences()),
                new JwtClaimValidator<String>("scp",
                        scopes -> scopes != null && List.of(scopes.split(" ")).contains(requiredScope)));
    }
}
