package com.traza.backend.service;

import com.traza.backend.domain.StockCalculator;
import com.traza.backend.entity.Insumo;
import com.traza.backend.entity.Lote;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * "Lo que vence primero, de un vistazo".
 *
 * <p>Los tres contadores cuentan <strong>insumos</strong>, no lotes (D5): es lo
 * que el dueño tiene en la cabeza ("me faltan 2 cosas"), no un recuento de
 * compras.
 */
@Service
@RequiredArgsConstructor
public class InicioService {

    /** Cuántos lotes enseña "Vence primero" antes del "ver todos" (D10). */
    public static final int LOTES_EN_INICIO = 10;

    private final InsumoService insumoService;
    private final StockService stockService;
    private final LoteService loteService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Inicio generar(Long empresaId) {
        LocalDate hoy = LocalDate.now(clock);
        int diasAviso = stockService.configuracionDe(empresaId).getDiasAvisoVencimiento();

        List<Insumo> activos = insumoService.activosDe(empresaId);
        Map<Long, BigDecimal> stock = stockService.stockPorInsumo(empresaId);
        List<Lote> porVencer = loteService.porVencer(empresaId, Integer.MAX_VALUE);

        Set<Long> vencenEstaSemana = porVencer.stream()
                .filter(l -> !l.getFechaVencimiento().isAfter(hoy.plusDays(diasAviso)))
                .map(l -> l.getInsumo().getId())
                .collect(Collectors.toSet());

        Set<Long> porComprar = activos.stream()
                .filter(i -> StockCalculator.estaBajoElMinimo(
                        stock.getOrDefault(i.getId(), BigDecimal.ZERO), i.getMinimo()))
                .map(Insumo::getId)
                .collect(Collectors.toSet());

        // De los que hay que comprar, cuantos no son "poco" sino "nada": el
        // contador de Inicio se pinta rojo en cuanto hay uno (D41).
        long agotados = activos.stream()
                .filter(i -> porComprar.contains(i.getId()))
                .filter(i -> stock.getOrDefault(i.getId(), BigDecimal.ZERO).signum() <= 0)
                .count();

        // Un insumo que esté en las dos primeras cuenta en las dos, pero nunca
        // en "todo bien": no se puede estar bien y por comprar a la vez.
        long todoBien = activos.stream()
                .filter(i -> !vencenEstaSemana.contains(i.getId()))
                .filter(i -> !porComprar.contains(i.getId()))
                .count();

        return new Inicio(
                hoy,
                vencenEstaSemana.size(),
                porComprar.size(),
                (int) agotados,
                (int) todoBien,
                porVencer.stream().limit(LOTES_EN_INICIO).toList(),
                porVencer.size());
    }

    /**
     * @param porComprar insumos con stock por debajo del mínimo (D13; el rótulo
     *                   en pantalla es "Por comprar", no "Stock bajo")
     * @param agotados   de esos, los que están en cero: no es lo mismo que
     *                   quede poco a que no quede nada (D41)
     * @param totalPorVencer para el "ver todos" cuando hay más de 10
     */
    public record Inicio(LocalDate fecha,
                         int vencenEstaSemana,
                         int porComprar,
                         int agotados,
                         int todoBien,
                         List<Lote> vencePrimero,
                         int totalPorVencer) {
    }
}
