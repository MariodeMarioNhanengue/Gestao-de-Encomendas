package mz.encomendas.service;

import mz.encomendas.dto.PedidoConsultaResponse;
import mz.encomendas.exception.ApiException;
import mz.encomendas.model.*;
import mz.encomendas.repository.PedidoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** RF09: consulta pública com código + telefone, sem revelar nada a quem adivinha. */
class PedidoConsultaServiceTest {

    private static final String CODIGO = "ENC-2026-000007";
    private static final String IP = "10.0.0.1";

    private final PedidoRepository pedidos = mock(PedidoRepository.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-28T10:00:00Z"), ZoneId.of("Africa/Maputo"));
    private PedidoConsultaService service;

    @BeforeEach
    void preparar() {
        service = new PedidoConsultaService(pedidos, clock);

        Produto produto = new Produto();
        produto.setMoeda("MZN");
        Cliente cliente = new Cliente();
        cliente.setNomeCompleto("Maria da Silva");
        cliente.setNumeroBi("110100123456A");
        cliente.setTelefone("+258841234567");
        ZonaEntrega zona = new ZonaEntrega();
        zona.setCidade("Maputo Cidade");

        Pedido p = new Pedido();
        p.setCodigo(CODIGO);
        p.setCliente(cliente);
        p.setZonaEntrega(zona);
        p.setBairro("Polana");
        p.setEstado("EM_ANALISE");
        p.setSubtotal(new BigDecimal("1950.00"));
        p.setTaxaEntrega(new BigDecimal("100.00"));
        p.setTotal(new BigDecimal("2050.00"));
        p.setPrazoEntregaDias(3);
        p.setCriadoEm(LocalDateTime.of(2026, 11, 27, 10, 57));

        ItemPedido i = new ItemPedido();
        i.setPedido(p);
        i.setProduto(produto);
        i.setNomeProduto("Carregador");
        i.setQuantidade(3);
        i.setPrecoUnitario(new BigDecimal("650.00"));
        i.setTotalLinha(new BigDecimal("1950.00"));
        p.getItens().add(i);

        p.getHistorico().add(passo(p, "EM_ANALISE", LocalDateTime.of(2026, 11, 28, 10, 47), "nota interna do admin"));
        p.getHistorico().add(passo(p, "PENDENTE", LocalDateTime.of(2026, 11, 27, 10, 57), null));

        when(pedidos.findByCodigo(CODIGO)).thenReturn(Optional.of(p));
    }

    private static HistoricoEstadoPedido passo(Pedido p, String estado, LocalDateTime em, String nota) {
        HistoricoEstadoPedido h = new HistoricoEstadoPedido();
        h.setPedido(p);
        h.setEstadoNovo(estado);
        h.setAlteradoEm(em);
        h.setNota(nota);
        return h;
    }

    private ApiException falha(String codigo, String telefone, String ip) {
        return assertThrows(ApiException.class, () -> service.consultar(codigo, telefone, ip));
    }

    @Test
    void comCodigoETelefoneCertosDevolveOEstado() {
        PedidoConsultaResponse r = service.consultar("  enc-2026-000007 ", "84 123 4567", IP);

        assertEquals(CODIGO, r.codigo());
        assertEquals("EM_ANALISE", r.estado());
        assertEquals(new BigDecimal("2050.00"), r.total());
        assertEquals(3, r.prazoEntregaDias());
        assertEquals("Maputo Cidade", r.cidade());
        assertEquals(1, r.itens().size());
    }

    @Test
    void historicoVemOrdenadoPorDataESemNotasInternas() {
        PedidoConsultaResponse r = service.consultar(CODIGO, "+258841234567", IP);
        assertEquals(List.of("PENDENTE", "EM_ANALISE"), r.historico().stream().map(PedidoConsultaResponse.Passo::estado).toList());
    }

    @Test
    void telefoneErradoECodigoInexistenteDaoExatamenteAMesmaResposta() {
        ApiException telefone = falha(CODIGO, "85 999 9999", IP);
        ApiException codigo = falha("ENC-2026-999999", "84 123 4567", IP);

        assertEquals(HttpStatus.NOT_FOUND, telefone.getStatus());
        assertEquals(HttpStatus.NOT_FOUND, codigo.getStatus());
        assertEquals(telefone.getMessage(), codigo.getMessage());      // não revela que códigos existem
    }

    @Test
    void telefoneInvalidoTambemNaoRevelaNada() {
        ApiException e = falha(CODIGO, "abc", IP);
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
        assertEquals(PedidoConsultaService.NAO_ENCONTRADA, e.getMessage());
    }

    @Test
    void codigoComFormatoInvalidoNemVaiAABaseDeDados() {
        assertEquals(HttpStatus.NOT_FOUND, falha("DROP TABLE", "84 123 4567", IP).getStatus());
        assertEquals(HttpStatus.NOT_FOUND, falha(null, "84 123 4567", IP).getStatus());
        verify(pedidos, never()).findByCodigo(any());
    }

    @Test
    void depoisDeCincoFalhasOCodigoFicaBloqueadoMesmoComOTelefoneCerto() {
        for (int i = 0; i < 5; i++) assertEquals(HttpStatus.NOT_FOUND, falha(CODIGO, "85 999 999" + i, IP).getStatus());

        ApiException e = falha(CODIGO, "84 123 4567", "10.0.0.2");      // até de outro IP
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, e.getStatus());
    }

    @Test
    void umaConsultaCertaLimpaAsFalhasDoCodigo() {
        for (int ronda = 0; ronda < 3; ronda++) {
            for (int i = 0; i < 4; i++) falha(CODIGO, "85 999 9999", IP);
            assertNotNull(service.consultar(CODIGO, "84 123 4567", IP));
        }
    }

    @Test
    void limitaConsultasPorIp() {
        for (int i = 0; i < 30; i++) {
            assertEquals(HttpStatus.NOT_FOUND, falha(String.format("ENC-2026-%06d", 100 + i), "84 123 4567", "9.9.9.9").getStatus());
        }
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, falha(CODIGO, "84 123 4567", "9.9.9.9").getStatus());
        assertNotNull(service.consultar(CODIGO, "84 123 4567", "8.8.8.8"));   // outro IP continua a poder
    }

    @Test
    void aRespostaNuncaTemDadosPessoaisNemNotasInternas() {
        List<String> proibidos = List.of("telefone", "numeroBi", "email", "clienteNome", "nome", "nota", "alteradoPor");
        for (Class<?> c : List.of(PedidoConsultaResponse.class, PedidoConsultaResponse.Passo.class)) {
            List<String> campos = Arrays.stream(c.getRecordComponents()).map(RecordComponent::getName).toList();
            for (String p : proibidos) assertFalse(campos.contains(p), c.getSimpleName() + " não devia ter " + p);
        }
    }
}
