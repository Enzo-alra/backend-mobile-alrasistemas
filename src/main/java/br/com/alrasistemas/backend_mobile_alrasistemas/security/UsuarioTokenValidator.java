package br.com.alrasistemas.backend_mobile_alrasistemas.security;

import br.com.alrasistemas.backend_mobile_alrasistemas.entity.StatusCadastro;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.AcessoRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.DadosEmpresaRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.FuncionarioLoginRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioTokenValidator {

    private final FuncionarioLoginRepository funcionarioRepository;
    private final DadosEmpresaRepository empresaRepository;
    private final AcessoRepository acessoRepository;

    public UsuarioTokenValidator(
            FuncionarioLoginRepository funcionarioRepository,
            DadosEmpresaRepository empresaRepository,
            AcessoRepository acessoRepository
    ) {
        this.funcionarioRepository = funcionarioRepository;
        this.empresaRepository = empresaRepository;
        this.acessoRepository = acessoRepository;
    }

    @Transactional(readOnly = true)
    public Optional<UsuarioAutenticado> validar(UsuarioAutenticado token) {
        if (token.idFuncionario() == null
                || token.idSistema() == null
                || token.idAcesso() == null) {
            return Optional.empty();
        }

        return empresaRepository.findByIdSistema(token.idSistema())
                .filter(empresa -> empresa.getStatus() == StatusCadastro.ATIVO)
                .flatMap(empresa -> funcionarioRepository.findById(token.idFuncionario())
                        .filter(funcionario -> funcionario.getIdSistema().equals(token.idSistema()))
                        .filter(funcionario -> funcionario.getStatus() == StatusCadastro.ATIVO)
                        .flatMap(funcionario -> acessoRepository
                                .findByIdAcessoAndHorarioSaidaIsNullAndSucessoTrue(token.idAcesso())
                                .filter(acesso -> acesso.getIdSistema().equals(token.idSistema()))
                                .filter(acesso -> acesso.getIdFuncionario().equals(token.idFuncionario()))
                                .map(acesso -> new UsuarioAutenticado(
                                        funcionario.getIdFuncionario(),
                                        funcionario.getIdSistema(),
                                        funcionario.getLogin(),
                                        acesso.getIdAcesso(),
                                        Boolean.TRUE.equals(funcionario.getAdministrador())
                                ))));
    }
}
