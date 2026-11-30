package org.campuslab.bff.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Responde 401 en JSON cuando la request no trae un JWT valido (ausente,
 * mal formado, expirado, firma invalida, issuer o audience incorrectos).
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final Logger log = LoggerFactory.getLogger(RestAuthenticationEntryPoint.class);

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                          AuthenticationException authException) throws IOException {
        // El motivo del rechazo queda solo en el log: contarlo al cliente ayuda a quien prueba tokens falsos
        log.debug("401 en {}: {}", request.getRequestURI(), authException.getMessage());
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE,
                authException instanceof OAuth2AuthenticationException ? "Bearer error=\"invalid_token\"" : "Bearer");
        SecurityErrorResponseWriter.write(
                request,
                response,
                HttpStatus.UNAUTHORIZED,
                "No autorizado: token JWT ausente o invalido");
    }
}
