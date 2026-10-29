package com.traza.backend.config;

import com.traza.backend.service.DemoDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Carga el restaurante de ejemplo al arrancar, si no estaba.
 *
 * <p>Lo que se carga vive en {@link DemoDataService}, que también sabe
 * reiniciarlo desde el endpoint de desarrollo: así la demo del arranque y la
 * del botón son exactamente la misma.
 */
@Configuration
@Profile("demo")
@RequiredArgsConstructor
public class DataInitializer {

    private final DemoDataService demoDataService;

    @Bean
    public ApplicationRunner cargarDatosDemo() {
        return args -> demoDataService.cargarSiHaceFalta();
    }
}
