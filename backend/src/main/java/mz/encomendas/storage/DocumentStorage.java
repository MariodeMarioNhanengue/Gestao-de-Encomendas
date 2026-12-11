package mz.encomendas.storage;

import org.springframework.web.multipart.MultipartFile;

/**
 * Armazenamento PRIVADO da foto do BI (RNF02, RN13). Nunca partilha o armazenamento das fotos de produtos:
 * essas são públicas, esta não pode ser acedida sem autenticação.
 * A leitura (RF14) passa sempre pelo backend autenticado: nunca se expõe um URL público.
 */
public interface DocumentStorage {
    /** Guarda o ficheiro de forma privada e devolve a chave a gravar em documento_identificacao.caminho_ficheiro. */
    String store(MultipartFile file, String mimeType);

    /** Lê o ficheiro (só o painel do admin autenticado a usa, RF14). */
    byte[] read(String chave);

    /** Apaga o ficheiro (rollback de uma encomenda, ou fim do prazo de retenção). true se já não existe; false se falhou. */
    boolean delete(String chave);
}
