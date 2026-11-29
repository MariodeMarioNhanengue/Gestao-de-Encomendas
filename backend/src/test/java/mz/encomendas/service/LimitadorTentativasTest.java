package mz.encomendas.service;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class LimitadorTentativasTest {

    /** Relógio que avança quando o teste quer. */
    static class RelogioManual extends Clock {
        private Instant agora = Instant.parse("2026-11-28T10:00:00Z");
        void avancar(Duration d) { agora = agora.plus(d); }
        @Override public ZoneId getZone() { return ZoneId.of("Africa/Maputo"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return agora; }
    }

    private final RelogioManual relogio = new RelogioManual();
    private final LimitadorTentativas limitador = new LimitadorTentativas(relogio, 3, Duration.ofMinutes(10));

    @Test
    void permiteAteAoMaximoEDepoisBloqueia() {
        for (int i = 0; i < 3; i++) {
            assertTrue(limitador.permitido("a"));
            limitador.registar("a");
        }
        assertFalse(limitador.permitido("a"));
    }

    @Test
    void chavesDiferentesNaoSeAfetam() {
        for (int i = 0; i < 3; i++) limitador.registar("a");
        assertFalse(limitador.permitido("a"));
        assertTrue(limitador.permitido("b"));
    }

    @Test
    void depoisDaJanelaVoltaAPermitir() {
        for (int i = 0; i < 3; i++) limitador.registar("a");
        relogio.avancar(Duration.ofMinutes(9));
        assertFalse(limitador.permitido("a"));
        relogio.avancar(Duration.ofMinutes(2));
        assertTrue(limitador.permitido("a"));
    }

    @Test
    void limparDesbloqueiaLogo() {
        for (int i = 0; i < 3; i++) limitador.registar("a");
        limitador.limpar("a");
        assertTrue(limitador.permitido("a"));
    }

    @Test
    void tentativasAntigasDeixamDeContar() {
        limitador.registar("a");
        limitador.registar("a");
        relogio.avancar(Duration.ofMinutes(11));
        limitador.registar("a");
        assertTrue(limitador.permitido("a"), "só 1 tentativa dentro da janela");
    }
}
