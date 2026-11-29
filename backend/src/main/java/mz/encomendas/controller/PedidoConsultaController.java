package mz.encomendas.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import mz.encomendas.dto.PedidoConsultaRequest;
import mz.encomendas.dto.PedidoConsultaResponse;
import mz.encomendas.service.PedidoConsultaService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Consulta pública (RF09). É POST e não GET /api/orders/{code}?phone=... de propósito:
 * o telefone não deve ficar no endereço (histórico do navegador, logs de proxies).
 */
@RestController
@RequestMapping("/api/orders/lookup")
public class PedidoConsultaController {

    private final PedidoConsultaService service;

    public PedidoConsultaController(PedidoConsultaService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public PedidoConsultaResponse consultar(@Valid @RequestBody PedidoConsultaRequest req, HttpServletRequest http) {
        return service.consultar(req.codigo(), req.telefone(), http.getRemoteAddr());
    }
}
