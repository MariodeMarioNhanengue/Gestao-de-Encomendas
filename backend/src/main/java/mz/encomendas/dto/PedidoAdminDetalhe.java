package mz.encomendas.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Detalhe para o admin (RF14). Aqui, e só aqui, aparecem o BI e o telefone do cliente. */
public record PedidoAdminDetalhe(
        Long id, String codigo, String estado, String estadoPagamento, LocalDateTime criadoEm,
        ClienteAdmin cliente, List<ItemPedidoResponse> itens,
        BigDecimal subtotal, BigDecimal taxaEntrega, BigDecimal total, String moeda,
        String provincia, String cidade, String bairro, String enderecoDetalhe,
        Integer prazoEntregaDias, Integer prazoSugeridoDias, List<String> transicoesPermitidas, boolean temFotoBi,
        List<HistoricoItem> historico, List<NotificacaoItem> notificacoes) {

    public record ClienteAdmin(String nome, String numeroBi, String telefone, String email) {}

    public record HistoricoItem(String estadoAnterior, String estadoNovo, String alteradoPor, LocalDateTime alteradoEm, String nota) {}

    public record NotificacaoItem(String canal, String destinatario, String estado, String erro, LocalDateTime enviadaEm) {}
}
