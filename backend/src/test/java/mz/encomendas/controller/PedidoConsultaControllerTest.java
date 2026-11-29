package mz.encomendas.controller;

import mz.encomendas.config.SecurityConfig;
import mz.encomendas.dto.PedidoConsultaResponse;
import mz.encomendas.exception.ApiException;
import mz.encomendas.security.JwtAuthFilter;
import mz.encomendas.security.JwtService;
import mz.encomendas.service.PedidoConsultaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PedidoConsultaController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtService.class})
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://localhost:5173",
        "app.jwt-secret=test-secret-with-at-least-32-characters-long",
        "app.jwt-expiration-minutes=5"})
class PedidoConsultaControllerTest {

    @Autowired MockMvc mvc;
    @MockBean PedidoConsultaService service;

    private static final String CORPO = "{\"codigo\":\"ENC-2026-000007\",\"telefone\":\"84 123 4567\"}";

    private PedidoConsultaResponse resposta() {
        return new PedidoConsultaResponse("ENC-2026-000007", "PENDENTE", LocalDateTime.of(2026, 11, 28, 10, 0), List.of(),
                new BigDecimal("1950.00"), BigDecimal.ZERO, new BigDecimal("1950.00"), "MZN", "Maputo Cidade", "Polana", null,
                List.of(new PedidoConsultaResponse.Passo("PENDENTE", LocalDateTime.of(2026, 11, 28, 10, 0))));
    }

    @Test
    void consultaESemLoginEDevolveOEstado() throws Exception {
        when(service.consultar(any(), any(), any())).thenReturn(resposta());
        mvc.perform(post("/api/orders/lookup").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("ENC-2026-000007"))
                .andExpect(jsonPath("$.estado").value("PENDENTE"))
                .andExpect(jsonPath("$.telefone").doesNotExist())
                .andExpect(jsonPath("$.numeroBi").doesNotExist());
    }

    @Test
    void faltandoCamposDa400ComOsCampos() throws Exception {
        mvc.perform(post("/api/orders/lookup").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.codigo").exists())
                .andExpect(jsonPath("$.campos.telefone").exists());
    }

    @Test
    void naoEncontradaDa404() throws Exception {
        when(service.consultar(any(), any(), any())).thenThrow(ApiException.notFound("Encomenda não encontrada"));
        mvc.perform(post("/api/orders/lookup").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").value("Encomenda não encontrada"));
    }

    @Test
    void demasiadasTentativasDa429() throws Exception {
        when(service.consultar(any(), any(), any())).thenThrow(new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Demasiadas tentativas"));
        mvc.perform(post("/api/orders/lookup").contentType(MediaType.APPLICATION_JSON).content(CORPO))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void consultaPorGetContinuaFechada() throws Exception {
        // o telefone nunca deve ir no endereço: GET /api/orders/{x} não é público
        mvc.perform(get("/api/orders/ENC-2026-000007")).andExpect(status().isUnauthorized());
    }
}
