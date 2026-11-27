package mz.encomendas.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Confirmação da encomenda (RF08). Não devolve o BI nem o telefone: são dados sensíveis. */
public record PedidoResponse(
        String codigo, String estado, LocalDateTime criadoEm, String clienteNome,
        List<ItemPedidoResponse> itens,
        BigDecimal subtotal, BigDecimal taxaEntrega, BigDecimal total, String moeda,
        String provincia, String cidade, String bairro, String enderecoDetalhe) {}
