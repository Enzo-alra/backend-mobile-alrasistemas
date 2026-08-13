package br.com.alrasistemas.backend_mobile_alrasistemas.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private static final int TAMANHO_MINIMO_SEGREDO_HS256 = 32;

    private final Key secretKey;
    private final long expiracaoSegundos;
    private final Clock clock;

    @Autowired
    public JwtTokenService(
            @Value("${app.security.jwt.secret}") String segredoJwt,
            @Value("${app.security.jwt.expiration-seconds:3600}") long expiracaoSegundos
    ) {
        this(segredoJwt, expiracaoSegundos, Clock.systemUTC());
    }

    JwtTokenService(String segredoJwt, long expiracaoSegundos, Clock clock) {
        byte[] segredoBytes = Objects.requireNonNull(
                segredoJwt,
                "app.security.jwt.secret deve ser informado."
        ).getBytes(StandardCharsets.UTF_8);

        if (segredoBytes.length < TAMANHO_MINIMO_SEGREDO_HS256) {
            throw new IllegalStateException(
                    "app.security.jwt.secret deve ter pelo menos 32 caracteres."
            );
        }
        if (expiracaoSegundos <= 0) {
            throw new IllegalStateException(
                    "app.security.jwt.expiration-seconds deve ser maior que zero."
            );
        }

        this.secretKey = Keys.hmacShaKeyFor(segredoBytes);
        this.expiracaoSegundos = expiracaoSegundos;
        this.clock = Objects.requireNonNull(clock);
    }

    public String gerar(String usuario) {
        if (usuario == null || usuario.isBlank()) {
            throw new IllegalArgumentException("O usuario do token deve ser informado.");
        }

        Instant agora = clock.instant();
        return Jwts.builder()
                .setSubject(usuario)
                .setIssuedAt(Date.from(agora))
                .setExpiration(Date.from(agora.plusSeconds(expiracaoSegundos)))
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public String gerar(UsuarioAutenticado usuario) {
        if (usuario == null
                || usuario.idFuncionario() == null
                || usuario.idSistema() == null
                || usuario.login() == null
                || usuario.idAcesso() == null) {
            throw new IllegalArgumentException("Os dados do usuario autenticado sao obrigatorios.");
        }

        Instant agora = clock.instant();
        return Jwts.builder()
                .setSubject(usuario.login())
                .claim("idFuncionario", usuario.idFuncionario())
                .claim("idSistema", usuario.idSistema())
                .claim("idAcesso", usuario.idAcesso())
                .claim("administrador", usuario.administrador())
                .setIssuedAt(Date.from(agora))
                .setExpiration(Date.from(agora.plusSeconds(expiracaoSegundos)))
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public String validarEExtrairUsuario(String token) {
        return validar(token).login();
    }

    public UsuarioAutenticado validar(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .setClock(() -> Date.from(clock.instant()))
                .build()
                .parseClaimsJws(token)
                .getBody();

        String usuario = claims.getSubject();
        if (usuario == null || usuario.isBlank()) {
            throw new IllegalArgumentException("JWT sem subject.");
        }

        return new UsuarioAutenticado(
                numeroLong(claims.get("idFuncionario")),
                claims.get("idSistema", String.class),
                usuario,
                numeroLong(claims.get("idAcesso")),
                Boolean.TRUE.equals(claims.get("administrador", Boolean.class))
        );
    }

    public long getExpiracaoSegundos() {
        return expiracaoSegundos;
    }

    private Long numeroLong(Object valor) {
        return valor instanceof Number numero ? numero.longValue() : null;
    }
}
