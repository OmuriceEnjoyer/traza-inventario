package com.traza.backend.domain;

import com.traza.backend.entity.EstadoStock;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Las dos reglas de stock de la sección 2.5, que son dos cosas distintas y es
 * fácil confundir (Riesgo 6 del plan).
 *
 * <ul>
 *   <li>{@link #calcularEstado} da el <strong>color</strong> de la tabla Stock:
 *       tres tramos según la proporción entre lo que hay y el mínimo (D1).</li>
 *   <li>{@link #estaBajoElMinimo} dice si el insumo está <strong>por debajo del
 *       mínimo</strong>, que es lo que dispara la alerta de stock bajo, lo que
 *       entra a la lista de compras y lo que cuenta el contador "Por comprar"
 *       de Inicio (D13).</li>
 * </ul>
 *
 * <p>Con los umbrales por defecto (0.50 y 1.00) ambas coinciden en la frontera,
 * pero son conceptos separados: un insumo puede estar bajo el mínimo y pintarse
 * ámbar. Si el restaurante sube {@code umbralQuedaPoco} dejan de coincidir, y
 * por eso están en métodos distintos y se prueban por separado.
 *
 * <p>Clase pura: sin Spring, sin repositorios y sin reloj.
 */
public final class StockCalculator {

    private StockCalculator() {
    }

    /**
     * El color de la tabla Stock. Con mínimo 0 siempre es BIEN: no se puede
     * estar por debajo de un mínimo que nadie fijó.
     *
     * <p>Compara multiplicando y no dividiendo ({@code ratio < u} equivale a
     * {@code stock < minimo × u}): es exacto en BigDecimal y evita tener que
     * elegir una escala de redondeo para el cociente.
     */
    public static EstadoStock calcularEstado(BigDecimal stock,
                                             BigDecimal minimo,
                                             BigDecimal umbralStockBajo,
                                             BigDecimal umbralQuedaPoco) {
        BigDecimal hay = stock == null ? BigDecimal.ZERO : stock;
        if (minimo == null || minimo.signum() <= 0) {
            return EstadoStock.BIEN;
        }
        if (hay.compareTo(minimo.multiply(umbralStockBajo)) < 0) {
            return EstadoStock.STOCK_BAJO;
        }
        if (hay.compareTo(minimo.multiply(umbralQuedaPoco)) < 0) {
            return EstadoStock.QUEDA_POCO;
        }
        return EstadoStock.BIEN;
    }

    /**
     * Concepto aparte del color (D1): manda en la alerta STOCK_BAJO, en la
     * lista de compras y en el contador "Por comprar".
     */
    public static boolean estaBajoElMinimo(BigDecimal stock, BigDecimal minimo) {
        if (minimo == null || minimo.signum() <= 0) {
            return false;
        }
        BigDecimal hay = stock == null ? BigDecimal.ZERO : stock;
        return hay.compareTo(minimo) < 0;
    }

    /** Lo que falta para volver al mínimo. 0 si ya está en el mínimo o por encima. */
    public static BigDecimal cantidadParaLlegarAlMinimo(BigDecimal stock, BigDecimal minimo) {
        if (!estaBajoElMinimo(stock, minimo)) {
            return BigDecimal.ZERO;
        }
        BigDecimal hay = stock == null ? BigDecimal.ZERO : stock;
        return minimo.subtract(hay);
    }

    /**
     * Largo de la barra "Nivel", de 0 a 100. Se corta en 100 aunque haya de
     * sobra: la barra compara contra el mínimo, no contra el máximo.
     */
    public static int nivelPct(BigDecimal stock, BigDecimal minimo) {
        if (minimo == null || minimo.signum() <= 0) {
            return 100;
        }
        BigDecimal hay = stock == null ? BigDecimal.ZERO : stock;
        if (hay.signum() <= 0) {
            return 0;
        }
        if (hay.compareTo(minimo) >= 0) {
            return 100;
        }
        return hay.multiply(BigDecimal.valueOf(100))
                .divide(minimo, 0, RoundingMode.DOWN)
                .intValue();
    }
}
