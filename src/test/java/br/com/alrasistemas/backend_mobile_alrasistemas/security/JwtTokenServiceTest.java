package br.com.alrasistemas.backend_mobile_alrasistemas.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.jsonwebtoken.ExpiredJwtException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class JwtTokenServiceTest {

    private static final String SEGREDO =
            "segredo-de-teste-com-mais-de-32-caracteres";
    private static final Instant AGORA = Instant.parse("2026-08-07T12:00:00Z");

    @Test
    void geraEValidaToken() {
        JwtTokenService service = serviceComRelogio(AGORA, 300);

        String token = service.gerar("usuario.teste");

        assertEquals("usuario.teste", service.validarEExtrairUsuario(token));
    }

    @Test
    void preservaClaimsDoUsuarioAutenticado() {
        JwtTokenService service = serviceComRelogio(AGORA, 300);
        UsuarioAutenticado usuario = new UsuarioAutenticado(
                10L,
                "SISTEMA-1",
                "admin",
                20L,
                true
        );

        UsuarioAutenticado validado = service.validar(service.gerar(usuario));

        assertEquals(usuario, validado);
    }

    @Test
    void rejeitaTokenExpirado() {
        JwtTokenService emissor = serviceComRelogio(AGORA, 1);
        String token = emissor.gerar("usuario.teste");
        JwtTokenService validador = serviceComRelogio(AGORA.plusSeconds(2), 300);

        assertThrows(
                ExpiredJwtException.class,
                () -> validador.validarEExtrairUsuario(token)
        );
    }

    @Test
    void rejeitaSegredoCurto() {
        assertThrows(
                IllegalStateException.class,
                () -> new JwtTokenService("segredo-curto", 300, Clock.systemUTC())
        );
    }

    @Test
    void rejeitaUsuarioVazio() {
        JwtTokenService service = serviceComRelogio(AGORA, 300);

        assertThrows(IllegalArgumentException.class, () -> service.gerar(" "));
    }

    private JwtTokenService serviceComRelogio(Instant instante, long expiracaoSegundos) {
        return new JwtTokenService(
                SEGREDO,
                expiracaoSegundos,
                Clock.fixed(instante, ZoneOffset.UTC)
        );
    }
}
