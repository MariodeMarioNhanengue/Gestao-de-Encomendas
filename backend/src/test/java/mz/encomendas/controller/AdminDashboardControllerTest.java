package mz.encomendas.controller;

import mz.encomendas.config.SecurityConfig;
import mz.encomendas.dto.DashboardResponse;
import mz.encomendas.security.JwtAuthFilter;
import mz.encomendas.security.JwtService;
import mz.encomendas.service.DashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminDashboardController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtService.class})
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://localhost:5173",
        "app.jwt-secret=test-secret-with-at-least-32-characters-long",
        "app.jwt-expiration-minutes=5"})
class AdminDashboardControllerTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @MockBean DashboardService service;

    @Test
    void semTokenNaoAbre() throws Exception {
        mvc.perform(get("/api/admin/dashboard")).andExpect(status().isUnauthorized());
    }

    @Test
    void comTokenDevolveOResumoDe30DiasPorOmissao() throws Exception {
        when(service.resumo(30)).thenReturn(new DashboardResponse(30, Map.of("PENDENTE", 3L), 3, 1, 3,
                new BigDecimal("1000.00"), BigDecimal.ZERO, "MZN", List.of(), List.of(), List.of()));
        mvc.perform(get("/api/admin/dashboard").header("Authorization", "Bearer " + jwt.generate("admin@exemplo.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dias").value(30))
                .andExpect(jsonPath("$.porEstado.PENDENTE").value(3));
    }
}
