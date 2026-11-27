package mz.encomendas.dto;

import java.math.BigDecimal;

public record ZonaEntregaResponse(Long id, String provincia, String cidade, BigDecimal taxaEntrega) {}
