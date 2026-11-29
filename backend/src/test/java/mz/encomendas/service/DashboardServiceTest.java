package mz.encomendas.service;

import mz.encomendas.dto.DashboardResponse;
import mz.encomendas.model.Produto;
import mz.encomendas.repository.ItemPedidoRepository;
import mz.encomendas.repository.PedidoRepository;
import mz.encomendas.repository.ProdutoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** RF18: números do dashboard. */
class DashboardServiceTest {

    private static final LocalDateTime INICIO_HOJE = LocalDateTime.of(2026, 11, 28, 0, 0);
    private static final LocalDateTime HA_30_DIAS = LocalDateTime.of(2026, 10, 30, 0, 0);

    private final PedidoRepository pedidos = mock(PedidoRepository.class);
    private final ItemPedidoRepository itens = mock(ItemPedidoRepository.class);
    private final ProdutoRepository produtos = mock(ProdutoRepository.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-28T10:00:00Z"), ZoneId.of("Africa/Maputo"));
    private DashboardService service;

    @BeforeEach
    void preparar() {
        service = new DashboardService(pedidos, itens, produtos, clock, 3);

        when(pedidos.contarPorEstado()).thenReturn(List.of(new Object[]{"PENDENTE", 3L}, new Object[]{"ENTREGUE", 2L}));
        when(pedidos.countByCriadoEmGreaterThanEqual(INICIO_HOJE)).thenReturn(2L);
        when(pedidos.countByCriadoEmGreaterThanEqual(HA_30_DIAS)).thenReturn(9L);
        when(pedidos.somaNaoCancelados(HA_30_DIAS)).thenReturn(new BigDecimal("12500.00"));
        when(pedidos.somaEntregues(HA_30_DIAS)).thenReturn(null);
        when(pedidos.contarPorCidade(HA_30_DIAS)).thenReturn(List.of(new Object[]{"Maputo Cidade", 5L}, new Object[]{"Matola", 4L}));
        when(itens.maisEncomendados(eq(HA_30_DIAS), any())).thenReturn(List.<Object[]>of(new Object[]{1L, "Carregador", 7L, 4L}));

        Produto p = new Produto();
        p.setId(2L);
        p.setNome("Cabo USB");
        p.setStock(1);
        when(produtos.findByAtivoTrueAndStockLessThanEqualOrderByStockAscNomeAsc(eq(3), any())).thenReturn(List.of(p));
    }

    @Test
    void contaPedidosPorEstadoComTodosOsEstadosPresentes() {
        DashboardResponse r = service.resumo(30);
        assertEquals(6, r.porEstado().size());
        assertEquals(3L, r.porEstado().get("PENDENTE"));
        assertEquals(2L, r.porEstado().get("ENTREGUE"));
        assertEquals(0L, r.porEstado().get("CANCELADO"));
        assertEquals(5L, r.totalPedidos());
    }

    @Test
    void periodoEHojeUsamAHoraDeMaputo() {
        DashboardResponse r = service.resumo(30);
        assertEquals(2L, r.pedidosHoje());
        assertEquals(9L, r.pedidosNoPeriodo());
        assertEquals(30, r.dias());
    }

    @Test
    void valoresNulosViramZero() {
        DashboardResponse r = service.resumo(30);
        assertEquals(new BigDecimal("12500.00"), r.valorNoPeriodo());
        assertEquals(0, BigDecimal.ZERO.compareTo(r.valorEntregueNoPeriodo()));
        assertEquals("MZN", r.moeda());
    }

    @Test
    void produtosMaisEncomendadosZonasEStockBaixo() {
        DashboardResponse r = service.resumo(30);
        assertEquals(new DashboardResponse.ProdutoTop(1L, "Carregador", 7L, 4L), r.maisEncomendados().get(0));
        assertEquals(new DashboardResponse.ZonaTotal("Maputo Cidade", 5L), r.porZona().get(0));
        assertEquals(new DashboardResponse.StockBaixo(2L, "Cabo USB", 1), r.stockBaixo().get(0));
    }

    @Test
    void aJanelaDeDiasFicaEntre1E365() {
        assertEquals(1, service.resumo(0).dias());
        assertEquals(1, service.resumo(-5).dias());
        assertEquals(365, service.resumo(9999).dias());
    }
}
