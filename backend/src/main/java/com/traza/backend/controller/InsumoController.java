package com.traza.backend.controller;

import com.traza.backend.dto.historial.CambioResponseDTO;
import com.traza.backend.dto.insumo.*;
import com.traza.backend.dto.lote.LoteResponseDTO;
import com.traza.backend.entity.*;
import com.traza.backend.mapper.TrazaMapper;
import com.traza.backend.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/insumos")
@RequiredArgsConstructor
public class InsumoController {

    private final InsumoService insumoService;
    private final StockService stockService;
    private final LoteService loteService;
    private final HistorialService historialService;
    private final TrazaMapper mapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<List<InsumoResponseDTO>> listar(
            @RequestParam(required = false) String buscar,
            @AuthenticationPrincipal Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();
        List<Insumo> insumos = insumoService.buscar(empresaId, buscar);
        return ResponseEntity.ok(aFilas(insumos, empresaId));
    }

    @GetMapping("/frecuentes")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<List<InsumoFrecuenteDTO>> frecuentes(
            @RequestParam(defaultValue = "8") int limite,
            @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(
                insumoService.frecuentes(usuario.getEmpresa().getId(), limite).stream()
                        .map(mapper::aFrecuente)
                        .toList());
    }

    /** Las 16 unidades con su texto, para el formulario de "Otro..." (D6). */
    @GetMapping("/unidades")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<List<UnidadDTO>> unidades() {
        return ResponseEntity.ok(UnidadDTO.todas());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<InsumoDetalleDTO> detalle(@PathVariable Long id,
                                                    @AuthenticationPrincipal Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();
        InsumoService.Detalle detalle = insumoService.detalleDe(id, empresaId);
        ConfiguracionAlertaEmpresa config = stockService.configuracionDe(empresaId);

        return ResponseEntity.ok(InsumoDetalleDTO.builder()
                .insumo(mapper.aInsumo(detalle.insumo(),
                        stockService.stockDe(detalle.insumo()), config,
                        loteService.proximoVencimientoPorInsumo(empresaId).get(id)))
                .lotes(mapper.aLotes(detalle.lotes(), config.getDiasAvisoVencimiento()))
                .ultimosMovimientos(mapper.aMovimientos(detalle.ultimosMovimientos()))
                .build());
    }

    @GetMapping("/{id}/lotes")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<List<LoteResponseDTO>> lotes(@PathVariable Long id,
                                                       @RequestParam(required = false) EstadoLote estado,
                                                       @AuthenticationPrincipal Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();
        int diasAviso = stockService.configuracionDe(empresaId).getDiasAvisoVencimiento();
        return ResponseEntity.ok(
                mapper.aLotes(insumoService.lotesDe(id, empresaId, estado), diasAviso));
    }

    /**
     * El historial de un insumo sí lo ve el encargado (D7). Incluye el de sus
     * lotes: lo que la gente corrige es la fecha o la cantidad de un lote
     * (E7 #1), y sin eso la pantalla salía casi siempre vacía.
     */
    @GetMapping("/{id}/historial")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<List<CambioResponseDTO>> historial(@PathVariable Long id,
                                                             @AuthenticationPrincipal Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();
        insumoService.obtener(id, empresaId);   // 404 si no es de su empresa
        List<Long> loteIds = insumoService.lotesDe(id, empresaId, null).stream()
                .map(Lote::getId)
                .toList();
        return ResponseEntity.ok(
                historialService.historialDeInsumoConSusLotes(empresaId, id, loteIds).stream()
                        .map(mapper::aCambio)
                        .toList());
    }

    @PostMapping
    @PreAuthorize("hasRole('DUENO')")
    public ResponseEntity<InsumoResponseDTO> crear(@Valid @RequestBody InsumoRequestDTO request,
                                                   @AuthenticationPrincipal Usuario usuario) {
        Insumo insumo = insumoService.crear(request.getNombre(), request.getUnidad(),
                request.getMinimo(), request.getCostoUnitarioReferencia(), usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(unaFila(insumo, usuario));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('DUENO')")
    public ResponseEntity<InsumoResponseDTO> editar(@PathVariable Long id,
                                                    @Valid @RequestBody InsumoRequestDTO request,
                                                    @AuthenticationPrincipal Usuario usuario) {
        Insumo insumo = insumoService.editar(id, request.getNombre(), request.getUnidad(),
                request.getMinimo(), request.getCostoUnitarioReferencia(), usuario);
        return ResponseEntity.ok(unaFila(insumo, usuario));
    }

    /** Baja lógica (D12): 409 si todavía tiene lotes con cantidad. */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('DUENO')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id,
                                         @AuthenticationPrincipal Usuario usuario) {
        insumoService.desactivar(id, usuario);
        return ResponseEntity.noContent().build();
    }

    // --- helpers ------------------------------------------------------------

    private List<InsumoResponseDTO> aFilas(List<Insumo> insumos, Long empresaId) {
        // Una sola consulta agregada para todo el listado (Riesgo 3: nunca N+1).
        Map<Long, BigDecimal> stock = stockService.stockPorInsumo(empresaId);
        Map<Long, LocalDate> proximos = loteService.proximoVencimientoPorInsumo(empresaId);
        ConfiguracionAlertaEmpresa config = stockService.configuracionDe(empresaId);

        return insumos.stream()
                .map(i -> mapper.aInsumo(i, stock.getOrDefault(i.getId(), BigDecimal.ZERO),
                        config, proximos.get(i.getId())))
                .toList();
    }

    private InsumoResponseDTO unaFila(Insumo insumo, Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();
        return mapper.aInsumo(insumo, stockService.stockDe(insumo),
                stockService.configuracionDe(empresaId),
                loteService.proximoVencimientoPorInsumo(empresaId).get(insumo.getId()));
    }
}
