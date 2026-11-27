package mz.encomendas.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Linha da lista de encomendas do admin (RF13). */
public record PedidoAdminResumo(Long id, String codigo, LocalDateTime criadoEm, String estado, String clienteNome,
                                String produtos, String cidade, BigDecimal total, String moeda, Integer prazoEntregaDias) {}
