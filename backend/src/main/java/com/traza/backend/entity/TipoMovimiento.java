package com.traza.backend.entity;

/**
 * La cantidad del movimiento siempre es positiva; el signo lo da el tipo.
 * Hay dos tipos de ajuste y no uno solo (D19) para que ninguna consulta
 * tenga que interpretar el signo.
 */
public enum TipoMovimiento {
    COMPRA(true),
    USO(false),
    MERMA(false),
    AJUSTE_ENTRADA(true),
    AJUSTE_SALIDA(false);

    private final boolean entrada;

    TipoMovimiento(boolean entrada) {
        this.entrada = entrada;
    }

    public boolean esEntrada() {
        return entrada;
    }

    public boolean esSalida() {
        return !entrada;
    }
}
