package br.com.alrasistemas.backend_mobile_alrasistemas.service;

import br.com.alrasistemas.backend_mobile_alrasistemas.dto.EmpresaContaResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.EmpresaNomeRequest;
import br.com.alrasistemas.backend_mobile_alrasistemas.dto.EmpresasNomesResponse;
import br.com.alrasistemas.backend_mobile_alrasistemas.entity.DadosEmpresaEntity;
import br.com.alrasistemas.backend_mobile_alrasistemas.exception.ApiException;
import br.com.alrasistemas.backend_mobile_alrasistemas.repository.DadosEmpresaRepository;
import br.com.alrasistemas.backend_mobile_alrasistemas.security.UsuarioAutenticado;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class EmpresaService {

    static final long TAMANHO_MAXIMO_FOTO = 5L * 1024L * 1024L;

    private final DadosEmpresaRepository empresaRepository;
    private final EmpresaFotoStorage fotoStorage;

    public EmpresaService(
            DadosEmpresaRepository empresaRepository,
            EmpresaFotoStorage fotoStorage
    ) {
        this.empresaRepository = empresaRepository;
        this.fotoStorage = fotoStorage;
    }

    @Transactional(readOnly = true)
    public EmpresasNomesResponse buscarNomes(EmpresaNomeRequest request) {
        List<String> ids = new LinkedHashSet<>(request.idsSistema().stream()
                .map(String::trim)
                .toList()).stream().toList();
        return new EmpresasNomesResponse(empresaRepository.buscarNomesPorIdsSistema(ids));
    }

    @Transactional
    public EmpresaContaResponse atualizarFoto(
            MultipartFile arquivo,
            UsuarioAutenticado usuario
    ) {
        validarAdministrador(usuario);
        ImagemValidada imagem = validarImagem(arquivo);
        DadosEmpresaEntity empresa = buscarEmpresa(usuario.idSistema());
        String chaveAnterior = empresa.getFoto();
        String novaChave = fotoStorage.salvar(
                empresa.getIdSistema(),
                imagem.conteudo(),
                imagem.contentType(),
                imagem.extensao()
        );

        empresa.setFoto(novaChave);
        empresaRepository.save(empresa);
        if (chaveAnterior != null && !chaveAnterior.equals(novaChave)) {
            fotoStorage.excluirSilenciosamente(chaveAnterior);
        }
        return toContaResponse(empresa);
    }

    public EmpresaContaResponse toContaResponse(DadosEmpresaEntity empresa) {
        return new EmpresaContaResponse(
                empresa.getIdSistema(),
                empresa.getNome(),
                fotoStorage.resolverUrl(empresa.getFoto())
        );
    }

    private DadosEmpresaEntity buscarEmpresa(String idSistema) {
        return empresaRepository.findByIdSistema(idSistema)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Empresa nao encontrada."
                ));
    }

    private ImagemValidada validarImagem(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Envie uma foto JPG, PNG ou WebP.");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO_FOTO) {
            throw new ApiException(HttpStatus.CONTENT_TOO_LARGE, "A foto deve possuir no maximo 5 MB.");
        }

        byte[] conteudo;
        try {
            conteudo = arquivo.getBytes();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Nao foi possivel ler a foto enviada.");
        }

        TipoImagem tipo = TipoImagem.detectar(conteudo);
        if (tipo == null || !tipo.contentType().equalsIgnoreCase(arquivo.getContentType())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "O arquivo deve ser uma imagem JPG, PNG ou WebP valida.");
        }
        return new ImagemValidada(conteudo, tipo.contentType(), tipo.extensao());
    }

    private void validarAdministrador(UsuarioAutenticado usuario) {
        if (usuario == null || !usuario.administrador()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Acesso restrito a administradores.");
        }
    }

    private record ImagemValidada(byte[] conteudo, String contentType, String extensao) {
    }

    private enum TipoImagem {
        JPEG("image/jpeg", "jpg"),
        PNG("image/png", "png"),
        WEBP("image/webp", "webp");

        private final String contentType;
        private final String extensao;

        TipoImagem(String contentType, String extensao) {
            this.contentType = contentType;
            this.extensao = extensao;
        }

        String contentType() {
            return contentType;
        }

        String extensao() {
            return extensao;
        }

        static TipoImagem detectar(byte[] bytes) {
            if (bytes.length >= 3
                    && (bytes[0] & 0xff) == 0xff
                    && (bytes[1] & 0xff) == 0xd8
                    && (bytes[2] & 0xff) == 0xff) {
                return JPEG;
            }
            if (bytes.length >= 8
                    && (bytes[0] & 0xff) == 0x89
                    && bytes[1] == 0x50 && bytes[2] == 0x4e && bytes[3] == 0x47
                    && bytes[4] == 0x0d && bytes[5] == 0x0a && bytes[6] == 0x1a && bytes[7] == 0x0a) {
                return PNG;
            }
            if (bytes.length >= 12
                    && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
                return WEBP;
            }
            return null;
        }
    }
}
