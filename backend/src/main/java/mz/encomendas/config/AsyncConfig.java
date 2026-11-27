package mz.encomendas.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Permite que as notificações corram em segundo plano, sem atrasar a resposta ao cliente. */
@Configuration
@EnableAsync
public class AsyncConfig {
}
