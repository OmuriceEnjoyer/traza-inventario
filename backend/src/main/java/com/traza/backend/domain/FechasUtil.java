package com.traza.backend.domain;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Fechas de Traza, siempre en America/Lima y siempre contra un {@link Clock}
 * inyectado: ningún cálculo llama a {@code LocalDate.now()} por su cuenta.
 *
 * <p>Las etiquetas y colores son los de la tabla de la sección 2.6, tal como
 * aparecen en el prototipo.
 */
public final class FechasUtil {

    private FechasUtil() {
    }

    public static LocalDate hoy(Clock clock) {
        return LocalDate.now(clock);
    }

    public static LocalDateTime ahora(Clock clock) {
        return LocalDateTime.now(clock);
    }

    /** Negativo si ya venció. {@code null} si el lote no vence. */
    public static Long diasParaVencer(LocalDate fechaVencimiento, LocalDate hoy) {
        if (fechaVencimiento == null) {
            return null;
        }
        return ChronoUnit.DAYS.between(hoy, fechaVencimiento);
    }

    /** "Venció hace 3 días", "Vence mañana", "En 4 días", "No vence". */
    public static String etiquetaVencimiento(LocalDate fechaVencimiento, LocalDate hoy) {
        Long dias = diasParaVencer(fechaVencimiento, hoy);
        if (dias == null) {
            return "No vence";
        }
        if (dias < 0) {
            long hace = -dias;
            return hace == 1 ? "Venció hace 1 día" : "Venció hace " + hace + " días";
        }
        if (dias == 0) {
            return "Vence hoy";
        }
        if (dias == 1) {
            return "Vence mañana";
        }
        return "En " + dias + " días";
    }

    /**
     * El color que acompaña a la etiqueta. Nunca va solo: en pantalla siempre
     * se muestra color <strong>y</strong> palabra (regla 2).
     */
    public static NivelUrgencia nivelVencimiento(LocalDate fechaVencimiento,
                                                 LocalDate hoy,
                                                 int diasAviso) {
        Long dias = diasParaVencer(fechaVencimiento, hoy);
        if (dias == null) {
            return NivelUrgencia.NEUTRO;
        }
        if (dias <= 1) {
            return NivelUrgencia.ROJO;
        }
        return dias <= diasAviso ? NivelUrgencia.AMBAR : NivelUrgencia.VERDE;
    }

    public enum NivelUrgencia {
        ROJO, AMBAR, VERDE, NEUTRO
    }
}
