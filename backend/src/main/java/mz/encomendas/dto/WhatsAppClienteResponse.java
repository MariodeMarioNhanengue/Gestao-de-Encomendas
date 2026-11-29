package mz.encomendas.dto;

/**
 * Mensagem predefinida para o cliente (RF16, MVP).
 * link: wa.me (telemóvel, abre a app). linkWeb: abre direto o WhatsApp Web no computador, sem página intermédia.
 */
public record WhatsAppClienteResponse(String link, String linkWeb, String mensagem) {}
