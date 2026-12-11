package mz.encomendas.repository;

import mz.encomendas.model.DocumentoIdentificacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DocumentoIdentificacaoRepository extends JpaRepository<DocumentoIdentificacao, Long> {
    /** A foto mais recente do cliente que ainda existe (RF14). */
    Optional<DocumentoIdentificacao> findFirstByClienteIdAndEliminadoEmIsNullOrderByIdDesc(Long clienteId);

    /** RN13: fotos cujo prazo já passou e que ainda não foram eliminadas. */
    List<DocumentoIdentificacao> findByEliminarAposBeforeAndEliminadoEmIsNull(LocalDate data);
}
