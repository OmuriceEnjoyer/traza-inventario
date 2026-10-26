package com.traza.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Lo que el restaurante compra ("Salsa de ají").
 *
 * <p>Su stock <strong>no</strong> es una columna: se deriva de la suma de sus
 * lotes vigentes. Lo mismo el estado y el próximo vencimiento. Nadie escribe el
 * stock; se escribe el movimiento y el stock sale solo.
 */
@Entity
@Table(
        name = "insumos",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_insumo_codigo_empresa",
                columnNames = {"empresa_id", "codigo"})
)
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Insumo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** ID visible, tipo "0042" (E7 #2). Correlativo por empresa. */
    @Column(nullable = false, length = 10)
    private String codigo;

    /** No es único: dos insumos pueden llamarse parecido. */
    @Column(nullable = false)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Unidad unidad;

    /** Lo define el dueño. Cantidades en (12,3): "2.5 kg de pollo" es normal. */
    @Column(nullable = false, precision = 12, scale = 3)
    @NotNull(message = "El mínimo es obligatorio")
    @DecimalMin(value = "0.000", message = "El mínimo no puede ser negativo")
    @Builder.Default
    private BigDecimal minimo = BigDecimal.ZERO;

    /**
     * Obligatorio y mayor que 0 (D16). Es la red de seguridad de las cifras en
     * soles de Compras: si un lote no trae costoTotal, se valoriza con este.
     */
    @Column(name = "costo_unitario_referencia", nullable = false, precision = 10, scale = 2)
    @NotNull(message = "El costo unitario de referencia es obligatorio")
    @DecimalMin(value = "0.00", inclusive = false,
            message = "El costo unitario de referencia debe ser mayor a 0")
    private BigDecimal costoUnitarioReferencia;

    /** Baja lógica (D12): borrar en duro rompería el historial y las métricas. */
    @Column(nullable = false)
    @Builder.Default
    private boolean activo = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /** Tal como se enseña en pantalla: "#0042". */
    public String codigoVisible() {
        return "#" + codigo;
    }

    @PrePersist
    @PreUpdate
    private void normalizar() {
        if (nombre != null) {
            nombre = nombre.trim();
        }
    }
}
