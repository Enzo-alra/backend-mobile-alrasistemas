package br.com.alrasistemas.backend_mobile_alrasistemas.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIXO_BEARER = "Bearer ";

    private final JwtTokenService jwtTokenService;
    private final UsuarioTokenValidator usuarioTokenValidator;

    public JwtAuthenticationFilter(
            JwtTokenService jwtTokenService,
            UsuarioTokenValidator usuarioTokenValidator
    ) {
        this.jwtTokenService = jwtTokenService;
        this.usuarioTokenValidator = usuarioTokenValidator;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authorization != null
                && authorization.startsWith(PREFIXO_BEARER)
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            autenticar(authorization.substring(PREFIXO_BEARER.length()));
        }

        filterChain.doFilter(request, response);
    }

    private void autenticar(String token) {
        try {
            usuarioTokenValidator.validar(jwtTokenService.validar(token))
                    .ifPresent(this::autenticar);
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
        }
    }

    private void autenticar(UsuarioAutenticado usuario) {
            List<SimpleGrantedAuthority> authorities = usuario.administrador()
                    ? List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))
                    : List.of();
            var authentication = new UsernamePasswordAuthenticationToken(
                    usuario,
                    null,
                    authorities
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
