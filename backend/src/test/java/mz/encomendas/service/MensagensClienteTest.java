package mz.encomendas.service;

import mz.encomendas.model.EstadoPedido;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/** Emails ao cliente: o que dizem e o que nunca podem dizer. */
class MensagensClienteTest {

    private static MensagensCliente.Dados dados(Integer prazo) {
        return new MensagensCliente.Dados("Maria da Silva", "ENC-2026-000007", "3 x Carregador Rápido 20W",
                new BigDecimal("18500.00"), "MZN", "Polana, Maputo Cidade", prazo,
                "http://localhost:5173/consultar?codigo=ENC-2026-000007");
    }

    @Test
    void cadaEstadoTemAssuntoEPropriosComOCodigo() {
        for (EstadoPedido e : EstadoPedido.values()) {
            assertTrue(MensagensCliente.assuntoEstado("ENC-2026-000007", e).contains("ENC-2026-000007"), e.name());
            assertTrue(MensagensCliente.corpoEstado(dados(3), e).contains("Olá Maria da Silva"), e.name());
        }
    }

    @Test
    void emAnaliseDizQueEstamosAVerificar() {
        assertTrue(MensagensCliente.assuntoEstado("ENC-2026-000007", EstadoPedido.EM_ANALISE).contains("verificar"));
        assertTrue(MensagensCliente.corpoEstado(dados(null), EstadoPedido.EM_ANALISE).contains("verificar os dados"));
    }

    @Test
    void corpoTemOsDadosDaEncomendaEOLinkDeConsulta() {
        String t = MensagensCliente.corpoEstado(dados(3), EstadoPedido.CONFIRMADO);
        assertTrue(t.contains("Produto: 3 x Carregador Rápido 20W"));
        assertTrue(t.contains("Total (com entrega): 18 500,00 MTn"), t);
        assertTrue(t.contains("Entrega: Polana, Maputo Cidade"));
        assertTrue(t.contains("Prazo de entrega: 3 dias"));
        assertTrue(t.contains("http://localhost:5173/consultar?codigo=ENC-2026-000007") && t.contains("Mix Center"));
    }

    @Test
    void prazoSoApareceSeExisteEAEncomendaAindaNaoTerminou() {
        assertFalse(MensagensCliente.corpoEstado(dados(null), EstadoPedido.CONFIRMADO).contains("Prazo de entrega"));
        assertFalse(MensagensCliente.corpoEstado(dados(3), EstadoPedido.ENTREGUE).contains("Prazo de entrega"));
        assertFalse(MensagensCliente.corpoEstado(dados(3), EstadoPedido.CANCELADO).contains("Prazo de entrega"));
        assertTrue(MensagensCliente.corpoEstado(dados(1), EstadoPedido.EM_ENTREGA).contains("Prazo de entrega: 1 dia\n"));
    }

    @Test
    void emailDoPrazoTemAMensagemDoWhatsappMaisOLink() {
        String t = MensagensCliente.corpoPrazo(dados(3));
        assertTrue(t.contains("a sua encomenda ENC-2026-000007 foi recebida") && t.contains("Prazo de entrega: 3 dias"));
        assertTrue(t.contains("/consultar?codigo=ENC-2026-000007"));
        assertTrue(MensagensCliente.assuntoPrazo("ENC-2026-000007").contains("prazo de entrega"));
    }

    @Test
    void nuncaLevaBiTelefoneNemNotas() {
        for (EstadoPedido e : EstadoPedido.values()) {
            String t = MensagensCliente.corpoEstado(dados(3), e).toLowerCase();
            assertFalse(t.contains("+258") || t.contains("110100") || t.contains("nota interna"), e.name());
        }
    }
}
