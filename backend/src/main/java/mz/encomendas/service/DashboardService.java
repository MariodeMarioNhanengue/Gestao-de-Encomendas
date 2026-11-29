package mz.encomendas.service;

import mz.encomendas.dto.DashboardResponse;
import mz.encomendas.model.EstadoPedido;
import mz.encomendas.model.Produto;
import mz.encomendas.repository.ItemPedidoRepository;
import mz.encomendas.repository.PedidoRepository;
import mz.encomendas.repository.ProdutoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** RF18: totais por estado, valores, produtos mais encomendados, zonas e stock baixo. */
@Service
public class DashboardService {

    private final PedidoRepository pedidos;
    private final ItemPedidoRepository itens;
    private final ProdutoRepository produtos;
    private final Clock clock;
    private final int limiteStockBaixo;

    public DashboardService(PedidoRepository pedidos, ItemPedidoRepository itens, ProdutoRepository produtos, Clock clock,
                            @Value("${app.dashboard.low-stock:3}") int limiteStockBaixo) {
        this.pedidos = pedidos;
        this.itens = itens;
        this.produtos = produtos;
        this.clock = clock;
        this.limiteStockBaixo = limiteStockBaixo;
    }

    @Transactional(readOnly = true)
    public DashboardResponse resumo(int diasPedidos) {
        int dias = Math.min(Math.max(diasPedidos, 1), 365);
        LocalDate hoje = LocalDate.now(clock);
        LocalDateTime inicioHoje = hoje.atStartOfDay();
        LocalDateTime de = hoje.minusDays(dias - 1L).atStartOfDay();

        Map<String, Long> porEstado = new LinkedHashMap<>();
        for (EstadoPedido e : EstadoPedido.values()) porEstado.put(e.name(), 0L);
        for (Object[] l : pedidos.contarPorEstado()) porEstado.put((String) l[0], (Long) l[1]);

        List<DashboardResponse.ProdutoTop> top = itens.maisEncomendados(de, PageRequest.of(0, 5)).stream()
                .map(l -> new DashboardResponse.ProdutoTop((Long) l[0], (String) l[1], (Long) l[2], (Long) l[3])).toList();
        List<DashboardResponse.ZonaTotal> zonas = pedidos.contarPorCidade(de).stream()
                .map(l -> new DashboardResponse.ZonaTotal((String) l[0], (Long) l[1])).toList();
        List<DashboardResponse.StockBaixo> stock = produtos
                .findByAtivoTrueAndStockLessThanEqualOrderByStockAscNomeAsc(limiteStockBaixo, PageRequest.of(0, 10)).stream()
                .map((Produto p) -> new DashboardResponse.StockBaixo(p.getId(), p.getNome(), p.getStock())).toList();

        return new DashboardResponse(dias, porEstado,
                porEstado.values().stream().mapToLong(Long::longValue).sum(),
                pedidos.countByCriadoEmGreaterThanEqual(inicioHoje),
                pedidos.countByCriadoEmGreaterThanEqual(de),
                zeroSeNulo(pedidos.somaNaoCancelados(de)), zeroSeNulo(pedidos.somaEntregues(de)), "MZN",
                top, zonas, stock);
    }

    private static BigDecimal zeroSeNulo(BigDecimal v) {
        return v == null ? BigDecimal.ZERO.setScale(2) : v;
    }
}
