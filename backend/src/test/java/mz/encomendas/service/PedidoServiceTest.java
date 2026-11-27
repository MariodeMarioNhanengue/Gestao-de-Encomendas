package mz.encomendas.service;

import mz.encomendas.dto.PedidoForm;
import mz.encomendas.dto.PedidoResponse;
import mz.encomendas.dto.PedidoResumoResponse;
import mz.encomendas.exception.ApiException;
import mz.encomendas.model.*;
import mz.encomendas.repository.*;
import mz.encomendas.storage.DocumentStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Critérios de aceitação da Sprint 3 (secção 12 do documento): RN01, RN03, RN04, RN05, RN09, RN12, RN14, RN16, RN17. */
class PedidoServiceTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F'};
    private static final byte[] GIF = "GIF89a....".getBytes();
    private static final String BI = "110100123456A";

    private final ProdutoRepository produtos = mock(ProdutoRepository.class);
    private final ZonaEntregaRepository zonas = mock(ZonaEntregaRepository.class);
    private final ClienteRepository clientes = mock(ClienteRepository.class);
    private final PedidoRepository pedidos = mock(PedidoRepository.class);
    private final DocumentoIdentificacaoRepository documentos = mock(DocumentoIdentificacaoRepository.class);
    private final DocumentStorage storage = mock(DocumentStorage.class);
    private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-21T10:00:00Z"), ZoneId.of("Africa/Maputo"));

    private PedidoService service;
    private Categoria categoria;
    private Produto produto;
    private ZonaEntrega maputo;

    @BeforeEach
    void preparar() {
        service = new PedidoService(produtos, zonas, clientes, pedidos, documentos, storage, clock, eventos, 10, 90);

        categoria = new Categoria();
        categoria.setId(1L);
        categoria.setNome("Acessórios Eletrónicos");
        categoria.setAtiva(true);

        produto = new Produto();
        produto.setId(1L);
        produto.setCategoria(categoria);
        produto.setNome("Carregador Rápido 20W");
        produto.setPreco(new BigDecimal("650.00"));
        produto.setMoeda("MZN");
        produto.setStock(25);
        produto.setAtivo(true);

        maputo = zona(1L, "Maputo Cidade", "100.00");
        ZonaEntrega matola = zona(2L, "Matola", "150.00");

        when(produtos.findWithLockById(1L)).thenReturn(Optional.of(produto));
        when(produtos.findById(1L)).thenReturn(Optional.of(produto));
        when(zonas.findByIdAndAtivaTrue(1L)).thenReturn(Optional.of(maputo));
        when(zonas.findByAtivaTrueOrderByProvinciaAscCidadeAsc()).thenReturn(List.of(maputo, matola));
        when(clientes.findByNumeroBi(any())).thenReturn(Optional.empty());
        when(clientes.save(any(Cliente.class))).thenAnswer(i -> i.getArgument(0));
        when(storage.store(any(), any())).thenReturn("chave-bi");
        when(pedidos.save(any(Pedido.class))).thenAnswer(i -> {
            Pedido p = i.getArgument(0);
            p.setId(123L);
            return p;
        });
    }

    private static ZonaEntrega zona(Long id, String cidade, String taxa) {
        ZonaEntrega z = new ZonaEntrega();
        z.setId(id);
        z.setProvincia("Maputo");
        z.setCidade(cidade);
        z.setTaxaEntrega(new BigDecimal(taxa));
        z.setAtiva(true);
        return z;
    }

    private static PedidoForm form(long zonaId, int quantidade, byte[] foto) {
        MockMultipartFile f = foto == null ? null : new MockMultipartFile("fotoBi", "bi.jpg", "image/jpeg", foto);
        return new PedidoForm(1L, quantidade, "Maria da Silva", BI, "84 123 4567", true, null,
                zonaId, "Polana Cimento", "Perto do mercado", true, f);
    }

    private static ApiException erro(Runnable acao) {
        return assertThrows(ApiException.class, acao::run);
    }

    // ---------- caminho feliz ----------

    @Test
    void criaEncomendaComCodigoETotalCalculadoNoServidor() {
        PedidoResponse r = service.criar(form(1L, 3, JPEG));

        assertEquals("ENC-2026-000123", r.codigo());                      // RN12
        assertEquals("PENDENTE", r.estado());
        assertEquals(new BigDecimal("1950.00"), r.subtotal());           // RN14: 650 x 3
        assertEquals(new BigDecimal("100.00"), r.taxaEntrega());
        assertEquals(new BigDecimal("2050.00"), r.total());
        assertEquals("Maputo Cidade", r.cidade());
        assertEquals("Polana Cimento", r.bairro());
    }

    @Test
    void publicaOEventoParaAvisarOAdminSemDarOBiNemATotalidadeDosDados() {
        service.criar(form(1L, 3, JPEG));
        ArgumentCaptor<PedidoCriadoEvent> cap = ArgumentCaptor.forClass(PedidoCriadoEvent.class);
        verify(eventos).publishEvent(cap.capture());
        assertEquals(123L, cap.getValue().pedidoId());
        assertEquals("ENC-2026-000123", cap.getValue().pedido().codigo());
        assertEquals("+258841234567", cap.getValue().telefone());
    }

    @Test
    void naoPublicaEventoSeAEncomendaForRecusada() {
        produto.setStock(0);
        erro(() -> service.criar(form(1L, 1, JPEG)));
        verifyNoInteractions(eventos);
    }

    @Test
    void oPrecoVemDaBaseDeDadosECopiaseParaOItem() {
        PedidoResponse r = service.criar(form(1L, 2, JPEG));
        ArgumentCaptor<Pedido> cap = ArgumentCaptor.forClass(Pedido.class);
        verify(pedidos).save(cap.capture());
        ItemPedido item = cap.getValue().getItens().get(0);

        assertEquals(new BigDecimal("650.00"), item.getPrecoUnitario());
        assertEquals("Carregador Rápido 20W", item.getNomeProduto());
        assertEquals(2, item.getQuantidade());
        produto.setPreco(new BigDecimal("9999.00"));                      // RN03: preço histórico não muda
        assertEquals(new BigDecimal("650.00"), item.getPrecoUnitario());
        assertEquals(new BigDecimal("1300.00"), r.itens().get(0).totalLinha());
    }

    @Test
    void descontaOStockAoCriarAEncomenda() {
        service.criar(form(1L, 3, JPEG));
        assertEquals(22, produto.getStock());                             // RN17: 25 - 3
    }

    @Test
    void guardaHistoricoInicialEDocumentoComRetencaoEConsentimento() {
        service.criar(form(1L, 1, JPEG));
        ArgumentCaptor<Pedido> cp = ArgumentCaptor.forClass(Pedido.class);
        verify(pedidos).save(cp.capture());
        HistoricoEstadoPedido h = cp.getValue().getHistorico().get(0);
        assertNull(h.getEstadoAnterior());
        assertEquals("PENDENTE", h.getEstadoNovo());

        ArgumentCaptor<DocumentoIdentificacao> cd = ArgumentCaptor.forClass(DocumentoIdentificacao.class);
        verify(documentos).save(cd.capture());
        DocumentoIdentificacao d = cd.getValue();
        assertEquals("chave-bi", d.getCaminhoFicheiro());
        assertEquals("image/jpeg", d.getMimeType());
        assertEquals(LocalDate.of(2026, 11, 21).plusDays(90), d.getEliminarApos());   // RN13
        assertNotNull(d.getConsentimentoEm());                                         // RNF02
    }

    @Test
    void telefoneEBiFicamNormalizados() {
        service.criar(form(1L, 1, JPEG));
        ArgumentCaptor<Cliente> cap = ArgumentCaptor.forClass(Cliente.class);
        verify(clientes).save(cap.capture());
        assertEquals("+258841234567", cap.getValue().getTelefone());
        assertEquals(BI, cap.getValue().getNumeroBi());
    }

    // ---------- RN01: cliente reutilizado ----------

    @Test
    void mesmoBiReutilizaOClienteSemDuplicar() {
        Cliente existente = new Cliente();
        existente.setId(7L);
        existente.setNumeroBi(BI);
        existente.setNomeCompleto("Maria Antiga");
        when(clientes.findByNumeroBi(BI)).thenReturn(Optional.of(existente));

        service.criar(form(1L, 1, JPEG));

        ArgumentCaptor<Pedido> cap = ArgumentCaptor.forClass(Pedido.class);
        verify(pedidos).save(cap.capture());
        assertSame(existente, cap.getValue().getCliente());
        assertEquals(7L, existente.getId());
        assertEquals("Maria da Silva", existente.getNomeCompleto());      // contactos atualizados
    }

    // ---------- RN09 / RN16 ----------

    @Test
    void recusaProdutoInativoOuDeCategoriaInativa() {
        produto.setAtivo(false);
        assertEquals(HttpStatus.CONFLICT, erro(() -> service.criar(form(1L, 1, JPEG))).getStatus());
        produto.setAtivo(true);
        categoria.setAtiva(false);
        assertEquals(HttpStatus.CONFLICT, erro(() -> service.criar(form(1L, 1, JPEG))).getStatus());
        verifyNoInteractions(storage);
    }

    @Test
    void recusaProdutoSemStock() {
        produto.setStock(0);
        ApiException e = erro(() -> service.criar(form(1L, 1, JPEG)));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertTrue(e.getMessage().toLowerCase().contains("esgotado"));
    }

    @Test
    void quantidadeAcimaDoStockIndicaOStockDisponivel() {
        produto.setStock(2);
        ApiException e = erro(() -> service.criar(form(1L, 3, JPEG)));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertTrue(e.getMessage().contains("2 unidades"), e.getMessage());
        assertEquals(2, produto.getStock());                              // nada foi descontado
        verifyNoInteractions(storage);
        verify(pedidos, never()).save(any());
    }

    @Test
    void quantidadeAcimaDoLimiteGlobalEmCadaEncomenda() {
        ApiException e = erro(() -> service.criar(form(1L, 11, JPEG)));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertTrue(e.getMessage().contains("10"), e.getMessage());
        assertEquals(25, produto.getStock());
    }

    @Test
    void usaOLimiteProprioDoProdutoQuandoDefinido() {
        produto.setQuantidadeMaxima(2);
        ApiException e = erro(() -> service.criar(form(1L, 3, JPEG)));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertTrue(e.getMessage().contains("2"), e.getMessage());
        service.criar(form(1L, 2, JPEG));                                 // 2 já é permitido
        assertEquals(23, produto.getStock());
    }

    // ---------- RN04 ----------

    @Test
    void recusaZonaForaDeMaputoEMatolaEListaAsDisponiveis() {
        when(zonas.findByIdAndAtivaTrue(99L)).thenReturn(Optional.empty());
        ApiException e = erro(() -> service.criar(form(99L, 1, JPEG)));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertTrue(e.getMessage().contains("Maputo Cidade") && e.getMessage().contains("Matola"), e.getMessage());
        assertEquals(25, produto.getStock());
    }

    // ---------- RN05: foto do BI ----------

    @Test
    void semFotoNaoConcluiAEncomenda() {
        ApiException e = erro(() -> service.criar(form(1L, 1, null)));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertTrue(e.getMessage().contains("foto do BI"));
        verifyNoInteractions(storage);
        verify(pedidos, never()).save(any());
    }

    @Test
    void recusaFotoQueNaoSejaJpgOuPngMesmoComTipoDeclaradoFalso() {
        // o ficheiro diz "image/jpeg" mas o conteúdo é um GIF
        ApiException e = erro(() -> service.criar(form(1L, 1, GIF)));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        assertTrue(e.getMessage().contains("JPG ou PNG"));
        verifyNoInteractions(storage);
        verifyNoInteractions(produtos);                                   // falhou antes de bloquear o produto
    }

    @Test
    void recusaFotoComMaisDeCincoMb() {
        byte[] grande = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy(JPEG, 0, grande, 0, JPEG.length);
        ApiException e = erro(() -> service.criar(form(1L, 1, grande)));
        assertTrue(e.getMessage().contains("5 MB"));
    }

    @Test
    void apagaAFotoSeAGravacaoFalhar() {
        when(pedidos.save(any(Pedido.class))).thenThrow(new RuntimeException("falha na BD"));
        assertThrows(RuntimeException.class, () -> service.criar(form(1L, 1, JPEG)));
        verify(storage).delete("chave-bi");                               // sem fotos de BI órfãs
    }

    // ---------- resumo (RF07) ----------

    @Test
    void orcamentoCalculaNoServidorSemGravarNemReservarStock() {
        PedidoResumoResponse r = service.orcamento(1L, 3, 1L);
        assertEquals(new BigDecimal("1950.00"), r.subtotal());
        assertEquals(new BigDecimal("100.00"), r.taxaEntrega());
        assertEquals(new BigDecimal("2050.00"), r.total());
        assertEquals(25, produto.getStock());
        verify(pedidos, never()).save(any());
        verifyNoInteractions(storage);
    }

    @Test
    void orcamentoExigeTodosOsParametros() {
        assertEquals(HttpStatus.BAD_REQUEST, erro(() -> service.orcamento(1L, null, 1L)).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, erro(() -> service.orcamento(null, 1, 1L)).getStatus());
    }
}
