package br.com.alrasistemas.backend_mobile_alrasistemas.service;

import br.com.alrasistemas.backend_mobile_alrasistemas.dto.FuncionarioResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.FuncionarioLoginEntity;
import org.springframework.stereotype.Component;

@Component
public class FuncionarioMapper {

    public FuncionarioResponse toResponse(FuncionarioLoginEntity funcionario) {
        return new FuncionarioResponse(
                funcionario.getIdFuncionario(),
                funcionario.getNome(),
                funcionario.getLogin(),
                funcionario.getIdSistema(),
                funcionario.getAdministrador(),
                funcionario.getStatus(),
                funcionario.getCriadoEm(),
                funcionario.getAtualizadoEm()
        );
    }
}

