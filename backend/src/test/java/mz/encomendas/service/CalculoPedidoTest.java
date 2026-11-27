package mz.encomendas.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** RF24 e RN14: cálculo do subtotal e do total. */
class CalculoPedidoTest {

    private static BigDecimal bd(String v) { return new BigDecimal(v); }

    @Test
    void exemploDoDocumento_650_vezes_3_da_1950() {
        CalculoPedido c = CalculoPedido.calcular(bd("650.00"), 3, bd("0"));
        assertEquals(bd("1950.00"), c.subtotal());
        assertEquals(bd("1950.00"), c.total());
    }

    @Test
    void totalSomaATaxaDeEntrega() {
        CalculoPedido c = CalculoPedido.calcular(bd("650.00"), 3, bd("150"));
        assertEquals(bd("1950.00"), c.subtotal());
        assertEquals(bd("150.00"), c.taxaEntrega());
        assertEquals(bd("2100.00"), c.total());
    }

    @Test
    void naoHaErrosDeVirgulaFlutuante() {
        // 0.1 x 3 em double dá 0.30000000000000004
        assertEquals(bd("0.30"), CalculoPedido.calcular(bd("0.10"), 3, null).subtotal());
        assertEquals(bd("19.98"), CalculoPedido.calcular(bd("6.66"), 3, null).subtotal());
    }

    @Test
    void taxaNulaContaComoZero() {
        assertEquals(bd("0.00"), CalculoPedido.calcular(bd("100"), 1, null).taxaEntrega());
    }

    @Test
    void guardaPrecoUnitarioEQuantidade() {
        CalculoPedido c = CalculoPedido.calcular(bd("8500"), 2, bd("0"));
        assertEquals(bd("8500.00"), c.precoUnitario());
        assertEquals(2, c.quantidade());
        assertEquals(bd("17000.00"), c.total());
    }
}
