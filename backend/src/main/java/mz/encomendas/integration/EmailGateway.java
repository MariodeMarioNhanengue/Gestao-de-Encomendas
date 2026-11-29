package mz.encomendas.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Envio de email por SMTP (configurado em spring.mail.*). Lança exceção se falhar. */
@Component
public class EmailGateway {

    private final JavaMailSender sender;
    private final String from;

    public EmailGateway(JavaMailSender sender, @Value("${app.notify.email-from:}") String from) {
        this.sender = sender;
        this.from = from;
    }

    public void enviar(String para, String assunto, String texto) {
        if (from == null || from.isBlank()) {
            throw new IllegalStateException("Remetente em falta: defina spring.mail.username (o seu email) em secrets.properties");
        }
        SimpleMailMessage m = new SimpleMailMessage();
        m.setFrom(from.trim());
        m.setTo(para);
        m.setSubject(assunto);
        m.setText(texto);
        sender.send(m);
    }
}
