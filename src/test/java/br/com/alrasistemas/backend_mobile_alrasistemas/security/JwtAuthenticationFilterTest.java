package br.com.alrasistemas.backend_mobile_alrasistemas.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthenticationFilterTest {

    private static final String SEGREDO =
            "segredo-de-teste-com-mais-de-32-caracteres";
    private static final Instant AGORA = Instant.parse("2026-08-07T12:00:00Z");

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void autenticaBearerValido() throws Exception {
        JwtTokenService tokenService = tokenService();
        UsuarioAutenticado usuario = new UsuarioAutenticado(
                1L,
                "SISTEMA-1",
                "usuario.teste",
                2L,
                false
        );
        UsuarioTokenValidator validator = mock(UsuarioTokenValidator.class);
        when(validator.validar(any())).thenReturn(Optional.of(usuario));
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                tokenService,
                validator
        );
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/protegido");
        request.addHeader(
                HttpHeaders.AUTHORIZATION,
                "Bearer " + tokenService.gerar(usuario)
        );

        filter.doFilter(
                request,
                new MockHttpServletResponse(),
                (req, res) -> assertEquals(
                        "usuario.teste",
                        SecurityContextHolder.getContext().getAuthentication().getName()
                )
        );
    }

    @Test
    void naoAutenticaBearerInvalido() throws Exception {
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                tokenService(),
                mock(UsuarioTokenValidator.class)
        );
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/protegido");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token-invalido");

        filter.doFilter(
                request,
                new MockHttpServletResponse(),
                (req, res) -> assertNull(
                        SecurityContextHolder.getContext().getAuthentication()
                )
        );
    }

    private JwtTokenService tokenService() {
        return new JwtTokenService(
                SEGREDO,
                300,
                Clock.fixed(AGORA, ZoneOffset.UTC)
        );
    }
}
