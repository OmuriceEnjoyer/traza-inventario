package com.traza.backend.entity;

/**
 * La cantidad del movimiento siempre es positiva; el signo lo da el tipo.
 * Hay dos tipos de ajuste y no uno solo (D19) para que ninguna consulta
 * tenga que interpretar el signo.
 */
public enum TipoMovimiento {
    COMPRA(true, "Compra"),
    USO(false, "Uso"),
    MERMA(false, "Se malogró"),
    AJUSTE_ENTRADA(true, "Corrección (entró)"),
    AJUSTE_SALIDA(false, "Corrección (salió)");

    private final boolean entrada;

    /** Como se lee en pantalla: el frontend no reescribe los nombres del enum. */
    private final String etiqueta;

    TipoMovimiento(boolean entrada, String etiqueta) {
        this.entrada = entrada;
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public boolean esEntrada() {
        return entrada;
    }

    public boolean esSalida() {
        return !entrada;
    }
}
