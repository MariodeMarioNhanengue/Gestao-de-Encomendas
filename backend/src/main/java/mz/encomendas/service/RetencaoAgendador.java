package mz.encomendas.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Corre a retenção todos os dias às 03:30 (hora de Maputo) e também ao arrancar.
 * O arranque importa em alojamentos gratuitos que adormecem: se o servidor estava desligado às 03:30, apanha o atraso.
 */
@Component
public class RetencaoAgendador {

    private static final Logger log = LoggerFactory.getLogger(RetencaoAgendador.class);
    private final RetencaoDocumentosService retencao;

    public RetencaoAgendador(RetencaoDocumentosService retencao) {
        this.retencao = retencao;
    }

    @Scheduled(cron = "${app.retention.cron:0 30 3 * * *}", zone = "Africa/Maputo")
    public void diario() {
        executar();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void aoArrancar() {
        executar();
    }

    private void executar() {
        try {
            retencao.eliminarExpirados();
        } catch (Exception e) {
            log.error("Falha na retenção das fotos do BI", e);   // não impede a app de funcionar
        }
    }
}
