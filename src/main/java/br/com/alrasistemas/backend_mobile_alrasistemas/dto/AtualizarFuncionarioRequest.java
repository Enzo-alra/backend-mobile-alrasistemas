package br.com.alrasistemas.backend_mobile_alrasistemas.dto;

import br.com.alrasistemas.backend_mobile_alrasistemas.entity.StatusCadastro;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AtualizarFuncionarioRequest(
        @NotBlank @Size(max = 200) String nome,
        @NotBlank @Size(max = 100) String login,
        @Size(min = 8, max = 200) String novaSenha,
        @NotNull Boolean administrador,
        @NotNull StatusCadastro status
) {
}

