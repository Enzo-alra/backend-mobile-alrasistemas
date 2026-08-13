package br.com.alrasistemas.backend_mobile_alrasistemas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BootstrapFuncionarioRequest(
        @NotBlank @Size(max = 100) String idSistema,
        @NotBlank @Size(max = 200) String nome,
        @NotBlank @Size(max = 100) String login,
        @NotBlank @Size(min = 8, max = 200) String senha
) {
}

