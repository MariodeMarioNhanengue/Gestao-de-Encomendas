package mz.encomendas.service;

import mz.encomendas.model.DocumentoIdentificacao;
import mz.encomendas.repository.DocumentoIdentificacaoRepository;
import mz.encomendas.repository.PedidoRepository;
import mz.encomendas.storage.DocumentStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * RN13/RNF02: elimina as fotos de BI cujo prazo passou (eliminar_apos).
 * - Só elimina se o cliente não tiver encomendas em curso (senão tenta no dia seguinte).
 * - Mantém o registo, sem o ficheiro, com a data de eliminação.
 * - Se não conseguir apagar o ficheiro, não marca como eliminado: volta a tentar na próxima execução.
 * Nunca regista no log nomes, BI nem o caminho dos ficheiros.
 */
@Service
public class RetencaoDocumentosService {

    private static final Logger log = LoggerFactory.getLogger(RetencaoDocumentosService.class);
    static final List<String> ESTADOS_FINAIS = List.of("ENTREGUE", "CANCELADO");

    private final DocumentoIdentificacaoRepository documentos;
    private final PedidoRepository pedidos;
    private final DocumentStorage storage;
    private final Clock clock;

    public RetencaoDocumentosService(DocumentoIdentificacaoRepository documentos, PedidoRepository pedidos,
                                     DocumentStorage storage, Clock clock) {
        this.documentos = documentos;
        this.pedidos = pedidos;
        this.storage = storage;
        this.clock = clock;
    }

    /** @return quantas fotos foram eliminadas nesta execução */
    @Transactional
    public int eliminarExpirados() {
        Map<Long, Boolean> temEncomendasEmCurso = new HashMap<>();
        int eliminadas = 0, adiadas = 0, falhadas = 0;

        for (DocumentoIdentificacao d : documentos.findByEliminarAposBeforeAndEliminadoEmIsNull(LocalDate.now(clock))) {
            Long clienteId = d.getCliente().getId();
            boolean emCurso = temEncomendasEmCurso.computeIfAbsent(clienteId,
                    id -> pedidos.existsByClienteIdAndEstadoNotIn(id, ESTADOS_FINAIS));
            if (emCurso) { adiadas++; continue; }

            if (d.getCaminhoFicheiro() != null && !storage.delete(d.getCaminhoFicheiro())) { falhadas++; continue; }
            d.setCaminhoFicheiro(null);
            d.setEliminadoEm(LocalDateTime.now(clock));
            eliminadas++;
        }
        if (eliminadas + adiadas + falhadas > 0) {
            log.info("Retenção do BI: {} eliminadas, {} adiadas (encomenda em curso), {} falhadas", eliminadas, adiadas, falhadas);
        }
        return eliminadas;
    }
}
