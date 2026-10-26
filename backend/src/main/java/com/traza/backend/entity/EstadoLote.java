package com.traza.backend.entity;

public enum EstadoLote {
    /** Tiene cantidad y no ha vencido: suma al stock. */
    VIGENTE,
    /** Se consumio entero. */
    AGOTADO,
    /** Paso su fecha de vencimiento con cantidad sin usar. */
    VENCIDO,
    /** Alguien lo boto entero ("Se malogro"). */
    MERMADO
}
