package mz.encomendas.service;

/** Email a enviar ao cliente (depois do commit e em segundo plano). */
public record ClienteAvisoEvent(Long pedidoId, String para, String assunto, String corpo) {}
