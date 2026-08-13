package br.com.alrasistemas.backend_mobile_alrasistemas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AtualizarLoginRequest(
        @NotBlank @Size(max = 100) String login
) {
}
