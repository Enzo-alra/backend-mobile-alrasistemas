package br.com.alrasistemas.backend_mobile_alrasistemas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.alrasistemas.backend_mobile_alrasistemas.dto.AtualizarLoginRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.FuncionarioLoginEntity;
import br.com.alrasistemas.backend_mobile_alrasistemas.exception.ApiException;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.DadosEmpresaRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.AcessoRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.FuncionarioLoginRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.security.UsuarioAutenticado;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class FuncionarioServiceTest {

    @Mock
    private FuncionarioLoginRepository funcionarioRepository;
    @Mock
    private DadosEmpresaRepository empresaRepository;
    @Mock
    private AcessoRepository acessoRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private FuncionarioMapper mapper;

    private FuncionarioService service;

    @BeforeEach
    void setUp() {
        service = new FuncionarioService(
                funcionarioRepository,
                empresaRepository,
                acessoRepository,
                passwordEncoder,
                mapper,
                false
        );
    }

    @Test
    void administradorNaoAlteraLoginDeOutroIdSistema() {
        UsuarioAutenticado administrador = new UsuarioAutenticado(
                1L,
                "EMPRESA-A",
                "admin",
                10L,
                true
        );
        FuncionarioLoginEntity funcionarioDeOutraEmpresa = new FuncionarioLoginEntity();
        funcionarioDeOutraEmpresa.setIdFuncionario(22L);
        funcionarioDeOutraEmpresa.setIdSistema("EMPRESA-B");
        funcionarioDeOutraEmpresa.setLogin("usuario.b");
        when(funcionarioRepository.findById(22L)).thenReturn(Optional.of(funcionarioDeOutraEmpresa));

        ApiException error = assertThrows(ApiException.class, () -> service.atualizarLogin(
                22L,
                new AtualizarLoginRequest("novo.login"),
                administrador
        ));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
        verify(funcionarioRepository, never()).save(funcionarioDeOutraEmpresa);
    }

    @Test
    void usuarioComumNaoAlteraLogin() {
        UsuarioAutenticado usuario = new UsuarioAutenticado(
                2L,
                "EMPRESA-A",
                "usuario",
                11L,
                false
        );

        ApiException error = assertThrows(ApiException.class, () -> service.atualizarLogin(
                2L,
                new AtualizarLoginRequest("outro.login"),
                usuario
        ));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verify(funcionarioRepository, never()).findById(2L);
    }
}
