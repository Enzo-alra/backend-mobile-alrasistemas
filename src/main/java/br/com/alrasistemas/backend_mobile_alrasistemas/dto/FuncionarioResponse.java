package br.com.alrasistemas.backend_mobile_alrasistemas.dto;

import br.com.alrasistemas.backend_mobile_alrasistemas.entity.StatusCadastro;
import java.time.Instant;

public record FuncionarioResponse(
        Long idFuncionario,
        String nome,
        String login,
        String idSistema,
        Boolean administrador,
        StatusCadastro status,
        Instant criadoEm,
        Instant atualizadoEm
) {
}

