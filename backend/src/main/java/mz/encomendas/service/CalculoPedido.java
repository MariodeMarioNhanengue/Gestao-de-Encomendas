package mz.encomendas.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * RN14: o total é sempre calculado no servidor com o preço da base de dados.
 * subtotal = preço × quantidade; total = subtotal + taxa de entrega (RF24).
 */
public record CalculoPedido(BigDecimal precoUnitario, int quantidade,
                            BigDecimal subtotal, BigDecimal taxaEntrega, BigDecimal total) {

    public static CalculoPedido calcular(BigDecimal preco, int quantidade, BigDecimal taxa) {
        BigDecimal unitario = preco.setScale(2, RoundingMode.HALF_UP);
        BigDecimal subtotal = unitario.multiply(BigDecimal.valueOf(quantidade));
        BigDecimal taxaEntrega = (taxa == null ? BigDecimal.ZERO : taxa).setScale(2, RoundingMode.HALF_UP);
        return new CalculoPedido(unitario, quantidade, subtotal, taxaEntrega, subtotal.add(taxaEntrega));
    }
}
