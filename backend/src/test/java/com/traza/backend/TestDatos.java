package com.traza.backend;

import com.traza.backend.entity.*;

import java.math.BigDecimal;
import java.time.*;

/**
 * Fábrica de objetos para las pruebas. Evita repetir veinte líneas de builder
 * en cada test y deja a la vista solo lo que cada prueba quiere variar.
 */
public final class TestDatos {

    /** Un martes cualquiera, fijo: ninguna prueba depende del día en que corra. */
    public static final LocalDate HOY = LocalDate.of(2026, 11, 10);

    private TestDatos() {
    }

    /** Reloj parado en {@link #HOY} a las 10:00, zona de Lima. */
    public static Clock reloj() {
        return reloj(HOY);
    }

    public static Clock reloj(LocalDate dia) {
        return Clock.fixed(
                dia.atTime(10, 0).atZone(com.traza.backend.config.ClockConfig.ZONA_LIMA).toInstant(),
                com.traza.backend.config.ClockConfig.ZONA_LIMA);
    }

    public static Empresa empresa() {
        Empresa empresa = Empresa.builder()
                .id(1L)
                .nombre("Pollería El Buen Sabor")
                .email("duenio@buensabor.pe")
                .build();
        empresa.setSiguienteCodigoInsumo(1);
        empresa.setSiguienteCodigoLote(1);
        return empresa;
    }

    public static Usuario duenio(Empresa empresa) {
        return Usuario.builder()
                .id(1L).username("rafael").email("rafael@buensabor.pe")
                .passwordHash("x").firstName("Rafael").lastName("Castillo")
                .role(Role.DUENO).enabled(true).empresa(empresa)
                .build();
    }

    public static Usuario encargado(Empresa empresa) {
        return Usuario.builder()
                .id(2L).username("encargado").email("encargado@buensabor.pe")
                .passwordHash("x").firstName("Ana").lastName("Quispe")
                .role(Role.ENCARGADO).enabled(true).empresa(empresa)
                .build();
    }

    /** Pollo: mínimo 20 kg, costo de referencia S/ 10.00 el kg. */
    public static Insumo insumo(Empresa empresa) {
        return insumo(empresa, 10L, "Pollo", Unidad.KG, "20", "10.00");
    }

    public static Insumo insumo(Empresa empresa, Long id, String nombre, Unidad unidad,
                                String minimo, String costoReferencia) {
        return Insumo.builder()
                .id(id)
                .codigo(String.format("%04d", id))
                .nombre(nombre)
                .unidad(unidad)
                .minimo(new BigDecimal(minimo))
                .costoUnitarioReferencia(new BigDecimal(costoReferencia))
                .activo(true)
                .empresa(empresa)
                .build();
    }

    /** Lote vigente con la cantidad dada y vencimiento relativo a {@link #HOY}. */
    public static Lote lote(Insumo insumo, Long id, String cantidad, LocalDate vencimiento) {
        return lote(insumo, id, cantidad, vencimiento, null);
    }

    public static Lote lote(Insumo insumo, Long id, String cantidad,
                            LocalDate vencimiento, String costoTotal) {
        BigDecimal valor = new BigDecimal(cantidad);
        return Lote.builder()
                .id(id)
                .codigo(String.format("L%04d", id))
                .insumo(insumo)
                .empresa(insumo.getEmpresa())
                .cantidadInicial(valor)
                .cantidadRestante(valor)
                .fechaVencimiento(vencimiento)
                .fechaRegistro(HOY.minusDays(1))
                .costoTotal(costoTotal == null ? null : new BigDecimal(costoTotal))
                .estado(EstadoLote.VIGENTE)
                .build();
    }

    public static Alerta alertaVencePronto(Lote lote) {
        return Alerta.builder()
                .id(100L + lote.getId())
                .empresa(lote.getEmpresa())
                .insumo(lote.getInsumo())
                .lote(lote)
                .tipo(TipoAlerta.VENCE_PRONTO)
                .estado(EstadoAlerta.ACTIVA)
                .mensaje("Vence mañana")
                .createdAt(HOY.atTime(0, 5))
                .build();
    }

    public static Movimiento movimiento(Insumo insumo, Lote lote, TipoMovimiento tipo,
                                        String cantidad, String valorizado, LocalDateTime fecha) {
        return Movimiento.builder()
                .empresa(insumo.getEmpresa())
                .insumo(insumo)
                .lote(lote)
                .tipo(tipo)
                .cantidad(new BigDecimal(cantidad))
                .valorizado(new BigDecimal(valorizado))
                .fecha(fecha)
                .build();
    }
}
