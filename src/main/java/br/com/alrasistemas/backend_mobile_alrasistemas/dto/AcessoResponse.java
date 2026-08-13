package br.com.alrasistemas.backend_mobile_alrasistemas.dto;

import java.time.Instant;

public record AcessoResponse(
        Long idAcesso,
        Long idFuncionario,
        String idSistema,
        String loginInformado,
        String ipAcesso,
        Instant horario,
        Instant horarioSaida,
        Boolean sucesso,
        String userAgent,
        String versaoAplicativo,
        String motivoFalha
) {
}

