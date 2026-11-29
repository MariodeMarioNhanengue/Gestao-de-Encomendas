package mz.encomendas.service;

import mz.encomendas.model.EstadoPedido;

import java.math.BigDecimal;

/**
 * Emails ao cliente. Só levam o que o cliente já conhece (código, produto, total, local, prazo):
 * nunca o BI, o telefone nem notas internas.
 */
public final class MensagensCliente {

    public record Dados(String nome, String codigo, String produtos, BigDecimal total, String moeda,
                        String local, Integer prazoDias, String linkConsulta) {}

    private MensagensCliente() {}

    private static String descricao(EstadoPedido e) {
        return switch (e) {
            case PENDENTE -> "Recebemos a sua encomenda e vamos analisá-la.";
            case EM_ANALISE -> "Estamos a verificar os dados da sua encomenda.";
            case CONFIRMADO -> "A sua encomenda foi confirmada. Estamos a preparar a entrega.";
            case EM_ENTREGA -> "A sua encomenda está a caminho.";
            case ENTREGUE -> "A sua encomenda foi entregue. Obrigado pela preferência!";
            case CANCELADO -> "A sua encomenda foi cancelada. Se tiver dúvidas, contacte-nos.";
        };
    }

    public static String assuntoEstado(String codigo, EstadoPedido e) {
        return switch (e) {
            case PENDENTE -> "Encomenda " + codigo + " recebida";
            case EM_ANALISE -> "Encomenda " + codigo + ": estamos a verificar a sua encomenda";
            case CONFIRMADO -> "Encomenda " + codigo + " confirmada";
            case EM_ENTREGA -> "Encomenda " + codigo + ": a caminho";
            case ENTREGUE -> "Encomenda " + codigo + " entregue";
            case CANCELADO -> "Encomenda " + codigo + " cancelada";
        };
    }

    public static String corpoEstado(Dados d, EstadoPedido e) {
        StringBuilder t = new StringBuilder();
        t.append("Olá ").append(d.nome()).append(",\n\n").append(descricao(e)).append("\n\n");
        t.append("Encomenda: ").append(d.codigo()).append('\n');
        t.append("Produto: ").append(d.produtos()).append('\n');
        t.append("Total (com entrega): ").append(MensagensAdmin.dinheiroPt(d.total(), d.moeda())).append('\n');
        t.append("Entrega: ").append(d.local()).append('\n');
        if (d.prazoDias() != null && !e.finalizado()) {
            t.append("Prazo de entrega: ").append(prazo(d.prazoDias())).append('\n');
        }
        return t.append(rodape(d)).toString();
    }

    public static String assuntoPrazo(String codigo) {
        return "Encomenda " + codigo + ": prazo de entrega";
    }

    /** Mesmo texto do WhatsApp ao cliente (RF16), mais o link de consulta. */
    public static String corpoPrazo(Dados d) {
        return MensagensAdmin.mensagemCliente(d.nome(), d.codigo(), d.produtos(), d.total(), d.moeda(), d.local(),
                d.prazoDias() == null ? 1 : d.prazoDias()) + "\n" + rodape(d);
    }

    private static String prazo(int dias) {
        return dias + (dias == 1 ? " dia" : " dias");
    }

    private static String rodape(Dados d) {
        return "\nPode consultar o estado quando quiser (precisa do código e do telefone usado na encomenda):\n"
                + d.linkConsulta() + "\n\nMix Center\n";
    }
}
