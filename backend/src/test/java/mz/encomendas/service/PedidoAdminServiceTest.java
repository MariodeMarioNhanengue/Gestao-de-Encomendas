package mz.encomendas.service;

import mz.encomendas.dto.EstadoRequest;
import mz.encomendas.dto.PedidoAdminDetalhe;
import mz.encomendas.dto.WhatsAppClienteResponse;
import mz.encomendas.exception.ApiException;
import mz.encomendas.model.*;
import mz.encomendas.repository.*;
import mz.encomendas.storage.DocumentStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** RF13–RF17: estados com histórico (RN10, RN11), devolução de stock (RN17), prazo e WhatsApp (RN08), foto do BI. */
class PedidoAdminServiceTest {

    private final PedidoRepository pedidos = mock(PedidoRepository.class);
    private final ProdutoRepository produtos = mock(ProdutoRepository.class);
    private final DocumentoIdentificacaoRepository documentos = mock(DocumentoIdentificacaoRepository.class);
    private final NotificacaoRepository notificacoes = mock(NotificacaoRepository.class);
    private final AdministradorRepository admins = mock(AdministradorRepository.class);
    private final DocumentStorage storage = mock(DocumentStorage.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-26T10:00:00Z"), ZoneId.of("Africa/Maputo"));

    private PedidoAdminService service;
    private Pedido pedido;
    private Produto produto;

    @BeforeEach
    void preparar() {
        service = new PedidoAdminService(pedidos, produtos, documentos, notificacoes, admins, storage, clock);

        produto = new Produto();
        produto.setId(1L);
        produto.setNome("Carregador");
        produto.setMoeda("MZN");
        produto.setStock(5);

        Cliente cliente = new Cliente();
        cliente.setId(3L);
        cliente.setNomeCompleto("Maria da Silva");
        cliente.setNumeroBi("110100123456A");
        cliente.setTelefone("+258841234567");

        ZonaEntrega zona = new ZonaEntrega();
        zona.setProvincia("Maputo");
        zona.setCidade("Maputo Cidade");

        pedido = new Pedido();
        pedido.setId(10L);
        pedido.setCodigo("ENC-2026-000010");
        pedido.setCliente(cliente);
        pedido.setZonaEntrega(zona);
        pedido.setBairro("Polana");
        pedido.setTotal(new BigDecimal("1950.00"));
        pedido.setCriadoEm(LocalDateTime.of(2026, 11, 26, 12, 0));

        ItemPedido item = new ItemPedido();
        item.setPedido(pedido);
        item.setProduto(produto);
        item.setNomeProduto("Carregador");
        item.setQuantidade(3);
        item.setPrecoUnitario(new BigDecimal("650.00"));
        item.setTotalLinha(new BigDecimal("1950.00"));
        pedido.getItens().add(item);

        Administrador admin = new Administrador();
        admin.setId(9L);
        admin.setNome("Admin");

        when(pedidos.findById(10L)).thenReturn(Optional.of(pedido));
        when(produtos.findWithLockById(1L)).thenReturn(Optional.of(produto));
        when(admins.findByEmailIgnoreCase("admin@exemplo.com")).thenReturn(Optional.of(admin));
    }

    private static EstadoRequest para(String estado) {
        return new EstadoRequest(estado, null);
    }

    private ApiException erro(Runnable r) {
        return assertThrows(ApiException.class, r::run);
    }

    // ---------- estados ----------

    @Test
    void avancaDeEstadoERegistaOHistoricoComOAdmin() {
        PedidoAdminDetalhe d = service.alterarEstado(10L, new EstadoRequest("EM_ANALISE", "A verificar BI"), "admin@exemplo.com");

        assertEquals("EM_ANALISE", d.estado());
        assertEquals("EM_ANALISE", pedido.getEstado());
        HistoricoEstadoPedido h = pedido.getHistorico().get(0);
        assertEquals("PENDENTE", h.getEstadoAnterior());
        assertEquals("EM_ANALISE", h.getEstadoNovo());
        assertEquals(9L, h.getAlteradoPor());
        assertEquals("A verificar BI", h.getNota());
    }

    @Test
    void naoSaltaDePendenteParaEntregue() {
        ApiException e = erro(() -> service.alterarEstado(10L, para("ENTREGUE"), "admin@exemplo.com"));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertEquals("PENDENTE", pedido.getEstado());
        assertTrue(pedido.getHistorico().isEmpty());
    }

    @Test
    void estadoInvalidoDa400() {
        assertEquals(HttpStatus.BAD_REQUEST, erro(() -> service.alterarEstado(10L, para("XPTO"), "admin@exemplo.com")).getStatus());
    }

    @Test
    void cancelarDevolveOStock() {
        service.alterarEstado(10L, para("CANCELADO"), "admin@exemplo.com");
        assertEquals("CANCELADO", pedido.getEstado());
        assertEquals(8, produto.getStock());                         // 5 + 3
    }

    @Test
    void naoCancelaDepoisDeEmEntrega() {
        pedido.setEstado("EM_ENTREGA");
        ApiException e = erro(() -> service.alterarEstado(10L, para("CANCELADO"), "admin@exemplo.com"));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertEquals(5, produto.getStock());
    }

    @Test
    void encomendaInexistenteDa404() {
        assertEquals(HttpStatus.NOT_FOUND, erro(() -> service.detalhe(99L)).getStatus());
    }

    // ---------- prazo e WhatsApp ----------

    @Test
    void naoPermiteMudarOPrazoDeEncomendaFinalizada() {
        pedido.setEstado("ENTREGUE");
        assertEquals(HttpStatus.CONFLICT, erro(() -> service.definirPrazo(10L, 3)).getStatus());
    }

    @Test
    void whatsappSoDepoisDeDefinirOPrazo() {
        ApiException e = erro(() -> service.whatsappCliente(10L));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertTrue(e.getMessage().contains("prazo"));
        verify(notificacoes, never()).save(any());
    }

    @Test
    void comPrazoGeraOLinkERegistaANotificacao() {
        service.definirPrazo(10L, 3);
        WhatsAppClienteResponse r = service.whatsappCliente(10L);

        assertTrue(r.link().startsWith("https://wa.me/258841234567?text="));
        assertTrue(r.mensagem().contains("ENC-2026-000010") && r.mensagem().contains("3 dias"));
        verify(notificacoes).save(any(Notificacao.class));
    }

    // ---------- listagem e foto ----------

    @Test
    void listarComEstadoInvalidoDa400() {
        assertEquals(HttpStatus.BAD_REQUEST, erro(() -> service.listar("XPTO", null, null, null, 0, 20)).getStatus());
    }

    @Test
    void semDocumentoAFotoDa404() {
        assertEquals(HttpStatus.NOT_FOUND, erro(() -> service.fotoBi(10L)).getStatus());
        verifyNoInteractions(storage);
    }

    @Test
    void devolveAFotoLidaDoArmazenamentoPrivado() {
        DocumentoIdentificacao d = new DocumentoIdentificacao();
        d.setCaminhoFicheiro("abc.png");
        d.setMimeType("image/png");
        when(documentos.findFirstByClienteIdOrderByIdDesc(3L)).thenReturn(Optional.of(d));
        when(storage.read("abc.png")).thenReturn(new byte[]{1, 2, 3});

        PedidoAdminService.Ficheiro f = service.fotoBi(10L);
        assertArrayEquals(new byte[]{1, 2, 3}, f.bytes());
        assertEquals("image/png", f.mimeType());
    }
}
