package mz.encomendas.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Regras que a configuração de PRODUÇÃO tem de cumprir. Sem dependências do Spring (fácil de testar).
 * Se alguma falhar, a aplicação recusa arrancar em vez de ficar online meio estragada.
 */
public final class ConfigProducao {

    private ConfigProducao() {}

    public static List<String> problemas(String storage, String cloudinaryUrl, String corsOrigins, String frontendUrl,
                                         String jwtSecret, String mailHost, String adminPassword) {
        List<String> p = new ArrayList<>();

        if (!"cloudinary".equalsIgnoreCase(nz(storage))) {
            p.add("STORAGE tem de ser 'cloudinary': o disco do servidor é apagado a cada deploy e as fotos perder-se-iam");
        } else if (nz(cloudinaryUrl).isBlank()) {
            p.add("CLOUDINARY_URL não está definido");
        }

        if (nz(corsOrigins).isBlank()) {
            p.add("CORS_ORIGINS não está definido");
        } else {
            for (String o : corsOrigins.split(",")) {
                String origem = o.trim();
                if (!origem.startsWith("https://") || local(origem)) {
                    p.add("CORS_ORIGINS deve ter só endereços https:// públicos (encontrado: " + origem + ")");
                }
                if ("*".equals(origem)) p.add("CORS_ORIGINS não pode ser '*'");
            }
        }

        if (!nz(frontendUrl).startsWith("https://") || local(frontendUrl)) {
            p.add("FRONTEND_URL deve ser o endereço https:// público do site (é usado nos links dos emails)");
        }

        String segredo = nz(jwtSecret);
        if (segredo.length() < 32) {
            p.add("JWT_SECRET tem de ter pelo menos 32 caracteres");
        } else if (segredo.toUpperCase(Locale.ROOT).contains("GERE_UMA") || segredo.toLowerCase(Locale.ROOT).contains("changeme")
                || segredo.toLowerCase(Locale.ROOT).contains("test-secret")) {
            p.add("JWT_SECRET parece um valor de exemplo: gere uma chave aleatória");
        }

        if (nz(mailHost).isBlank() || local(mailHost)) {
            p.add("MAIL_HOST não está configurado: os avisos de encomenda por email não seriam enviados");
        }

        if (!nz(adminPassword).isBlank() && adminPassword.length() < 12) {
            p.add("ADMIN_PASSWORD, se for usado, deve ter pelo menos 12 caracteres");
        }
        return p;
    }

    private static boolean local(String v) {
        String s = v.toLowerCase(Locale.ROOT);
        return s.contains("localhost") || s.contains("127.0.0.1") || s.contains("0.0.0.0");
    }

    private static String nz(String v) {
        return v == null ? "" : v.trim();
    }
}
