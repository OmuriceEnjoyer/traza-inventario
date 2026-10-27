package com.traza.backend.controller;

import com.traza.backend.domain.ConsumoCalculator;
import com.traza.backend.domain.PerdidasCalculator;
import com.traza.backend.dto.compras.*;
import com.traza.backend.dto.compras.ResumenComprasDTO.*;
import com.traza.backend.dto.lote.LoteResponseDTO;
import com.traza.backend.entity.Insumo;
import com.traza.backend.entity.Usuario;
import com.traza.backend.mapper.TrazaMapper;
import com.traza.backend.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * "Para tu próxima compra" (D22). Lo ven los dos roles, pero el encargado no ve
 * los montos en soles (D27), y eso lo decide el servicio, no la pantalla.
 */
@RestController
@RequestMapping("/api/v1/compras")
@RequiredArgsConstructor
public class ComprasController {

    private final ListaComprasService listaComprasService;
    private final ResumenComprasService resumenComprasService;
    private final ComprasService comprasService;
    private final StockService stockService;
    private final TrazaMapper mapper;
    private final Clock clock;

    @GetMapping("/lista")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<List<ItemCompraDTO>> lista(@AuthenticationPrincipal Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();

        // Junto a cada ítem va, si hay datos, para cuántos días alcanza (4.1).
        Map<Long, ConsumoCalculator.Consumo> consumos = resumenComprasService.generar(usuario)
                .cobertura().stream()
                .collect(java.util.stream.Collectors.toMap(
                        c -> c.insumo().getId(), ResumenComprasService.Cobertura::consumo));

        return ResponseEntity.ok(listaComprasService.listaDe(empresaId).stream()
                .map(item -> {
                    ConsumoCalculator.Consumo consumo = consumos.get(item.insumoId());
                    return ItemCompraDTO.builder()
                            .insumoId(item.insumoId())
                            .codigo(item.codigo())
                            .nombre(item.nombre())
                            .unidad(item.unidad())
                            .hay(item.hay())
                            .minimo(item.minimo())
                            .comprar(item.comprar())
                            .diasCobertura(consumo == null ? null : consumo.diasCobertura())
                            .etiquetaCobertura(consumo == null ? null : consumo.etiqueta())
                            .build();
                })
                .toList());
    }

    @PostMapping("/lista/comprado")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<List<LoteResponseDTO>> marcarComprado(
            @Valid @RequestBody MarcarCompradoRequestDTO request,
            @AuthenticationPrincipal Usuario usuario) {

        List<ComprasService.ItemComprado> items = request.getItems().stream()
                .map(i -> new ComprasService.ItemComprado(
                        i.getInsumoId(), i.getCantidad(), i.getFechaVencimiento(), i.getCostoTotal()))
                .toList();

        int diasAviso = stockService.configuracionDe(usuario.getEmpresa().getId())
                .getDiasAvisoVencimiento();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mapper.aLotes(comprasService.marcarComprado(items, usuario), diasAviso));
    }

    @GetMapping("/resumen")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<ResumenComprasDTO> resumen(@AuthenticationPrincipal Usuario usuario) {
        ResumenComprasService.ResumenCompras resumen = resumenComprasService.generar(usuario);
        LocalDate hoy = LocalDate.now(clock);

        return ResponseEntity.ok(ResumenComprasDTO.builder()
                .cobertura(resumen.cobertura().stream().map(ComprasController::aCobertura).toList())
                .compraDeMas(resumen.compraDeMas().stream().map(ComprasController::aSobrecompra).toList())
                .botado(BotadoDTO.builder()
                        .desde(hoy.minusDays(PerdidasCalculator.DIAS_VENTANA - 1L))
                        .hasta(hoy)
                        // null para el encargado (D27); 0 cuando no hubo pérdidas.
                        .total(resumen.total())
                        .semanaAnterior(resumen.totalSemanaAnterior())
                        .items(aItemsBotados(resumen.itemsBotados()))
                        .build())
                .build());
    }

    // --- mapeo --------------------------------------------------------------

    private static CoberturaDTO aCobertura(ResumenComprasService.Cobertura cobertura) {
        Insumo insumo = cobertura.insumo();
        ConsumoCalculator.Consumo consumo = cobertura.consumo();
        return CoberturaDTO.builder()
                .insumoId(insumo.getId())
                .codigo(insumo.getCodigo())
                .nombre(insumo.getNombre())
                .unidad(insumo.getUnidad())
                .stock(cobertura.stock())
                .consumoDiario(consumo.hayDatos() ? consumo.consumoDiario() : null)
                .diasCobertura(consumo.diasCobertura())
                .minimoCubreDias(consumo.minimoCubreDias())
                .hayDatos(consumo.hayDatos())
                .etiqueta(consumo.etiqueta())
                .nivel(consumo.nivel().name())
                .build();
    }

    private static SobrecompraDTO aSobrecompra(ResumenComprasService.Sobrecompra sobrecompra) {
        Insumo insumo = sobrecompra.insumo();
        var detalle = sobrecompra.detalle();
        return SobrecompraDTO.builder()
                .insumoId(insumo.getId())
                .codigo(insumo.getCodigo())
                .nombre(insumo.getNombre())
                .unidad(insumo.getUnidad())
                .lotesPerdidos(detalle.lotesPerdidos())
                .lotesCerrados(detalle.lotesCerrados())
                .cantidadPerdida(detalle.cantidadPerdida())
                .compraTipica(detalle.compraTipica())
                .compraSugerida(detalle.compraSugerida())
                .build();
    }

    /**
     * Cada ítem lleva un id propio: con D30 un mismo lote puede aparecer dos
     * veces (mermado a medias y después vencido), así que {@code loteId} no
     * sirve de clave.
     */
    private static List<ItemBotadoDTO> aItemsBotados(List<PerdidasCalculator.EventoPerdida> eventos) {
        return IntStream.range(0, eventos.size())
                .mapToObj(i -> {
                    var evento = eventos.get(i);
                    return ItemBotadoDTO.builder()
                            .id(i)
                            .loteCodigo(evento.loteCodigo())
                            .insumoNombre(evento.insumoNombre())
                            .cantidad(evento.cantidad())
                            .unidad(evento.unidad())
                            .motivo(evento.motivo().getTexto())
                            .build();
                })
                .toList();
    }
}
