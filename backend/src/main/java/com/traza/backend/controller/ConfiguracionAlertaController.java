package com.traza.backend.controller;

import com.traza.backend.dto.config.ConfiguracionAlertaDTO;
import com.traza.backend.entity.ConfiguracionAlertaEmpresa;
import com.traza.backend.entity.Usuario;
import com.traza.backend.repository.ConfiguracionAlertaEmpresaRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/**
 * El panel "Cómo te avisamos". Solo el dueño: de aquí salen los umbrales que
 * pintan toda la tabla de Stock (D1).
 */
@RestController
@RequestMapping("/api/v1/configuracion-alertas")
@RequiredArgsConstructor
public class ConfiguracionAlertaController {

    private final ConfiguracionAlertaEmpresaRepository configuracionRepository;

    @GetMapping
    @PreAuthorize("hasRole('DUENO')")
    public ResponseEntity<ConfiguracionAlertaDTO.Response> obtener(
            @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(aDto(deLaEmpresa(usuario)));
    }

    @PutMapping
    @Transactional
    @PreAuthorize("hasRole('DUENO')")
    public ResponseEntity<ConfiguracionAlertaDTO.Response> guardar(
            @Valid @RequestBody ConfiguracionAlertaDTO.Request request,
            @AuthenticationPrincipal Usuario usuario) {

        ConfiguracionAlertaEmpresa config = deLaEmpresa(usuario);
        config.setAvisoEnApp(request.isAvisoEnApp());
        config.setHoraResumenDiario(request.getHoraResumenDiario());
        config.setCorreoResumen(request.getCorreoResumen());
        config.setUmbralStockBajo(request.getUmbralStockBajo());
        config.setUmbralQuedaPoco(request.getUmbralQuedaPoco());
        config.setDiasAvisoVencimiento(request.getDiasAvisoVencimiento());

        return ResponseEntity.ok(aDto(configuracionRepository.save(config)));
    }

    /** Un restaurante antiguo puede no tener fila todavía: se le crea al vuelo. */
    private ConfiguracionAlertaEmpresa deLaEmpresa(Usuario usuario) {
        return configuracionRepository.findByEmpresaId(usuario.getEmpresa().getId())
                .orElseGet(() -> configuracionRepository.save(
                        ConfiguracionAlertaEmpresa.porDefecto(usuario.getEmpresa())));
    }

    private static ConfiguracionAlertaDTO.Response aDto(ConfiguracionAlertaEmpresa config) {
        return ConfiguracionAlertaDTO.Response.builder()
                .avisoEnApp(config.isAvisoEnApp())
                .horaResumenDiario(config.getHoraResumenDiario())
                .correoResumen(config.getCorreoResumen())
                .umbralStockBajo(config.getUmbralStockBajo())
                .umbralQuedaPoco(config.getUmbralQuedaPoco())
                .diasAvisoVencimiento(config.getDiasAvisoVencimiento())
                .build();
    }
}
