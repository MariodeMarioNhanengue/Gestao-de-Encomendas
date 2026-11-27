package mz.encomendas.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

/**
 * Aviso automático por WhatsApp para o número do ADMIN (não para clientes).
 * Fornecedor atual: CallMeBot (gratuito, para mensagens a si próprio; ver docs/SPRINT-4.md).
 * A chave (apikey) é um segredo: nunca vai para o log nem para mensagens de erro.
 * Para clientes usa-se o link wa.me (RF16, MVP). A API oficial da Meta fica para a Sprint 7.
 */
@Component
public class WhatsAppGateway {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String provider;
    private final String apiKey;

    public WhatsAppGateway(@Value("${app.notify.whatsapp-provider:callmebot}") String provider,
                           @Value("${app.notify.callmebot-apikey:}") String apiKey) {
        this.provider = provider == null ? "" : provider.trim();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public boolean configurado() {
        return "callmebot".equalsIgnoreCase(provider) && !apiKey.isBlank();
    }

    /** @param destinoE164 número no formato +258XXXXXXXXX */
    public void enviar(String destinoE164, String texto) throws IOException, InterruptedException {
        if (!configurado()) throw new IllegalStateException("WhatsApp automático não configurado (falta CALLMEBOT_APIKEY)");
        String url = "https://api.callmebot.com/whatsapp.php?phone=" + enc(destinoE164)
                + "&text=" + enc(texto) + "&apikey=" + enc(apiKey);
        HttpResponse<String> r = http.send(
                HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        String corpo = r.body() == null ? "" : r.body().toLowerCase(Locale.ROOT);
        if (r.statusCode() / 100 != 2 || corpo.contains("error")) {
            throw new IOException("O serviço de WhatsApp recusou a mensagem (HTTP " + r.statusCode() + ")");
        }
    }

    private static String enc(String v) {
        return URLEncoder.encode(v, StandardCharsets.UTF_8);
    }
}
