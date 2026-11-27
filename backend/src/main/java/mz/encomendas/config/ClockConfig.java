package mz.encomendas.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/** Relógio único da aplicação, na hora de Maputo (e substituível nos testes). */
@Configuration
public class ClockConfig {
    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Africa/Maputo"));
    }
}
