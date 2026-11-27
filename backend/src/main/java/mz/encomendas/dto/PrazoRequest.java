package mz.encomendas.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PrazoRequest(
        @NotNull(message = "Indique o prazo em dias")
        @Min(value = 1, message = "O prazo mínimo é 1 dia")
        @Max(value = 365, message = "O prazo máximo é 365 dias") Integer dias) {}
