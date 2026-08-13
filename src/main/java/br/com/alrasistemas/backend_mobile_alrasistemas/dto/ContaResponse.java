package br.com.alrasistemas.backend_mobile_alrasistemas.dto;

import br.com.alrasistemas.backend_mobile_alrasistemas.entity.StatusMultilojas;

public record ContaResponse(
        FuncionarioResponse funcionario,
        StatusMultilojas statusMultilojas,
        EmpresaContaResponse empresa
) {
}
