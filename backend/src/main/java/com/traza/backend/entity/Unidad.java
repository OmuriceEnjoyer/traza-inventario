package com.traza.backend.entity;

/**
 * Lista cerrada de 16 unidades (D6). Es un enum y no texto libre para que "Kg"
 * y "kilo" no acaben siendo dos unidades distintas, y para poder pluralizar
 * bien en pantalla ("1 jaba" / "3 jabas").
 */
public enum Unidad {
    KG("kg", "kg"),
    GRAMO("gramo", "gramos"),
    LITRO("litro", "litros"),
    MILILITRO("mililitro", "mililitros"),
    UNIDAD("unidad", "unidades"),
    BALDE("balde", "baldes"),
    BIDON("bidón", "bidones"),
    SACO("saco", "sacos"),
    CAJA("caja", "cajas"),
    PAQUETE("paquete", "paquetes"),
    DOCENA("docena", "docenas"),
    LATA("lata", "latas"),
    BOTELLA("botella", "botellas"),
    BOLSA("bolsa", "bolsas"),
    JABA("jaba", "jabas"),
    ATADO("atado", "atados");

    private final String singular;
    private final String plural;

    Unidad(String singular, String plural) {
        this.singular = singular;
        this.plural = plural;
    }

    public String getSingular() {
        return singular;
    }

    public String getPlural() {
        return plural;
    }

    /** "1 balde", "3 baldes", "2.5 kg". */
    public String etiqueta(java.math.BigDecimal cantidad) {
        if (cantidad == null) {
            return plural;
        }
        return java.math.BigDecimal.ONE.compareTo(cantidad.abs()) == 0 ? singular : plural;
    }
}
