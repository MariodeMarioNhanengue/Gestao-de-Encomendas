package mz.encomendas.controller;

import mz.encomendas.config.SecurityConfig;
import mz.encomendas.dto.PedidoAdminPagina;
import mz.encomendas.security.JwtAuthFilter;
import mz.encomendas.security.JwtService;
import mz.encomendas.service.PedidoAdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminPedidoController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtService.class})
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://localhost:5173",
        "app.jwt-secret=test-secret-with-at-least-32-characters-long",
        "app.jwt-expiration-minutes=5"})
class AdminPedidoControllerTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @MockBean PedidoAdminService service;

    private String auth() {
        return "Bearer " + jwt.generate("admin@exemplo.com");
    }

    @Test
    void semTokenNenhumaRotaDeAdminAbre() throws Exception {
        mvc.perform(get("/api/admin/orders")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/orders/counts")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/orders/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/orders/1/id-photo")).andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/admin/orders/1/status").contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"EM_ANALISE\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void comTokenListaAsEncomendas() throws Exception {
        when(service.listar(null, null, null, null, 0, 20)).thenReturn(new PedidoAdminPagina(List.of(), 0, 0, 20, 0));
        mvc.perform(get("/api/admin/orders").header("Authorization", auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void estadoEmFaltaDa400ComOCampo() throws Exception {
        mvc.perform(patch("/api/admin/orders/1/status").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.estado").exists());
    }

    @Test
    void prazoForaDoIntervaloDa400() throws Exception {
        mvc.perform(patch("/api/admin/orders/1/delivery-days").header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"dias\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.dias").exists());
    }

    @Test
    void fotoDoBiSaiSemCache() throws Exception {
        when(service.fotoBi(1L)).thenReturn(new PedidoAdminService.Ficheiro(new byte[]{1, 2, 3}, "image/png"));
        mvc.perform(get("/api/admin/orders/1/id-photo").header("Authorization", auth()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
    }
}
