package com.traza.backend.controller;

import com.traza.backend.dto.alerta.AccionAlertaRequestDTO;
import com.traza.backend.dto.alerta.AlertaResponseDTO;
import com.traza.backend.dto.alerta.ResultadoAccionDTO;
import com.traza.backend.entity.Alerta;
import com.traza.backend.entity.EstadoAlerta;
import com.traza.backend.entity.Usuario;
import com.traza.backend.mapper.TrazaMapper;
import com.traza.backend.service.AlertaService;
import com.traza.backend.service.MovimientoService;
import com.traza.backend.service.StockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/alertas")
@RequiredArgsConstructor
public class AlertaController {

    private final AlertaService alertaService;
    private final MovimientoService movimientoService;
    private final StockService stockService;
    private final TrazaMapper mapper;
    private final Clock clock;

    @GetMapping
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<List<AlertaResponseDTO>> listar(
            @RequestParam(required = false) EstadoAlerta estado,
            @AuthenticationPrincipal Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();
        int diasAviso = stockService.configuracionDe(empresaId).getDiasAvisoVencimiento();
        return ResponseEntity.ok(alertaService.listar(empresaId, estado).stream()
                .map(a -> mapper.aAlerta(a, diasAviso))
                .toList());
    }

    /** "Ya la usé": un toque desde la tarjeta. */
    @PostMapping("/{id}/usada")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<ResultadoAccionDTO> usada(@PathVariable Long id,
                                                    @Valid @RequestBody(required = false)
                                                    AccionAlertaRequestDTO request,
                                                    @AuthenticationPrincipal Usuario usuario) {
        Alerta alerta = alertaService.obtener(id, usuario.getEmpresa().getId());
        var resultado = movimientoService.resolverUsando(alerta, cantidadDe(request), usuario);
        return ResponseEntity.ok(aResultado(alerta, resultado, usuario));
    }

    /**
     * "Se malogró". Si el lote ya estaba vencido no se graba movimiento —esa
     * pérdida ya se contó al vencer (D30)— y la respuesta lo dice en
     * {@code movimientoCreado}.
     */
    @PostMapping("/{id}/malograda")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<ResultadoAccionDTO> malograda(@PathVariable Long id,
                                                        @Valid @RequestBody(required = false)
                                                        AccionAlertaRequestDTO request,
                                                        @AuthenticationPrincipal Usuario usuario) {
        Alerta alerta = alertaService.obtener(id, usuario.getEmpresa().getId());
        var resultado = movimientoService.resolverMermando(alerta, cantidadDe(request), usuario);
        return ResponseEntity.ok(aResultado(alerta, resultado, usuario));
    }

    @PatchMapping("/{id}/leida")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<AlertaResponseDTO> leida(@PathVariable Long id,
                                                   @AuthenticationPrincipal Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();
        Alerta alerta = alertaService.marcarLeida(
                alertaService.obtener(id, empresaId), LocalDateTime.now(clock));
        return ResponseEntity.ok(mapper.aAlerta(alerta, diasAviso(empresaId)));
    }

    /**
     * Descartar. La alerta pasa a {@code DESCARTADA}; <strong>no se borra</strong>,
     * porque el historial y las cifras de Compras miran alertas pasadas.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<Void> descartar(@PathVariable Long id,
                                          @AuthenticationPrincipal Usuario usuario) {
        Alerta alerta = alertaService.obtener(id, usuario.getEmpresa().getId());
        alertaService.descartar(alerta, usuario, LocalDateTime.now(clock));
        return ResponseEntity.noContent().build();
    }

    // --- helpers ------------------------------------------------------------

    private static java.math.BigDecimal cantidadDe(AccionAlertaRequestDTO request) {
        return request == null ? null : request.getCantidad();
    }

    private int diasAviso(Long empresaId) {
        return stockService.configuracionDe(empresaId).getDiasAvisoVencimiento();
    }

    private ResultadoAccionDTO aResultado(Alerta alerta,
                                          MovimientoService.ResultadoAccion resultado,
                                          Usuario usuario) {
        return ResultadoAccionDTO.builder()
                .alerta(mapper.aAlerta(alerta, diasAviso(usuario.getEmpresa().getId())))
                .movimiento(resultado.movimiento() == null
                        ? null : mapper.aMovimiento(resultado.movimiento()))
                .movimientoCreado(resultado.movimientoCreado())
                .build();
    }
}
