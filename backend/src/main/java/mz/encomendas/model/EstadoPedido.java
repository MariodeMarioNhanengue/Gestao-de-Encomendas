package mz.encomendas.model;

import java.util.List;

/** Estados do pedido (secção 4 do documento). A coluna é VARCHAR; guarda-se o nome do estado. */
public enum EstadoPedido {
    PENDENTE, EM_ANALISE, CONFIRMADO, EM_ENTREGA, ENTREGUE, CANCELADO;

    /**
     * RN10: segue a ordem PENDENTE → EM_ANALISE → CONFIRMADO → EM_ENTREGA → ENTREGUE.
     * RN11: só se cancela antes de EM_ENTREGA.
     */
    public List<EstadoPedido> transicoesPermitidas() {
        return switch (this) {
            case PENDENTE -> List.of(EM_ANALISE, CANCELADO);
            case EM_ANALISE -> List.of(CONFIRMADO, CANCELADO);
            case CONFIRMADO -> List.of(EM_ENTREGA, CANCELADO);
            case EM_ENTREGA -> List.of(ENTREGUE);
            case ENTREGUE, CANCELADO -> List.of();
        };
    }

    public boolean podeIrPara(EstadoPedido novo) {
        return transicoesPermitidas().contains(novo);
    }

    public boolean finalizado() {
        return this == ENTREGUE || this == CANCELADO;
    }
}
