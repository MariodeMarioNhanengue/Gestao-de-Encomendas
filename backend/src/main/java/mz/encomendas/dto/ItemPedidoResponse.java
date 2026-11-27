package mz.encomendas.dto;

import java.math.BigDecimal;

public record ItemPedidoResponse(String nomeProduto, BigDecimal precoUnitario, int quantidade, BigDecimal totalLinha) {}
