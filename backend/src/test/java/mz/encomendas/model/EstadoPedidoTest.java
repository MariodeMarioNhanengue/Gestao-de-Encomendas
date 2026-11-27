package mz.encomendas.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static mz.encomendas.model.EstadoPedido.*;
import static org.junit.jupiter.api.Assertions.*;

/** RN10 (ordem dos estados) e RN11 (cancelar só antes de EM_ENTREGA). */
class EstadoPedidoTest {

    @Test
    void segueAOrdemDefinida() {
        assertEquals(List.of(EM_ANALISE, CANCELADO), PENDENTE.transicoesPermitidas());
        assertEquals(List.of(CONFIRMADO, CANCELADO), EM_ANALISE.transicoesPermitidas());
        assertEquals(List.of(EM_ENTREGA, CANCELADO), CONFIRMADO.transicoesPermitidas());
        assertEquals(List.of(ENTREGUE), EM_ENTREGA.transicoesPermitidas());
    }

    @Test
    void naoSaltaEstados() {
        assertFalse(PENDENTE.podeIrPara(ENTREGUE));
        assertFalse(PENDENTE.podeIrPara(CONFIRMADO));
        assertFalse(EM_ANALISE.podeIrPara(EM_ENTREGA));
        assertFalse(CONFIRMADO.podeIrPara(ENTREGUE));
    }

    @Test
    void naoVoltaAtras() {
        assertFalse(EM_ANALISE.podeIrPara(PENDENTE));
        assertFalse(ENTREGUE.podeIrPara(EM_ENTREGA));
    }

    @Test
    void cancelaSoAntesDaEntrega() {
        assertTrue(PENDENTE.podeIrPara(CANCELADO));
        assertTrue(EM_ANALISE.podeIrPara(CANCELADO));
        assertTrue(CONFIRMADO.podeIrPara(CANCELADO));
        assertFalse(EM_ENTREGA.podeIrPara(CANCELADO));
        assertFalse(ENTREGUE.podeIrPara(CANCELADO));
    }

    @Test
    void estadosFinaisNaoTemSaida() {
        assertTrue(ENTREGUE.finalizado() && CANCELADO.finalizado());
        assertTrue(ENTREGUE.transicoesPermitidas().isEmpty());
        assertTrue(CANCELADO.transicoesPermitidas().isEmpty());
        assertFalse(EM_ENTREGA.finalizado());
    }
}
