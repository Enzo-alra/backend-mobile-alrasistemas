package br.com.alrasistemas.backend_mobile_alrasistemas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AlterarSenhaRequest(
        @NotBlank @Size(max = 200) String senhaAtual,
        @NotBlank @Size(min = 8, max = 200) String novaSenha,
        @NotBlank @Size(min = 8, max = 200) String confirmacaoNovaSenha
) {
}
