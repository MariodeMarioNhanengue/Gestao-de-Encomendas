package mz.encomendas.service;

import mz.encomendas.dto.ItemPedidoResponse;
import mz.encomendas.dto.PedidoResponse;
import mz.encomendas.integration.EmailGateway;
import mz.encomendas.integration.WhatsAppGateway;
import mz.encomendas.model.Notificacao;
import mz.encomendas.repository.NotificacaoRepository;
import mz.encomendas.repository.PedidoRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** RF19/RF20: avisos ao admin e registo; uma falha nunca deve rebentar. */
class NotificacaoServiceTest {

    private final EmailGateway email = mock(EmailGateway.class);
    private final WhatsAppGateway whatsapp = mock(WhatsAppGateway.class);
    private final NotificacaoRepository notificacoes = mock(NotificacaoRepository.class);
    private final PedidoRepository pedidos = mock(PedidoRepository.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-26T10:00:00Z"), ZoneId.of("Africa/Maputo"));

    private NotificacaoService servico(String emailAdmin, String whatsappAdmin) {
        return new NotificacaoService(email, whatsapp, notificacoes, pedidos, clock, emailAdmin, whatsappAdmin, "http://localhost:5173/", true);
    }

    private static PedidoCriadoEvent evento() {
        PedidoResponse p = new PedidoResponse("ENC-2026-000007", "PENDENTE", LocalDateTime.of(2026, 11, 26, 12, 0), "Maria da Silva",
                List.of(new ItemPedidoResponse("Carregador", new BigDecimal("650.00"), 3, new BigDecimal("1950.00"))),
                new BigDecimal("1950.00"), BigDecimal.ZERO, new BigDecimal("1950.00"), "MZN",
                "Maputo", "Maputo Cidade", "Polana", null);
        return new PedidoCriadoEvent(7L, p, "+258851234567");
    }

    private List<Notificacao> registos(int esperados) {
        ArgumentCaptor<Notificacao> cap = ArgumentCaptor.forClass(Notificacao.class);
        verify(notificacoes, times(esperados)).save(cap.capture());
        return cap.getAllValues();
    }

    @Test
    void enviaEmailEWhatsappEregistaAmbos() throws Exception {
        servico("admin@exemplo.com", "84 123 4567").aoCriarPedido(evento());

        verify(email).enviar(eq("admin@exemplo.com"), contains("ENC-2026-000007"), anyString());
        verify(whatsapp).enviar(eq("+258841234567"), contains("http://localhost:5173/admin/encomendas/7"));
        List<Notificacao> r = registos(2);
        assertEquals("EMAIL", r.get(0).getCanal());
        assertEquals("WHATSAPP", r.get(1).getCanal());
        assertTrue(r.stream().allMatch(n -> "ENVIADA".equals(n.getEstado()) && n.getEnviadaEm() != null));
    }

    @Test
    void seOEmailFalharORegistoFicaFalhadoEOWhatsappContinua() throws Exception {
        doThrow(new RuntimeException("SMTP em baixo")).when(email).enviar(any(), any(), any());

        servico("admin@exemplo.com", "84 123 4567").aoCriarPedido(evento());

        verify(whatsapp).enviar(any(), any());
        List<Notificacao> r = registos(2);
        assertEquals("FALHADA", r.get(0).getEstado());
        assertTrue(r.get(0).getErro().contains("SMTP em baixo"));
        assertEquals("ENVIADA", r.get(1).getEstado());
    }

    @Test
    void seOWhatsappFalharORegistoFicaFalhado() throws Exception {
        doThrow(new IOException("HTTP 500")).when(whatsapp).enviar(any(), any());

        servico("admin@exemplo.com", "84 123 4567").aoCriarPedido(evento());

        List<Notificacao> r = registos(2);
        assertEquals("ENVIADA", r.get(0).getEstado());
        assertEquals("FALHADA", r.get(1).getEstado());
        assertNull(r.get(1).getEnviadaEm());
    }

    @Test
    void semNumeroDeWhatsappNaoHaAvisoNemRegistoDeWhatsapp() throws Exception {
        servico("admin@exemplo.com", "").aoCriarPedido(evento());

        verify(whatsapp, never()).enviar(any(), any());
        assertEquals(1, registos(1).size());
    }

    @Test
    void numeroDoAdminInvalidoFicaRegistadoSemChamarOServico() throws Exception {
        servico("admin@exemplo.com", "123").aoCriarPedido(evento());

        verify(whatsapp, never()).enviar(any(), any());
        List<Notificacao> r = registos(2);
        assertEquals("FALHADA", r.get(1).getEstado());
        assertTrue(r.get(1).getErro().contains("ADMIN_WHATSAPP"));
    }

    @Test
    void semEmailConfiguradoRegistaFalhaEmVezDeRebentar() throws Exception {
        servico("", "").aoCriarPedido(evento());

        verify(email, never()).enviar(any(), any(), any());
        assertEquals("FALHADA", registos(1).get(0).getEstado());
    }

    @Test
    void enviaEmailAoClienteERegistaOResultado() throws Exception {
        servico("admin@exemplo.com", "").aoAvisarCliente(new ClienteAvisoEvent(7L, "maria@exemplo.com", "Encomenda ENC-2026-000007 confirmada", "Corpo"));

        verify(email).enviar("maria@exemplo.com", "Encomenda ENC-2026-000007 confirmada", "Corpo");
        Notificacao n = registos(1).get(0);
        assertEquals("EMAIL", n.getCanal());
        assertEquals("maria@exemplo.com", n.getDestinatario());
        assertEquals("ENVIADA", n.getEstado());
    }

    @Test
    void seOEmailAoClienteFalharFicaRegistadoSemRebentar() throws Exception {
        doThrow(new RuntimeException("SMTP em baixo")).when(email).enviar(any(), any(), any());

        servico("admin@exemplo.com", "").aoAvisarCliente(new ClienteAvisoEvent(7L, "maria@exemplo.com", "Assunto", "Corpo"));

        Notificacao n = registos(1).get(0);
        assertEquals("FALHADA", n.getEstado());
        assertTrue(n.getErro().contains("SMTP em baixo"));
    }

    @Test
    void comOEmailAoClienteDesligadoNaoEnviaNada() throws Exception {
        new NotificacaoService(email, whatsapp, notificacoes, pedidos, clock, "admin@exemplo.com", "", "http://localhost:5173", false)
                .aoAvisarCliente(new ClienteAvisoEvent(7L, "maria@exemplo.com", "Assunto", "Corpo"));

        verify(email, never()).enviar(any(), any(), any());
        verify(notificacoes, never()).save(any());
    }

    @Test
    void oRegistoMostraACausaRealDaFalhaDoEmail() throws Exception {
        doThrow(new RuntimeException("Could not parse mail", new IllegalArgumentException("Illegal address")))
                .when(email).enviar(any(), any(), any());

        servico("admin@exemplo.com", "").aoCriarPedido(evento());

        String erro = registos(1).get(0).getErro();
        assertTrue(erro.contains("Could not parse mail") && erro.contains("Illegal address"), erro);
    }
}
