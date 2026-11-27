package mz.encomendas.repository;

import mz.encomendas.model.DocumentoIdentificacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DocumentoIdentificacaoRepository extends JpaRepository<DocumentoIdentificacao, Long> {
    /** A foto mais recente do cliente (RF14). */
    Optional<DocumentoIdentificacao> findFirstByClienteIdOrderByIdDesc(Long clienteId);
}
