package mz.encomendas.service;

import mz.encomendas.dto.ItemPedidoResponse;
import mz.encomendas.dto.PedidoResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MensagensAdminTest {

    private static final String LINK = "http://localhost:5173/admin/encomendas/7";

    private static PedidoResponse pedido() {
        return new PedidoResponse("ENC-2026-000007", "PENDENTE", LocalDateTime.of(2026, 11, 26, 12, 0), "Maria da Silva",
                List.of(new ItemPedidoResponse("Carregador Rápido 20W", new BigDecimal("650.00"), 3, new BigDecimal("1950.00"))),
                new BigDecimal("1950.00"), new BigDecimal("100.00"), new BigDecimal("2050.00"), "MZN",
                "Maputo", "Maputo Cidade", "Polana", "Perto do mercado");
    }

    @Test
    void emailTemOsDadosParaAnalisarMasNaoOBi() {
        String t = MensagensAdmin.emailNovaEncomenda(pedido(), "+258841234567", LINK);
        assertTrue(t.contains("ENC-2026-000007") && t.contains("Maria da Silva") && t.contains("+258841234567"));
        assertTrue(t.contains("3 x Carregador Rápido 20W") && t.contains("2050.00 MZN"));
        assertTrue(t.contains("Polana") && t.contains("Perto do mercado") && t.contains(LINK));
        assertFalse(t.contains("110100123456"));
    }

    @Test
    void whatsappParaOAdminNaoLevaDadosDoCliente() {
        String t = MensagensAdmin.whatsappNovaEncomenda(pedido(), LINK);
        assertTrue(t.contains("ENC-2026-000007") && t.contains("2050.00 MZN") && t.contains(LINK));
        assertFalse(t.contains("Maria"), "o nome do cliente não vai por serviço de terceiros");
        assertFalse(t.contains("+258") || t.contains("84"), "nem o telefone");
        assertFalse(t.contains("Polana"), "nem o bairro");
    }

    private static String msgCliente(int dias) {
        return MensagensAdmin.mensagemCliente("Maria da Silva", "ENC-2026-000007", "3 x Carregador Rápido 20W",
                new BigDecimal("18500.00"), "MZN", "Polana, Maputo Cidade", dias);
    }

    @Test
    void mensagemClienteTemOsDadosDaEncomenda() {
        String t = msgCliente(3);
        assertTrue(t.contains("Olá Maria da Silva") && t.contains("ENC-2026-000007"));
        assertTrue(t.contains("Produto: 3 x Carregador Rápido 20W"));
        assertTrue(t.contains("Total (com entrega): 18 500,00 MTn"), t);
        assertTrue(t.contains("Entrega: Polana, Maputo Cidade") && t.contains("Mix Center"));
    }

    @Test
    void mensagemClienteConcordaNoPlural() {
        assertTrue(msgCliente(1).contains("Prazo de entrega: 1 dia\n"));
        assertTrue(msgCliente(3).contains("Prazo de entrega: 3 dias\n"));
    }

    @Test
    void linkWhatsAppWebVaiDiretoParaAConversa() {
        String l = MensagensAdmin.linkWhatsAppWeb("+258841234567", "Olá Maria & família\nPrazo: 3 dias");
        assertTrue(l.startsWith("https://web.whatsapp.com/send?phone=258841234567&text="), l);
        assertFalse(l.contains(" ") || l.contains("\n"));
        assertTrue(l.contains("%20") && l.contains("%26") && l.contains("%0A"), l);
    }

    @Test
    void dinheiroFicaNoFormatoDoSite() {
        assertEquals("650,00 MTn", MensagensAdmin.dinheiroPt(new BigDecimal("650"), "MZN"));
        assertEquals("1 234 567,50 MTn", MensagensAdmin.dinheiroPt(new BigDecimal("1234567.5"), "MZN"));
        assertEquals("10,00 USD", MensagensAdmin.dinheiroPt(new BigDecimal("10"), "USD"));
    }

    @Test
    void linkWaMeUsaSoDigitosEEscapaOTexto() {
        String l = MensagensAdmin.linkWaMe("+258841234567", "Olá Maria & família");
        assertTrue(l.startsWith("https://wa.me/258841234567?text="));
        assertFalse(l.contains(" ") || l.contains("&f") || l.contains("+Maria"));
        assertTrue(l.contains("%20") && l.contains("%26"));
    }
}
