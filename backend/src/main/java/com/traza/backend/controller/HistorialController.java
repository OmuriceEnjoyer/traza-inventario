package com.traza.backend.controller;

import com.traza.backend.dto.historial.CambioResponseDTO;
import com.traza.backend.entity.TipoEntidad;
import com.traza.backend.entity.Usuario;
import com.traza.backend.mapper.TrazaMapper;
import com.traza.backend.service.HistorialService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Vista general del historial (E7 #3), <strong>solo del dueño</strong> (D7).
 * El encargado ve el historial del insumo o lote que abre, desde sus propios
 * endpoints: necesita comprobar que corrigió bien una fecha.
 */
@RestController
@RequestMapping("/api/v1/historial")
@RequiredArgsConstructor
public class HistorialController {

    private final HistorialService historialService;
    private final TrazaMapper mapper;

    @GetMapping
    @PreAuthorize("hasRole('DUENO')")
    public ResponseEntity<List<CambioResponseDTO>> historial(
            @RequestParam(required = false) TipoEntidad tipoEntidad,
            @RequestParam(required = false) Long entidadId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @AuthenticationPrincipal Usuario usuario) {

        return ResponseEntity.ok(historialService
                .buscar(usuario.getEmpresa().getId(), tipoEntidad, entidadId, desde, hasta).stream()
                .map(mapper::aCambio)
                .toList());
    }
}
