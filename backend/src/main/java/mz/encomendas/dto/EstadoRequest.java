package mz.encomendas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EstadoRequest(
        @NotBlank(message = "Indique o novo estado") String estado,
        @Size(max = 255, message = "Máximo 255 caracteres") String nota) {}
