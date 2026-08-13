package br.com.alrasistemas.backend_mobile_alrasistemas.service;

import br.com.alrasistemas.backend_mobile_alrasistemas.exception.ApiException;
import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Component
public class EmpresaFotoStorage {

    private final String bucket;
    private final Region region;
    private final String publicBaseUrl;

    public EmpresaFotoStorage(
            @Value("${app.storage.s3.bucket:}") String bucket,
            @Value("${app.storage.s3.region:sa-east-1}") String region,
            @Value("${app.storage.s3.public-base-url:}") String publicBaseUrl
    ) {
        this.bucket = bucket == null ? "" : bucket.trim();
        this.region = Region.of(region == null || region.isBlank() ? "sa-east-1" : region.trim());
        this.publicBaseUrl = normalizarBaseUrl(publicBaseUrl);
    }

    public String salvar(
            String idSistema,
            byte[] conteudo,
            String contentType,
            String extensao
    ) {
        validarConfiguracao();
        String chave = "empresas/" + chaveSegura(idSistema) + "/foto." + extensao;
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(chave)
                .contentType(contentType)
                .contentLength((long) conteudo.length)
                .build();

        try (S3Client s3 = novoCliente()) {
            s3.putObject(request, RequestBody.fromBytes(conteudo));
            return chave;
        } catch (SdkException ex) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Nao foi possivel salvar a foto da empresa no momento."
            );
        }
    }

    public void excluirSilenciosamente(String chave) {
        if (bucket.isBlank() || chave == null || chave.isBlank()) {
            return;
        }
        try (S3Client s3 = novoCliente()) {
            s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(chave).build());
        } catch (SdkException ignored) {
            // A nova foto ja foi persistida; uma limpeza antiga nao deve desfazer a operacao.
        }
    }

    public String resolverUrl(String chave) {
        if (chave == null || chave.isBlank() || publicBaseUrl.isBlank()) {
            return null;
        }
        return publicBaseUrl + "/" + chave;
    }

    private S3Client novoCliente() {
        return S3Client.builder().region(region).build();
    }

    private void validarConfiguracao() {
        if (bucket.isBlank()) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "O armazenamento de fotos ainda nao esta configurado."
            );
        }
    }

    private String chaveSegura(String idSistema) {
        return idSistema.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private String normalizarBaseUrl(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        URI uri;
        try {
            uri = URI.create(value.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("app.storage.s3.public-base-url invalida", ex);
        }
        if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalStateException("app.storage.s3.public-base-url deve usar HTTP ou HTTPS");
        }
        return uri.toString().replaceAll("/+$", "");
    }
}
