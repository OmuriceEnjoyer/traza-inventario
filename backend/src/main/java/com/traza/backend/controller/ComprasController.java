package com.traza.backend.controller;

import com.traza.backend.domain.ConsumoCalculator;
import com.traza.backend.domain.FechasUtil;
import com.traza.backend.domain.SobrecompraCalculator;
import com.traza.backend.domain.PerdidasCalculator;
import com.traza.backend.dto.compras.*;
import com.traza.backend.dto.compras.ResumenComprasDTO.*;
import com.traza.backend.dto.lote.LoteResponseDTO;
import com.traza.backend.entity.Insumo;
import com.traza.backend.entity.Usuario;
import com.traza.backend.mapper.TrazaMapper;
import com.traza.backend.repository.LoteRepository;
import com.traza.backend.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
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
    private final LoteRepository loteRepository;
    private final TrazaMapper mapper;
    private final Clock clock;

    @GetMapping("/lista")
    @PreAuthorize("hasAnyRole('DUENO','ENCARGADO')")
    public ResponseEntity<List<ItemCompraDTO>> lista(@AuthenticationPrincipal Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();
        var conVencimiento = Set.copyOf(loteRepository.insumosConVencimiento(empresaId));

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
                            .hayEtiqueta(TrazaMapper.cantidadConUnidad(item.hay(), item.unidad()))
                            .minimo(item.minimo())
                            .minimoEtiqueta(
                                    TrazaMapper.cantidadConUnidad(item.minimo(), item.unidad()))
                            .comprar(item.comprar())
                            .comprarEtiqueta("Comprar %s".formatted(
                                    TrazaMapper.cantidadConUnidad(item.comprar(), item.unidad())))
                            .usaVencimiento(conVencimiento.contains(item.insumoId()))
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

    /** "1 día" / "5 días": el singular tambien se lee en pantalla. */
    private static String dias(int cantidad) {
        return cantidad == 1 ? "1 día" : "%d días".formatted(cantidad);
    }

    private static CoberturaDTO aCobertura(ResumenComprasService.Cobertura cobertura) {
        Insumo insumo = cobertura.insumo();
        ConsumoCalculator.Consumo consumo = cobertura.consumo();
        return CoberturaDTO.builder()
                .insumoId(insumo.getId())
                .codigo(insumo.getCodigo())
                .nombre(insumo.getNombre())
                .unidad(insumo.getUnidad())
                .stock(cobertura.stock())
                .stockEtiqueta(TrazaMapper.cantidadConUnidad(cobertura.stock(), insumo.getUnidad()))
                .consumoDiario(consumo.hayDatos() ? consumo.consumoDiario() : null)
                .consumoEtiqueta(consumo.hayDatos()
                        // Redondeado a dos decimales solo para el texto: el
                        // promedio crudo sale con seis y "usas ~1.434783 kg al
                        // dia" no lo lee nadie. El numero exacto sigue yendo en
                        // consumoDiario.
                        ? "usas ~%s al día".formatted(TrazaMapper.cantidadConUnidad(
                                consumo.consumoDiario().setScale(2, RoundingMode.HALF_UP),
                                insumo.getUnidad()))
                        : null)
                .diasCobertura(consumo.diasCobertura())
                .minimoCubreDias(consumo.minimoCubreDias())
                .minimoCubreEtiqueta(consumo.minimoCubreDias() == null
                        ? null
                        : "Tu mínimo de %s te cubre %s".formatted(
                                TrazaMapper.cantidadConUnidad(insumo.getMinimo(), insumo.getUnidad()),
                                dias(consumo.minimoCubreDias())))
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
                // "en los ultimos 30 dias se botaron 2 de 5 baldes": la unidad
                // va una sola vez y la ventana se dice, porque sin ella un
                // "7 de 7" parece que se bota todo siempre. Sin articulo
                // delante de la cantidad: "los 72 jabas" no lo dice nadie.
                .resumenEtiqueta("en los últimos %d días se botaron %s de %s"
                        .formatted(SobrecompraCalculator.DIAS_VENTANA,
                                detalle.cantidadPerdida().stripTrailingZeros().toPlainString(),
                                TrazaMapper.cantidadConUnidad(detalle.cantidadComprada(),
                                        insumo.getUnidad())))
                .compraTipica(detalle.compraTipica())
                .compraSugerida(detalle.compraSugerida())
                .sugerenciaEtiqueta(detalle.haySugerencia()
                        ? "prueba comprando %s".formatted(TrazaMapper.cantidadConUnidad(
                                detalle.compraSugerida(), insumo.getUnidad()))
                        // Sin consumo no hay cantidad que sugerir sin inventarla
                        // (D24). La frase va sin genero: el insumo puede ser
                        // "la lechuga" o "el tomate".
                        : "usa primero lo que tienes o compra menos")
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
                            .fecha(evento.fecha())
                            .fechaEtiqueta(FechasUtil.diaCorto(evento.fecha()))
                            .cantidadEtiqueta(TrazaMapper.cantidadConUnidad(
                                    evento.cantidad(), evento.unidad()))
                            .unidad(evento.unidad())
                            .motivo(evento.motivo().getTexto())
                            .build();
                })
                .toList();
    }
}
