package mz.encomendas.storage;

import org.springframework.web.multipart.MultipartFile;

/**
 * Armazenamento PRIVADO da foto do BI (RNF02, RN13). Nunca partilha o armazenamento das fotos de produtos:
 * essas são públicas, esta não pode ser acedida sem autenticação.
 * Sprint 4 acrescenta a leitura pelo administrador (URL temporária ou stream autenticado).
 */
public interface DocumentStorage {
    /** Guarda o ficheiro de forma privada e devolve a chave a gravar em documento_identificacao.caminho_ficheiro. */
    String store(MultipartFile file, String mimeType);

    /** Apaga o ficheiro (rollback de uma encomenda que falhou, ou fim do prazo de retenção). */
    void delete(String chave);
}
