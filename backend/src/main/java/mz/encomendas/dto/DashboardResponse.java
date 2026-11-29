package mz.encomendas.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** RF18: números para o painel do admin. Pedidos cancelados não contam para valores, produtos e zonas. */
public record DashboardResponse(
        int dias, Map<String, Long> porEstado, long totalPedidos, long pedidosHoje, long pedidosNoPeriodo,
        BigDecimal valorNoPeriodo, BigDecimal valorEntregueNoPeriodo, String moeda,
        List<ProdutoTop> maisEncomendados, List<ZonaTotal> porZona, List<StockBaixo> stockBaixo) {

    public record ProdutoTop(Long produtoId, String nome, long quantidade, long pedidos) {}

    public record ZonaTotal(String cidade, long pedidos) {}

    public record StockBaixo(Long produtoId, String nome, int stock) {}
}
