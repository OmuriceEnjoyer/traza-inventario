package com.traza.backend.controller;

import com.traza.backend.service.ProcesoDiarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Atajos de desarrollo. Solo existen con los perfiles {@code dev} y
 * {@code demo}: en producción el bean no se crea y la ruta responde 404, que es
 * lo correcto — no debe ni insinuar que existe.
 */
@RestController
@RequestMapping("/api/v1/dev")
@Profile({"dev", "demo"})
@RequiredArgsConstructor
public class DevController {

    private final ProcesoDiarioService procesoDiarioService;

    /**
     * Dispara el proceso de alertas a mano, para no tener que esperar a las
     * 00:05 ni reiniciar la aplicación cuando se prueba el ciclo completo.
     */
    @PostMapping("/proceso-diario")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<ProcesoDiarioService.Resumen> procesoDiario() {
        return ResponseEntity.ok(procesoDiarioService.ejecutar());
    }
}
