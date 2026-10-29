package com.traza.backend.controller;

import com.traza.backend.dto.movimiento.*;
import com.traza.backend.entity.*;
import com.traza.backend.mapper.TrazaMapper;
import com.traza.backend.repository.MovimientoRepository;
import com.traza.backend.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/movimientos")
@RequiredArgsConstructor
public class MovimientoController {

    private final MovimientoService movimientoService;
    private final InsumoService insumoService;
    private final LoteService loteService;
    private final AlertaService alertaService;
    private final StockService stockService;
    private final MovimientoRepository movimientoRepository;
    private final TrazaMapper mapper;

    /** "− Usé": consume por FEFO, repartiendo entre lotes si hace falta. */
    @PostMapping("/uso")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<ResultadoUsoDTO> uso(@Valid @RequestBody UsoRequestDTO request,
                                               @AuthenticationPrincipal Usuario usuario) {
        Insumo insumo = insumoService.obtener(request.getInsumoId(), usuario.getEmpresa().getId());
        Alerta origen = alertaDe(request.getAlertaId(), usuario);

        List<Movimiento> movimientos = movimientoService.registrarUso(
                insumo, request.getCantidad(), usuario, origen);
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado(movimientos, insumo));
    }

    @PostMapping("/uso-lote")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<ResultadoUsoDTO> usoDeLote(@Valid @RequestBody UsoLoteRequestDTO request,
                                                     @AuthenticationPrincipal Usuario usuario) {
        Lote lote = loteService.obtener(request.getLoteId(), usuario.getEmpresa().getId());
        Alerta origen = alertaDe(request.getAlertaId(), usuario);

        Movimiento movimiento = movimientoService.registrarUsoDeLote(
                lote, request.getCantidad(), usuario, origen);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(resultado(List.of(movimiento), lote.getInsumo()));
    }

    /**
     * "Se malogró". Si el lote ya estaba cerrado la pérdida ya se contó al
     * vencer (D30): no hay movimiento que crear y la lista sale vacía.
     */
    @PostMapping("/merma")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<ResultadoUsoDTO> merma(@Valid @RequestBody MermaRequestDTO request,
                                                 @AuthenticationPrincipal Usuario usuario) {
        Lote lote = loteService.obtener(request.getLoteId(), usuario.getEmpresa().getId());
        Alerta origen = alertaDe(request.getAlertaId(), usuario);

        Movimiento movimiento = movimientoService.registrarMerma(
                lote, request.getCantidad(), request.getMotivo(), usuario, origen);
        List<Movimiento> movimientos = movimiento == null ? List.of() : List.of(movimiento);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(resultado(movimientos, lote.getInsumo()));
    }

    /**
     * Deshace lo que se acaba de registrar: el boton del aviso.
     *
     * <p>No borra el movimiento. Crea un ajuste que devuelve la cantidad al
     * lote, lo marca como revertido y lo deja en el historial; las alertas que
     * se habian cerrado vuelven a estar pendientes.
     */
    @PostMapping("/deshacer")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<List<MovimientoResponseDTO>> deshacer(
            @Valid @RequestBody DeshacerRequestDTO request,
            @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(mapper.aMovimientos(movimientoService.deshacer(
                request.getMovimientoIds(), usuario, usuario.getEmpresa().getId())));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<List<MovimientoResponseDTO>> listar(
            @RequestParam(required = false) Long insumoId,
            @RequestParam(required = false) LocalDate desde,
            @RequestParam(required = false) LocalDate hasta,
            @RequestParam(required = false) TipoMovimiento tipo,
            @AuthenticationPrincipal Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();

        List<Movimiento> movimientos = insumoId == null
                ? movimientoRepository.findByEmpresaIdOrderByFechaDesc(empresaId)
                : movimientoRepository.findByEmpresaIdAndInsumoIdOrderByFechaDesc(empresaId, insumoId);

        return ResponseEntity.ok(mapper.aMovimientos(movimientos.stream()
                .filter(m -> tipo == null || m.getTipo() == tipo)
                .filter(m -> desde == null || !m.getFecha().toLocalDate().isBefore(desde))
                .filter(m -> hasta == null || !m.getFecha().toLocalDate().isAfter(hasta))
                .toList()));
    }

    /** La alerta de origen también se busca por empresa: 404 si es de otra. */
    private Alerta alertaDe(Long alertaId, Usuario usuario) {
        return alertaId == null ? null : alertaService.obtener(alertaId, usuario.getEmpresa().getId());
    }

    private ResultadoUsoDTO resultado(List<Movimiento> movimientos, Insumo insumo) {
        var stock = stockService.stockDe(insumo);
        return ResultadoUsoDTO.builder()
                .movimientos(mapper.aMovimientos(movimientos))
                .stockResultante(stock)
                .estadoResultante(stockService.estadoDe(insumo, stock))
                .build();
    }
}
