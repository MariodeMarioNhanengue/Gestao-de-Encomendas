package mz.encomendas.service;

import mz.encomendas.integration.EmailGateway;
import mz.encomendas.integration.WhatsAppGateway;
import mz.encomendas.model.Notificacao;
import mz.encomendas.repository.NotificacaoRepository;
import mz.encomendas.repository.PedidoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * RF19/RF20: avisa o admin por email e WhatsApp a cada nova encomenda e regista o resultado.
 * Corre DEPOIS do commit e em segundo plano: se o email ou o WhatsApp falharem, a encomenda
 * do cliente continua gravada (a falha fica no registo de notificações).
 */
@Service
public class NotificacaoService {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoService.class);

    private final EmailGateway email;
    private final WhatsAppGateway whatsapp;
    private final NotificacaoRepository notificacoes;
    private final PedidoRepository pedidos;
    private final Clock clock;
    private final String emailAdmin;
    private final String whatsappAdmin;
    private final String frontendUrl;
    private final boolean emailAoCliente;

    public NotificacaoService(EmailGateway email, WhatsAppGateway whatsapp, NotificacaoRepository notificacoes,
                              PedidoRepository pedidos, Clock clock,
                              @Value("${app.notify.email-to:}") String emailAdmin,
                              @Value("${app.notify.admin-whatsapp:}") String whatsappAdmin,
                              @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl,
                              @Value("${app.notify.client-email-enabled:true}") boolean emailAoCliente) {
        this.email = email;
        this.whatsapp = whatsapp;
        this.notificacoes = notificacoes;
        this.pedidos = pedidos;
        this.clock = clock;
        this.emailAdmin = emailAdmin == null ? "" : emailAdmin.trim();
        this.whatsappAdmin = whatsappAdmin == null ? "" : whatsappAdmin.trim();
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
        this.emailAoCliente = emailAoCliente;
    }

    @Async
    @TransactionalEventListener
    public void aoCriarPedido(PedidoCriadoEvent e) {
        String link = frontendUrl + "/admin/encomendas/" + e.pedidoId();
        avisarPorEmail(e, link);
        avisarPorWhatsApp(e, link);
    }

    /** Email ao cliente quando o admin muda o estado ou envia a mensagem do prazo. Nunca regista o endereço no log. */
    @Async
    @TransactionalEventListener
    public void aoAvisarCliente(ClienteAvisoEvent e) {
        if (!emailAoCliente) return;
        try {
            email.enviar(e.para(), e.assunto(), e.corpo());
            registar(e.pedidoId(), Notificacao.EMAIL, e.para(), e.assunto(), null);
        } catch (Exception ex) {
            log.warn("Falha ao enviar o email ao cliente do pedido {}: {}", e.pedidoId(), ex.getClass().getSimpleName());
            registar(e.pedidoId(), Notificacao.EMAIL, e.para(), e.assunto(), descrever(ex));
        }
    }

    void avisarPorEmail(PedidoCriadoEvent e, String link) {
        String assunto = MensagensAdmin.assuntoNovaEncomenda(e.pedido().codigo());
        if (emailAdmin.isBlank()) {
            registar(e.pedidoId(), Notificacao.EMAIL, null, assunto, "Email do admin não configurado (NOTIFY_EMAIL_TO / ADMIN_EMAIL)");
            return;
        }
        try {
            email.enviar(emailAdmin, assunto, MensagensAdmin.emailNovaEncomenda(e.pedido(), e.telefone(), link));
            registar(e.pedidoId(), Notificacao.EMAIL, emailAdmin, assunto, null);
        } catch (Exception ex) {
            log.warn("Falha ao enviar o email da encomenda {}: {}", e.pedido().codigo(), ex.getClass().getSimpleName());
            registar(e.pedidoId(), Notificacao.EMAIL, emailAdmin, assunto, descrever(ex));
        }
    }

    void avisarPorWhatsApp(PedidoCriadoEvent e, String link) {
        if (whatsappAdmin.isBlank()) return; // opcional: sem número, não há aviso por WhatsApp
        String texto = MensagensAdmin.whatsappNovaEncomenda(e.pedido(), link);
        String destino = Formatos.telefone(whatsappAdmin).orElse(null);
        if (destino == null) {
            registar(e.pedidoId(), Notificacao.WHATSAPP, null, texto, "Número do admin inválido (ADMIN_WHATSAPP)");
            return;
        }
        try {
            whatsapp.enviar(destino, texto);
            registar(e.pedidoId(), Notificacao.WHATSAPP, destino, texto, null);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            registar(e.pedidoId(), Notificacao.WHATSAPP, destino, texto, "Envio interrompido");
        } catch (Exception ex) {
            log.warn("Falha ao enviar o WhatsApp da encomenda {}: {}", e.pedido().codigo(), ex.getClass().getSimpleName());
            registar(e.pedidoId(), Notificacao.WHATSAPP, destino, texto, descrever(ex));
        }
    }

    private void registar(Long pedidoId, String canal, String destinatario, String mensagem, String erro) {
        try {
            Notificacao n = new Notificacao();
            n.setPedido(pedidos.getReferenceById(pedidoId));
            n.setCanal(canal);
            n.setDestinatario(destinatario);
            n.setMensagem(mensagem);
            n.setEstado(erro == null ? Notificacao.ENVIADA : Notificacao.FALHADA);
            n.setErro(erro == null ? null : erro.length() > 255 ? erro.substring(0, 255) : erro);
            n.setEnviadaEm(erro == null ? LocalDateTime.now(clock) : null);
            notificacoes.save(n);
        } catch (Exception ex) {
            log.error("Não foi possível registar a notificação do pedido {}", pedidoId, ex);
        }
    }

    /** Mostra a causa real: "Could not parse mail" sozinho não diz nada; a causa de baixo sim. */
    static String descrever(Throwable ex) {
        Throwable raiz = ex;
        while (raiz.getCause() != null && raiz.getCause() != raiz) raiz = raiz.getCause();
        String topo = ex.getClass().getSimpleName() + (ex.getMessage() == null ? "" : ": " + ex.getMessage());
        if (raiz == ex) return topo;
        return topo + " | causa: " + raiz.getClass().getSimpleName() + (raiz.getMessage() == null ? "" : ": " + raiz.getMessage());
    }
}
