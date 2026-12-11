package mz.encomendas;

import com.jayway.jsonpath.JsonPath;
import mz.encomendas.integration.EmailGateway;
import mz.encomendas.model.Categoria;
import mz.encomendas.model.DocumentoIdentificacao;
import mz.encomendas.model.Pedido;
import mz.encomendas.model.Produto;
import mz.encomendas.repository.CategoriaRepository;
import mz.encomendas.repository.DocumentoIdentificacaoRepository;
import mz.encomendas.repository.PedidoRepository;
import mz.encomendas.repository.ProdutoRepository;
import mz.encomendas.repository.ZonaEntregaRepository;
import mz.encomendas.service.RetencaoDocumentosService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste de integração com um MySQL 8 REAL (contentor): corre todas as migrações Flyway, valida o mapeamento JPA
 * (ddl-auto=validate) e percorre o fluxo completo. Precisa de Docker; sem Docker é ignorado.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = {
        "app.jwt-secret=chave-de-teste-de-integracao-com-mais-de-32-caracteres",
        "app.jwt-expiration-minutes=30",
        "app.admin.email=admin@teste.com",
        "app.admin.password=SenhaForte#2026",
        "app.cors.allowed-origins=http://localhost:5173",
        "app.storage=local",
        "app.order.max-quantity=10"})
class FluxoEncomendaIntegrationTest {

