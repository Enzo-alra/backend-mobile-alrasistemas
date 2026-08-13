package br.com.alrasistemas.backend_mobile_alrasistemas.dto;

import br.com.alrasistemas.backend_mobile_alrasistemas.entity.StatusCadastro;
import jakarta.validation.constraints.NotNull;

public record AtualizarStatusRequest(@NotNull StatusCadastro status) {
}

