package mz.encomendas.model;

/** Estados do pedido (secção 4 do documento). A coluna é VARCHAR; guarda-se o nome do estado. */
public enum EstadoPedido {
    PENDENTE, EM_ANALISE, CONFIRMADO, EM_ENTREGA, ENTREGUE, CANCELADO
}
