package mz.encomendas.controller;

import mz.encomendas.dto.DashboardResponse;
import mz.encomendas.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** RF18 (só admin: /api/admin/** exige ROLE_ADMIN). */
@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final DashboardService service;

    public AdminDashboardController(DashboardService service) {
        this.service = service;
    }

    /** GET /api/admin/dashboard?days=30 (1 a 365) */
    @GetMapping
    public DashboardResponse resumo(@RequestParam(name = "days", defaultValue = "30") int days) {
        return service.resumo(days);
    }
}
