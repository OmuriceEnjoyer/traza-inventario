package com.traza.backend.entity;

public enum EstadoAlerta {
    ACTIVA,
    /** Se uso a tiempo. */
    RESUELTA_USADA,
    /** Se boto. */
    RESUELTA_MERMA,
    /** Se repuso el stock. */
    RESUELTA_REPUESTA,
    /** Dejo de aplicar: p. ej. se corrigio la fecha y el lote salio de la ventana (D21). */
    DESCARTADA,
    /** Nadie la toco y el lote vencio. */
    EXPIRADA;

    public boolean esActiva() {
        return this == ACTIVA;
    }
}
