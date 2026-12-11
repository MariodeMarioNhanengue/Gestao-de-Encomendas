package mz.encomendas.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mz.encomendas.service.LimitadorTentativas;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;

/**
 * Trava inundações nos endpoints públicos que gravam ou calculam (criar encomenda e orçamento), por IP.
 * O login e a consulta têm limites próprios nos serviços. Em memória: vale para uma instância.
 * Em produção o IP vem de X-Forwarded-For (server.forward-headers-strategy=native).
 */
public class LimiteTaxaFilter extends OncePerRequestFilter {

    private final boolean ativo;
    private final LimitadorTentativas criarEncomenda;
    private final LimitadorTentativas orcamentos;

    public LimiteTaxaFilter(Clock clock, boolean ativo, int encomendasPor10Min, int orcamentosPor10Min) {
        this.ativo = ativo;
        this.criarEncomenda = new LimitadorTentativas(clock, encomendasPor10Min, Duration.ofMinutes(10));
        this.orcamentos = new LimitadorTentativas(clock, orcamentosPor10Min, Duration.ofMinutes(10));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        LimitadorTentativas limite = ativo ? escolher(req) : null;
        if (limite != null) {
            String ip = req.getRemoteAddr();
            if (!limite.permitido(ip)) {
                res.setStatus(429);
                res.setHeader("Retry-After", "600");
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"erro\":\"Demasiados pedidos deste endereço. Tente novamente dentro de alguns minutos.\"}");
                return;
            }
            limite.registar(ip);
        }
        chain.doFilter(req, res);
    }

    private LimitadorTentativas escolher(HttpServletRequest req) {
        String metodo = req.getMethod();
        String caminho = req.getRequestURI();
        if ("POST".equals(metodo) && "/api/orders".equals(caminho)) return criarEncomenda;
        if ("GET".equals(metodo) && "/api/orders/quote".equals(caminho)) return orcamentos;
        return null;
    }
}
