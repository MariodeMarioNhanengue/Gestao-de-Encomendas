package mz.encomendas.storage;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import mz.encomendas.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

/**
 * Produção: foto do BI no Cloudinary com type=authenticated, ou seja, o endereço direto não abre
 * sem assinatura. Fica numa pasta própria (encomendas/bi), separada das fotos públicas dos produtos.
 */
@Component
@ConditionalOnProperty(name = "app.storage", havingValue = "cloudinary")
public class CloudinaryDocumentStorage implements DocumentStorage {

    private static final Logger log = LoggerFactory.getLogger(CloudinaryDocumentStorage.class);
    private static final String TIPO = "authenticated";
    private final Cloudinary cloudinary;

    public CloudinaryDocumentStorage(@Value("${cloudinary.url}") String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("CLOUDINARY_URL não definido (STORAGE=cloudinary)");
        }
        this.cloudinary = new Cloudinary(url);
    }

    @Override
    public String store(MultipartFile file, String mimeType) {
        try {
            Map<?, ?> r = cloudinary.uploader().upload(file.getBytes(),
                    ObjectUtils.asMap("folder", "encomendas/bi", "resource_type", "image", "type", TIPO));
            return (String) r.get("public_id");
        } catch (IOException e) {
            log.error("Falha no upload do documento para o Cloudinary", e);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Não foi possível guardar a foto do BI. Tente novamente.");
        }
    }

    /** Pede o ficheiro ao Cloudinary com um URL assinado (só o backend o usa; o admin recebe os bytes autenticado). */
    @Override
    public byte[] read(String chave) {
        try {
            String url = cloudinary.url().resourceType("image").type(TIPO).signed(true).generate(chave);
            HttpResponse<byte[]> r = HttpClient.newHttpClient().send(
                    HttpRequest.newBuilder(URI.create(url)).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
            if (r.statusCode() != 200) throw ApiException.notFound("Foto do BI não encontrada");
            return r.body();
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Não foi possível obter a foto do BI.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Não foi possível obter a foto do BI.");
        }
    }

    @Override
    public boolean delete(String chave) {
        if (chave == null) return false;
        try {
            Map<?, ?> r = cloudinary.uploader().destroy(chave, ObjectUtils.asMap("type", TIPO, "resource_type", "image"));
            Object resultado = r == null ? null : r.get("result");
            return "ok".equals(resultado) || "not found".equals(resultado);   // "not found": já estava apagado
        } catch (IOException e) {
            log.warn("Não foi possível apagar o documento {} no Cloudinary", chave, e);
            return false;
        }
    }
}
