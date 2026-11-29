package mz.encomendas.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Resposta pública da consulta (RF09). Só tem o que o cliente precisa: nunca o BI, o telefone, o email,
 * nem as notas internas do administrador.
 */
public record PedidoConsultaResponse(
        String codigo, String estado, LocalDateTime criadoEm, List<ItemPedidoResponse> itens,
        BigDecimal subtotal, BigDecimal taxaEntrega, BigDecimal total, String moeda,
        String cidade, String bairro, Integer prazoEntregaDias, List<Passo> historico) {

    /** Um estado por que a encomenda passou, e quando. */
    public record Passo(String estado, LocalDateTime em) {}
}
