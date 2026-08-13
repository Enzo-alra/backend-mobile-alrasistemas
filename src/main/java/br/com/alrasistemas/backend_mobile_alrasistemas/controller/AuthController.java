package br.com.alrasistemas.backend_mobile_alrasistemas.controller;

import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AlterarSenhaRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AtualizarNomeRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.ContaResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.FuncionarioResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.LoginRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.LoginResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.security.UsuarioAutenticado;
import br.com.alrasistemas.backend_mobile_alrasistemas.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final String HEADER_VERSAO_APLICATIVO = "X-App-Version";

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        return authService.login(
                request,
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader(HttpHeaders.USER_AGENT),
                httpRequest.getHeader(HEADER_VERSAO_APLICATIVO)
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        authService.logout(usuario);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/deactivate")
    public ResponseEntity<Void> desativarConta(
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        authService.desativarConta(usuario);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public FuncionarioResponse me(
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        return authService.usuarioAtual(usuario);
    }

    @GetMapping("/account")
    public ContaResponse account(
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        return authService.contaAtual(usuario);
    }

    @PutMapping("/profile")
    public FuncionarioResponse atualizarPerfil(
            @Valid @RequestBody AtualizarNomeRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        return authService.atualizarNome(request, usuario);
    }

    @PutMapping("/password")
    public ResponseEntity<Void> alterarSenha(
            @Valid @RequestBody AlterarSenhaRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        authService.alterarSenha(request, usuario);
        return ResponseEntity.noContent().build();
    }
}
