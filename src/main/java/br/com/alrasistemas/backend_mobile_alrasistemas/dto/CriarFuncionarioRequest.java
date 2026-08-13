package br.com.alrasistemas.backend_mobile_alrasistemas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CriarFuncionarioRequest(
        @NotBlank @Size(max = 200) String nome,
        @NotBlank @Size(max = 100) String login,
        @NotBlank @Size(min = 8, max = 200) String senha,
        @NotNull Boolean administrador
) {
}

