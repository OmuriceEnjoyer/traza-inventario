package com.traza.backend.entity;

/**
 * Los dos roles de un restaurante (producto.md, Cuentas y roles).
 *
 * <p>El dueño ve todo. El encargado registra compras, usos y mermas, ve las
 * alertas y la seccion Compras <strong>sin montos en soles</strong> (D27), y no
 * gestiona usuarios ni ve el historial general (D7).
 */
public enum Role {
    DUENO,
    ENCARGADO;

    public boolean esDuenio() {
        return this == DUENO;
    }

    /** Como se escribe en pantalla. */
    public String etiqueta() {
        return this == DUENO ? "Dueño" : "Encargado";
    }
}
