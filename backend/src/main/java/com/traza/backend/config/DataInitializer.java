package com.traza.backend.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Carga el restaurante de ejemplo. Solo se activa con el perfil {@code demo},
 * nunca en produccion.
 */
@Configuration
@Profile("demo")
@RequiredArgsConstructor
@Slf4j
public class DataInitializer {

    @Bean
    public ApplicationRunner cargarDatosDemo() {
        return args -> log.info("Perfil demo activo. Los datos de ejemplo se cargan en F5.");
    }
}
