package com.traza.backend.controller;

import com.traza.backend.domain.FechasUtil;
import com.traza.backend.dto.historial.CambioResponseDTO;
import com.traza.backend.dto.insumo.InsumoRequestDTO;
import com.traza.backend.exception.BadRequestException;
import com.traza.backend.dto.lote.LoteRequestDTO;
import com.traza.backend.dto.lote.LoteResponseDTO;
import com.traza.backend.dto.lote.LoteUpdateDTO;
import com.traza.backend.entity.Insumo;
import com.traza.backend.entity.Lote;
import com.traza.backend.entity.Role;
import com.traza.backend.entity.TipoEntidad;
import com.traza.backend.entity.Usuario;
import com.traza.backend.mapper.TrazaMapper;
import com.traza.backend.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/lotes")
@RequiredArgsConstructor
public class LoteController {

    private final LoteService loteService;
    private final InsumoService insumoService;
    private final StockService stockService;
    private final HistorialService historialService;
    private final TrazaMapper mapper;
    private final Clock clock;

    /** Registrar una compra. Si el lote entra en la ventana de aviso, nace con su alerta (D18). */
    @PostMapping
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<LoteResponseDTO> registrarCompra(@Valid @RequestBody LoteRequestDTO request,
                                                           @AuthenticationPrincipal Usuario usuario) {
        InsumoRequestDTO nuevo = request.getInsumoNuevo();
        if ((nuevo == null) == (request.getInsumoId() == null)) {
            throw new BadRequestException("Manda el insumo que compraste, o uno nuevo, pero no los dos");
        }

        Lote lote;
        if (nuevo != null) {
            // Crear un insumo es del dueno (D31), tambien por este camino: si
            // no, el encargado lo crearia de rebote al registrar una compra.
            if (usuario.getRole() != Role.DUENO) {
                throw new AccessDeniedException("Crear un insumo es del dueno");
            }
            lote = loteService.registrarCompraDeInsumoNuevo(nuevo.getNombre(), nuevo.getUnidad(),
                    nuevo.getMinimo(), nuevo.getCostoUnitarioReferencia(), request.getCantidad(),
                    request.getFechaVencimiento(), request.getCostoTotal(),
                    request.getFechaRegistro(), usuario);
        } else {
            Insumo insumo = insumoService.obtener(request.getInsumoId(),
                    usuario.getEmpresa().getId());
            lote = loteService.registrarCompra(insumo, request.getCantidad(),
                    request.getFechaVencimiento(), request.getCostoTotal(),
                    request.getFechaRegistro(), usuario);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(aDto(lote, usuario));
    }

    /** E7 #1: corregir cantidad, fecha o costo. Cambiar la fecha reevalúa las alertas (D21). */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<LoteResponseDTO> editar(@PathVariable Long id,
                                                  @Valid @RequestBody LoteUpdateDTO request,
                                                  @AuthenticationPrincipal Usuario usuario) {
        Lote lote = loteService.editar(id, request.getCantidadRestante(),
                request.getFechaVencimiento(), request.getCostoTotal(), usuario);
        return ResponseEntity.ok(aDto(lote, usuario));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('DUENO')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id,
                                         @AuthenticationPrincipal Usuario usuario) {
        loteService.eliminar(id, usuario);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/por-vencer")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<List<LoteResponseDTO>> porVencer(
            @RequestParam(required = false) Integer dias,
            @AuthenticationPrincipal Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();
        int diasAviso = stockService.configuracionDe(empresaId).getDiasAvisoVencimiento();
        int ventana = dias == null ? diasAviso : dias;
        LocalDate limite = FechasUtil.hoy(clock).plusDays(ventana);

        List<Lote> lotes = loteService.porVencer(empresaId, Integer.MAX_VALUE).stream()
                .filter(l -> !l.getFechaVencimiento().isAfter(limite))
                .toList();
        return ResponseEntity.ok(mapper.aLotes(lotes, diasAviso));
    }

    /** El historial de un lote sí lo ve el encargado (D7). */
    @GetMapping("/{id}/historial")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<List<CambioResponseDTO>> historial(@PathVariable Long id,
                                                             @AuthenticationPrincipal Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();
        loteService.obtener(id, empresaId);   // 404 si no es de su empresa
        return ResponseEntity.ok(
                historialService.historialDe(empresaId, TipoEntidad.LOTE, id).stream()
                        .map(mapper::aCambio)
                        .toList());
    }

    private LoteResponseDTO aDto(Lote lote, Usuario usuario) {
        int diasAviso = stockService.configuracionDe(usuario.getEmpresa().getId())
                .getDiasAvisoVencimiento();
        return mapper.aLote(lote, diasAviso);
    }
}
