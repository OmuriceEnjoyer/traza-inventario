package com.traza.backend.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * "Cuánto te dura" (D23): convierte "8 kg" en "me quedo sin pollo el jueves",
 * que es lo que el dueño necesita antes de ir al mercado.
 *
 * <p>Solo cuenta los usos reales. Una merma no es consumo: botar algo no dice
 * nada sobre el ritmo al que se cocina, y contarlo haría que un insumo que se
 * malogró una vez pareciera gastarse mucho más rápido de lo que se gasta.
 *
 * <p>Nunca inventa un número: con menos de {@value #DIAS_MINIMOS} días de
 * historia o menos de {@value #USOS_MINIMOS} usos devuelve "aún estamos
 * aprendiendo" y la UI lo dice con esas palabras (Riesgo 7 del plan).
 */
public final class ConsumoCalculator {

    /** Cuatro semanas: suficiente para promediar sin arrastrar hábitos viejos. */
    public static final int DIAS_VENTANA = 28;
    public static final int DIAS_MINIMOS = 7;
    public static final int USOS_MINIMOS = 2;

    private static final int ESCALA = 6;

    private ConsumoCalculator() {
    }

    /**
     * @param usos             cantidades de los movimientos USO dentro de la ventana
     * @param primerMovimiento fecha del primer movimiento del insumo, de cualquier tipo
     */
    public static Consumo calcular(List<BigDecimal> usos,
                                   LocalDate primerMovimiento,
                                   LocalDate hoy,
                                   BigDecimal stock,
                                   BigDecimal minimo) {
        int diasObservados = diasObservados(primerMovimiento, hoy);
        BigDecimal total = usos.stream().reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal consumoDiario = total.signum() == 0
                ? BigDecimal.ZERO
                : total.divide(BigDecimal.valueOf(diasObservados), ESCALA, RoundingMode.HALF_UP);

        boolean hayDatos = diasObservados >= DIAS_MINIMOS
                && usos.size() >= USOS_MINIMOS
                && consumoDiario.signum() > 0;

        Integer diasCobertura = hayDatos ? dividirHaciaAbajo(stock, consumoDiario) : null;
        Integer minimoCubreDias = hayDatos ? dividirHaciaAbajo(minimo, consumoDiario) : null;

        return new Consumo(consumoDiario, hayDatos, diasObservados, usos.size(),
                diasCobertura, minimoCubreDias);
    }

    /**
     * Cuenta el día del primer movimiento: un insumo cuyo primer movimiento fue
     * hace 6 días lleva 7 días observados. Topado a la ventana de 28.
     */
    static int diasObservados(LocalDate primerMovimiento, LocalDate hoy) {
        if (primerMovimiento == null) {
            return 0;
        }
        long dias = ChronoUnit.DAYS.between(primerMovimiento, hoy) + 1;
        return (int) Math.max(1, Math.min(DIAS_VENTANA, dias));
    }

    private static Integer dividirHaciaAbajo(BigDecimal cantidad, BigDecimal consumoDiario) {
        if (cantidad == null || cantidad.signum() <= 0) {
            return 0;
        }
        return cantidad.divide(consumoDiario, 0, RoundingMode.FLOOR).intValue();
    }

    /**
     * @param consumoDiario   promedio diario; 0 si no hubo usos
     * @param hayDatos        false mientras no haya historia suficiente
     * @param diasCobertura   para cuántos días alcanza el stock; null sin datos
     * @param minimoCubreDias para cuántos días alcanza el mínimo; null sin datos
     */
    public record Consumo(
            BigDecimal consumoDiario,
            boolean hayDatos,
            int diasObservados,
            int numeroDeUsos,
            Integer diasCobertura,
            Integer minimoCubreDias
    ) {
        /** Rojo ≤1 día, ámbar 2–3, verde ≥4. Sin datos, neutro. */
        public FechasUtil.NivelUrgencia nivel() {
            if (!hayDatos || diasCobertura == null) {
                return FechasUtil.NivelUrgencia.NEUTRO;
            }
            if (diasCobertura <= 1) {
                return FechasUtil.NivelUrgencia.ROJO;
            }
            return diasCobertura <= 3
                    ? FechasUtil.NivelUrgencia.AMBAR
                    : FechasUtil.NivelUrgencia.VERDE;
        }

        public String etiqueta() {
            if (!hayDatos || diasCobertura == null) {
                return "Aún estamos aprendiendo cuánto usas";
            }
            if (diasCobertura == 0) {
                return "Se acaba hoy";
            }
            return diasCobertura == 1
                    ? "Te alcanza para 1 día"
                    : "Te alcanza para " + diasCobertura + " días";
        }
    }
}
