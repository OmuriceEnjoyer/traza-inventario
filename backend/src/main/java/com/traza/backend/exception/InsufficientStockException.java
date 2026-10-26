package com.traza.backend.exception;

import com.traza.backend.entity.Unidad;

import java.math.BigDecimal;

/**
 * "Solo quedan 8 kg de Pollo": el mensaje dice cuanto hay, que es lo que el
 * cocinero necesita saber para corregir lo que estaba registrando.
 */
public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String nombreInsumo, Unidad unidad, BigDecimal disponible) {
        super(String.format("Solo quedan %s %s de %s",
                formatear(disponible), unidad.etiqueta(disponible), nombreInsumo));
    }

    public InsufficientStockException(String mensaje) {
        super(mensaje);
    }

    /** Sin ceros de relleno: 8 y no 8.000. */
    private static String formatear(BigDecimal cantidad) {
        return cantidad.stripTrailingZeros().toPlainString();
    }
}
