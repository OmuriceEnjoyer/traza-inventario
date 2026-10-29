package com.traza.backend.service;

import com.traza.backend.domain.ConsumoCalculator;
import com.traza.backend.domain.PerdidasCalculator;
import com.traza.backend.domain.PerdidasCalculator.EventoPerdida;
import com.traza.backend.domain.PerdidasCalculator.Motivo;
import com.traza.backend.domain.SobrecompraCalculator;
import com.traza.backend.domain.SobrecompraCalculator.LoteCerrado;
import com.traza.backend.entity.*;
import com.traza.backend.repository.LoteRepository;
import com.traza.backend.repository.MovimientoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * La sección Compras: "Para tu próxima compra".
 *
 * <p>Trae las filas y deja la aritmética a las calculadoras puras de
 * {@code domain}, que es donde se puede probar sin base de datos.
 *
 * <p>D27: el encargado ve qué se botó pero no cuánto costó. El filtro va aquí,
 * en el backend, y no solo en la pantalla.
 */
@Service
@RequiredArgsConstructor
public class ResumenComprasService {

    private final InsumoService insumoService;
    private final StockService stockService;
    private final MovimientoRepository movimientoRepository;
    private final LoteRepository loteRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public ResumenCompras generar(Usuario usuario) {
        Long empresaId = usuario.getEmpresa().getId();
        LocalDate hoy = LocalDate.now(clock);
        LocalDateTime ahora = LocalDateTime.now(clock);

        List<Insumo> insumos = insumoService.activosDe(empresaId);
        Map<Long, BigDecimal> stock = stockService.stockPorInsumo(empresaId);
        Map<Long, ConsumoCalculator.Consumo> consumos = consumosPorInsumo(empresaId, insumos, stock, hoy);

        List<Cobertura> cobertura = insumos.stream()
                .map(i -> new Cobertura(i, stock.getOrDefault(i.getId(), BigDecimal.ZERO),
                        consumos.get(i.getId())))
                .sorted(Cobertura.ORDEN)
                .toList();

        List<Sobrecompra> compraDeMas = sobrecompras(empresaId, insumos, consumos, ahora);
        PerdidasCalculator.Perdidas botado = perdidas(empresaId, ahora);

        // D27: sin montos en soles para el encargado.
        boolean veMontos = usuario.getRole().esDuenio();
        return new ResumenCompras(cobertura, compraDeMas, botado, veMontos);
    }

    // --- D23 ---------------------------------------------------------------

    private Map<Long, ConsumoCalculator.Consumo> consumosPorInsumo(
            Long empresaId, List<Insumo> insumos, Map<Long, BigDecimal> stock, LocalDate hoy) {

        LocalDateTime desde = hoy.minusDays(ConsumoCalculator.DIAS_VENTANA - 1L).atStartOfDay();
        LocalDateTime hasta = hoy.plusDays(1).atStartOfDay();

        Map<Long, List<BigDecimal>> usosPorInsumo = movimientoRepository
                .findByEmpresaIdAndTipoAndRevertidoFalseAndFechaBetween(empresaId, TipoMovimiento.USO, desde, hasta)
                .stream()
                .collect(Collectors.groupingBy(m -> m.getInsumo().getId(),
                        Collectors.mapping(Movimiento::getCantidad, Collectors.toList())));

        Map<Long, LocalDate> primerMovimiento = new HashMap<>();
        for (Object[] fila : movimientoRepository.primerMovimientoPorInsumo(empresaId)) {
            primerMovimiento.put((Long) fila[0], ((LocalDateTime) fila[1]).toLocalDate());
        }

        Map<Long, ConsumoCalculator.Consumo> consumos = new HashMap<>();
        for (Insumo insumo : insumos) {
            consumos.put(insumo.getId(), ConsumoCalculator.calcular(
                    usosPorInsumo.getOrDefault(insumo.getId(), List.of()),
                    primerMovimiento.get(insumo.getId()),
                    hoy,
                    stock.getOrDefault(insumo.getId(), BigDecimal.ZERO),
                    insumo.getMinimo()));
        }
        return consumos;
    }

