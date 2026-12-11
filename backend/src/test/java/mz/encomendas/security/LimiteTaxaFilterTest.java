package mz.encomendas.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class LimiteTaxaFilterTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneId.of("Africa/Maputo"));

    private MockHttpServletResponse chamar(LimiteTaxaFilter f, String metodo, String caminho, String ip) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest(metodo, caminho);
        req.setRemoteAddr(ip);
        MockHttpServletResponse res = new MockHttpServletResponse();
        f.doFilter(req, res, new MockFilterChain());
        return res;
    }

    @Test
    void depoisDoLimiteAsEncomendasDoMesmoIpDao429() throws Exception {
        LimiteTaxaFilter f = new LimiteTaxaFilter(clock, true, 3, 100);
        for (int i = 0; i < 3; i++) assertEquals(200, chamar(f, "POST", "/api/orders", "1.1.1.1").getStatus());

        MockHttpServletResponse res = chamar(f, "POST", "/api/orders", "1.1.1.1");
        assertEquals(429, res.getStatus());
        assertEquals("600", res.getHeader("Retry-After"));
        assertTrue(res.getContentAsString().contains("Demasiados pedidos"));
    }

    @Test
    void outroIpNaoEAfetado() throws Exception {
        LimiteTaxaFilter f = new LimiteTaxaFilter(clock, true, 1, 100);
        chamar(f, "POST", "/api/orders", "1.1.1.1");
        assertEquals(429, chamar(f, "POST", "/api/orders", "1.1.1.1").getStatus());
        assertEquals(200, chamar(f, "POST", "/api/orders", "2.2.2.2").getStatus());
    }

    @Test
    void orcamentosTemOSeuProprioLimite() throws Exception {
        LimiteTaxaFilter f = new LimiteTaxaFilter(clock, true, 1, 2);
        chamar(f, "POST", "/api/orders", "1.1.1.1");
        assertEquals(200, chamar(f, "GET", "/api/orders/quote", "1.1.1.1").getStatus());
        assertEquals(200, chamar(f, "GET", "/api/orders/quote", "1.1.1.1").getStatus());
        assertEquals(429, chamar(f, "GET", "/api/orders/quote", "1.1.1.1").getStatus());
    }

    @Test
    void outrosCaminhosNuncaSaoLimitados() throws Exception {
        LimiteTaxaFilter f = new LimiteTaxaFilter(clock, true, 1, 1);
        for (int i = 0; i < 10; i++) {
            assertEquals(200, chamar(f, "GET", "/api/products", "1.1.1.1").getStatus());
            assertEquals(200, chamar(f, "GET", "/api/delivery-zones", "1.1.1.1").getStatus());
            assertEquals(200, chamar(f, "GET", "/api/admin/orders", "1.1.1.1").getStatus());
        }
    }

    @Test
    void desligadoNaoLimitaNada() throws Exception {
        LimiteTaxaFilter f = new LimiteTaxaFilter(clock, false, 1, 1);
        for (int i = 0; i < 5; i++) assertEquals(200, chamar(f, "POST", "/api/orders", "1.1.1.1").getStatus());
    }
}
