package br.com.alrasistemas.backend_mobile_alrasistemas.service;

import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AtualizarFuncionarioRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AtualizarLoginRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AtualizarStatusRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.BootstrapFuncionarioRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.CriarFuncionarioRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.FuncionarioResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.FuncionarioLoginEntity;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.StatusCadastro;
import br.com.alrasistemas.backend_mobile_alrasistemas.exception.ApiException;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.DadosEmpresaRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.AcessoRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.FuncionarioLoginRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.security.UsuarioAutenticado;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FuncionarioService {

    private final FuncionarioLoginRepository funcionarioRepository;
    private final DadosEmpresaRepository empresaRepository;
    private final AcessoRepository acessoRepository;
    private final PasswordEncoder passwordEncoder;
    private final FuncionarioMapper mapper;
    private final boolean bootstrapEnabled;

    public FuncionarioService(
            FuncionarioLoginRepository funcionarioRepository,
            DadosEmpresaRepository empresaRepository,
            AcessoRepository acessoRepository,
            PasswordEncoder passwordEncoder,
            FuncionarioMapper mapper,
            @Value("${app.security.bootstrap.enabled:false}") boolean bootstrapEnabled
    ) {
        this.funcionarioRepository = funcionarioRepository;
        this.empresaRepository = empresaRepository;
        this.acessoRepository = acessoRepository;
        this.passwordEncoder = passwordEncoder;
        this.mapper = mapper;
        this.bootstrapEnabled = bootstrapEnabled;
    }

    @Transactional
    public FuncionarioResponse bootstrap(BootstrapFuncionarioRequest request) {
        if (!bootstrapEnabled) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Bootstrap de funcionario desabilitado.");
        }

        String idSistema = normalizar(request.idSistema());
        validarEmpresa(idSistema);
        if (funcionarioRepository.existsByIdSistema(idSistema)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "A empresa ja possui funcionario cadastrado."
            );
        }

        FuncionarioLoginEntity funcionario = novoFuncionario(
                idSistema,
                request.nome(),
                request.login(),
                request.senha(),
                true
        );
        return mapper.toResponse(funcionarioRepository.save(funcionario));
    }

    @Transactional
    public FuncionarioResponse criar(
            CriarFuncionarioRequest request,
            UsuarioAutenticado usuario
    ) {
        validarAdministrador(usuario);
        FuncionarioLoginEntity funcionario = novoFuncionario(
                usuario.idSistema(),
                request.nome(),
                request.login(),
                request.senha(),
                request.administrador()
        );
        return mapper.toResponse(funcionarioRepository.save(funcionario));
    }

    @Transactional(readOnly = true)
    public Page<FuncionarioResponse> listar(
            StatusCadastro status,
            Pageable pageable,
            UsuarioAutenticado usuario
    ) {
        validarAdministrador(usuario);
        Page<FuncionarioLoginEntity> funcionarios = status == null
                ? funcionarioRepository.findByIdSistema(usuario.idSistema(), pageable)
                : funcionarioRepository.findByIdSistemaAndStatus(
                        usuario.idSistema(),
                        status,
                        pageable
                );
        return funcionarios.map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public FuncionarioResponse buscar(Long idFuncionario, UsuarioAutenticado usuario) {
        validarAdministrador(usuario);
        return mapper.toResponse(buscarDaEmpresa(idFuncionario, usuario.idSistema()));
    }

    @Transactional
    public FuncionarioResponse atualizar(
            Long idFuncionario,
            AtualizarFuncionarioRequest request,
            UsuarioAutenticado usuario
    ) {
        validarAdministrador(usuario);
        FuncionarioLoginEntity funcionario = buscarDaEmpresa(
                idFuncionario,
                usuario.idSistema()
        );
        impedirAutobloqueio(usuario, funcionario, request.administrador(), request.status());
        validarLoginDisponivel(usuario.idSistema(), request.login(), idFuncionario);

        funcionario.setNome(normalizar(request.nome()));
        funcionario.setLogin(normalizar(request.login()));
        funcionario.setAdministrador(request.administrador());
        funcionario.setStatus(request.status());
        if (request.novaSenha() != null && !request.novaSenha().isBlank()) {
            funcionario.setSenha(passwordEncoder.encode(request.novaSenha()));
        }
        return mapper.toResponse(funcionarioRepository.save(funcionario));
    }

    @Transactional
    public FuncionarioResponse atualizarLogin(
            Long idFuncionario,
            AtualizarLoginRequest request,
            UsuarioAutenticado usuario
    ) {
        validarAdministrador(usuario);
        FuncionarioLoginEntity funcionario = buscarDaEmpresa(
                idFuncionario,
                usuario.idSistema()
        );
        validarLoginDisponivel(usuario.idSistema(), request.login(), idFuncionario);
        funcionario.setLogin(normalizar(request.login()));
        return mapper.toResponse(funcionarioRepository.save(funcionario));
    }

    @Transactional
    public FuncionarioResponse atualizarStatus(
            Long idFuncionario,
            AtualizarStatusRequest request,
            UsuarioAutenticado usuario
    ) {
        validarAdministrador(usuario);
        FuncionarioLoginEntity funcionario = buscarDaEmpresa(
                idFuncionario,
                usuario.idSistema()
        );
        impedirAutobloqueio(
                usuario,
                funcionario,
                funcionario.getAdministrador(),
                request.status()
        );
        funcionario.setStatus(request.status());
        FuncionarioLoginEntity atualizado = funcionarioRepository.save(funcionario);
        if (request.status() == StatusCadastro.INATIVO) {
            encerrarTodosOsAcessos(atualizado);
        }
        return mapper.toResponse(atualizado);
    }

    private FuncionarioLoginEntity novoFuncionario(
            String idSistema,
            String nome,
            String login,
            String senha,
            boolean administrador
    ) {
        validarLoginDisponivel(idSistema, login, null);
        FuncionarioLoginEntity funcionario = new FuncionarioLoginEntity();
        funcionario.setIdSistema(idSistema);
        funcionario.setNome(normalizar(nome));
        funcionario.setLogin(normalizar(login));
        funcionario.setSenha(passwordEncoder.encode(senha));
        funcionario.setAdministrador(administrador);
        funcionario.setStatus(StatusCadastro.ATIVO);
        return funcionario;
    }

    private void validarEmpresa(String idSistema) {
        empresaRepository.findByIdSistema(idSistema)
                .filter(empresa -> empresa.getStatus() == StatusCadastro.ATIVO)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Empresa ativa nao encontrada."
                ));
    }

    private void validarLoginDisponivel(
            String idSistema,
            String login,
            Long idIgnorado
    ) {
        funcionarioRepository.findByIdSistemaAndLoginIgnoreCase(
                idSistema,
                normalizar(login)
        ).filter(funcionario -> !funcionario.getIdFuncionario().equals(idIgnorado))
                .ifPresent(funcionario -> {
                    throw new ApiException(
                            HttpStatus.CONFLICT,
                            "Login ja utilizado nesta empresa."
                    );
                });
    }

    private FuncionarioLoginEntity buscarDaEmpresa(Long idFuncionario, String idSistema) {
        FuncionarioLoginEntity funcionario = funcionarioRepository.findById(idFuncionario)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Funcionario nao encontrado."
                ));
        if (!funcionario.getIdSistema().equals(idSistema)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Funcionario nao encontrado.");
        }
        return funcionario;
    }

    private void validarAdministrador(UsuarioAutenticado usuario) {
        if (usuario == null || !usuario.administrador()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Acesso restrito a administradores.");
        }
    }

    private void encerrarTodosOsAcessos(FuncionarioLoginEntity funcionario) {
        var acessos = acessoRepository
                .findAllByIdFuncionarioAndIdSistemaAndHorarioSaidaIsNullAndSucessoTrue(
                        funcionario.getIdFuncionario(),
                        funcionario.getIdSistema()
                );
        Instant horarioSaida = Instant.now();
        acessos.forEach(acesso -> acesso.setHorarioSaida(horarioSaida));
        acessoRepository.saveAll(acessos);
    }

    private void impedirAutobloqueio(
            UsuarioAutenticado usuario,
            FuncionarioLoginEntity funcionario,
            boolean administrador,
            StatusCadastro status
    ) {
        if (funcionario.getIdFuncionario().equals(usuario.idFuncionario())
                && (!administrador || status != StatusCadastro.ATIVO)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "O administrador nao pode remover o proprio acesso."
            );
        }
    }

    private String normalizar(String valor) {
        return valor == null ? null : valor.trim();
    }
}
