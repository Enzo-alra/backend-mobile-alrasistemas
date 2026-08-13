package br.com.alrasistemas.backend_mobile_alrasistemas.repository;

import br.com.alrasistemas.backend_mobile_alrasistemas.entity.DadosEmpresaEntity;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.EmpresaNomeResponse;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DadosEmpresaRepository extends JpaRepository<DadosEmpresaEntity, String> {

    Optional<DadosEmpresaEntity> findByIdSistema(String idSistema);

    @Query("""
            select new br.com.alrasistemas.backend_mobile_alrasistemas.dto.EmpresaNomeResponse(
                empresa.idSistema,
                empresa.nome
            )
              from DadosEmpresaEntity empresa
             where empresa.idSistema in :idsSistema
             order by empresa.nome, empresa.idSistema
            """)
    List<EmpresaNomeResponse> buscarNomesPorIdsSistema(
            @Param("idsSistema") Collection<String> idsSistema
    );
}