    // --- D24 ---------------------------------------------------------------

    private List<Sobrecompra> sobrecompras(Long empresaId, List<Insumo> insumos,
                                           Map<Long, ConsumoCalculator.Consumo> consumos,
                                           LocalDateTime ahora) {
        LocalDateTime desde = ahora.minusDays(SobrecompraCalculator.DIAS_VENTANA);
        List<Lote> cerrados = loteRepository.cerradosEntre(empresaId, desde, ahora);
        if (cerrados.isEmpty()) {
            return List.of();
        }

        Map<Long, BigDecimal> mermaPorLote = mermaPorLote(empresaId, desde, ahora);
        Map<Long, List<Lote>> cerradosPorInsumo = cerrados.stream()
                .collect(Collectors.groupingBy(l -> l.getInsumo().getId()));
        Map<Long, List<Lote>> todosPorInsumo = loteRepository.findByEmpresaId(empresaId).stream()
                .collect(Collectors.groupingBy(l -> l.getInsumo().getId()));

        List<Sobrecompra> resultado = new ArrayList<>();
        for (Insumo insumo : insumos) {
            List<Lote> suyos = cerradosPorInsumo.getOrDefault(insumo.getId(), List.of());
            if (suyos.isEmpty()) {
                continue;
            }
            List<LoteCerrado> entradas = suyos.stream()
                    .map(l -> new LoteCerrado(
                            l.getCantidadInicial(),
                            l.getEstado() == EstadoLote.VENCIDO ? l.getCantidadPerdida() : BigDecimal.ZERO,
                            mermaPorLote.getOrDefault(l.getId(), BigDecimal.ZERO),
                            l.getEstado() == EstadoLote.VENCIDO || l.getEstado() == EstadoLote.MERMADO))
                    .toList();

            List<Lote> historial = todosPorInsumo.getOrDefault(insumo.getId(), List.of());
            SobrecompraCalculator.evaluar(
                            entradas,
                            vidaUtilPromedio(historial),
                            compraTipica(historial),
                            consumos.get(insumo.getId()))
                    .ifPresent(s -> resultado.add(new Sobrecompra(insumo, s)));
        }
        return resultado;
    }

    private Map<Long, BigDecimal> mermaPorLote(Long empresaId, LocalDateTime desde, LocalDateTime hasta) {
        return movimientoRepository
                .findByEmpresaIdAndTipoAndRevertidoFalseAndFechaBetween(empresaId, TipoMovimiento.MERMA, desde, hasta)
                .stream()
                .filter(m -> m.getLote() != null)
                .collect(Collectors.groupingBy(m -> m.getLote().getId(),
                        Collectors.reducing(BigDecimal.ZERO, Movimiento::getCantidad, BigDecimal::add)));
    }

    /** Cuánto suelen durar sus lotes antes de vencer. */
    private BigDecimal vidaUtilPromedio(List<Lote> lotes) {
        List<Long> vidas = lotes.stream()
                .filter(l -> l.getFechaVencimiento() != null && l.getFechaRegistro() != null)
                .map(l -> ChronoUnit.DAYS.between(l.getFechaRegistro(), l.getFechaVencimiento()))
                .filter(d -> d > 0)
                .toList();
        if (vidas.isEmpty()) {
            return null;
        }
        long suma = vidas.stream().mapToLong(Long::longValue).sum();
        return BigDecimal.valueOf(suma).divide(BigDecimal.valueOf(vidas.size()), 2, RoundingMode.HALF_UP);
    }

    /** Cuánto suele comprar de golpe, mirando sus últimos 90 días. */
    private BigDecimal compraTipica(List<Lote> lotes) {
        LocalDate desde = LocalDate.now(clock).minusDays(SobrecompraCalculator.DIAS_COMPRA_TIPICA);
        List<BigDecimal> cantidades = lotes.stream()
                .filter(l -> l.getFechaRegistro() != null && !l.getFechaRegistro().isBefore(desde))
                .map(Lote::getCantidadInicial)
                .toList();
        if (cantidades.isEmpty()) {
            return null;
        }
        BigDecimal suma = cantidades.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return suma.divide(BigDecimal.valueOf(cantidades.size()), 3, RoundingMode.HALF_UP);
    }

