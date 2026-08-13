package br.com.alrasistemas.backend_mobile_alrasistemas.dto;

public record LoginResponse(
        String token,
        String tipo,
        long expiraEmSegundos,
        Long idAcesso,
        FuncionarioResponse funcionario
) {
}

