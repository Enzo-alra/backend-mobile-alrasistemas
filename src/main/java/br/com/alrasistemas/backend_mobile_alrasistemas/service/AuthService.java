package br.com.alrasistemas.backend_mobile_alrasistemas.service;

import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AlterarSenhaRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AtualizarNomeRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.ContaResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.FuncionarioResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.LoginRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.LoginResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.AcessoEntity;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.DadosEmpresaEntity;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.FuncionarioLoginEntity;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.StatusCadastro;
import br.com.alrasistemas.backend_mobile_alrasistemas.exception.ApiException;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.AcessoRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.DadosEmpresaRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.FuncionarioLoginRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.security.JwtTokenService;
import br.com.alrasistemas.backend_mobile_alrasistemas.security.UsuarioAutenticado;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final DadosEmpresaRepository empresaRepository;
    private final FuncionarioLoginRepository funcionarioRepository;
    private final AcessoRepository acessoRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final FuncionarioMapper funcionarioMapper;
    private final EmpresaService empresaService;
    private final String senhaDummy;

    public AuthService(
            DadosEmpresaRepository empresaRepository,
            FuncionarioLoginRepository funcionarioRepository,
            AcessoRepository acessoRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            FuncionarioMapper funcionarioMapper,
            EmpresaService empresaService
    ) {
        this.empresaRepository = empresaRepository;
        this.funcionarioRepository = funcionarioRepository;
        this.acessoRepository = acessoRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.funcionarioMapper = funcionarioMapper;
        this.empresaService = empresaService;
        this.senhaDummy = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional(noRollbackFor = ApiException.class)
    public LoginResponse login(
            LoginRequest request,
            String ip,
            String userAgent,
            String versaoAplicativo
    ) {
        String idSistema = normalizar(request.idSistema());
        String login = normalizar(request.login());
        DadosEmpresaEntity empresa = empresaRepository.findByIdSistema(idSistema).orElse(null);
        FuncionarioLoginEntity funcionario = empresa == null
                ? null
                : funcionarioRepository
                        .findByIdSistemaAndLoginIgnoreCase(idSistema, login)
                        .orElse(null);
        boolean senhaValida = passwordEncoder.matches(
                request.senha(),
                funcionario == null ? senhaDummy : funcionario.getSenha()
        );
        if (empresa == null) {
            throw credenciaisInvalidas();
        }

        String motivoFalha = motivoFalha(empresa, funcionario, senhaValida);
        if (motivoFalha != null) {
            registrarAcesso(
                    funcionario,
                    empresa,
                    login,
                    ip,
                    userAgent,
                    versaoAplicativo,
                    false,
                    motivoFalha
            );
            throw credenciaisInvalidas();
        }

        AcessoEntity acesso = registrarAcesso(
                funcionario,
                empresa,
                login,
                ip,
                userAgent,
                versaoAplicativo,
                true,
                null
        );
        UsuarioAutenticado usuario = new UsuarioAutenticado(
                funcionario.getIdFuncionario(),
                funcionario.getIdSistema(),
                funcionario.getLogin(),
                acesso.getIdAcesso(),
                Boolean.TRUE.equals(funcionario.getAdministrador())
        );
        return new LoginResponse(
                jwtTokenService.gerar(usuario),
                "Bearer",
                jwtTokenService.getExpiracaoSegundos(),
                acesso.getIdAcesso(),
                funcionarioMapper.toResponse(funcionario)
        );
    }

    @Transactional
    public void logout(UsuarioAutenticado usuario) {
        encerrarAcesso(usuario);
    }

    @Transactional
    public void desativarConta(UsuarioAutenticado usuario) {
        FuncionarioLoginEntity funcionario = buscarFuncionarioAutenticado(usuario);
        if (Boolean.TRUE.equals(funcionario.getAdministrador())) {
            long administradoresAtivos = funcionarioRepository
                    .countByIdSistemaAndAdministradorTrueAndStatus(
                            funcionario.getIdSistema(),
                            StatusCadastro.ATIVO
                    );
            if (administradoresAtivos <= 1) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "O ultimo administrador ativo nao pode desativar o proprio acesso."
                );
            }
        }

        funcionario.setStatus(StatusCadastro.INATIVO);
        funcionarioRepository.save(funcionario);
        encerrarTodosOsAcessos(funcionario.getIdFuncionario(), funcionario.getIdSistema());
    }

    private void encerrarAcesso(UsuarioAutenticado usuario) {
        if (usuario == null || usuario.idAcesso() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Token sem identificador de acesso.");
        }
        AcessoEntity acesso = acessoRepository.findById(usuario.idAcesso())
                .filter(item -> item.getIdSistema().equals(usuario.idSistema()))
                .filter(item -> item.getIdFuncionario().equals(usuario.idFuncionario()))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Acesso nao encontrado."
                ));
        if (acesso.getHorarioSaida() == null) {
            acesso.setHorarioSaida(Instant.now());
            acessoRepository.save(acesso);
        }
    }

    private void encerrarTodosOsAcessos(Long idFuncionario, String idSistema) {
        var acessos = acessoRepository
                .findAllByIdFuncionarioAndIdSistemaAndHorarioSaidaIsNullAndSucessoTrue(
                        idFuncionario,
                        idSistema
                );
        Instant horarioSaida = Instant.now();
        acessos.forEach(acesso -> acesso.setHorarioSaida(horarioSaida));
        acessoRepository.saveAll(acessos);
    }

    @Transactional(readOnly = true)
    public FuncionarioResponse usuarioAtual(UsuarioAutenticado usuario) {
        return funcionarioMapper.toResponse(buscarFuncionarioAutenticado(usuario));
    }

    @Transactional(readOnly = true)
    public ContaResponse contaAtual(UsuarioAutenticado usuario) {
        FuncionarioLoginEntity funcionario = buscarFuncionarioAutenticado(usuario);
        DadosEmpresaEntity empresa = empresaRepository.findByIdSistema(funcionario.getIdSistema())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        "Empresa do token nao encontrada."
                ));
        return new ContaResponse(
                funcionarioMapper.toResponse(funcionario),
                empresa.getStatusMultilojas(),
                empresaService.toContaResponse(empresa)
        );
    }

    @Transactional
    public FuncionarioResponse atualizarNome(
            AtualizarNomeRequest request,
            UsuarioAutenticado usuario
    ) {
        FuncionarioLoginEntity funcionario = buscarFuncionarioAutenticado(usuario);
        funcionario.setNome(normalizar(request.nome()));
        return funcionarioMapper.toResponse(funcionarioRepository.save(funcionario));
    }

    @Transactional
    public void alterarSenha(
            AlterarSenhaRequest request,
            UsuarioAutenticado usuario
    ) {
        FuncionarioLoginEntity funcionario = buscarFuncionarioAutenticado(usuario);
        if (!passwordEncoder.matches(request.senhaAtual(), funcionario.getSenha())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A senha atual esta incorreta.");
        }
        if (!request.novaSenha().equals(request.confirmacaoNovaSenha())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A confirmacao da nova senha nao confere.");
        }
        if (passwordEncoder.matches(request.novaSenha(), funcionario.getSenha())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A nova senha deve ser diferente da senha atual.");
        }

        funcionario.setSenha(passwordEncoder.encode(request.novaSenha()));
        funcionarioRepository.save(funcionario);
        encerrarAcesso(usuario);
    }

    private FuncionarioLoginEntity buscarFuncionarioAutenticado(UsuarioAutenticado usuario) {
        if (usuario == null || usuario.idFuncionario() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Token invalido.");
        }
        return funcionarioRepository
                .findById(usuario.idFuncionario())
                .filter(item -> item.getIdSistema().equals(usuario.idSistema()))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        "Funcionario do token nao encontrado."
                ));
    }

    private AcessoEntity registrarAcesso(
            FuncionarioLoginEntity funcionario,
            DadosEmpresaEntity empresa,
            String login,
            String ip,
            String userAgent,
            String versaoAplicativo,
            boolean sucesso,
            String motivoFalha
    ) {
        AcessoEntity acesso = new AcessoEntity();
        acesso.setIdFuncionario(
                funcionario == null ? null : funcionario.getIdFuncionario()
        );
        acesso.setIdSistema(empresa.getIdSistema());
        acesso.setLoginInformado(login);
        acesso.setIpAcesso(converterIp(ip));
        acesso.setSucesso(sucesso);
        acesso.setUserAgent(limitar(userAgent, 500));
        acesso.setVersaoAplicativo(limitar(versaoAplicativo, 50));
        acesso.setMotivoFalha(motivoFalha);
        return acessoRepository.saveAndFlush(acesso);
    }

    private String motivoFalha(
            DadosEmpresaEntity empresa,
            FuncionarioLoginEntity funcionario,
            boolean senhaValida
    ) {
        if (empresa.getStatus() != StatusCadastro.ATIVO) {
            return "EMPRESA_INATIVA";
        }
        if (funcionario == null) {
            return "LOGIN_NAO_ENCONTRADO";
        }
        if (funcionario.getStatus() != StatusCadastro.ATIVO) {
            return "FUNCIONARIO_INATIVO";
        }
        if (!senhaValida) {
            return "SENHA_INVALIDA";
        }
        return null;
    }

    private InetAddress converterIp(String ip) {
        try {
            return InetAddress.getByName(ip);
        } catch (UnknownHostException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "IP de acesso invalido.");
        }
    }

    private ApiException credenciaisInvalidas() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Credenciais invalidas.");
    }

    private String normalizar(String valor) {
        return valor == null ? null : valor.trim();
    }

    private String limitar(String valor, int tamanho) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.length() <= tamanho ? valor : valor.substring(0, tamanho);
    }
}
