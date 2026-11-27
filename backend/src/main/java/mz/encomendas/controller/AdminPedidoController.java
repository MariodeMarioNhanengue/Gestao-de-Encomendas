package mz.encomendas.controller;

import jakarta.validation.Valid;
import mz.encomendas.dto.*;
import mz.encomendas.service.PedidoAdminService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

/** Gestão de encomendas (só admin: /api/admin/** exige ROLE_ADMIN). */
@RestController
@RequestMapping("/api/admin/orders")
public class AdminPedidoController {

    private final PedidoAdminService service;

    public AdminPedidoController(PedidoAdminService service) {
        this.service = service;
    }

    /** GET /api/admin/orders?status=&zoneId=&from=&to=&page=&size= (RF13) */
    @GetMapping
    public PedidoAdminPagina listar(
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "zoneId", required = false) Long zoneId,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return service.listar(status, zoneId, from, to, page, size);
    }

    @GetMapping("/counts")
    public Map<String, Long> contagens() {
        return service.contagens();
    }

    @GetMapping("/{id}")
    public PedidoAdminDetalhe detalhe(@PathVariable("id") Long id) {
        return service.detalhe(id);
    }

    /** RF14: a foto do BI só sai por aqui, com o token do admin. Nunca fica em cache. */
    @GetMapping("/{id}/id-photo")
    public ResponseEntity<byte[]> fotoBi(@PathVariable("id") Long id) {
        PedidoAdminService.Ficheiro f = service.fotoBi(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.mimeType()))
                .cacheControl(CacheControl.noStore())
                .body(f.bytes());
    }

    @PatchMapping("/{id}/status")
    public PedidoAdminDetalhe alterarEstado(@PathVariable("id") Long id, @Valid @RequestBody EstadoRequest req,
                                            Authentication auth) {
        return service.alterarEstado(id, req, auth.getName());
    }

    @PatchMapping("/{id}/delivery-days")
    public PedidoAdminDetalhe definirPrazo(@PathVariable("id") Long id, @Valid @RequestBody PrazoRequest req) {
        return service.definirPrazo(id, req.dias());
    }

    /** RF16: devolve o link wa.me com a mensagem predefinida (só com prazo definido, RN08). */
    @PostMapping("/{id}/notify-whatsapp")
    public WhatsAppClienteResponse whatsappCliente(@PathVariable("id") Long id) {
        return service.whatsappCliente(id);
    }
}
