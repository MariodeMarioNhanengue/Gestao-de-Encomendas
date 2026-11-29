package mz.encomendas.integration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RespostaWhatsAppTest {

    @Test
    void aceitaQualquer2xxIncluindo201() {
        assertTrue(RespostaWhatsApp.aceite(200, "Message queued. You will receive it in a few seconds"));
        assertTrue(RespostaWhatsApp.aceite(201, "Message queued. If you get an error, check the phone number"));
        assertTrue(RespostaWhatsApp.aceite(201, null));
    }

    @Test
    void recusaErrosHttpOuTextoQueComecaPorError() {
        assertFalse(RespostaWhatsApp.aceite(401, "Unauthorized"));
        assertFalse(RespostaWhatsApp.aceite(500, ""));
        assertFalse(RespostaWhatsApp.aceite(200, "  ERROR: apikey is invalid"));
    }

    @Test
    void resumoNaoMostraAChaveNemHtmlENaoFicaGigante() {
        String r = RespostaWhatsApp.resumo("<html><b>apikey 123123 invalida</b></html>", "123123");
        assertEquals("apikey *** invalida", r);
        assertTrue(RespostaWhatsApp.resumo("x".repeat(500), "k").length() <= 121);
        assertEquals("", RespostaWhatsApp.resumo(null, "k"));
    }
}
