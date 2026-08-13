package br.com.alrasistemas.backend_mobile_alrasistemas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.alrasistemas.backend_mobile_alrasistemas.dto.EmpresaNomeRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.EmpresaNomeResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.DadosEmpresaEntity;
import br.com.alrasistemas.backend_mobile_alrasistemas.exception.ApiException;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.DadosEmpresaRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.security.UsuarioAutenticado;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class EmpresaServiceTest {

    @Mock
    private DadosEmpresaRepository empresaRepository;
    @Mock
    private EmpresaFotoStorage fotoStorage;

    private EmpresaService service;

    @BeforeEach
    void setUp() {
        service = new EmpresaService(empresaRepository, fotoStorage);
    }

    @Test
    void consultaSomenteIdsUnicosNormalizados() {
        when(empresaRepository.buscarNomesPorIdsSistema(any())).thenReturn(List.of(
                new EmpresaNomeResponse("LOJA-1", "Matriz")
        ));

        var response = service.buscarNomes(new EmpresaNomeRequest(
                List.of(" LOJA-1 ", "LOJA-1", "LOJA-2")
        ));

        verify(empresaRepository).buscarNomesPorIdsSistema(List.of("LOJA-1", "LOJA-2"));
        assertEquals("Matriz", response.items().getFirst().nomeEmpresa());
    }

    @Test
    void rejeitaArquivoDisfarcadoDeImagem() {
        MockMultipartFile arquivo = new MockMultipartFile(
                "foto", "foto.png", "image/png", "nao-e-imagem".getBytes()
        );
        UsuarioAutenticado admin = new UsuarioAutenticado(1L, "LOJA-1", "admin", 1L, true);

        ApiException error = assertThrows(
                ApiException.class,
                () -> service.atualizarFoto(arquivo, admin)
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
    }

    @Test
    void administradorSalvaSomenteAChaveDaFoto() {
        byte[] png = new byte[]{
            (byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a
        };
        MockMultipartFile arquivo = new MockMultipartFile(
                "foto", "foto.png", "image/png", png
        );
        DadosEmpresaEntity empresa = new DadosEmpresaEntity();
        empresa.setIdSistema("LOJA-1");
        empresa.setNome("Matriz");
        when(empresaRepository.findByIdSistema("LOJA-1")).thenReturn(Optional.of(empresa));
        when(fotoStorage.salvar("LOJA-1", png, "image/png", "png"))
                .thenReturn("empresas/LOJA-1/foto.png");
        when(fotoStorage.resolverUrl("empresas/LOJA-1/foto.png"))
                .thenReturn("https://cdn.test/empresas/LOJA-1/foto.png");
        UsuarioAutenticado admin = new UsuarioAutenticado(1L, "LOJA-1", "admin", 1L, true);

        var response = service.atualizarFoto(arquivo, admin);

        assertEquals("empresas/LOJA-1/foto.png", empresa.getFoto());
        assertEquals("https://cdn.test/empresas/LOJA-1/foto.png", response.fotoUrl());
        verify(empresaRepository).save(empresa);
    }
}
