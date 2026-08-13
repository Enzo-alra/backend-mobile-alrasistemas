package br.com.alrasistemas.backend_mobile_alrasistemas.controller;

import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AtualizarFuncionarioRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AtualizarLoginRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AtualizarStatusRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.BootstrapFuncionarioRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.CriarFuncionarioRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.FuncionarioResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.PaginaResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.StatusCadastro;
import br.com.alrasistemas.backend_mobile_alrasistemas.security.UsuarioAutenticado;
import br.com.alrasistemas.backend_mobile_alrasistemas.service.FuncionarioService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/funcionarios")
public class FuncionarioController {

    private final FuncionarioService funcionarioService;

    public FuncionarioController(FuncionarioService funcionarioService) {
        this.funcionarioService = funcionarioService;
    }

    @PostMapping("/bootstrap")
    public ResponseEntity<FuncionarioResponse> bootstrap(
            @Valid @RequestBody BootstrapFuncionarioRequest request
    ) {
        FuncionarioResponse funcionario = funcionarioService.bootstrap(request);
        return ResponseEntity
                .created(URI.create("/funcionarios/" + funcionario.idFuncionario()))
                .body(funcionario);
    }

    @PostMapping
    public ResponseEntity<FuncionarioResponse> criar(
            @Valid @RequestBody CriarFuncionarioRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        FuncionarioResponse funcionario = funcionarioService.criar(request, usuario);
        return ResponseEntity
                .created(URI.create("/funcionarios/" + funcionario.idFuncionario()))
                .body(funcionario);
    }

    @GetMapping
    public PaginaResponse<FuncionarioResponse> listar(
            @RequestParam(required = false) StatusCadastro status,
            @PageableDefault(size = 20, sort = "nome") Pageable pageable,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        return PaginaResponse.from(funcionarioService.listar(status, pageable, usuario));
    }

    @GetMapping("/{idFuncionario}")
    public FuncionarioResponse buscar(
            @PathVariable Long idFuncionario,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        return funcionarioService.buscar(idFuncionario, usuario);
    }

    @PutMapping("/{idFuncionario}")
    public FuncionarioResponse atualizar(
            @PathVariable Long idFuncionario,
            @Valid @RequestBody AtualizarFuncionarioRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        return funcionarioService.atualizar(idFuncionario, request, usuario);
    }

    @PatchMapping("/{idFuncionario}/login")
    public FuncionarioResponse atualizarLogin(
            @PathVariable Long idFuncionario,
            @Valid @RequestBody AtualizarLoginRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        return funcionarioService.atualizarLogin(idFuncionario, request, usuario);
    }

    @PatchMapping("/{idFuncionario}/status")
    public FuncionarioResponse atualizarStatus(
            @PathVariable Long idFuncionario,
            @Valid @RequestBody AtualizarStatusRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        return funcionarioService.atualizarStatus(idFuncionario, request, usuario);
    }
}
