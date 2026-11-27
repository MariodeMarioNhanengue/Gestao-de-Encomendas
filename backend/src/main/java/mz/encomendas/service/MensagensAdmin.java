package mz.encomendas.service;

import mz.encomendas.dto.ItemPedidoResponse;
import mz.encomendas.dto.PedidoResponse;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

/** Textos das mensagens (sem dependências do Spring). */
public final class MensagensAdmin {

    private MensagensAdmin() {}

    public static String assuntoNovaEncomenda(String codigo) {
        return "Nova encomenda " + codigo;
    }

    private static String itens(PedidoResponse p) {
        return p.itens().stream().map((ItemPedidoResponse i) -> i.quantidade() + " x " + i.nomeProduto())
                .collect(Collectors.joining(", "));
    }

    private static String dinheiro(PedidoResponse p) {
        return p.total().toPlainString() + " " + p.moeda();
    }

    /** Email ao admin: tem os dados necessários para analisar (RF19). Não inclui o número do BI. */
    public static String emailNovaEncomenda(PedidoResponse p, String telefone, String link) {
        return "Nova encomenda " + p.codigo() + "\n\n"
                + "Cliente: " + p.clienteNome() + "\n"
                + "Telefone (WhatsApp): " + telefone + "\n"
                + "Produto: " + itens(p) + "\n"
                + "Total (com entrega): " + dinheiro(p) + "\n"
                + "Entrega: " + p.bairro() + ", " + p.cidade() + " (" + p.provincia() + ")\n"
                + (p.enderecoDetalhe() == null ? "" : "Referência: " + p.enderecoDetalhe() + "\n")
                + "\nAbrir no painel: " + link + "\n";
    }

    /**
     * WhatsApp ao admin. Vai por um serviço de terceiros, por isso fica de fora tudo o que identifica
     * o cliente (nome, telefone, BI, morada): o detalhe está no painel.
     */
    public static String whatsappNovaEncomenda(PedidoResponse p, String link) {
        return "Nova encomenda " + p.codigo() + "\n"
                + itens(p) + "\n"
                + "Total: " + dinheiro(p) + " | " + p.cidade() + "\n"
                + link;
    }

    /** RF16: mensagem predefinida ao cliente, só depois de haver prazo (RN08). */
    public static String mensagemCliente(String nome, String codigo, int dias) {
        return "Olá " + nome + ", a sua encomenda " + codigo + " foi recebida. "
                + "Prazo de entrega: " + dias + (dias == 1 ? " dia" : " dias") + ". Obrigado! Mix Center";
    }

    /** Link wa.me que abre o WhatsApp do admin já com o texto escrito. */
    public static String linkWaMe(String telefoneE164, String texto) {
        String digitos = telefoneE164.replaceAll("\\D", "");
        return "https://wa.me/" + digitos + "?text=" + URLEncoder.encode(texto, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
