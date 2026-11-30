package org.campuslab.bff.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifica el comportamiento del filtro de seguridad de punta a punta.
 *
 * Se mockea {@link JwtDecoder} para que el contexto no intente resolver el
 * decoder real definido en {@code JwtDecoderConfig}; los tests que usan un token valido lo
 * inyectan directamente con el post-processor {@code jwt()} de
 * spring-security-test, que no pasa por el decoder.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void requestWithoutTokenIsRejectedWithJsonUnauthorizedBody() throws Exception {
        mockMvc.perform(get("/api/bookings"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/bookings"));
    }

    @Test
    void invalidTokenIsRejectedWithTheSameBodyAndWithoutRevealingTheReason() throws Exception {
        when(jwtDecoder.decode("token-vencido")).thenThrow(new BadJwtException("Jwt expired at 2026-01-01"));

        mockMvc.perform(get("/api/bookings").header(HttpHeaders.AUTHORIZATION, "Bearer token-vencido"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\""))
                .andExpect(jsonPath("$.message").value("No autorizado: token JWT ausente o invalido"))
                .andExpect(content().string(not(containsString("expired"))));
    }

    @Test
    void validJwtWithoutTheRequiredRoleIsRejectedWithJsonForbiddenBody() throws Exception {
        mockMvc.perform(get("/api/audit")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ESTUDIANTE"))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void requestWithValidJwtPassesTheSecurityFilterChain() throws Exception {
        // 404 (ruta autenticada sin controller mapeado) en vez de 401/403 confirma
        // que la request supero la autenticacion. Antes se usaba /api/bookings,
        // pero hoy ese endpoint tiene controller (BookingApiController) y el test
        // fallaba porque la llamada Feign no llega a nada en el contexto de tests.
        mockMvc.perform(get("/api/ruta-sin-controller-para-el-test")
                        .with(jwt().jwt(builder -> builder.claim("roles", List.of("ESTUDIANTE")))))
                .andExpect(status().isNotFound());
    }
}
