package com.traza.backend.controller;

import com.traza.backend.entity.Usuario;
import com.traza.backend.exception.ResourceNotFoundException;
import com.traza.backend.service.DemoDataService;
import com.traza.backend.service.ProcesoDiarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
    private final DemoDataService demoDataService;

    /**
     * Dispara el proceso de alertas a mano, para no tener que esperar a las
     * 00:05 ni reiniciar la aplicación cuando se prueba el ciclo completo.
     */
    @PostMapping("/proceso-diario")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<ProcesoDiarioService.Resumen> procesoDiario() {
        return ResponseEntity.ok(procesoDiarioService.ejecutar());
    }

    /**
     * Borra el restaurante de ejemplo y lo vuelve a generar con la fecha de
     * hoy, para poder ensayar la feria tantas veces como haga falta.
     *
     * <p>Dos cerrojos, no uno: hay que ser <strong>dueño</strong> y además
     * estar <strong>dentro de la propia empresa de demo</strong>. Un dueño de
     * otro restaurante recibe 404, no 403: un 403 le confirmaría que la ruta
     * existe.
     *
     * <p>Después de reiniciar hay que volver a entrar: los usuarios se
     * recrean, así que el token anterior ya no apunta a nadie.
     */
    @PostMapping("/demo/reiniciar")
    @PreAuthorize("hasRole('DUENO')")
    public ResponseEntity<DemoDataService.Resumen> reiniciarDemo(
            @AuthenticationPrincipal Usuario usuario) {
        if (!demoDataService.esLaEmpresaDeDemo(usuario.getEmpresa().getId())) {
            throw new ResourceNotFoundException("No existe esa ruta");
        }
        return ResponseEntity.ok(demoDataService.reiniciar());
    }
}
