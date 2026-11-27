package mz.encomendas.controller;

import jakarta.validation.Valid;
import mz.encomendas.dto.PedidoForm;
import mz.encomendas.dto.PedidoResponse;
import mz.encomendas.dto.PedidoResumoResponse;
import mz.encomendas.service.PedidoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

/** Encomenda do cliente (público, sem conta). O total é sempre calculado no servidor (RN14). */
@RestController
@RequestMapping("/api/orders")
public class PedidoController {

    private final PedidoService service;

    public PedidoController(PedidoService service) {
        this.service = service;
    }

    /** POST /api/orders (multipart): grava o cliente, o pedido, o item e a foto do BI. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public PedidoResponse criar(@Valid @ModelAttribute PedidoForm form) {
        return service.criar(form);
    }

    /** GET /api/orders/quote?productId=&quantity=&zoneId= : resumo com os valores calculados pelo servidor. */
    @GetMapping("/quote")
    public PedidoResumoResponse orcamento(@RequestParam(name = "productId", required = false) Long productId,
                                          @RequestParam(name = "quantity", required = false) Integer quantity,
                                          @RequestParam(name = "zoneId", required = false) Long zoneId) {
        return service.orcamento(productId, quantity, zoneId);
    }
}
