package br.com.alrasistemas.backend_mobile_alrasistemas.repository;

import br.com.alrasistemas.backend_mobile_alrasistemas.entity.AcessoEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AcessoRepository extends
        JpaRepository<AcessoEntity, Long>,
        JpaSpecificationExecutor<AcessoEntity> {

    Optional<AcessoEntity> findByIdAcessoAndHorarioSaidaIsNullAndSucessoTrue(
            Long idAcesso
    );

    List<AcessoEntity> findAllByIdFuncionarioAndIdSistemaAndHorarioSaidaIsNullAndSucessoTrue(
            Long idFuncionario,
            String idSistema
    );
}
