package br.com.alrasistemas.backend_mobile_alrasistemas.controller;

import br.com.alrasistemas.backend_mobile_alrasistemas.dto.EmpresaContaResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.EmpresaNomeRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.EmpresasNomesResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.security.UsuarioAutenticado;
import br.com.alrasistemas.backend_mobile_alrasistemas.service.EmpresaService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/empresas")
public class EmpresaController {

    private final EmpresaService empresaService;

    public EmpresaController(EmpresaService empresaService) {
        this.empresaService = empresaService;
    }

    @PostMapping("/nomes")
    public EmpresasNomesResponse buscarNomes(
            @Valid @RequestBody EmpresaNomeRequest request,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        return empresaService.buscarNomes(request);
    }

    @PutMapping(value = "/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public EmpresaContaResponse atualizarFoto(
            @RequestPart("foto") MultipartFile foto,
            @AuthenticationPrincipal UsuarioAutenticado usuario
    ) {
        return empresaService.atualizarFoto(foto, usuario);
    }
}
