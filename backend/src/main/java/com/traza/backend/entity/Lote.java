package com.traza.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Una compra concreta de un insumo: cantidad y fecha de vencimiento. Es la
 * pieza central de Traza: el stock de un insumo es la suma de sus lotes.
 */
@Entity
@Table(
        name = "lotes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_lote_codigo_empresa",
                columnNames = {"empresa_id", "codigo"})
)
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Lote {

    /** Escala de trabajo del costo unitario, antes de redondear a soles. */
    private static final int ESCALA_COSTO_UNITARIO = 6;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** ID visible, tipo "L0137" (E7 #2). Correlativo por empresa. */
    @Column(nullable = false, length = 10)
    private String codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "insumo_id", nullable = false)
    private Insumo insumo;

    /** Denormalizada para poder filtrar y validar coherencia sin pasar por insumo. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(name = "cantidad_inicial", nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidadInicial;

    @Column(name = "cantidad_restante", nullable = false, precision = 12, scale = 3)
    private BigDecimal cantidadRestante;

    /** Nulo en los no perecibles. */
    @Column(name = "fecha_vencimiento")
    private LocalDate fechaVencimiento;

    /** Por defecto hoy; editable (E7 #1). */
    @Column(name = "fecha_registro", nullable = false)
    private LocalDate fechaRegistro;

    /** Lo que costó la compra. Opcional: sin él se usa el costo de referencia del insumo. */
    @Column(name = "costo_total", precision = 10, scale = 2)
    private BigDecimal costoTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoLote estado = EstadoLote.VIGENTE;

    // --- Cierre del lote (D30) ---------------------------------------------
    // Se escriben una sola vez, cuando el lote deja de estar VIGENTE, y el
    // servicio los toma del Clock. cantidadPerdida/valorPerdido solo llevan
    // valor cuando el lote VENCE con cantidad sin usar: lo que alguien bota a
    // mano vive en un Movimiento MERMA con su propio valorizado.

    @Column(name = "fecha_cierre")
    private LocalDateTime fechaCierre;

    @Column(name = "cantidad_perdida", precision = 12, scale = 3)
    private BigDecimal cantidadPerdida;

    @Column(name = "valor_perdido", precision = 10, scale = 2)
    private BigDecimal valorPerdido;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public String codigoVisible() {
        return "#" + codigo;
    }

    /**
     * Costo de una unidad de este lote. Si no se registró cuánto costó la
     * compra, cae al costo de referencia del insumo (por eso D16 lo exige).
     */
    public BigDecimal costoUnitario() {
        if (costoTotal != null && cantidadInicial != null && cantidadInicial.signum() > 0) {
            return costoTotal.divide(cantidadInicial, ESCALA_COSTO_UNITARIO, RoundingMode.HALF_UP);
        }
        return insumo.getCostoUnitarioReferencia();
    }

    /** Valor en soles de una cantidad de este lote, redondeado a céntimos. */
    public BigDecimal valorizar(BigDecimal cantidad) {
        if (cantidad == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return cantidad.multiply(costoUnitario()).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Un lote cuenta para el stock si está vigente y no ha pasado su fecha.
     * La segunda condición importa porque el proceso que marca los vencidos
     * puede no haber corrido todavía.
     */
    public boolean sumaAlStock(LocalDate hoy) {
        return estado == EstadoLote.VIGENTE
                && (fechaVencimiento == null || !fechaVencimiento.isBefore(hoy));
    }

    public boolean estaCerrado() {
        return estado != EstadoLote.VIGENTE;
    }

    /**
     * Cierra el lote y, si fue por vencimiento, congela ahí mismo lo que se
     * perdió (D30).
     *
     * <p>Solo el vencimiento deja pérdida en el lote: lo que alguien bota a
     * mano ya quedó registrado en su movimiento {@code MERMA} con su propio
     * valorizado, así que anotarlo otra vez aquí sería contarlo dos veces (D17).
     */
    public void cerrar(EstadoLote motivo, LocalDateTime ahora) {
        this.estado = motivo;
        this.fechaCierre = ahora;
        if (motivo == EstadoLote.VENCIDO) {
            this.cantidadPerdida = cantidadRestante;
            this.valorPerdido = valorizar(cantidadRestante);
            this.cantidadRestante = BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP);
        } else {
            this.cantidadPerdida = BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP);
            this.valorPerdido = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
    }

    /**
     * Deshace el cierre y devuelve la cantidad al stock (D21): el lote figuraba
     * vencido por una fecha mal tecleada. Los movimientos de merma anteriores
     * no se tocan, porque esas pérdidas sí ocurrieron.
     */
    public void reabrir() {
        if (cantidadPerdida != null && cantidadPerdida.signum() > 0) {
            this.cantidadRestante = cantidadPerdida;
        }
        this.estado = EstadoLote.VIGENTE;
        this.fechaCierre = null;
        this.cantidadPerdida = null;
        this.valorPerdido = null;
    }

    @PrePersist
    @PreUpdate
    private void validarConsistenciaEmpresa() {
        if (insumo != null && empresa != null
                && insumo.getEmpresa() != null
                && !insumo.getEmpresa().getId().equals(empresa.getId())) {
            throw new IllegalStateException(
                    "El insumo no pertenece a la empresa indicada en el lote");
        }
    }
}
