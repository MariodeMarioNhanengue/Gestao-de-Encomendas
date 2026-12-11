package mz.encomendas.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/** Só no perfil "prod": recusa arrancar com configuração insegura ou incompleta (ver {@link ConfigProducao}). */
@Component
@Profile("prod")
public class ValidarConfiguracaoProducao {

    public ValidarConfiguracaoProducao(@Value("${app.storage:}") String storage,
                                       @Value("${cloudinary.url:}") String cloudinaryUrl,
                                       @Value("${app.cors.allowed-origins:}") String cors,
                                       @Value("${app.frontend-url:}") String frontendUrl,
                                       @Value("${app.jwt-secret:}") String jwtSecret,
                                       @Value("${spring.mail.host:}") String mailHost,
                                       @Value("${app.admin.password:}") String adminPassword) {
        List<String> problemas = ConfigProducao.problemas(storage, cloudinaryUrl, cors, frontendUrl, jwtSecret, mailHost, adminPassword);
        if (!problemas.isEmpty()) {
            throw new IllegalStateException("Configuração de produção insegura ou incompleta:\n - " + String.join("\n - ", problemas));
        }
    }
}
