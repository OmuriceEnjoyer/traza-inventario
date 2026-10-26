package com.traza.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Toda fecha que participe en un calculo se toma de aqui, nunca de
 * LocalDateTime.now() ni de @CreationTimestamp: asi las pruebas pueden fijar
 * el dia y comprobar las ventanas de 7, 28 y 30 dias sin esperar.
 */
@Configuration
public class ClockConfig {

    public static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");

    @Bean
    public Clock clock() {
        return Clock.system(ZONA_LIMA);
    }
}
