package com.traza.backend.entity;

public enum TipoAlerta {
    /** El lote vence dentro de la ventana de aviso. */
    VENCE_PRONTO,
    /** El lote ya vencio. */
    VENCIDO,
    /** El insumo esta por debajo de su minimo. */
    STOCK_BAJO
}
