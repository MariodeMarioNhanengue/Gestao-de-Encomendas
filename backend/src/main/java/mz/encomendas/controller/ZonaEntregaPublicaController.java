package mz.encomendas.controller;

import mz.encomendas.dto.ZonaEntregaResponse;
import mz.encomendas.service.PedidoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Zonas de entrega ativas (RN04) para o formulário de encomenda. Público. */
@RestController
@RequestMapping("/api/delivery-zones")
public class ZonaEntregaPublicaController {

    private final PedidoService service;

    public ZonaEntregaPublicaController(PedidoService service) {
        this.service = service;
    }

    @GetMapping
    public List<ZonaEntregaResponse> listar() {
        return service.zonasDisponiveis();
    }
}
