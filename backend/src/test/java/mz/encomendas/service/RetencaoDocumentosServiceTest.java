package mz.encomendas.service;

import mz.encomendas.model.Cliente;
import mz.encomendas.model.DocumentoIdentificacao;
import mz.encomendas.repository.DocumentoIdentificacaoRepository;
import mz.encomendas.repository.PedidoRepository;
import mz.encomendas.storage.DocumentStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** RN13: eliminação da foto do BI depois do prazo. */
class RetencaoDocumentosServiceTest {

    private final DocumentoIdentificacaoRepository documentos = mock(DocumentoIdentificacaoRepository.class);
    private final PedidoRepository pedidos = mock(PedidoRepository.class);
    private final DocumentStorage storage = mock(DocumentStorage.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneId.of("Africa/Maputo"));
    private RetencaoDocumentosService service;

    @BeforeEach
    void preparar() {
        service = new RetencaoDocumentosService(documentos, pedidos, storage, clock);
        when(storage.delete(any())).thenReturn(true);
        when(pedidos.existsByClienteIdAndEstadoNotIn(anyLong(), anyCollection())).thenReturn(false);
    }

    private DocumentoIdentificacao doc(long clienteId, String caminho) {
        Cliente c = new Cliente();
        c.setId(clienteId);
        DocumentoIdentificacao d = new DocumentoIdentificacao();
        d.setCliente(c);
        d.setCaminhoFicheiro(caminho);
        d.setEliminarApos(LocalDate.of(2026, 11, 1));
        return d;
    }

    private void expirados(DocumentoIdentificacao... ds) {
        when(documentos.findByEliminarAposBeforeAndEliminadoEmIsNull(LocalDate.of(2026, 11, 30))).thenReturn(List.of(ds));
    }

    @Test
    void eliminaOFicheiroEMarcaORegistoSemApagarAHistoria() {
        DocumentoIdentificacao d = doc(1L, "abc.jpg");
        expirados(d);

        assertEquals(1, service.eliminarExpirados());

        verify(storage).delete("abc.jpg");
        assertNull(d.getCaminhoFicheiro());
        assertNotNull(d.getEliminadoEm());
        verify(documentos, never()).delete(any());                    // o registo (consentimento) fica
    }

    @Test
    void naoEliminaSeOClienteTemEncomendasEmCurso() {
        DocumentoIdentificacao d = doc(1L, "abc.jpg");
        expirados(d);
        when(pedidos.existsByClienteIdAndEstadoNotIn(eq(1L), anyCollection())).thenReturn(true);

        assertEquals(0, service.eliminarExpirados());

        verify(storage, never()).delete(any());
        assertEquals("abc.jpg", d.getCaminhoFicheiro());
        assertNull(d.getEliminadoEm());
    }

    @Test
    void estadosFinaisSaoEntregueECancelado() {
        assertEquals(List.of("ENTREGUE", "CANCELADO"), RetencaoDocumentosService.ESTADOS_FINAIS);
    }

    @Test
    void seOFicheiroNaoForApagadoVoltaATentarNaProximaExecucao() {
        DocumentoIdentificacao d = doc(1L, "abc.jpg");
        expirados(d);
        when(storage.delete("abc.jpg")).thenReturn(false);

        assertEquals(0, service.eliminarExpirados());

        assertEquals("abc.jpg", d.getCaminhoFicheiro());
        assertNull(d.getEliminadoEm());
    }

    @Test
    void umaFalhaNaoImpedeAsOutras() {
        DocumentoIdentificacao mau = doc(1L, "mau.jpg");
        DocumentoIdentificacao bom = doc(2L, "bom.jpg");
        expirados(mau, bom);
        when(storage.delete("mau.jpg")).thenReturn(false);

        assertEquals(1, service.eliminarExpirados());
        assertNotNull(bom.getEliminadoEm());
        assertNull(mau.getEliminadoEm());
    }

    @Test
    void consultaOEstadoDoClienteUmaSoVezPorCliente() {
        expirados(doc(1L, "a.jpg"), doc(1L, "b.jpg"), doc(1L, "c.jpg"));
        assertEquals(3, service.eliminarExpirados());
        verify(pedidos, times(1)).existsByClienteIdAndEstadoNotIn(eq(1L), anyCollection());
    }

    @Test
    void semDocumentosExpiradosNaoFazNada() {
        when(documentos.findByEliminarAposBeforeAndEliminadoEmIsNull(any())).thenReturn(List.of());
        assertEquals(0, service.eliminarExpirados());
        verifyNoInteractions(storage);
    }

    @Test
    void registoSemCaminhoFicaMarcadoSemChamarOArmazenamento() {
        DocumentoIdentificacao d = doc(1L, null);
        expirados(d);
        assertEquals(1, service.eliminarExpirados());
        verify(storage, never()).delete(any());
        assertNotNull(d.getEliminadoEm());
    }
}
