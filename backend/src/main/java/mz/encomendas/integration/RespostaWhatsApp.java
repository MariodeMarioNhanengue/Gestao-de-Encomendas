package mz.encomendas.integration;

import java.util.Locale;

/** Interpreta a resposta do serviço de WhatsApp (sem dependências do Spring). */
public final class RespostaWhatsApp {

    private RespostaWhatsApp() {}

    /** Sucesso = qualquer 2xx (o serviço também responde 201) cujo texto não comece por ERROR. */
    public static boolean aceite(int status, String corpo) {
        if (status / 100 != 2) return false;
        String c = corpo == null ? "" : corpo.strip().toLowerCase(Locale.ROOT);
        return !c.startsWith("error");
    }

    /** Resumo curto da resposta para o registo de notificações. Nunca inclui a chave da API. */
    public static String resumo(String corpo, String apiKey) {
        if (corpo == null) return "";
        String t = corpo.replaceAll("<[^>]*>", " ").replaceAll("\\s+", " ").strip();
        if (apiKey != null && !apiKey.isBlank()) t = t.replace(apiKey, "***");
        return t.length() > 120 ? t.substring(0, 120) + "…" : t;
    }
}
