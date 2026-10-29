package com.traza.backend.domain;

import com.traza.backend.entity.Unidad;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * "Lo que se botó" (D25): la única cifra de la sección Compras que el dueño
 * reconoce sin que nadie se la explique, porque es lo que realmente pasó y no
 * un contrafactual.
 *
 * <p>Suma dos pérdidas que <strong>nunca se solapan</strong> (D30):
 * <ul>
 *   <li>lo que alguien botó a mano, que vive en movimientos {@code MERMA};</li>
 *   <li>lo que sobró al vencer un lote, congelado en el lote al cerrarlo.</li>
 * </ul>
 *
 * <p>Una merma baja la cantidad restante del lote, así que si ese lote vence
 * después solo queda por perder lo que no se mermó. Y una merma sobre un lote
 * ya vencido no genera movimiento. Por eso no hace falta deduplicar nada: la
 * misma pérdida no puede entrar dos veces (D17).
 */
public final class PerdidasCalculator {

    /** Ventana rodante de 7 días (D4), comparada con los 7 anteriores. */
    public static final int DIAS_VENTANA = 7;

    private PerdidasCalculator() {
    }

    public static Perdidas calcular(List<EventoPerdida> ventanaActual,
                                    List<EventoPerdida> ventanaAnterior) {
        return new Perdidas(
                sumar(ventanaActual),
                sumar(ventanaAnterior),
                // Lo mas reciente arriba: es lo que el dueno recuerda.
                ventanaActual.stream()
                        .sorted(Comparator.comparing(EventoPerdida::fecha).reversed())
                        .toList());
    }

    private static BigDecimal sumar(List<EventoPerdida> eventos) {
        return eventos.stream()
                .map(EventoPerdida::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Una pérdida concreta. La lista enseña <em>eventos</em>, no lotes: un lote
     * mermado a medias el lunes y vencido el jueves aparece dos veces porque
     * son dos pérdidas distintas y reales.
     */
    public record EventoPerdida(String insumoNombre,
                                String loteCodigo,
                                BigDecimal cantidad,
                                Unidad unidad,
                                BigDecimal valor,
                                /** El dia en que se perdio: sin el, un lote mermado y luego
                                 * vencido parece la misma linea repetida. */
                                LocalDate fecha,
                                Motivo motivo) {

        public String descripcion() {
            return "%s %s de %s".formatted(
                    cantidad.stripTrailingZeros().toPlainString(),
                    unidad.etiqueta(cantidad),
                    insumoNombre);
        }
    }

    public enum Motivo {
        /** Alguien lo botó: "Se malogró". */
        SE_MALOGRO("Se malogró"),
        /** Se pasó de fecha sin usarse. */
        VENCIO("Venció sin usarse");

        private final String texto;

        Motivo(String texto) {
            this.texto = texto;
        }

        public String getTexto() {
            return texto;
        }
    }

    /**
     * @param total          soles botados en la ventana; <strong>0</strong> si no hubo
     *                       pérdidas, nunca null: el mensaje lo pone la UI
     * @param semanaAnterior la misma cifra sobre los 7 días previos, para el
     *                       "(La semana anterior: S/ 80.)"
     */
    public record Perdidas(BigDecimal total,
                           BigDecimal semanaAnterior,
                           List<EventoPerdida> items) {

        public boolean huboPerdidas() {
            return total.signum() > 0 || !items.isEmpty();
        }

        /** Negativo cuando se botó menos que la semana pasada, que es la buena noticia. */
        public BigDecimal diferenciaConSemanaAnterior() {
            return total.subtract(semanaAnterior);
        }
    }
}
