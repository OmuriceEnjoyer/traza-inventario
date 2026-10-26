package com.traza.backend.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/**
 * "Qué estás comprando de más" (D24): convierte la merma en una decisión de
 * compra concreta, que es lo que un cuaderno no hace.
 *
 * <p>Un insumo aparece cuando, en los últimos {@value #DIAS_VENTANA} días, al
 * menos un lote suyo se venció o se malogró y lo perdido llega al
 * {@value #PORCENTAJE_UMBRAL} % de lo comprado en esos lotes.
 *
 * <p>Los dos umbrales son constantes con nombre a propósito: si en los pilotos
 * resultan ruidosos se mueven aquí y en un solo sitio.
 */
public final class SobrecompraCalculator {

    public static final int DIAS_VENTANA = 30;
    public static final int PORCENTAJE_UMBRAL = 20;
    /** Para la compra típica se mira más atrás: tres meses de hábito de compra. */
    public static final int DIAS_COMPRA_TIPICA = 90;

    private static final BigDecimal UMBRAL = new BigDecimal("0.20");

    private SobrecompraCalculator() {
    }

    /**
     * @param lotesCerrados    lotes del insumo que se cerraron dentro de la ventana
     * @param vidaUtilPromedio días que suelen durar sus lotes antes de vencer; null si no vencen
     * @param compraTipica     promedio de lo que se compra de golpe
     * @param consumo          resultado de D23 para el mismo insumo
     */
    public static Optional<Sobrecompra> evaluar(List<LoteCerrado> lotesCerrados,
                                                BigDecimal vidaUtilPromedio,
                                                BigDecimal compraTipica,
                                                ConsumoCalculator.Consumo consumo) {
        if (lotesCerrados.isEmpty()) {
            return Optional.empty();
        }

        long lotesPerdidos = lotesCerrados.stream().filter(LoteCerrado::huboPerdida).count();
        if (lotesPerdidos == 0) {
            return Optional.empty();
        }

        BigDecimal cantidadPerdida = lotesCerrados.stream()
                .map(LoteCerrado::cantidadPerdidaTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cantidadComprada = lotesCerrados.stream()
                .map(LoteCerrado::cantidadInicial)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (cantidadComprada.signum() <= 0) {
            return Optional.empty();
        }

        BigDecimal proporcion = cantidadPerdida.divide(cantidadComprada, 4, RoundingMode.HALF_UP);
        if (proporcion.compareTo(UMBRAL) < 0) {
            return Optional.empty();
        }

        return Optional.of(new Sobrecompra(
                cantidadPerdida,
                cantidadComprada,
                (int) lotesPerdidos,
                lotesCerrados.size(),
                compraTipica,
                sugerir(vidaUtilPromedio, compraTipica, consumo)));
    }

    /**
     * Cuánto conviene comprar: lo que se usa al día por lo que dura un lote.
     *
     * <p>Solo se sugiere si hay consumo medido (D23) y si el número sale
     * <strong>menor</strong> que lo que ya se suele comprar: sugerir comprar
     * más de lo mismo no arregla nada y haría desconfiar del resto.
     */
    private static BigDecimal sugerir(BigDecimal vidaUtilPromedio,
                                      BigDecimal compraTipica,
                                      ConsumoCalculator.Consumo consumo) {
        if (consumo == null || !consumo.hayDatos() || vidaUtilPromedio == null
                || vidaUtilPromedio.signum() <= 0 || compraTipica == null) {
            return null;
        }
        BigDecimal sugerida = consumo.consumoDiario()
                .multiply(vidaUtilPromedio)
                .setScale(0, RoundingMode.FLOOR);

        if (sugerida.signum() <= 0 || sugerida.compareTo(compraTipica) >= 0) {
            return null;
        }
        return sugerida;
    }

    /**
     * Un lote del insumo que ya se cerró.
     *
     * @param cantidadInicial     lo que se compró
     * @param cantidadVencida     lo que sobró al vencer (D30: {@code Lote.cantidadPerdida})
     * @param cantidadMermada     lo que se botó a mano sobre ese lote (movimientos MERMA)
     * @param vencidoOMermado     si el lote terminó vencido o mermado, no agotado usándolo
     */
    public record LoteCerrado(BigDecimal cantidadInicial,
                              BigDecimal cantidadVencida,
                              BigDecimal cantidadMermada,
                              boolean vencidoOMermado) {

        /**
         * Lo perdido de este lote: lo que sobró al vencer más lo que se botó a
         * mano. Las dos cifras no se solapan — una merma baja la cantidad
         * restante, así que al vencer solo queda lo que no se mermó (D30).
         */
        public BigDecimal cantidadPerdidaTotal() {
            return nvl(cantidadVencida).add(nvl(cantidadMermada));
        }

        public boolean huboPerdida() {
            return vencidoOMermado && cantidadPerdidaTotal().signum() > 0;
        }

        private static BigDecimal nvl(BigDecimal valor) {
            return valor == null ? BigDecimal.ZERO : valor;
        }
    }

    /** @param compraSugerida null cuando no hay una sugerencia que valga la pena dar */
    public record Sobrecompra(BigDecimal cantidadPerdida,
                              BigDecimal cantidadComprada,
                              int lotesPerdidos,
                              int lotesCerrados,
                              BigDecimal compraTipica,
                              BigDecimal compraSugerida) {

        public boolean haySugerencia() {
            return compraSugerida != null;
        }
    }
}
