package br.com.alrasistemas.backend_mobile_alrasistemas.controller;

import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AcessoResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.PaginaResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.security.UsuarioAutenticado;
import br.com.alrasistemas.backend_mobile_alrasistemas.service.AcessoService;
import java.time.Instant;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/acessos")
public class AcessoController {

    private final AcessoService acessoService;

    public AcessoController(AcessoService acessoService) {
        this.acessoService = acessoService;
    }

    @GetMapping
    public PaginaResponse<AcessoResponse> listar(
            @RequestParam(required = false) Long idFuncionario,
            @RequestParam(required = false) Boolean sucesso,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant inicio,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fim,
            @PageableDefault(
                    size = 20,
                    sort = "horario",
                    direction = Sort.Direction.DESC
            ) Pageable pageable,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        return PaginaResponse.from(acessoService.listar(
                idFuncionario,
                sucesso,
                inicio,
                fim,
                pageable,
                usuario
        ));
    }

    @GetMapping("/{idAcesso}")
    public AcessoResponse buscar(
            @PathVariable Long idAcesso,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        return acessoService.buscar(idAcesso, usuario);
    }
}
