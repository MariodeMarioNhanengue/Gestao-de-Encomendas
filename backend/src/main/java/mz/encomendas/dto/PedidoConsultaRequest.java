package mz.encomendas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PedidoConsultaRequest(
        @NotBlank(message = "Indique o código da encomenda") @Size(max = 30, message = "Código inválido") String codigo,
        @NotBlank(message = "Indique o telefone usado na encomenda") @Size(max = 30, message = "Telefone inválido") String telefone) {}
