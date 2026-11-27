package mz.encomendas.service;

import mz.encomendas.dto.PedidoResponse;

/** Publicado quando a encomenda é gravada; as notificações só correm depois do commit. */
public record PedidoCriadoEvent(Long pedidoId, PedidoResponse pedido, String telefone) {}