    private static final Path PASTA_DOCS = criarPastaTemporaria();
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0, 1, 2, 3};

    @Container
    @ServiceConnection
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @DynamicPropertySource
    static void propriedades(DynamicPropertyRegistry r) {
        r.add("app.private-docs-dir", PASTA_DOCS::toString);
    }

    @MockBean EmailGateway email;   // não envia emails a sério

    @Autowired MockMvc mvc;
    @Autowired CategoriaRepository categorias;
    @Autowired ProdutoRepository produtos;
    @Autowired ZonaEntregaRepository zonas;
    @Autowired PedidoRepository pedidos;
    @Autowired DocumentoIdentificacaoRepository documentos;
    @Autowired RetencaoDocumentosService retencao;

    private static Path criarPastaTemporaria() {
        try {
            return Files.createTempDirectory("private-docs-teste");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Produto novoProduto(int stock) {
        String uid = UUID.randomUUID().toString().substring(0, 8);
        Categoria c = new Categoria();
        c.setNome("Categoria " + uid);
        c.setSlug("categoria-" + uid);
        c.setAtiva(true);
        c = categorias.save(c);
        Produto p = new Produto();
        p.setCategoria(c);
        p.setNome("Produto " + uid);
        p.setPreco(new BigDecimal("650.00"));
        p.setStock(stock);
        p.setAtivo(true);
        return produtos.save(p);
    }

    private Long zonaId() {
        return zonas.findByAtivaTrueOrderByProvinciaAscCidadeAsc().get(0).getId();
    }

    private MockMultipartHttpServletRequestBuilder encomenda(Produto p, String bi, String telefone, int quantidade) {
        MockMultipartHttpServletRequestBuilder b = multipart("/api/orders")
                .file(new MockMultipartFile("fotoBi", "bi.jpg", "image/jpeg", JPEG));
        b.param("produtoId", String.valueOf(p.getId())).param("quantidade", String.valueOf(quantidade))
                .param("nomeCompleto", "Maria da Silva").param("numeroBi", bi).param("telefone", telefone)
                .param("temWhatsapp", "true").param("zonaId", String.valueOf(zonaId())).param("bairro", "Polana")
                .param("consentimento", "true");
        return b;
    }

    private String loginAdmin() throws Exception {
        String json = mvc.perform(post("/api/admin/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@teste.com\",\"password\":\"SenhaForte#2026\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(json, "$.token");
    }

    @Test
    void fluxoCompletoDaEncomendaAteAEliminacaoDaFotoDoBi() throws Exception {
        Produto p = novoProduto(10);

        // 1) o cliente encomenda: o stock desce e recebe um código
        String corpo = mvc.perform(encomenda(p, "110100123456A", "84 123 4567", 3))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDENTE"))
                .andReturn().getResponse().getContentAsString();
        String codigo = JsonPath.read(corpo, "$.codigo");
        assertThat(codigo).matches("ENC-\\d{4}-\\d{6}");
        assertThat(produtos.findById(p.getId()).orElseThrow().getStock()).isEqualTo(7);

        // 2) o cliente consulta: telefone certo vê o estado; errado não vê nada
        mvc.perform(post("/api/orders/lookup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"" + codigo + "\",\"telefone\":\"+258 84 123 4567\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("PENDENTE"))
                .andExpect(jsonPath("$.numeroBi").doesNotExist()).andExpect(jsonPath("$.telefone").doesNotExist());
        mvc.perform(post("/api/orders/lookup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"" + codigo + "\",\"telefone\":\"85 000 0000\"}"))
                .andExpect(status().isNotFound());

        // 3) o admin (com token) vê a encomenda; sem token não vê
        Pedido pedido = pedidos.findByCodigo(codigo).orElseThrow();
        Long id = pedido.getId();
        Long clienteId = pedido.getCliente().getId();
        mvc.perform(get("/api/admin/orders/" + id)).andExpect(status().isUnauthorized());
        String auth = loginAdmin();
        mvc.perform(get("/api/admin/orders/" + id).header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$.cliente.numeroBi").value("110100123456A"))
                .andExpect(jsonPath("$.temFotoBi").value(true));

        // 4) a foto do BI só sai pelo painel, e é a mesma que o cliente enviou
        byte[] foto = mvc.perform(get("/api/admin/orders/" + id + "/id-photo").header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(foto).isEqualTo(JPEG);

        // 5) estados: segue a ordem, não salta
        mvc.perform(patch("/api/admin/orders/" + id + "/status").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"EM_ANALISE\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("EM_ANALISE"));
        mvc.perform(patch("/api/admin/orders/" + id + "/status").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ENTREGUE\"}"))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/admin/dashboard").header("Authorization", auth))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalPedidos").isNumber());

        // 6) cancelar devolve o stock
        mvc.perform(patch("/api/admin/orders/" + id + "/status").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"CANCELADO\"}"))
                .andExpect(status().isOk());
        assertThat(produtos.findById(p.getId()).orElseThrow().getStock()).isEqualTo(10);

        // 7) retenção (RN13): com o prazo passado e a encomenda finalizada, a foto é eliminada
        DocumentoIdentificacao doc = documentos.findFirstByClienteIdAndEliminadoEmIsNullOrderByIdDesc(clienteId).orElseThrow();
        doc.setEliminarApos(LocalDate.now().minusDays(2));
        documentos.save(doc);
        assertThat(retencao.eliminarExpirados()).isGreaterThanOrEqualTo(1);

        DocumentoIdentificacao depois = documentos.findById(doc.getId()).orElseThrow();
        assertThat(depois.getCaminhoFicheiro()).isNull();
        assertThat(depois.getEliminadoEm()).isNotNull();
        mvc.perform(get("/api/admin/orders/" + id + "/id-photo").header("Authorization", auth)).andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/orders/" + id).header("Authorization", auth)).andExpect(jsonPath("$.temFotoBi").value(false));
    }

    @Test
    void seisEncomendasEmSimultaneoParaTresUnidadesVendemExatamenteTres() throws Exception {
        Produto p = novoProduto(3);
        ExecutorService pool = Executors.newFixedThreadPool(6);
        List<Future<Integer>> resultados = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            int n = i;
            resultados.add(pool.submit(() -> mvc.perform(encomenda(p, String.format("1101001234%02dA", n),
                    String.format("84123%04d", n), 1)).andReturn().getResponse().getStatus()));
        }
        int criadas = 0, recusadas = 0;
        for (Future<Integer> f : resultados) {
            int s = f.get(60, TimeUnit.SECONDS);
            if (s == 201) criadas++;
            else if (s == 409) recusadas++;
        }
        pool.shutdown();

        assertThat(criadas).isEqualTo(3);                // RN17: nunca se vende mais do que o stock
        assertThat(recusadas).isEqualTo(3);
        assertThat(produtos.findById(p.getId()).orElseThrow().getStock()).isZero();
    }

    @Test
    void tentativasRepetidasDeLoginSaoBloqueadas() throws Exception {
        for (int i = 0; i < 10; i++) {
            mvc.perform(post("/api/admin/login").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"intruso@teste.com\",\"password\":\"errada" + i + "\"}")
                            .with(r -> { r.setRemoteAddr("10.9.9.9"); return r; }))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/admin/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"intruso@teste.com\",\"password\":\"outra\"}")
                        .with(r -> { r.setRemoteAddr("10.9.9.9"); return r; }))
                .andExpect(status().isTooManyRequests());
    }
}
