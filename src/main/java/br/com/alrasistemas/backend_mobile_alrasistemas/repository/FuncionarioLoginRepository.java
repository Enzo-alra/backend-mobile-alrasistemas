package br.com.alrasistemas.backend_mobile_alrasistemas.repository;

import br.com.alrasistemas.backend_mobile_alrasistemas.entity.FuncionarioLoginEntity;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.StatusCadastro;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FuncionarioLoginRepository
        extends JpaRepository<FuncionarioLoginEntity, Long> {

    Optional<FuncionarioLoginEntity> findByIdSistemaAndLoginIgnoreCase(
            String idSistema,
            String login
    );

    boolean existsByIdSistema(String idSistema);

    Page<FuncionarioLoginEntity> findByIdSistema(String idSistema, Pageable pageable);

    Page<FuncionarioLoginEntity> findByIdSistemaAndStatus(
            String idSistema,
            StatusCadastro status,
            Pageable pageable
    );

    long countByIdSistemaAndAdministradorTrueAndStatus(
            String idSistema,
            StatusCadastro status
    );
}
