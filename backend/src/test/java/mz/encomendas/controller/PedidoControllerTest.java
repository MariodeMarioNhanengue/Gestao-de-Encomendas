package mz.encomendas.controller;

import mz.encomendas.config.SecurityConfig;
import mz.encomendas.dto.*;
import mz.encomendas.security.JwtAuthFilter;
import mz.encomendas.security.JwtService;
import mz.encomendas.service.PedidoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({PedidoController.class, ZonaEntregaPublicaController.class})
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtService.class})
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://localhost:5173",
        "app.jwt-secret=test-secret-with-at-least-32-characters-long",
        "app.jwt-expiration-minutes=5"})
class PedidoControllerTest {

    @Autowired MockMvc mvc;
    @MockBean PedidoService service;

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10};

    /** Pedido válido. Os pares (nome, valor) recebidos SUBSTITUEM o parâmetro de base com o mesmo nome. */
    private MockMultipartHttpServletRequestBuilder pedido(String... alteracoes) {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("produtoId", "1");
        p.put("quantidade", "3");
        p.put("nomeCompleto", "Maria da Silva");
        p.put("numeroBi", "110100123456A");
        p.put("telefone", "84 123 4567");
        p.put("temWhatsapp", "true");
        p.put("zonaId", "1");
        p.put("bairro", "Polana");
        p.put("consentimento", "true");
        for (int i = 0; i < alteracoes.length; i += 2) p.put(alteracoes[i], alteracoes[i + 1]);
        MockMultipartHttpServletRequestBuilder b = multipart("/api/orders")
                .file(new MockMultipartFile("fotoBi", "bi.jpg", "image/jpeg", JPEG));
        p.forEach((k, v) -> b.param(k, v));
        return b;
    }

    private PedidoResponse resposta() {
        return new PedidoResponse("ENC-2026-000001", "PENDENTE", LocalDateTime.of(2026, 11, 21, 12, 0), "Maria da Silva",
                List.of(new ItemPedidoResponse("Carregador", new BigDecimal("650.00"), 3, new BigDecimal("1950.00"))),
                new BigDecimal("1950.00"), new BigDecimal("0.00"), new BigDecimal("1950.00"), "MZN",
                "Maputo", "Maputo Cidade", "Polana", null);
    }

    @Test
    void criarEncomendaNaoExigeLoginEDevolve201ComOCodigo() throws Exception {
        when(service.criar(any(PedidoForm.class))).thenReturn(resposta());
        mvc.perform(pedido())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("ENC-2026-000001"))
                .andExpect(jsonPath("$.total").value(1950.00))
                .andExpect(jsonPath("$.numeroBi").doesNotExist())     // RNF02: nunca devolve o BI
                .andExpect(jsonPath("$.telefone").doesNotExist());
    }

    @Test
    void valoresMonetariosEnviadosPeloNavegadorSaoIgnorados() throws Exception {
        when(service.criar(any(PedidoForm.class))).thenReturn(resposta());
        mvc.perform(pedido("total", "1", "preco", "1", "subtotal", "1"))
                .andExpect(status().isCreated());                      // RN14: o PedidoForm nem tem esses campos
    }

    @Test
    void recusaTelefoneEBiInvalidos() throws Exception {
        mvc.perform(pedido("telefone", "123456789", "numeroBi", "123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.telefone").exists())
                .andExpect(jsonPath("$.campos.numeroBi").exists());
        verify(service, never()).criar(any());
    }

    @Test
    void semFotoDoBiNaoConcluiAEncomenda() throws Exception {
        mvc.perform(multipart("/api/orders")
                        .param("produtoId", "1").param("quantidade", "3")
                        .param("nomeCompleto", "Maria da Silva").param("numeroBi", "110100123456A")
                        .param("telefone", "841234567").param("temWhatsapp", "true")
                        .param("zonaId", "1").param("bairro", "Polana").param("consentimento", "true"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.fotoBi").exists());
        verify(service, never()).criar(any());
    }

    @Test
    void exigeConfirmacaoDeWhatsappEConsentimento() throws Exception {
        mvc.perform(pedido("temWhatsapp", "false", "consentimento", "false"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.temWhatsapp").exists())
                .andExpect(jsonPath("$.campos.consentimento").exists());
    }

    @Test
    void quantidadeZeroERecusada() throws Exception {
        mvc.perform(pedido("quantidade", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.quantidade").exists());
    }

    @Test
    void zonasEOrcamentoSaoPublicos() throws Exception {
        when(service.zonasDisponiveis()).thenReturn(List.of(new ZonaEntregaResponse(1L, "Maputo", "Maputo Cidade", BigDecimal.ZERO)));
        mvc.perform(get("/api/delivery-zones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cidade").value("Maputo Cidade"));

        when(service.orcamento(1L, 3, 1L)).thenReturn(new PedidoResumoResponse(1L, "Carregador", "MZN",
                new BigDecimal("650.00"), 3, new BigDecimal("1950.00"), new BigDecimal("0.00"), new BigDecimal("1950.00"),
                new ZonaEntregaResponse(1L, "Maputo", "Maputo Cidade", BigDecimal.ZERO)));
        mvc.perform(get("/api/orders/quote").param("productId", "1").param("quantity", "3").param("zoneId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1950.00));
    }

    @Test
    void orcamentoComParametroInvalidoDevolve400() throws Exception {
        mvc.perform(get("/api/orders/quote").param("productId", "1").param("quantity", "abc").param("zoneId", "1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void consultaDeEncomendaPorCodigoAindaNaoEPublica() throws Exception {
        // RF09 (consulta com telefone) só chega na Sprint 5: até lá nenhum GET /api/orders/{x} fica aberto
        mvc.perform(get("/api/orders/ENC-2026-000001")).andExpect(status().isUnauthorized());
    }
}
