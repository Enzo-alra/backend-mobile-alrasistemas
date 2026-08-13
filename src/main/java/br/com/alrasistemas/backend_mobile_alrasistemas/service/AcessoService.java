package br.com.alrasistemas.backend_mobile_alrasistemas.service;

import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AcessoResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.AcessoEntity;
import br.com.alrasistemas.backend_mobile_alrasistemas.exception.ApiException;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.AcessoRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.security.UsuarioAutenticado;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcessoService {

    private final AcessoRepository acessoRepository;
    private final AcessoMapper mapper;

    public AcessoService(AcessoRepository acessoRepository, AcessoMapper mapper) {
        this.acessoRepository = acessoRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public Page<AcessoResponse> listar(
            Long idFuncionario,
            Boolean sucesso,
            Instant inicio,
            Instant fim,
            Pageable pageable,
            UsuarioAutenticado usuario
    ) {
        validarAdministrador(usuario);
        Specification<AcessoEntity> specification = (root, query, cb) ->
                cb.equal(root.get("idSistema"), usuario.idSistema());
        if (idFuncionario != null) {
            specification = specification.and((root, query, cb) ->
                    cb.equal(root.get("idFuncionario"), idFuncionario));
        }
        if (sucesso != null) {
            specification = specification.and((root, query, cb) ->
                    cb.equal(root.get("sucesso"), sucesso));
        }
        if (inicio != null) {
            specification = specification.and((root, query, cb) ->
                    cb.greaterThanOrEqualTo(root.get("horario"), inicio));
        }
        if (fim != null) {
            specification = specification.and((root, query, cb) ->
                    cb.lessThanOrEqualTo(root.get("horario"), fim));
        }
        return acessoRepository.findAll(specification, pageable).map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public AcessoResponse buscar(Long idAcesso, UsuarioAutenticado usuario) {
        validarAdministrador(usuario);
        AcessoEntity acesso = acessoRepository.findById(idAcesso)
                .filter(item -> item.getIdSistema().equals(usuario.idSistema()))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Acesso nao encontrado."
                ));
        return mapper.toResponse(acesso);
    }

    private void validarAdministrador(UsuarioAutenticado usuario) {
        if (usuario == null || !usuario.administrador()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Acesso restrito a administradores.");
        }
    }
}

