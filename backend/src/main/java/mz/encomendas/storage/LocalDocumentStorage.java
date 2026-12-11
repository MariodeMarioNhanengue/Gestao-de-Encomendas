package mz.encomendas.storage;

import mz.encomendas.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

/**
 * Só para desenvolvimento: guarda em ./private-docs, uma pasta que NÃO é servida por HTTP
 * (ao contrário de ./uploads). Em produção usa-se o Cloudinary privado (disco efémero).
 */
@Component
@ConditionalOnProperty(name = "app.storage", havingValue = "local", matchIfMissing = true)
public class LocalDocumentStorage implements DocumentStorage {

    private static final Logger log = LoggerFactory.getLogger(LocalDocumentStorage.class);
    private static final Map<String, String> EXT = Map.of("image/jpeg", ".jpg", "image/png", ".png");
    private final Path dir;

    public LocalDocumentStorage(@Value("${app.private-docs-dir:private-docs}") String pasta) {
        this.dir = Path.of(pasta).toAbsolutePath();
    }

    @Override
    public String store(MultipartFile file, String mimeType) {
        try {
            Files.createDirectories(dir);
            String name = UUID.randomUUID() + EXT.getOrDefault(mimeType, ".bin");
            file.transferTo(dir.resolve(name));
            return name;
        } catch (IOException e) {
            log.error("Falha a guardar o documento (local)", e);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Não foi possível guardar a foto do BI. Tente novamente.");
        }
    }

    @Override
    public byte[] read(String chave) {
        if (chave == null || chave.contains("/") || chave.contains("\\") || chave.contains("..")) {
            throw ApiException.notFound("Foto do BI não encontrada");
        }
        try {
            return Files.readAllBytes(dir.resolve(chave));
        } catch (IOException e) {
            throw ApiException.notFound("Foto do BI não encontrada");
        }
    }

    @Override
    public boolean delete(String chave) {
        if (chave == null || chave.contains("/") || chave.contains("\\") || chave.contains("..")) return false;
        try {
            Files.deleteIfExists(dir.resolve(chave));
            return true;
        } catch (IOException e) {
            log.warn("Não foi possível apagar o documento {}", chave, e);
            return false;
        }
    }
}
