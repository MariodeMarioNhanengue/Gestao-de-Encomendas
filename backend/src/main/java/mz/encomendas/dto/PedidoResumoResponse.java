package mz.encomendas.dto;

import java.math.BigDecimal;

/** Resumo calculado pelo servidor antes de o cliente confirmar (RF07, RN14). Não grava nada. */
public record PedidoResumoResponse(
        Long produtoId, String produtoNome, String moeda,
        BigDecimal precoUnitario, int quantidade,
        BigDecimal subtotal, BigDecimal taxaEntrega, BigDecimal total,
        ZonaEntregaResponse zona) {}