    // --- D25 ---------------------------------------------------------------

    private PerdidasCalculator.Perdidas perdidas(Long empresaId, LocalDateTime ahora) {
        LocalDate hoy = ahora.toLocalDate();
        LocalDateTime inicioActual = hoy.minusDays(PerdidasCalculator.DIAS_VENTANA - 1L).atStartOfDay();
        LocalDateTime inicioAnterior = hoy.minusDays(2L * PerdidasCalculator.DIAS_VENTANA - 1).atStartOfDay();

        return PerdidasCalculator.calcular(
                eventosEntre(empresaId, inicioActual, ahora),
                eventosEntre(empresaId, inicioAnterior, inicioActual));
    }

    /** Las dos fuentes de pérdida de D30: mermas a mano y restos vencidos. */
    private List<EventoPerdida> eventosEntre(Long empresaId, LocalDateTime desde, LocalDateTime hasta) {
        List<EventoPerdida> eventos = new ArrayList<>();

        movimientoRepository
                .findByEmpresaIdAndTipoAndRevertidoFalseAndFechaBetween(empresaId, TipoMovimiento.MERMA, desde, hasta)
                .forEach(m -> eventos.add(new EventoPerdida(
                        m.getInsumo().getNombre(),
                        m.getLote() == null ? null : m.getLote().getCodigo(),
                        m.getCantidad(),
                        m.getInsumo().getUnidad(),
                        m.getValorizado(),
                        m.getFecha().toLocalDate(),
                        Motivo.SE_MALOGRO)));

        loteRepository.cerradosEntre(empresaId, desde, hasta).stream()
                .filter(l -> l.getEstado() == EstadoLote.VENCIDO)
                .filter(l -> l.getCantidadPerdida() != null && l.getCantidadPerdida().signum() > 0)
                .forEach(l -> eventos.add(new EventoPerdida(
                        l.getInsumo().getNombre(),
                        l.getCodigo(),
                        l.getCantidadPerdida(),
                        l.getInsumo().getUnidad(),
                        l.getValorPerdido(),
                        l.getFechaCierre().toLocalDate(),
                        Motivo.VENCIO)));

        return eventos;
    }

    // --- resultado ---------------------------------------------------------

    public record Cobertura(Insumo insumo, BigDecimal stock, ConsumoCalculator.Consumo consumo) {

        /** Lo que se acaba antes va arriba; lo que no tiene datos, al final. */
        static final Comparator<Cobertura> ORDEN = Comparator
                .comparing((Cobertura c) -> c.consumo() == null || !c.consumo().hayDatos())
                .thenComparing(c -> c.consumo() == null || c.consumo().diasCobertura() == null
                        ? Integer.MAX_VALUE : c.consumo().diasCobertura())
                .thenComparing(c -> c.insumo().getNombre());
    }

    public record Sobrecompra(Insumo insumo, SobrecompraCalculator.Sobrecompra detalle) {
    }

    /**
     * @param veMontos false para el encargado (D27): {@link #total()} y
     *                 {@link #totalSemanaAnterior()} salen en null
     */
    public record ResumenCompras(List<Cobertura> cobertura,
                                 List<Sobrecompra> compraDeMas,
                                 PerdidasCalculator.Perdidas botado,
                                 boolean veMontos) {

        public BigDecimal total() {
            return veMontos ? botado.total() : null;
        }

        public BigDecimal totalSemanaAnterior() {
            return veMontos ? botado.semanaAnterior() : null;
        }

        /** Qué se botó lo ven los dos roles; cuánto costó, solo el dueño. */
        public List<EventoPerdida> itemsBotados() {
            return botado.items();
        }
    }
}
