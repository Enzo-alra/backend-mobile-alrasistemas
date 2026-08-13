package br.com.alrasistemas.backend_mobile_alrasistemas.service;

import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AcessoResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.AcessoEntity;
import org.springframework.stereotype.Component;

@Component
public class AcessoMapper {

    public AcessoResponse toResponse(AcessoEntity acesso) {
        return new AcessoResponse(
                acesso.getIdAcesso(),
                acesso.getIdFuncionario(),
                acesso.getIdSistema(),
                acesso.getLoginInformado(),
                acesso.getIpAcesso() == null
                        ? null
                        : acesso.getIpAcesso().getHostAddress(),
                acesso.getHorario(),
                acesso.getHorarioSaida(),
                acesso.getSucesso(),
                acesso.getUserAgent(),
                acesso.getVersaoAplicativo(),
                acesso.getMotivoFalha()
        );
    }
}

