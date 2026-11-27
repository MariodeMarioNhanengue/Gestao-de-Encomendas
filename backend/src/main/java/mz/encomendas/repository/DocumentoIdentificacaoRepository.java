package mz.encomendas.repository;

import mz.encomendas.model.DocumentoIdentificacao;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentoIdentificacaoRepository extends JpaRepository<DocumentoIdentificacao, Long> {
}
