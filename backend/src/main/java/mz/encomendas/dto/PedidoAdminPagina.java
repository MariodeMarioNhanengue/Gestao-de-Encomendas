package mz.encomendas.dto;

import java.util.List;

public record PedidoAdminPagina(List<PedidoAdminResumo> itens, long total, int pagina, int tamanho, int totalPaginas) {}
