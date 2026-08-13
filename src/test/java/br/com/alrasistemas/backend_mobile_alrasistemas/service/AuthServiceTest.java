package br.com.alrasistemas.backend_mobile_alrasistemas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.alrasistemas.backend_mobile_alrasistemas.entity.AcessoEntity;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.FuncionarioLoginEntity;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.StatusCadastro;
import br.com.alrasistemas.backend_mobile_alrasistemas.exception.ApiException;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.AcessoRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.DadosEmpresaRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.FuncionarioLoginRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.security.JwtTokenService;
import br.com.alrasistemas.backend_mobile_alrasistemas.security.UsuarioAutenticado;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private DadosEmpresaRepository empresaRepository;
    @Mock
    private FuncionarioLoginRepository funcionarioRepository;
    @Mock
    private AcessoRepository acessoRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenService jwtTokenService;
    @Mock
    private FuncionarioMapper funcionarioMapper;
    @Mock
    private EmpresaService empresaService;

    private AuthService service;

    @BeforeEach
    void setUp() {
        when(passwordEncoder.encode(anyString())).thenReturn("senha-dummy");
        service = new AuthService(
                empresaRepository,
                funcionarioRepository,
                acessoRepository,
                passwordEncoder,
                jwtTokenService,
                funcionarioMapper,
                empresaService
        );
    }

    @Test
    void ultimoAdministradorAtivoNaoDesativaProprioAcesso() {
        UsuarioAutenticado usuario = new UsuarioAutenticado(1L, "EMPRESA-A", "admin", 10L, true);
        FuncionarioLoginEntity funcionario = funcionario(1L, "EMPRESA-A", true);
        when(funcionarioRepository.findById(1L)).thenReturn(Optional.of(funcionario));
        when(funcionarioRepository.countByIdSistemaAndAdministradorTrueAndStatus(
                "EMPRESA-A",
                StatusCadastro.ATIVO
        )).thenReturn(1L);

        ApiException error = assertThrows(ApiException.class, () -> service.desativarConta(usuario));

        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(funcionarioRepository, never()).save(funcionario);
    }

    @Test
    void usuarioComumDesativaContaEEncerraTodasAsSessoes() {
        UsuarioAutenticado usuario = new UsuarioAutenticado(2L, "EMPRESA-A", "usuario", 11L, false);
        FuncionarioLoginEntity funcionario = funcionario(2L, "EMPRESA-A", false);
        AcessoEntity acessoAtual = new AcessoEntity();
        AcessoEntity outroAcesso = new AcessoEntity();
        List<AcessoEntity> acessos = List.of(acessoAtual, outroAcesso);
        when(funcionarioRepository.findById(2L)).thenReturn(Optional.of(funcionario));
        when(acessoRepository.findAllByIdFuncionarioAndIdSistemaAndHorarioSaidaIsNullAndSucessoTrue(
                2L,
                "EMPRESA-A"
        )).thenReturn(acessos);

        service.desativarConta(usuario);

        assertEquals(StatusCadastro.INATIVO, funcionario.getStatus());
        assertNotNull(acessoAtual.getHorarioSaida());
        assertNotNull(outroAcesso.getHorarioSaida());
        verify(funcionarioRepository).save(funcionario);
        verify(acessoRepository).saveAll(acessos);
    }

    private FuncionarioLoginEntity funcionario(Long id, String idSistema, boolean administrador) {
        FuncionarioLoginEntity funcionario = new FuncionarioLoginEntity();
        funcionario.setIdFuncionario(id);
        funcionario.setIdSistema(idSistema);
        funcionario.setLogin(administrador ? "admin" : "usuario");
        funcionario.setAdministrador(administrador);
        funcionario.setStatus(StatusCadastro.ATIVO);
        return funcionario;
    }
}
