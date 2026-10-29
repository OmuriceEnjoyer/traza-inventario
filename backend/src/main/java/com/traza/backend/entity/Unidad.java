package com.traza.backend.entity;

/**
 * Lista cerrada de 16 unidades (D6). Es un enum y no texto libre para que "Kg"
 * y "kilo" no acaben siendo dos unidades distintas, y para poder pluralizar
 * bien en pantalla ("1 jaba" / "3 jabas").
 */
public enum Unidad {
    KG("kg", "kg", 1, 2, 5),
    GRAMO("gramo", "gramos", 50, 100, 250),
    LITRO("litro", "litros", 1, 2, 5),
    MILILITRO("mililitro", "mililitros", 50, 100, 250),
    UNIDAD("unidad", "unidades", 6, 12, 24),
    BALDE("balde", "baldes", 1, 2, 5),
    BIDON("bidón", "bidones", 1, 2, 5),
    SACO("saco", "sacos", 1, 2, 5),
    CAJA("caja", "cajas", 1, 2, 5),
    PAQUETE("paquete", "paquetes", 1, 2, 5),
    DOCENA("docena", "docenas", 1, 2, 5),
    LATA("lata", "latas", 1, 2, 5),
    BOTELLA("botella", "botellas", 1, 2, 5),
    BOLSA("bolsa", "bolsas", 1, 2, 5),
    JABA("jaba", "jabas", 1, 2, 5),
    ATADO("atado", "atados", 1, 2, 5);

    private final String singular;
    private final String plural;

    /**
     * Lo que se ofrece en "¿Cuánto?" mientras el insumo no tiene historia
     * (D32, afinado en D38). Va con la unidad porque nadie compra 1 gramo de
     * culantro ni 24 sacos de papa, y vive aquí y no en el servicio para que
     * la pantalla pueda pedirlo junto al texto, sin una segunda tabla (D6).
     */
    private final java.util.List<java.math.BigDecimal> cantidadesSugeridas;

    Unidad(String singular, String plural, int... sugeridas) {
        this.singular = singular;
        this.plural = plural;
        this.cantidadesSugeridas = java.util.Arrays.stream(sugeridas)
                .mapToObj(java.math.BigDecimal::valueOf)
                .toList();
    }

    public java.util.List<java.math.BigDecimal> getCantidadesSugeridas() {
        return cantidadesSugeridas;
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
